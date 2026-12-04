package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppCheckHelper
import com.example.core.AppErrorLogger
import com.example.core.BiometricAuthHelper
import com.example.core.FutureFirebaseMessagingService
import com.example.core.NotificationHelper
import com.example.core.PlayBillingManager
import com.example.core.PlayBillingOutcome
import com.example.core.PreferencesManager
import com.example.core.UiState
import com.example.data.remote.PaymentGatewayService
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthManager
import com.example.data.repository.CatalogRepository
import com.example.data.repository.StudentRepository
import com.example.domain.model.OrderStatus
import com.example.domain.model.ReportStatus
import com.example.domain.model.ReportType
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserProfile
import com.example.ui.navigation.FutureAppShell
import com.example.ui.navigation.Routes
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AssessmentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartAndCheckoutScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CertificatesScreen
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.FutureReportDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.MyLearningScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingLgpdScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.futureTextFieldColors
import com.example.ui.theme.FutureLogoWordmark
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureTheme
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.PlanetaryArcBackdrop
import com.example.ui.theme.futureColors
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MainFutureViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private var pendingNotificationNav by mutableStateOf<Pair<String, String?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppCheckHelper.configure(this, intent)
        NotificationHelper.ensureChannels(this)
        extractNotificationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            FutureAppRoot(
                pendingNotificationNav = pendingNotificationNav,
                onConsumeNotificationNav = { pendingNotificationNav = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationIntent(intent)
    }

    private fun extractNotificationIntent(intent: Intent?) {
        val targetRoute = intent?.getStringExtra(NotificationHelper.EXTRA_TARGET_ROUTE)
        val notifId = intent?.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_ID)
        if (!targetRoute.isNullOrBlank()) {
            pendingNotificationNav = targetRoute to notifId
        }
    }
}

@Composable
private fun SecureScreenFlagEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        val window = (context as? FragmentActivity)?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (enabled) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

