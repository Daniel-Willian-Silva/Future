package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PreferencesManager
import com.example.core.SecurityLogger
import com.example.core.UiState
import com.example.core.unwrapFirestoreMessage
import com.example.data.remote.CardCheckoutInput
import com.example.data.remote.PaymentGatewayResult
import com.example.data.remote.PaymentGatewayService
import com.example.data.remote.PaymentPollResult
import com.example.data.repository.AdminRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.StudentRepository
import com.example.domain.model.AppNotification
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.Certificate
import com.example.domain.model.CertificateValidation
import com.example.domain.model.Coupon
import com.example.domain.model.Course
import com.example.domain.model.CourseReview
import com.example.domain.model.Enrollment
import com.example.domain.model.FeedComment
import com.example.domain.model.FeedPost
import com.example.domain.model.LessonAttendance
import com.example.domain.model.LessonContent
import com.example.domain.model.LessonProgress
import com.example.domain.model.LessonQuestion
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PlatformConfig
import com.example.domain.model.QuestionType
import com.example.domain.model.RefundRequest
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SupportMessage
import com.example.domain.model.SupportTicket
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

data class CheckoutFeedback(
    val isLoading: Boolean = false,
    val orderId: String? = null,
    val paymentId: String? = null,
    val paymentMethod: PaymentMethod? = null,
    val confirmed: Boolean = false,
    val pixPayload: String? = null,
    val pixEncodedImage: String? = null,
    val boletoUrl: String? = null,
    val boletoIdentificationField: String? = null,
    val infoMessage: String? = null,
    val errorMessage: String? = null,
    val needsSecretsConfig: Boolean = false
)

