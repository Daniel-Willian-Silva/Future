import * as crypto from "node:crypto";
import { initializeApp, getApps } from "firebase-admin/app";
import { getAppCheck } from "firebase-admin/app-check";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { defineSecret } from "firebase-functions/params";
import { onRequest } from "firebase-functions/v2/https";
import type { Request } from "firebase-functions/v2/https";

interface JsonResponse {
  status(code: number): { json(body: unknown): void };
}

const DATABASE_ID = "ai-studio-android-future-20f0c403-3fa1-4525-b1c6-d8348324144d";
const REGION = "southamerica-east1";
const SAFE_ID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;

const ASAAS_API_KEY = defineSecret("ASAAS_API_KEY");
const ASAAS_WEBHOOK_TOKEN = defineSecret("ASAAS_WEBHOOK_TOKEN");

const app = getApps().length > 0 ? getApps()[0] : initializeApp();
const db = getFirestore(app, DATABASE_ID);
const auth = getAuth(app);
const appCheck = getAppCheck(app);

type PaymentMethodType = "PIX" | "CREDIT_CARD" | "BOLETO";

interface CardInputPayload {
  holderName: string;
  number: string;
  expiryMonth: string;
  expiryYear: string;
  ccv: string;
  postalCode: string;
  addressNumber: string;
  phone: string;
}

interface CreateOrderBody {
  courseIds?: unknown;
  cpfCnpj?: unknown;
  paymentMethod?: unknown;
  cardInput?: CardInputPayload | null;
}

interface CreateSubscriptionBody {
  planId?: unknown;
  cpfCnpj?: unknown;
  paymentMethod?: unknown;
  cardInput?: CardInputPayload | null;
}

interface PollOrderBody {
  orderId?: unknown;
}

interface AsaasCustomerResponse {
  id: string;
}

interface AsaasPaymentResponse {
  id: string;
  status: string;
  bankSlipUrl?: string;
  invoiceUrl?: string;
  identificationField?: string;
}

interface AsaasSubscriptionResponse {
  id: string;
  status: string;
}

function getAsaasBaseUrl(apiKey: string): string {
  return apiKey.startsWith("$aact_prod_")
    ? "https://api.asaas.com/v3"
    : "https://api-sandbox.asaas.com/v3";
}

function isSafeId(value: unknown): value is string {
  return typeof value === "string" && SAFE_ID_REGEX.test(value.trim());
}

function digitsOnly(value: unknown): string {
  return typeof value === "string" ? value.replace(/\D/g, "") : "";
}

function parsePaymentMethod(value: unknown): PaymentMethodType | null {
  if (value === "PIX" || value === "CREDIT_CARD" || value === "BOLETO") {
    return value;
  }
  return null;
}

function futureDueDateIso(daysAhead: number): string {
  const date = new Date(Date.now() + daysAhead * 24 * 60 * 60 * 1000);
  return date.toISOString().slice(0, 10);
}

function isPaymentConfirmedStatus(status: string): boolean {
  return status === "CONFIRMED" || status === "RECEIVED" || status === "RECEIVED_IN_CASH";
}

function sendJsonError(res: JsonResponse, status: number, message: string): void {
  res.status(status).json({ ok: false, error: message });
}

async function authenticateCaller(req: Request, res: JsonResponse): Promise<string | null> {
  if (req.method !== "POST") {
    sendJsonError(res, 405, "Método HTTP não permitido.");
    return null;
  }

  const enforceAppCheck = process.env.ENFORCE_APP_CHECK === "true";
  const appCheckToken = req.header("X-Firebase-AppCheck");
  if (appCheckToken) {
    try {
      await appCheck.verifyToken(appCheckToken);
    } catch {
      if (enforceAppCheck) {
        sendJsonError(res, 401, "Token App Check inválido.");
        return null;
      }
    }
  } else if (enforceAppCheck) {
    sendJsonError(res, 401, "App Check obrigatório neste ambiente.");
    return null;
  }

  const authHeader = req.header("Authorization") ?? "";
  const match = /^Bearer\s+(.+)$/i.exec(authHeader.trim());
  if (!match || !match[1]) {
    sendJsonError(res, 401, "Token de autenticação ausente.");
    return null;
  }

  try {
    const decoded = await auth.verifyIdToken(match[1], true);
    return decoded.uid;
  } catch {
    sendJsonError(res, 401, "Sessão inválida ou expirada.");
    return null;
  }
}

