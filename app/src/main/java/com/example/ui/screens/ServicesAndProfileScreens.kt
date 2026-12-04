package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.FutureCoverImage
import com.example.core.FutureImageViewerDialog
import com.example.core.NotificationHelper
import com.example.core.UiState
import com.example.core.computeAgeYears
import com.example.core.formatTimestampPtBr
import com.example.core.normalizeBirthDateIso
import com.example.core.safeEnumValueOf
import com.example.core.validateAndPrepareImage
import com.example.domain.model.AppNotification
import com.example.domain.model.NotificationCategory
import com.example.domain.model.ReportStatus
import com.example.domain.model.ReportType
import com.example.domain.model.SupportMessage
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserProfile
import com.example.domain.model.UserReport
import com.example.ui.theme.FutureBrandFLogo
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import kotlinx.coroutines.launch

@Composable
fun UserAvatarThumbnail(
    photoUrl: String?,
    displayName: String,
    size: Dp = 36.dp
) {
    val c = MaterialTheme.futureColors
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
    if (!photoUrl.isNullOrBlank()) {
        FutureCoverImage(
            imageUrl = photoUrl,
            fallbackKey = "img_feed_hardware",
            contentDescription = "Foto de $displayName",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, c.borderSubtle, CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(c.surfaceHighlight)
                .border(1.dp, c.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = c.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}

// =========================================================================
// 12. NOTIFICATIONS SCREEN
// =========================================================================

@Composable
fun NotificationsScreen(
    profile: UserProfile?,
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
    onUpdateNotificationPrefs: (UserProfile) -> Unit,
    onOpenRoute: (String) -> Unit = {}
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    var permissionGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Notificações",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionGranted) {
                item {
                    NeonBorderCard(brightBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = "Ativar notificações",
                                tint = c.textPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ativar alertas no dispositivo",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = "Receba avisos de mensagens, atividades, aulas e emissão de certificados.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FuturePrimaryButton(
                            text = "Permitir Notificações",
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.testTag("request_notification_permission_button")
                        )
                    }
                }
            }

            if (profile != null) {
                item {
                    NeonBorderCard {
                        Text(
                            text = "Preferências de Notificação",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Alertas de Estudo e Mensagens", color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("Mensagens de suporte, matrículas, provas e certificados", color = c.textSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = profile.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateNotificationPrefs(profile.copy(notificationsEnabled = enabled))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = c.textOnPrimaryCta,
                                    checkedTrackColor = c.primaryCtaBg
                                ),
                                modifier = Modifier.testTag("notif_studies_switch")
                            )
                        }
                        HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Novidades e Comunicados", color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("Lançamentos, atualizações e novidades da FUTURE", color = c.textSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = profile.promoNotificationsEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateNotificationPrefs(profile.copy(promoNotificationsEnabled = enabled))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = c.textOnPrimaryCta,
                                    checkedTrackColor = c.primaryCtaBg
                                ),
                                modifier = Modifier.testTag("notif_promos_switch")
                            )
                        }
                    }
                }
            }

            when (notificationsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = c.textPrimary)
                        }
                    }
                }
                is UiState.Error -> {
                    item { Text(notificationsState.message, color = c.error) }
                }
                is UiState.Success -> {
                    if (notificationsState.data.isEmpty()) {
                        item {
                            NeonBorderCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = c.textSecondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Nenhuma notificação recebida até o momento.", color = c.textSecondary)
                                }
                            }
                        }
                    } else {
                        val unreadList = notificationsState.data.filter { !it.read }
                        val readList = notificationsState.data.filter { it.read }

                        if (unreadList.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Novas (${unreadList.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.accentGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(unreadList, key = { "unread_${it.id}" }) { notif ->
                                NotificationBalloonItem(
                                    notif = notif,
                                    onOpen = {
                                        onMarkRead(notif.id)
                                        onOpenRoute(NotificationHelper.resolveTargetRoute(notif))
                                    },
                                    onMarkRead = { onMarkRead(notif.id) }
                                )
                            }
                        }

                        if (readList.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (unreadList.isNotEmpty()) "Anteriores (${readList.size})" else "Recebidas (${readList.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = if (unreadList.isNotEmpty()) 4.dp else 0.dp)
                                )
                            }
                            items(readList, key = { "read_${it.id}" }) { notif ->
                                NotificationBalloonItem(
                                    notif = notif,
                                    onOpen = {
                                        onOpenRoute(NotificationHelper.resolveTargetRoute(notif))
                                    },
                                    onMarkRead = { }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationBalloonItem(
    notif: AppNotification,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val cat = safeEnumValueOf(notif.category, NotificationCategory.ADMIN)
    val accent = when (cat) {
        NotificationCategory.SUPPORT -> c.accentGlow
        NotificationCategory.ASSESSMENT -> c.warning
        NotificationCategory.CERTIFICATE -> c.success
        NotificationCategory.PURCHASE, NotificationCategory.SUBSCRIPTION -> c.success
        NotificationCategory.ENROLLMENT, NotificationCategory.LESSON -> c.accentGlow
        NotificationCategory.ADMIN -> c.textPrimary
    }
    val icon = when (cat) {
        NotificationCategory.SUPPORT -> Icons.Outlined.SupportAgent
        NotificationCategory.ASSESSMENT -> Icons.Outlined.AssignmentTurnedIn
        NotificationCategory.CERTIFICATE -> Icons.Outlined.WorkspacePremium
        NotificationCategory.PURCHASE -> Icons.Outlined.Payment
        NotificationCategory.SUBSCRIPTION -> Icons.Outlined.Subscriptions
        NotificationCategory.ENROLLMENT -> Icons.Outlined.School
        NotificationCategory.LESSON -> Icons.Outlined.PlayCircle
        NotificationCategory.ADMIN -> Icons.Outlined.Campaign
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left sender/category avatar badge
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(38.dp)
                .clip(CircleShape)
                .background(if (!notif.read) accent.copy(alpha = 0.16f) else c.surfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (!notif.read) accent.copy(alpha = 0.65f) else c.borderSubtle,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = cat.label,
                tint = if (!notif.read) accent else c.textSecondary,
                modifier = Modifier.size(19.dp)
            )
        }

        // Liquid Glass speech-balloon surface
        val balloonShape = RoundedCornerShape(
            topStart = 6.dp,
            topEnd = 18.dp,
            bottomEnd = 18.dp,
            bottomStart = 18.dp
        )
        val glassBg = if (!notif.read) {
            Brush.verticalGradient(listOf(c.glassElevatedTop, c.glassElevatedBottom))
        } else {
            Brush.verticalGradient(listOf(c.glassTop, c.glassBottom))
        }
        val sheenBrush = Brush.linearGradient(
            colors = listOf(
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.14f else 0.45f),
                Color.Transparent,
                accent.copy(alpha = if (!notif.read) 0.08f else 0.03f)
            )
        )

        Surface(
            color = Color.Transparent,
            shape = balloonShape,
            border = BorderStroke(
                width = if (!notif.read) 1.2.dp else 1.dp,
                color = if (!notif.read) accent.copy(alpha = 0.65f) else c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.42f else 0.85f)
            ),
            modifier = Modifier
                .weight(1f)
                .clip(balloonShape)
                .background(brush = glassBg, shape = balloonShape)
                .drawBehind { drawRect(brush = sheenBrush) }
                .clickable(onClick = onOpen)
                .testTag("notification_balloon_${notif.id}")
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    c.glassBorderHighlight.copy(alpha = if (!notif.read) 0.72f else 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            FutureBrandFLogo(size = 18.dp, framed = true)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "FUTURE",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textPrimary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            if (!notif.read) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Surface(
                                color = accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!notif.read) accent else c.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatTimestampPtBr(notif.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        fontWeight = if (notif.read) FontWeight.SemiBold else FontWeight.Bold
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = notif.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = c.divider.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!notif.read) {
                            TextButton(
                                onClick = onMarkRead,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DoneAll,
                                    contentDescription = null,
                                    tint = c.textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Marcar como lida",
                                    color = c.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        TextButton(
                            onClick = onOpen,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "Responder",
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 13. SUPPORT & CHAT SCREEN
// =========================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SupportScreen(
    profile: UserProfile?,
    ticketsState: UiState<List<SupportTicket>>,
    userReportsState: UiState<List<UserReport>> = UiState.Success(emptyList()),
    activeMessages: List<SupportMessage>,
    onCreateTicket: (userName: String, userPhotoUrl: String?, subject: String, category: String, message: String, attachmentName: String?, imageUrl: String?) -> Unit,
    onOpenTicket: (String, String) -> Unit,
    onSendMessage: (ticketId: String, ticketOwnerId: String, senderName: String, senderPhotoUrl: String?, text: String, attachmentName: String?, imageUrl: String?) -> Unit,
    onReportMessage: (SupportMessage, String) -> Unit = { _, _ -> },
    onOpenReportGeneral: () -> Unit = {},
    initialTicketId: String? = null
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSection by remember { mutableStateOf("TODOS") }

    val categories = listOf("Geral", "Cursos", "Pagamentos", "Certificados", "Suporte Técnico")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var attachedFileName by remember { mutableStateOf<String?>(null) }
    var ticketImageDataUri by remember { mutableStateOf<String?>(null) }
    var imageValidationError by remember { mutableStateOf<String?>(null) }
    var validatingImage by remember { mutableStateOf(false) }

    var activeTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var chatReply by remember { mutableStateOf("") }
    var chatAttachment by remember { mutableStateOf<String?>(null) }
    var chatImageDataUri by remember { mutableStateOf<String?>(null) }
    var inspectingImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Zero-permission Android Photo Picker with magic-byte verification
    val newTicketPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveUriFileName(context, uri)
            scope.launch {
                validatingImage = true
                imageValidationError = null
                val res = validateAndPrepareImage(context, uri, maxDimensionPx = 900, maxChars = 340_000, allowAnimatedGif = true)
                validatingImage = false
                res.onSuccess { validated ->
                    attachedFileName = fileName
                    ticketImageDataUri = validated.dataUri
                }.onFailure { err ->
                    attachedFileName = null
                    ticketImageDataUri = null
                    imageValidationError = err.localizedMessage ?: "Imagem rejeitada na verificação automática."
                }
            }
        }
    }

    val chatPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveUriFileName(context, uri)
            scope.launch {
                validatingImage = true
                imageValidationError = null
                val res = validateAndPrepareImage(context, uri, maxDimensionPx = 900, maxChars = 340_000, allowAnimatedGif = true)
                validatingImage = false
                res.onSuccess { validated ->
                    chatAttachment = fileName
                    chatImageDataUri = validated.dataUri
                }.onFailure { err ->
                    chatAttachment = null
                    chatImageDataUri = null
                    imageValidationError = err.localizedMessage ?: "Imagem rejeitada na verificação automática."
                }
            }
        }
    }

    val faqs = listOf(
        "Como o boleto ou PIX libera meu curso?" to "Após a compensação no gateway Asaas, toque em 'Verificar Pagamento' no Carrinho e Pedidos para liberar sua matrícula na hora.",
        "Como funciona o certificado digital?" to "Conclua 100% das aulas com frequência registrada e atinja a nota mínima na avaliação final com seu nome confirmado.",
        "Menores de 18 anos podem estudar?" to "Sim! A FUTURE atende alunos a partir de 6 anos com proteção LGPD e autorização do responsável legal."
    )
    var expandedFaqIndex by remember { mutableStateOf<Int?>(null) }

    val reportsList = (userReportsState as? UiState.Success)?.data.orEmpty()
    val ticketsList = (ticketsState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(initialTicketId, ticketsList) {
        val targetId = initialTicketId?.trim().orEmpty()
        if (targetId.isNotBlank()) {
            val found = ticketsList.firstOrNull { it.id == targetId }
            if (found != null && activeTicket?.id != found.id) {
                activeTicket = found
                selectedSection = "CHAMADOS"
                onOpenTicket(found.id, found.userId)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NeonBorderCard(brightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Chamados & Denúncias",
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${ticketsList.size} chamado(s) • ${reportsList.size} denúncia(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FutureTagChip(
                            label = "Denunciar",
                            selected = false,
                            accentColor = c.warning,
                            onClick = onOpenReportGeneral,
                            modifier = Modifier.testTag("chamados_new_report_button")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                "TODOS" to "Visão Geral",
                                "CHAMADOS" to "Chamados (${ticketsList.size})",
                                "DENUNCIAS" to "Denúncias (${reportsList.size})",
                                "FAQ" to "FAQ"
                            )
                        ) { (key, label) ->
                            FutureTagChip(
                                label = label,
                                selected = selectedSection == key,
                                onClick = { selectedSection = key }
                            )
                        }
                    }
                }
            }

            if (imageValidationError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, c.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = imageValidationError!!,
                            color = c.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Active Ticket Conversation
            if (activeTicket != null) {
                val ticket = activeTicket!!
                item {
                    NeonBorderCard(brightBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${ticket.category} • ${safeEnumValueOf(ticket.status, TicketStatus.OPEN).label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            TextButton(onClick = { activeTicket = null }) {
                                Text("Fechar", color = c.textPrimary)
                            }
                        }

                        HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 8.dp))

                        activeMessages.forEach { msg ->
                            val isMe = !msg.fromAdmin
                            val displayName = if (msg.fromAdmin) "Equipe FUTURE" else msg.senderName
                            val avatarUrl = msg.senderPhotoUrl ?: if (isMe) profile?.photoUrl else null

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    color = if (isMe) c.primaryCtaBg else c.surfaceGlass,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (isMe) c.primaryCtaBg else c.glassBorderHighlight.copy(alpha = 0.4f)),
                                    modifier = Modifier.combinedClickable(
                                        onClick = {},
                                        onLongClick = { onReportMessage(msg, ticket.id) }
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            UserAvatarThumbnail(
                                                photoUrl = avatarUrl,
                                                displayName = displayName,
                                                size = 26.dp
                                            )
                                            Text(
                                                text = displayName,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMe) c.textOnPrimaryCta else c.textPrimary,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            IconButton(
                                                onClick = { onReportMessage(msg, ticket.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Flag,
                                                    contentDescription = "Denunciar mensagem",
                                                    tint = if (isMe) c.textOnPrimaryCta.copy(alpha = 0.7f) else c.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        if (msg.text.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMe) c.textOnPrimaryCta else c.textPrimary
                                            )
                                        }
                                        if (!msg.imageUrl.isNullOrBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 120.dp, max = 210.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        inspectingImage = msg.imageUrl to (msg.attachmentName ?: "Imagem de $displayName")
                                                    }
                                                    .testTag("support_chat_image_${msg.id}")
                                            ) {
                                                FutureCoverImage(
                                                    imageUrl = msg.imageUrl,
                                                    fallbackKey = "img_feed_hardware",
                                                    contentDescription = "Toque para ampliar imagem do chat",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Ampliar", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                        if (!msg.attachmentName.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Anexo: ${msg.attachmentName}",
                                                fontSize = 11.sp,
                                                color = if (isMe) c.textOnPrimaryCta.copy(alpha = 0.75f) else c.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (validatingImage) {
                            Text("Verificando integridade da imagem...", style = MaterialTheme.typography.labelSmall, color = c.accentGlow)
                            Spacer(Modifier.height(6.dp))
                        } else if (chatImageDataUri != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FutureCoverImage(
                                    imageUrl = chatImageDataUri,
                                    fallbackKey = "img_feed_hardware",
                                    contentDescription = "Prévia verificada",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            chatImageDataUri?.let {
                                                inspectingImage = it to (chatAttachment ?: "Prévia do anexo")
                                            }
                                        }
                                )
                                Text(
                                    text = "✓ Imagem verificada (${chatAttachment ?: "anexo"})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.success,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { chatAttachment = null; chatImageDataUri = null }) {
                                    Text("Remover", color = c.error)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    chatPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("support_chat_attach_button")
                            ) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = "Anexar imagem", tint = c.textPrimary)
                            }
                            OutlinedTextField(
                                value = chatReply,
                                onValueChange = { chatReply = it },
                                placeholder = { Text("Escreva sua mensagem...", color = c.textSecondary) },
                                singleLine = true,
                                colors = futureTextFieldColors(),
                                modifier = Modifier.weight(1f).testTag("support_chat_input")
                            )
                            IconButton(
                                onClick = {
                                    if (chatReply.isNotBlank() || chatImageDataUri != null) {
                                        onSendMessage(
                                            ticket.id,
                                            ticket.userId,
                                            profile?.fullName ?: "Aluno FUTURE",
                                            profile?.photoUrl,
                                            chatReply.trim(),
                                            chatAttachment,
                                            chatImageDataUri
                                        )
                                        chatReply = ""
                                        chatAttachment = null
                                        chatImageDataUri = null
                                    }
                                },
                                modifier = Modifier.testTag("support_chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = c.textPrimary)
                            }
                        }
                    }
                }
            }

            // New Ticket Form & Existing Tickets
            if (selectedSection == "TODOS" || selectedSection == "CHAMADOS") {
                item {
                    NeonBorderCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = c.textPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Abrir Novo Chamado", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { cat ->
                                FutureTagChip(
                                    label = cat,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Assunto") },
                            singleLine = true,
                            colors = futureTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("support_subject_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text("Descreva sua dúvida ou solicitação") },
                            minLines = 3,
                            colors = futureTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("support_message_input")
                        )
                        Spacer(Modifier.height(8.dp))

                        FutureOutlinedButton(
                            text = attachedFileName?.let { "Anexo: $it" } ?: "Anexar Imagem (Opcional)",
                            onClick = {
                                newTicketPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("support_attach_button")
                        )

                        Spacer(Modifier.height(10.dp))
                        FuturePrimaryButton(
                            text = "Enviar Chamado",
                            enabled = subject.trim().length >= 2 && (message.trim().isNotEmpty() || ticketImageDataUri != null),
                            onClick = {
                                onCreateTicket(
                                    profile?.fullName ?: "Aluno FUTURE",
                                    profile?.photoUrl,
                                    subject.trim(),
                                    selectedCategory,
                                    message.trim(),
                                    attachedFileName,
                                    ticketImageDataUri
                                )
                                subject = ""
                                message = ""
                                attachedFileName = null
                                ticketImageDataUri = null
                            },
                            modifier = Modifier.testTag("support_submit_button")
                        )
                    }
                }

                item {
                    Text("Meus Chamados", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                }

                when (ticketsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = c.textPrimary) }
                    is UiState.Error -> item { Text(ticketsState.message, color = c.error) }
                    is UiState.Success -> {
                        if (ticketsState.data.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Text("Nenhum chamado aberto.", color = c.textSecondary)
                                }
                            }
                        } else {
                            items(ticketsState.data, key = { it.id }) { ticket ->
                                val statusEnum = safeEnumValueOf(ticket.status, TicketStatus.OPEN)
                                NeonBorderCard(
                                    onClick = {
                                        activeTicket = ticket
                                        onOpenTicket(ticket.id, ticket.userId)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatarThumbnail(
                                            photoUrl = ticket.userPhotoUrl ?: profile?.photoUrl,
                                            displayName = ticket.userName,
                                            size = 32.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(label = statusEnum.label, selected = statusEnum != TicketStatus.RESOLVED)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ticket.lastMessage, maxLines = 2, overflow = TextOverflow.Ellipsis, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${ticket.category} • ${formatTimestampPtBr(ticket.updatedAt ?: ticket.createdAt)}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Minhas Denúncias & Respostas da Moderação
            if (selectedSection == "TODOS" || selectedSection == "DENUNCIAS") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Minhas Denúncias", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                        TextButton(onClick = onOpenReportGeneral) {
                            Text("Nova Denúncia", color = c.warning, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                when (userReportsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = c.textPrimary) }
                    is UiState.Error -> item { Text(userReportsState.message, color = c.error) }
                    is UiState.Success -> {
                        if (userReportsState.data.isEmpty()) {
                            item {
                                NeonBorderCard {
                                    Text(
                                        text = "Você ainda não enviou denúncias. Quando registrar uma, poderá acompanhar o status e a resposta da moderação aqui.",
                                        color = c.textSecondary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        } else {
                            items(userReportsState.data, key = { "report_${it.id}" }) { report ->
                                val statusEnum = safeEnumValueOf(report.status, ReportStatus.OPEN)
                                val typeEnum = safeEnumValueOf(report.targetType, ReportType.GENERAL)
                                val statusColor = when (statusEnum) {
                                    ReportStatus.OPEN -> c.error
                                    ReportStatus.REVIEWING -> c.warning
                                    ReportStatus.RESOLVED -> c.success
                                }
                                NeonBorderCard(brightBorder = !report.adminNotes.isNullOrBlank()) {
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
                                                text = "${typeEnum.label} • ${formatTimestampPtBr(report.updatedAt ?: report.createdAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(
                                            label = statusEnum.label,
                                            selected = true,
                                            accentColor = statusColor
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

                                    if (report.details.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = report.details,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.textSecondary
                                        )
                                    }

                                    if (!report.adminNotes.isNullOrBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Surface(
                                            color = c.surfaceGlass,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "Resposta da Moderação",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = report.adminNotes,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = c.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // FAQ Section
            if (selectedSection == "TODOS" || selectedSection == "FAQ") {
                item {
                    Text("Perguntas Frequentes (FAQ)", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                }
                items(faqs.indices.toList()) { idx ->
                    val (q, a) = faqs[idx]
                    val expanded = expandedFaqIndex == idx
                    NeonBorderCard(
                        onClick = { expandedFaqIndex = if (expanded) null else idx }
                    ) {
                        Text(q, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                        if (expanded) {
                            Spacer(Modifier.height(6.dp))
                            Text(a, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }

    inspectingImage?.let { (url, label) ->
        FutureImageViewerDialog(
            imageUrl = url,
            title = label,
            subtitle = "Pinça ou botões abaixo para ampliar e analisar",
            onDismiss = { inspectingImage = null }
        )
    }
}

// =========================================================================
// 14. PROFILE, THEME, PHOTO & REPORT SCREEN
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    isGoogleOnlyAdminNotice: Boolean = false,
    platformConfig: com.example.domain.model.PlatformConfig = com.example.domain.model.PlatformConfig(),
    onRequestParentalConsentLink: ((Result<String>) -> Unit) -> Unit = {},
    onSaveProfile: (UserProfile) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenReport: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    @Suppress("DEPRECATION")
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    if (profile == null) {
        Box(Modifier.fillMaxSize().background(Color.Transparent), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = c.textPrimary)
        }
        return
    }

    var fullName by remember(profile.userId, profile.fullName) { mutableStateOf(profile.fullName) }
    var birthDate by remember(profile.userId, profile.birthDate) { mutableStateOf(profile.birthDate) }
    var guardianName by remember(profile.userId, profile.guardianName) { mutableStateOf(profile.guardianName.orEmpty()) }
    var guardianEmail by remember(profile.userId, profile.guardianEmail) { mutableStateOf(profile.guardianEmail.orEmpty()) }
    var guardianConsent by remember(profile.userId, profile.guardianConsentAccepted) { mutableStateOf(profile.guardianConsentAccepted) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var parentalLinkUrl by remember { mutableStateOf<String?>(null) }
    var parentalBusy by remember { mutableStateOf(false) }
    var photoBusy by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                photoBusy = true
                validationError = null
                val res = validateAndPrepareImage(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 512,
                    maxChars = 340_000,
                    allowAnimatedGif = true
                )
                photoBusy = false
                res.onSuccess { validated ->
                    onSaveProfile(profile.copy(photoUrl = validated.dataUri))
                }.onFailure { err ->
                    validationError = err.localizedMessage ?: "Arquivo de imagem inválido ou muito grande."
                }
            }
        }
    }

    val computedAge = remember(birthDate) { computeAgeYears(birthDate) }
    val isMinor = (computedAge ?: profile.ageYears.toInt()) < 18

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NeonBorderCard(brightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatarThumbnail(
                            photoUrl = profile.photoUrl,
                            displayName = profile.fullName,
                            size = 68.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.fullName, style = MaterialTheme.typography.titleLarge, color = c.textPrimary, fontWeight = FontWeight.Bold)
                            Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FutureTagChip(label = "${profile.ageYears} anos", selected = true)
                                if (profile.minorAccount) {
                                    FutureTagChip(label = "Proteção Menor LGPD")
                                }
                                if (isAdmin) {
                                    FutureTagChip(label = "ADMIN", selected = true)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FutureOutlinedButton(
                        text = if (photoBusy) "Carregando..." else "Alterar Foto",
                        enabled = !photoBusy,
                        onClick = {
                            profilePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("profile_change_photo_button")
                    )
                    if (profile.certificateNameConfirmed && !profile.certificateFullName.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Nome no certificado: ${profile.certificateFullName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.success
                        )
                    }
                }
            }

            if (isGoogleOnlyAdminNotice && !isAdmin) {
                item {
                    NeonBorderCard(brightBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = c.warning,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Modo Admin Exclusivo via Google",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.warning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Por segurança, contas acessadas com e-mail e senha entram apenas como ALUNO. Para usar o Painel Admin, saia desta sessão e toque em \"Continuar com Google\" com ${profile.email}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        FuturePrimaryButton(
                            text = "Sair e Entrar com Google",
                            onClick = onSignOut,
                            modifier = Modifier.testTag("profile_signout_for_google_admin_button")
                        )
                    }
                }
            }

            item {
                NeonBorderCard {
                    Text(
                        text = "Dados Pessoais",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nome completo") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("Data de nascimento (AAAA-MM-DD)") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("profile_birthdate_input")
                    )

                    if (isMinor) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = c.surfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, c.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.warning, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Supervisão de Responsável Legal", color = c.textPrimary, style = MaterialTheme.typography.labelLarge)
                                }
                                Spacer(Modifier.height(8.dp))
                                FutureTagChip(
                                    label = if (profile.parentalConsentVerified) {
                                        "Autorização Verificada por Link ✓"
                                    } else {
                                        "Validação Online do Responsável Pendente"
                                    },
                                    selected = profile.parentalConsentVerified,
                                    accentColor = if (profile.parentalConsentVerified) c.success else c.warning
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = guardianName,
                                    onValueChange = { guardianName = it },
                                    label = { Text("Nome do responsável") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = guardianEmail,
                                    onValueChange = { guardianEmail = it },
                                    label = { Text("E-mail do responsável") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { guardianConsent = !guardianConsent }
                                ) {
                                    Checkbox(
                                        checked = guardianConsent,
                                        onCheckedChange = { guardianConsent = it },
                                        colors = CheckboxDefaults.colors(checkedColor = c.primaryCtaBg, checkmarkColor = c.textOnPrimaryCta)
                                    )
                                    Text(
                                        text = "Autorização ativa do responsável legal para estudo e compras.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                if (!profile.parentalConsentVerified) {
                                    Spacer(Modifier.height(8.dp))
                                    FutureOutlinedButton(
                                        text = if (parentalBusy) "Gerando link..." else "Gerar Link para o Responsável Aprovar",
                                        enabled = !parentalBusy,
                                        onClick = {
                                            parentalBusy = true
                                            onRequestParentalConsentLink { res ->
                                                parentalBusy = false
                                                res.onSuccess { link ->
                                                    parentalLinkUrl = link
                                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(link))
                                                    val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(android.content.Intent.EXTRA_SUBJECT, "Autorização de Responsável FUTURE")
                                                        putExtra(android.content.Intent.EXTRA_TEXT, "Olá! Confirme a supervisão da conta na FUTURE pelo link: $link")
                                                    }
                                                    runCatching {
                                                        context.startActivity(android.content.Intent.createChooser(share, "Enviar link ao responsável"))
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    parentalLinkUrl?.let { link ->
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Link copiado: $link",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.accentGlow
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (validationError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(validationError!!, color = c.error, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(12.dp))
                    FuturePrimaryButton(
                        text = "Salvar Alterações",
                        onClick = {
                            val normalizedBirth = normalizeBirthDateIso(birthDate)
                            val age = normalizedBirth?.let { computeAgeYears(it) }
                            when {
                                fullName.trim().length < 2 -> validationError = "Informe um nome válido."
                                normalizedBirth == null || age == null || age < 6 -> validationError = "Data inválida ou idade inferior a 6 anos."
                                isMinor && (guardianName.trim().length < 2 || !guardianEmail.contains("@")) ->
                                    validationError = "Para menores de 18 anos, preencha nome e e-mail do responsável."
                                else -> {
                                    validationError = null
                                    birthDate = normalizedBirth
                                    onSaveProfile(
                                        profile.copy(
                                            fullName = fullName.trim(),
                                            birthDate = normalizedBirth,
                                            ageYears = age.toLong(),
                                            minorAccount = isMinor,
                                            guardianName = if (isMinor) guardianName.trim() else null,
                                            guardianEmail = if (isMinor) guardianEmail.trim() else null,
                                            guardianConsentAccepted = !isMinor || guardianConsent
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("profile_save_button")
                    )
                }
            }

            item {
                val baseWeb = platformConfig.publicWebUrl.trim().trimEnd('/').ifBlank { "https://future-3ccdc.web.app" }
                NeonBorderCard {
                    Text("Conta", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))

                    FutureOutlinedButton(
                        text = "Privacidade e LGPD",
                        onClick = { showPolicyDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("profile_lgpd_button")
                    )
                    Spacer(Modifier.height(8.dp))
                    FutureOutlinedButton(
                        text = "Privacidade, Termos & Reembolso (Web)",
                        onClick = { runCatching { uriHandler.openUri("$baseWeb/privacidade.html") } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    FutureOutlinedButton(
                        text = "Solicitar Exclusão na Web (Play Policy)",
                        onClick = { runCatching { uriHandler.openUri("$baseWeb/excluir-conta.html") } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    FutureOutlinedButton(
                        text = "Sair da Conta",
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("profile_sign_out_button")
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth().testTag("profile_delete_data_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = c.error)
                        Spacer(Modifier.width(8.dp))
                        Text("Excluir meus dados (Direito LGPD)", color = c.error)
                    }
                }
            }
        }
    }

    if (showPolicyDialog) {
        LgpdPolicyDialog(
            onDismiss = { showPolicyDialog = false },
            publicWebUrl = platformConfig.publicWebUrl
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = c.surfaceElevated,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            icon = { Icon(Icons.Outlined.Policy, contentDescription = null, tint = c.error) },
            title = { Text("Confirmar exclusão dos seus dados?") },
            text = {
                Text(
                    if (isAdmin) {
                        "Esta ação apaga permanentemente a SUA conta pessoal (perfil, matrículas, pedidos, frequência, certificados, chamados e notificações) e limpa o cache local.\n\nPara apagar também todos os cursos, banners, planos e demais contas do Firebase, use \"Reset Completo do Firebase (Zerar Tudo)\" no Painel Admin."
                    } else {
                        "Ao confirmar, sua conta, matrículas, progresso, pedidos, certificados, notificações e dados pessoais na FUTURE serão excluídos permanentemente (LGPD) e o cache local será apagado."
                    }
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isAdmin) {
                        TextButton(
                            onClick = {
                                showDeleteConfirm = false
                                onOpenAdmin()
                            }
                        ) {
                            Text("Ir para Painel Admin", color = c.accentGlow)
                        }
                    }
                    TextButton(
                        onClick = {
                            showDeleteConfirm = false
                            onDeleteAccount()
                        }
                    ) {
                        Text("Excluir Meus Dados", color = c.error, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = c.textPrimary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FutureReportDialog(
    initialType: ReportType,
    targetUserId: String? = null,
    targetUserName: String? = null,
    messageId: String? = null,
    ticketId: String? = null,
    messageExcerpt: String? = null,
    reporterId: String,
    reporterName: String,
    onDismiss: () -> Unit,
    onSubmitReport: (UserReport) -> Unit
) {
    val c = MaterialTheme.futureColors
    val reasons = listOf(
        "Linguagem ofensiva ou agressiva",
        "Compartilhamento de telefone / spam",
        "Assédio ou comportamento inadequado",
        "Conteúdo suspeito ou enganoso",
        "Outro"
    )
    var reportType by remember { mutableStateOf(initialType) }
    var reportedUser by remember { mutableStateOf(targetUserName.orEmpty()) }
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceElevated,
        titleContentColor = c.textPrimary,
        textContentColor = c.textSecondary,
        icon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = c.warning) },
        title = { Text("Enviar Denúncia") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tipo de denúncia", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportType.entries.forEach { t ->
                        FutureTagChip(
                            label = t.label,
                            selected = reportType == t,
                            onClick = { reportType = t }
                        )
                    }
                }

                if (!messageExcerpt.isNullOrBlank()) {
                    Surface(
                        color = c.surfaceDark,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, c.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Mensagem reportada:", style = MaterialTheme.typography.labelSmall, color = c.accentGlow)
                            Text(messageExcerpt, style = MaterialTheme.typography.bodySmall, color = c.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (reportType == ReportType.USER || !targetUserName.isNullOrBlank()) {
                    OutlinedTextField(
                        value = reportedUser,
                        onValueChange = { reportedUser = it },
                        label = { Text("Nome / Usuário reportado") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Motivo", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasons.forEach { reason ->
                        FutureTagChip(
                            label = reason,
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                    }
                }

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Descreva o ocorrido (detalhes)") },
                    minLines = 2,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("report_details_input")
                )

                errorMsg?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (details.trim().length < 5) {
                        errorMsg = "Informe ao menos 5 caracteres descrevendo a denúncia."
                    } else {
                        errorMsg = null
                        onSubmitReport(
                            UserReport(
                                reporterId = reporterId,
                                reporterName = reporterName,
                                targetType = reportType.name,
                                targetUserId = targetUserId,
                                targetUserName = reportedUser.trim().takeIf { it.isNotBlank() },
                                messageId = messageId,
                                ticketId = ticketId,
                                messageExcerpt = messageExcerpt,
                                reason = selectedReason,
                                details = details.trim(),
                                status = ReportStatus.OPEN.name
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("report_submit_button")
            ) {
                Text("Enviar Denúncia", color = c.warning, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = c.textPrimary)
            }
        }
    )
}

private fun resolveUriFileName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIdx >= 0 && cursor.moveToFirst()) {
            return cursor.getString(nameIdx) ?: "imagem_anexada.jpg"
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "imagem_anexada.jpg"
}

