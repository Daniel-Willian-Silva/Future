package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.AppErrorLogger
import com.example.core.ContentModeration
import com.example.core.OperationType
import com.example.core.SystemErrorCategory
import com.example.core.handleFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.Course
import com.example.domain.model.CourseReview
import com.example.domain.model.FeedComment
import com.example.domain.model.FeedPost
import com.example.domain.model.LessonContent
import com.example.domain.model.LessonContentType
import com.example.domain.model.LessonQuestion
import com.example.domain.model.PlatformConfig
import com.example.domain.model.SubscriptionPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class SyllabusLessonItem(
    val lessonId: String,
    val moduleOrder: Int,
    val moduleTitle: String,
    val title: String,
    val contentType: LessonContentType,
    val durationMinutes: Int,
    val preview: Boolean
)

fun parseSyllabusEntry(raw: String, index: Int): SyllabusLessonItem {
    val parts = raw.split("|")
    return if (parts.size >= 7) {
        SyllabusLessonItem(
            lessonId = parts[0],
            moduleOrder = parts[1].toIntOrNull() ?: 1,
            moduleTitle = parts[2],
            title = parts[3],
            contentType = runCatching { LessonContentType.valueOf(parts[4]) }.getOrDefault(LessonContentType.TEXT),
            durationMinutes = parts[5].toIntOrNull() ?: 15,
            preview = parts[6].toBooleanStrictOrNull() ?: false
        )
    } else {
        SyllabusLessonItem(
            lessonId = "lesson_${index + 1}",
            moduleOrder = 1,
            moduleTitle = "Módulo 1",
            title = raw,
            contentType = LessonContentType.TEXT,
            durationMinutes = 15,
            preview = index == 0
        )
    }
}

class CatalogRepository(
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
        auth.currentUser?.uid ?: throw IllegalStateException("Autenticação Google obrigatória.")

    fun observePublishedCourses(): Flow<List<Course>> = flow {
        requireUserId()
        val path = "courses"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.featured }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFeedPosts(): Flow<List<FeedPost>> = flow {
        requireUserId()
        val path = "feed_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayOrder }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("liked_posts")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }

    fun observePostComments(postId: String): Flow<List<FeedComment>> =
        db.collection("feed_posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FeedComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlan>> = flow {
        requireUserId()
        val path = "subscription_plans"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.priceCents }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getProtectedLesson(courseId: String, lessonId: String): Result<LessonContent> {
        val path = "courses/$courseId/lesson_contents/$lessonId"
        return try {
            requireUserId()
            val snap = db.collection("courses").document(courseId)
                .collection("lesson_contents").document(lessonId)
                .get()
                .await()
            val lesson = snap.toObject(LessonContent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (lesson != null) {
                Result.success(lesson)
            } else {
                Result.failure(NoSuchElementException("Aula não encontrada."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.LESSON, "CatalogRepository.getProtectedLesson", e.message ?: "Erro ao carregar aula")
            }
            Result.failure(e)
        }
    }

    suspend fun getCourseAssessments(courseId: String): Result<List<Assessment>> {
        val path = "courses/$courseId/assessments"
        return try {
            requireUserId()
            val snap = db.collection("courses").document(courseId)
                .collection("assessments")
                .whereEqualTo("courseId", courseId)
                .get()
                .await()
            val list = snap.toObjects(Assessment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "CatalogRepository.getCourseAssessments", e.message ?: "Erro ao carregar provas")
            }
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(post: FeedPost, currentlyLiked: Boolean): Result<Unit> {
        val path = "feed_posts/${post.id}"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("users").document(uid).collection("liked_posts").document(post.id)
            val postRef = db.collection("feed_posts").document(post.id)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to (post.likesCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to (post.likesCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(post: FeedPost, authorName: String, text: String): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isBlank() || cleanText.length > 500) {
            return Result.failure(IllegalArgumentException("Comentário deve ter entre 1 e 500 caracteres."))
        }
        val moderation = ContentModeration.moderateText(cleanText)
        if (!moderation.allowed) {
            appContext?.let {
                AppErrorLogger.logError(
                    it,
                    SystemErrorCategory.MODERATION,
                    "CatalogRepository.addComment",
                    "Comentário retido pela moderação automática (${moderation.violationType?.name})"
                )
            }
            return Result.failure(IllegalArgumentException(moderation.reason ?: "Conteúdo não permitido."))
        }
        val path = "feed_posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("feed_posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "userId" to uid,
                    "authorName" to authorName.take(80).ifBlank { "Aluno FUTURE" },
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to (post.commentsCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            appContext?.let {
                AppErrorLogger.logError(it, SystemErrorCategory.DATABASE, "CatalogRepository.addComment", e.message ?: "Erro ao comentar")
            }
            Result.failure(e)
        }
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        requireUserId()
        emitAll(
            db.collection("platform_config").document("settings")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(PlatformConfig())
                }
        )
    }

    fun observeCourseReviews(courseId: String): Flow<List<CourseReview>> =
        db.collection("courses").document(courseId).collection("reviews")
            .snapshots()
            .map { snap ->
                snap.toObjects(CourseReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeLessonQuestions(courseId: String, lessonId: String): Flow<List<LessonQuestion>> =
        db.collection("courses").document(courseId).collection("lesson_questions")
            .whereEqualTo("lessonId", lessonId)
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
}