async function asaasFetch<T>(
  apiKey: string,
  path: string,
  method: "GET" | "POST",
  body?: unknown
): Promise<T> {
  const baseUrl = getAsaasBaseUrl(apiKey);
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers: {
      accept: "application/json",
      "content-type": "application/json",
      access_token: apiKey,
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
    redirect: "error",
  });

  const rawText = await response.text();
  if (!response.ok) {
    let gatewayDetail = `Erro HTTP ${response.status}`;
    try {
      const parsed = JSON.parse(rawText) as { errors?: Array<{ description?: string }> };
      const firstDesc = parsed.errors?.[0]?.description;
      if (firstDesc) {
        gatewayDetail = firstDesc.slice(0, 180);
      }
    } catch {
      // Keep status code message without leaking raw payload
    }
    throw new Error(gatewayDetail);
  }

  return JSON.parse(rawText) as T;
}

async function resolveOrCreateAsaasCustomer(
  apiKey: string,
  name: string,
  email: string,
  cleanCpf: string,
  phone?: string
): Promise<string> {
  const existing = await asaasFetch<{ data?: AsaasCustomerResponse[] }>(
    apiKey,
    `/customers?email=${encodeURIComponent(email)}`,
    "GET"
  );
  const foundId = existing.data?.[0]?.id;
  if (foundId) {
    return foundId;
  }

  const digitsPhone = phone ? digitsOnly(phone) : "";
  const created = await asaasFetch<AsaasCustomerResponse>(apiKey, "/customers", "POST", {
    name,
    email,
    cpfCnpj: cleanCpf,
    ...(digitsPhone.length >= 10 ? { mobilePhone: digitsPhone } : {}),
  });
  return created.id;
}

function buildCardDtos(
  method: PaymentMethodType,
  cardInput: CardInputPayload | null | undefined,
  fullName: string,
  email: string,
  cleanCpf: string
): {
  creditCard?: Record<string, string>;
  creditCardHolderInfo?: Record<string, string>;
  cardLast4: string | null;
} {
  if (method !== "CREDIT_CARD" || !cardInput) {
    return { cardLast4: null };
  }
  const cardNumber = digitsOnly(cardInput.number);
  const postalCode = digitsOnly(cardInput.postalCode);
  const phone = digitsOnly(cardInput.phone);
  const ccv = digitsOnly(cardInput.ccv);
  const expiryMonth = digitsOnly(cardInput.expiryMonth).padStart(2, "0").slice(0, 2);
  const expiryYear = digitsOnly(cardInput.expiryYear).slice(0, 4);

  if (cardNumber.length < 13 || cardNumber.length > 19 || ccv.length < 3 || ccv.length > 4) {
    throw new Error("Dados do cartão inválidos.");
  }

  return {
    creditCard: {
      holderName: String(cardInput.holderName ?? fullName).trim().slice(0, 120),
      number: cardNumber,
      expiryMonth,
      expiryYear,
      ccv,
    },
    creditCardHolderInfo: {
      name: fullName,
      email,
      cpfCnpj: cleanCpf,
      postalCode,
      addressNumber: String(cardInput.addressNumber ?? "S/N").trim().slice(0, 20) || "S/N",
      phone,
    },
    cardLast4: cardNumber.slice(-4),
  };
}

