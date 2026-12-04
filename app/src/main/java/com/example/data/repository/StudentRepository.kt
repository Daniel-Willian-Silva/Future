package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.AppErrorLogger
import com.example.core.ContentModeration
import com.example.core.FutureFirebaseMessagingService
import com.example.core.InputSecurity
import com.example.core.OperationType
import com.example.core.SystemErrorCategory
import com.example.core.formatDateOnlyPtBr
import com.example.core.handleFirestoreError
import com.example.domain.model.ActivityHistory
import com.example.domain.model.ActivityType
import com.example.domain.model.AppNotification
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.calculateCourseCertificateProgressPercent
import com.example.domain.model.Certificate
import com.example.domain.model.CertificateValidation
import com.example.domain.model.Coupon
import com.example.domain.model.Course
import com.example.domain.model.Enrollment
import com.example.domain.model.LessonAttendance
import com.example.domain.model.LessonProgress
import com.example.domain.model.NotificationCategory
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.RefundRequest
import com.example.domain.model.ReportStatus
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.SupportMessage
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserProfile
import com.example.domain.model.UserReport
import com.example.ui.navigation.Routes
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudentRepository(
    private val injectedDb: FirebaseFirestore? = null,
    private val appContext: Context? = null,
    private val dbId: String = appContext?.getString(R.string.firestore_database_id).orEmpty()
) {

    constructor(db: FirebaseFirestore, appContext: Context? = null) : this(
        injectedDb = db,
        appContext = appContext,
        dbId = appContext?.getString(R.string.firestore_database_id).orEmpty()
    )

    constructor(context: Context) : this(
        injectedDb = null,
        appContext = context.applicationContext,
        dbId = context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val db: FirebaseFirestore
        get() = injectedDb ?: FirebaseFirestore.getInstance(dbId)

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Usuário precisa estar autenticado.")

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeEnrollments(userId: String): Flow<List<Enrollment>> =
        db.collection("users").document(userId).collection("enrollments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Enrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeOrders(userId: String): Flow<List<Order>> =
        db.collection("users").document(userId).collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeCurrentSubscription(userId: String): Flow<Subscription?> =
        db.collection("users").document(userId).collection("subscriptions").document("current")
            .snapshots()
            .map { it.toObject(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> =
        db.collection("users").document(userId).collection("lesson_progress")
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAssessmentAttempts(userId: String): Flow<List<AssessmentAttempt>> =
        db.collection("users").document(userId).collection("assessment_attempts")
            .snapshots()
            .map { snap ->
                snap.toObjects(AssessmentAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeCertificates(userId: String): Flow<List<Certificate>> =
        db.collection("users").document(userId).collection("certificates")
            .snapshots()
            .map { snap ->
                snap.toObjects(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeActivityHistory(userId: String): Flow<List<ActivityHistory>> =
        db.collection("users").document(userId).collection("activity_history")
            .snapshots()
            .map { snap ->
                snap.toObjects(ActivityHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeTicketMessages(ticketId: String, ticketOwnerId: String): Flow<List<SupportMessage>> =
        db.collection("support_tickets").document(ticketId).collection("messages")
            .whereEqualTo("ticketOwnerId", ticketOwnerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeLessonAttendance(userId: String): Flow<List<LessonAttendance>> =
        db.collection("users").document(userId).collection("lesson_attendance")
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeUserReports(userId: String): Flow<List<UserReport>> =
        db.collection("reports")
            .whereEqualTo("reporterId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun saveProfile(profile: UserProfile, isNew: Boolean): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            val docRef = db.collection("users").document(uid)
            if (isNew) {
                val batch = db.batch()
                batch.set(docRef, profile.toCreateMap())
                val histRef = docRef.collection("activity_history").document()
                batch.set(
                    histRef,
                    mapOf(
                        "userId" to uid,
                        "type" to ActivityType.ACCOUNT.name,
                        "title" to "Conta FUTURE criada",
                        "details" to if (profile.minorAccount) "Conta com supervisão de responsável (LGPD)." else "Cadastro concluído.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                val cleanPhoto = profile.photoUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
                val normalizedTheme = if (profile.themePreference.equals("LIGHT", ignoreCase = true)) "LIGHT" else "DARK"
                @Suppress("UNCHECKED_CAST")
                val updateMap = mapOf(
                    "fullName" to profile.fullName,
                    "photoUrl" to (cleanPhoto ?: FieldValue.delete()),
                    "birthDate" to profile.birthDate,
                    "ageYears" to profile.ageYears,
                    "minorAccount" to profile.minorAccount,
                    "guardianName" to profile.guardianName,
                    "guardianEmail" to profile.guardianEmail,
                    "guardianConsentAccepted" to profile.guardianConsentAccepted,
                    "termsAccepted" to profile.termsAccepted,
                    "privacyAccepted" to profile.privacyAccepted,
                    "notificationsEnabled" to profile.notificationsEnabled,
                    "promoNotificationsEnabled" to profile.promoNotificationsEnabled,
                    "themePreference" to normalizedTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "StudentRepository.saveProfile", e.message ?: "Falha ao salvar perfil")
            }
            Result.failure(e)
        }
    }

    suspend fun lockCertificateFullName(rawFullName: String): Result<Unit> {
        val cleanName = rawFullName.trim().replace(Regex("\\s+"), " ")
        if (cleanName.length < 4 || !cleanName.contains(" ") || cleanName.length > 120) {
            return Result.failure(
                IllegalArgumentException("Informe seu nome completo (nome e sobrenome, entre 4 e 120 caracteres).")
            )
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val alreadyConfirmed = snap.getBoolean("certificateNameConfirmed") == true
            if (alreadyConfirmed) {
                return Result.failure(IllegalStateException("O nome do certificado já foi confirmado e não pode ser alterado."))
            }
            docRef.update(
                mapOf(
                    "certificateFullName" to cleanName,
                    "certificateNameConfirmed" to true,
                    "certificateNameConfirmedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).collection("activity_history").add(
                mapOf(
                    "userId" to uid,
                    "type" to ActivityType.CERTIFICATE.name,
                    "title" to "Nome do certificado confirmado",
                    "details" to "Nome definitivo registrado para emissão de certificados.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "StudentRepository.lockCertificateFullName", e.message ?: "Erro ao travar nome")
            }
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val currentUser = auth.currentUser ?: return Result.failure(IllegalStateException("Não autenticado"))
        val uid = currentUser.uid
        val userRef = db.collection("users").document(uid)
        return try {
            appContext?.let { runCatching { FutureFirebaseMessagingService.removeCurrentFcmToken(it) } }
            val preliminaryRefs = linkedMapOf<String, com.google.firebase.firestore.DocumentReference>()
            for (sub in listOf("liked_posts", "favorites", "fcm_tokens", "study_notes", "study_tasks")) {
                runCatching {
                    userRef.collection(sub).get().await().documents.forEach { doc ->
                        preliminaryRefs[doc.reference.path] = doc.reference
                    }
                }
            }
            preliminaryRefs.values.toList().chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            val refsToDelete = linkedMapOf<String, com.google.firebase.firestore.DocumentReference>()
            refsToDelete[userRef.path] = userRef

            val protectedSubcollections = listOf(
                "orders",
                "subscriptions",
                "enrollments",
                "lesson_progress",
                "lesson_attendance",
                "assessment_attempts",
                "certificates",
                "notifications",
                "activity_history"
            )
            for (sub in protectedSubcollections) {
                runCatching {
                    userRef.collection(sub).get().await().documents.forEach { doc ->
                        refsToDelete[doc.reference.path] = doc.reference
                    }
                }
            }

            runCatching {
                val ticketsSnap = db.collection("support_tickets")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                for (ticketDoc in ticketsSnap.documents) {
                    runCatching {
                        ticketDoc.reference.collection("messages")
                            .whereEqualTo("ticketOwnerId", uid)
                            .get()
                            .await()
                            .documents
                            .forEach { msgDoc -> refsToDelete[msgDoc.reference.path] = msgDoc.reference }
                    }
                    refsToDelete[ticketDoc.reference.path] = ticketDoc.reference
                }
            }

            runCatching {
                db.collection("certificate_validations")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                    .documents
                    .forEach { doc -> refsToDelete[doc.reference.path] = doc.reference }
            }

            // Ensure users/{uid} + all protected docs commit atomically (up to Firestore's 500-write batch limit)
            val orderedRefs = refsToDelete.values.toList()
            orderedRefs.chunked(490).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            // Best-effort deletion of the Firebase Auth user account as well (skipped safely if re-auth required)
            runCatching { currentUser.delete().await() }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun createOrder(order: Order): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val orderRef = db.collection("users").document(uid).collection("orders").document()
        return try {
            val payload = order.copy(userId = uid, status = OrderStatus.PENDING.name).toCreateMap()
            val batch = db.batch()
            batch.set(orderRef, payload)
            val histRef = db.collection("users").document(uid).collection("activity_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "type" to ActivityType.PURCHASE.name,
                    "title" to "Pedido gerado (${order.paymentMethod})",
                    "details" to order.courseTitles.joinToString(", ").take(450),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun confirmOrderAndEnroll(
        orderId: String,
        gatewayPaymentId: String,
        courses: List<Course>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val orderRef = userRef.collection("orders").document(orderId)
        return try {
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.CONFIRMED.name,
                    "gatewayPaymentId" to gatewayPaymentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            courses.forEach { course ->
                val enrollRef = userRef.collection("enrollments").document(course.id)
                batch.set(
                    enrollRef,
                    Enrollment(
                        userId = uid,
                        courseId = course.id,
                        courseTitle = course.title,
                        courseCategory = course.category,
                        sourceType = "PURCHASE",
                        orderId = orderId,
                        status = "ACTIVE",
                        progressPercent = 0L,
                        completedLessonsCount = 0L,
                        totalLessonsCount = course.lessonCount.coerceAtLeast(1L)
                    ).toCreateMap()
                )
            }
            val notifRef = userRef.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Compra aprovada e matrícula liberada!",
                    "body" to "Seus cursos (${courses.joinToString { it.title }}) já estão disponíveis em Minha Aprendizagem.",
                    "category" to NotificationCategory.ENROLLMENT.name,
                    "targetRoute" to Routes.MY_LEARNING,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val histRef = userRef.collection("activity_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "type" to ActivityType.ENROLLMENT.name,
                    "title" to "Matrícula liberada",
                    "details" to courses.joinToString(", ") { it.title }.take(450),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun createOrActivateSubscription(
        plan: SubscriptionPlan,
        paymentMethod: PaymentMethod,
        gatewayPaymentId: String?,
        confirmed: Boolean,
        boletoUrl: String?,
        boletoLine: String?,
        pixPayload: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val subRef = userRef.collection("subscriptions").document("current")
        val durationDays = if (plan.billingCycle == "ANNUAL") 365L else 30L
        val expiresAt = System.currentTimeMillis() + durationDays * 24L * 3600L * 1000L

        return try {
            // Create PENDING first to satisfy strict transition rules, then activate if confirmed
            val pendingSub = Subscription(
                userId = uid,
                planId = plan.id,
                planName = plan.name,
                billingCycle = plan.billingCycle,
                priceCents = plan.priceCents,
                paymentMethod = paymentMethod.name,
                status = SubscriptionStatus.PENDING.name,
                gatewayPaymentId = gatewayPaymentId,
                boletoUrl = boletoUrl,
                boletoIdentificationField = boletoLine,
                pixPayload = pixPayload,
                expiresAtMillis = expiresAt
            )
            subRef.set(pendingSub.toCreateMap()).await()

            if (confirmed && !gatewayPaymentId.isNullOrBlank()) {
                val batch = db.batch()
                batch.update(
                    subRef,
                    mapOf(
                        "status" to SubscriptionStatus.ACTIVE.name,
                        "gatewayPaymentId" to gatewayPaymentId,
                        "expiresAtMillis" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val notifRef = userRef.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Assinatura ${plan.name} ativada!",
                        "body" to "Você já pode acessar todos os cursos incluídos no seu plano.",
                        "category" to NotificationCategory.SUBSCRIPTION.name,
                        "targetRoute" to Routes.CATALOG,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val histRef = userRef.collection("activity_history").document()
                batch.set(
                    histRef,
                    mapOf(
                        "userId" to uid,
                        "type" to ActivityType.SUBSCRIPTION.name,
                        "title" to "Assinatura ativada: ${plan.name}",
                        "details" to "Ciclo ${plan.billingCycle} via ${paymentMethod.label}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun activatePendingSubscription(gatewayPaymentId: String, planName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val subRef = userRef.collection("subscriptions").document("current")
        return try {
            val expiresAt = System.currentTimeMillis() + 30L * 24L * 3600L * 1000L
            subRef.update(
                mapOf(
                    "status" to SubscriptionStatus.ACTIVE.name,
                    "gatewayPaymentId" to gatewayPaymentId,
                    "expiresAtMillis" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userRef.collection("notifications").add(
                mapOf(
                    "userId" to uid,
                    "title" to "Assinatura $planName confirmada!",
                    "body" to "Seu acesso recorrente foi liberado.",
                    "category" to NotificationCategory.SUBSCRIPTION.name,
                    "targetRoute" to Routes.SUBSCRIPTIONS,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun enrollViaSubscription(course: Course): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val enrollRef = userRef.collection("enrollments").document(course.id)
        return try {
            val batch = db.batch()
            batch.set(
                enrollRef,
                Enrollment(
                    userId = uid,
                    courseId = course.id,
                    courseTitle = course.title,
                    courseCategory = course.category,
                    sourceType = "SUBSCRIPTION",
                    status = "ACTIVE",
                    progressPercent = 0L,
                    completedLessonsCount = 0L,
                    totalLessonsCount = course.lessonCount.coerceAtLeast(1L)
                ).toCreateMap()
            )
            val notifRef = userRef.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Matrícula liberada: ${course.title}".take(140),
                    "body" to "Curso desbloqueado pelo seu plano VIP. Bons estudos em Minha Aprendizagem!",
                    "category" to NotificationCategory.ENROLLMENT.name,
                    "targetRoute" to Routes.MY_LEARNING,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, enrollRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelSubscription(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val subRef = db.collection("users").document(uid).collection("subscriptions").document("current")
        return try {
            subRef.update(
                mapOf(
                    "status" to SubscriptionStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveLessonProgress(
        course: Course,
        lessonId: String,
        completed: Boolean,
        positionSeconds: Long,
        allCompletedLessonIdsForCourse: Set<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val key = "${course.id}_$lessonId"
        val progressRef = userRef.collection("lesson_progress").document(key)
        val enrollRef = userRef.collection("enrollments").document(course.id)
        return try {
            val existing = progressRef.get().await()
            if (!existing.exists()) {
                progressRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id,
                        "lessonId" to lessonId,
                        "completed" to completed,
                        "lastPositionSeconds" to positionSeconds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                progressRef.update(
                    mapOf(
                        "completed" to completed,
                        "lastPositionSeconds" to positionSeconds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val updatedCompletedSet = if (completed) allCompletedLessonIdsForCourse + lessonId else allCompletedLessonIdsForCourse - lessonId
            val total = course.lessonCount.coerceAtLeast(1L)
            val completedCount = updatedCompletedSet.size.toLong().coerceAtMost(total)
            val percent = ((completedCount * 100L) / total).coerceIn(0L, 100L)

            val enrollSnap = enrollRef.get().await()
            if (enrollSnap.exists()) {
                enrollRef.update(
                    mapOf(
                        "progressPercent" to percent,
                        "lastLessonId" to lessonId,
                        "completedLessonsCount" to completedCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (completed) {
                userRef.collection("activity_history").add(
                    mapOf(
                        "userId" to uid,
                        "type" to ActivityType.LESSON_COMPLETED.name,
                        "title" to "Aula concluída (${course.title})",
                        "details" to "Progresso atual: $percent%",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progressRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitAssessmentAttempt(
        attempt: AssessmentAttempt
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val attemptRef = userRef.collection("assessment_attempts").document()
        return try {
            @Suppress("UNCHECKED_CAST")
            val payload = mapOf(
                "userId" to uid,
                "courseId" to attempt.courseId,
                "assessmentId" to attempt.assessmentId,
                "assessmentTitle" to attempt.assessmentTitle,
                "objectiveScore" to attempt.objectiveScore,
                "essayAnswer" to attempt.essayAnswer,
                "finalScore" to attempt.finalScore,
                "passed" to attempt.passed,
                "status" to attempt.status,
                "feedback" to attempt.feedback,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(attemptRef, payload)
            val histRef = userRef.collection("activity_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "type" to ActivityType.ASSESSMENT.name,
                    "title" to "Avaliação: ${attempt.assessmentTitle}",
                    "details" to "Nota: ${attempt.finalScore}% (${if (attempt.passed) "Aprovado" else "Em análise / Não atingiu nota mínima"})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = userRef.collection("notifications").document()
            val notifTitle = if (attempt.status == "PENDING_REVIEW") {
                "Avaliação enviada: ${attempt.assessmentTitle}"
            } else {
                "Resultado: ${attempt.assessmentTitle}"
            }.take(140)
            val notifBody = if (attempt.status == "PENDING_REVIEW") {
                "Sua resposta discursiva foi recebida e aguarda correção da equipe FUTURE."
            } else {
                "Nota obtida: ${attempt.finalScore}%. ${if (attempt.passed) "Parabéns pela aprovação!" else "Revise o conteúdo e tente novamente."}"
            }.take(500)
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to notifTitle,
                    "body" to notifBody,
                    "category" to NotificationCategory.ASSESSMENT.name,
                    "targetRoute" to Routes.ASSESSMENTS,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptRef.path)
            Result.failure(e)
        }
    }

    suspend fun issueCertificateIfEligible(
        studentName: String,
        course: Course,
        finalScore: Long
    ): Result<Certificate> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        val certRef = userRef.collection("certificates").document(course.id)
        return try {
            val existing = certRef.get().await()
            if (existing.exists()) {
                val cert = existing.toObject(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (cert != null) return Result.success(cert)
            }
            val code = "FUT-${UUID.randomUUID().toString().take(8).uppercase()}"
            val dateLabel = formatDateOnlyPtBr(Timestamp.now())
            val valRef = db.collection("certificate_validations").document(code)

            val courseHours = ((course.effectiveWorkloadMinutes + 59L) / 60L).coerceIn(1L, 1000L)
            val courseMinutes = course.effectiveWorkloadMinutes
            val batch = db.batch()
            batch.set(
                certRef,
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName,
                    "courseId" to course.id,
                    "courseTitle" to course.title,
                    "workloadHours" to courseHours,
                    "workloadMinutes" to courseMinutes,
                    "finalScore" to finalScore,
                    "validationCode" to code,
                    "issuedAtLabel" to dateLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                valRef,
                mapOf(
                    "code" to code,
                    "userId" to uid,
                    "studentDisplayName" to studentName,
                    "courseTitle" to course.title,
                    "workloadHours" to courseHours,
                    "workloadMinutes" to courseMinutes,
                    "issuedAtLabel" to dateLabel,
                    "valid" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = userRef.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Certificado liberado!",
                    "body" to "Seu certificado de ${course.title} (Código $code) já pode ser baixado em PDF.",
                    "category" to NotificationCategory.CERTIFICATE.name,
                    "targetRoute" to Routes.CERTIFICATES,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val histRef = userRef.collection("activity_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "type" to ActivityType.CERTIFICATE.name,
                    "title" to "Certificado emitido: ${course.title}",
                    "details" to "Código de autenticidade: $code",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(
                Certificate(
                    id = course.id,
                    userId = uid,
                    studentName = studentName,
                    courseId = course.id,
                    courseTitle = course.title,
                    workloadHours = courseHours,
                    workloadMinutes = courseMinutes,
                    finalScore = finalScore,
                    validationCode = code,
                    issuedAtLabel = dateLabel
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, certRef.path)
            Result.failure(e)
        }
    }

    suspend fun verifyCertificateCode(code: String): Result<CertificateValidation?> {
        val clean = code.trim().uppercase()
        if (!InputSecurity.isSafeFirestoreId(clean)) {
            return Result.failure(IllegalArgumentException("Informe um código de autenticidade válido."))
        }
        val path = "certificate_validations/$clean"
        return try {
            requireUserId()
            val snap = db.collection("certificate_validations").document(clean).get().await()
            Result.success(snap.toObject(CertificateValidation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        if (!InputSecurity.isSafeFirestoreId(notificationId)) {
            return Result.failure(IllegalArgumentException("Notificação inválida."))
        }
        val ref = db.collection("users").document(uid).collection("notifications").document(notificationId.trim())
        return try {
            ref.update(mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(
        userName: String,
        userPhotoUrl: String?,
        subject: String,
        category: String,
        initialMessage: String,
        attachmentName: String?,
        imageUrl: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanSubj = subject.trim().take(160)
        val cleanMsg = initialMessage.trim().take(2000)

        val subjMod = ContentModeration.moderateText(cleanSubj)
        if (!subjMod.allowed) {
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.MODERATION, "StudentRepository.createSupportTicket", "Assunto retido (${subjMod.violationType?.name})")
            }
            return Result.failure(IllegalArgumentException(subjMod.reason ?: "Assunto não permitido."))
        }
        val msgMod = ContentModeration.moderateText(cleanMsg)
        if (!msgMod.allowed) {
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.MODERATION, "StudentRepository.createSupportTicket", "Mensagem inicial retida (${msgMod.violationType?.name})")
            }
            return Result.failure(IllegalArgumentException(msgMod.reason ?: "Mensagem não permitida."))
        }
        val cleanImg = imageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        val cleanAvatar = userPhotoUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }

        val ticketRef = db.collection("support_tickets").document()
        return try {
            val batch = db.batch()
            @Suppress("UNCHECKED_CAST")
            val ticketMap = mapOf(
                "userId" to uid,
                "userName" to userName.take(120).ifBlank { "Aluno FUTURE" },
                "userPhotoUrl" to cleanAvatar,
                "subject" to cleanSubj,
                "category" to category.take(60),
                "status" to TicketStatus.OPEN.name,
                "lastMessage" to cleanMsg.ifBlank { if (cleanImg != null) "[Imagem verificada]" else "" }.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(ticketRef, ticketMap)

            val msgRef = ticketRef.collection("messages").document()
            @Suppress("UNCHECKED_CAST")
            val msgMap = mapOf(
                "ticketOwnerId" to uid,
                "senderId" to uid,
                "senderName" to userName.take(120).ifBlank { "Aluno FUTURE" },
                "senderPhotoUrl" to cleanAvatar,
                "fromAdmin" to false,
                "text" to cleanMsg,
                "attachmentName" to attachmentName?.take(200),
                "imageUrl" to cleanImg,
                "imageVerified" to (cleanImg != null),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(msgRef, msgMap)

            val histRef = db.collection("users").document(uid).collection("activity_history").document()
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "type" to ActivityType.SUPPORT.name,
                    "title" to "Atendimento aberto: ${cleanSubj.take(60)}",
                    "details" to category,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ticketRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ticketRef.path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "StudentRepository.createSupportTicket", e.message ?: "Erro ao criar chamado")
            }
            Result.failure(e)
        }
    }

    suspend fun sendSupportMessage(
        ticketId: String,
        ticketOwnerId: String,
        senderName: String,
        senderPhotoUrl: String?,
        fromAdmin: Boolean,
        text: String,
        attachmentName: String?,
        imageUrl: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanMsg = text.trim().take(2000)
        if (!fromAdmin && cleanMsg.isNotBlank()) {
            val moderation = ContentModeration.moderateText(cleanMsg)
            if (!moderation.allowed) {
                appContext?.let {
                    AppErrorLogger.logError(
                        it,
                        SystemErrorCategory.MODERATION,
                        "StudentRepository.sendSupportMessage",
                        "Mensagem retida pela moderação (${moderation.violationType?.name})"
                    )
                }
                return Result.failure(IllegalArgumentException(moderation.reason ?: "Mensagem bloqueada pela moderação."))
            }
        }
        val cleanImg = imageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        if (cleanMsg.isBlank() && cleanImg == null) {
            return Result.failure(IllegalArgumentException("Digite uma mensagem ou anexe uma imagem válida."))
        }
        val cleanAvatar = senderPhotoUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        val ticketRef = db.collection("support_tickets").document(ticketId)
        val msgRef = ticketRef.collection("messages").document()
        return try {
            val ticketSnap = if (fromAdmin) runCatching { ticketRef.get().await() }.getOrNull() else null
            val ticketSubject = ticketSnap?.getString("subject").orEmpty().trim()
            val batch = db.batch()
            @Suppress("UNCHECKED_CAST")
            val msgMap = mapOf(
                "ticketOwnerId" to ticketOwnerId,
                "senderId" to uid,
                "senderName" to senderName.take(120),
                "senderPhotoUrl" to cleanAvatar,
                "fromAdmin" to fromAdmin,
                "text" to cleanMsg,
                "attachmentName" to attachmentName?.take(200),
                "imageUrl" to cleanImg,
                "imageVerified" to (cleanImg != null),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(msgRef, msgMap)
            batch.update(
                ticketRef,
                mapOf(
                    "lastMessage" to cleanMsg.ifBlank { "[Imagem verificada]" }.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (fromAdmin) {
                val notifRef = db.collection("users").document(ticketOwnerId).collection("notifications").document()
                val notifTitle = if (ticketSubject.isNotBlank()) {
                    "Chamado: ${ticketSubject.take(100)}"
                } else {
                    "Nova resposta no suporte"
                }.take(140)
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to ticketOwnerId,
                        "title" to notifTitle,
                        "body" to cleanMsg.ifBlank { "A equipe FUTURE respondeu com uma imagem." }.take(450),
                        "category" to NotificationCategory.SUPPORT.name,
                        "targetRoute" to Routes.supportTicket(ticketId, ticketOwnerId),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "StudentRepository.sendSupportMessage", e.message ?: "Erro ao enviar mensagem")
            }
            Result.failure(e)
        }
    }

    suspend fun recordAttendanceHeartbeat(
        course: Course,
        lessonId: String,
        lessonTitle: String,
        deltaSeconds: Long
    ): Result<LessonAttendance> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val safeDelta = deltaSeconds.coerceIn(1L, 120L)
        val docKey = "${course.id}_$lessonId"
        val userRef = db.collection("users").document(uid)
        val attRef = userRef.collection("lesson_attendance").document(docKey)
        return try {
            val snap = attRef.get().await()
            val prevSeconds = (snap.getLong("attendedSeconds") ?: 0L).coerceAtLeast(0L)
            val nextSeconds = (prevSeconds + safeDelta).coerceAtMost(86_400L)
            val status = if (nextSeconds > 3600L) AttendanceStatus.PRESENT.name else AttendanceStatus.ABSENT.name

            if (!snap.exists()) {
                attRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id,
                        "lessonId" to lessonId,
                        "lessonTitle" to lessonTitle.take(160),
                        "attendedSeconds" to nextSeconds,
                        "attendanceStatus" to status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                attRef.update(
                    mapOf(
                        "lessonTitle" to lessonTitle.take(160),
                        "attendedSeconds" to nextSeconds,
                        "attendanceStatus" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recompute course certificate progress based on the admin-configured course duration (in minutes)
            val allAttSnap = userRef.collection("lesson_attendance")
                .whereEqualTo("courseId", course.id)
                .get()
                .await()
            val totalSecondsForCourse = allAttSnap.documents.sumOf { (it.getLong("attendedSeconds") ?: 0L).coerceAtLeast(0L) }
            val totalLessons = course.lessonCount.coerceAtLeast(1L)
            val requiredTotalSeconds = course.requiredStudySeconds.coerceAtLeast(60L)
            val perLessonTargetSeconds = (requiredTotalSeconds / totalLessons).coerceAtLeast(60L)
            val presentCount = allAttSnap.documents.count {
                (it.getLong("attendedSeconds") ?: 0L) >= perLessonTargetSeconds
            }.toLong()
            val certProgress = calculateCourseCertificateProgressPercent(
                totalCourseAttendedSeconds = totalSecondsForCourse,
                requiredCourseMinutes = course.effectiveWorkloadMinutes
            )

            val enrollRef = userRef.collection("enrollments").document(course.id)
            if (enrollRef.get().await().exists()) {
                enrollRef.update(
                    mapOf(
                        "attendedLessonsCount" to presentCount.coerceAtMost(totalLessons),
                        "certificateProgressPercent" to certProgress,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                LessonAttendance(
                    id = docKey,
                    userId = uid,
                    courseId = course.id,
                    lessonId = lessonId,
                    lessonTitle = lessonTitle,
                    attendedSeconds = nextSeconds,
                    attendanceStatus = status
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, attRef.path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.LESSON, "StudentRepository.recordAttendanceHeartbeat", e.message ?: "Erro ao salvar frequência")
            }
            Result.failure(e)
        }
    }

    suspend fun submitReport(report: UserReport): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanReason = report.reason.trim().take(120)
        val cleanDetails = report.details.trim().take(1500)
        if (cleanReason.isBlank() || cleanDetails.length < 6) {
            return Result.failure(IllegalArgumentException("Descreva o motivo e os detalhes da denúncia (mínimo 6 caracteres)."))
        }
        val ref = db.collection("reports").document()
        return try {
            val payload = report.copy(
                reporterId = uid,
                reporterName = report.reporterName.trim().take(120).ifBlank { "Aluno FUTURE" },
                reason = cleanReason,
                details = cleanDetails,
                status = ReportStatus.OPEN.name,
                adminNotes = null
            ).toCreateMap()
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "StudentRepository.submitReport", e.message ?: "Erro ao enviar denúncia")
            }
            Result.failure(e)
        }
    }

    fun observeFavoriteCourseIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("favorites")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }

    suspend fun toggleFavoriteCourse(courseId: String, currentlyFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        if (!InputSecurity.isSafeFirestoreId(courseId)) {
            return Result.failure(IllegalArgumentException("Curso inválido."))
        }
        val favRef = db.collection("users").document(uid).collection("favorites").document(courseId)
        return try {
            if (currentlyFavorite) {
                favRef.delete().await()
            } else {
                favRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to courseId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, favRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLessonPlaybackPosition(
        course: Course,
        lessonId: String,
        positionSeconds: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val safeSec = positionSeconds.coerceAtLeast(0L)
        val userRef = db.collection("users").document(uid)
        val progressRef = userRef.collection("lesson_progress").document("${course.id}_$lessonId")
        return try {
            val snap = progressRef.get().await()
            if (!snap.exists()) {
                progressRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id,
                        "lessonId" to lessonId,
                        "completed" to false,
                        "lastPositionSeconds" to safeSec,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                progressRef.update(
                    mapOf(
                        "lastPositionSeconds" to safeSec,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val enrollRef = userRef.collection("enrollments").document(course.id)
            if (enrollRef.get().await().exists()) {
                enrollRef.update(
                    mapOf(
                        "lastLessonId" to lessonId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Posição não atualizada"))
        }
    }

    suspend fun submitCourseReview(
        courseId: String,
        authorName: String,
        rating: Long,
        comment: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanComment = comment.trim().take(1000)
        if (cleanComment.isNotBlank()) {
            val mod = ContentModeration.moderateText(cleanComment)
            if (!mod.allowed) {
                return Result.failure(IllegalArgumentException(mod.reason ?: "Avaliação bloqueada pela moderação."))
            }
        }
        val reviewRef = db.collection("courses").document(courseId).collection("reviews").document(uid)
        return try {
            val existing = reviewRef.get().await()
            val payload = mapOf(
                "courseId" to courseId,
                "userId" to uid,
                "authorName" to authorName.trim().take(120).ifBlank { "Aluno FUTURE" },
                "rating" to rating.coerceIn(1L, 5L),
                "comment" to cleanComment,
                "createdAt" to (existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reviewRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reviewRef.path)
            Result.failure(e)
        }
    }

    suspend fun askLessonQuestion(
        courseId: String,
        lessonId: String,
        lessonTitle: String,
        authorName: String,
        questionText: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanQuestion = questionText.trim().take(1200)
        if (cleanQuestion.length < 3) {
            return Result.failure(IllegalArgumentException("Escreva sua dúvida com pelo menos 3 caracteres."))
        }
        val mod = ContentModeration.moderateText(cleanQuestion)
        if (!mod.allowed) {
            return Result.failure(IllegalArgumentException(mod.reason ?: "Dúvida bloqueada pela moderação."))
        }
        val qRef = db.collection("courses").document(courseId).collection("lesson_questions").document()
        return try {
            qRef.set(
                mapOf(
                    "courseId" to courseId,
                    "lessonId" to lessonId,
                    "lessonTitle" to lessonTitle.take(160),
                    "userId" to uid,
                    "authorName" to authorName.trim().take(120).ifBlank { "Aluno FUTURE" },
                    "questionText" to cleanQuestion,
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(qRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, qRef.path)
            Result.failure(e)
        }
    }

    suspend fun validateCouponPreview(rawCode: String): Result<Coupon> {
        val clean = rawCode.trim().uppercase()
        if (!InputSecurity.isSafeFirestoreId(clean)) {
            return Result.failure(IllegalArgumentException("Código de cupom inválido."))
        }
        return try {
            requireUserId()
            val snap = db.collection("coupons").document(clean).get().await()
            val coupon = snap.toObject(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(NoSuchElementException("Cupom não encontrado."))
            if (!coupon.isCurrentlyValid()) {
                return Result.failure(IllegalStateException("Este cupom está inativo, expirado ou esgotado."))
            }
            Result.success(coupon)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeMyRefundRequests(userId: String): Flow<List<RefundRequest>> =
        db.collection("refund_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RefundRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun createLocalRefundRequest(order: Order, userName: String, reason: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanReason = reason.trim().take(600)
        if (cleanReason.length < 5) {
            return Result.failure(IllegalArgumentException("Descreva o motivo do reembolso (mínimo 5 caracteres)."))
        }
        if (!com.example.domain.model.isOrderEligibleFor7DayRefund(order)) {
            return Result.failure(IllegalStateException("Apenas pedidos confirmados há até 7 dias podem solicitar estorno (CDC Art. 49)."))
        }
        val ref = db.collection("refund_requests").document()
        return try {
            ref.set(
                mapOf(
                    "orderId" to order.id,
                    "userId" to uid,
                    "userName" to userName.trim().take(120).ifBlank { "Aluno FUTURE" },
                    "totalCents" to order.totalCents,
                    "courseTitles" to order.courseTitles,
                    "reason" to cleanReason,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }
}
