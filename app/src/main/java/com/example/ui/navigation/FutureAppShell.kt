package com.example.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CardMembership
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FutureLogoWordmark
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.PlanetaryArcBackdrop
import com.example.ui.theme.futureColors
import kotlinx.coroutines.launch

private data class NavDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private data class DrawerMenuEntry(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val isReportAction: Boolean = false
)

@Composable
fun FutureAppShell(
    currentRoute: String?,
    cartCount: Int,
    unreadNotificationsCount: Int,
    isAdmin: Boolean,
    showAdminVerificationHint: Boolean = false,
    isDarkTheme: Boolean,
    onChangeThemeMode: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onOpenReport: () -> Unit = {},
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.futureColors
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val primaryDests = listOf(
        NavDest(Routes.HOME, "Início", Icons.Filled.Home, Icons.Outlined.Home),
        NavDest(Routes.CATALOG, "Catálogo", Icons.Filled.ViewModule, Icons.Outlined.ViewModule),
        NavDest(Routes.MY_LEARNING, "Estudos", Icons.Filled.School, Icons.Outlined.School),
        NavDest(Routes.SUPPORT, "Chamados", Icons.Filled.SupportAgent, Icons.Outlined.SupportAgent),
        NavDest(Routes.PROFILE, "Perfil", Icons.Filled.Person, Icons.Outlined.Person)
    )

    val drawerEntries = buildList {
        add(DrawerMenuEntry(Routes.SUBSCRIPTIONS, "Assinaturas VIP", Icons.Outlined.CardMembership))
        add(DrawerMenuEntry(Routes.ASSESSMENTS, "Avaliações", Icons.Outlined.AssignmentTurnedIn))
        add(DrawerMenuEntry(Routes.CERTIFICATES, "Certificados", Icons.Outlined.WorkspacePremium))
        add(DrawerMenuEntry(Routes.SUPPORT, "Chamados", Icons.Outlined.SupportAgent))
        add(DrawerMenuEntry("action_report", "Denunciar", Icons.Outlined.Flag, isReportAction = true))
        if (isAdmin) {
            add(DrawerMenuEntry(Routes.ADMIN, "Painel Admin", Icons.Outlined.AdminPanelSettings))
        }
    }

    fun isDestActive(route: String): Boolean =
        currentRoute == route ||
            (route == Routes.CATALOG && currentRoute?.startsWith("course_detail") == true) ||
            (route == Routes.SUPPORT && currentRoute?.startsWith("support") == true) ||
            (route == Routes.ADMIN && currentRoute?.startsWith("admin") == true) ||
            (route == Routes.MY_LEARNING && (currentRoute == Routes.ASSESSMENTS || currentRoute == Routes.CERTIFICATES || currentRoute?.startsWith("lesson_player") == true))

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 600.dp
        val railWidth = if (isCompactWidth) 66.dp else 82.dp

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ModalDrawerSheet(
                            drawerContainerColor = c.surfaceDark.copy(alpha = if (c.isDark) 0.88f else 0.76f),
                            drawerContentColor = c.textPrimary,
                            modifier = Modifier
                                .width(292.dp)
                                .border(
                                    1.dp,
                                    c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.35f else 0.85f),
                                    RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                c.glassElevatedTop.copy(alpha = if (c.isDark) 0.16f else 0.82f),
                                                c.surfaceDark.copy(alpha = if (c.isDark) 0.90f else 0.68f)
                                            )
                                        )
                                    )
                                    .verticalScroll(rememberScrollState())
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FutureLogoWordmark(
                                        titleSize = 19.sp,
                                        subtitleSize = 6.5.sp,
                                        showEmblem = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FutureTagChip(
                                        label = if (isAdmin) "ADMIN" else "ALUNO",
                                        selected = true
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = c.divider)
                                Spacer(Modifier.height(12.dp))

                                drawerEntries.forEach { entry ->
                                    val selected = !entry.isReportAction && (
                                        currentRoute == entry.route ||
                                            (entry.route == Routes.SUPPORT && currentRoute?.startsWith("support") == true) ||
                                            (entry.route == Routes.ADMIN && currentRoute?.startsWith("admin") == true)
                                        )
                                    val rowBg by animateColorAsState(
                                        targetValue = if (selected) c.primaryCtaBg else Color.Transparent,
                                        animationSpec = tween(180),
                                        label = "drawer_bg"
                                    )
                                    val contentTint = when {
                                        selected -> c.textOnPrimaryCta
                                        entry.isReportAction -> c.warning
                                        else -> c.textPrimary
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(rowBg)
                                            .clickable {
                                                scope.launch { drawerState.close() }
                                                if (entry.isReportAction) {
                                                    onOpenReport()
                                                } else {
                                                    onNavigate(entry.route)
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                            .testTag("drawer_${entry.route}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = entry.title,
                                            tint = contentTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = contentTint,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.badgeCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (selected) c.textOnPrimaryCta else c.primaryCtaBg)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = entry.badgeCount.toString(),
                                                    color = if (selected) c.primaryCtaBg else c.textOnPrimaryCta,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (showAdminVerificationHint && !isAdmin) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.warning.copy(alpha = 0.14f))
                                            .border(1.dp, c.warning.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                            .clickable {
                                                scope.launch { drawerState.close() }
                                                onNavigate(Routes.PROFILE)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("drawer_verify_admin_hint"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AdminPanelSettings,
                                            contentDescription = "Admin exclusivo via login Google",
                                            tint = c.warning,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Admin requer entrar pelo Google",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = c.warning,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.background)
                    ) {
                        PlanetaryArcBackdrop(modifier = Modifier.fillMaxSize())
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        containerColor = c.surfaceElevated,
                                        contentColor = c.textPrimary,
                                        actionColor = c.accentGlow,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            },
                            topBar = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    c.surfaceGlass.copy(alpha = if (c.isDark) 0.68f else 0.72f),
                                                    c.glassBottom.copy(alpha = if (c.isDark) 0.56f else 0.58f)
                                                )
                                            )
                                        )
                                        .statusBarsPadding()
                                ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FutureLogoWordmark(
                                        titleSize = if (isCompactWidth) 16.sp else 19.sp,
                                        subtitleSize = 6.sp,
                                        showEmblem = true,
                                        showSubtitle = !isCompactWidth,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onNavigate(Routes.HOME) }
                                            .padding(vertical = 4.dp)
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Theme Switcher (Escuro / Claro) next to Cart
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = c.surfaceGlass,
                                            border = BorderStroke(
                                                1.dp,
                                                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.35f else 0.90f)
                                            ),
                                            modifier = Modifier.padding(end = 2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 36.dp, height = 34.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(if (isDarkTheme) c.primaryCtaBg else Color.Transparent)
                                                        .clickable { onChangeThemeMode("DARK") }
                                                        .testTag("topbar_theme_dark_button"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Outlined.DarkMode,
                                                        contentDescription = "Tema escuro",
                                                        tint = if (isDarkTheme) c.textOnPrimaryCta else c.textSecondary,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 36.dp, height = 34.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(if (!isDarkTheme) c.primaryCtaBg else Color.Transparent)
                                                        .clickable { onChangeThemeMode("LIGHT") }
                                                        .testTag("topbar_theme_light_button"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (!isDarkTheme) Icons.Filled.LightMode else Icons.Outlined.LightMode,
                                                        contentDescription = "Tema claro",
                                                        tint = if (!isDarkTheme) c.textOnPrimaryCta else c.textSecondary,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = { onNavigate(Routes.CART_CHECKOUT) },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("topbar_cart_button")
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (cartCount > 0) {
                                                        Badge(containerColor = c.primaryCtaBg, contentColor = c.textOnPrimaryCta) {
                                                            Text(cartCount.toString())
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ShoppingCart,
                                                    contentDescription = "Carrinho e Pedidos",
                                                    tint = c.textPrimary,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { onNavigate(Routes.NOTIFICATIONS) },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("topbar_notifications_button")
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (unreadNotificationsCount > 0) {
                                                        Badge(containerColor = c.primaryCtaBg, contentColor = c.textOnPrimaryCta) {
                                                            Text(unreadNotificationsCount.toString())
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Notifications,
                                                    contentDescription = "Central de Notificações",
                                                    tint = c.textPrimary,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("topbar_menu_button")
                                        ) {
                                            val menuShape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp, topEnd = 3.dp, bottomStart = 3.dp)
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(menuShape)
                                                    .background(c.surfaceGlass)
                                                    .border(
                                                        1.dp,
                                                        c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.36f else 0.88f),
                                                        menuShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Menu,
                                                    contentDescription = "Abrir menu de navegação",
                                                    tint = c.textPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.20f else 0.80f)
                                )
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .navigationBarsPadding()
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(railWidth)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                c.surfaceGlass.copy(alpha = if (c.isDark) 0.56f else 0.62f),
                                                c.glassBottom.copy(alpha = if (c.isDark) 0.44f else 0.48f)
                                            )
                                        )
                                    )
                                    .padding(top = 10.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                primaryDests.forEach { item ->
                                    val active = isDestActive(item.route)
                                    val pillBg by animateColorAsState(
                                        targetValue = if (active) c.primaryCtaBg else Color.Transparent,
                                        animationSpec = tween(180),
                                        label = "rail_pill_bg"
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable { onNavigate(item.route) }
                                            .padding(vertical = 7.dp)
                                            .testTag("rail_${item.route}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(if (isCompactWidth) 46.dp else 54.dp)
                                                .height(if (isCompactWidth) 30.dp else 34.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(pillBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (active) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label,
                                                tint = if (active) c.textOnPrimaryCta else c.textPrimary,
                                                modifier = Modifier.size(if (isCompactWidth) 19.dp else 20.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = item.label,
                                            fontSize = if (isCompactWidth) 9.sp else 10.sp,
                                            color = if (active) c.textPrimary else c.textSecondary,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(Modifier.weight(1f))

                                if (isAdmin) {
                                    IconButton(
                                        onClick = { onNavigate(Routes.ADMIN) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("rail_admin_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(if (currentRoute == Routes.ADMIN) c.primaryCtaBg else c.surfaceGlass)
                                                .border(1.dp, c.glassBorderHighlight.copy(alpha = 0.45f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AdminPanelSettings,
                                                contentDescription = "Painel Admin",
                                                tint = if (currentRoute == Routes.ADMIN) c.textOnPrimaryCta else c.textPrimary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            VerticalDivider(color = c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.22f else 0.78f))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                content()
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