@Composable
private fun FutureAppRoot(
    pendingNotificationNav: Pair<String, String?>?,
    onConsumeNotificationNav: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val prefsManager = remember { PreferencesManager(appContext) }

    val rememberSession by prefsManager.rememberSession.collectAsStateWithLifecycle(initialValue = true)
    val themeMode by prefsManager.themeMode.collectAsStateWithLifecycle(initialValue = "DARK")
    val isDarkTheme = themeMode != "LIGHT"
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var sessionEpoch by remember { mutableIntStateOf(0) }
    var isResettingSession by remember { mutableStateOf(false) }

    SideEffect {
        val activity = context as? FragmentActivity ?: return@SideEffect
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        activity.enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
    }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        currentUser = auth.currentUser
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val shouldRemember = prefsManager.rememberSession.first()
        if (!shouldRemember && Firebase.auth.currentUser != null) {
            prefsManager.clearSensitivePreferences()
            AuthManager.signOutSuspend(credentialManager)
            (context as? FragmentActivity)?.viewModelStore?.clear()
            sessionEpoch++
            currentUser = Firebase.auth.currentUser
        } else if (shouldRemember && Firebase.auth.currentUser == null) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    FutureTheme(darkTheme = isDarkTheme) {
        val performSignOutClean: () -> Unit = {
            if (!isResettingSession) {
                isResettingSession = true
                scope.launch {
                    withContext(NonCancellable) {
                        FutureFirebaseMessagingService.removeCurrentFcmToken(appContext)
                        (context as? FragmentActivity)?.viewModelStore?.clear()
                        delay(150L)
                        prefsManager.clearSensitivePreferences()
                        AuthManager.signOutSuspend(credentialManager)
                        sessionEpoch++
                        currentUser = null
                        isResettingSession = false
                    }
                }
            }
        }

        val performFullResetSignOut: () -> Unit = {
            if (!isResettingSession) {
                isResettingSession = true
                scope.launch {
                    withContext(NonCancellable) {
                        FutureFirebaseMessagingService.removeCurrentFcmToken(appContext)
                        (context as? FragmentActivity)?.viewModelStore?.clear()
                        delay(250L)
                        prefsManager.clearSensitivePreferences()
                        AuthManager.signOutSuspend(credentialManager)
                        runCatching {
                            val db = FirebaseFirestore.getInstance(
                                appContext.getString(R.string.firestore_database_id)
                            )
                            db.terminate().await()
                            db.clearPersistence().await()
                        }
                        delay(150L)
                        sessionEpoch++
                        currentUser = null
                        isResettingSession = false
                    }
                }
            }
        }

        val c = MaterialTheme.futureColors
        val user = currentUser
        if (isResettingSession) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background),
                contentAlignment = Alignment.Center
            ) {
                PlanetaryArcBackdrop(modifier = Modifier.fillMaxSize())
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FutureLogoWordmark(centered = true)
                    Spacer(Modifier.height(20.dp))
                    CircularProgressIndicator(color = c.textPrimary)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Limpando cache e reiniciando sessão...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (user == null) {
            SecureScreenFlagEffect(enabled = false)
            AuthScreen(
                rememberMe = rememberSession,
                onRememberMeChange = { remember ->
                    scope.launch { prefsManager.setRememberSession(remember) }
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            key(user.uid, sessionEpoch) {
                AuthenticatedFutureFlow(
                    user = user,
                    sessionEpoch = sessionEpoch,
                    prefsManager = prefsManager,
                    themeMode = themeMode,
                    pendingNotificationNav = pendingNotificationNav,
                    onConsumeNotificationNav = onConsumeNotificationNav,
                    onRetryAccount = {
                        (context as? FragmentActivity)?.viewModelStore?.clear()
                        sessionEpoch++
                    },
                    onSignOut = performSignOutClean,
                    onPlatformFullReset = performFullResetSignOut
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedFutureFlow(
    user: FirebaseUser,
    sessionEpoch: Int,
    prefsManager: PreferencesManager,
    themeMode: String,
    pendingNotificationNav: Pair<String, String?>?,
    onConsumeNotificationNav: () -> Unit,
    onRetryAccount: () -> Unit,
    onSignOut: () -> Unit,
    onPlatformFullReset: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val mainFactory = remember(user.uid, sessionEpoch) {
        viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] ?: appContext
                val catalogRepo = CatalogRepository(application)
                val studentRepo = StudentRepository(application)
                val adminRepo = AdminRepository(application)
                val paymentService = PaymentGatewayService()
                MainFutureViewModel(
                    catalogRepo = catalogRepo,
                    studentRepo = studentRepo,
                    adminRepo = adminRepo,
                    paymentService = paymentService,
                    prefsManager = prefsManager,
                    currentUserId = user.uid
                )
            }
        }
    }

    val viewModel: MainFutureViewModel = viewModel(key = "${user.uid}_$sessionEpoch", factory = mainFactory)
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    LaunchedEffect(user.uid) {
        AppErrorLogger.configureTelemetryUser(user.uid)
        FutureFirebaseMessagingService.syncCurrentFcmToken(appContext)
    }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val c = MaterialTheme.futureColors
    when (val pState = profileState) {
        is UiState.Loading -> {
            var showSlowHint by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(6000L)
                showSlowHint = true
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background),
                contentAlignment = Alignment.Center
            ) {
                PlanetaryArcBackdrop(modifier = Modifier.fillMaxSize())
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FutureLogoWordmark(centered = true)
                    Spacer(Modifier.height(20.dp))
                    CircularProgressIndicator(color = c.textPrimary)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Carregando sua conta FUTURE...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    if (showSlowHint) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Demorando mais que o normal? Verifique sua conexão com a internet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        FutureOutlinedButton(text = "Trocar conta", onClick = onSignOut)
                    }
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background),
                contentAlignment = Alignment.Center
            ) {
                PlanetaryArcBackdrop(modifier = Modifier.fillMaxSize())
                NeonBorderCard(
                    modifier = Modifier.padding(24.dp),
                    brightBorder = true
                ) {
                    Text("Não foi possível carregar sua conta", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(pState.message, color = c.error)
                    Spacer(Modifier.height(14.dp))
                    FuturePrimaryButton(text = "Tentar novamente", onClick = onRetryAccount)
                    Spacer(Modifier.height(8.dp))
                    FutureOutlinedButton(text = "Sair e tentar novamente", onClick = onSignOut, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                SecureScreenFlagEffect(enabled = true)
                var isSavingProfile by remember { mutableStateOf(false) }
                var onboardingError by remember { mutableStateOf<String?>(null) }
                OnboardingLgpdScreen(
                    uid = user.uid,
                    initialName = user.displayName.orEmpty(),
                    initialEmail = user.email.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString(),
                    isSaving = isSavingProfile,
                    serverError = onboardingError,
                    onSaveProfile = { newProfile ->
                        isSavingProfile = true
                        onboardingError = null
                        viewModel.saveProfile(
                            profile = newProfile.copy(themePreference = themeMode),
                            isNew = true,
                            onDone = { isSavingProfile = false },
                            onError = { err ->
                                isSavingProfile = false
                                onboardingError = err
                            }
                        )
                    },
                    onSignOut = onSignOut
                )
            } else {
                FutureMainNavigation(
                    viewModel = viewModel,
                    profile = profile,
                    sessionEpoch = sessionEpoch,
                    themeMode = themeMode,
                    snackbarHostState = snackbarHostState,
                    pendingNotificationNav = pendingNotificationNav,
                    onConsumeNotificationNav = onConsumeNotificationNav,
                    onSignOut = onSignOut,
                    onPlatformFullReset = onPlatformFullReset
                )
            }
        }
    }
}

private sealed interface FutureRoute {
    val routeKey: String

    data object Home : FutureRoute { override val routeKey = Routes.HOME }
    data object Catalog : FutureRoute { override val routeKey = Routes.CATALOG }
    data class CourseDetail(val courseId: String) : FutureRoute {
        override val routeKey = Routes.courseDetail(courseId)
    }
    data object CartCheckout : FutureRoute { override val routeKey = Routes.CART_CHECKOUT }
    data object Subscriptions : FutureRoute { override val routeKey = Routes.SUBSCRIPTIONS }
    data object MyLearning : FutureRoute { override val routeKey = Routes.MY_LEARNING }
    data class LessonPlayer(val courseId: String, val lessonId: String) : FutureRoute {
        override val routeKey = Routes.lessonPlayer(courseId, lessonId)
    }
    data object Assessments : FutureRoute { override val routeKey = Routes.ASSESSMENTS }
    data object Certificates : FutureRoute { override val routeKey = Routes.CERTIFICATES }
    data object Notifications : FutureRoute { override val routeKey = Routes.NOTIFICATIONS }
    data class Support(val ticketId: String? = null, val ownerId: String? = null) : FutureRoute {
        override val routeKey: String = if (ticketId.isNullOrBlank()) {
            Routes.SUPPORT
        } else {
            Routes.supportTicket(ticketId, ownerId.orEmpty())
        }
    }
    data object Profile : FutureRoute { override val routeKey = Routes.PROFILE }
    data class Admin(val initialTab: Int = 0) : FutureRoute {
        override val routeKey: String = if (initialTab == 0) Routes.ADMIN else Routes.adminTab(initialTab)
    }
}

private fun parseFutureRoute(route: String): FutureRoute {
    return when {
        route == Routes.HOME -> FutureRoute.Home
        route == Routes.CATALOG -> FutureRoute.Catalog
        route.startsWith("course_detail/") -> {
            FutureRoute.CourseDetail(route.removePrefix("course_detail/"))
        }
        route == Routes.CART_CHECKOUT -> FutureRoute.CartCheckout
        route == Routes.SUBSCRIPTIONS -> FutureRoute.Subscriptions
        route == Routes.MY_LEARNING -> FutureRoute.MyLearning
        route.startsWith("lesson_player/") -> {
            val parts = route.removePrefix("lesson_player/").split("/")
            FutureRoute.LessonPlayer(
                courseId = parts.getOrNull(0).orEmpty(),
                lessonId = parts.getOrNull(1).orEmpty()
            )
        }
        route == Routes.ASSESSMENTS -> FutureRoute.Assessments
        route == Routes.CERTIFICATES -> FutureRoute.Certificates
        route == Routes.NOTIFICATIONS -> FutureRoute.Notifications
        route == Routes.SUPPORT -> FutureRoute.Support()
        route.startsWith("support/") -> {
            val parts = route.removePrefix("support/").split("/")
            FutureRoute.Support(
                ticketId = parts.getOrNull(0)?.takeIf { it.isNotBlank() },
                ownerId = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
            )
        }
        route == Routes.PROFILE -> FutureRoute.Profile
        route == Routes.ADMIN -> FutureRoute.Admin()
        route.startsWith("admin/") -> {
            val tab = route.removePrefix("admin/").toIntOrNull() ?: 0
            FutureRoute.Admin(initialTab = tab)
        }
        else -> FutureRoute.Home
    }
}

private data class ReportDialogTarget(
    val type: ReportType,
    val targetUserId: String? = null,
    val targetUserName: String? = null,
    val messageId: String? = null,
    val ticketId: String? = null,
    val messageExcerpt: String? = null
)

@Composable
private fun FutureMainNavigation(
    viewModel: MainFutureViewModel,
    profile: UserProfile,
    sessionEpoch: Int,
    themeMode: String,
    snackbarHostState: SnackbarHostState,
    pendingNotificationNav: Pair<String, String?>?,
    onConsumeNotificationNav: () -> Unit,
    onSignOut: () -> Unit,
    onPlatformFullReset: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val appContext = context.applicationContext
    val backStack = remember { mutableStateListOf<FutureRoute>(FutureRoute.Home) }
    val currentScreen = backStack.last()
    val currentRoute = currentScreen.routeKey

    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val currentAuthEmail = Firebase.auth.currentUser?.email ?: profile.email
    val isGoogleOnlyAdminNotice = !isAdmin &&
        currentAuthEmail.trim().equals(AdminRepository.ROOT_ADMIN_EMAIL, ignoreCase = true)
    val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
    val feedPostsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val activePostComments by viewModel.activePostComments.collectAsStateWithLifecycle()
    val plansState by viewModel.plansState.collectAsStateWithLifecycle()
    val enrollmentsState by viewModel.enrollmentsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val subscriptionState by viewModel.subscriptionState.collectAsStateWithLifecycle()
    val lessonProgressState by viewModel.lessonProgressState.collectAsStateWithLifecycle()
    val lessonAttendanceState by viewModel.lessonAttendanceState.collectAsStateWithLifecycle()
    val attemptsState by viewModel.attemptsState.collectAsStateWithLifecycle()
    val certificatesState by viewModel.certificatesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val seenNotificationIds by viewModel.seenNotificationIds.collectAsStateWithLifecycle()
    val ticketsState by viewModel.ticketsState.collectAsStateWithLifecycle()
    val userReportsState by viewModel.userReportsState.collectAsStateWithLifecycle()
    val activeTicketMessages by viewModel.activeTicketMessages.collectAsStateWithLifecycle()
    val activeLessonState by viewModel.activeLessonState.collectAsStateWithLifecycle()
    val activeAssessmentState by viewModel.activeAssessmentState.collectAsStateWithLifecycle()
    val validationResult by viewModel.validationResult.collectAsStateWithLifecycle()
    val checkoutFeedback by viewModel.checkoutFeedback.collectAsStateWithLifecycle()
    val forceCertificateNamePrompt by viewModel.forceCertificateNamePrompt.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedSubcategory by viewModel.selectedSubcategory.collectAsStateWithLifecycle()
    val onlyFavoritesFilter by viewModel.onlyFavoritesFilter.collectAsStateWithLifecycle()
    val cartCourseIds by viewModel.cartCourseIds.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val activeBillingMode = platformConfig.parsedBillingMode
    val favoriteCourseIds by viewModel.favoriteCourseIds.collectAsStateWithLifecycle()
    val refundRequestsState by viewModel.refundRequestsState.collectAsStateWithLifecycle()
    val appliedCoupon by viewModel.appliedCoupon.collectAsStateWithLifecycle()
    val activeLessonQuestions by viewModel.activeLessonQuestions.collectAsStateWithLifecycle()
    val activeCourseReviews by viewModel.activeCourseReviews.collectAsStateWithLifecycle()

    val allCourses = (coursesState as? UiState.Success)?.data.orEmpty()
    val allEnrollments = (enrollmentsState as? UiState.Success)?.data.orEmpty()
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val currentSubscription = (subscriptionState as? UiState.Success)?.data
    val lessonProgressList = (lessonProgressState as? UiState.Success)?.data.orEmpty()
    val lessonAttendanceList = (lessonAttendanceState as? UiState.Success)?.data.orEmpty()
    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = allNotifications.count { !it.read }
    val allRefundRequests = (refundRequestsState as? UiState.Success)?.data.orEmpty()
    val adminTicketsFeed by viewModel.adminTicketsFeed.collectAsStateWithLifecycle()
    val adminReportsFeed by viewModel.adminReportsFeed.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val playBillingManager = remember { PlayBillingManager(appContext) }
    DisposableEffect(playBillingManager) {
        onDispose { playBillingManager.release() }
    }

    val launchPlayCoursePurchase: (com.example.domain.model.Course) -> Unit = { course ->
        val activity = context as? android.app.Activity
        val productId = course.playProductId?.trim().orEmpty()
        if (activity == null) {
            viewModel.showBanner("Abra o checkout pela tela principal do aplicativo.")
        } else if (productId.isBlank()) {
            viewModel.showBanner("Produto Google Play (playProductId) ainda não configurado para este curso.")
        } else {
            scope.launch {
                playBillingManager.launchPurchase(
                    activity = activity,
                    productId = productId,
                    isSubscription = false
                ) { outcome ->
                    when (outcome) {
                        is PlayBillingOutcome.Purchased -> viewModel.verifyAndActivatePlayBillingPurchase(
                            productId = outcome.productId.ifBlank { productId },
                            purchaseToken = outcome.purchaseToken,
                            targetType = "COURSE",
                            targetId = course.id
                        )
                        is PlayBillingOutcome.Pending -> viewModel.showBanner(outcome.message)
                        is PlayBillingOutcome.Error -> viewModel.showBanner(outcome.message)
                        is PlayBillingOutcome.Cancelled -> Unit
                    }
                }
            }
        }
    }

    val launchPlayPlanPurchase: (com.example.domain.model.SubscriptionPlan) -> Unit = { plan ->
        val activity = context as? android.app.Activity
        val productId = plan.playProductId?.trim().orEmpty()
        if (activity == null) {
            viewModel.showBanner("Abra os planos pela tela principal do aplicativo.")
        } else if (productId.isBlank()) {
            viewModel.showBanner("ID de assinatura Google Play (playProductId) ainda não configurado para este plano.")
        } else {
            scope.launch {
                playBillingManager.launchPurchase(
                    activity = activity,
                    productId = productId,
                    isSubscription = true
                ) { outcome ->
                    when (outcome) {
                        is PlayBillingOutcome.Purchased -> viewModel.verifyAndActivatePlayBillingPurchase(
                            productId = outcome.productId.ifBlank { productId },
                            purchaseToken = outcome.purchaseToken,
                            targetType = "SUBSCRIPTION",
                            targetId = plan.id
                        )
                        is PlayBillingOutcome.Pending -> viewModel.showBanner(outcome.message)
                        is PlayBillingOutcome.Error -> viewModel.showBanner(outcome.message)
                        is PlayBillingOutcome.Cancelled -> Unit
                    }
                }
            }
        }
    }

    LaunchedEffect(currentRoute) {
        AppErrorLogger.logAnalyticsEvent(context, "screen_view", mapOf("screen" to currentRoute))
    }

    var isPortraitVideoPlayback by remember { mutableStateOf(false) }
    LaunchedEffect(currentScreen) {
        if (currentScreen !is FutureRoute.LessonPlayer) {
            isPortraitVideoPlayback = false
        }
    }

    var reportDialogTarget by remember { mutableStateOf<ReportDialogTarget?>(null) }
    var manualCertNameDialogOpen by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    // One-time POST_NOTIFICATIONS request on Android 13+
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationHelper.hasNotificationPermission(context)
    }
    var promptedNotifPermission by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !promptedNotifPermission &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            promptedNotifPermission = true
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Deliver unread unseen notifications locally without duplicates
    LaunchedEffect(
        allNotifications,
        seenNotificationIds,
        hasNotifPermission,
        profile.notificationsEnabled,
        profile.promoNotificationsEnabled
    ) {
        if (!hasNotifPermission) return@LaunchedEffect
        val unseen = allNotifications.filter { !it.read && it.id.isNotBlank() && it.id !in seenNotificationIds }
        if (unseen.isNotEmpty()) {
            val postedIds = mutableListOf<String>()
            unseen.take(6).forEach { notif ->
                if (NotificationHelper.showSystemNotification(context, notif, profile)) {
                    postedIds.add(notif.id)
                }
            }
            if (postedIds.isNotEmpty()) {
                viewModel.markNotificationsNotifiedLocally(postedIds)
            }
        }
    }

    // Real-time Admin system notifications for new/updated support tickets & reports
    var adminTicketBaselineSet by remember { mutableStateOf(false) }
    val seenAdminTicketSignatures = remember { mutableMapOf<String, String>() }
    LaunchedEffect(isAdmin, adminTicketsFeed, hasNotifPermission) {
        if (!isAdmin) return@LaunchedEffect
        if (!adminTicketBaselineSet) {
            adminTicketsFeed.forEach { ticket ->
                seenAdminTicketSignatures[ticket.id] = "${ticket.updatedAt?.seconds ?: 0}|${ticket.lastMessage}"
            }
            adminTicketBaselineSet = true
            return@LaunchedEffect
        }
        val changed = adminTicketsFeed.filter { ticket ->
            val sig = "${ticket.updatedAt?.seconds ?: 0}|${ticket.lastMessage}"
            val prev = seenAdminTicketSignatures[ticket.id]
            seenAdminTicketSignatures[ticket.id] = sig
            prev != sig && ticket.status != TicketStatus.RESOLVED.name
        }
        if (changed.isNotEmpty() && hasNotifPermission) {
            changed.take(3).forEach { ticket ->
                val fromStudent = viewModel.isLatestTicketMessageFromStudent(ticket.id)
                if (fromStudent) {
                    NotificationHelper.showAdminSystemNotification(
                        context = context,
                        uniqueKey = "ticket_${ticket.id}_${ticket.updatedAt?.seconds ?: 0}",
                        title = "Chamado: ${ticket.subject.ifBlank { ticket.category }}",
                        body = ticket.lastMessage.ifBlank { "Nova mensagem no atendimento." },
                        senderName = ticket.userName.ifBlank { "Aluno FUTURE" },
                        targetRoute = Routes.adminTab(7),
                        ticketId = ticket.id,
                        ticketOwnerId = ticket.userId,
                        adminProfile = profile
                    )
                }
            }
        }
    }

    var adminReportBaselineSet by remember { mutableStateOf(false) }
    val seenAdminReportIds = remember { mutableSetOf<String>() }
    LaunchedEffect(isAdmin, adminReportsFeed, hasNotifPermission) {
        if (!isAdmin) return@LaunchedEffect
        if (!adminReportBaselineSet) {
            seenAdminReportIds.addAll(adminReportsFeed.map { it.id })
            adminReportBaselineSet = true
            return@LaunchedEffect
        }
        val newlyOpened = adminReportsFeed.filter { report ->
            val isNew = report.id !in seenAdminReportIds
            seenAdminReportIds.add(report.id)
            isNew && report.status == ReportStatus.OPEN.name
        }
        if (newlyOpened.isNotEmpty() && hasNotifPermission) {
            newlyOpened.take(3).forEach { report ->
                NotificationHelper.showAdminSystemNotification(
                    context = context,
                    uniqueKey = "report_${report.id}",
                    title = "Nova denúncia: ${report.reason.take(80)}",
                    body = report.details.ifBlank { "Nova denúncia enviada para análise." },
                    senderName = report.reporterName.ifBlank { "Aluno FUTURE" },
                    targetRoute = Routes.adminTab(8),
                    adminProfile = profile
                )
            }
        }
    }

    // Content protection & financial FLAG_SECURE enforcement (Admin panel allows screenshots & screen recording)
    val isSensitiveRoute = when (currentScreen) {
        is FutureRoute.LessonPlayer,
        is FutureRoute.CartCheckout,
        is FutureRoute.Subscriptions,
        is FutureRoute.Profile,
        is FutureRoute.Certificates,
        is FutureRoute.Support -> true
        else -> false
    }
    SecureScreenFlagEffect(enabled = isSensitiveRoute)

    val navigateSingleTop: (String) -> Unit = { route ->
        val target = parseFutureRoute(route)
        if (target is FutureRoute.Admin) {
            val activity = context as? FragmentActivity
            if (activity != null) {
                BiometricAuthHelper.authenticateForCriticalAction(
                    activity = activity,
                    title = "Acesso Administrativo",
                    subtitle = "Confirme sua identidade para abrir o Painel Administrativo",
                    onAuthorized = {
                        if (backStack.lastOrNull() != target) {
                            backStack.removeAll { it == target }
                            backStack.add(target)
                        }
                    },
                    onDenied = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            } else if (backStack.lastOrNull() != target) {
                backStack.removeAll { it == target }
                backStack.add(target)
            }
        } else if (backStack.lastOrNull() != target) {
            backStack.removeAll { it == target }
            backStack.add(target)
        }
    }

    // Handle system notification tap deep-link routing
    LaunchedEffect(pendingNotificationNav) {
        pendingNotificationNav?.let { (route, notifId) ->
            if (route.isNotBlank()) {
                navigateSingleTop(route)
            }
            if (!notifId.isNullOrBlank()) {
                viewModel.markNotificationRead(notifId)
            }
            onConsumeNotificationNav()
        }
    }

    FutureAppShell(
        currentRoute = currentRoute,
        cartCount = cartCourseIds.size,
        unreadNotificationsCount = unreadNotifCount,
        isAdmin = isAdmin,
        showAdminVerificationHint = isGoogleOnlyAdminNotice,
        isDarkTheme = themeMode != "LIGHT",
        onChangeThemeMode = { mode -> viewModel.setThemeMode(mode, profile) },
        snackbarHostState = snackbarHostState,
        onOpenReport = { reportDialogTarget = ReportDialogTarget(type = ReportType.GENERAL) },
        onNavigate = navigateSingleTop
    ) {
        AnimatedContent(
            targetState = currentScreen,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = scaleIn(
                        initialScale = 0.90f,
                        animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                    ) + fadeIn(
                        initialAlpha = 0.35f,
                        animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                    ),
                    initialContentExit = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> -fullWidth }
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
                        targetAlpha = 0.92f
                    ),
                    targetContentZIndex = -1f
                )
            },
            label = "future_page_transition"
        ) { screen ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                when (screen) {
                    is FutureRoute.Home -> {
                        HomeScreen(
                            studentName = profile.fullName,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { viewModel.setSearchQuery(it) },
                            feedPostsState = feedPostsState,
                            coursesState = coursesState,
                            likedPostIds = likedPostIds,
                            activeComments = activePostComments,
                            onExploreCourses = { navigateSingleTop(Routes.CATALOG) },
                            onSelectCategory = { cat ->
                                viewModel.selectCategory(cat.name)
                                navigateSingleTop(Routes.CATALOG)
                            },
                            onOpenCourse = { id -> navigateSingleTop(Routes.courseDetail(id)) },
                            onToggleLike = { post -> viewModel.toggleLikePost(post) },
                            onOpenComments = { post -> viewModel.openPostComments(post?.id) },
                            onSendComment = { post, text -> viewModel.addComment(post, profile.fullName, text) }
                        )
                    }

                    is FutureRoute.Catalog -> {
                        CatalogScreen(
                            coursesState = coursesState,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            selectedSubcategory = selectedSubcategory,
                            favoriteCourseIds = favoriteCourseIds,
                            onlyFavorites = onlyFavoritesFilter,
                            onToggleOnlyFavorites = { viewModel.setOnlyFavoritesFilter(it) },
                            onToggleFavorite = { viewModel.toggleFavoriteCourse(it) },
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onSelectSubcategory = { viewModel.selectSubcategory(it) },
                            onOpenCourse = { id -> navigateSingleTop(Routes.courseDetail(id)) }
                        )
                    }

                    is FutureRoute.CourseDetail -> {
                        val courseId = screen.courseId
                        val course = allCourses.firstOrNull { it.id == courseId }
                        val enrollment = allEnrollments.firstOrNull { it.courseId == courseId }
                        CourseDetailScreen(
                            course = course,
                            enrollment = enrollment,
                            subscription = currentSubscription,
                            inCart = courseId in cartCourseIds,
                            isFavorite = courseId in favoriteCourseIds,
                            billingMode = activeBillingMode,
                            reviews = activeCourseReviews,
                            onOpenReviewsLoad = { cid -> viewModel.openCourseReviews(cid) },
                            onToggleFavorite = { viewModel.toggleFavoriteCourse(courseId) },
                            onSubmitReview = { rating, comment ->
                                viewModel.submitCourseReview(courseId, profile.fullName, rating, comment)
                            },
                            onPlayBillingBuy = launchPlayCoursePurchase,
                            onBack = popBack,
                            onAddToCart = { item -> viewModel.addToCart(item.id) },
                            onBuyNow = { item ->
                                viewModel.addToCart(item.id)
                                navigateSingleTop(Routes.CART_CHECKOUT)
                            },
                            onEnrollViaSubscription = { item -> viewModel.enrollViaSubscription(item) },
                            onOpenLesson = { cid, lid -> navigateSingleTop(Routes.lessonPlayer(cid, lid)) }
                        )
                    }

                    is FutureRoute.CartCheckout -> {
                        CartAndCheckoutScreen(
                            profile = profile,
                            allCourses = allCourses,
                            cartCourseIds = cartCourseIds,
                            ordersState = ordersState,
                            checkoutFeedback = checkoutFeedback,
                            gatewayConfigured = viewModel.isPaymentGatewayConfigured(),
                            billingMode = activeBillingMode,
                            appliedCoupon = appliedCoupon,
                            refundRequests = allRefundRequests,
                            onApplyCoupon = { code -> viewModel.applyCouponCode(code) },
                            onClearCoupon = { viewModel.clearAppliedCoupon() },
                            onRequestRefund = { order, reason ->
                                viewModel.requestOrderRefund(order, profile.fullName, reason)
                            },
                            onPlayBillingCheckout = launchPlayCoursePurchase,
                            onRemoveFromCart = { viewModel.removeFromCart(it) },
                            onCheckout = { coursesToBuy, cpf, method, card ->
                                viewModel.checkoutCart(profile, coursesToBuy, cpf, method, card)
                            },
                            onPollOrder = { order -> viewModel.checkOrderPaymentStatus(order, allCourses) },
                            onOpenProfile = { navigateSingleTop(Routes.PROFILE) },
                            onExploreCourses = { navigateSingleTop(Routes.CATALOG) }
                        )
                    }

                    is FutureRoute.Subscriptions -> {
                        SubscriptionsScreen(
                            profile = profile,
                            plansState = plansState,
                            subscriptionState = subscriptionState,
                            checkoutFeedback = checkoutFeedback,
                            billingMode = activeBillingMode,
                            onPlayBillingSubscribe = launchPlayPlanPurchase,
                            onSubscribe = { plan, cpf, method, card ->
                                viewModel.subscribeToPlan(profile, plan, cpf, method, card)
                            },
                            onCancelSubscription = { viewModel.cancelSubscription() }
                        )
                    }

                    is FutureRoute.MyLearning -> {
                        MyLearningScreen(
                            enrollmentsState = enrollmentsState,
                            courses = allCourses,
                            lessonAttendanceList = lessonAttendanceList,
                            onOpenLesson = { cid, lid -> navigateSingleTop(Routes.lessonPlayer(cid, lid)) },
                            onOpenCourse = { cid -> navigateSingleTop(Routes.courseDetail(cid)) },
                            onOpenAssessments = { navigateSingleTop(Routes.ASSESSMENTS) },
                            onOpenCertificates = { navigateSingleTop(Routes.CERTIFICATES) },
                            onExploreCatalog = { navigateSingleTop(Routes.CATALOG) }
                        )
                    }

                    is FutureRoute.LessonPlayer -> {
                        val course = allCourses.firstOrNull { it.id == screen.courseId }
                        LessonPlayerScreen(
                            course = course,
                            lessonId = screen.lessonId,
                            lessonState = activeLessonState,
                            lessonProgressList = lessonProgressList,
                            lessonAttendanceList = lessonAttendanceList,
                            lessonQuestions = activeLessonQuestions,
                            onLoadLesson = { cId, lId -> viewModel.loadProtectedLesson(cId, lId) },
                            onToggleComplete = { courseObj, lId, done, allDone ->
                                viewModel.markLessonCompleted(courseObj, lId, done, allDone)
                            },
                            onAttendanceHeartbeat = { courseObj, lId, lTitle, delta ->
                                viewModel.recordAttendanceHeartbeat(courseObj, lId, lTitle, delta)
                            },
                            onSavePlaybackPosition = { courseObj, lId, posSec ->
                                viewModel.updateLessonPlaybackPosition(courseObj, lId, posSec)
                            },
                            onAskQuestion = { cId, lId, lTitle, question ->
                                viewModel.askLessonQuestion(cId, lId, lTitle, profile.fullName, question)
                            },
                            onPortraitVideoActive = { active -> isPortraitVideoPlayback = active },
                            onSelectLesson = { cId, lId -> navigateSingleTop(Routes.lessonPlayer(cId, lId)) },
                            onOpenAssessments = { navigateSingleTop(Routes.ASSESSMENTS) },
                            onBack = popBack
                        )
                    }

                    is FutureRoute.Assessments -> {
                        AssessmentsScreen(
                            courses = allCourses,
                            enrollments = allEnrollments,
                            attemptsState = attemptsState,
                            activeAssessmentsState = activeAssessmentState,
                            onLoadAssessments = { cid -> viewModel.loadAssessments(cid) },
                            onSubmitAssessment = { course, exam, answers, essay ->
                                viewModel.submitAssessment(course, exam, answers, essay)
                            }
                        )
                    }

                    is FutureRoute.Certificates -> {
                        CertificatesScreen(
                            certificatesState = certificatesState,
                            enrollments = allEnrollments,
                            courses = allCourses,
                            lessonAttendanceList = lessonAttendanceList,
                            validationResult = validationResult,
                            platformConfig = platformConfig,
                            onIssueEligible = { course -> viewModel.tryAutoIssueCertificate(course, notifyIfBlocked = true) },
                            onVerifyCode = { code -> viewModel.verifyCertificateCode(code) },
                            profile = profile,
                            onRequestConfirmCertificateName = { manualCertNameDialogOpen = true }
                        )
                    }

                    is FutureRoute.Notifications -> {
                        NotificationsScreen(
                            profile = profile,
                            notificationsState = notificationsState,
                            onMarkRead = { id -> viewModel.markNotificationRead(id) },
                            onUpdateNotificationPrefs = { updated ->
                                viewModel.saveProfile(updated, isNew = false)
                            },
                            onOpenRoute = { route -> navigateSingleTop(route) }
                        )
                    }

                    is FutureRoute.Support -> {
                        SupportScreen(
                            profile = profile,
                            ticketsState = ticketsState,
                            userReportsState = userReportsState,
                            activeMessages = activeTicketMessages,
                            onCreateTicket = { name, photoUrl, subj, cat, msg, attach, imgUrl ->
                                viewModel.createSupportTicket(name, photoUrl, subj, cat, msg, attach, imgUrl)
                            },
                            onOpenTicket = { tid, owner -> viewModel.openTicket(tid, owner) },
                            onSendMessage = { tid, owner, name, photoUrl, text, attach, imgUrl ->
                                viewModel.sendSupportMessage(tid, owner, name, photoUrl, false, text, attach, imgUrl)
                            },
                            onReportMessage = { msg, ticketId ->
                                reportDialogTarget = ReportDialogTarget(
                                    type = ReportType.MESSAGE,
                                    targetUserId = msg.senderId,
                                    targetUserName = if (msg.fromAdmin) "Equipe FUTURE" else msg.senderName,
                                    messageId = msg.id,
                                    ticketId = ticketId,
                                    messageExcerpt = msg.text.ifBlank { "[Imagem anexada]" }
                                )
                            },
                            onOpenReportGeneral = {
                                reportDialogTarget = ReportDialogTarget(type = ReportType.GENERAL)
                            },
                            initialTicketId = screen.ticketId
                        )
                    }

                    is FutureRoute.Profile -> {
                        ProfileScreen(
                            profile = profile,
                            isAdmin = isAdmin,
                            isGoogleOnlyAdminNotice = isGoogleOnlyAdminNotice,
                            platformConfig = platformConfig,
                            onRequestParentalConsentLink = { cb -> viewModel.requestParentalConsentLink(cb) },
                            onSaveProfile = { updated -> viewModel.saveProfile(updated, isNew = false) },
                            onOpenAdmin = { navigateSingleTop(Routes.ADMIN) },
                            onOpenReport = { reportDialogTarget = ReportDialogTarget(type = ReportType.GENERAL) },
                            onSignOut = onSignOut,
                            onDeleteAccount = {
                                val activity = context as? FragmentActivity
                                if (activity != null) {
                                    BiometricAuthHelper.authenticateForCriticalAction(
                                        activity = activity,
                                        title = "Confirmar Exclusão da Conta",
                                        subtitle = "Verificação necessária para apagar seus dados permanentemente",
                                        onAuthorized = {
                                            viewModel.deleteAccount { onPlatformFullReset() }
                                        },
                                        onDenied = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                } else {
                                    viewModel.deleteAccount { onPlatformFullReset() }
                                }
                            }
                        )
                    }

                    is FutureRoute.Admin -> {
                        if (!isAdmin) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Transparent).padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                NeonBorderCard {
                                    Text("Acesso restrito", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Apenas administradores verificados da FUTURE podem acessar esta área.", color = c.textSecondary)
                                    Spacer(Modifier.height(12.dp))
                                    FutureOutlinedButton(text = "Voltar ao Início", onClick = { navigateSingleTop(Routes.HOME) })
                                }
                            }
                        } else {
                            val adminFactory = remember(profile.userId, sessionEpoch) {
                                viewModelFactory {
                                    initializer {
                                        val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] ?: appContext
                                        AdminViewModel(
                                            adminRepo = AdminRepository(application),
                                            studentRepo = StudentRepository(application)
                                        )
                                    }
                                }
                            }
                            val adminVm: AdminViewModel = viewModel(key = "admin_${profile.userId}_$sessionEpoch", factory = adminFactory)
                            AdminPanelScreen(
                                adminViewModel = adminVm,
                                activeTicketMessages = activeTicketMessages,
                                onOpenTicketMessages = { tid, owner -> viewModel.openTicket(tid, owner) },
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onBack = popBack,
                                adminProfile = profile,
                                initialTab = screen.initialTab,
                                onPlatformFullReset = onPlatformFullReset
                            )
                        }
                    }
                }
            }
        }
    }

    // Reporting Dialog
    reportDialogTarget?.let { target ->
        FutureReportDialog(
            initialType = target.type,
            targetUserId = target.targetUserId,
            targetUserName = target.targetUserName,
            messageId = target.messageId,
            ticketId = target.ticketId,
            messageExcerpt = target.messageExcerpt,
            reporterId = profile.userId,
            reporterName = profile.fullName,
            onDismiss = { reportDialogTarget = null },
            onSubmitReport = { report ->
                viewModel.submitReport(
                    report = report,
                    onDone = { reportDialogTarget = null },
                    onError = { err -> scope.launch { snackbarHostState.showSnackbar(err) } }
                )
            }
        )
    }

    // Permanent 2-Step Certificate Name Registration (§16)
    val hasConfirmedPurchaseOrEnrollment = allEnrollments.any { it.status == "ACTIVE" } ||
        allOrders.any { it.status == OrderStatus.CONFIRMED.name } ||
        currentSubscription?.status == SubscriptionStatus.ACTIVE.name
    val mandatoryAfterPurchase = !profile.certificateNameConfirmed &&
        (hasConfirmedPurchaseOrEnrollment || forceCertificateNamePrompt)

    if (!profile.certificateNameConfirmed && (mandatoryAfterPurchase || manualCertNameDialogOpen)) {
        CertificateNameRegistrationDialog(
            initialFullName = profile.fullName,
            mandatory = mandatoryAfterPurchase,
            onDismiss = {
                manualCertNameDialogOpen = false
                viewModel.dismissForceCertificateNamePrompt()
            },
            onConfirmPermanentName = { finalName, onResult ->
                viewModel.lockCertificateFullName(
                    fullName = finalName,
                    onDone = {
                        manualCertNameDialogOpen = false
                        onResult(null)
                    },
                    onError = { err -> onResult(err) }
                )
            }
        )
    }
}

