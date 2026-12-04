package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FutureCoverImage
import com.example.core.FutureImageViewerDialog
import com.example.core.UiState
import com.example.core.formatBrlFromCents
import com.example.core.formatTimestampPtBr
import com.example.core.safeEnumValueOf
import com.example.core.validateAndPrepareImage
import com.example.data.repository.AdminRepository
import com.example.domain.model.BillingCycle
import com.example.domain.model.BillingMode
import com.example.domain.model.Coupon
import com.example.domain.model.Course
import com.example.domain.model.CourseCategory
import com.example.domain.model.FeedPost
import com.example.domain.model.NotificationCategory
import com.example.domain.model.OrderStatus
import com.example.domain.model.PlatformConfig
import com.example.domain.model.RefundStatus
import com.example.domain.model.ReportStatus
import com.example.domain.model.ReportType
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.SupportMessage
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserProfile
import com.example.ui.navigation.Routes
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import com.example.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    adminViewModel: AdminViewModel,
    activeTicketMessages: List<SupportMessage>,
    onOpenTicketMessages: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    adminProfile: UserProfile? = null,
    initialTab: Int = 0,
    onPlatformFullReset: () -> Unit = {}
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allCoursesState by adminViewModel.allCourses.collectAsStateWithLifecycle()
    val allFeedPostsState by adminViewModel.allFeedPosts.collectAsStateWithLifecycle()
    val allPlansState by adminViewModel.allPlans.collectAsStateWithLifecycle()
    val allUsersState by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val allTicketsState by adminViewModel.allTickets.collectAsStateWithLifecycle()
    val allReportsState by adminViewModel.allReports.collectAsStateWithLifecycle()
    val systemErrorLogsState by adminViewModel.systemErrorLogs.collectAsStateWithLifecycle()
    val allOrders by adminViewModel.allOrders.collectAsStateWithLifecycle()
    val allSubscriptions by adminViewModel.allSubscriptions.collectAsStateWithLifecycle()
    val pendingEssays by adminViewModel.pendingEssays.collectAsStateWithLifecycle()
    val selectedCourseLessons by adminViewModel.selectedCourseLessons.collectAsStateWithLifecycle()
    val selectedCourseAssessments by adminViewModel.selectedCourseAssessments.collectAsStateWithLifecycle()
    val statusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
    val videoUploadProgress by adminViewModel.videoUploadProgress.collectAsStateWithLifecycle()
    val adminEmails by adminViewModel.adminEmails.collectAsStateWithLifecycle()
    val adminUids by adminViewModel.adminUids.collectAsStateWithLifecycle()
    val auditLogsList by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val couponsList by adminViewModel.coupons.collectAsStateWithLifecycle()
    val refundRequestsList by adminViewModel.refundRequests.collectAsStateWithLifecycle()
    val lessonQuestionsList by adminViewModel.lessonQuestions.collectAsStateWithLifecycle()
    val platformConfig by adminViewModel.platformConfig.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            onShowMessage(it)
            adminViewModel.clearMessage()
        }
    }

    val tabs = listOf(
        "Dashboard",
        "Cursos",
        "Vídeos",
        "Feed Home",
        "Planos",
        "Correções",
        "Financeiro",
        "Chamados",
        "Denúncias",
        "Comunicados",
        "Logs",
        "Dúvidas",
        "Config"
    )
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var coursePendingDelete by remember { mutableStateOf<Course?>(null) }

    var lessonsManagerCourse by remember { mutableStateOf<Course?>(null) }
    var assessmentsManagerCourse by remember { mutableStateOf<Course?>(null) }
    var videoDeployCourseId by remember { mutableStateOf<String?>(null) }
    var inspectingSupportImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    var editingFeedPost by remember { mutableStateOf<FeedPost?>(null) }
    var showFeedPostDialog by remember { mutableStateOf(false) }
    var postPendingDelete by remember { mutableStateOf<FeedPost?>(null) }

    var editingPlan by remember { mutableStateOf<SubscriptionPlan?>(null) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var planPendingDelete by remember { mutableStateOf<SubscriptionPlan?>(null) }

    var showResetConfirm by remember { mutableStateOf(false) }
    var showFullFirebaseResetConfirm by remember { mutableStateOf(false) }
    var fullResetConfirmInput by remember { mutableStateOf("") }
    var includeCurrentAdminProfileOnReset by remember { mutableStateOf(true) }
    var courseFilter by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }

    val coursesList = (allCoursesState as? UiState.Success)?.data.orEmpty()
    val feedPostsList = (allFeedPostsState as? UiState.Success)?.data.orEmpty()
    val plansList = (allPlansState as? UiState.Success)?.data.orEmpty()
    val usersList = (allUsersState as? UiState.Success)?.data.orEmpty()
    val ticketsList = (allTicketsState as? UiState.Success)?.data.orEmpty()
    val reportsList = (allReportsState as? UiState.Success)?.data.orEmpty()
    val errorLogsList = (systemErrorLogsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = c.textPrimary)
            }
            Text(
                text = "Painel Admin",
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        if (isBusy) {
            LinearProgressIndicator(
                color = c.accentGlow,
                trackColor = c.divider,
                modifier = Modifier.fillMaxWidth()
            )
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = c.textPrimary,
            edgePadding = 12.dp,
            divider = { HorizontalDivider(color = c.divider) }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == index) c.textPrimary else c.textSecondary,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_$index")
                )
            }
        }

        when (selectedTab) {
            // ---------------------------------------------------------
            // TAB 0: DASHBOARD
            // ---------------------------------------------------------
            0 -> {
                val confirmedOrders = allOrders.filter { it.status == OrderStatus.CONFIRMED.name }
                val totalRevenueCents = confirmedOrders.sumOf { it.totalCents }
                val activeSubsCount = allSubscriptions.count { it.status == SubscriptionStatus.ACTIVE.name }
                val pendingOrdersCount = allOrders.count { it.status == OrderStatus.PENDING.name }
                val openTicketsCount = ticketsList.count { it.status != TicketStatus.RESOLVED.name }
                val openReportsCount = reportsList.count { it.status != ReportStatus.RESOLVED.name }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                            ) {
                                AdminMetricCard("Receita Confirmada", formatBrlFromCents(totalRevenueCents), Modifier.weight(1f).fillMaxHeight())
                                AdminMetricCard("Clientes", usersList.size.toString(), Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                            ) {
                                AdminMetricCard("Cursos / Banners", "${coursesList.size} / ${feedPostsList.size}", Modifier.weight(1f).fillMaxHeight())
                                AdminMetricCard("Planos / Assinaturas", "${plansList.size} / $activeSubsCount", Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                            ) {
                                AdminMetricCard("Pedidos Pendentes", pendingOrdersCount.toString(), Modifier.weight(1f).fillMaxHeight())
                                AdminMetricCard("Chamados / Denúncias", "$openTicketsCount / $openReportsCount", Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        item {
                            NeonBorderCard(brightBorder = true) {
                                Text("Manutenção", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                FutureOutlinedButton(
                                    text = "Zerar Catálogo, Banners e Planos",
                                    onClick = { showResetConfirm = true },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_reset_catalog_button")
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        fullResetConfirmInput = ""
                                        includeCurrentAdminProfileOnReset = true
                                        showFullFirebaseResetConfirm = true
                                    },
                                    enabled = !isBusy,
                                    border = BorderStroke(1.dp, c.error.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_full_firebase_reset_button")
                                ) {
                                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Reset Completo do Firebase", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        item {
                            val extraAdmins = adminEmails.filterNot {
                                it.equals(AdminRepository.ROOT_ADMIN_EMAIL, ignoreCase = true)
                            }
                            NeonBorderCard {
                                Text(
                                    text = "Administradores",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = newAdminEmail,
                                    onValueChange = { newAdminEmail = it },
                                    label = { Text("E-mail do administrador") },
                                    placeholder = { Text("email@gmail.com", color = c.textSecondary) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_add_email_input")
                                )
                                Spacer(Modifier.height(8.dp))
                                FuturePrimaryButton(
                                    text = "Adicionar",
                                    enabled = newAdminEmail.isNotBlank() && !isBusy,
                                    onClick = {
                                        adminViewModel.grantAdminByEmail(newAdminEmail)
                                        newAdminEmail = ""
                                    },
                                    modifier = Modifier.testTag("admin_add_email_button")
                                )
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = c.divider)
                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AdminRepository.ROOT_ADMIN_EMAIL,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        Text("Conta raiz do sistema", color = c.textSecondary, fontSize = 11.sp)
                                    }
                                    FutureTagChip(label = "Principal", selected = true)
                                }

                                if (extraAdmins.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    extraAdmins.forEach { email ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(email, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                Text("Administrador autorizado", color = c.accentGlow, fontSize = 11.sp)
                                            }
                                            IconButton(
                                                onClick = { adminViewModel.revokeAdminByEmail(email) },
                                                modifier = Modifier.testTag("admin_remove_email_$email")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Remover administrador $email",
                                                    tint = c.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (usersList.isNotEmpty()) {
                            item {
                                Text("Clientes (${usersList.size})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            }
                            items(usersList.take(20), key = { it.userId }) { u ->
                                val isRootAdmin = u.email.equals(AdminRepository.ROOT_ADMIN_EMAIL, ignoreCase = true)
                                val isUserAdmin = isRootAdmin ||
                                    adminUids.contains(u.userId) ||
                                    adminEmails.any { it.equals(u.email.trim(), ignoreCase = true) }

                                NeonBorderCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatarThumbnail(
                                            photoUrl = u.photoUrl,
                                            displayName = u.fullName,
                                            size = 36.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(u.fullName, color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                                            Text(u.email, color = c.textSecondary, fontSize = 12.sp)
                                            Text(
                                                text = if (u.minorAccount) "Menor (${u.ageYears}a)" else "${u.ageYears} anos",
                                                color = c.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        if (isRootAdmin) {
                                            FutureTagChip(label = "Principal", selected = true)
                                        } else {
                                            FutureTagChip(
                                                label = if (isUserAdmin) "Admin" else "Tornar Admin",
                                                selected = isUserAdmin,
                                                onClick = { adminViewModel.toggleUserAdmin(u, !isUserAdmin) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("toggle_admin_${u.userId}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 1: CURSOS CRUD COMPLETO
            // ---------------------------------------------------------
            1 -> {
                val filteredCourses = coursesList.filter {
                    courseFilter.isBlank() ||
                        it.title.contains(courseFilter, ignoreCase = true) ||
                        it.subcategory.contains(courseFilter, ignoreCase = true)
                }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            FuturePrimaryButton(
                                text = "Novo Curso",
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    editingCourse = null
                                    showCourseDialog = true
                                },
                                modifier = Modifier.testTag("admin_new_course_button")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = courseFilter,
                                onValueChange = { courseFilter = it },
                                placeholder = { Text("Buscar curso...", color = c.textSecondary) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textPrimary) },
                                singleLine = true,
                                colors = futureTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (allCoursesState is UiState.Loading) {
                            item { CircularProgressIndicator(color = c.textPrimary) }
                        } else if (filteredCourses.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Text("Nenhum curso cadastrado.", color = c.textSecondary)
                                }
                            }
                        } else {
                            items(filteredCourses, key = { it.id }) { course ->
                                val hasPromo = course.promoPriceCents != null && course.promoPriceCents < course.priceCents
                                NeonBorderCard(brightBorder = course.published, contentPadding = PaddingValues(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FutureCoverImage(
                                            imageUrl = course.coverImageUrl,
                                            fallbackKey = course.coverKey,
                                            contentDescription = course.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(course.title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${safeEnumValueOf(course.category, CourseCategory.INFORMATICA).label} • ${course.subcategory}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = formatBrlFromCents(course.effectivePriceCents),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.accentGlow,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (hasPromo) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = formatBrlFromCents(course.priceCents),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = c.textSecondary,
                                                        textDecoration = TextDecoration.LineThrough
                                                    )
                                                }
                                            }
                                        }
                                        FutureTagChip(
                                            label = if (course.published) "Publicado" else "Oculto",
                                            selected = course.published
                                        )
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FutureOutlinedButton(
                                            text = "Editar",
                                            onClick = {
                                                editingCourse = course
                                                showCourseDialog = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FutureOutlinedButton(
                                            text = if (course.published) "Ocultar" else "Publicar",
                                            onClick = { adminViewModel.toggleCoursePublished(course) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            enabled = !isBusy,
                                            onClick = { adminViewModel.duplicateCourse(course) },
                                            modifier = Modifier.testTag("admin_duplicate_course_${course.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Duplicar curso",
                                                tint = c.accentGlow
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FutureOutlinedButton(
                                            text = "Aulas (${course.lessonCount})",
                                            onClick = {
                                                adminViewModel.selectCourseForContent(course.id)
                                                lessonsManagerCourse = course
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FutureOutlinedButton(
                                            text = "Provas",
                                            onClick = {
                                                adminViewModel.selectCourseForContent(course.id)
                                                assessmentsManagerCourse = course
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { coursePendingDelete = course }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir curso", tint = c.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 2: DEPLOY DE VÍDEOS DAS AULAS (EXCLUSIVO ADMIN • 1h+)
            // ---------------------------------------------------------
            2 -> {
                AdminVideoDeployTab(
                    coursesList = coursesList,
                    selectedCourseId = videoDeployCourseId,
                    onSelectCourse = { cid ->
                        videoDeployCourseId = cid
                        adminViewModel.selectCourseForContent(cid)
                    },
                    lessons = selectedCourseLessons,
                    isBusy = isBusy,
                    uploadProgress = videoUploadProgress,
                    onDeployVideoLesson = { cid, lesson, videoUri, pdfUri, onDone ->
                        adminViewModel.saveLessonWithDeviceMedia(context, cid, lesson, videoUri, pdfUri, onDone)
                    },
                    onDeleteVideoLesson = { cid, lid ->
                        adminViewModel.deleteLesson(cid, lid)
                    },
                    onShowMessage = onShowMessage,
                    onRequestCreateCourse = {
                        editingCourse = null
                        showCourseDialog = true
                    }
                )
            }

            // ---------------------------------------------------------
            // TAB 3: FEED HOME (BANNERS E NOVIDADES)
            // ---------------------------------------------------------
            3 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            FuturePrimaryButton(
                                text = "Novo Banner",
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    editingFeedPost = null
                                    showFeedPostDialog = true
                                },
                                modifier = Modifier.testTag("admin_new_feed_post_button")
                            )
                        }

                        if (allFeedPostsState is UiState.Loading) {
                            item { CircularProgressIndicator(color = c.textPrimary) }
                        } else if (feedPostsList.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Text("Nenhum banner publicado.", color = c.textSecondary)
                                }
                            }
                        } else {
                            items(feedPostsList, key = { it.id }) { post ->
                                NeonBorderCard(brightBorder = post.published, contentPadding = PaddingValues(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FutureCoverImage(
                                            imageUrl = post.imageUrl,
                                            fallbackKey = post.imageKey,
                                            contentDescription = post.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(post.title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                            Text(post.subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2)
                                            Text("Ordem: ${post.displayOrder} • ${post.likesCount} curtidas", style = MaterialTheme.typography.labelSmall, color = c.accentGlow)
                                        }
                                        FutureTagChip(label = if (post.published) "Ativo" else "Oculto", selected = post.published)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FutureOutlinedButton(
                                            text = "Editar",
                                            onClick = {
                                                editingFeedPost = post
                                                showFeedPostDialog = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { postPendingDelete = post }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir banner", tint = c.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 4: PLANOS DE ASSINATURA
            // ---------------------------------------------------------
            4 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            FuturePrimaryButton(
                                text = "Novo Plano",
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    editingPlan = null
                                    showPlanDialog = true
                                },
                                modifier = Modifier.testTag("admin_new_plan_button")
                            )
                        }

                        if (allPlansState is UiState.Loading) {
                            item { CircularProgressIndicator(color = c.textPrimary) }
                        } else if (plansList.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Text("Nenhum plano cadastrado.", color = c.textSecondary)
                                }
                            }
                        } else {
                            items(plansList, key = { it.id }) { plan ->
                                val cycleLabel = safeEnumValueOf(plan.billingCycle, BillingCycle.MONTHLY).label
                                NeonBorderCard(brightBorder = plan.active) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(plan.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                            Text("${formatBrlFromCents(plan.priceCents)} • $cycleLabel", style = MaterialTheme.typography.bodyMedium, color = c.accentGlow)
                                            Text(plan.description, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 2)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(label = if (plan.active) "Ativo" else "Inativo", selected = plan.active)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FutureOutlinedButton(
                                            text = "Editar",
                                            onClick = {
                                                editingPlan = plan
                                                showPlanDialog = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { planPendingDelete = plan }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir plano", tint = c.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 5: CORREÇÕES DISCURSIVAS
            // ---------------------------------------------------------
            5 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pendingEssays.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Text("Nenhuma correção pendente.", color = c.textSecondary)
                                }
                            }
                        } else {
                            items(pendingEssays, key = { it.id }) { attempt ->
                                var scoreInput by remember(attempt.id) { mutableStateOf(attempt.objectiveScore.toString()) }
                                var passedInput by remember(attempt.id) { mutableStateOf(attempt.objectiveScore >= 70L) }
                                var feedbackInput by remember(attempt.id) { mutableStateOf("") }

                                NeonBorderCard(brightBorder = true) {
                                    Text(attempt.assessmentTitle, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                    Text("Aluno ID: ${attempt.userId} • Nota objetiva: ${attempt.objectiveScore}%", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Resposta discursiva:", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                    Text(attempt.essayAnswer ?: "(Sem texto)", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)

                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = scoreInput,
                                        onValueChange = { scoreInput = it.filter { ch -> ch.isDigit() }.take(3) },
                                        label = { Text("Nota final (0 a 100)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = feedbackInput,
                                        onValueChange = { feedbackInput = it },
                                        label = { Text("Feedback para o aluno") },
                                        minLines = 2,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Aprovar aluno?", color = c.textPrimary)
                                        Switch(
                                            checked = passedInput,
                                            onCheckedChange = { passedInput = it },
                                            colors = SwitchDefaults.colors(checkedThumbColor = c.textOnPrimaryCta, checkedTrackColor = c.primaryCtaBg)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    FuturePrimaryButton(
                                        text = "Salvar Correção",
                                        onClick = {
                                            val finalScore = (scoreInput.toLongOrNull() ?: attempt.objectiveScore).coerceIn(0L, 100L)
                                            adminViewModel.gradeEssay(
                                                attempt = attempt,
                                                score = finalScore,
                                                passed = passedInput,
                                                feedback = feedbackInput.ifBlank {
                                                    if (passedInput) "Excelente resposta discursiva! Aprovado." else "Revise o conteúdo e tente novamente."
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 6: FINANCEIRO / PEDIDOS & ASSINATURAS
            // ---------------------------------------------------------
            6 -> {
                var newCouponCode by remember { mutableStateOf("") }
                var newCouponPercent by remember { mutableStateOf("10") }
                var newCouponBrl by remember { mutableStateOf("") }
                var newCouponMaxUses by remember { mutableStateOf("0") }
                var showCouponCreator by remember { mutableStateOf(false) }

                fun launchCsvExport(kind: String, subject: String) {
                    scope.launch {
                        adminViewModel.exportCsvFile(context, kind)
                            .onSuccess { uri ->
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, subject)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "Exportar relatório CSV"))
                            }
                            .onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Falha ao exportar CSV.")
                            }
                    }
                }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            NeonBorderCard(brightBorder = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, tint = c.accentGlow)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Exportar Relatórios (CSV)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FutureOutlinedButton(
                                        text = "Pedidos (${allOrders.size})",
                                        onClick = { launchCsvExport("ORDERS", "FUTURE - Relatório de Pedidos") }
                                    )
                                    FutureOutlinedButton(
                                        text = "Alunos (${usersList.size})",
                                        onClick = { launchCsvExport("USERS", "FUTURE - Relatório de Alunos") }
                                    )
                                    FutureOutlinedButton(
                                        text = "Certificados",
                                        onClick = { launchCsvExport("CERTIFICATES", "FUTURE - Relatório de Certificados") }
                                    )
                                }
                            }
                        }

                        if (refundRequestsList.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Solicitações de Reembolso (${refundRequestsList.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = c.textPrimary
                                )
                            }
                            items(refundRequestsList, key = { it.id }) { req ->
                                val st = safeEnumValueOf(req.status, RefundStatus.PENDING)
                                var notes by remember(req.id, req.adminNotes) {
                                    mutableStateOf(req.adminNotes.orEmpty())
                                }
                                NeonBorderCard(brightBorder = st == RefundStatus.PENDING) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.courseTitles.joinToString(", ").ifBlank { "Pedido ${req.orderId}" },
                                                color = c.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${req.userName.ifBlank { req.userId.take(10) }} • ${formatBrlFromCents(req.totalCents)}",
                                                color = c.accentGlow,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(
                                            label = st.label,
                                            selected = st == RefundStatus.PENDING,
                                            accentColor = when (st) {
                                                RefundStatus.PENDING -> c.warning
                                                RefundStatus.APPROVED -> c.success
                                                RefundStatus.REJECTED -> c.error
                                            }
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("Motivo: ${req.reason}", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                                    if (st == RefundStatus.PENDING) {
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = notes,
                                            onValueChange = { notes = it },
                                            label = { Text("Parecer / observação ao aluno (opcional)") },
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FutureOutlinedButton(
                                                text = "Recusar",
                                                enabled = !isBusy,
                                                onClick = { adminViewModel.processRefundDecision(req, false, notes) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            FuturePrimaryButton(
                                                text = "Aprovar Reembolso",
                                                showArrow = false,
                                                enabled = !isBusy,
                                                onClick = { adminViewModel.processRefundDecision(req, true, notes) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    } else if (!req.adminNotes.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("Parecer: ${req.adminNotes}", color = c.textSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = c.accentGlow)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Cupons (${couponsList.size})", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                                }
                                FutureTagChip(
                                    label = if (showCouponCreator) "Fechar" else "+ Novo Cupom",
                                    selected = showCouponCreator,
                                    onClick = { showCouponCreator = !showCouponCreator }
                                )
                            }
                        }

                        if (showCouponCreator) {
                            item {
                                NeonBorderCard(brightBorder = true) {
                                    OutlinedTextField(
                                        value = newCouponCode,
                                        onValueChange = { newCouponCode = it.uppercase().replace(" ", "").take(40) },
                                        label = { Text("Código do cupom (ex: FUTURE20) *") },
                                        singleLine = true,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_coupon_code_input")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newCouponPercent,
                                            onValueChange = { newCouponPercent = it.filter { ch -> ch.isDigit() }.take(2) },
                                            label = { Text("% Desconto") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = newCouponBrl,
                                            onValueChange = { newCouponBrl = it },
                                            label = { Text("ou R$ fixo") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = newCouponMaxUses,
                                            onValueChange = { newCouponMaxUses = it.filter { ch -> ch.isDigit() }.take(6) },
                                            label = { Text("Máx. usos") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    FuturePrimaryButton(
                                        text = "Salvar Cupom",
                                        enabled = newCouponCode.trim().length >= 2 && !isBusy,
                                        onClick = {
                                            val pct = (newCouponPercent.toLongOrNull() ?: 0L).coerceIn(0L, 95L)
                                            val fixedDouble = newCouponBrl.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
                                            val fixedCents = (fixedDouble * 100.0).roundToLong().coerceIn(0L, 1_000_000L)
                                            val maxUsesVal = (newCouponMaxUses.toLongOrNull() ?: 0L).coerceAtLeast(0L)
                                            adminViewModel.saveCoupon(
                                                Coupon(
                                                    code = newCouponCode,
                                                    discountPercent = pct,
                                                    discountCents = fixedCents,
                                                    maxUses = maxUsesVal,
                                                    active = true
                                                )
                                            )
                                            newCouponCode = ""
                                            newCouponBrl = ""
                                            showCouponCreator = false
                                        }
                                    )
                                }
                            }
                        }

                        items(couponsList, key = { it.id }) { coupon ->
                            NeonBorderCard(brightBorder = coupon.active) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(coupon.code, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                        val discountDesc = buildList {
                                            if (coupon.discountPercent > 0L) add("${coupon.discountPercent}%")
                                            if (coupon.discountCents > 0L) add(formatBrlFromCents(coupon.discountCents))
                                        }.joinToString(" ou ")
                                        val limitDesc = if (coupon.maxUses > 0L) "${coupon.usedCount}/${coupon.maxUses} usos" else "${coupon.usedCount} usos (ilimitado)"
                                        Text("$discountDesc • $limitDesc", color = c.textSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Switch(
                                        checked = coupon.active,
                                        onCheckedChange = { checked ->
                                            adminViewModel.saveCoupon(coupon.copy(active = checked))
                                        }
                                    )
                                    IconButton(onClick = { adminViewModel.deleteCoupon(coupon.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir cupom", tint = c.error)
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("Pedidos (${allOrders.size})", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                        }
                        if (allOrders.isEmpty()) {
                            item { Text("Nenhum pedido encontrado.", color = c.textSecondary) }
                        } else {
                            items(allOrders, key = { it.id }) { order ->
                                val statusEnum = safeEnumValueOf(order.status, OrderStatus.PENDING)
                                NeonBorderCard(brightBorder = statusEnum == OrderStatus.PENDING) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(order.courseTitles.joinToString(", "), style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                            Text("${formatBrlFromCents(order.totalCents)} • ${order.paymentMethod}", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                            Text(formatTimestampPtBr(order.createdAt), color = c.textSecondary, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(label = statusEnum.label, selected = statusEnum == OrderStatus.CONFIRMED)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    if (statusEnum == OrderStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FuturePrimaryButton(
                                                text = "Confirmar & Liberar",
                                                onClick = { adminViewModel.updateOrderStatus(order, OrderStatus.CONFIRMED, coursesList) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            FutureOutlinedButton(
                                                text = "Cancelar",
                                                onClick = { adminViewModel.updateOrderStatus(order, OrderStatus.CANCELLED, coursesList) }
                                            )
                                        }
                                    } else if (statusEnum == OrderStatus.CONFIRMED) {
                                        FutureOutlinedButton(
                                            text = "Registrar Reembolso",
                                            onClick = { adminViewModel.updateOrderStatus(order, OrderStatus.REFUNDED, coursesList) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Assinaturas (${allSubscriptions.size})", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                        }
                        items(allSubscriptions, key = { "${it.userId}_${it.id}" }) { sub ->
                            NeonBorderCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub.planName, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                        Text("${formatBrlFromCents(sub.priceCents)} (${sub.billingCycle}) • Aluno ${sub.userId.take(10)}", color = c.textSecondary, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    FutureTagChip(label = safeEnumValueOf(sub.status, SubscriptionStatus.PENDING).label, selected = sub.status == SubscriptionStatus.ACTIVE.name)
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 7: SUPORTE ADMIN (COM AVATAR, VERIFICAÇÃO & ZOOM DE IMAGEM)
            // ---------------------------------------------------------
            7 -> {
                var selectedTicket by remember { mutableStateOf<SupportTicket?>(null) }
                var replyText by remember { mutableStateOf("") }
                var replyImageUri by remember { mutableStateOf<String?>(null) }
                var replyImageLoading by remember { mutableStateOf(false) }

                val adminChatImagePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri: Uri? ->
                    if (uri != null) {
                        scope.launch {
                            replyImageLoading = true
                            validateAndPrepareImage(context, uri, maxDimensionPx = 880, allowAnimatedGif = true)
                                .onSuccess { result ->
                                    replyImageUri = result.dataUri
                                    onShowMessage("Imagem verificada com segurança (${result.format.name}).")
                                }
                                .onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: "Imagem inválida para envio.")
                                }
                            replyImageLoading = false
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedTicket != null) {
                            val ticket = selectedTicket!!
                            item {
                                NeonBorderCard(brightBorder = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            UserAvatarThumbnail(
                                                photoUrl = ticket.userPhotoUrl,
                                                displayName = ticket.userName,
                                                size = 36.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ticket.subject, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                                Text("${ticket.userName} • ${ticket.category}", color = c.textSecondary, fontSize = 12.sp)
                                            }
                                        }
                                        TextButton(onClick = { selectedTicket = null }) {
                                            Text("Fechar", color = c.textPrimary)
                                        }
                                    }
                                    HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 8.dp))
                                    activeTicketMessages.forEach { m ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                UserAvatarThumbnail(
                                                    photoUrl = m.senderPhotoUrl,
                                                    displayName = m.senderName,
                                                    size = 24.dp
                                                )
                                                Text(
                                                    text = "${if (m.fromAdmin) "Equipe" else m.senderName}: ${m.text}",
                                                    color = if (m.fromAdmin) c.success else c.textPrimary,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (!m.imageUrl.isNullOrBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(148.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(1.dp, c.borderSubtle, RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            inspectingSupportImage = m.imageUrl to (
                                                                m.attachmentName ?: "${if (m.fromAdmin) "Equipe FUTURE" else m.senderName} • ${ticket.subject}"
                                                            )
                                                        }
                                                        .testTag("admin_support_image_${m.id}")
                                                ) {
                                                    FutureCoverImage(
                                                        imageUrl = m.imageUrl,
                                                        fallbackKey = "img_feed_hardware",
                                                        contentDescription = "Ampliar imagem",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Surface(
                                                        color = Color.Black.copy(alpha = 0.72f),
                                                        shape = RoundedCornerShape(50),
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(6.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.ZoomIn,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                text = "Abrir",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color.White
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))

                                    if (!replyImageUri.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, c.success, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    replyImageUri?.let {
                                                        inspectingSupportImage = it to "Prévia da resposta • ${ticket.subject}"
                                                    }
                                                }
                                        ) {
                                            FutureCoverImage(
                                                imageUrl = replyImageUri,
                                                fallbackKey = "img_feed_hardware",
                                                contentDescription = "Prévia da imagem da resposta",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                    }

                                    OutlinedTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        label = { Text("Responder ao aluno") },
                                        minLines = 2,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FutureOutlinedButton(
                                            text = when {
                                                replyImageLoading -> "Verificando..."
                                                replyImageUri != null -> "Remover Imagem"
                                                else -> "Anexar Imagem"
                                            },
                                            enabled = !replyImageLoading,
                                            onClick = {
                                                if (replyImageUri != null) {
                                                    replyImageUri = null
                                                } else {
                                                    adminChatImagePicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FutureOutlinedButton(
                                            text = "Resolver",
                                            onClick = {
                                                adminViewModel.resolveTicket(ticket)
                                                selectedTicket = null
                                            }
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    FuturePrimaryButton(
                                        text = "Enviar Resposta",
                                        enabled = (replyText.isNotBlank() || !replyImageUri.isNullOrBlank()) && !replyImageLoading,
                                        onClick = {
                                            adminViewModel.replyTicket(
                                                ticket = ticket,
                                                replyText = replyText.trim().ifBlank { "Imagem enviada pela equipe." },
                                                senderPhotoUrl = adminProfile?.photoUrl,
                                                imageUrl = replyImageUri
                                            )
                                            replyText = ""
                                            replyImageUri = null
                                        }
                                    )
                                }
                            }
                        }

                        if (ticketsList.isEmpty()) {
                            item { Text("Nenhum chamado aberto.", color = c.textSecondary) }
                        } else {
                            items(ticketsList, key = { it.id }) { ticket ->
                                val st = safeEnumValueOf(ticket.status, TicketStatus.OPEN)
                                NeonBorderCard(
                                    onClick = {
                                        selectedTicket = ticket
                                        onOpenTicketMessages(ticket.id, ticket.userId)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatarThumbnail(
                                            photoUrl = ticket.userPhotoUrl,
                                            displayName = ticket.userName,
                                            size = 34.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ticket.subject, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                            Text("${ticket.userName} • ${ticket.lastMessage}", color = c.textSecondary, fontSize = 12.sp, maxLines = 2)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(label = st.label, selected = st != TicketStatus.RESOLVED)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 8: DENÚNCIAS (TRIAGEM & RESOLUÇÃO)
            // ---------------------------------------------------------
            8 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (allReportsState is UiState.Loading) {
                            item { CircularProgressIndicator(color = c.textPrimary) }
                        } else if (reportsList.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = c.accentGlow)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Nenhuma denúncia registrada.", color = c.textSecondary)
                                    }
                                }
                            }
                        } else {
                            items(reportsList, key = { it.id }) { report ->
                                val stEnum = safeEnumValueOf(report.status, ReportStatus.OPEN)
                                val typeEnum = safeEnumValueOf(report.targetType, ReportType.GENERAL)
                                var notesInput by remember(report.id, report.adminNotes) {
                                    mutableStateOf(report.adminNotes.orEmpty())
                                }

                                NeonBorderCard(brightBorder = stEnum == ReportStatus.OPEN) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = report.reason.ifBlank { typeEnum.label },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${typeEnum.label} • Denunciado por ${report.reporterName.ifBlank { report.reporterId.take(8) }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(
                                            label = stEnum.label,
                                            selected = stEnum != ReportStatus.RESOLVED,
                                            accentColor = when (stEnum) {
                                                ReportStatus.OPEN -> c.error
                                                ReportStatus.REVIEWING -> c.warning
                                                ReportStatus.RESOLVED -> c.success
                                            }
                                        )
                                    }
                                    if (!report.targetUserName.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Alvo: ${report.targetUserName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.warning
                                        )
                                    }
                                    if (!report.messageExcerpt.isNullOrBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Surface(
                                            color = c.surfaceDark,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, c.divider),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "\"${report.messageExcerpt}\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.textSecondary,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                    if (report.details.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = report.details,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.textPrimary
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = formatTimestampPtBr(report.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textMuted
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = notesInput,
                                        onValueChange = { notesInput = it },
                                        label = { Text("Resposta / parecer para o denunciante") },
                                        placeholder = { Text("Escreva o retorno que será enviado ao aluno...", color = c.textMuted) },
                                        minLines = 2,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Ao tocar em Em Análise ou Resolver, o retorno acima é salvo e enviado como notificação ao denunciante.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FutureOutlinedButton(
                                            text = "Em Análise",
                                            onClick = {
                                                adminViewModel.updateReportStatus(
                                                    report.id,
                                                    ReportStatus.REVIEWING,
                                                    notesInput
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FuturePrimaryButton(
                                            text = "Resolver",
                                            showArrow = false,
                                            onClick = {
                                                adminViewModel.updateReportStatus(
                                                    report.id,
                                                    ReportStatus.RESOLVED,
                                                    notesInput
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 9: COMUNICADOS GLOBAIS & NOTIFICAÇÕES
            // ---------------------------------------------------------
            9 -> {
                var announcementTitle by remember { mutableStateOf("") }
                var announcementBody by remember { mutableStateOf("") }
                var selectedCategory by remember { mutableStateOf(NotificationCategory.ADMIN) }
                var selectedRoute by remember { mutableStateOf(Routes.NOTIFICATIONS) }

                val destinationOptions = listOf(
                    Routes.NOTIFICATIONS to "Central",
                    Routes.HOME to "Início",
                    Routes.CATALOG to "Catálogo",
                    Routes.SUBSCRIPTIONS to "Planos VIP",
                    Routes.MY_LEARNING to "Estudos",
                    Routes.SUPPORT to "Chamados"
                )

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            NeonBorderCard(brightBorder = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Campaign, contentDescription = null, tint = c.accentGlow)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Enviar Comunicado",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = announcementTitle,
                                    onValueChange = { announcementTitle = it },
                                    label = { Text("Título *") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = announcementBody,
                                    onValueChange = { announcementBody = it },
                                    label = { Text("Mensagem *") },
                                    minLines = 3,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("Categoria", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(
                                        listOf(
                                            NotificationCategory.ADMIN,
                                            NotificationCategory.LESSON,
                                            NotificationCategory.ASSESSMENT,
                                            NotificationCategory.SUBSCRIPTION
                                        )
                                    ) { cat ->
                                        FutureTagChip(
                                            label = cat.label,
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("Destino", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    destinationOptions.forEach { (route, label) ->
                                        FutureTagChip(
                                            label = label,
                                            selected = selectedRoute == route,
                                            onClick = { selectedRoute = route }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                FuturePrimaryButton(
                                    text = "Enviar",
                                    enabled = announcementTitle.trim().length >= 3 && announcementBody.trim().length >= 5 && !isBusy,
                                    onClick = {
                                        adminViewModel.sendPlatformAnnouncement(
                                            title = announcementTitle,
                                            body = announcementBody,
                                            category = selectedCategory,
                                            targetRoute = selectedRoute
                                        )
                                        announcementTitle = ""
                                        announcementBody = ""
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 10: LOGS DO SISTEMA & AUDITORIA ADMIN
            // ---------------------------------------------------------
            10 -> {
                var showAuditTab by remember { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FutureTagChip(
                                    label = "Erros (${errorLogsList.size})",
                                    selected = !showAuditTab,
                                    onClick = { showAuditTab = false }
                                )
                                FutureTagChip(
                                    label = "Auditoria Admin (${auditLogsList.size})",
                                    selected = showAuditTab,
                                    onClick = { showAuditTab = true }
                                )
                            }
                        }

                        if (!showAuditTab) {
                            if (systemErrorLogsState is UiState.Loading) {
                                item { CircularProgressIndicator(color = c.textPrimary) }
                            } else if (errorLogsList.isEmpty()) {
                                item {
                                    NeonBorderCard {
                                        Text("Nenhum erro registrado.", color = c.textSecondary)
                                    }
                                }
                            } else {
                                items(errorLogsList, key = { it.id }) { log ->
                                    NeonBorderCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FutureTagChip(label = log.category, selected = true, accentColor = c.warning)
                                            Text(
                                                text = formatTimestampPtBr(log.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = log.component.ifBlank { "Sistema" },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = log.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textPrimary
                                        )
                                        if (!log.metadata.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = log.metadata,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (auditLogsList.isEmpty()) {
                                item {
                                    NeonBorderCard {
                                        Text("Nenhuma ação administrativa registrada ainda.", color = c.textSecondary)
                                    }
                                }
                            } else {
                                items(auditLogsList, key = { it.id }) { entry ->
                                    NeonBorderCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FutureTagChip(label = entry.action, selected = true, accentColor = c.accentGlow)
                                            Text(
                                                text = formatTimestampPtBr(entry.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "${entry.adminEmail} • Alvo: ${entry.targetId}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (entry.details.isNotBlank()) {
                                            Text(
                                                text = entry.details,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 11: DÚVIDAS NAS AULAS (Q&A)
            // ---------------------------------------------------------
            11 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (lessonQuestionsList.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.QuestionAnswer, contentDescription = null, tint = c.accentGlow)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Nenhuma dúvida enviada pelos alunos até agora.", color = c.textSecondary)
                                    }
                                }
                            }
                        } else {
                            items(lessonQuestionsList, key = { "${it.courseId}_${it.id}" }) { q ->
                                var answerDraft by remember(q.id, q.answerText) {
                                    mutableStateOf(q.answerText.orEmpty())
                                }
                                NeonBorderCard(brightBorder = !q.resolved) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = q.lessonTitle.ifBlank { "Aula ${q.lessonId}" },
                                                color = c.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${q.authorName} • ${formatTimestampPtBr(q.createdAt)}",
                                                color = c.textSecondary,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(
                                            label = if (q.resolved) "Respondida" else "Pendente",
                                            selected = !q.resolved,
                                            accentColor = if (q.resolved) c.success else c.warning
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(q.questionText, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                    if (!q.answerText.isNullOrBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Resposta atual (${q.answeredBy ?: "Equipe FUTURE"}): ${q.answerText}",
                                            color = c.success,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = answerDraft,
                                        onValueChange = { answerDraft = it },
                                        label = { Text(if (q.resolved) "Atualizar resposta" else "Escrever resposta") },
                                        minLines = 2,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FuturePrimaryButton(
                                            text = if (q.resolved) "Atualizar Resposta" else "Responder & Notificar",
                                            showArrow = false,
                                            enabled = answerDraft.trim().length >= 2 && !isBusy,
                                            onClick = {
                                                adminViewModel.answerLessonQuestion(
                                                    question = q,
                                                    answerText = answerDraft,
                                                    responderName = adminProfile?.fullName ?: "Equipe FUTURE"
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { adminViewModel.deleteLessonQuestion(q.courseId, q.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover dúvida", tint = c.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------
            // TAB 12: CONFIGURAÇÕES INSTITUCIONAIS & COBRANÇA
            // ---------------------------------------------------------
            12 -> {
                var selectedMode by remember(platformConfig) { mutableStateOf(platformConfig.parsedBillingMode) }
                var instName by remember(platformConfig) { mutableStateOf(platformConfig.institutionName) }
                var instCnpj by remember(platformConfig) { mutableStateOf(platformConfig.institutionCnpj.orEmpty()) }
                var webUrl by remember(platformConfig) { mutableStateOf(platformConfig.publicWebUrl) }
                var supportMail by remember(platformConfig) { mutableStateOf(platformConfig.supportEmail) }
                var dpoMail by remember(platformConfig) { mutableStateOf(platformConfig.dpoEmail) }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            NeonBorderCard(brightBorder = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Settings, contentDescription = null, tint = c.accentGlow)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Modo de Cobrança & Play Store",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BillingMode.entries.forEach { mode ->
                                        FutureTagChip(
                                            label = mode.label,
                                            selected = selectedMode == mode,
                                            onClick = { selectedMode = mode }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = selectedMode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }

                        item {
                            NeonBorderCard {
                                Text(
                                    text = "Dados Institucionais (Certificados & LGPD)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = instName,
                                    onValueChange = { instName = it.take(160) },
                                    label = { Text("Razão Social / Nome da Instituição *") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = instCnpj,
                                    onValueChange = { instCnpj = it.take(32) },
                                    label = { Text("CNPJ (exibido no certificado)") },
                                    placeholder = { Text("00.000.000/0001-00", color = c.textMuted) },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = webUrl,
                                    onValueChange = { webUrl = it.take(300) },
                                    label = { Text("URL pública (Hosting / Validação QR)") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = supportMail,
                                    onValueChange = { supportMail = it.take(160) },
                                    label = { Text("E-mail de suporte") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = dpoMail,
                                    onValueChange = { dpoMail = it.take(160) },
                                    label = { Text("E-mail do Encarregado LGPD (DPO)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                FuturePrimaryButton(
                                    text = "Salvar Configurações",
                                    enabled = instName.trim().length >= 2 && !isBusy,
                                    onClick = {
                                        adminViewModel.savePlatformConfig(
                                            PlatformConfig(
                                                billingMode = selectedMode.name,
                                                institutionName = instName.trim(),
                                                institutionCnpj = instCnpj.trim().takeIf { it.isNotBlank() },
                                                publicWebUrl = webUrl.trim(),
                                                supportEmail = supportMail.trim(),
                                                dpoEmail = dpoMail.trim()
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("admin_save_platform_config_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- MODALS & CONFIRMATION DIALOGS ---

    if (showCourseDialog) {
        val currentTarget = editingCourse
        CourseEditorDialog(
            initial = currentTarget,
            onDismiss = { showCourseDialog = false },
            onSave = { course ->
                adminViewModel.saveCourse(course)
                showCourseDialog = false
            },
            onOpenLessons = currentTarget?.let { cItem ->
                {
                    showCourseDialog = false
                    adminViewModel.selectCourseForContent(cItem.id)
                    lessonsManagerCourse = cItem
                }
            },
            onOpenAssessments = currentTarget?.let { cItem ->
                {
                    showCourseDialog = false
                    adminViewModel.selectCourseForContent(cItem.id)
                    assessmentsManagerCourse = cItem
                }
            }
        )
    }

    lessonsManagerCourse?.let { targetCourse ->
        val latestCourse = coursesList.firstOrNull { it.id == targetCourse.id } ?: targetCourse
        CourseLessonsManagerDialog(
            course = latestCourse,
            lessons = selectedCourseLessons,
            isBusy = isBusy,
            uploadProgress = videoUploadProgress,
            onSaveLesson = { lesson, videoUri, pdfUri, onDone ->
                adminViewModel.saveLessonWithDeviceMedia(context, targetCourse.id, lesson, videoUri, pdfUri, onDone)
            },
            onMoveLesson = { index, delta ->
                adminViewModel.moveLesson(targetCourse.id, selectedCourseLessons, index, delta)
            },
            onDeleteLesson = { lessonId -> adminViewModel.deleteLesson(targetCourse.id, lessonId) },
            onDismiss = {
                lessonsManagerCourse = null
                adminViewModel.selectCourseForContent(null)
            }
        )
    }

    assessmentsManagerCourse?.let { targetCourse ->
        val latestCourse = coursesList.firstOrNull { it.id == targetCourse.id } ?: targetCourse
        CourseAssessmentsManagerDialog(
            course = latestCourse,
            assessments = selectedCourseAssessments,
            onSaveAssessment = { exam -> adminViewModel.saveAssessment(targetCourse.id, exam) },
            onDeleteAssessment = { examId -> adminViewModel.deleteAssessment(targetCourse.id, examId) },
            onDismiss = {
                assessmentsManagerCourse = null
                adminViewModel.selectCourseForContent(null)
            }
        )
    }

    if (showFeedPostDialog) {
        FeedPostEditorDialog(
            initial = editingFeedPost,
            courses = coursesList,
            onDismiss = { showFeedPostDialog = false },
            onSave = { post ->
                adminViewModel.saveFeedPost(post)
                showFeedPostDialog = false
            }
        )
    }

    if (showPlanDialog) {
        SubscriptionPlanEditorDialog(
            initial = editingPlan,
            onDismiss = { showPlanDialog = false },
            onSave = { plan ->
                adminViewModel.saveSubscriptionPlan(plan)
                showPlanDialog = false
            }
        )
    }

    coursePendingDelete?.let { courseItem ->
        AdminConfirmDeleteDialog(
            title = "Excluir Curso?",
            message = "Deseja excluir '${courseItem.title}' e todas as suas aulas e provas? Essa ação não pode ser desfeita.",
            onConfirm = {
                adminViewModel.deleteCourse(courseItem.id)
                coursePendingDelete = null
            },
            onDismiss = { coursePendingDelete = null }
        )
    }

    postPendingDelete?.let { postItem ->
        AdminConfirmDeleteDialog(
            title = "Excluir Banner?",
            message = "Deseja excluir o banner '${postItem.title}' do Feed da Home?",
            onConfirm = {
                adminViewModel.deleteFeedPost(postItem.id)
                postPendingDelete = null
            },
            onDismiss = { postPendingDelete = null }
        )
    }

    planPendingDelete?.let { planItem ->
        AdminConfirmDeleteDialog(
            title = "Excluir Plano?",
            message = "Deseja excluir o plano '${planItem.name}'?",
            onConfirm = {
                adminViewModel.deleteSubscriptionPlan(planItem.id)
                planPendingDelete = null
            },
            onDismiss = { planPendingDelete = null }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = c.surfaceElevated,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = c.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Zerar Aplicativo?")
                }
            },
            text = {
                Text(
                    "Esta ação apagará todos os cursos, aulas, provas, banners do Feed e planos de assinatura cadastrados até agora, deixando a vitrine 100% zerada para você inserir os seus dados reais."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        adminViewModel.resetAllCatalogToBlank()
                    },
                    modifier = Modifier.testTag("admin_reset_confirm_button")
                ) {
                    Text("Zerar Agora", color = c.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancelar", color = c.textPrimary)
                }
            }
        )
    }

    if (showFullFirebaseResetConfirm) {
        val canConfirmFullReset = fullResetConfirmInput.trim().equals("RESETAR", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { showFullFirebaseResetConfirm = false },
            containerColor = c.surfaceElevated,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = c.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Completo do Firebase?", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Esta ação irreversível apagará TODOS os dados do Firestore: contas de usuários, administradores delegados, matrículas, pedidos, assinaturas, frequência, certificados, chamados, denúncias, logs, cursos, aulas, provas, feed e planos, limpará o cache local e encerrará sua sessão.\n\nContas do provedor Google em Authentication -> Users podem ser removidas diretamente no Firebase Console.",
                        color = c.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeCurrentAdminProfileOnReset = !includeCurrentAdminProfileOnReset }
                    ) {
                        Checkbox(
                            checked = includeCurrentAdminProfileOnReset,
                            onCheckedChange = { includeCurrentAdminProfileOnReset = it },
                            colors = CheckboxDefaults.colors(checkedColor = c.error, checkmarkColor = Color.White)
                        )
                        Text(
                            text = "Apagar também meu perfil atual e reiniciar o aplicativo do zero",
                            color = c.textPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        value = fullResetConfirmInput,
                        onValueChange = { fullResetConfirmInput = it },
                        label = { Text("Digite RESETAR para confirmar") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_full_reset_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFullFirebaseResetConfirm = false
                        adminViewModel.resetAllFirebaseData(includeCurrentAdminProfileOnReset) {
                            onPlatformFullReset()
                        }
                    },
                    enabled = canConfirmFullReset && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_full_reset_confirm_button")
                ) {
                    Text("Zerar Tudo Agora", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullFirebaseResetConfirm = false }) {
                    Text("Cancelar", color = c.textPrimary)
                }
            }
        )
    }

    inspectingSupportImage?.let { (url, label) ->
        FutureImageViewerDialog(
            imageUrl = url,
            title = label,
            subtitle = "Use os dedos ou os botões para ampliar e analisar detalhes",
            onDismiss = { inspectingSupportImage = null }
        )
    }
}

@Composable
private fun AdminMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    NeonBorderCard(
        modifier = modifier.heightIn(min = 68.dp),
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AdminConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.futureColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceElevated,
        titleContentColor = c.textPrimary,
        textContentColor = c.textSecondary,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Excluir", color = c.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = c.textPrimary)
            }
        }
    )
}

