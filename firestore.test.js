const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const rutPath = require.resolve("@firebase/rules-unit-testing");
const firebaseCompat = require(require.resolve("firebase/compat/app", { paths: [rutPath] })).default;
require(require.resolve("firebase/compat/firestore", { paths: [rutPath] }));
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "admin_future_1";
const ADMIN_EMAIL = "danielwilliandasilva@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
}

function validUserProfile(uid) {
  const now = pastDate();
  return {
    userId: uid,
    fullName: "Alice Silva",
    email: "alice@future.edu.br",
    birthDate: "2010-05-12",
    ageYears: 16,
    minorAccount: true,
    guardianName: "Maria Silva",
    guardianEmail: "maria@future.edu.br",
    guardianConsentAccepted: true,
    termsAccepted: true,
    privacyAccepted: true,
    notificationsEnabled: true,
    promoNotificationsEnabled: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("courses").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("certificate_validations").doc("FUT-2026-001").get());
});

test("User profile: owner create/update works; cross-user PII read & spoofed role fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice M. Silva",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Ghost field / shadow update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Admin RBAC: email spoofing without email_verified fails; verified admin succeeds", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const passwordAdminDb = testEnv.authenticatedContext("password_admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "password" },
  }).firestore();

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const now = pastDate();
  const coursePayload = {
    title: "Excel Profissional",
    subtitle: "Domine planilhas e dashboards",
    description: "Curso completo de Excel.",
    category: "INFORMATICA",
    subcategory: "Microsoft Excel",
    objectives: ["Criar fórmulas", "Montar gráficos"],
    syllabus: ["Módulo 1: Fundamentos"],
    workloadHours: 20,
    difficulty: "INTERMEDIARIO",
    targetAudience: "Estudantes a partir de 10 anos",
    prerequisites: "Informática básica",
    priceCents: 9900,
    includedInSubscription: true,
    instructorName: "Prof. Carlos Lima",
    moduleCount: 4,
    lessonCount: 12,
    minPassingScore: 70,
    featured: true,
    popular: true,
    published: true,
    coverKey: "img_feed_hardware",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(spoofedDb.collection("courses").doc("excel_pro").set(coursePayload));
  await assertFails(passwordAdminDb.collection("courses").doc("excel_pro").set(coursePayload));
  await assertSucceeds(adminDb.collection("courses").doc("excel_pro").set(coursePayload));
  await assertSucceeds(
    testEnv.authenticatedContext(ALICE_UID).firestore()
      .collection("courses").where("published", "==", true).get()
  );
});

