package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ActiveSharesKillSwitchScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.DynamicQrHandshakeModal
import com.example.ui.screens.HomeControlHubScreen
import com.example.ui.screens.IdentityProfilesScreen
import com.example.ui.screens.NfcBroadcastModal
import com.example.ui.screens.SecuritySettingsScreen
import com.example.ui.screens.ShareInterceptorModal
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.VedaXTheme
import com.example.ui.theme.VedaXThemeColors
import com.example.viewmodel.VedaXViewModel
import kotlinx.serialization.Serializable

@Serializable data object HubRoute
@Serializable data object ProfilesRoute
@Serializable data object GhostSharesRoute
@Serializable data object SettingsRoute

private data class NavTabItem<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun routeOrderIndex(destination: NavDestination?): Int = when {
    destination == null -> 0
    destination.hasRoute(HubRoute::class) -> 0
    destination.hasRoute(ProfilesRoute::class) -> 1
    destination.hasRoute(GhostSharesRoute::class) -> 2
    destination.hasRoute(SettingsRoute::class) -> 3
    else -> 0
}

class MainActivity : FragmentActivity() {

    private val viewModel: VedaXViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingShareIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            VedaXTheme(useLightLavender = settings.useLightLavenderTheme) {
                VedaXAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.inspectClipboardNow()
        viewModel.refreshCacheUsage()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            viewModel.lockVaultIfEnabled()
        }
        super.onStop()
    }
}

