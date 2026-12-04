import * as crypto from "node:crypto";
import { initializeApp, getApps } from "firebase-admin/app";
import { getAppCheck } from "firebase-admin/app-check";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, Timestamp, getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { defineSecret } from "firebase-functions/params";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { onRequest } from "firebase-functions/v2/https";
import type { Request } from "firebase-functions/v2/https";

interface JsonResponse {
  status(code: number): { json(body: unknown): void };
}

const DATABASE_ID = "(default)";
const REGION = "southamerica-east1";
const PACKAGE_NAME = "com.aistudio.futureedu.brkxmq";
const ROOT_ADMIN_EMAIL = "danielwilliandasilva@gmail.com";
const SAFE_ID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;

const ASAAS_API_KEY = defineSecret("ASAAS_API_KEY");
const ASAAS_WEBHOOK_TOKEN = defineSecret("ASAAS_WEBHOOK_TOKEN");

const app = getApps().length > 0 ? getApps()[0] : initializeApp();
const db = getFirestore(app, DATABASE_ID);
const auth = getAuth(app);
const appCheck = getAppCheck(app);
const messaging = getMessaging(app);

type PaymentMethodType = "PIX" | "CREDIT_CARD" | "BOLETO";

interface AuthCallerContext {
  uid: string;
  email: string;
  emailVerified: boolean;
  signInProvider: string;
  isAdmin: boolean;
}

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
  couponCode?: unknown;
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

async function authenticateCallerFull(
  req: Request,
  res: JsonResponse
): Promise<AuthCallerContext | null> {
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
    const uid = decoded.uid;
    const email = typeof decoded.email === "string" ? decoded.email.trim().toLowerCase() : "";
    const emailVerified = decoded.email_verified === true;
    const signInProvider =
      typeof decoded.firebase?.sign_in_provider === "string"
        ? decoded.firebase.sign_in_provider
        : "";

    let isAdmin = false;
    if (signInProvider === "google.com") {
      const adminDoc = await db.collection("admins").doc(uid).get();
      if (adminDoc.exists) {
        isAdmin = true;
      } else if (emailVerified && email) {
        if (email === ROOT_ADMIN_EMAIL) {
          isAdmin = true;
        } else {
          const emailDoc = await db.collection("admin_emails").doc(email).get();
          isAdmin = emailDoc.exists;
        }
      }
    }

    return { uid, email, emailVerified, signInProvider, isAdmin };
  } catch {
    sendJsonError(res, 401, "Sessão inválida ou expirada.");
    return null;
  }
}

async function authenticateCaller(req: Request, res: JsonResponse): Promise<string | null> {
  const ctx = await authenticateCallerFull(req, res);
  return ctx?.uid ?? null;
}

async function sendFcmToUser(
  uid: string,
  title: string,
  body: string,
  data: Record<string, string>
): Promise<void> {
  try {
    const tokensSnap = await db.collection("users").doc(uid).collection("fcm_tokens").get();
    if (tokensSnap.empty) return;
    const tokens = tokensSnap.docs
      .map((d) => String(d.data()?.token ?? d.id).trim())
      .filter((t) => t.length >= 20);
    if (tokens.length === 0) return;

    const response = await messaging.sendEachForMulticast({
      tokens,
      notification: {
        title: title.slice(0, 120),
        body: body.slice(0, 300),
      },
      data,
      android: {
        priority: "high",
        notification: {
          channelId: data.channelId || "future_activities",
        },
      },
    });

    const invalidRefs: FirebaseFirestore.DocumentReference[] = [];
    response.responses.forEach((resp, idx) => {
      if (!resp.success) {
        const code = resp.error?.code ?? "";
        if (
          code === "messaging/registration-token-not-registered" ||
          code === "messaging/invalid-registration-token"
        ) {
          const docMatch = tokensSnap.docs[idx];
          if (docMatch) invalidRefs.push(docMatch.ref);
        }
      }
    });
    if (invalidRefs.length > 0) {
      const batch = db.batch();
      invalidRefs.forEach((ref) => batch.delete(ref));
      await batch.commit();
    }
  } catch {
    // Non-fatal push delivery error
  }
}