test("Lessons & Enrollments: unenrolled student blocked from paid lesson; unlocked only after confirmed order", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("courses").doc("logistica_101").set({
      title: "Gestão de Estoque",
      subtitle: "Controle eficiente",
      description: "Fundamentos de estoque.",
      category: "LOGISTICA",
      subcategory: "Gestão de estoque",
      workloadHours: 16,
      difficulty: "INICIANTE",
      targetAudience: "Jovens e adultos",
      prerequisites: "Nenhum",
      priceCents: 7900,
      includedInSubscription: false,
      instructorName: "Profa. Ana",
      moduleCount: 2,
      lessonCount: 4,
      minPassingScore: 70,
      featured: false,
      popular: true,
      published: true,
      coverKey: "img_feed_horizon",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("courses").doc("logistica_101").collection("lesson_contents").doc("lesson_1").set({
      courseId: "logistica_101",
      moduleOrder: 1,
      moduleTitle: "Módulo 1",
      lessonOrder: 1,
      title: "Introdução gratuita",
      contentType: "TEXT",
      durationMinutes: 10,
      bodyText: "Conteúdo aberto",
      preview: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("courses").doc("logistica_101").collection("lesson_contents").doc("lesson_2").set({
      courseId: "logistica_101",
      moduleOrder: 1,
      moduleTitle: "Módulo 1",
      lessonOrder: 2,
      title: "Curva ABC Avançada",
      contentType: "PDF",
      durationMinutes: 25,
      bodyText: "Material exclusivo de alunos",
      preview: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Preview lesson readable, paid lesson denied
  await assertSucceeds(
    aliceDb.collection("courses").doc("logistica_101").collection("lesson_contents").doc("lesson_1").get()
  );
  await assertFails(
    aliceDb.collection("courses").doc("logistica_101").collection("lesson_contents").doc("lesson_2").get()
  );

  // Direct enrollment without confirmed order fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("enrollments").doc("logistica_101").set({
      userId: ALICE_UID,
      courseId: "logistica_101",
      courseTitle: "Gestão de Estoque",
      courseCategory: "LOGISTICA",
      sourceType: "PURCHASE",
      orderId: "fake_order",
      status: "ACTIVE",
      progressPercent: 0,
      completedLessonsCount: 0,
      totalLessonsCount: 4,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create PENDING order, confirm with gatewayPaymentId, then enroll atomically or sequentially
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      courseIds: ["logistica_101"],
      courseTitles: ["Gestão de Estoque"],
      totalCents: 7900,
      paymentMethod: "PIX",
      status: "PENDING",
      boletoUrl: "",
      guardianAuthorized: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({
      status: "CONFIRMED",
      gatewayPaymentId: "pay_asaas_999",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("enrollments").doc("logistica_101").set({
      userId: ALICE_UID,
      courseId: "logistica_101",
      courseTitle: "Gestão de Estoque",
      courseCategory: "LOGISTICA",
      sourceType: "PURCHASE",
      orderId: "ord_1",
      status: "ACTIVE",
      progressPercent: 0,
      completedLessonsCount: 0,
      totalLessonsCount: 4,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Now paid lesson succeeds
  await assertSucceeds(
    aliceDb.collection("courses").doc("logistica_101").collection("lesson_contents").doc("lesson_2").get()
  );
});

test("Support & Certificate Validation: isolated per user and non-listable validations", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      subject: "Dúvida sobre boleto",
      category: "Pagamentos",
      status: "OPEN",
      lastMessage: "Como gero a 2ª via?",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").get());
  await assertFails(bobDb.collection("support_tickets").get());

  await assertSucceeds(
    aliceDb.collection("certificate_validations").doc("FUT-2026-ABC").set({
      code: "FUT-2026-ABC",
      userId: ALICE_UID,
      studentDisplayName: "Alice Silva",
      courseTitle: "Gestão de Estoque",
      workloadHours: 16,
      issuedAtLabel: "23/11/2026",
      valid: true,
      createdAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("certificate_validations").doc("FUT-2026-ABC").get());
  await assertFails(bobDb.collection("certificate_validations").get());
});

test("CollectionGroup queries: admin can list orders/subscriptions/attempts; regular student is denied", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_cg_1").set({
      userId: ALICE_UID,
      courseIds: ["excel_pro"],
      courseTitles: ["Excel Profissional"],
      totalCents: 9900,
      paymentMethod: "PIX",
      status: "PENDING",
      guardianAuthorized: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(adminDb.collectionGroup("orders").get());
  await assertSucceeds(adminDb.collectionGroup("subscriptions").get());
  await assertSucceeds(adminDb.collectionGroup("assessment_attempts").where("status", "==", "PENDING_REVIEW").get());

  await assertFails(aliceDb.collectionGroup("orders").get());
  await assertFails(aliceDb.collectionGroup("subscriptions").get());
  await assertFails(aliceDb.collectionGroup("assessment_attempts").get());
});

test("Admin CMS CRUD: admin can update/delete courses, lessons, assessments, feed posts & plans; student cannot", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const courseRef = adminDb.collection("courses").doc("custom_course_1");
  await assertSucceeds(
    courseRef.set({
      title: "Curso Personalizado",
      subtitle: "Subtitulo real",
      description: "Descricao completa.",
      category: "INFORMATICA",
      subcategory: "Software",
      objectives: ["Objetivo 1"],
      syllabus: [],
      workloadHours: 15,
      difficulty: "INICIANTE",
      targetAudience: "Todos",
      prerequisites: "Nenhum",
      priceCents: 14900,
      promoPriceCents: 9900,
      includedInSubscription: true,
      instructorName: "Prof. Daniel",
      moduleCount: 1,
      lessonCount: 1,
      minPassingScore: 70,
      featured: true,
      popular: true,
      published: true,
      coverKey: "img_feed_hardware",
      coverImageUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can update price, promo, and coverImageUrl
  await assertSucceeds(
    courseRef.update({
      priceCents: 19900,
      coverImageUrl: "https://example.com/banner.jpg",
      updatedAt: pastDate(500),
    })
  );

  // Student cannot edit or delete course
  await assertFails(aliceDb.collection("courses").doc("custom_course_1").update({ priceCents: 100, updatedAt: pastDate(500) }));
  await assertFails(aliceDb.collection("courses").doc("custom_course_1").delete());

  // Admin can create/update/delete lessons and assessments (including imageUrl, materialUrl, instructions, essayPrompt)
  const lessonRef = courseRef.collection("lesson_contents").doc("lesson_1");
  await assertSucceeds(
    lessonRef.set({
      courseId: "custom_course_1",
      moduleOrder: 1,
      moduleTitle: "Modulo 1",
      lessonOrder: 1,
      title: "Aula Real 1",
      contentType: "IMAGE",
      durationMinutes: 15,
      bodyText: "Conteudo da aula 1",
      imageUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      materialUrl: "https://example.com/apostila.pdf",
      preview: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    lessonRef.update({
      title: "Aula Real 1 Atualizada",
      materialUrl: "https://example.com/apostila-v2.pdf",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("courses").doc("custom_course_1").collection("lesson_contents").doc("lesson_1").delete());
  await assertSucceeds(lessonRef.delete());

  const examRef = courseRef.collection("assessments").doc("avaliacao_final");
  await assertSucceeds(
    examRef.set({
      courseId: "custom_course_1",
      title: "Prova Final",
      instructions: "Leia cada enunciado com atenção.",
      passingScore: 70,
      maxScore: 100,
      timeLimitMinutes: 30,
      maxAttempts: 3,
      allowEssay: true,
      essayPrompt: "Descreva um caso prático aprendido no curso.",
      questions: [
        { id: "q1", prompt: "Pergunta 1", type: "MULTIPLE_CHOICE", options: ["A", "B"], correctIndex: 0, points: 100 }
      ],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    examRef.update({
      title: "Prova Final Editada",
      questions: [
        { id: "q1", prompt: "Pergunta 1 Editada", type: "TRUE_FALSE", options: ["Verdadeiro", "Falso"], correctIndex: 1, points: 50 }
      ],
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(examRef.delete());

  // Feed post & subscription plan CRUD
  const postRef = adminDb.collection("feed_posts").doc("banner_1");
  await assertSucceeds(
    postRef.set({
      title: "Novidade Real",
      subtitle: "Subtitulo do banner",
      imageKey: "img_feed_rhythm",
      imageUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      courseId: "custom_course_1",
      likesCount: 0,
      commentsCount: 0,
      displayOrder: 1,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("feed_posts").doc("banner_1").delete());
  await assertSucceeds(postRef.delete());

  const planRef = adminDb.collection("subscription_plans").doc("plan_real_1");
  await assertSucceeds(
    planRef.set({
      name: "Plano Pro",
      description: "Acesso total",
      billingCycle: "MONTHLY",
      priceCents: 5990,
      benefits: ["Acesso completo"],
      maxCourses: 100,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("subscription_plans").doc("plan_real_1").delete());
  await assertSucceeds(planRef.delete());
  await assertSucceeds(courseRef.delete());
});

test("Multi-Admin delegation: admin can add/remove second admin by email or UID; student cannot self-promote", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@future.edu.br",
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Alice cannot self-promote
  await assertFails(
    aliceDb.collection("admin_emails").doc("alice@future.edu.br").set({
      email: "alice@future.edu.br",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      email: "alice@future.edu.br",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );

  // Primary admin promotes Alice by email
  await assertSucceeds(
    adminDb.collection("admin_emails").doc("alice@future.edu.br").set({
      email: "alice@future.edu.br",
      grantedBy: ADMIN_EMAIL,
      createdAt: now,
    })
  );

  // Alice can now read her admin marker and create a course as admin
  await assertSucceeds(aliceDb.collection("admin_emails").doc("alice@future.edu.br").get());
  await assertSucceeds(
    aliceDb.collection("courses").doc("alice_admin_course").set({
      title: "Curso da Segunda Admin",
      subtitle: "Subtitulo",
      description: "Descricao.",
      category: "ADMINISTRACAO",
      subcategory: "Planejamento",
      workloadHours: 10,
      difficulty: "INICIANTE",
      targetAudience: "Todos",
      prerequisites: "Nenhum",
      priceCents: 5000,
      includedInSubscription: true,
      instructorName: "Profa. Alice",
      moduleCount: 1,
      lessonCount: 1,
      minPassingScore: 70,
      featured: false,
      popular: false,
      published: true,
      coverKey: "img_feed_horizon",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Primary admin revokes Alice; Alice loses admin write access
  await assertSucceeds(adminDb.collection("admin_emails").doc("alice@future.edu.br").delete());
  await assertFails(aliceDb.collection("courses").doc("alice_admin_course").delete());
});

test("Profile theme, GIF/PNG photoUrl & permanent 2-step certificate name lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );

  // Switch themePreference and update avatar with valid GIF/JPEG/PNG data URI
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themePreference: "LIGHT",
      photoUrl: "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7",
      updatedAt: pastDate(800),
    })
  );

  // Invalid themePreference or SVG photoUrl rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themePreference: "NEON",
      updatedAt: pastDate(700),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoUrl: "data:image/svg+xml;base64,PHN2Zz48L3N2Zz4=",
      updatedAt: pastDate(700),
    })
  );

  // Confirm permanent certificate full name (allowed once)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      certificateFullName: "Alice Maria da Silva",
      certificateNameConfirmed: true,
      certificateNameConfirmedAt: pastDate(600),
      updatedAt: pastDate(600),
    })
  );

  // Subsequent attempt to modify certificateFullName or revert confirmation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      certificateFullName: "Outro Nome Qualquer",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      certificateNameConfirmed: false,
      updatedAt: pastDate(400),
    })
  );
});

test("Lesson attendance (>1h threshold & monotonic progress) and Study Notes/Tasks isolation", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const attRef = aliceDb.collection("users").doc(ALICE_UID).collection("lesson_attendance").doc("excel_pro__lesson_1");
  // Fake PRESENT with < 3601s must fail
  await assertFails(
    attRef.set({
      userId: ALICE_UID,
      courseId: "excel_pro",
      lessonId: "lesson_1",
      lessonTitle: "Aula 1",
      attendedSeconds: 120,
      attendanceStatus: "PRESENT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid PRESENT (> 3600s) succeeds
  await assertSucceeds(
    attRef.set({
      userId: ALICE_UID,
      courseId: "excel_pro",
      lessonId: "lesson_1",
      lessonTitle: "Aula 1",
      attendedSeconds: 3601,
      attendanceStatus: "PRESENT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Decreasing attendedSeconds fails; cross-user read/write fails
  await assertFails(
    attRef.update({
      attendedSeconds: 3000,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lesson_attendance").doc("excel_pro__lesson_1").get()
  );

  // Study Notes & Tasks CRUD for owner only
  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("study_notes").doc("note_1");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "Resumo de Excel",
      content: "Fórmulas PROCV e PROCX",
      tag: "Informática",
      accentColorKey: "CYAN",
      pinned: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    noteRef.update({
      content: "Fórmulas PROCV, PROCX e SOMASES",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("study_notes").doc("note_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("study_notes").doc("note_1").delete());
  await assertSucceeds(noteRef.delete());

  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("study_tasks").doc("task_1");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Revisar Módulo 2",
      description: "Resolver lista de exercícios",
      priority: "HIGH",
      accentColorKey: "PURPLE",
      completed: false,
      checklist: [{ id: "c1", text: "Ler apostila", done: true }],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    taskRef.update({
      completed: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("study_tasks").doc("task_1").delete());
  await assertSucceeds(taskRef.delete());
});

test("User reports, verified support chat images, and sanitized system error logs", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Reports: student can create OPEN report, cannot forge RESOLVED, cannot read Bob/Alice cross-reports
  const reportRef = aliceDb.collection("reports").doc("rep_1");
  await assertFails(
    reportRef.set({
      reporterId: ALICE_UID,
      reporterName: "Alice Silva",
      targetType: "GENERAL",
      reason: "Teste",
      details: "Detalhes do problema reportado.",
      status: "RESOLVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    reportRef.set({
      reporterId: ALICE_UID,
      reporterName: "Alice Silva",
      targetType: "MESSAGE",
      targetUserId: "support_1",
      targetUserName: "Atendimento",
      messageId: "msg_1",
      ticketId: "tkt_img_1",
      messageExcerpt: "Conteúdo inadequado",
      reason: "Conduta inadequada",
      details: "Solicito verificação da mensagem citada no chamado.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").get());
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      adminNotes: "Caso analisado e encerrado.",
      updatedAt: pastDate(400),
    })
  );

  // Support chat image-only message (with senderPhotoUrl & valid PNG) succeeds; SVG fails
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_img_1").set({
      userId: ALICE_UID,
      userName: "Alice Silva",
      userPhotoUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      subject: "Envio de comprovante",
      category: "Suporte",
      status: "OPEN",
      lastMessage: "[Imagem verificada]",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_img_1").collection("messages").doc("msg_png").set({
      ticketOwnerId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice Silva",
      senderPhotoUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      fromAdmin: false,
      text: "",
      attachmentName: "comprovante.png",
      imageUrl: "data:image/png;base64,iVBORw0KGgoAAAANSUhEUg==",
      imageVerified: true,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_img_1").collection("messages").doc("msg_svg").set({
      ticketOwnerId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice Silva",
      fromAdmin: false,
      text: "",
      imageUrl: "data:image/svg+xml;base64,PHN2Zz48L3N2Zz4=",
      imageVerified: false,
      createdAt: now,
    })
  );

  // System error logs: write-only by signed-in user, read-only by admin, immutable forever
  const logRef = aliceDb.collection("system_error_logs").doc("err_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      category: "NETWORK",
      component: "LessonPlayer",
      description: "Timeout ao carregar aula ([EMAIL_REMOVIDO]).",
      metadata: "route=lesson_player",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("system_error_logs").doc("err_1").get());
  await assertFails(aliceDb.collection("system_error_logs").get());
  await assertFails(aliceDb.collection("system_error_logs").doc("err_1").delete());
  await assertFails(adminDb.collection("system_error_logs").doc("err_1").update({ description: "altered" }));
  await assertSucceeds(adminDb.collection("system_error_logs").get());
  await assertSucceeds(adminDb.collection("system_error_logs").doc("err_1").delete());

  // Full database reset: student cannot delete support tickets/messages/orders; admin can delete all
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_img_1").collection("messages").doc("msg_png").delete());
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_img_1").delete());
  await assertSucceeds(adminDb.collection("support_tickets").doc("tkt_img_1").collection("messages").doc("msg_png").delete());
  await assertSucceeds(adminDb.collection("support_tickets").doc("tkt_img_1").delete());
});

test("Admin full platform reset permissions: admin can delete user orders/enrollments/attendance/notifications; student cannot", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_reset_1").set({
      userId: ALICE_UID,
      courseIds: ["excel_pro"],
      courseTitles: ["Excel Profissional"],
      totalCents: 9900,
      paymentMethod: "PIX",
      status: "PENDING",
      guardianAuthorized: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Aviso",
      body: "Teste",
      category: "ADMIN",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot delete their own financial/audit records
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_reset_1").delete());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").delete());

  // Admin can list and delete all user subcollections and user profile for full Firebase reset
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("liked_posts").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_reset_1").delete());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").delete());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
});

test("Admin can delete courses, legacy-ID docs, feed posts, plans, and certificate_validations; student denied", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@future.edu.br",
    email_verified: true,
  }).firestore();
  const delegatedAdminUid = "delegated_admin_1";
  const delegatedDb = testEnv.authenticatedContext(delegatedAdminUid, {
    email: "coord@future.edu.br",
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const rootAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Seed legacy/dotted-ID documents and catalog entries bypassing rules
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("courses").doc("legacy.course.v1").set({
      title: "Curso Legado",
      published: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("courses").doc("legacy.course.v1").collection("lesson_contents").doc("aula.1").set({
      courseId: "legacy.course.v1",
      title: "Aula Legada",
    });
    await db.collection("courses").doc("legacy.course.v1").collection("assessments").doc("prova.1").set({
      courseId: "legacy.course.v1",
      title: "Prova Legada",
    });
    await db.collection("feed_posts").doc("banner.v1").set({
      title: "Banner Legado",
      published: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("feed_posts").doc("banner.v1").collection("comments").doc("c.1").set({
      postId: "banner.v1",
      userId: ALICE_UID,
      text: "Comentário legado",
    });
    await db.collection("subscription_plans").doc("plan.annual.v1").set({
      name: "Plano Legado",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("certificate_validations").doc("CERT-001").set({
      code: "CERT-001",
      userId: ALICE_UID,
      studentDisplayName: "Alice Silva",
      courseTitle: "Excel",
      workloadHours: 20,
      issuedAtLabel: "29/11/2026",
      valid: true,
      createdAt: now,
    });
    await db.collection("admin_emails").doc("coord@future.edu.br").set({
      email: "coord@future.edu.br",
      createdAt: now,
    });
  });

  // Regular student is strictly denied on all catalog/reset deletes & admin lists
  await assertFails(aliceDb.collection("courses").doc("legacy.course.v1").delete());
  await assertFails(aliceDb.collection("feed_posts").doc("banner.v1").delete());
  await assertFails(aliceDb.collection("subscription_plans").doc("plan.annual.v1").delete());
  await assertFails(aliceDb.collection("certificate_validations").get());
  await assertFails(aliceDb.collection("certificate_validations").doc("CERT-001").delete());

  // Delegated admin can list & delete legacy-ID course + subcollections
  await assertSucceeds(delegatedDb.collection("courses").get());
  await assertSucceeds(delegatedDb.collection("courses").doc("legacy.course.v1").collection("lesson_contents").get());
  await assertSucceeds(delegatedDb.collection("courses").doc("legacy.course.v1").collection("lesson_contents").doc("aula.1").delete());
  await assertSucceeds(delegatedDb.collection("courses").doc("legacy.course.v1").collection("assessments").doc("prova.1").delete());
  await assertSucceeds(delegatedDb.collection("courses").doc("legacy.course.v1").delete());

  // Root admin can clean feed posts, comments, plans, certificate_validations, and admin grants
  await assertSucceeds(rootAdminDb.collection("feed_posts").doc("banner.v1").collection("comments").doc("c.1").delete());
  await assertSucceeds(rootAdminDb.collection("feed_posts").doc("banner.v1").delete());
  await assertSucceeds(rootAdminDb.collection("subscription_plans").doc("plan.annual.v1").delete());
  await assertSucceeds(rootAdminDb.collection("certificate_validations").get());
  await assertSucceeds(rootAdminDb.collection("certificate_validations").doc("CERT-001").delete());
  await assertSucceeds(rootAdminDb.collection("admin_emails").doc("coord@future.edu.br").delete());
});

test("Video lessons: admin-only deploy allows both < 60m and 1h+ videos while rejecting invalid < 1m or student writes", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const courseRef = adminDb.collection("courses").doc("video_course_1");
  await assertSucceeds(
    courseRef.set({
      title: "Curso com Videoaula",
      subtitle: "Streaming leve HTTPS",
      description: "Curso completo em vídeo.",
      category: "INFORMATICA",
      subcategory: "Sistemas",
      workloadHours: 10,
      difficulty: "INICIANTE",
      targetAudience: "Todos",
      prerequisites: "Nenhum",
      priceCents: 9900,
      includedInSubscription: true,
      instructorName: "Prof. Daniel",
      moduleCount: 1,
      lessonCount: 2,
      minPassingScore: 70,
      featured: true,
      popular: true,
      published: true,
      coverKey: "img_feed_hardware",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid 0 min VIDEO lesson must fail
  await assertFails(
    courseRef.collection("lesson_contents").doc("vid_zero").set({
      courseId: "video_course_1",
      moduleOrder: 1,
      moduleTitle: "Módulo 1",
      lessonOrder: 1,
      title: "Vídeo duração zero inválido",
      contentType: "VIDEO",
      durationMinutes: 0,
      bodyText: "Não deveria passar.",
      videoUrl: "https://cdn.example.com/zero.mp4",
      preview: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot publish any VIDEO lesson
  await assertFails(
    aliceDb.collection("courses").doc("video_course_1").collection("lesson_contents").doc("vid_student").set({
      courseId: "video_course_1",
      moduleOrder: 1,
      moduleTitle: "Módulo 1",
      lessonOrder: 1,
      title: "Vídeo de aluno",
      contentType: "VIDEO",
      durationMinutes: 25,
      bodyText: "Tentativa não autorizada.",
      videoUrl: "https://cdn.example.com/student.mp4",
      preview: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin short (< 60m) AND long (1h+) VIDEO lessons both succeed
  await assertSucceeds(
    courseRef.collection("lesson_contents").doc("vid_short_ok").set({
      courseId: "video_course_1",
      moduleOrder: 1,
      moduleTitle: "Módulo 1",
      lessonOrder: 1,
      title: "Videoaula Direta (20 min)",
      contentType: "VIDEO",
      durationMinutes: 20,
      bodyText: "Aula objetiva em vídeo.",
      videoUrl: "https://cdn.example.com/aula-01.mp4",
      preview: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    courseRef.collection("lesson_contents").doc("vid_long").set({
      courseId: "video_course_1",
      moduleOrder: 1,
      moduleTitle: "Módulo 1",
      lessonOrder: 2,
      title: "Videoaula Completa 1h+",
      contentType: "VIDEO",
      durationMinutes: 75,
      bodyText: "Aula completa com mais de 1 hora via streaming.",
      videoUrl: "https://cdn.example.com/aula-02.m3u8",
      preview: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("LGPD self-deletion: isolated financial/ticket delete fails, batch with users/{uid} wipes everything cleanly", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(userRef.set(validUserProfile(ALICE_UID)));
  await assertSucceeds(
    userRef.collection("orders").doc("ord_lgpd").set({
      userId: ALICE_UID,
      courseIds: ["excel_pro"],
      courseTitles: ["Excel Profissional"],
      totalCents: 9900,
      paymentMethod: "PIX",
      status: "PENDING",
      guardianAuthorized: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    userRef.collection("notifications").doc("notif_lgpd").set({
      userId: ALICE_UID,
      title: "Bem-vindo",
      body: "Sua conta foi criada",
      category: "ADMIN",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_lgpd").set({
      userId: ALICE_UID,
      userName: "Alice Silva",
      subject: "Chamado LGPD",
      category: "Suporte",
      status: "OPEN",
      lastMessage: "Olá",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_lgpd").collection("messages").doc("msg_lgpd").set({
      ticketOwnerId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice Silva",
      fromAdmin: false,
      text: "Mensagem LGPD",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("certificate_validations").doc("FUT-LGPD-1").set({
      code: "FUT-LGPD-1",
      userId: ALICE_UID,
      studentDisplayName: "Alice Silva",
      courseTitle: "Excel",
      workloadHours: 20,
      issuedAtLabel: "29/11/2026",
      valid: true,
      createdAt: now,
    })
  );

  // Isolated tampering deletes must STILL fail while users/{uid} exists
  await assertFails(userRef.collection("orders").doc("ord_lgpd").delete());
  await assertFails(userRef.collection("notifications").doc("notif_lgpd").delete());
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_lgpd").delete());
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_lgpd").collection("messages").doc("msg_lgpd").delete());
  await assertFails(aliceDb.collection("certificate_validations").doc("FUT-LGPD-1").delete());

  // Student can query own certificate_validations
  await assertSucceeds(aliceDb.collection("certificate_validations").where("userId", "==", ALICE_UID).get());

  // Full LGPD account deletion batch deleting users/{uid} + all personal collections succeeds
  const batch = aliceDb.batch();
  batch.delete(userRef);
  batch.delete(userRef.collection("orders").doc("ord_lgpd"));
  batch.delete(userRef.collection("notifications").doc("notif_lgpd"));
  batch.delete(aliceDb.collection("support_tickets").doc("tkt_lgpd").collection("messages").doc("msg_lgpd"));
  batch.delete(aliceDb.collection("support_tickets").doc("tkt_lgpd"));
  batch.delete(aliceDb.collection("certificate_validations").doc("FUT-LGPD-1"));
  await assertSucceeds(batch.commit());
});

test("Admin collectionGroup cleanup: admin can list & delete orphaned subcollections; student denied", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Seed orphaned subcollections whose parent doc was removed earlier
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc("ghost_user").collection("enrollments").doc("ghost_course").set({
      userId: "ghost_user",
      courseId: "ghost_course",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("courses").doc("ghost_course").collection("lesson_contents").doc("ghost_lesson").set({
      courseId: "ghost_course",
      title: "Aula Órfã",
    });
  });

  await assertFails(aliceDb.collectionGroup("enrollments").get());
  await assertFails(aliceDb.collectionGroup("lesson_contents").get());

  const orphanEnrollments = await assertSucceeds(adminDb.collectionGroup("enrollments").get());
  const orphanLessons = await assertSucceeds(adminDb.collectionGroup("lesson_contents").get());
  for (const docSnap of orphanEnrollments.docs) {
    await assertSucceeds(docSnap.ref.delete());
  }
  for (const docSnap of orphanLessons.docs) {
    await assertSucceeds(docSnap.ref.delete());
  }
});

test("Lesson Media & Chunks: admin uploads chunks & meta; enrolled/preview student gets chunks; list & unauthorized denied", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const courseRef = adminDb.collection("courses").doc("media_course");
  await assertSucceeds(courseRef.set({
    title: "Curso Multimídia",
    subtitle: "Vídeo e PDF",
    description: "Aulas completas.",
    category: "INFORMATICA",
    subcategory: "Geral",
    workloadHours: 10,
    difficulty: "INICIANTE",
    targetAudience: "Todos",
    prerequisites: "Nenhum",
    priceCents: 5000,
    includedInSubscription: false,
    instructorName: "Prof. Daniel",
    moduleCount: 1,
    lessonCount: 2,
    minPassingScore: 70,
    featured: false,
    popular: false,
    published: true,
    coverKey: "img_feed_hardware",
    createdAt: now,
    updatedAt: now,
  }));

  const paidLessonRef = courseRef.collection("lesson_contents").doc("lesson_paid");
  await assertSucceeds(paidLessonRef.set({
    courseId: "media_course",
    moduleOrder: 1,
    moduleTitle: "Módulo 1",
    lessonOrder: 1,
    title: "Videoaula Privada",
    contentType: "VIDEO",
    durationMinutes: 15,
    bodyText: "",
    videoUrl: "futuremedia://video/media_course/lesson_paid/vid_1",
    materialUrl: "futuremedia://pdf/media_course/lesson_paid/pdf_1",
    preview: false,
    createdAt: now,
    updatedAt: now,
  }));

  const previewLessonRef = courseRef.collection("lesson_contents").doc("lesson_free");
  await assertSucceeds(previewLessonRef.set({
    courseId: "media_course",
    moduleOrder: 1,
    moduleTitle: "Módulo 1",
    lessonOrder: 2,
    title: "Prévia Gratuita",
    contentType: "PDF",
    durationMinutes: 5,
    bodyText: "",
    materialUrl: "futuremedia://pdf/media_course/lesson_free/pdf_free",
    preview: true,
    createdAt: now,
    updatedAt: now,
  }));

  const paidMediaMeta = paidLessonRef.collection("lesson_media").doc("vid_1");
  const paidChunk0 = paidMediaMeta.collection("chunks").doc("chunk_0");

  // Student cannot write media chunks or metadata
  await assertFails(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_paid")
      .collection("lesson_media").doc("vid_1")
      .set({
        courseId: "media_course",
        lessonId: "lesson_paid",
        mediaId: "vid_1",
        kind: "VIDEO",
        mimeType: "video/mp4",
        fileName: "aula.mp4",
        byteSize: 4,
        chunkCount: 1,
        createdAt: now,
      })
  );

  // Oversized chunk (> 512 KB) rejected even for admin
  await assertFails(
    paidChunk0.set({
      courseId: "media_course",
      lessonId: "lesson_paid",
      mediaId: "vid_1",
      chunkIndex: 0,
      data: firebaseCompat.firestore.Blob.fromUint8Array(new Uint8Array(524289)),
      createdAt: now,
    })
  );

  // Admin writes valid chunk + meta for paid lesson & preview lesson
  await assertSucceeds(
    paidChunk0.set({
      courseId: "media_course",
      lessonId: "lesson_paid",
      mediaId: "vid_1",
      chunkIndex: 0,
      data: firebaseCompat.firestore.Blob.fromUint8Array(new Uint8Array([0x00, 0x01, 0x02, 0x03])),
      createdAt: now,
    })
  );
  await assertSucceeds(
    paidMediaMeta.set({
      courseId: "media_course",
      lessonId: "lesson_paid",
      mediaId: "vid_1",
      kind: "VIDEO",
      mimeType: "video/mp4",
      fileName: "aula.mp4",
      byteSize: 4,
      chunkCount: 1,
      createdAt: now,
    })
  );

  const freeMediaMeta = previewLessonRef.collection("lesson_media").doc("pdf_free");
  const freeChunk0 = freeMediaMeta.collection("chunks").doc("chunk_0");
  await assertSucceeds(
    freeChunk0.set({
      courseId: "media_course",
      lessonId: "lesson_free",
      mediaId: "pdf_free",
      chunkIndex: 0,
      data: firebaseCompat.firestore.Blob.fromUint8Array(new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d])),
      createdAt: now,
    })
  );
  await assertSucceeds(
    freeMediaMeta.set({
      courseId: "media_course",
      lessonId: "lesson_free",
      mediaId: "pdf_free",
      kind: "PDF",
      mimeType: "application/pdf",
      fileName: "apostila.pdf",
      byteSize: 5,
      chunkCount: 1,
      createdAt: now,
    })
  );

  // Unenrolled student cannot read paid media/chunks, CAN read preview media/chunks via deterministic get
  await assertFails(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_paid")
      .collection("lesson_media").doc("vid_1").get()
  );
  await assertFails(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_paid")
      .collection("lesson_media").doc("vid_1")
      .collection("chunks").doc("chunk_0").get()
  );
  await assertSucceeds(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_free")
      .collection("lesson_media").doc("pdf_free").get()
  );
  await assertSucceeds(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_free")
      .collection("lesson_media").doc("pdf_free")
      .collection("chunks").doc("chunk_0").get()
  );

  // List queries on lesson_media/chunks are denied for students (admin only)
  await assertFails(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_free")
      .collection("lesson_media").get()
  );

  // Enroll Alice via admin seed; Alice can read paid media & chunks, Bob still denied
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("enrollments").doc("media_course").set({
      userId: ALICE_UID,
      courseId: "media_course",
      courseTitle: "Curso Multimídia",
      courseCategory: "INFORMATICA",
      sourceType: "ADMIN_GRANT",
      status: "ACTIVE",
      progressPercent: 0,
      completedLessonsCount: 0,
      totalLessonsCount: 2,
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_paid")
      .collection("lesson_media").doc("vid_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_paid")
      .collection("lesson_media").doc("vid_1")
      .collection("chunks").doc("chunk_0").get()
  );
  await assertFails(
    bobDb.collection("courses").doc("media_course")
      .collection("lesson_contents").doc("lesson_paid")
      .collection("lesson_media").doc("vid_1")
      .collection("chunks").doc("chunk_0").get()
  );

  // Admin collectionGroup cleanup works on lesson_media and chunks
  const allMedia = await assertSucceeds(adminDb.collectionGroup("lesson_media").get());
  const allChunks = await assertSucceeds(adminDb.collectionGroup("chunks").get());
  for (const snap of allChunks.docs) {
    await assertSucceeds(snap.ref.delete());
  }
  for (const snap of allMedia.docs) {
    await assertSucceeds(snap.ref.delete());
  }
});

test("Production features RBAC: platform_config, coupons, reviews, Q&A, favorites, FCM tokens & refund requests", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Platform config: admin writes, signed-in user reads, student cannot write
  await assertSucceeds(
    adminDb.collection("platform_config").doc("settings").set({
      billingMode: "ASAAS_DIRECT",
      institutionName: "FUTURE Tecnologia Educacional LTDA",
      institutionCnpj: "12.345.678/0001-90",
      publicWebUrl: "https://future-3ccdc.web.app",
      supportEmail: "suporte@future.edu.br",
      dpoEmail: "dpo@future.edu.br",
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("platform_config").doc("settings").get());
  await assertFails(
    aliceDb.collection("platform_config").doc("settings").update({ billingMode: "CONSUMPTION_ONLY", updatedAt: now })
  );

  // Coupons: admin creates, student reads active coupon, student cannot create/modify
  await assertSucceeds(
    adminDb.collection("coupons").doc("FUTURE20").set({
      code: "FUTURE20",
      discountPercent: 20,
      discountCents: 0,
      active: true,
      maxUses: 100,
      usedCount: 0,
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("coupons").doc("FUTURE20").get());
  await assertFails(
    aliceDb.collection("coupons").doc("HACK99").set({
      code: "HACK99",
      discountPercent: 95,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reviews: only enrolled/VIP user can write review for course
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("courses").doc("rev_course").set({
      title: "Curso Avaliado",
      subtitle: "Subtitulo",
      description: "Desc",
      category: "INFORMATICA",
      subcategory: "Geral",
      workloadHours: 10,
      difficulty: "INICIANTE",
      targetAudience: "Todos",
      prerequisites: "Nenhum",
      priceCents: 5000,
      includedInSubscription: false,
      instructorName: "Prof. Daniel",
      moduleCount: 1,
      lessonCount: 1,
      minPassingScore: 70,
      featured: false,
      popular: false,
      published: true,
      coverKey: "img_feed_hardware",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("enrollments").doc("rev_course").set({
      userId: ALICE_UID,
      courseId: "rev_course",
      courseTitle: "Curso Avaliado",
      courseCategory: "INFORMATICA",
      sourceType: "ADMIN_GRANT",
      status: "ACTIVE",
      progressPercent: 50,
      completedLessonsCount: 1,
      totalLessonsCount: 2,
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(
    aliceDb.collection("courses").doc("rev_course").collection("reviews").doc(ALICE_UID).set({
      courseId: "rev_course",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      comment: "Excelente didática!",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Bob (not enrolled) cannot review
  await assertFails(
    bobDb.collection("courses").doc("rev_course").collection("reviews").doc(BOB_UID).set({
      courseId: "rev_course",
      userId: BOB_UID,
      authorName: "Bob",
      rating: 1,
      comment: "Spam",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Lesson Q&A: student asks (without answerText), admin answers
  const qRef = aliceDb.collection("courses").doc("rev_course").collection("lesson_questions").doc("q_1");
  await assertSucceeds(
    qRef.set({
      courseId: "rev_course",
      lessonId: "lesson_1",
      lessonTitle: "Aula 1",
      userId: ALICE_UID,
      authorName: "Alice",
      questionText: "Como faço o exercício 2?",
      resolved: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("courses").doc("rev_course").collection("lesson_questions").doc("q_1").update({
      answerText: "Veja o minuto 4:10 do vídeo.",
      answeredBy: "Equipe FUTURE",
      resolved: true,
      updatedAt: pastDate(400),
    })
  );

  // Favorites & FCM tokens: strictly owner or admin
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("rev_course").set({
      userId: ALICE_UID,
      courseId: "rev_course",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("rev_course").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_1").set({
      userId: ALICE_UID,
      token: "fcm_valid_device_token_1234567890",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_1").get());

  // Refund requests: student creates PENDING, admin approves/updates, cross-user denied
  await assertSucceeds(
    aliceDb.collection("refund_requests").doc("ord_ref_1").set({
      orderId: "ord_ref_1",
      userId: ALICE_UID,
      userName: "Alice",
      totalCents: 5000,
      reason: "Solicitação dentro dos 7 dias (CDC Art. 49).",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("refund_requests").doc("ord_ref_1").get());
  await assertFails(
    aliceDb.collection("refund_requests").doc("ord_ref_1").update({ status: "APPROVED", updatedAt: now })
  );
  await assertSucceeds(
    adminDb.collection("refund_requests").doc("ord_ref_1").update({
      status: "APPROVED",
      adminNotes: "Estorno autorizado.",
      updatedAt: pastDate(300),
    })
  );

  // Admin audit logs: admin only, immutable
  await assertSucceeds(
    adminDb.collection("admin_audit_logs").doc("aud_1").set({
      adminEmail: ADMIN_EMAIL,
      action: "TEST_AUDIT",
      targetId: "ord_ref_1",
      details: "Auditoria de teste",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("admin_audit_logs").get());
  await assertFails(adminDb.collection("admin_audit_logs").doc("aud_1").update({ action: "TAMPERED" }));
});