@Composable
private fun VedaXAppRoot(viewModel: VedaXViewModel) {
    val context = LocalContext.current
    val palette = VedaXThemeColors.current
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val passwordError by viewModel.passwordError.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val personas by viewModel.personas.collectAsStateWithLifecycle()
    val activePersona by viewModel.activePersona.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val ghostTokens by viewModel.ghostTokens.collectAsStateWithLifecycle()
    val clipboardStatus by viewModel.clipboardStatus.collectAsStateWithLifecycle()
    val sanitizationSession by viewModel.sanitizationSession.collectAsStateWithLifecycle()
    val qrBitmap by viewModel.qrBitmap.collectAsStateWithLifecycle()
    val qrMode by viewModel.qrMode.collectAsStateWithLifecycle()
    val qrPayloadPreview by viewModel.qrPayloadPreview.collectAsStateWithLifecycle()
    val ledgerVerification by viewModel.ledgerVerification.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val p2pState by viewModel.p2pState.collectAsStateWithLifecycle()
    val activeGhostViewer by viewModel.activeGhostViewer.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val showQrModal by viewModel.showQrModal.collectAsStateWithLifecycle()
    val showNfcModal by viewModel.showNfcModal.collectAsStateWithLifecycle()
    val nfcLastTap by viewModel.nfcLastTap.collectAsStateWithLifecycle()

    val isVaultLocked = !isUnlocked && (settings.biometricLockEnabled || settings.hasVaultPassword)

    AnimatedContent(
        targetState = isVaultLocked,
        transitionSpec = {
            (scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 350f)
            ) + fadeIn(animationSpec = tween(260))) togetherWith (scaleOut(
                targetScale = 1.04f,
                animationSpec = tween(200)
            ) + fadeOut(animationSpec = tween(200)))
        },
        label = "vault_unlock_transition"
    ) { locked ->
        if (locked) {
            BiometricLockScreen(
                didFingerprint = viewModel.didFingerprint,
                hasVaultPassword = settings.hasVaultPassword,
                passwordError = passwordError,
                onUnlocked = { viewModel.unlockVault() },
                onUnlockWithPassword = { candidate -> viewModel.unlockWithPassword(candidate) },
                onSetupPassword = { newPassword -> viewModel.setOrUpdateVaultPassword(null, newPassword) },
                onClearPasswordError = { viewModel.clearPasswordError() }
            )
            return@AnimatedContent
        }

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(statusBanner) {
            statusBanner?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                viewModel.clearBanner()
            }
        }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let { viewModel.interceptFileUri(it, "image/*") }
        }

        val documentPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            uri?.let { viewModel.interceptFileUri(it, "application/pdf") }
        }

        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { _ ->
            viewModel.testClipboardShieldWithSecret("482910")
        }

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val isOnSettings = currentDestination?.hasRoute(SettingsRoute::class) == true

        // 3 Simple Tabs matching mockup: Home, Identities, Vault
        val tabs = remember {
            listOf(
                NavTabItem(HubRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_hub"),
                NavTabItem(ProfilesRoute, "Identities", Icons.Filled.Badge, Icons.Outlined.Badge, "nav_profiles"),
                NavTabItem(GhostSharesRoute, "Vault", Icons.Filled.GppGood, Icons.Outlined.GppGood, "nav_ghost")
            )
        }

        fun navigateToTab(route: Any) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val slideSpring = spring<IntOffset>(
            dampingRatio = 0.84f,
            stiffness = 380f
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.bgTop, palette.bgMiddle, palette.bgBottom)
                    )
                )
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = if (!useRail && !isOnSettings) Modifier.padding(bottom = 78.dp) else Modifier
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = palette.cardSurface,
                                contentColor = palette.textPrimary
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hasRoute(tab.route::class) == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.dockSelectedContent,
                                            selectedTextColor = palette.textAccent,
                                            indicatorColor = palette.dockActivePill,
                                            unselectedIconColor = palette.textSecondary,
                                            unselectedTextColor = palette.textSecondary
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = HubRoute,
                                enterTransition = {
                                    val from = routeOrderIndex(initialState.destination)
                                    val to = routeOrderIndex(targetState.destination)
                                    val dir = if (to >= from) {
                                        AnimatedContentTransitionScope.SlideDirection.Start
                                    } else {
                                        AnimatedContentTransitionScope.SlideDirection.End
                                    }
                                    slideIntoContainer(
                                        towards = dir,
                                        animationSpec = slideSpring
                                    ) + scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = tween(240, easing = FastOutSlowInEasing)
                                    ) + fadeIn(animationSpec = tween(220))
                                },
                                exitTransition = {
                                    val from = routeOrderIndex(initialState.destination)
                                    val to = routeOrderIndex(targetState.destination)
                                    val dir = if (to >= from) {
                                        AnimatedContentTransitionScope.SlideDirection.Start
                                    } else {
                                        AnimatedContentTransitionScope.SlideDirection.End
                                    }
                                    slideOutOfContainer(
                                        towards = dir,
                                        animationSpec = slideSpring,
                                        targetOffset = { it / 3 }
                                    ) + scaleOut(
                                        targetScale = 0.96f,
                                        animationSpec = tween(200)
                                    ) + fadeOut(animationSpec = tween(180))
                                },
                                popEnterTransition = {
                                    slideIntoContainer(
                                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                                        animationSpec = slideSpring
                                    ) + scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = tween(240, easing = FastOutSlowInEasing)
                                    ) + fadeIn(animationSpec = tween(220))
                                },
                                popExitTransition = {
                                    slideOutOfContainer(
                                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                                        animationSpec = slideSpring,
                                        targetOffset = { it / 3 }
                                    ) + scaleOut(
                                        targetScale = 0.96f,
                                        animationSpec = tween(200)
                                    ) + fadeOut(animationSpec = tween(180))
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)
                            ) {
                                composable<HubRoute> {
                                    val activeGhostCount = ghostTokens.count {
                                        !it.isRevoked && System.currentTimeMillis() < it.expiresAt
                                    }
                                    HomeControlHubScreen(
                                        personas = personas,
                                        activePersona = activePersona,
                                        clipboardStatus = clipboardStatus,
                                        settings = settings,
                                        didFingerprint = viewModel.didFingerprint,
                                        activeGhostCount = activeGhostCount,
                                        onSelectPersona = viewModel::activatePersona,
                                        onOpenQrModal = { viewModel.setQrModalVisible(true) },
                                        onOpenNfcModal = { viewModel.setNfcModalVisible(true) },
                                        onToggleClipboardShield = viewModel::toggleClipboardShield,
                                        onInspectClipboard = viewModel::inspectClipboardNow,
                                        onTestClipboardShield = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                viewModel.suppressAutoLockOnce()
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                viewModel.testClipboardShieldWithSecret("482910")
                                            }
                                        },
                                        onWipeClipboardNow = viewModel::wipeClipboardNow,
                                        onPickPhoto = {
                                            viewModel.suppressAutoLockOnce()
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onPickDocument = {
                                            viewModel.suppressAutoLockOnce()
                                            documentPickerLauncher.launch(arrayOf("application/pdf"))
                                        },
                                        onCleanUrlSubmitted = viewModel::interceptTextOrUrl,
                                        onDismissTip = viewModel::dismissHomeTip,
                                        onOpenVault = { navigateToTab(GhostSharesRoute) },
                                        onToggleThemeMode = viewModel::toggleThemeMode,
                                        onOpenSettings = { navController.navigate(SettingsRoute) }
                                    )
                                }

                                composable<ProfilesRoute> {
                                    IdentityProfilesScreen(
                                        personas = personas,
                                        auditLogs = auditLogs,
                                        ledgerVerification = ledgerVerification,
                                        onActivatePersona = viewModel::activatePersona,
                                        onToggleFieldExposure = viewModel::toggleFieldExposure,
                                        onCreatePersona = viewModel::createPersona,
                                        onUpsertField = viewModel::upsertField,
                                        onDeleteField = viewModel::deleteField,
                                        onCopyFieldShielded = viewModel::copyFieldWithShield,
                                        onVerifyLedger = viewModel::refreshLedgerVerification
                                    )
                                }

                                composable<GhostSharesRoute> {
                                    ActiveSharesKillSwitchScreen(
                                        ghostTokens = ghostTokens,
                                        p2pState = p2pState,
                                        activeGhostViewer = activeGhostViewer,
                                        onCreateGhostNote = viewModel::createQuickGhostNote,
                                        onBroadcastPersonaP2p = viewModel::broadcastActivePersonaP2p,
                                        onStartNearbyReceive = viewModel::startNearbyReceive,
                                        onStopNearbyP2p = viewModel::stopNearbyP2p,
                                        onOpenGhostViewer = viewModel::openGhostPayloadViewer,
                                        onCloseGhostViewer = viewModel::closeGhostPayloadViewer,
                                        onRevokeToken = viewModel::revokeGhostToken,
                                        onDeleteRecord = viewModel::deleteGhostRecord,
                                        onOpenSettings = { navController.navigate(SettingsRoute) }
                                    )
                                }

                                composable<SettingsRoute> {
                                    SecuritySettingsScreen(
                                        settings = settings,
                                        didFingerprint = viewModel.didFingerprint,
                                        cacheBytes = cacheBytes,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onSetOrUpdatePassword = viewModel::setOrUpdateVaultPassword,
                                        onRemovePassword = viewModel::removeVaultPassword,
                                        onPurgeCacheNow = viewModel::purgeAllCachesNow,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    // Clean 3-tab Bottom Bar matching mockup: Home, Identities, Vault
                    AnimatedVisibility(
                        visible = !useRail && !isOnSettings,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        VedaXBottomBar(
                            tabs = tabs,
                            isSelected = { tab -> currentDestination?.hasRoute(tab.route::class) == true },
                            onSelectTab = { tab -> navigateToTab(tab.route) }
                        )
                    }
                }
            }
        }

        // Dynamic QR Handshake Modal
        if (showQrModal && activePersona != null) {
            DynamicQrHandshakeModal(
                persona = activePersona!!,
                qrBitmap = qrBitmap,
                qrMode = qrMode,
                payloadPreview = qrPayloadPreview,
                onModeChange = viewModel::setQrMode,
                onToggleField = viewModel::toggleFieldExposure,
                onCopyPayload = { payload -> viewModel.copyFieldWithShield("QR Handshake", payload) },
                onDismiss = { viewModel.setQrModalVisible(false) }
            )
        }

        // NFC HCE Broadcast Modal
        if (showNfcModal && activePersona != null) {
            NfcBroadcastModal(
                persona = activePersona!!,
                lastTapTimestamp = nfcLastTap,
                onDismiss = { viewModel.setNfcModalVisible(false) }
            )
        }

        // Clean & Share Studio Modal
        ShareInterceptorModal(
            session = sanitizationSession,
            activePersona = activePersona,
            onToggleOcrBox = viewModel::toggleOcrBox,
            onCycleOcrStyle = viewModel::cycleOcrBoxStyle,
            onSetAllOcrRedacted = viewModel::setAllOcrBoxesRedacted,
            onUpdateOptions = viewModel::updateSessionOptions,
            onCopyCleanUrl = { clean -> viewModel.copyFieldWithShield("Clean URL", clean) },
            onCleanAndForward = { sendViaP2p ->
                viewModel.executeCleanAndForward(sendViaP2p) { chooserIntent ->
                    viewModel.suppressAutoLockOnce()
                    context.startActivity(chooserIntent)
                }
            },
            onDismiss = viewModel::dismissSanitizationSession
        )
    }
}

@Composable
private fun VedaXBottomBar(
    tabs: List<NavTabItem<out Any>>,
    isSelected: (NavTabItem<out Any>) -> Boolean,
    onSelectTab: (NavTabItem<out Any>) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VedaXThemeColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.dockBackground,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = palette.dockBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = isSelected(tab)
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "bottom_tab_spring"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) palette.dockSelectedContent else palette.dockUnselectedContent,
                        animationSpec = tween(200),
                        label = "bottom_tab_tint"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .scale(scale)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(vertical = 4.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(if (selected) palette.dockActivePill else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