export const onUserNotificationCreated = onDocumentCreated(
  {
    document: "users/{userId}/notifications/{notifId}",
    region: REGION,
    database: DATABASE_ID,
  },
  async (event) => {
    const uid = event.params.userId;
    const data = event.data?.data();
    if (!uid || !data) return;

    const userSnap = await db.collection("users").doc(uid).get();
    if (userSnap.exists) {
      const profile = userSnap.data() ?? {};
      if (profile.notificationsEnabled === false) return;
      const category = String(data.category ?? "ADMIN");
      const title = String(data.title ?? "");
      if (
        profile.promoNotificationsEnabled === false &&
        category === "ADMIN" &&
        title.toLowerCase().includes("novidade")
      ) {
        return;
      }
    }

    const category = String(data.category ?? "ADMIN");
    const channelId =
      category === "SUPPORT"
        ? "future_messages"
        : category === "ADMIN"
          ? "future_announcements"
          : "future_activities";

    await sendFcmToUser(uid, String(data.title ?? "FUTURE"), String(data.body ?? ""), {
      targetRoute: String(data.targetRoute ?? ""),
      notificationId: event.params.notifId,
      category,
      channelId,
    });
  }
);

export const onSupportMessageCreated = onDocumentCreated(
  {
    document: "support_tickets/{ticketId}/messages/{messageId}",
    region: REGION,
    database: DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const ticketId = event.params.ticketId;
    const ownerId = String(data.ticketOwnerId ?? "");
    const fromAdmin = data.fromAdmin === true;
    const senderName = String(data.senderName ?? (fromAdmin ? "Equipe FUTURE" : "Aluno FUTURE"));
    const body = String(data.text ?? "").trim() || "[Imagem enviada no chamado]";

    if (fromAdmin && ownerId) {
      await sendFcmToUser(ownerId, `Resposta do Atendimento • ${senderName}`, body, {
        targetRoute: `support/${ticketId}/${ownerId}`,
        category: "SUPPORT",
        channelId: "future_messages",
      });
    } else if (!fromAdmin) {
      const targetAdminUids = new Set<string>();
      const adminsSnap = await db.collection("admins").get();
      adminsSnap.docs.forEach((d) => targetAdminUids.add(d.id));
      try {
        const rootAdminUser = await auth.getUserByEmail(ROOT_ADMIN_EMAIL);
        targetAdminUids.add(rootAdminUser.uid);
      } catch {
        // Ignore if root admin hasn't signed up yet
      }
      await Promise.all(
        Array.from(targetAdminUids).map((adminUid) =>
          sendFcmToUser(adminUid, `Chamado de ${senderName}`, body, {
            targetRoute: "admin/7",
            category: "SUPPORT",
            channelId: "future_messages",
          })
        )
      );
    }
  }
);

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

