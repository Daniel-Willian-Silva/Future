package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.unwrapAdminFirestoreMessage
import com.example.core.unwrapFirestoreMessage
import com.example.data.repository.AdminRepository
import com.example.data.repository.StudentRepository
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.Course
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
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: AdminRepository,
    private val studentRepo: StudentRepository
) : ViewModel() {

    val allCourses: StateFlow<UiState<List<Course>>> = adminRepo.observeAllCoursesAdmin()
        .asUiState("Erro ao carregar cursos.")

    val allFeedPosts: StateFlow<UiState<List<FeedPost>>> = adminRepo.observeAllFeedPostsAdmin()
        .asUiState("Erro ao carregar banners do feed.")

    val allPlans: StateFlow<UiState<List<SubscriptionPlan>>> = adminRepo.observeAllPlansAdmin()
        .asUiState("Erro ao carregar planos.")

    val allUsers: StateFlow<UiState<List<UserProfile>>> = adminRepo.observeAllUsersAdmin()
        .asUiState("Erro ao carregar clientes.")

    val allTickets: StateFlow<UiState<List<SupportTicket>>> = adminRepo.observeAllSupportTicketsAdmin()
        .asUiState("Erro ao carregar chamados.")

    val allReports: StateFlow<UiState<List<UserReport>>> = adminRepo.observeAllReportsAdmin()
        .asUiState("Erro ao carregar denúncias.")

    val systemErrorLogs: StateFlow<UiState<List<SystemErrorLog>>> = adminRepo.observeSystemErrorLogsAdmin()
        .asUiState("Erro ao carregar logs do sistema.")

    val adminEmails: StateFlow<List<String>> = adminRepo.observeAdminEmails()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminUids: StateFlow<Set<String>> = adminRepo.observeAdminUids()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val _selectedCourseId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedCourseLessons: StateFlow<List<LessonContent>> = _selectedCourseId
        .flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else adminRepo.observeCourseLessonsAdmin(cid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedCourseAssessments: StateFlow<List<Assessment>> = _selectedCourseId
        .flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else adminRepo.observeCourseAssessmentsAdmin(cid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _allOrders = MutableStateFlow<List<Order>>(emptyList())
    val allOrders: StateFlow<List<Order>> = _allOrders.asStateFlow()

    private val _allSubscriptions = MutableStateFlow<List<Subscription>>(emptyList())
    val allSubscriptions: StateFlow<List<Subscription>> = _allSubscriptions.asStateFlow()

    private val _pendingEssays = MutableStateFlow<List<AssessmentAttempt>>(emptyList())
    val pendingEssays: StateFlow<List<AssessmentAttempt>> = _pendingEssays.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _videoUploadProgress = MutableStateFlow<Float?>(null)
    val videoUploadProgress: StateFlow<Float?> = _videoUploadProgress.asStateFlow()

    init {
        refreshSnapshots()
    }

    fun clearMessage() { _statusMessage.value = null }

    fun selectCourseForContent(courseId: String?) {
        _selectedCourseId.value = courseId
    }

    fun refreshSnapshots() {
        viewModelScope.launch {
            adminRepo.fetchAllOrdersSnapshot().onSuccess { _allOrders.value = it }
            adminRepo.fetchAllSubscriptionsSnapshot().onSuccess { _allSubscriptions.value = it }
            adminRepo.fetchPendingEssayAttempts().onSuccess { _pendingEssays.value = it }
        }
    }

    fun resetAllCatalogToBlank() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.resetAllCatalogToBlank()
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { removed ->
                    if (removed == 0) "O aplicativo já está zerado e pronto para uso."
                    else "Aplicativo zerado! $removed registro(s) antigos removidos."
                },
                onFailure = { unwrapFirestoreMessage(it, "Erro ao zerar dados.") }
            )
        }
    }

    fun resetAllFirebaseData(
        includeCurrentAdminProfile: Boolean = true,
        onResetComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.resetAllPlatformFirebaseData(includeCurrentAdminProfile)
            _isBusy.value = false
            res.fold(
                onSuccess = { removed ->
                    _allOrders.value = emptyList()
                    _allSubscriptions.value = emptyList()
                    _pendingEssays.value = emptyList()
                    _statusMessage.value = if (removed == 0) {
                        "O banco Firebase já está totalmente zerado."
                    } else {
                        "Reset completo concluído! $removed documento(s) removido(s) do Firebase."
                    }
                    onResetComplete()
                },
                onFailure = { err ->
                    _statusMessage.value = unwrapFirestoreMessage(err, "Erro ao executar reset completo no Firebase.")
                }
            )
        }
    }

    fun grantAdminByEmail(email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.grantAdminByEmail(email)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Administrador adicionado! Acesso liberado ao entrar com ${email.trim().lowercase()}." },
                onFailure = { unwrapFirestoreMessage(it, it.message ?: "Erro ao adicionar administrador.") }
            )
        }
    }

    fun revokeAdminByEmail(email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.revokeAdminByEmail(email)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Acesso administrativo removido de ${email.trim().lowercase()}." },
                onFailure = { unwrapFirestoreMessage(it, it.message ?: "Erro ao remover administrador.") }
            )
        }
    }

    fun toggleUserAdmin(user: UserProfile, makeAdmin: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.toggleUserAdmin(user, makeAdmin)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = {
                    if (makeAdmin) "${user.fullName} agora é administrador."
                    else "Acesso de administrador removido de ${user.fullName}."
                },
                onFailure = { unwrapFirestoreMessage(it, it.message ?: "Erro ao alterar permissão.") }
            )
        }
    }

    fun saveCourse(course: Course) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveCourse(course)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Curso salvo para todos os clientes!" },
                onFailure = { unwrapAdminFirestoreMessage(it, "salvar curso", "Erro ao salvar curso.") }
            )
        }
    }

    fun toggleCoursePublished(course: Course) {
        viewModelScope.launch {
            val res = adminRepo.toggleCoursePublished(course)
            _statusMessage.value = res.fold(
                onSuccess = { if (course.published) "Curso arquivado." else "Curso publicado." },
                onFailure = { unwrapAdminFirestoreMessage(it, "atualizar curso", "Erro ao atualizar status.") }
            )
        }
    }

    fun deleteCourse(courseId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.deleteCourse(courseId)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Curso excluído do catálogo." },
                onFailure = { unwrapAdminFirestoreMessage(it, "excluir curso", "Erro ao excluir curso.") }
            )
        }
    }

    fun saveLesson(courseId: String, lesson: LessonContent) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveLesson(courseId, lesson)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Aula salva no curso!" },
                onFailure = { unwrapAdminFirestoreMessage(it, "salvar aula", "Erro ao salvar aula.") }
            )
        }
    }

    fun saveLessonWithDeviceMedia(
        context: Context,
        courseId: String,
        lesson: LessonContent,
        localVideoUri: Uri?,
        localPdfUri: Uri?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _videoUploadProgress.value = if (localVideoUri != null || localPdfUri != null) 0f else null
            val res = adminRepo.uploadAndSaveLessonMedia(
                context = context,
                courseId = courseId,
                lesson = lesson,
                localVideoUri = localVideoUri,
                localPdfUri = localPdfUri,
                onUploadProgress = { progress ->
                    _videoUploadProgress.value = progress
                }
            )
            _videoUploadProgress.value = null
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _statusMessage.value = when {
                        localVideoUri != null && localPdfUri != null -> "Aula, vídeo e PDF publicados para os alunos!"
                        localVideoUri != null -> "Videoaula enviada e publicada!"
                        localPdfUri != null -> "PDF enviado e publicado na aula!"
                        else -> "Aula salva no curso!"
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _statusMessage.value = unwrapAdminFirestoreMessage(
                        err,
                        "enviar mídia da aula",
                        err.localizedMessage ?: "Erro ao enviar mídia da aula."
                    )
                }
            )
        }
    }

    fun moveLesson(courseId: String, lessons: List<LessonContent>, index: Int, delta: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.moveLessonOrder(courseId, lessons, index, delta)
            _isBusy.value = false
            res.onFailure {
                _statusMessage.value = unwrapAdminFirestoreMessage(it, "reordenar aulas", "Erro ao reordenar aulas.")
            }
        }
    }

    fun deleteLesson(courseId: String, lessonId: String) {
        viewModelScope.launch {
            val res = adminRepo.deleteLesson(courseId, lessonId)
            _statusMessage.value = res.fold(
                onSuccess = { "Aula removida." },
                onFailure = { unwrapAdminFirestoreMessage(it, "remover aula", "Erro ao remover aula.") }
            )
        }
    }

    fun saveAssessment(courseId: String, assessment: Assessment) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveAssessment(courseId, assessment)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Avaliação salva no curso!" },
                onFailure = { unwrapAdminFirestoreMessage(it, "salvar avaliação", "Erro ao salvar avaliação.") }
            )
        }
    }

    fun deleteAssessment(courseId: String, assessmentId: String) {
        viewModelScope.launch {
            val res = adminRepo.deleteAssessment(courseId, assessmentId)
            _statusMessage.value = res.fold(
                onSuccess = { "Avaliação removida." },
                onFailure = { unwrapAdminFirestoreMessage(it, "remover avaliação", "Erro ao remover avaliação.") }
            )
        }
    }

    fun saveFeedPost(post: FeedPost) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveFeedPost(post)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Banner do Feed salvo!" },
                onFailure = { unwrapAdminFirestoreMessage(it, "salvar banner", "Erro ao salvar banner.") }
            )
        }
    }

    fun deleteFeedPost(postId: String) {
        viewModelScope.launch {
            val res = adminRepo.deleteFeedPost(postId)
            _statusMessage.value = res.fold(
                onSuccess = { "Banner excluído." },
                onFailure = { unwrapAdminFirestoreMessage(it, "excluir banner", "Erro ao excluir banner.") }
            )
        }
    }

    fun saveSubscriptionPlan(plan: SubscriptionPlan) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveSubscriptionPlan(plan)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Plano de assinatura salvo!" },
                onFailure = { unwrapAdminFirestoreMessage(it, "salvar plano", "Erro ao salvar plano.") }
            )
        }
    }

    fun deleteSubscriptionPlan(planId: String) {
        viewModelScope.launch {
            val res = adminRepo.deleteSubscriptionPlan(planId)
            _statusMessage.value = res.fold(
                onSuccess = { "Plano excluído." },
                onFailure = { unwrapAdminFirestoreMessage(it, "excluir plano", "Erro ao excluir plano.") }
            )
        }
    }

    fun updateOrderStatus(order: Order, status: OrderStatus, courses: List<Course>) {
        viewModelScope.launch {
            val res = adminRepo.updateOrderStatusAdmin(order, status, courses)
            if (res.isSuccess) {
                _statusMessage.value = "Pedido atualizado para ${status.label}."
                refreshSnapshots()
            } else {
                _statusMessage.value = "Falha ao atualizar pedido."
            }
        }
    }

    fun gradeEssay(attempt: AssessmentAttempt, score: Long, passed: Boolean, feedback: String) {
        viewModelScope.launch {
            val res = adminRepo.gradeEssayAttempt(attempt, score, passed, feedback)
            if (res.isSuccess) {
                _statusMessage.value = "Avaliação discursiva corrigida!"
                refreshSnapshots()
            } else {
                _statusMessage.value = "Erro ao corrigir avaliação."
            }
        }
    }

    fun replyTicket(
        ticket: SupportTicket,
        replyText: String,
        senderPhotoUrl: String? = null,
        imageUrl: String? = null
    ) {
        viewModelScope.launch {
            val res = studentRepo.sendSupportMessage(
                ticketId = ticket.id,
                ticketOwnerId = ticket.userId,
                senderName = "Equipe FUTURE",
                senderPhotoUrl = senderPhotoUrl,
                fromAdmin = true,
                text = replyText,
                attachmentName = null,
                imageUrl = imageUrl
            )
            if (res.isSuccess) {
                adminRepo.updateTicketStatus(ticket.id, TicketStatus.IN_PROGRESS)
                _statusMessage.value = "Resposta enviada ao aluno."
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Falha ao responder chamado."
            }
        }
    }

    fun resolveTicket(ticket: SupportTicket) {
        viewModelScope.launch {
            adminRepo.updateTicketStatus(ticket.id, TicketStatus.RESOLVED)
            _statusMessage.value = "Atendimento marcado como resolvido."
        }
    }

    fun updateReportStatus(reportId: String, status: ReportStatus, adminNotes: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.updateReportStatus(reportId, status, adminNotes)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Denúncia atualizada (${status.label}) e retorno enviado ao denunciante." },
                onFailure = { unwrapFirestoreMessage(it, "Erro ao atualizar denúncia.") }
            )
        }
    }

    fun sendPlatformAnnouncement(
        title: String,
        body: String,
        category: NotificationCategory,
        targetRoute: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.sendPlatformAnnouncement(title, body, category, targetRoute)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { count -> "Comunicado enviado para $count aluno(s)!" },
                onFailure = { unwrapFirestoreMessage(it, "Erro ao enviar comunicado.") }
            )
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error(unwrapFirestoreMessage(fe ?: error, fallbackError)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
}