@Composable
private fun CertificateNameRegistrationDialog(
    initialFullName: String,
    mandatory: Boolean,
    onDismiss: () -> Unit,
    onConfirmPermanentName: (String, (String?) -> Unit) -> Unit
) {
    val c = MaterialTheme.futureColors
    var step by remember { mutableIntStateOf(1) }
    var candidateName by remember(initialFullName) { mutableStateOf(initialFullName) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cleanedPreview = candidateName.trim().replace(Regex("\\s+"), " ")

    AlertDialog(
        onDismissRequest = { if (!mandatory && !busy) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !mandatory && !busy,
            dismissOnClickOutside = false
        ),
        containerColor = c.surfaceElevated,
        titleContentColor = c.textPrimary,
        textContentColor = c.textSecondary,
        icon = {
            Icon(
                imageVector = if (step == 1) Icons.Outlined.WorkspacePremium else Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (step == 1) c.accentGlow else c.warning
            )
        },
        title = {
            Text(
                text = if (step == 1) {
                    "Cadastro Oficial para Certificados"
                } else {
                    "Confirmação Definitiva e Irreversível"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step == 1) {
                    Text(
                        text = "Informe exatamente como seu nome completo deve ser impresso nos seus certificados digitais FUTURE. Após confirmar, esta informação será bloqueada permanentemente e não poderá ser editada.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    OutlinedTextField(
                        value = candidateName,
                        onValueChange = {
                            candidateName = it
                            errorMsg = null
                        },
                        label = { Text("Nome completo oficial") },
                        singleLine = true,
                        enabled = !busy,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("cert_name_step1_input")
                    )
                } else {
                    Surface(
                        color = c.warning.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, c.warning),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "AVISO IMPORTANTE",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.warning,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Depois de confirmar, o nome abaixo ficará travado permanentemente para todos os certificados emitidos pela FUTURE:",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textPrimary
                            )
                        }
                    }
                    Surface(
                        color = c.surfaceDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, c.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = cleanedPreview,
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                errorMsg?.let { err ->
                    Text(err, color = c.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                FuturePrimaryButton(
                    text = "Revisar Nome",
                    enabled = !busy,
                    onClick = {
                        if (cleanedPreview.length < 4 || !cleanedPreview.contains(" ") || cleanedPreview.length > 120) {
                            errorMsg = "Digite nome e sobrenome válidos (entre 4 e 120 caracteres)."
                        } else {
                            errorMsg = null
                            step = 2
                        }
                    },
                    modifier = Modifier.testTag("cert_name_step1_next_button")
                )
            } else {
                FuturePrimaryButton(
                    text = if (busy) "Confirmando..." else "Confirmar Permanentemente",
                    enabled = !busy,
                    onClick = {
                        busy = true
                        errorMsg = null
                        onConfirmPermanentName(cleanedPreview) { err ->
                            busy = false
                            if (err != null) {
                                errorMsg = err
                            }
                        }
                    },
                    modifier = Modifier.testTag("cert_name_step2_confirm_button")
                )
            }
        },
        dismissButton = {
            if (step == 2) {
                TextButton(
                    enabled = !busy,
                    onClick = { step = 1 }
                ) {
                    Text("Corrigir Nome", color = c.textPrimary)
                }
            } else if (!mandatory) {
                TextButton(
                    enabled = !busy,
                    onClick = onDismiss
                ) {
                    Text("Depois", color = c.textSecondary)
                }
            }
        }
    )
}
