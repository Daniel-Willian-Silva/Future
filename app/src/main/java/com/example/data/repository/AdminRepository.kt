package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.core.AdminFirestoreOperationException
import com.example.core.InputSecurity
import com.example.core.LessonMediaStore
import com.example.core.OperationType
import com.example.core.formatBrlFromCents
import com.example.core.handleFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.Course
import com.example.domain.model.Enrollment
import com.example.domain.model.FeedPost
import com.example.domain.model.LessonContent
import com.example.domain.model.NotificationCategory
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.ReportStatus
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SupportTicket
import com.example.domain.model.SystemErrorLog
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserProfile
import com.example.domain.model.UserReport
import com.example.ui.navigation.Routes
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.Normalizer

class AdminRepository(
    private val injectedDb: FirebaseFirestore? = null,
    private val dbId: String = ""
) {

    constructor(db: FirebaseFirestore) : this(
        injectedDb = db,
        dbId = ""
    )

    constructor(context: Context) : this(
        injectedDb = null,
        dbId = context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val db: FirebaseFirestore
        get() = injectedDb ?: FirebaseFirestore.getInstance(dbId)

    companion object {
        const val ROOT_ADMIN_EMAIL = "danielwilliandasilva@gmail.com"
    }

    private val auth get() = Firebase.auth

    private fun buildValidDocId(rawName: String, fallbackPrefix: String): String {
        val normalized = Normalizer.normalize(rawName, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
        val suffix = (System.currentTimeMillis() % 100_000L).toString()
        val base = if (normalized.isNotBlank()) "${normalized}_$suffix" else "${fallbackPrefix}_$suffix"
        return base.take(80)
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        val signInProvider = try {
            user.getIdToken(false).await().signInProvider
        } catch (_: Exception) {
            null
        }
        if (signInProvider != GoogleAuthProvider.PROVIDER_ID) {
            return false
        }
        val cleanEmail = user.email?.trim()?.lowercase()
        if (user.isEmailVerified && cleanEmail != null) {
            if (cleanEmail == ROOT_ADMIN_EMAIL) return true
            val isDelegatedEmail = try {
                db.collection("admin_emails").document(cleanEmail).get().await().exists()
            } catch (_: Exception) {
                false
            }
            if (isDelegatedEmail) return true
        }
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeAdminEmails(): Flow<List<String>> =
        db.collection("admin_emails")
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { (it.getString("email") ?: it.id).trim().lowercase().takeIf(String::isNotBlank) }
                    .distinct()
                    .sorted()
            }

    fun observeAdminUids(): Flow<Set<String>> =
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.documents.map { it.id }.toSet()
            }

    suspend fun grantAdminByEmail(rawEmail: String): Result<Unit> {
        val cleanEmail = rawEmail.trim().lowercase()
        if (cleanEmail.length !in 3..160 || !cleanEmail.contains("@") || !cleanEmail.substringAfter("@").contains(".")) {
            return Result.failure(IllegalArgumentException("Informe um e-mail Google válido."))
        }
        if (cleanEmail == ROOT_ADMIN_EMAIL) {
            return Result.failure(IllegalArgumentException("Este e-mail já é o administrador principal."))
        }
        val emailRef = db.collection("admin_emails").document(cleanEmail)
        return try {
            val batch = db.batch()
            val grantedBy = auth.currentUser?.email?.trim()?.lowercase() ?: auth.currentUser?.uid ?: "admin"
            batch.set(
                emailRef,
                mapOf(
                    "email" to cleanEmail,
                    "grantedBy" to grantedBy,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val matchingUsers = db.collection("users").get().await().documents
                .filter { it.getString("email")?.trim()?.lowercase() == cleanEmail }
            matchingUsers.forEach { userDoc ->
                batch.set(
                    db.collection("admins").document(userDoc.id),
                    mapOf(
                        "email" to cleanEmail,
                        "grantedBy" to grantedBy,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, emailRef.path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdminByEmail(rawEmail: String): Result<Unit> {
        val cleanEmail = rawEmail.trim().lowercase()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("E-mail inválido."))
        }
        if (cleanEmail == ROOT_ADMIN_EMAIL) {
            return Result.failure(IllegalArgumentException("O administrador principal não pode ser removido."))
        }
        val emailRef = db.collection("admin_emails").document(cleanEmail)
        return try {
            val batch = db.batch()
            batch.delete(emailRef)

            val adminDocs = db.collection("admins").get().await().documents
                .filter { it.getString("email")?.trim()?.lowercase() == cleanEmail }
            adminDocs.forEach { batch.delete(it.reference) }

            val matchingUsers = db.collection("users").get().await().documents
                .filter { it.getString("email")?.trim()?.lowercase() == cleanEmail }
            matchingUsers.forEach { userDoc ->
                batch.delete(db.collection("admins").document(userDoc.id))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, emailRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserAdmin(user: UserProfile, makeAdmin: Boolean): Result<Unit> {
        val cleanEmail = user.email.trim().lowercase()
        if (!makeAdmin && cleanEmail == ROOT_ADMIN_EMAIL) {
            return Result.failure(IllegalArgumentException("O administrador principal não pode ser removido."))
        }
        if (user.userId.isBlank()) {
            return Result.failure(IllegalArgumentException("Usuário inválido."))
        }
        val adminRef = db.collection("admins").document(user.userId)
        val hasValidEmail = cleanEmail.length in 3..160 && cleanEmail.contains("@") && cleanEmail.substringAfter("@").contains(".")
        val emailRef = if (hasValidEmail) db.collection("admin_emails").document(cleanEmail) else null
        return try {
            val batch = db.batch()
            if (makeAdmin) {
                val grantedBy = auth.currentUser?.email?.trim()?.lowercase() ?: auth.currentUser?.uid ?: "admin"
                batch.set(
                    adminRef,
                    mapOf(
                        "email" to cleanEmail,
                        "fullName" to user.fullName,
                        "grantedBy" to grantedBy,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (emailRef != null) {
                    batch.set(
                        emailRef,
                        mapOf(
                            "email" to cleanEmail,
                            "grantedBy" to grantedBy,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.delete(adminRef)
                if (emailRef != null) {
                    batch.delete(emailRef)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, adminRef.path)
            Result.failure(e)
        }
    }

    fun observeAllCoursesAdmin(): Flow<List<Course>> =
        db.collection("courses")
            .snapshots()
            .map { snap ->
                snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllFeedPostsAdmin(): Flow<List<FeedPost>> =
        db.collection("feed_posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(FeedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayOrder }
            }

    fun observeAllPlansAdmin(): Flow<List<SubscriptionPlan>> =
        db.collection("subscription_plans")
            .snapshots()
            .map { snap ->
                snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.priceCents }
            }

    fun observeCourseLessonsAdmin(courseId: String): Flow<List<LessonContent>> =
        db.collection("courses").document(courseId)
            .collection("lesson_contents")
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonContent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<LessonContent> { it.moduleOrder }.thenBy { it.lessonOrder })
            }

    fun observeCourseAssessmentsAdmin(courseId: String): Flow<List<Assessment>> =
        db.collection("courses").document(courseId)
            .collection("assessments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Assessment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllSupportTicketsAdmin(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllReportsAdmin(): Flow<List<UserReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeSystemErrorLogsAdmin(): Flow<List<SystemErrorLog>> =
        db.collection("system_error_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(SystemErrorLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(100)
            }

    suspend fun fetchAllOrdersSnapshot(): Result<List<Order>> =
        try {
            val snap = db.collectionGroup("orders").get().await()
            Result.success(
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "collectionGroup/orders")
            Result.failure(e)
        }

    suspend fun fetchAllSubscriptionsSnapshot(): Result<List<Subscription>> =
        try {
            val snap = db.collectionGroup("subscriptions").get().await()
            Result.success(
                snap.toObjects(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "collectionGroup/subscriptions")
            Result.failure(e)
        }

    suspend fun fetchPendingEssayAttempts(): Result<List<AssessmentAttempt>> =
        try {
            val snap = db.collectionGroup("assessment_attempts")
                .whereEqualTo("status", "PENDING_REVIEW")
                .get()
                .await()
            Result.success(
                snap.toObjects(AssessmentAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "collectionGroup/assessment_attempts")
            Result.failure(e)
        }

    suspend fun saveCourse(course: Course): Result<String> {
        val docId = course.id.ifBlank { buildValidDocId(course.title, "curso") }
        if (!InputSecurity.isSafeFirestoreId(docId)) {
            return Result.failure(IllegalArgumentException("Identificador de curso inválido."))
        }
        val courseRef = db.collection("courses").document(docId)
        val cleanImageUrl = course.coverImageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        val cleanPromoCents = course.promoPriceCents?.takeIf { it in 1 until course.priceCents }

        return try {
            val existing = courseRef.get().await()
            val wasPublished = existing.exists() && (existing.getBoolean("published") == true)
            if (!existing.exists()) {
                val totalMinutes = course.effectiveWorkloadMinutes
                val derivedHours = ((totalMinutes + 59L) / 60L).coerceIn(1L, 1000L)
                val prepared = course.copy(
                    id = docId,
                    workloadHours = derivedHours,
                    workloadMinutes = totalMinutes,
                    promoPriceCents = cleanPromoCents,
                    coverImageUrl = cleanImageUrl,
                    moduleCount = course.moduleCount.coerceIn(1L, 50L),
                    lessonCount = course.lessonCount.coerceIn(1L, 200L)
                )
                courseRef.set(prepared.toCreateMap()).await()
            } else {
                val totalMinutes = course.effectiveWorkloadMinutes
                val derivedHours = ((totalMinutes + 59L) / 60L).coerceIn(1L, 1000L)
                val updateMap = mutableMapOf<String, Any>(
                    "title" to course.title.trim(),
                    "subtitle" to course.subtitle.trim(),
                    "description" to course.description.trim(),
                    "category" to course.category,
                    "subcategory" to course.subcategory.trim(),
                    "objectives" to course.objectives.take(20),
                    "workloadHours" to derivedHours,
                    "workloadMinutes" to totalMinutes,
                    "difficulty" to course.difficulty,
                    "targetAudience" to course.targetAudience.trim(),
                    "prerequisites" to course.prerequisites.trim(),
                    "priceCents" to course.priceCents.coerceIn(0L, 10_000_000L),
                    "promoPriceCents" to (cleanPromoCents ?: FieldValue.delete()),
                    "includedInSubscription" to course.includedInSubscription,
                    "instructorName" to course.instructorName.trim(),
                    "minPassingScore" to course.minPassingScore.coerceIn(0L, 100L),
                    "featured" to course.featured,
                    "popular" to course.popular,
                    "published" to course.published,
                    "coverKey" to course.coverKey,
                    "coverImageUrl" to (cleanImageUrl ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                courseRef.update(updateMap).await()
            }
            if (course.published && !wasPublished) {
                runCatching {
                    val summary = course.subtitle.trim()
                        .ifBlank { course.description.trim() }
                        .ifBlank { "Confira as aulas e conteúdos disponíveis no catálogo FUTURE." }
                        .take(220)
                    broadcastNotificationToAllUsers(
                        title = "Novo curso: ${course.title.trim().take(100)}",
                        body = "$summary • ${formatBrlFromCents(course.effectivePriceCents)}",
                        category = NotificationCategory.ENROLLMENT,
                        targetRoute = Routes.courseDetail(docId)
                    )
                }
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, courseRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCoursePublished(course: Course): Result<Unit> {
        val ref = db.collection("courses").document(course.id)
        return try {
            val nextPublished = !course.published
            ref.update(
                mapOf(
                    "published" to nextPublished,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (nextPublished) {
                runCatching {
                    val summary = course.subtitle.trim()
                        .ifBlank { course.description.trim() }
                        .ifBlank { "Curso liberado no catálogo FUTURE." }
                        .take(220)
                    broadcastNotificationToAllUsers(
                        title = "Novo curso: ${course.title.trim().take(100)}",
                        body = "$summary • ${formatBrlFromCents(course.effectivePriceCents)}",
                        category = NotificationCategory.ENROLLMENT,
                        targetRoute = Routes.courseDetail(course.id)
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> {
        val courseRef = db.collection("courses").document(courseId)
        return try {
            val refsToDelete = mutableListOf<DocumentReference>()
            val lessons = courseRef.collection("lesson_contents").get().await()
            lessons.documents.forEach { lessonDoc ->
                val mediaDocs = lessonDoc.reference.collection("lesson_media").get().await()
                mediaDocs.documents.forEach { mediaDoc ->
                    val chunks = mediaDoc.reference.collection("chunks").get().await()
                    chunks.documents.forEach { refsToDelete.add(it.reference) }
                    refsToDelete.add(mediaDoc.reference)
                }
                refsToDelete.add(lessonDoc.reference)
            }
            val assessments = courseRef.collection("assessments").get().await()
            assessments.documents.forEach { refsToDelete.add(it.reference) }
            refsToDelete.add(courseRef)
            deleteInChunks(refsToDelete)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, courseRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveLesson(courseId: String, lesson: LessonContent): Result<Unit> {
        if (!InputSecurity.isSafeFirestoreId(courseId)) {
            return Result.failure(IllegalArgumentException("Identificador de curso inválido."))
        }
        val lessonId = lesson.id.ifBlank { buildValidDocId(lesson.title, "aula") }
        if (!InputSecurity.isSafeFirestoreId(lessonId)) {
            return Result.failure(IllegalArgumentException("Identificador de aula inválido."))
        }
        val lessonRef = db.collection("courses").document(courseId)
            .collection("lesson_contents").document(lessonId)
        val cleanGuide = lesson.studyGuideText?.trim()?.take(5000)?.takeIf { it.isNotBlank() }
        val cleanVideo = lesson.videoUrl?.trim()?.take(500)?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
        val cleanImage = lesson.imageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        val cleanMaterial = lesson.materialUrl?.trim()?.take(500)?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
        val cleanModuleTitle = lesson.moduleTitle.trim().take(160).ifBlank { "Módulo 1" }
        val cleanTitle = lesson.title.trim().take(160)
        val cleanBody = lesson.bodyText.trim().take(10_000)

        var activeStage = "salvar aula"
        var activePath = lessonRef.path
        return try {
            val existing = lessonRef.get().await()
            if (!existing.exists()) {
                val prepared = lesson.copy(
                    id = lessonId,
                    courseId = courseId,
                    moduleOrder = lesson.moduleOrder.coerceIn(1L, 50L),
                    moduleTitle = cleanModuleTitle,
                    lessonOrder = lesson.lessonOrder.coerceIn(1L, 200L),
                    title = cleanTitle,
                    durationMinutes = lesson.durationMinutes.coerceIn(1L, 600L),
                    bodyText = cleanBody,
                    studyGuideText = cleanGuide,
                    videoUrl = cleanVideo,
                    imageUrl = cleanImage,
                    materialUrl = cleanMaterial
                )
                lessonRef.set(prepared.toCreateMap()).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "courseId" to courseId,
                    "moduleOrder" to lesson.moduleOrder.coerceIn(1L, 50L),
                    "moduleTitle" to cleanModuleTitle,
                    "lessonOrder" to lesson.lessonOrder.coerceIn(1L, 200L),
                    "title" to cleanTitle,
                    "contentType" to lesson.contentType,
                    "durationMinutes" to lesson.durationMinutes.coerceIn(1L, 600L),
                    "bodyText" to cleanBody,
                    "studyGuideText" to (cleanGuide ?: FieldValue.delete()),
                    "videoUrl" to (cleanVideo ?: FieldValue.delete()),
                    "imageUrl" to (cleanImage ?: FieldValue.delete()),
                    "materialUrl" to (cleanMaterial ?: FieldValue.delete()),
                    "preview" to lesson.preview,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                lessonRef.update(updateMap).await()
            }
            activeStage = "atualizar ementa do curso"
            activePath = db.collection("courses").document(courseId).path
            syncCourseSyllabusFromLessons(courseId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, activePath)
            Result.failure(AdminFirestoreOperationException(activeStage, activePath, e))
        }
    }

    suspend fun moveLessonOrder(
        courseId: String,
        lessons: List<LessonContent>,
        index: Int,
        delta: Int
    ): Result<Unit> {
        val targetIndex = index + delta
        if (index !in lessons.indices || targetIndex !in lessons.indices) {
            return Result.success(Unit)
        }
        val courseRef = db.collection("courses").document(courseId)
        val reordered = lessons.toMutableList()
        val moved = reordered[index]
        val target = reordered[targetIndex]
        val updatedMoved = if (moved.moduleOrder != target.moduleOrder) {
            moved.copy(moduleOrder = target.moduleOrder, moduleTitle = target.moduleTitle)
        } else {
            moved
        }
        reordered[index] = target
        reordered[targetIndex] = updatedMoved

        // Renumber lessonOrder sequentially within each module so ordering stays deterministic.
        val countersByModule = mutableMapOf<Long, Long>()
        return try {
            val batch = db.batch()
            reordered.forEach { item ->
                val nextOrder = (countersByModule[item.moduleOrder] ?: 0L) + 1L
                countersByModule[item.moduleOrder] = nextOrder
                if (item.lessonOrder != nextOrder || item.id == updatedMoved.id) {
                    val ref = courseRef.collection("lesson_contents").document(item.id)
                    batch.update(
                        ref,
                        mapOf(
                            "moduleOrder" to item.moduleOrder.coerceIn(1L, 50L),
                            "moduleTitle" to item.moduleTitle.trim().ifBlank { "Módulo ${item.moduleOrder}" },
                            "lessonOrder" to nextOrder.coerceIn(1L, 200L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            syncCourseSyllabusFromLessons(courseId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, courseRef.path)
            Result.failure(e)
        }
    }

    suspend fun uploadAndSaveLessonMedia(
        context: Context,
        courseId: String,
        lesson: LessonContent,
        localVideoUri: Uri?,
        localPdfUri: Uri?,
        onUploadProgress: (Float) -> Unit = {}
    ): Result<Unit> {
        if (!InputSecurity.isSafeFirestoreId(courseId)) {
            return Result.failure(IllegalArgumentException("Identificador de curso inválido."))
        }
        val lessonId = lesson.id.ifBlank { buildValidDocId(lesson.title, "aula") }
        if (!InputSecurity.isSafeFirestoreId(lessonId)) {
            return Result.failure(IllegalArgumentException("Identificador de aula inválido."))
        }

        val lessonRef = db.collection("courses").document(courseId)
            .collection("lesson_contents").document(lessonId)
        val existingDoc = if (lesson.id.isNotBlank()) runCatching { lessonRef.get().await() }.getOrNull() else null
        val storedPreviousVideoUrl = existingDoc?.getString("videoUrl")?.trim()?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
        val storedPreviousMaterialUrl = existingDoc?.getString("materialUrl")?.trim()?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }

        val keptVideoUrl = lesson.videoUrl?.trim()?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
        val keptImageUrl = lesson.imageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        val keptMaterialUrl = lesson.materialUrl?.trim()?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }

        var uploadedNewVideoUrl: String? = null
        var uploadedNewPdfUrl: String? = null

        val hasBothUploads = localVideoUri != null && localPdfUri != null
        if (localVideoUri != null) {
            val res = LessonMediaStore.uploadLessonMediaToFirestore(
                context = context,
                db = db,
                courseId = courseId,
                lessonId = lessonId,
                kind = "VIDEO",
                uri = localVideoUri,
                onProgress = { p ->
                    val scaled = if (hasBothUploads) p * 0.75f else p
                    onUploadProgress(scaled.coerceIn(0f, 1f))
                }
            )
            if (res.isFailure) {
                return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Falha no envio do vídeo."))
            }
            uploadedNewVideoUrl = res.getOrThrow()
        }

        if (localPdfUri != null) {
            val res = LessonMediaStore.uploadLessonMediaToFirestore(
                context = context,
                db = db,
                courseId = courseId,
                lessonId = lessonId,
                kind = "PDF",
                uri = localPdfUri,
                onProgress = { p ->
                    val scaled = if (hasBothUploads) 0.75f + (p * 0.25f) else p
                    onUploadProgress(scaled.coerceIn(0f, 1f))
                }
            )
            if (res.isFailure) {
                if (uploadedNewVideoUrl != null) {
                    LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewVideoUrl)
                }
                return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Falha no envio do PDF."))
            }
            uploadedNewPdfUrl = res.getOrThrow()
        }

        val finalVideoUrl = uploadedNewVideoUrl ?: keptVideoUrl
        val finalMaterialUrl = uploadedNewPdfUrl ?: keptMaterialUrl

        when (lesson.contentType) {
            com.example.domain.model.LessonContentType.VIDEO.name -> {
                if (finalVideoUrl.isNullOrBlank()) {
                    if (uploadedNewPdfUrl != null) LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewPdfUrl)
                    return Result.failure(IllegalArgumentException("Selecione um vídeo do seu celular para salvar a aula."))
                }
            }
            com.example.domain.model.LessonContentType.IMAGE.name -> {
                if (keptImageUrl.isNullOrBlank()) {
                    if (uploadedNewVideoUrl != null) LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewVideoUrl)
                    if (uploadedNewPdfUrl != null) LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewPdfUrl)
                    return Result.failure(IllegalArgumentException("Selecione uma foto do seu celular para salvar a aula."))
                }
            }
            com.example.domain.model.LessonContentType.PDF.name -> {
                if (finalMaterialUrl.isNullOrBlank()) {
                    if (uploadedNewVideoUrl != null) LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewVideoUrl)
                    return Result.failure(IllegalArgumentException("Selecione um arquivo PDF do seu celular para salvar a aula."))
                }
            }
        }

        val saveRes = saveLesson(
            courseId = courseId,
            lesson = lesson.copy(
                id = lessonId,
                courseId = courseId,
                videoUrl = finalVideoUrl,
                imageUrl = keptImageUrl,
                materialUrl = finalMaterialUrl
            )
        )

        if (saveRes.isSuccess) {
            if (storedPreviousVideoUrl != null && storedPreviousVideoUrl != finalVideoUrl) {
                LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, storedPreviousVideoUrl)
            }
            if (storedPreviousMaterialUrl != null && storedPreviousMaterialUrl != finalMaterialUrl) {
                LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, storedPreviousMaterialUrl)
            }
        } else {
            if (uploadedNewVideoUrl != null) {
                LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewVideoUrl)
            }
            if (uploadedNewPdfUrl != null) {
                LessonMediaStore.deleteFirestoreLessonMediaIfOwned(db, uploadedNewPdfUrl)
            }
        }
        return saveRes
    }

    suspend fun deleteLesson(courseId: String, lessonId: String): Result<Unit> {
        val ref = db.collection("courses").document(courseId)
            .collection("lesson_contents").document(lessonId)
        return try {
            LessonMediaStore.deleteAllLessonMediaUnderLesson(db, courseId, lessonId)
            ref.delete().await()
            syncCourseSyllabusFromLessons(courseId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    private suspend fun syncCourseSyllabusFromLessons(courseId: String) {
        val courseRef = db.collection("courses").document(courseId)
        val snap = courseRef.collection("lesson_contents").get().await()
        val lessons = snap.toObjects(LessonContent::class.java)
            .sortedWith(compareBy<LessonContent> { it.moduleOrder }.thenBy { it.lessonOrder })

        val syllabus = lessons.take(40).map { l ->
            val safeModule = l.moduleTitle.replace("|", "-")
            val safeTitle = l.title.replace("|", "-")
            "${l.id}|${l.moduleOrder}|$safeModule|$safeTitle|${l.contentType}|${l.durationMinutes}|${l.preview}"
        }
        val modules = lessons.map { it.moduleOrder }.distinct().size.toLong().coerceIn(1L, 50L)
        val count = lessons.size.toLong().coerceIn(1L, 200L)
        courseRef.update(
            mapOf(
                "syllabus" to syllabus,
                "moduleCount" to modules,
                "lessonCount" to count,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveAssessment(courseId: String, assessment: Assessment): Result<Unit> {
        val examId = assessment.id.ifBlank { buildValidDocId(assessment.title, "prova") }
        val ref = db.collection("courses").document(courseId)
            .collection("assessments").document(examId)
        val cleanInstructions = assessment.instructions?.trim()?.takeIf { it.isNotBlank() }
        val cleanEssayPrompt = assessment.essayPrompt?.trim()?.takeIf { it.isNotBlank() }
        return try {
            val existing = ref.get().await()
            val prepared = assessment.copy(
                id = examId,
                courseId = courseId,
                instructions = cleanInstructions,
                essayPrompt = cleanEssayPrompt
            )
            if (!existing.exists()) {
                ref.set(prepared.toCreateMap()).await()
            } else {
                ref.update(
                    mapOf(
                        "courseId" to courseId,
                        "title" to prepared.title.trim(),
                        "instructions" to (cleanInstructions ?: FieldValue.delete()),
                        "passingScore" to prepared.passingScore.coerceIn(0L, 100L),
                        "maxScore" to prepared.maxScore.coerceIn(1L, 100L),
                        "timeLimitMinutes" to prepared.timeLimitMinutes.coerceIn(5L, 240L),
                        "maxAttempts" to prepared.maxAttempts.coerceIn(1L, 20L),
                        "allowEssay" to prepared.allowEssay,
                        "essayPrompt" to (cleanEssayPrompt ?: FieldValue.delete()),
                        "questions" to prepared.questions.take(25).map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAssessment(courseId: String, assessmentId: String): Result<Unit> {
        val ref = db.collection("courses").document(courseId)
            .collection("assessments").document(assessmentId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveFeedPost(post: FeedPost): Result<Unit> {
        val postId = post.id.ifBlank { buildValidDocId(post.title, "banner") }
        if (!InputSecurity.isSafeFirestoreId(postId)) {
            return Result.failure(IllegalArgumentException("Identificador de banner inválido."))
        }
        val ref = db.collection("feed_posts").document(postId)
        val cleanImageUrl = post.imageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
        val cleanCourseId = post.courseId?.trim()?.takeIf { InputSecurity.isSafeFirestoreId(it) }

        return try {
            val existing = ref.get().await()
            val wasPublished = existing.exists() && (existing.getBoolean("published") == true)
            if (!existing.exists()) {
                val prepared = post.copy(
                    id = postId,
                    imageUrl = cleanImageUrl,
                    courseId = cleanCourseId
                )
                ref.set(prepared.toCreateMap()).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to post.title.trim(),
                        "subtitle" to post.subtitle.trim(),
                        "imageKey" to post.imageKey,
                        "imageUrl" to (cleanImageUrl ?: FieldValue.delete()),
                        "courseId" to (cleanCourseId ?: FieldValue.delete()),
                        "displayOrder" to post.displayOrder.coerceAtLeast(0L),
                        "published" to post.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (post.published && !wasPublished) {
                runCatching {
                    val target = cleanCourseId?.let { Routes.courseDetail(it) } ?: Routes.HOME
                    broadcastNotificationToAllUsers(
                        title = "Feed FUTURE: ${post.title.trim().take(100)}",
                        body = post.subtitle.trim().ifBlank { "Nova publicação em destaque na tela inicial." }.take(260),
                        category = NotificationCategory.ADMIN,
                        targetRoute = target
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeedPost(postId: String): Result<Unit> {
        val postRef = db.collection("feed_posts").document(postId)
        return try {
            val refsToDelete = mutableListOf<DocumentReference>()
            val comments = postRef.collection("comments").get().await()
            comments.documents.forEach { refsToDelete.add(it.reference) }
            refsToDelete.add(postRef)
            deleteInChunks(refsToDelete)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSubscriptionPlan(plan: SubscriptionPlan): Result<Unit> {
        val planId = plan.id.ifBlank { buildValidDocId(plan.name, "plano") }
        val ref = db.collection("subscription_plans").document(planId)
        return try {
            val existing = ref.get().await()
            val wasActive = existing.exists() && (existing.getBoolean("active") == true)
            val prepared = plan.copy(id = planId)
            if (!existing.exists()) {
                ref.set(prepared.toCreateMap()).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to prepared.name.trim(),
                        "description" to prepared.description.trim(),
                        "billingCycle" to prepared.billingCycle,
                        "priceCents" to prepared.priceCents.coerceIn(0L, 10_000_000L),
                        "benefits" to prepared.benefits.take(15),
                        "maxCourses" to prepared.maxCourses.coerceIn(1L, 500L),
                        "active" to prepared.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (prepared.active && !wasActive) {
                runCatching {
                    val cycleLabel = if (prepared.billingCycle == "ANNUAL") "Anual" else "Mensal"
                    val summary = prepared.description.trim()
                        .ifBlank { "Novo plano de assinatura com acesso aos cursos FUTURE." }
                        .take(220)
                    broadcastNotificationToAllUsers(
                        title = "Novo plano VIP: ${prepared.name.trim().take(90)}",
                        body = "$summary • ${formatBrlFromCents(prepared.priceCents)} ($cycleLabel)",
                        category = NotificationCategory.SUBSCRIPTION,
                        targetRoute = Routes.SUBSCRIPTIONS
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubscriptionPlan(planId: String): Result<Unit> {
        val ref = db.collection("subscription_plans").document(planId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    /**
     * Deletes all courses (+ lessons/assessments), feed posts (+ comments), and subscription plans
     * so the admin starts from a completely clean, zeroed-out catalog.
     */
    suspend fun resetAllCatalogToBlank(): Result<Int> {
        return try {
            val refsToDelete = mutableListOf<DocumentReference>()
            var rootCount = 0

            val coursesSnap = db.collection("courses").get().await()
            for (courseDoc in coursesSnap.documents) {
                rootCount++
                val lessons = courseDoc.reference.collection("lesson_contents").get().await()
                for (lessonDoc in lessons.documents) {
                    val mediaDocs = lessonDoc.reference.collection("lesson_media").get().await()
                    for (mediaDoc in mediaDocs.documents) {
                        mediaDoc.reference.collection("chunks").get().await().documents.forEach { refsToDelete.add(it.reference) }
                        refsToDelete.add(mediaDoc.reference)
                    }
                    refsToDelete.add(lessonDoc.reference)
                }
                val exams = courseDoc.reference.collection("assessments").get().await()
                exams.documents.forEach { refsToDelete.add(it.reference) }
                refsToDelete.add(courseDoc.reference)
            }

            val postsSnap = db.collection("feed_posts").get().await()
            for (postDoc in postsSnap.documents) {
                rootCount++
                val comments = postDoc.reference.collection("comments").get().await()
                comments.documents.forEach { refsToDelete.add(it.reference) }
                refsToDelete.add(postDoc.reference)
            }

            val plansSnap = db.collection("subscription_plans").get().await()
            for (planDoc in plansSnap.documents) {
                rootCount++
                refsToDelete.add(planDoc.reference)
            }

            deleteInChunks(refsToDelete)
            Result.success(rootCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "courses_feed_plans")
            Result.failure(e)
        }
    }

    /**
     * Full database reset inside the current Firebase project: removes courses, lessons,
     * assessments, feed posts/comments, subscription plans, support tickets/messages, reports,
     * system error logs, certificate validations, all user data/subcollections, and delegated
     * admin grants (`admins` / `admin_emails`) in a final pass so permissions stay valid.
     */
    suspend fun resetAllPlatformFirebaseData(includeCurrentAdminProfile: Boolean = true): Result<Int> {
        return try {
            val currentUid = Firebase.auth.currentUser?.uid
            val refsByPath = linkedMapOf<String, DocumentReference>()

            fun queue(ref: DocumentReference) {
                refsByPath[ref.path] = ref
            }

            // 1. Catalog: courses + lessons (+ lesson_media/chunks) + assessments
            val coursesSnap = db.collection("courses").get().await()
            for (courseDoc in coursesSnap.documents) {
                val lessonsSnap = courseDoc.reference.collection("lesson_contents").get().await()
                for (lessonDoc in lessonsSnap.documents) {
                    val mediaSnap = lessonDoc.reference.collection("lesson_media").get().await()
                    for (mediaDoc in mediaSnap.documents) {
                        mediaDoc.reference.collection("chunks").get().await().documents.forEach { queue(it.reference) }
                        queue(mediaDoc.reference)
                    }
                    queue(lessonDoc.reference)
                }
                courseDoc.reference.collection("assessments").get().await().documents.forEach { queue(it.reference) }
                queue(courseDoc.reference)
            }

            // 2. Feed posts + comments
            val postsSnap = db.collection("feed_posts").get().await()
            for (postDoc in postsSnap.documents) {
                postDoc.reference.collection("comments").get().await().documents.forEach { queue(it.reference) }
                queue(postDoc.reference)
            }

            // 3. Subscription plans
            db.collection("subscription_plans").get().await().documents.forEach { queue(it.reference) }

            // 4. Support tickets + messages
            val ticketsSnap = db.collection("support_tickets").get().await()
            for (ticketDoc in ticketsSnap.documents) {
                ticketDoc.reference.collection("messages").get().await().documents.forEach { queue(it.reference) }
                queue(ticketDoc.reference)
            }

            // 5. Reports & system error logs
            db.collection("reports").get().await().documents.forEach { queue(it.reference) }
            db.collection("system_error_logs").get().await().documents.forEach { queue(it.reference) }

            // 6. All users + their subcollections + certificate_validations
            val userSubcollections = listOf(
                "liked_posts",
                "orders",
                "subscriptions",
                "enrollments",
                "lesson_progress",
                "lesson_attendance",
                "study_notes",
                "study_tasks",
                "assessment_attempts",
                "notifications",
                "activity_history"
            )
            val usersSnap = db.collection("users").get().await()
            for (userDoc in usersSnap.documents) {
                for (sub in userSubcollections) {
                    userDoc.reference.collection(sub).get().await().documents.forEach { queue(it.reference) }
                }
                val certsSnap = userDoc.reference.collection("certificates").get().await()
                for (certDoc in certsSnap.documents) {
                    val code = certDoc.getString("validationCode")?.trim().orEmpty()
                    if (code.isNotEmpty() && InputSecurity.isSafeFirestoreId(code)) {
                        queue(db.collection("certificate_validations").document(code))
                    }
                    queue(certDoc.reference)
                }
                if (includeCurrentAdminProfile || userDoc.id != currentUid) {
                    queue(userDoc.reference)
                }
            }

            // 7. Sweep ALL collectionGroups to catch any orphaned subcollection docs + certificate_validations
            db.collection("certificate_validations").get().await().documents.forEach { queue(it.reference) }
            val allSubcollectionGroups = listOf(
                "chunks",
                "lesson_media",
                "lesson_contents",
                "assessments",
                "comments",
                "messages",
                "liked_posts",
                "orders",
                "subscriptions",
                "enrollments",
                "lesson_progress",
                "lesson_attendance",
                "study_notes",
                "study_tasks",
                "assessment_attempts",
                "certificates",
                "notifications",
                "activity_history"
            )
            for (groupName in allSubcollectionGroups) {
                runCatching {
                    db.collectionGroup(groupName).get().await().documents.forEach { queue(it.reference) }
                }
            }

            val primaryRefs = refsByPath.values.toList()
            deleteInChunks(primaryRefs)

            // 8. Final pass: remove delegated admin grants after all other collections are cleared
            val adminRefsByPath = linkedMapOf<String, DocumentReference>()
            db.collection("admin_emails").get().await().documents.forEach { adminRefsByPath[it.reference.path] = it.reference }
            db.collection("admins").get().await().documents.forEach { adminRefsByPath[it.reference.path] = it.reference }
            val adminRefs = adminRefsByPath.values.toList()
            deleteInChunks(adminRefs)

            Result.success(primaryRefs.size + adminRefs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "full_firebase_reset")
            Result.failure(e)
        }
    }

    private suspend fun deleteInChunks(refs: List<DocumentReference>) {
        if (refs.isEmpty()) return
        refs.chunked(420).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    suspend fun updateOrderStatusAdmin(order: Order, newStatus: OrderStatus, courses: List<Course>): Result<Unit> {
        val orderRef = db.collection("users").document(order.userId).collection("orders").document(order.id)
        return try {
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newStatus == OrderStatus.CONFIRMED) {
                order.courseIds.forEach { cid ->
                    val course = courses.firstOrNull { it.id == cid }
                    val enrollRef = db.collection("users").document(order.userId).collection("enrollments").document(cid)
                    batch.set(
                        enrollRef,
                        Enrollment(
                            userId = order.userId,
                            courseId = cid,
                            courseTitle = course?.title ?: "Curso FUTURE",
                            courseCategory = course?.category ?: "INFORMATICA",
                            sourceType = "ADMIN_GRANT",
                            orderId = order.id,
                            status = "ACTIVE",
                            progressPercent = 0L,
                            completedLessonsCount = 0L,
                            totalLessonsCount = course?.lessonCount?.coerceAtLeast(1L) ?: 1L
                        ).toCreateMap()
                    )
                }
                val notifRef = db.collection("users").document(order.userId).collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to order.userId,
                        "title" to "Pagamento confirmado pela equipe FUTURE",
                        "body" to "Seu acesso aos cursos adquiridos foi liberado.",
                        "category" to NotificationCategory.PURCHASE.name,
                        "targetRoute" to Routes.MY_LEARNING,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.REFUNDED) {
                val notifRef = db.collection("users").document(order.userId).collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to order.userId,
                        "title" to "Pedido ${newStatus.label}",
                        "body" to "O status do seu pedido (${order.courseTitles.joinToString(", ").take(120)}) foi atualizado para ${newStatus.label}.",
                        "category" to NotificationCategory.PURCHASE.name,
                        "targetRoute" to Routes.CART_CHECKOUT,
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
            handleFirestoreError(e, OperationType.UPDATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun gradeEssayAttempt(
        attempt: AssessmentAttempt,
        finalScore: Long,
        passed: Boolean,
        feedback: String
    ): Result<Unit> {
        val ref = db.collection("users").document(attempt.userId)
            .collection("assessment_attempts").document(attempt.id)
        return try {
            val batch = db.batch()
            batch.update(
                ref,
                mapOf(
                    "finalScore" to finalScore.coerceIn(0L, 100L),
                    "passed" to passed,
                    "status" to "GRADED",
                    "feedback" to feedback.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("users").document(attempt.userId).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to attempt.userId,
                    "title" to "Avaliação corrigida: ${attempt.assessmentTitle}",
                    "body" to "Nota final: $finalScore%. ${if (passed) "Você foi aprovado!" else "Revise o feedback do instrutor."}",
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
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateTicketStatus(ticketId: String, status: TicketStatus): Result<Unit> {
        val ref = db.collection("support_tickets").document(ticketId)
        return try {
            val snap = runCatching { ref.get().await() }.getOrNull()
            val ownerId = snap?.getString("userId").orEmpty().trim()
            val subject = snap?.getString("subject").orEmpty().trim()

            val batch = db.batch()
            batch.update(
                ref,
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (ownerId.isNotBlank() && InputSecurity.isSafeFirestoreId(ownerId) && status == TicketStatus.RESOLVED) {
                val notifRef = db.collection("users").document(ownerId).collection("notifications").document()
                val title = if (subject.isNotBlank()) "Chamado resolvido: ${subject.take(90)}" else "Chamado resolvido"
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to ownerId,
                        "title" to title.take(140),
                        "body" to "Seu atendimento foi concluído pela equipe FUTURE. Se precisar, responda para reabrir.",
                        "category" to NotificationCategory.SUPPORT.name,
                        "targetRoute" to Routes.supportTicket(ticketId, ownerId),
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
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun isLatestMessageFromStudent(ticketId: String): Boolean {
        if (!InputSecurity.isSafeFirestoreId(ticketId)) return false
        return runCatching {
            val snap = db.collection("support_tickets").document(ticketId)
                .collection("messages")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            val latest = snap.documents.firstOrNull() ?: return@runCatching false
            latest.getBoolean("fromAdmin") != true
        }.getOrDefault(false)
    }

    suspend fun updateReportStatus(reportId: String, status: ReportStatus, adminNotes: String): Result<Unit> {
        if (!InputSecurity.isSafeFirestoreId(reportId)) {
            return Result.failure(IllegalArgumentException("Denúncia inválida."))
        }
        val ref = db.collection("reports").document(reportId)
        return try {
            val snap = ref.get().await()
            val reporterId = snap.getString("reporterId").orEmpty().trim()
            val reason = snap.getString("reason").orEmpty().trim()
            val cleanNotes = adminNotes.trim().take(600)

            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp(),
                "adminNotes" to (cleanNotes.takeIf { it.isNotBlank() } ?: FieldValue.delete())
            )
            batch.update(ref, updates)

            if (reporterId.isNotBlank() && InputSecurity.isSafeFirestoreId(reporterId)) {
                val notifRef = db.collection("users").document(reporterId).collection("notifications").document()
                val title = buildString {
                    append("Denúncia ${status.label}")
                    if (reason.isNotBlank()) {
                        append(": ${reason.take(80)}")
                    }
                }.take(140)
                val body = if (cleanNotes.isNotBlank()) {
                    "Resposta da moderação: $cleanNotes"
                } else {
                    "O status da sua denúncia foi atualizado para ${status.label}."
                }.take(500)

                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to reporterId,
                        "title" to title,
                        "body" to body,
                        "category" to NotificationCategory.SUPPORT.name,
                        "targetRoute" to Routes.SUPPORT,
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
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun sendPlatformAnnouncement(
        title: String,
        body: String,
        category: NotificationCategory,
        targetRoute: String
    ): Result<Int> {
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.trim().take(400)
        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("Informe título e mensagem do comunicado."))
        }
        return try {
            val count = broadcastNotificationToAllUsers(
                title = cleanTitle,
                body = cleanBody,
                category = category,
                targetRoute = targetRoute
            )
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/*/notifications")
            Result.failure(e)
        }
    }

    private suspend fun broadcastNotificationToAllUsers(
        title: String,
        body: String,
        category: NotificationCategory,
        targetRoute: String
    ): Int {
        val cleanTitle = title.trim().take(140)
        val cleanBody = body.trim().take(500)
        val cleanRoute = targetRoute.trim().take(160)
        if (cleanTitle.isBlank() || cleanBody.isBlank()) return 0

        val usersSnap = db.collection("users").get().await()
        val userIds = usersSnap.documents.map { it.id }.distinct()
        var count = 0
        userIds.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { uid ->
                val notifRef = db.collection("users").document(uid).collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "category" to category.name,
                        "targetRoute" to cleanRoute,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            batch.commit().await()
        }
        return count
    }
}