async function resolveDiscountCoupon(
  rawCode: unknown,
  subtotalCents: number
): Promise<{ code: string; discountCents: number; discountPercent: number; ref: FirebaseFirestore.DocumentReference } | null> {
  const code = typeof rawCode === "string" ? rawCode.trim().toUpperCase() : "";
  if (!code) return null;
  if (!SAFE_ID_REGEX.test(code)) {
    throw new Error("Código de cupom inválido.");
  }
  const couponRef = db.collection("coupons").doc(code);
  const couponSnap = await couponRef.get();
  if (!couponSnap.exists) {
    throw new Error("Cupom de desconto não encontrado.");
  }
  const cData = couponSnap.data() ?? {};
  if (cData.active !== true) {
    throw new Error("Este cupom está inativo.");
  }
  const expiresAtMillis = typeof cData.expiresAtMillis === "number" ? cData.expiresAtMillis : 0;
  if (expiresAtMillis > 0 && Date.now() > expiresAtMillis) {
    throw new Error("Este cupom expirou.");
  }
  const maxUses = typeof cData.maxUses === "number" ? cData.maxUses : 0;
  const usedCount = typeof cData.usedCount === "number" ? cData.usedCount : 0;
  if (maxUses > 0 && usedCount >= maxUses) {
    throw new Error("Este cupom atingiu o limite máximo de utilizações.");
  }

  const discountPercent = Math.max(0, Math.min(95, Math.trunc(Number(cData.discountPercent ?? 0))));
  const fixedDiscountCents = Math.max(0, Math.trunc(Number(cData.discountCents ?? 0)));
  const percentSavings = discountPercent > 0 ? Math.round((subtotalCents * discountPercent) / 100) : 0;
  const rawSavings = Math.max(percentSavings, fixedDiscountCents);
  const maxAllowedDiscount = Math.max(0, subtotalCents - 500);
  const discountCents = Math.min(rawSavings, maxAllowedDiscount);

  return { code, discountCents, discountPercent, ref: couponRef };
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

export const validateCoupon = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;
    try {
      const subtotalCents = Math.max(0, Math.trunc(Number(req.body?.subtotalCents ?? 0)));
      const resolved = await resolveDiscountCoupon(req.body?.couponCode, subtotalCents);
      if (!resolved) {
        sendJsonError(res, 400, "Informe um cupom válido.");
        return;
      }
      res.status(200).json({
        ok: true,
        code: resolved.code,
        discountPercent: resolved.discountPercent,
        discountCents: resolved.discountCents,
        finalCents: Math.max(0, subtotalCents - resolved.discountCents),
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Cupom inválido.";
      sendJsonError(res, 400, msg);
    }
  }
);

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

      let subtotalCents = 0;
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
        subtotalCents += Math.max(0, Math.trunc(effective));
        courseTitles.push(String(data.title ?? "Curso").slice(0, 160));
      }

      const appliedCoupon = await resolveDiscountCoupon(body.couponCode, subtotalCents);
      const serverTotalCents = Math.max(
        500,
        subtotalCents - (appliedCoupon ? appliedCoupon.discountCents : 0)
      );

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
        ...(appliedCoupon
          ? {
              couponCode: appliedCoupon.code,
              discountCents: appliedCoupon.discountCents,
            }
          : {}),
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
      if (appliedCoupon) {
        batch.update(appliedCoupon.ref, {
          usedCount: FieldValue.increment(1),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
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

export const requestOrderRefund = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    try {
      const orderId = req.body?.orderId;
      const reason = typeof req.body?.reason === "string" ? req.body.reason.trim().slice(0, 600) : "";
      if (!isSafeId(orderId)) {
        sendJsonError(res, 400, "Identificador de pedido inválido.");
        return;
      }
      if (reason.length < 5) {
        sendJsonError(res, 400, "Descreva brevemente o motivo do cancelamento/reembolso.");
        return;
      }

      const orderSnap = await db.collection("users").doc(uid).collection("orders").doc(orderId).get();
      if (!orderSnap.exists) {
        sendJsonError(res, 404, "Pedido não encontrado.");
        return;
      }
      const orderData = orderSnap.data() ?? {};
      if (orderData.status !== "CONFIRMED") {
        sendJsonError(res, 400, "Somente pedidos confirmados podem ser reembolsados.");
        return;
      }

      const createdTs = orderData.createdAt instanceof Timestamp ? orderData.createdAt.toMillis() : Date.now();
      const sevenDaysPlusGraceMs = (7 * 24 + 6) * 60 * 60 * 1000;
      if (Date.now() - createdTs > sevenDaysPlusGraceMs) {
        sendJsonError(res, 400, "O prazo legal de 7 dias para arrependimento (CDC Art. 49) já expirou para este pedido.");
        return;
      }

      const reqRef = db.collection("refund_requests").doc(orderId);
      const existingReq = await reqRef.get();
      if (existingReq.exists) {
        sendJsonError(res, 400, "Já existe uma solicitação de reembolso registrada para este pedido.");
        return;
      }

      const userSnap = await db.collection("users").doc(uid).get();
      const userName = String(userSnap.data()?.fullName ?? "Aluno FUTURE").slice(0, 120);

      await reqRef.set({
        orderId,
        userId: uid,
        userName,
        totalCents: Number(orderData.totalCents ?? 0),
        courseTitles: Array.isArray(orderData.courseTitles) ? orderData.courseTitles : [],
        gatewayPaymentId: String(orderData.gatewayPaymentId ?? ""),
        paymentMethod: String(orderData.paymentMethod ?? "PIX"),
        reason,
        status: "PENDING",
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

      res.status(200).json({ ok: true, requestId: orderId });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Erro ao solicitar reembolso.";
      sendJsonError(res, 400, msg);
    }
  }
);

export const processOrderRefund = onRequest(
  { region: REGION, secrets: [ASAAS_API_KEY], cors: false },
  async (req, res) => {
    const caller = await authenticateCallerFull(req, res);
    if (!caller) return;
    if (!caller.isAdmin) {
      sendJsonError(res, 403, "Acesso restrito ao administrador verificado.");
      return;
    }

    try {
      const requestId = req.body?.requestId;
      const action = req.body?.action === "REJECT" ? "REJECT" : "APPROVE";
      const adminNotes = typeof req.body?.adminNotes === "string" ? req.body.adminNotes.trim().slice(0, 600) : "";

      if (!isSafeId(requestId)) {
        sendJsonError(res, 400, "Solicitação inválida.");
        return;
      }

      const reqRef = db.collection("refund_requests").doc(requestId);
      const reqSnap = await reqRef.get();
      if (!reqSnap.exists) {
        sendJsonError(res, 404, "Solicitação não encontrada.");
        return;
      }
      const reqData = reqSnap.data() ?? {};
      const targetUid = String(reqData.userId ?? "");
      const orderId = String(reqData.orderId ?? requestId);
      const gatewayPaymentId = String(reqData.gatewayPaymentId ?? "");

      if (action === "APPROVE") {
        const apiKey = ASAAS_API_KEY.value().trim();
        if (apiKey && gatewayPaymentId && !gatewayPaymentId.startsWith("GPA.")) {
          try {
            await asaasFetch(
              apiKey,
              `/payments/${encodeURIComponent(gatewayPaymentId)}/refund`,
              "POST",
              { description: `Reembolso CDC Art. 49 — Pedido ${orderId}` }
            );
          } catch (err) {
            const msg = err instanceof Error ? err.message : "Gateway recusou o estorno.";
            sendJsonError(res, 400, `Falha ao estornar no Asaas: ${msg}`);
            return;
          }
        }

        const orderRef = db.collection("users").doc(targetUid).collection("orders").doc(orderId);
        const orderSnap = await orderRef.get();
        const batch = db.batch();
        batch.update(reqRef, {
          status: "APPROVED",
          adminNotes: adminNotes || "Reembolso aprovado e matrícula revogada.",
          processedBy: caller.email || caller.uid,
          updatedAt: FieldValue.serverTimestamp(),
        });
        if (orderSnap.exists) {
          batch.update(orderRef, {
            status: "REFUNDED",
            updatedAt: FieldValue.serverTimestamp(),
          });
          const courseIds: string[] = Array.isArray(orderSnap.data()?.courseIds)
            ? orderSnap.data()?.courseIds.filter(isSafeId)
            : [];
          for (const cid of courseIds) {
            const enrRef = db.collection("users").doc(targetUid).collection("enrollments").doc(cid);
            batch.update(enrRef, {
              status: "REVOKED",
              updatedAt: FieldValue.serverTimestamp(),
            });
          }
        }
        batch.set(db.collection("users").doc(targetUid).collection("notifications").doc(), {
          userId: targetUid,
          title: "Reembolso aprovado",
          body: `Seu reembolso referente ao pedido ${orderId} foi processado com sucesso.`,
          category: "PURCHASE",
          read: false,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        batch.set(db.collection("admin_audit_logs").doc(), {
          adminEmail: caller.email,
          action: "REFUND_APPROVED",
          targetId: orderId,
          details: `Reembolso aprovado para ${targetUid}`,
          createdAt: FieldValue.serverTimestamp(),
        });
        await batch.commit();
      } else {
        const batch = db.batch();
        batch.update(reqRef, {
          status: "REJECTED",
          adminNotes: adminNotes || "Solicitação não atendida.",
          processedBy: caller.email || caller.uid,
          updatedAt: FieldValue.serverTimestamp(),
        });
        batch.set(db.collection("users").doc(targetUid).collection("notifications").doc(), {
          userId: targetUid,
          title: "Atualização sobre solicitação de reembolso",
          body: adminNotes || "Entre em contato pelo Suporte para mais informações.",
          category: "SUPPORT",
          read: false,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        batch.set(db.collection("admin_audit_logs").doc(), {
          adminEmail: caller.email,
          action: "REFUND_REJECTED",
          targetId: orderId,
          details: adminNotes || `Reembolso negado para ${targetUid}`,
          createdAt: FieldValue.serverTimestamp(),
        });
        await batch.commit();
      }

      res.status(200).json({ ok: true, status: action === "APPROVE" ? "APPROVED" : "REJECTED" });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Erro ao processar reembolso.";
      sendJsonError(res, 400, msg);
    }
  }
);

export const validateCertificatePublic = onRequest(
  { region: REGION, cors: true },
  async (req, res) => {
    try {
      if (req.query.mode === "platform") {
        const cfgSnap = await db.collection("platform_config").doc("settings").get();
        const cfg = cfgSnap.exists ? (cfgSnap.data() ?? {}) : {};
        res.status(200).json({
          ok: true,
          platform: {
            institutionName: String(cfg.institutionName ?? "FUTURE Educação Tecnológica"),
            institutionCnpj: String(cfg.institutionCnpj ?? ""),
            supportEmail: String(cfg.supportEmail ?? ""),
            dpoEmail: String(cfg.dpoEmail ?? ""),
          },
        });
        return;
      }

      const rawCode =
        typeof req.query.code === "string"
          ? req.query.code
          : typeof req.body?.code === "string"
            ? req.body.code
            : "";
      const code = rawCode.trim().toUpperCase();
      if (!isSafeId(code)) {
        sendJsonError(res, 400, "Código de certificado inválido.");
        return;
      }

      const [certSnap, cfgSnap] = await Promise.all([
        db.collection("certificate_validations").doc(code).get(),
        db.collection("platform_config").doc("settings").get(),
      ]);

      if (!certSnap.exists) {
        res.status(404).json({ ok: false, error: "Certificado não localizado com este código." });
        return;
      }

      const certData = certSnap.data() ?? {};
      const cfg = cfgSnap.exists ? (cfgSnap.data() ?? {}) : {};
      const workloadHours = Number(certData.workloadHours ?? 0);
      const workloadMinutes = Number(certData.workloadMinutes ?? workloadHours * 60);
      const h = Math.floor(workloadMinutes / 60);
      const m = workloadMinutes % 60;
      const workloadLabel =
        h === 0 ? `${m} minutos` : m === 0 ? `${h} horas` : `${h}h ${m}min`;

      res.status(200).json({
        ok: true,
        certificate: {
          code: String(certData.code ?? code),
          studentDisplayName: String(certData.studentDisplayName ?? ""),
          courseTitle: String(certData.courseTitle ?? ""),
          workloadHours,
          workloadLabel,
          issuedAtLabel: String(certData.issuedAtLabel ?? ""),
          valid: certData.valid === true,
          institutionName: String(cfg.institutionName ?? "FUTURE Educação Tecnológica"),
        },
      });
    } catch {
      sendJsonError(res, 500, "Falha ao validar certificado.");
    }
  }
);

export const requestParentalConsent = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;
    try {
      const userSnap = await db.collection("users").doc(uid).get();
      if (!userSnap.exists) {
        sendJsonError(res, 404, "Perfil não encontrado.");
        return;
      }
      const userData = userSnap.data() ?? {};
      const token = crypto.randomBytes(16).toString("hex");
      const cfgSnap = await db.collection("platform_config").doc("settings").get();
      const baseUrl = String(cfgSnap.data()?.publicWebUrl ?? "https://future-3ccdc.web.app")
        .trim()
        .replace(/\/+$/, "");

      await db.collection("parental_consents").doc(token).set({
        token,
        userId: uid,
        studentName: String(userData.fullName ?? ""),
        guardianName: String(userData.guardianName ?? ""),
        guardianEmail: String(userData.guardianEmail ?? ""),
        status: "PENDING",
        expiresAtMillis: Date.now() + 7 * 24 * 60 * 60 * 1000,
        createdAt: FieldValue.serverTimestamp(),
      });

      res.status(200).json({
        ok: true,
        token,
        approvalUrl: `${baseUrl}/aprovacao-responsavel.html?token=${token}`,
      });
    } catch {
      sendJsonError(res, 500, "Falha ao gerar link de aprovação parental.");
    }
  }
);

export const confirmParentalConsent = onRequest(
  { region: REGION, cors: true },
  async (req, res) => {
    if (req.method !== "POST") {
      sendJsonError(res, 405, "Método HTTP não permitido.");
      return;
    }
    try {
      const token = String(req.body?.token ?? "").trim();
      const guardianName = String(req.body?.guardianName ?? "").trim().slice(0, 120);
      const guardianEmail = String(req.body?.guardianEmail ?? "").trim().toLowerCase().slice(0, 160);
      if (!/^[a-f0-9]{16,64}$/i.test(token)) {
        sendJsonError(res, 400, "Token de autorização inválido.");
        return;
      }
      if (guardianName.length < 3 || !guardianEmail.includes("@")) {
        sendJsonError(res, 400, "Informe o nome e e-mail válidos do responsável legal.");
        return;
      }

      const ref = db.collection("parental_consents").doc(token);
      const snap = await ref.get();
      if (!snap.exists) {
        sendJsonError(res, 404, "Token não encontrado.");
        return;
      }
      const data = snap.data() ?? {};
      if (Number(data.expiresAtMillis ?? 0) < Date.now()) {
        sendJsonError(res, 400, "Este link de autorização expirou. Gere um novo no aplicativo.");
        return;
      }

      const uid = String(data.userId ?? "");
      const batch = db.batch();
      batch.update(ref, {
        status: "VERIFIED",
        guardianName,
        guardianEmail,
        verifiedAt: FieldValue.serverTimestamp(),
      });
      if (uid) {
        batch.update(db.collection("users").doc(uid), {
          guardianName,
          guardianEmail,
          guardianConsentAccepted: true,
          parentalConsentVerified: true,
          parentalVerifiedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
      await batch.commit();

      res.status(200).json({ ok: true });
    } catch {
      sendJsonError(res, 500, "Falha ao confirmar autorização.");
    }
  }
);

export const requestAccountDeletionPublic = onRequest(
  { region: REGION, cors: true },
  async (req, res) => {
    if (req.method !== "POST") {
      sendJsonError(res, 405, "Método HTTP não permitido.");
      return;
    }
    try {
      const email = String(req.body?.email ?? "").trim().toLowerCase().slice(0, 160);
      const reason = String(req.body?.reason ?? "").trim().slice(0, 500);
      if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email)) {
        sendJsonError(res, 400, "Informe um endereço de e-mail válido.");
        return;
      }
      const docRef = await db.collection("account_deletion_requests").add({
        email,
        reason,
        status: "PENDING",
        createdAt: FieldValue.serverTimestamp(),
      });
      res.status(200).json({ ok: true, protocolId: docRef.id });
    } catch {
      sendJsonError(res, 500, "Falha ao registrar pedido de exclusão.");
    }
  }
);

async function mintGooglePlayAccessToken(saJsonRaw: string): Promise<string> {
  const sa = JSON.parse(saJsonRaw) as { client_email: string; private_key: string; token_uri?: string };
  const now = Math.floor(Date.now() / 1000);
  const header = Buffer.from(JSON.stringify({ alg: "RS256", typ: "JWT" })).toString("base64url");
  const claims = Buffer.from(
    JSON.stringify({
      iss: sa.client_email,
      scope: "https://www.googleapis.com/auth/androidpublisher",
      aud: sa.token_uri || "https://oauth2.googleapis.com/token",
      iat: now,
      exp: now + 3600,
    })
  ).toString("base64url");
  const unsigned = `${header}.${claims}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(unsigned);
  const sig = signer.sign(sa.private_key, "base64url");
  const assertion = `${unsigned}.${sig}`;

  const tokenResp = await fetch(sa.token_uri || "https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }).toString(),
  });
  if (!tokenResp.ok) {
    throw new Error("Falha ao autenticar Service Account do Google Play.");
  }
  const json = (await tokenResp.json()) as { access_token?: string };
  if (!json.access_token) throw new Error("Access token do Google Play ausente.");
  return json.access_token;
}

export const verifyPlayBillingPurchase = onRequest(
  { region: REGION, cors: false },
  async (req, res) => {
    const uid = await authenticateCaller(req, res);
    if (!uid) return;

    const saJsonRaw = process.env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON?.trim() ?? "";
    if (!saJsonRaw) {
      sendJsonError(
        res,
        503,
        "Google Play Billing server-side ainda não configurado. Defina GOOGLE_PLAY_SERVICE_ACCOUNT_JSON nas Cloud Functions."
      );
      return;
    }

    try {
      const productId = String(req.body?.productId ?? "").trim();
      const purchaseToken = String(req.body?.purchaseToken ?? "").trim();
      const targetType = req.body?.targetType === "SUBSCRIPTION" ? "SUBSCRIPTION" : "COURSE";
      const targetId = String(req.body?.targetId ?? "").trim();

      if (!productId || purchaseToken.length < 10 || !isSafeId(targetId)) {
        sendJsonError(res, 400, "Dados de compra Google Play inválidos.");
        return;
      }

      const accessToken = await mintGooglePlayAccessToken(saJsonRaw);
      const apiPath =
        targetType === "SUBSCRIPTION"
          ? `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE_NAME}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`
          : `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE_NAME}/purchases/products/${encodeURIComponent(productId)}/tokens/${encodeURIComponent(purchaseToken)}`;

      const playResp = await fetch(apiPath, {
        headers: { authorization: `Bearer ${accessToken}` },
      });
      if (!playResp.ok) {
        sendJsonError(res, 400, `Google Play recusou a validação do recibo (${playResp.status}).`);
        return;
      }
      const playData = (await playResp.json()) as {
        purchaseState?: number;
        subscriptionState?: string;
        orderId?: string;
      };

      const userRef = db.collection("users").doc(uid);
      if (targetType === "COURSE") {
        if (playData.purchaseState !== 0) {
          sendJsonError(res, 400, "Compra no Google Play não está concluída.");
          return;
        }
        const courseSnap = await db.collection("courses").doc(targetId).get();
        if (!courseSnap.exists) {
          sendJsonError(res, 404, "Curso não encontrado.");
          return;
        }
        const cData = courseSnap.data() ?? {};
        const orderRef = userRef.collection("orders").doc();
        const batch = db.batch();
        batch.set(orderRef, {
          userId: uid,
          courseIds: [targetId],
          courseTitles: [String(cData.title ?? "Curso FUTURE")],
          totalCents: Number(cData.promoPriceCents ?? cData.priceCents ?? 0),
          paymentMethod: "CREDIT_CARD",
          status: "CONFIRMED",
          gatewayPaymentId: playData.orderId || `GPA.${Date.now()}`,
          guardianAuthorized: true,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        await batch.commit();
        await confirmOrderAndGrantEnrollments(uid, orderRef.id, playData.orderId || purchaseToken.slice(0, 40));
        res.status(200).json({ ok: true, orderId: orderRef.id });
      } else {
        const subOk = playData.subscriptionState === "SUBSCRIPTION_STATE_ACTIVE";
        if (!subOk) {
          sendJsonError(res, 400, "Assinatura no Google Play não está ativa.");
          return;
        }
        const planSnap = await db.collection("subscription_plans").doc(targetId).get();
        const pData = planSnap.data() ?? {};
        const cycle = pData.billingCycle === "ANNUAL" ? "ANNUAL" : "MONTHLY";
        const durationDays = cycle === "ANNUAL" ? 365 : 30;
        await userRef.collection("subscriptions").doc("current").set({
          userId: uid,
          planId: targetId,
          planName: String(pData.name ?? "Plano FUTURE"),
          billingCycle: cycle,
          priceCents: Number(pData.priceCents ?? 0),
          paymentMethod: "CREDIT_CARD",
          status: "ACTIVE",
          gatewayPaymentId: purchaseToken.slice(0, 64),
          expiresAtMillis: Date.now() + durationDays * 24 * 3600 * 1000,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        res.status(200).json({ ok: true, orderId: "current" });
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Falha ao validar compra Google Play.";
      sendJsonError(res, 400, msg);
    }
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