async function confirmOrderAndGrantEnrollments(
  uid: string,
  orderId: string,
  gatewayPaymentId: string
): Promise<void> {
  const userRef = db.collection("users").doc(uid);
  const orderRef = userRef.collection("orders").doc(orderId);

  await db.runTransaction(async (tx) => {
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) {
      throw new Error("Pedido não encontrado.");
    }
    const orderData = orderSnap.data() ?? {};
    const currentStatus = String(orderData.status ?? "PENDING");
    if (currentStatus === "CONFIRMED") {
      return;
    }

    const courseIds: string[] = Array.isArray(orderData.courseIds)
      ? orderData.courseIds.filter(isSafeId)
      : [];

    const courseSnapshots = await Promise.all(
      courseIds.map((cid) => tx.get(db.collection("courses").doc(cid)))
    );

    tx.update(orderRef, {
      status: "CONFIRMED",
      gatewayPaymentId,
      updatedAt: FieldValue.serverTimestamp(),
    });

    const enrolledTitles: string[] = [];
    for (const cSnap of courseSnapshots) {
      if (!cSnap.exists) continue;
      const cData = cSnap.data() ?? {};
      const courseId = cSnap.id;
      const courseTitle = String(cData.title ?? "Curso FUTURE").slice(0, 160);
      const courseCategory = String(cData.category ?? "INFORMATICA").slice(0, 40);
      const totalLessonsCount = Math.max(1, Number(cData.lessonCount ?? 1));
      enrolledTitles.push(courseTitle);

      const enrollRef = userRef.collection("enrollments").doc(courseId);
      tx.set(enrollRef, {
        userId: uid,
        courseId,
        courseTitle,
        courseCategory,
        sourceType: "PURCHASE",
        orderId,
        status: "ACTIVE",
        progressPercent: 0,
        completedLessonsCount: 0,
        totalLessonsCount,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    const notifRef = userRef.collection("notifications").doc();
    tx.set(notifRef, {
      userId: uid,
      title: "Compra aprovada e matrícula liberada!",
      body: `Seus cursos (${enrolledTitles.join(", ")}) já estão disponíveis em Minha Aprendizagem.`.slice(0, 500),
      category: "ENROLLMENT",
      read: false,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    const histRef = userRef.collection("activity_history").doc();
    tx.set(histRef, {
      userId: uid,
      type: "ENROLLMENT",
      title: "Matrícula liberada",
      details: enrolledTitles.join(", ").slice(0, 450),
      createdAt: FieldValue.serverTimestamp(),
    });
  });
}

export const createOrderCheckout = onRequest(
  { region: REGION, secrets: [ASAAS_API_KEY], cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const apiKey = ASAAS_API_KEY.value().trim();
    if (!apiKey) {
      sendJsonError(res, 503, "Gateway de pagamento não configurado no servidor.");
      return;
    }

    try {
      const body = (req.body ?? {}) as CreateOrderBody;
      const rawCourseIds = Array.isArray(body.courseIds) ? body.courseIds : [];
      const courseIds = Array.from(new Set(rawCourseIds.filter(isSafeId))).slice(0, 20);
      if (courseIds.length === 0) {
        sendJsonError(res, 400, "Selecione ao menos um curso válido.");
        return;
      }

      const paymentMethod = parsePaymentMethod(body.paymentMethod);
      if (!paymentMethod) {
        sendJsonError(res, 400, "Forma de pagamento inválida.");
        return;
      }

      const cleanCpf = digitsOnly(body.cpfCnpj);
      if (cleanCpf.length !== 11 && cleanCpf.length !== 14) {
        sendJsonError(res, 400, "Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido.");
        return;
      }

      const userSnap = await db.collection("users").doc(uid).get();
      if (!userSnap.exists) {
        sendJsonError(res, 400, "Complete seu cadastro antes de finalizar a compra.");
        return;
      }
      const userData = userSnap.data() ?? {};
      const minorAccount = Boolean(userData.minorAccount);
      const guardianConsentAccepted = Boolean(userData.guardianConsentAccepted);
      if (minorAccount && !guardianConsentAccepted) {
        sendJsonError(res, 403, "Conta de menor de 18 anos exige autorização do responsável (LGPD).");
        return;
      }

      const fullName = String(userData.fullName ?? "Aluno FUTURE").trim().slice(0, 120);
      const email = String(userData.email ?? "").trim().slice(0, 160);
      if (!email) {
        sendJsonError(res, 400, "E-mail do perfil inválido.");
        return;
      }

      const courseSnaps = await Promise.all(
        courseIds.map((id) => db.collection("courses").doc(id).get())
      );
      const validCourses = courseSnaps.filter((snap) => snap.exists && snap.data()?.published === true);
      if (validCourses.length !== courseIds.length) {
        sendJsonError(res, 400, "Um ou mais cursos selecionados não estão disponíveis.");
        return;
      }

      let serverTotalCents = 0;
      const courseTitles: string[] = [];
      for (const snap of validCourses) {
        const data = snap.data() ?? {};
        const priceCents = Number(data.priceCents ?? 0);
        const promoPriceCents =
          typeof data.promoPriceCents === "number" ? data.promoPriceCents : null;
        const effective =
          promoPriceCents !== null && promoPriceCents > 0 && promoPriceCents < priceCents
            ? promoPriceCents
            : priceCents;
        serverTotalCents += Math.max(0, Math.trunc(effective));
        courseTitles.push(String(data.title ?? "Curso").slice(0, 160));
      }

      const orderRef = db.collection("users").doc(uid).collection("orders").doc();
      const customerId = await resolveOrCreateAsaasCustomer(
        apiKey,
        fullName,
        email,
        cleanCpf,
        body.cardInput?.phone
      );

      const cardDtos = buildCardDtos(paymentMethod, body.cardInput, fullName, email, cleanCpf);
      const dueDate = futureDueDateIso(paymentMethod === "BOLETO" ? 3 : 1);

      const payment = await asaasFetch<AsaasPaymentResponse>(apiKey, "/payments", "POST", {
        customer: customerId,
        billingType: paymentMethod,
        value: Math.max(5.0, serverTotalCents / 100),
        dueDate,
        description: `FUTURE Cursos: ${courseTitles.join(", ")}`.slice(0, 200),
        externalReference: `order:${uid}:${orderRef.id}`,
        ...(cardDtos.creditCard ? { creditCard: cardDtos.creditCard } : {}),
        ...(cardDtos.creditCardHolderInfo
          ? { creditCardHolderInfo: cardDtos.creditCardHolderInfo }
          : {}),
      });

      let pixPayload: string | null = null;
      let pixEncodedImage: string | null = null;
      const boletoUrl: string | null = payment.bankSlipUrl ?? payment.invoiceUrl ?? null;
      let boletoIdentificationField: string | null = payment.identificationField ?? null;

      if (paymentMethod === "PIX") {
        try {
          const qr = await asaasFetch<{ payload?: string; encodedImage?: string }>(
            apiKey,
            `/payments/${encodeURIComponent(payment.id)}/pixQrCode`,
            "GET"
          );
          pixPayload = qr.payload ?? null;
          pixEncodedImage = qr.encodedImage ?? null;
        } catch {
          // Non-fatal if QR code takes a moment to render
        }
      } else if (paymentMethod === "BOLETO" && !boletoIdentificationField) {
        try {
          const line = await asaasFetch<{ identificationField?: string }>(
            apiKey,
            `/payments/${encodeURIComponent(payment.id)}/identificationField`,
            "GET"
          );
          boletoIdentificationField = line.identificationField ?? null;
        } catch {
          // Non-fatal
        }
      }

      const batch = db.batch();
      batch.set(orderRef, {
        userId: uid,
        courseIds,
        courseTitles,
        totalCents: serverTotalCents,
        paymentMethod,
        status: "PENDING",
        gatewayCustomerId: customerId,
        gatewayPaymentId: payment.id,
        ...(pixPayload ? { pixPayload } : {}),
        ...(pixEncodedImage ? { pixEncodedImage } : {}),
        ...(boletoUrl ? { boletoUrl } : {}),
        ...(boletoIdentificationField ? { boletoIdentificationField } : {}),
        ...(cardDtos.cardLast4 ? { cardLast4: cardDtos.cardLast4 } : {}),
        guardianAuthorized: !minorAccount || guardianConsentAccepted,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      batch.set(db.collection("users").doc(uid).collection("activity_history").doc(), {
        userId: uid,
        type: "PURCHASE",
        title: `Pedido gerado (${paymentMethod})`,
        details: courseTitles.join(", ").slice(0, 450),
        createdAt: FieldValue.serverTimestamp(),
      });
      await batch.commit();

      const confirmedImmediately = isPaymentConfirmedStatus(payment.status);
      if (confirmedImmediately) {
        await confirmOrderAndGrantEnrollments(uid, orderRef.id, payment.id);
      }

      res.status(200).json({
        ok: true,
        orderId: orderRef.id,
        persistedByBackend: true,
        customerId,
        paymentId: payment.id,
        confirmedImmediately,
        statusLabel: payment.status,
        pixPayload,
        pixEncodedImage,
        boletoUrl,
        boletoIdentificationField,
        cardLast4: cardDtos.cardLast4,
      });
    } catch (error) {
      const msg = error instanceof Error ? error.message : "Erro ao processar pagamento.";
      sendJsonError(res, 400, msg);
    }
  }
);

export const createSubscriptionCheckout = onRequest(
  { region: REGION, secrets: [ASAAS_API_KEY], cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const apiKey = ASAAS_API_KEY.value().trim();
    if (!apiKey) {
      sendJsonError(res, 503, "Gateway de pagamento não configurado no servidor.");
      return;
    }

    try {
      const body = (req.body ?? {}) as CreateSubscriptionBody;
      if (!isSafeId(body.planId)) {
        sendJsonError(res, 400, "Plano de assinatura inválido.");
        return;
      }

      const paymentMethod = parsePaymentMethod(body.paymentMethod);
      if (!paymentMethod) {
        sendJsonError(res, 400, "Forma de pagamento inválida.");
        return;
      }

      const cleanCpf = digitsOnly(body.cpfCnpj);
      if (cleanCpf.length !== 11 && cleanCpf.length !== 14) {
        sendJsonError(res, 400, "Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido.");
        return;
      }

      const [userSnap, planSnap] = await Promise.all([
        db.collection("users").doc(uid).get(),
        db.collection("subscription_plans").doc(body.planId.trim()).get(),
      ]);

      if (!userSnap.exists) {
        sendJsonError(res, 400, "Complete seu cadastro antes de assinar.");
        return;
      }
      const userData = userSnap.data() ?? {};
      const minorAccount = Boolean(userData.minorAccount);
      const guardianConsentAccepted = Boolean(userData.guardianConsentAccepted);
      if (minorAccount && !guardianConsentAccepted) {
        sendJsonError(res, 403, "Conta de menor de 18 anos exige autorização do responsável (LGPD).");
        return;
      }

      if (!planSnap.exists || planSnap.data()?.active !== true) {
        sendJsonError(res, 404, "Plano não encontrado ou inativo.");
        return;
      }

      const planData = planSnap.data() ?? {};
      const planName = String(planData.name ?? "Plano FUTURE").slice(0, 80);
      const billingCycle = planData.billingCycle === "ANNUAL" ? "ANNUAL" : "MONTHLY";
      const priceCents = Math.max(0, Math.trunc(Number(planData.priceCents ?? 0)));

      const fullName = String(userData.fullName ?? "Aluno FUTURE").trim().slice(0, 120);
      const email = String(userData.email ?? "").trim().slice(0, 160);
      const customerId = await resolveOrCreateAsaasCustomer(
        apiKey,
        fullName,
        email,
        cleanCpf,
        body.cardInput?.phone
      );

      const cardDtos = buildCardDtos(paymentMethod, body.cardInput, fullName, email, cleanCpf);
      const asaasCycle = billingCycle === "ANNUAL" ? "YEARLY" : "MONTHLY";

      const sub = await asaasFetch<AsaasSubscriptionResponse>(apiKey, "/subscriptions", "POST", {
        customer: customerId,
        billingType: paymentMethod,
        value: Math.max(5.0, priceCents / 100),
        nextDueDate: futureDueDateIso(1),
        cycle: asaasCycle,
        description: `Assinatura ${planName}`.slice(0, 200),
        externalReference: `sub:${uid}:${planSnap.id}`,
        ...(cardDtos.creditCard ? { creditCard: cardDtos.creditCard } : {}),
        ...(cardDtos.creditCardHolderInfo
          ? { creditCardHolderInfo: cardDtos.creditCardHolderInfo }
          : {}),
      });

      const activeImmediately = paymentMethod === "CREDIT_CARD" && sub.status === "ACTIVE";
      const durationDays = billingCycle === "ANNUAL" ? 365 : 30;
      const expiresAtMillis = Date.now() + durationDays * 24 * 3600 * 1000;

      const userRef = db.collection("users").doc(uid);
      const batch = db.batch();
      batch.set(userRef.collection("subscriptions").doc("current"), {
        userId: uid,
        planId: planSnap.id,
        planName,
        billingCycle,
        priceCents,
        paymentMethod,
        status: activeImmediately ? "ACTIVE" : "PENDING",
        gatewayPaymentId: sub.id,
        expiresAtMillis,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      if (activeImmediately) {
        batch.set(userRef.collection("notifications").doc(), {
          userId: uid,
          title: `Assinatura ${planName} ativada!`,
          body: "Você já pode acessar todos os cursos incluídos no seu plano.",
          category: "SUBSCRIPTION",
          read: false,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
      await batch.commit();

      res.status(200).json({
        ok: true,
        orderId: "current",
        persistedByBackend: true,
        customerId,
        paymentId: sub.id,
        confirmedImmediately: activeImmediately,
        statusLabel: sub.status,
        cardLast4: cardDtos.cardLast4,
      });
    } catch (error) {
      const msg = error instanceof Error ? error.message : "Erro ao criar assinatura.";
      sendJsonError(res, 400, msg);
    }
  }
);

export const pollOrderStatus = onRequest(
  { region: REGION, secrets: [ASAAS_API_KEY], cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const apiKey = ASAAS_API_KEY.value().trim();
    if (!apiKey) {
      sendJsonError(res, 503, "Gateway de pagamento não configurado no servidor.");
      return;
    }

    try {
      const body = (req.body ?? {}) as PollOrderBody;
      if (!isSafeId(body.orderId)) {
        sendJsonError(res, 400, "Pedido inválido.");
        return;
      }
      const orderId = body.orderId.trim();
      const orderSnap = await db.collection("users").doc(uid).collection("orders").doc(orderId).get();
      if (!orderSnap.exists) {
        sendJsonError(res, 404, "Pedido não encontrado.");
        return;
      }

      const orderData = orderSnap.data() ?? {};
      const gatewayPaymentId = String(orderData.gatewayPaymentId ?? "").trim();
      if (!gatewayPaymentId) {
        sendJsonError(res, 400, "Pedido sem identificador do gateway.");
        return;
      }

      if (orderData.status === "CONFIRMED") {
        res.status(200).json({ ok: true, confirmed: true, rawStatus: "CONFIRMED" });
        return;
      }

      const payment = await asaasFetch<AsaasPaymentResponse>(
        apiKey,
        `/payments/${encodeURIComponent(gatewayPaymentId)}`,
        "GET"
      );

      const confirmed = isPaymentConfirmedStatus(payment.status);
      if (confirmed) {
        await confirmOrderAndGrantEnrollments(uid, orderId, gatewayPaymentId);
      }

      res.status(200).json({
        ok: true,
        confirmed,
        rawStatus: payment.status,
      });
    } catch (error) {
      const msg = error instanceof Error ? error.message : "Falha ao consultar status.";
      sendJsonError(res, 400, msg);
    }
  }
);

function constantTimeTokenMatch(provided: string, expected: string): boolean {
  const a = Buffer.from(provided, "utf8");
  const b = Buffer.from(expected, "utf8");
  if (a.length !== b.length || a.length === 0) return false;
  return crypto.timingSafeEqual(a, b);
}

export const asaasWebhook = onRequest(
  { region: REGION, secrets: [ASAAS_WEBHOOK_TOKEN], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ ok: false });
      return;
    }

    const expectedToken = ASAAS_WEBHOOK_TOKEN.value().trim();
    const providedToken = req.header("asaas-access-token") ?? "";
    if (!constantTimeTokenMatch(providedToken, expectedToken)) {
      res.status(401).json({ ok: false, error: "Webhook não autorizado." });
      return;
    }

    const event = String(req.body?.event ?? "");
    const paymentId = String(req.body?.payment?.id ?? "").trim();
    const subscriptionId = String(req.body?.payment?.subscription ?? "").trim();

    if (!paymentId && !subscriptionId) {
      res.status(200).json({ ok: true, ignored: true });
      return;
    }

    if (paymentId && (event === "PAYMENT_CONFIRMED" || event === "PAYMENT_RECEIVED")) {
      const ordersQuery = await db
        .collectionGroup("orders")
        .where("gatewayPaymentId", "==", paymentId)
        .limit(1)
        .get();

      if (!ordersQuery.empty) {
        const docSnap = ordersQuery.docs[0];
        const uid = docSnap.ref.parent.parent?.id;
        if (uid) {
          await confirmOrderAndGrantEnrollments(uid, docSnap.id, paymentId);
        }
      }
    } else if (
      paymentId &&
      (event === "PAYMENT_OVERDUE" || event === "PAYMENT_REFUNDED" || event === "PAYMENT_DELETED")
    ) {
      const nextStatus =
        event === "PAYMENT_OVERDUE"
          ? "OVERDUE"
          : event === "PAYMENT_REFUNDED"
            ? "REFUNDED"
            : "CANCELLED";
      const ordersQuery = await db
        .collectionGroup("orders")
        .where("gatewayPaymentId", "==", paymentId)
        .limit(1)
        .get();
      if (!ordersQuery.empty) {
        await ordersQuery.docs[0].ref.update({
          status: nextStatus,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
    }

    if (subscriptionId) {
      const subQuery = await db
        .collectionGroup("subscriptions")
        .where("gatewayPaymentId", "==", subscriptionId)
        .limit(1)
        .get();
      if (!subQuery.empty) {
        const subDoc = subQuery.docs[0];
        if (event === "PAYMENT_CONFIRMED" || event === "PAYMENT_RECEIVED") {
          const cycle = subDoc.data()?.billingCycle === "ANNUAL" ? 365 : 30;
          await subDoc.ref.update({
            status: "ACTIVE",
            expiresAtMillis: Date.now() + cycle * 24 * 3600 * 1000,
            updatedAt: FieldValue.serverTimestamp(),
          });
        } else if (event === "PAYMENT_OVERDUE") {
          await subDoc.ref.update({
            status: "OVERDUE",
            updatedAt: FieldValue.serverTimestamp(),
          });
        }
      }
    }

    res.status(200).json({ ok: true });
  }
);

const PROFANE_WORDS = [
  "porra", "caralho", "puta", "merda", "bosta", "fdp", "arrombado", "arrombada",
  "cuzao", "cusao", "otario", "otaria", "babaca", "idiota", "imbecil",
  "burro", "vagabundo", "vagabunda", "piranha", "viado", "bicha",
  "desgraca", "corno", "pau no cu", "vai se foder", "foda-se", "fodase",
  "macaco", "crioulo", "retardado", "fuck", "shit", "bitch", "asshole",
  "motherfucker", "nigger", "faggot"
];

function normalizeForModeration(raw: string): string {
  return raw
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/@/g, "a")
    .replace(/4/g, "a")
    .replace(/3/g, "e")
    .replace(/[1!]/g, "i")
    .replace(/0/g, "o")
    .replace(/[$5]/g, "s")
    .replace(/7/g, "t");
}

function serverModerateText(text: string): { allowed: boolean; reason?: string; violationType?: string } {
  const trimmed = text.trim();
  if (!trimmed) return { allowed: true };
  if (/https?:\/\/|www\.|\b[a-z0-9-]+\.(com|net|org|br|io|edu|gov|me|app)\b/i.test(trimmed)) {
    return { allowed: false, reason: "Links externos não são permitidos.", violationType: "LINK" };
  }
  if (/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/.test(trimmed)) {
    return { allowed: false, reason: "E-mails não são permitidos.", violationType: "EMAIL" };
  }
  const compactDigits = trimmed.replace(/[\s().-]/g, "");
  if (/(?:\+?55)?\d{8,13}/.test(compactDigits) || /\b\d{4,5}[-\s]?\d{4}\b/.test(trimmed)) {
    return { allowed: false, reason: "Telefones ou contatos externos não são permitidos.", violationType: "PHONE" };
  }
  const normalized = normalizeForModeration(trimmed);
  const compact = normalized.replace(/[^a-z]/g, "");
  for (const term of PROFANE_WORDS) {
    const clean = term.replace(/\s+/g, "");
    if (normalized.includes(term) || compact.includes(clean)) {
      return { allowed: false, reason: "Linguagem ofensiva bloqueada pela moderação.", violationType: "PROFANITY" };
    }
  }
  return { allowed: true };
}

function detectImageMagicBytes(buf: Buffer): "jpeg" | "png" | "gif" | "webp" | null {
  if (buf.length < 12) return null;
  if (buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) return "jpeg";
  if (buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47) return "png";
  if (buf[0] === 0x47 && buf[1] === 0x49 && buf[2] === 0x46 && buf[3] === 0x38) return "gif";
  if (buf.subarray(0, 4).toString("ascii") === "RIFF" && buf.subarray(8, 12).toString("ascii") === "WEBP") return "webp";
  return null;
}

export const moderateContent = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;
    const text = typeof req.body?.text === "string" ? req.body.text : "";
    const result = serverModerateText(text);
    res.status(200).json({ ok: true, ...result });
  }
);

export const verifyChatImage = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const dataUri = typeof req.body?.dataUri === "string" ? req.body.dataUri.trim() : "";
    const match = /^data:image\/(jpeg|png|webp|gif);base64,([A-Za-z0-9+/=]+)$/i.exec(dataUri);
    if (!match) {
      sendJsonError(res, 400, "Formato de imagem não suportado.");
      return;
    }

    const buffer = Buffer.from(match[2], "base64");
    const detected = detectImageMagicBytes(buffer);
    if (!detected) {
      sendJsonError(res, 400, "Assinatura binária da imagem inválida.");
      return;
    }

    // Optional Cloud Vision SafeSearch verification if configured via server env secret
    const visionKey = process.env.CLOUD_VISION_API_KEY?.trim();
    if (visionKey) {
      try {
        const visionResp = await fetch(
          `https://vision.googleapis.com/v1/images:annotate?key=${encodeURIComponent(visionKey)}`,
          {
            method: "POST",
            headers: { "content-type": "application/json" },
            body: JSON.stringify({
              requests: [{
                image: { content: match[2] },
                features: [{ type: "SAFE_SEARCH_DETECTION" }]
              }]
            })
          }
        );
        if (visionResp.ok) {
          const visionJson = await visionResp.json() as {
            responses?: Array<{
              safeSearchAnnotation?: {
                adult?: string;
                violence?: string;
                racy?: string;
              };
            }>;
          };
          const ss = visionJson.responses?.[0]?.safeSearchAnnotation;
          const unsafeLevels = new Set(["LIKELY", "VERY_LIKELY"]);
          if (
            (ss?.adult && unsafeLevels.has(ss.adult)) ||
            (ss?.violence && unsafeLevels.has(ss.violence)) ||
            (ss?.racy && unsafeLevels.has(ss.racy))
          ) {
            res.status(400).json({ ok: false, verified: false, error: "Imagem bloqueada pela verificação automática de segurança." });
            return;
          }
        }
      } catch {
        // Non-fatal fallback to verified magic-byte inspection
      }
    }

    res.status(200).json({ ok: true, verified: true, format: detected, sizeBytes: buffer.length });
  }
);

export const lockCertificateName = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const rawName = typeof req.body?.fullName === "string" ? req.body.fullName : "";
    const cleanName = rawName.trim().replace(/\s+/g, " ");
    if (cleanName.length < 4 || !cleanName.includes(" ") || cleanName.length > 120) {
      sendJsonError(res, 400, "Informe nome e sobrenome completos (4 a 120 caracteres).");
      return;
    }

    const userRef = db.collection("users").doc(uid);
    try {
      await db.runTransaction(async (tx) => {
        const snap = await tx.get(userRef);
        if (!snap.exists) {
          throw new Error("Perfil de usuário não encontrado.");
        }
        if (snap.data()?.certificateNameConfirmed === true) {
          throw new Error("Nome oficial do certificado já confirmado anteriormente.");
        }
        tx.update(userRef, {
          certificateFullName: cleanName,
          certificateNameConfirmed: true,
          certificateNameConfirmedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      });
      res.status(200).json({ ok: true, certificateFullName: cleanName });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Erro ao confirmar nome.";
      sendJsonError(res, 400, msg);
    }
  }
);

export const recordLessonAttendance = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const courseId = req.body?.courseId;
    const lessonId = req.body?.lessonId;
    const lessonTitle = typeof req.body?.lessonTitle === "string" ? req.body.lessonTitle.trim().slice(0, 160) : "Aula";
    const deltaSecondsRaw = Number(req.body?.deltaSeconds ?? 0);
    if (!isSafeId(courseId) || !isSafeId(lessonId)) {
      sendJsonError(res, 400, "Identificador de curso ou aula inválido.");
      return;
    }
    const deltaSeconds = Math.max(1, Math.min(120, Math.trunc(deltaSecondsRaw)));
    const docKey = `${courseId}_${lessonId}`;
    const userRef = db.collection("users").doc(uid);
    const attRef = userRef.collection("lesson_attendance").doc(docKey);

    try {
      const result = await db.runTransaction(async (tx) => {
        const snap = await tx.get(attRef);
        const prevSeconds = snap.exists ? Math.max(0, Number(snap.data()?.attendedSeconds ?? 0)) : 0;
        const nextSeconds = Math.min(86400, prevSeconds + deltaSeconds);
        const attendanceStatus = nextSeconds > 3600 ? "PRESENT" : "ABSENT";
        if (!snap.exists) {
          tx.set(attRef, {
            userId: uid,
            courseId,
            lessonId,
            lessonTitle,
            attendedSeconds: nextSeconds,
            attendanceStatus,
            createdAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          });
        } else {
          tx.update(attRef, {
            lessonTitle,
            attendedSeconds: nextSeconds,
            attendanceStatus,
            updatedAt: FieldValue.serverTimestamp(),
          });
        }
        return { attendedSeconds: nextSeconds, attendanceStatus };
      });
      res.status(200).json({ ok: true, ...result });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Erro ao registrar frequência.";
      sendJsonError(res, 400, msg);
    }
  }
);