class MainFutureViewModel(
    private val catalogRepo: CatalogRepository,
    private val studentRepo: StudentRepository,
    private val adminRepo: AdminRepository,
    private val paymentService: PaymentGatewayService,
    private val prefsManager: PreferencesManager,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val rememberSession: StateFlow<Boolean> = prefsManager.rememberSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val themeMode: StateFlow<String> = prefsManager.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "DARK")

    val seenNotificationIds: StateFlow<Set<String>> = prefsManager.seenNotificationIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val profileState: StateFlow<UiState<UserProfile?>> = studentRepo.observeProfile(currentUserId)
        .asUiState("Falha ao carregar perfil")

    val coursesState: StateFlow<UiState<List<Course>>> = catalogRepo.observePublishedCourses()
        .asUiState("Falha ao carregar catálogo")

    val feedPostsState: StateFlow<UiState<List<FeedPost>>> = catalogRepo.observeFeedPosts()
        .asUiState("Falha ao carregar feed")

    val likedPostIds: StateFlow<Set<String>> = catalogRepo.observeLikedPostIds(currentUserId)
        .catch { err ->
            if (err is CancellationException) throw err
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val plansState: StateFlow<UiState<List<SubscriptionPlan>>> = catalogRepo.observeSubscriptionPlans()
        .asUiState("Falha ao carregar planos")

    val enrollmentsState: StateFlow<UiState<List<Enrollment>>> = studentRepo.observeEnrollments(currentUserId)
        .asUiState("Falha ao carregar matrículas")

    val ordersState: StateFlow<UiState<List<Order>>> = studentRepo.observeOrders(currentUserId)
        .asUiState("Falha ao carregar pedidos")

    val subscriptionState: StateFlow<UiState<Subscription?>> = studentRepo.observeCurrentSubscription(currentUserId)
        .asUiState("Falha ao carregar assinatura")

    val lessonProgressState: StateFlow<UiState<List<LessonProgress>>> = studentRepo.observeLessonProgress(currentUserId)
        .asUiState("Falha ao carregar progresso")

    val lessonAttendanceState: StateFlow<UiState<List<LessonAttendance>>> = studentRepo.observeLessonAttendance(currentUserId)
        .asUiState("Falha ao carregar frequência")

    val attemptsState: StateFlow<UiState<List<AssessmentAttempt>>> = studentRepo.observeAssessmentAttempts(currentUserId)
        .asUiState("Falha ao carregar avaliações")

    val certificatesState: StateFlow<UiState<List<Certificate>>> = studentRepo.observeCertificates(currentUserId)
        .asUiState("Falha ao carregar certificados")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = studentRepo.observeNotifications(currentUserId)
        .asUiState("Falha ao carregar notificações")

    val ticketsState: StateFlow<UiState<List<SupportTicket>>> = studentRepo.observeSupportTickets(currentUserId)
        .asUiState("Falha ao carregar atendimentos")

    val userReportsState: StateFlow<UiState<List<UserReport>>> = studentRepo.observeUserReports(currentUserId)
        .asUiState("Falha ao carregar denúncias")

    val platformConfig: StateFlow<PlatformConfig> = catalogRepo.observePlatformConfig()
        .catch { err ->
            if (err is CancellationException) throw err
            emit(PlatformConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val favoriteCourseIds: StateFlow<Set<String>> = studentRepo.observeFavoriteCourseIds(currentUserId)
        .catch { err ->
            if (err is CancellationException) throw err
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val refundRequestsState: StateFlow<UiState<List<RefundRequest>>> = studentRepo.observeMyRefundRequests(currentUserId)
        .asUiState("Falha ao carregar solicitações de reembolso")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminTicketsFeed: StateFlow<List<SupportTicket>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepo.observeAllSupportTicketsAdmin().catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminReportsFeed: StateFlow<List<UserReport>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepo.observeAllReportsAdmin().catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Search & Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _selectedSubcategory = MutableStateFlow<String?>(null)
    val selectedSubcategory: StateFlow<String?> = _selectedSubcategory.asStateFlow()

    private val _onlyFavoritesFilter = MutableStateFlow(false)
    val onlyFavoritesFilter: StateFlow<Boolean> = _onlyFavoritesFilter.asStateFlow()

    // Cart & Coupon
    private val _cartCourseIds = MutableStateFlow<List<String>>(emptyList())
    val cartCourseIds: StateFlow<List<String>> = _cartCourseIds.asStateFlow()

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    // Checkout feedback
    private val _checkoutFeedback = MutableStateFlow(CheckoutFeedback())
    val checkoutFeedback: StateFlow<CheckoutFeedback> = _checkoutFeedback.asStateFlow()

    // Active lesson, Q&A, course reviews & assessment states
    private val _activeLessonState = MutableStateFlow<UiState<LessonContent>>(UiState.Loading)
    val activeLessonState: StateFlow<UiState<LessonContent>> = _activeLessonState.asStateFlow()

    private val _activeLessonKey = MutableStateFlow<Pair<String, String>?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeLessonQuestions: StateFlow<List<LessonQuestion>> = _activeLessonKey
        .flatMapLatest { pair ->
            if (pair == null) flowOf(emptyList())
            else catalogRepo.observeLessonQuestions(pair.first, pair.second).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeDetailCourseId = MutableStateFlow<String?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCourseReviews: StateFlow<List<CourseReview>> = _activeDetailCourseId
        .flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else catalogRepo.observeCourseReviews(cid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeAssessmentState = MutableStateFlow<UiState<List<Assessment>>>(UiState.Loading)
    val activeAssessmentState: StateFlow<UiState<List<Assessment>>> = _activeAssessmentState.asStateFlow()

    // Active feed post comments
    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activePostComments: StateFlow<List<FeedComment>> = _activeCommentPostId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else catalogRepo.observePostComments(postId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Active support ticket messages
    private val _activeTicketId = MutableStateFlow<Pair<String, String>?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeTicketMessages: StateFlow<List<SupportMessage>> = _activeTicketId
        .flatMapLatest { pair ->
            if (pair == null) flowOf(emptyList())
            else studentRepo.observeTicketMessages(pair.first, pair.second).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Certificate validation lookup
    private val _validationResult = MutableStateFlow<Pair<Boolean, CertificateValidation?>?>(null)
    val validationResult: StateFlow<Pair<Boolean, CertificateValidation?>?> = _validationResult.asStateFlow()

    // Transient snackbar / feedback message
    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    // Explicit trigger when certificate issuance requires confirmed full name
    private val _forceCertificateNamePrompt = MutableStateFlow(false)
    val forceCertificateNamePrompt: StateFlow<Boolean> = _forceCertificateNamePrompt.asStateFlow()

    init {
        viewModelScope.launch {
            _isAdmin.value = adminRepo.checkIsAdmin()
        }
    }

    fun clearBanner() { _bannerMessage.value = null }
    fun showBanner(message: String) { _bannerMessage.value = message }
    fun dismissForceCertificateNamePrompt() { _forceCertificateNamePrompt.value = false }
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun selectCategory(cat: String?) {
        _selectedCategory.value = cat
        _selectedSubcategory.value = null
    }
    fun selectSubcategory(sub: String?) { _selectedSubcategory.value = sub }
    fun setOnlyFavoritesFilter(enabled: Boolean) { _onlyFavoritesFilter.value = enabled }
    fun openCourseReviews(courseId: String?) { _activeDetailCourseId.value = courseId }

    fun toggleFavoriteCourse(courseId: String) {
        viewModelScope.launch {
            val currentlyFav = favoriteCourseIds.value.contains(courseId)
            val res = studentRepo.toggleFavoriteCourse(courseId, currentlyFav)
            if (res.isSuccess) {
                _bannerMessage.value = if (currentlyFav) {
                    "Curso removido dos favoritos."
                } else {
                    "Curso salvo em seus favoritos!"
                }
            }
        }
    }

    fun applyCouponCode(rawCode: String) {
        viewModelScope.launch {
            val res = studentRepo.validateCouponPreview(rawCode)
            res.onSuccess { coupon ->
                _appliedCoupon.value = coupon
                _bannerMessage.value = "Cupom ${coupon.code} aplicado!"
            }.onFailure { err ->
                _appliedCoupon.value = null
                _bannerMessage.value = unwrapFirestoreMessage(err, err.localizedMessage ?: "Cupom inválido.")
            }
        }
    }

    fun clearAppliedCoupon() {
        _appliedCoupon.value = null
    }

    fun setRememberSession(remember: Boolean) {
        viewModelScope.launch { prefsManager.setRememberSession(remember) }
    }

    fun setThemeMode(mode: String, profile: UserProfile?) {
        val normalized = if (mode.equals("LIGHT", ignoreCase = true)) "LIGHT" else "DARK"
        viewModelScope.launch {
            prefsManager.setThemeMode(normalized)
            if (profile != null && profile.themePreference != normalized) {
                studentRepo.saveProfile(profile.copy(themePreference = normalized), isNew = false)
            }
        }
    }

    fun markNotificationsNotifiedLocally(ids: Collection<String>) {
        viewModelScope.launch { prefsManager.markNotificationIdsSeen(ids) }
    }

    fun addToCart(courseId: String) {
        if (!_cartCourseIds.value.contains(courseId)) {
            _cartCourseIds.value = _cartCourseIds.value + courseId
            _bannerMessage.value = "Curso adicionado ao carrinho."
        } else {
            _bannerMessage.value = "Este curso já está no seu carrinho."
        }
    }

    fun removeFromCart(courseId: String) {
        _cartCourseIds.value = _cartCourseIds.value - courseId
    }

    fun clearCheckoutFeedback() {
        _checkoutFeedback.value = CheckoutFeedback()
    }

    fun isPaymentGatewayConfigured(): Boolean = paymentService.isConfigured()

    fun saveProfile(
        profile: UserProfile,
        isNew: Boolean,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = studentRepo.saveProfile(profile, isNew)
            if (res.isSuccess) {
                _bannerMessage.value = "Perfil salvo com segurança."
                onDone()
            } else {
                val msg = unwrapFirestoreMessage(
                    res.exceptionOrNull() ?: Exception(),
                    "Erro ao salvar perfil. Verifique sua conexão e os dados informados."
                )
                _bannerMessage.value = msg
                onError(msg)
            }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = studentRepo.deleteAccountData()
            if (res.isSuccess) onDeleted()
            else _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Falha ao excluir dados."
        }
    }

    fun toggleLikePost(post: FeedPost) {
        viewModelScope.launch {
            val liked = likedPostIds.value.contains(post.id)
            catalogRepo.toggleLikePost(post, liked)
        }
    }

    fun openPostComments(postId: String?) {
        _activeCommentPostId.value = postId
    }

    fun addComment(post: FeedPost, authorName: String, text: String) {
        viewModelScope.launch {
            val res = catalogRepo.addComment(post, authorName, text)
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Não foi possível comentar."
            }
        }
    }

    fun checkoutCart(
        profile: UserProfile,
        coursesToBuy: List<Course>,
        cpfCnpj: String,
        paymentMethod: PaymentMethod,
        cardInput: CardCheckoutInput?
    ) {
        if (profile.minorAccount && !profile.guardianConsentAccepted) {
            _checkoutFeedback.value = CheckoutFeedback(
                errorMessage = "Conta de menor de 18 anos: autorização prévia do responsável é obrigatória antes de comprar (LGPD)."
            )
            return
        }
        if (coursesToBuy.isEmpty()) {
            _checkoutFeedback.value = CheckoutFeedback(errorMessage = "Selecione ao menos um curso.")
            return
        }

        viewModelScope.launch {
            _checkoutFeedback.value = CheckoutFeedback(isLoading = true, paymentMethod = paymentMethod)
            val subtotalCents = coursesToBuy.sumOf { it.effectivePriceCents }
            val activeCoupon = _appliedCoupon.value?.takeIf { it.isCurrentlyValid() }
            val discountCents = activeCoupon?.calculateDiscountCents(subtotalCents) ?: 0L
            val totalCents = (subtotalCents - discountCents).coerceAtLeast(0L)
            val titles = coursesToBuy.map { it.title }

            when (val gw = paymentService.createOrderCharge(
                courseIds = coursesToBuy.map { it.id },
                customerName = profile.fullName,
                customerEmail = profile.email,
                cpfCnpj = cpfCnpj,
                amountCents = totalCents,
                description = "FUTURE Cursos: ${titles.joinToString(", ").take(140)}",
                paymentMethod = paymentMethod,
                cardInput = cardInput,
                couponCode = activeCoupon?.code
            )) {
                is PaymentGatewayResult.NeedsConfiguration -> {
                    _checkoutFeedback.value = CheckoutFeedback(
                        needsSecretsConfig = true,
                        errorMessage = gw.message
                    )
                }
                is PaymentGatewayResult.Failed -> {
                    _checkoutFeedback.value = CheckoutFeedback(errorMessage = gw.message)
                }
                is PaymentGatewayResult.ChargeCreated -> {
                    val orderId: String
                    if (gw.persistedByBackend && !gw.orderId.isNullOrBlank()) {
                        orderId = gw.orderId
                    } else {
                        val order = Order(
                            userId = currentUserId,
                            courseIds = coursesToBuy.map { it.id },
                            courseTitles = titles,
                            totalCents = totalCents,
                            couponCode = activeCoupon?.code,
                            discountCents = discountCents,
                            paymentMethod = paymentMethod.name,
                            status = OrderStatus.PENDING.name,
                            gatewayCustomerId = gw.customerId,
                            gatewayPaymentId = gw.paymentId,
                            pixPayload = gw.pixPayload,
                            pixEncodedImage = gw.pixEncodedImage,
                            boletoUrl = gw.boletoUrl,
                            boletoIdentificationField = gw.boletoIdentificationField,
                            cardLast4 = gw.cardLast4,
                            guardianAuthorized = !profile.minorAccount || profile.guardianConsentAccepted
                        )
                        val orderRes = studentRepo.createOrder(order)
                        if (orderRes.isFailure) {
                            _checkoutFeedback.value = CheckoutFeedback(
                                errorMessage = orderRes.exceptionOrNull()?.localizedMessage ?: "Falha ao registrar pedido."
                            )
                            return@launch
                        }
                        orderId = orderRes.getOrThrow()
                        if (gw.confirmedImmediately) {
                            studentRepo.confirmOrderAndEnroll(orderId, gw.paymentId, coursesToBuy)
                        }
                    }

                    _appliedCoupon.value = null
                    _cartCourseIds.value = _cartCourseIds.value - coursesToBuy.map { it.id }.toSet()
                    if (gw.confirmedImmediately) {
                        _checkoutFeedback.value = CheckoutFeedback(
                            orderId = orderId,
                            paymentId = gw.paymentId,
                            paymentMethod = paymentMethod,
                            confirmed = true,
                            infoMessage = "Pagamento aprovado! Seus cursos foram liberados em Minha Aprendizagem."
                        )
                    } else {
                        _checkoutFeedback.value = CheckoutFeedback(
                            orderId = orderId,
                            paymentId = gw.paymentId,
                            paymentMethod = paymentMethod,
                            confirmed = false,
                            pixPayload = gw.pixPayload,
                            pixEncodedImage = gw.pixEncodedImage,
                            boletoUrl = gw.boletoUrl,
                            boletoIdentificationField = gw.boletoIdentificationField,
                            infoMessage = when (paymentMethod) {
                                PaymentMethod.PIX -> "PIX gerado! Pague usando o QR Code ou Copia e Cola e toque em Verificar Pagamento."
                                PaymentMethod.BOLETO -> "Boleto gerado com sucesso! Acesse o PDF ou copie a linha digitável."
                                PaymentMethod.CREDIT_CARD -> "Pagamento em análise (${gw.statusLabel}). Verifique em instantes."
                            }
                        )
                    }
                }
            }
        }
    }

    fun checkOrderPaymentStatus(order: Order, allCourses: List<Course>) {
        val paymentId = order.gatewayPaymentId
        if (paymentId.isNullOrBlank()) {
            _bannerMessage.value = "Este pedido não possui ID de pagamento do gateway."
            return
        }
        viewModelScope.launch {
            when (val res = paymentService.pollPaymentStatus(order.id, paymentId)) {
                is PaymentPollResult.Error -> _bannerMessage.value = res.message
                is PaymentPollResult.Status -> {
                    if (res.confirmed) {
                        if (!res.persistedByBackend) {
                            val purchased = allCourses.filter { it.id in order.courseIds }
                            studentRepo.confirmOrderAndEnroll(order.id, paymentId, purchased)
                        }
                        _checkoutFeedback.value = _checkoutFeedback.value.copy(
                            confirmed = true,
                            infoMessage = "Pagamento confirmado! Matrícula liberada."
                        )
                        _bannerMessage.value = "Pagamento confirmado! Matrícula liberada."
                    } else {
                        _bannerMessage.value = "Status atual no gateway: ${res.rawStatus}. Aguarde a compensação."
                    }
                }
            }
        }
    }

    fun subscribeToPlan(
        profile: UserProfile,
        plan: SubscriptionPlan,
        cpfCnpj: String,
        paymentMethod: PaymentMethod,
        cardInput: CardCheckoutInput?
    ) {
        if (profile.minorAccount && !profile.guardianConsentAccepted) {
            _bannerMessage.value = "Menor de 18 anos: autorização do responsável necessária para contratar assinatura."
            return
        }
        viewModelScope.launch {
            _checkoutFeedback.value = CheckoutFeedback(isLoading = true, paymentMethod = paymentMethod)
            when (val gw = paymentService.createSubscriptionCharge(
                planId = plan.id,
                customerName = profile.fullName,
                customerEmail = profile.email,
                cpfCnpj = cpfCnpj,
                amountCents = plan.priceCents,
                cycle = runCatching { com.example.domain.model.BillingCycle.valueOf(plan.billingCycle) }
                    .getOrDefault(com.example.domain.model.BillingCycle.MONTHLY),
                description = "Assinatura ${plan.name}",
                paymentMethod = paymentMethod,
                cardInput = cardInput
            )) {
                is PaymentGatewayResult.NeedsConfiguration -> {
                    _checkoutFeedback.value = CheckoutFeedback(needsSecretsConfig = true, errorMessage = gw.message)
                }
                is PaymentGatewayResult.Failed -> {
                    _checkoutFeedback.value = CheckoutFeedback(errorMessage = gw.message)
                }
                is PaymentGatewayResult.ChargeCreated -> {
                    if (!gw.persistedByBackend) {
                        studentRepo.createOrActivateSubscription(
                            plan = plan,
                            paymentMethod = paymentMethod,
                            gatewayPaymentId = gw.paymentId,
                            confirmed = gw.confirmedImmediately,
                            boletoUrl = gw.boletoUrl,
                            boletoLine = gw.boletoIdentificationField,
                            pixPayload = gw.pixPayload
                        )
                    }
                    _checkoutFeedback.value = CheckoutFeedback(
                        paymentId = gw.paymentId,
                        paymentMethod = paymentMethod,
                        confirmed = gw.confirmedImmediately,
                        infoMessage = if (gw.confirmedImmediately) {
                            "Assinatura ${plan.name} ativada!"
                        } else {
                            "Assinatura registrada (${gw.statusLabel}). Efetue o pagamento da primeira fatura."
                        }
                    )
                }
            }
        }
    }

    fun enrollViaSubscription(course: Course) {
        viewModelScope.launch {
            val res = studentRepo.enrollViaSubscription(course)
            _bannerMessage.value = if (res.isSuccess) {
                "Curso liberado pela sua assinatura!"
            } else {
                unwrapFirestoreMessage(res.exceptionOrNull() ?: Exception(), "Assinatura ativa necessária.")
            }
        }
    }

    fun cancelSubscription() {
        viewModelScope.launch {
            val res = studentRepo.cancelSubscription()
            _bannerMessage.value = if (res.isSuccess) "Assinatura cancelada." else "Falha ao cancelar."
        }
    }

    fun loadProtectedLesson(courseId: String, lessonId: String) {
        _activeLessonKey.value = courseId to lessonId
        viewModelScope.launch {
            _activeLessonState.value = UiState.Loading
            val res = catalogRepo.getProtectedLesson(courseId, lessonId)
            _activeLessonState.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(unwrapFirestoreMessage(it, "Conteúdo bloqueado para não matriculados.")) }
            )
        }
    }

    fun updateLessonPlaybackPosition(course: Course, lessonId: String, positionSeconds: Long) {
        viewModelScope.launch {
            studentRepo.updateLessonPlaybackPosition(course, lessonId, positionSeconds)
        }
    }

    fun submitCourseReview(courseId: String, authorName: String, rating: Long, comment: String) {
        viewModelScope.launch {
            val res = studentRepo.submitCourseReview(courseId, authorName, rating, comment)
            _bannerMessage.value = if (res.isSuccess) {
                "Obrigado! Sua avaliação foi publicada."
            } else {
                unwrapFirestoreMessage(res.exceptionOrNull() ?: Exception(), "Não foi possível publicar sua avaliação.")
            }
        }
    }

    fun askLessonQuestion(
        courseId: String,
        lessonId: String,
        lessonTitle: String,
        authorName: String,
        questionText: String
    ) {
        viewModelScope.launch {
            val res = studentRepo.askLessonQuestion(courseId, lessonId, lessonTitle, authorName, questionText)
            _bannerMessage.value = if (res.isSuccess) {
                "Dúvida enviada para o instrutor!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Não foi possível enviar sua dúvida."
            }
        }
    }

    fun requestOrderRefund(order: Order, userName: String, reason: String) {
        viewModelScope.launch {
            val res = if (paymentService.isBackendConfigured()) {
                paymentService.requestOrderRefundRemote(order.id, reason)
            } else {
                studentRepo.createLocalRefundRequest(order, userName, reason)
            }
            _bannerMessage.value = if (res.isSuccess) {
                "Solicitação de reembolso (CDC 7 dias) enviada para análise."
            } else {
                unwrapFirestoreMessage(res.exceptionOrNull() ?: Exception(), "Não foi possível solicitar o reembolso.")
            }
        }
    }

    fun requestParentalConsentLink(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val res = paymentService.requestParentalConsentUrl()
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Erro ao gerar link do responsável."
            }
            onResult(res)
        }
    }

    fun verifyAndActivatePlayBillingPurchase(
        productId: String,
        purchaseToken: String,
        targetType: String,
        targetId: String
    ) {
        viewModelScope.launch {
            val res = paymentService.verifyPlayBillingPurchase(
                productId = productId,
                purchaseToken = purchaseToken,
                targetType = targetType,
                targetId = targetId
            )
            _bannerMessage.value = if (res.isSuccess) {
                "Compra Google Play confirmada e acesso liberado!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Erro ao validar compra Google Play."
            }
        }
    }

    fun markLessonCompleted(
        course: Course,
        lessonId: String,
        completed: Boolean,
        allCompletedForCourse: Set<String>
    ) {
        viewModelScope.launch {
            val res = studentRepo.saveLessonProgress(course, lessonId, completed, 0L, allCompletedForCourse)
            if (res.isSuccess && completed) {
                _bannerMessage.value = "Aula concluída e progresso salvo!"
                tryAutoIssueCertificate(course)
            }
        }
    }

    fun loadAssessments(courseId: String) {
        viewModelScope.launch {
            _activeAssessmentState.value = UiState.Loading
            val res = catalogRepo.getCourseAssessments(courseId)
            _activeAssessmentState.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(unwrapFirestoreMessage(it, "Erro ao carregar avaliação.")) }
            )
        }
    }

    fun submitAssessment(
        course: Course,
        assessment: Assessment,
        selectedAnswers: Map<String, Int>,
        essayText: String
    ) {
        viewModelScope.launch {
            val existingAttempts = (attemptsState.value as? UiState.Success)?.data
                ?.filter { it.assessmentId == assessment.id && it.courseId == course.id }
                .orEmpty()
            if (existingAttempts.size >= assessment.maxAttempts) {
                _bannerMessage.value = "Você já atingiu o limite de ${assessment.maxAttempts} tentativas nesta avaliação."
                return@launch
            }
            if (assessment.cooldownHours > 0L) {
                val lastAttemptAt = existingAttempts.firstOrNull()?.createdAt?.toDate()?.time
                if (lastAttemptAt != null) {
                    val cooldownMs = assessment.cooldownHours * 3600L * 1000L
                    val elapsed = System.currentTimeMillis() - lastAttemptAt
                    if (elapsed < cooldownMs) {
                        val remainMin = ((cooldownMs - elapsed) / 60_000L).coerceAtLeast(1L)
                        _bannerMessage.value = "Aguarde ${remainMin} min antes de realizar uma nova tentativa."
                        return@launch
                    }
                }
            }

            val objQuestions = assessment.questions.filter { it.type != QuestionType.ESSAY.name }
            val hasObjQuestions = objQuestions.isNotEmpty()
            val totalObjPoints = objQuestions.sumOf { it.points }.coerceAtLeast(1L)
            val earnedObjPoints = objQuestions.sumOf { q ->
                if (selectedAnswers[q.id]?.toLong() == q.correctIndex) q.points else 0L
            }
            val objScorePercent = if (hasObjQuestions) {
                ((earnedObjPoints * 100L) / totalObjPoints).coerceIn(0L, 100L)
            } else {
                0L
            }
            val hasEssay = assessment.allowEssay && essayText.isNotBlank()
            val passed = !hasEssay && hasObjQuestions && objScorePercent >= assessment.passingScore

            val attempt = AssessmentAttempt(
                userId = currentUserId,
                courseId = course.id,
                assessmentId = assessment.id,
                assessmentTitle = assessment.title,
                objectiveScore = objScorePercent,
                essayAnswer = essayText.trim().takeIf { it.isNotBlank() },
                finalScore = objScorePercent,
                passed = passed,
                status = if (hasEssay) "PENDING_REVIEW" else "GRADED",
                feedback = when {
                    hasEssay && !hasObjQuestions -> "Resposta discursiva enviada para correção da equipe."
                    hasEssay -> "Questões objetivas corrigidas ($objScorePercent%). Resposta discursiva aguardando correção administrativa."
                    passed -> "Excelente desempenho! Você atingiu a nota mínima (${assessment.passingScore}%)."
                    else -> "Você obteve $objScorePercent%. Revise os materiais e tente novamente (mínimo ${assessment.passingScore}%)."
                }
            )
            val res = studentRepo.submitAssessmentAttempt(attempt)
            if (res.isSuccess) {
                _bannerMessage.value = attempt.feedback
                if (passed) {
                    tryAutoIssueCertificate(course, objScorePercent)
                }
            } else {
                _bannerMessage.value = "Erro ao enviar avaliação."
            }
        }
    }

    fun tryAutoIssueCertificate(
        course: Course,
        knownScore: Long? = null,
        notifyIfBlocked: Boolean = false
    ) {
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data
            val enrollment = (enrollmentsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.courseId == course.id }
            val attendanceList = (lessonAttendanceState.value as? UiState.Success)?.data.orEmpty()
            val studiedSeconds = attendanceList
                .filter { it.courseId == course.id }
                .sumOf { it.attendedSeconds.coerceAtLeast(0L) }
            val requiredMinutes = course.effectiveWorkloadMinutes
            val studiedMinutes = studiedSeconds / 60L
            val hasRequiredStudyTime = (enrollment?.certificateProgressPercent ?: 0L) >= 100L ||
                studiedSeconds >= course.requiredStudySeconds

            val attempts = (attemptsState.value as? UiState.Success)?.data.orEmpty()
            val passingAttempt = attempts
                .filter { it.courseId == course.id && it.passed }
                .maxByOrNull { it.finalScore }

            val score = knownScore ?: passingAttempt?.finalScore
            if (enrollment == null || enrollment.progressPercent < 100L) {
                if (notifyIfBlocked) {
                    _bannerMessage.value = "Conclua 100% das aulas de ${course.title} antes de emitir o certificado."
                }
                return@launch
            }
            if (!hasRequiredStudyTime) {
                if (notifyIfBlocked) {
                    val missing = (requiredMinutes - studiedMinutes).coerceAtLeast(1L)
                    _bannerMessage.value = "Tempo mínimo ainda não atingido: $studiedMinutes de $requiredMinutes min estudados (faltam $missing min)."
                }
                return@launch
            }
            if (score == null || score < course.minPassingScore) {
                if (notifyIfBlocked) {
                    _bannerMessage.value = "É necessário atingir nota mínima de ${course.minPassingScore}% na avaliação final."
                }
                return@launch
            }

            if (profile?.certificateNameConfirmed != true || profile.certificateFullName.isNullOrBlank()) {
                _forceCertificateNamePrompt.value = true
                _bannerMessage.value = "Confirme seu nome completo definitivo para liberar a emissão do certificado."
                return@launch
            }
            val studentName = profile.certificateFullName
            val certRes = studentRepo.issueCertificateIfEligible(studentName, course, score)
            if (certRes.isSuccess) {
                _bannerMessage.value = "Parabéns! Certificado digital emitido para ${course.title}."
            } else if (notifyIfBlocked) {
                _bannerMessage.value = unwrapFirestoreMessage(
                    certRes.exceptionOrNull() ?: Exception(),
                    "Não foi possível emitir o certificado agora."
                )
            }
        }
    }

    fun lockCertificateFullName(
        fullName: String,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = studentRepo.lockCertificateFullName(fullName)
            if (res.isSuccess) {
                _forceCertificateNamePrompt.value = false
                _bannerMessage.value = "Nome definitivo confirmado e bloqueado para certificados!"
                onDone()
            } else {
                val msg = unwrapFirestoreMessage(
                    res.exceptionOrNull() ?: Exception(),
                    res.exceptionOrNull()?.localizedMessage ?: "Não foi possível confirmar o nome."
                )
                onError(msg)
            }
        }
    }

    fun recordAttendanceHeartbeat(
        course: Course,
        lessonId: String,
        lessonTitle: String,
        deltaSeconds: Long
    ) {
        viewModelScope.launch {
            val res = studentRepo.recordAttendanceHeartbeat(course, lessonId, lessonTitle, deltaSeconds)
            if (res.isSuccess) {
                val attendanceList = (lessonAttendanceState.value as? UiState.Success)?.data.orEmpty()
                val updatedCourseSeconds = attendanceList
                    .filter { it.courseId == course.id }
                    .sumOf {
                        if (it.lessonId == lessonId) maxOf(it.attendedSeconds, res.getOrThrow().attendedSeconds)
                        else it.attendedSeconds
                    }
                    .coerceAtLeast(res.getOrThrow().attendedSeconds)
                if (updatedCourseSeconds >= course.requiredStudySeconds) {
                    tryAutoIssueCertificate(course)
                }
            }
        }
    }

    fun submitReport(
        report: UserReport,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = studentRepo.submitReport(report)
            if (res.isSuccess) {
                _bannerMessage.value = "Denúncia registrada com sucesso. Nossa equipe irá analisar."
                onDone()
            } else {
                val msg = unwrapFirestoreMessage(
                    res.exceptionOrNull() ?: Exception(),
                    res.exceptionOrNull()?.localizedMessage ?: "Não foi possível registrar a denúncia."
                )
                onError(msg)
            }
        }
    }

    fun verifyCertificateCode(code: String) {
        viewModelScope.launch {
            val res = studentRepo.verifyCertificateCode(code)
            _validationResult.value = res.fold(
                onSuccess = { Pair(it != null && it.valid, it) },
                onFailure = { Pair(false, null) }
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { studentRepo.markNotificationRead(notificationId) }
    }

    suspend fun isLatestTicketMessageFromStudent(ticketId: String): Boolean =
        adminRepo.isLatestMessageFromStudent(ticketId)

    fun createSupportTicket(
        userName: String,
        userPhotoUrl: String?,
        subject: String,
        category: String,
        message: String,
        attachmentName: String?,
        imageUrl: String? = null
    ) {
        viewModelScope.launch {
            val res = studentRepo.createSupportTicket(
                userName = userName,
                userPhotoUrl = userPhotoUrl,
                subject = subject,
                category = category,
                initialMessage = message,
                attachmentName = attachmentName,
                imageUrl = imageUrl
            )
            if (res.isSuccess) {
                _activeTicketId.value = Pair(res.getOrThrow(), currentUserId)
                _bannerMessage.value = "Chamado aberto com a equipe FUTURE."
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Falha ao abrir chamado."
            }
        }
    }

    fun openTicket(ticketId: String, ownerId: String) {
        _activeTicketId.value = Pair(ticketId, ownerId)
    }

    fun sendSupportMessage(
        ticketId: String,
        ticketOwnerId: String,
        senderName: String,
        senderPhotoUrl: String?,
        fromAdmin: Boolean,
        text: String,
        attachmentName: String?,
        imageUrl: String? = null
    ) {
        viewModelScope.launch {
            val res = studentRepo.sendSupportMessage(
                ticketId = ticketId,
                ticketOwnerId = ticketOwnerId,
                senderName = senderName,
                senderPhotoUrl = senderPhotoUrl,
                fromAdmin = fromAdmin,
                text = text,
                attachmentName = attachmentName,
                imageUrl = imageUrl
            )
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Mensagem bloqueada ou falha no envio."
            }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                val root = fe ?: error
                SecurityLogger.w("MainFutureVM", fallbackError, root)
                emit(UiState.Error(unwrapFirestoreMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
