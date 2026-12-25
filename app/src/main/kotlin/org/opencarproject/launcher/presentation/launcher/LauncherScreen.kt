package org.opencarproject.launcher.presentation.launcher

import org.opencarproject.launcher.presentation.common.rememberAmbientFloat
import org.opencarproject.launcher.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import org.opencarproject.launcher.core.util.requestUninstall
import org.opencarproject.launcher.presentation.common.AmbientClockEffect
import org.opencarproject.launcher.presentation.common.MotionGlowOverlay
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.opencarproject.launcher.core.model.AppMenuStyle
import org.opencarproject.launcher.core.model.BackgroundStyle
import org.opencarproject.launcher.core.model.CatalogItem
import org.opencarproject.launcher.core.model.MotionSource
import org.opencarproject.launcher.core.model.CatalogItemKind
import org.opencarproject.launcher.core.model.DockElement
import org.opencarproject.launcher.core.model.DockSide
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.model.LayoutDefinition
import org.opencarproject.launcher.core.model.LayoutMode
import org.opencarproject.launcher.core.model.TemperatureUnit
import org.opencarproject.launcher.core.model.WeatherPosition
import org.opencarproject.launcher.core.pure.IslandGap
import org.opencarproject.launcher.core.pure.RestModePolicy
import org.opencarproject.launcher.core.pure.SpeedUnits
import org.opencarproject.launcher.core.pure.TripStatsTracker
import org.opencarproject.launcher.core.model.PanelState
import org.opencarproject.launcher.core.ui.theme.Dimens
import org.opencarproject.launcher.data.widget.LauncherAppWidgetHost
import org.opencarproject.launcher.presentation.common.ClockText
import org.opencarproject.launcher.presentation.common.DockFavorites
import org.opencarproject.launcher.presentation.common.slotWidth
import org.opencarproject.launcher.presentation.common.SpeedScene
import org.opencarproject.launcher.presentation.common.StandaloneSpeedometer
import org.opencarproject.launcher.presentation.common.WeatherIndicator
import org.opencarproject.launcher.presentation.common.rememberVehicleSpeed
import org.opencarproject.launcher.presentation.overlay.CarOverlayHud
import org.opencarproject.launcher.data.source.LauncherNotificationListener
import org.opencarproject.launcher.data.source.MediaSessionSource
import org.opencarproject.launcher.presentation.drawer.AppDrawerSheet
import org.opencarproject.launcher.presentation.drawer.AppsPage
import org.opencarproject.launcher.presentation.grid.LocalModuleShape
import org.opencarproject.launcher.presentation.grid.LocalShowAppLabels
import org.opencarproject.launcher.presentation.grid.moduleShapeOf
import org.opencarproject.launcher.presentation.grid.WidgetGrid
import org.opencarproject.launcher.presentation.picker.WidgetPickerPanel
import org.opencarproject.launcher.presentation.settings.SettingsSheet
import org.opencarproject.launcher.presentation.widget.NotificationIsland
import org.opencarproject.launcher.presentation.widget.ClimateBar
import org.opencarproject.launcher.presentation.widget.ClimateOverlay
import org.opencarproject.launcher.data.source.ClimateSource
import org.opencarproject.launcher.presentation.restmode.RestModeScreen
import org.opencarproject.launcher.presentation.voice.VoiceMicButton
import org.opencarproject.launcher.presentation.voice.VoiceStatusBanner
import org.opencarproject.launcher.presentation.voice.WelcomeAssistantOrb
import org.opencarproject.launcher.presentation.widget.navigateToDestination
import org.opencarproject.launcher.presentation.widget.openNavigationApp
import org.opencarproject.launcher.presentation.widget.openNavigationAppFullscreen
import org.opencarproject.launcher.voice.VoiceCommandController
import org.opencarproject.launcher.voice.VoicePhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Root screen of the launcher with native Material 3 components (Scaffold + top bar
 * with `FilledTonalIconButton`), grid and picker panel.
 */
@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    widgetHost: LauncherAppWidgetHost?,
    initialSettingsOpen: Boolean = false,
    voiceTrigger: Int = 0,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(initialSettingsOpen) }
    // "Test" in settings: the sheet steps aside while the glow plays its demo, then comes back.
    var glowDemo by remember { mutableStateOf(false) }
    val settingsScroll = rememberScrollState()
    // Free width between the top bar's side elements: the island never grows past it.
    var islandMaxWidth by remember { mutableStateOf(Dp.Unspecified) }
    // Side of the bar a shortcut is being added to (null = picker closed).
    var dockPickerSide by remember { mutableStateOf<DockSide?>(null) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gridError by viewModel.gridError.collectAsStateWithLifecycle()
    val restModeActive by viewModel.restModeActive.collectAsStateWithLifecycle()
    val activeNavigation by LauncherNotificationListener.navigation.collectAsStateWithLifecycle()
    // The media session is always observed: the island announces song changes even if the
    // player card is not on the home screen.
    val appContext = LocalContext.current
    DisposableEffect(appContext) {
        MediaSessionSource.start(appContext)
        onDispose { MediaSessionSource.stop() }
    }

    val latestSettings by rememberUpdatedState(settings)
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val markActivity = { lastInteractionMs = System.currentTimeMillis() }

    val voiceController = remember(appContext) {
        VoiceCommandController(
            context = appContext,
            settingsProvider = { latestSettings },
            onEnterRestMode = viewModel::enterRestMode,
            onExitRestMode = {
                markActivity()
                viewModel.exitRestMode()
            },
            onUserActivity = markActivity,
        )
    }
    DisposableEffect(voiceController) {
        onDispose { voiceController.destroy() }
    }
    val voiceState by voiceController.state.collectAsStateWithLifecycle()

    // Trigger voice listening when returning from CarOverlayHud's microphone orb.
    var lastHandledVoiceTrigger by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(voiceTrigger) {
        if (voiceTrigger > lastHandledVoiceTrigger) {
            lastHandledVoiceTrigger = voiceTrigger
            if (voiceController.hasAudioPermission()) {
                voiceController.startListening()
            }
        }
    }

    // Wake up default music player once per session when autoOpenMusicApp is enabled.
    var autoMusicAttempted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(settings.autoOpenMusicApp, settings.defaultMusicApp) {
        if (!autoMusicAttempted && settings.autoOpenMusicApp && settings.defaultMusicApp.isNotBlank()) {
            autoMusicAttempted = true
            wakeMusicApp(appContext, settings.defaultMusicApp)
        }
    }

    // Show the light-blue voice greeting orb once per session if enabled.
    var welcomeOrbShownOnce by rememberSaveable { mutableStateOf(false) }
    var welcomeOrbVisible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(settings.voiceGreetingOnStart) {
        if (!welcomeOrbShownOnce && settings.voiceGreetingOnStart && !initialSettingsOpen) {
            welcomeOrbShownOnce = true
            welcomeOrbVisible = true
        }
    }

    // In-memory trip stats tracker fed by the active vehicle speed source.
    val tripTracker = remember { TripStatsTracker() }
    val vehicleSpeed = rememberVehicleSpeed(settings.speedSource)
    var tripSnapshot by remember { mutableStateOf(tripTracker.snapshot(System.currentTimeMillis())) }
    LaunchedEffect(vehicleSpeed.rawKmh) {
        tripSnapshot = tripTracker.recordSpeed(vehicleSpeed.rawKmh, System.currentTimeMillis())
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            tripSnapshot = tripTracker.snapshot(System.currentTimeMillis())
        }
    }

    val hasModalOpen = settingsOpen || drawerOpen || dockPickerSide != null || state.panelState == PanelState.OPEN || welcomeOrbVisible
    val canAutoRest = RestModePolicy.shouldScheduleAutoRest(
        autoRestEnabled = settings.autoRestMode,
        isRestModeActive = restModeActive,
        isNavigating = activeNavigation != null,
        isEditing = state.layoutMode == LayoutMode.EDIT,
        hasModalOpen = hasModalOpen,
        isVoiceBusy = voiceState.phase != VoicePhase.IDLE,
    )
    LaunchedEffect(canAutoRest) {
        if (canAutoRest) lastInteractionMs = System.currentTimeMillis()
    }
    LaunchedEffect(canAutoRest, lastInteractionMs, settings.restModeTimeoutMinutes) {
        if (!canAutoRest) return@LaunchedEffect
        while (true) {
            val waitMs = RestModePolicy.remainingDelayMs(
                lastInteractionMs = lastInteractionMs,
                nowMs = System.currentTimeMillis(),
                timeoutMinutes = settings.restModeTimeoutMinutes,
            )
            if (waitMs <= 0L) {
                viewModel.enterRestMode()
                break
            }
            delay(waitMs)
        }
    }

    // Permissions at startup in a single request (Android doesn't allow two dialogs at once):
    // phone state (4G/5G in the signal) and approximate location (dock weather).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { /* cada módulo re-evalúa su permiso al volver (rememberOnResume) */ }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val missing = STARTUP_PERMISSIONS.filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    // On the home screen "back" does nothing: without this Android sends the launcher to the background and
    // reveals the previous app. It is registered first so the following ones (editing, apps page)
    // take priority when they apply.
    BackHandler(enabled = true) { }
    // "Back" ends editing.
    BackHandler(enabled = state.layoutMode == LayoutMode.EDIT) { viewModel.toggleEditMode() }

    // Decorative loops tick together on one low-rate clock (see AmbientClock).
    AmbientClockEffect(smooth = settings.smoothAnimations)

    if (settings.matteTheme) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    } else {
        LauncherBackground(settings.background, particles = settings.gradientParticles)
    }
    Scaffold(
        containerColor = if (settings.matteTheme) {
            Color.Transparent
        } else if (settings.background == BackgroundStyle.SOLID) {
            settings.backgroundColor?.let(::Color) ?: MaterialTheme.colorScheme.surface
        } else {
            Color.Transparent
        },
        // With a transparent background Material doesn't know which content color to use: it is set to the theme's.
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { padding ->
        val swipeMenu = settings.appMenuStyle == AppMenuStyle.SWIPE_PAGE
        val pagerState = rememberPagerState(initialPage = HOME_PAGE) { 2 }
        val scope = rememberCoroutineScope()
        val apps = remember(state.catalog) { state.catalog.filter { it.kind == CatalogItemKind.APP } }
        val launchFromMenu = { app: CatalogItem ->
            viewModel.onLaunchApp(app.key)
            drawerOpen = false
            // When returning to the launcher, the home screen is shown, not the list.
            scope.launch { pagerState.scrollToPage(HOME_PAGE) }
            Unit
        }
        val openApps: () -> Unit = {
            if (swipeMenu) scope.launch { pagerState.animateScrollToPage(APPS_PAGE) } else drawerOpen = true
        }
        LaunchedEffect(swipeMenu) { pagerState.scrollToPage(HOME_PAGE) }
        // Home button: closes sheets and returns to the home-screen page.
        LaunchedEffect(Unit) {
            viewModel.homePressed.collect {
                drawerOpen = false
                settingsOpen = false
                if (pagerState.currentPage != HOME_PAGE) pagerState.animateScrollToPage(HOME_PAGE)
            }
        }
        LaunchedEffect(viewModel) {
            viewModel.openSettingsRequest.collect {
                settingsOpen = true
            }
        }
        BackHandler(enabled = swipeMenu && pagerState.currentPage == APPS_PAGE) {
            scope.launch { pagerState.animateScrollToPage(HOME_PAGE) }
        }

        val openNavApp: () -> Unit = {
            context.openNavigationApp(
                packageName = settings.defaultNavigationApp.ifBlank { null },
                splitMode = settings.splitScreenMode,
            )
        }
        val launchHudMode: () -> Unit = {
            if (CarOverlayHud.canDraw(context)) {
                val ok = CarOverlayHud.show(context, settings)
                if (ok) {
                    context.openNavigationAppFullscreen(settings.defaultNavigationApp)
                }
            } else {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.hud_overlay_permission),
                    android.widget.Toast.LENGTH_LONG,
                ).show()
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        }
        val openMusicApp: () -> Unit = {
            val pkg = settings.defaultMusicApp.ifBlank { "com.spotify.music" }
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                runCatching { context.startActivity(launch) }
            }
        }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            lastInteractionMs = System.currentTimeMillis()
                        }
                    }
                },
        ) {
            val showLeftRail = maxWidth >= 520.dp
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Dimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(if (showLeftRail) 10.dp else 0.dp),
            ) {
                if (showLeftRail) {
                    CockpitLeftRail(
                        onHome = {
                            drawerOpen = false
                            settingsOpen = false
                            if (pagerState.currentPage != HOME_PAGE) {
                                scope.launch { pagerState.animateScrollToPage(HOME_PAGE) }
                            }
                        },
                        onMap = openNavApp,
                        onHud = launchHudMode,
                        onMusic = openMusicApp,
                        onRest = viewModel::enterRestMode,
                        onSettings = { settingsOpen = true },
                    )
                }

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    val shown = { element: DockElement -> element !in settings.hiddenElements }
                    // Top bar: Weather on the left, circular Navigation button + HUD/Home on the right.
                    TopBar(
                        layoutMode = state.layoutMode,
                        showWeather = shown(DockElement.WEATHER),
                        weatherPosition = settings.weatherPosition,
                        settings = settings,
                        temperatureUnit = settings.temperatureUnit,
                        onToggleEdit = viewModel::toggleEditMode,
                        onAdd = viewModel::openPanel,
                        onOpenMaps = openNavApp,
                        onOpenHud = launchHudMode,
                        onGoHome = {
                            val home = settings.homeAddress.trim()
                            if (home.isNotEmpty()) {
                                context.navigateToDestination(
                                    destination = home,
                                    splitMode = settings.splitScreenMode,
                                    preferredPackage = settings.defaultNavigationApp,
                                )
                            } else {
                                settingsOpen = true
                            }
                        },
                        onCenterGap = { islandMaxWidth = it },
                    )

                    if (showLeftRail && state.layoutMode == LayoutMode.NORMAL) {
                        TripStatsHeaderStrip(
                            snapshot = tripSnapshot,
                            onReset = {
                                tripTracker.reset(System.currentTimeMillis())
                                tripSnapshot = tripTracker.snapshot(System.currentTimeMillis())
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        )
                    }

                    // Only the middle content slides: with the "page to the right" menu, swiping
                    // left shifts the cards and brings in the app list; the
                    // top and bottom bars stay fixed. Without that mode (or while editing) it doesn't slide.
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = swipeMenu && state.layoutMode == LayoutMode.NORMAL,
                        // Swiping a fifth (not half) is enough to change pages: short
                        // gestures while driving.
                        flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapPositionalThreshold = 0.2f),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) { page ->
                        if (page == APPS_PAGE) {
                            if (swipeMenu) {
                                AppsPage(
                                    apps = apps,
                                    onLaunch = launchFromMenu,
                                    iconScale = settings.menuIconScale,
                                    onUninstall = { context.requestUninstall(it.packageName) },
                                    onBack = { scope.launch { pagerState.animateScrollToPage(HOME_PAGE) } },
                                )
                            }
                        } else {
                            val moduleShape = remember(settings.moduleShape, settings.moduleCornerDp) {
                                moduleShapeOf(settings.moduleShape, settings.moduleCornerDp)
                            }
                            CompositionLocalProvider(
                                LocalShowAppLabels provides settings.showAppLabels,
                                LocalModuleShape provides moduleShape,
                            ) {
                                WidgetGrid(state = state, widgetHost = widgetHost, viewModel = viewModel)
                            }
                        }
                    }
                    // Adaptive automotive bottom dock: never overlaps in 25%, 50%, or 100% widths.
                    val density = LocalDensity.current
                    val editing = state.layoutMode == LayoutMode.EDIT
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        BoxWithConstraints(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            val dockW = maxWidth
                            val isSplitWidth = dockW < 540.dp
                            val isUltraNarrow = dockW < 300.dp
                            val compactMic = dockW < 390.dp
                            val btnSize = when {
                                dockW < 280.dp -> 44.dp
                                isSplitWidth -> 48.dp
                                else -> 52.dp
                            }
                            val gap = if (dockW < 280.dp) 4.dp else 8.dp

                            fun capacity(reservedDp: Dp): Int {
                                if (isSplitWidth) return 0
                                val freePx = with(density) { (dockW - reservedDp).toPx() }
                                val slotPx = with(density) { settings.dockIconSize.slotWidth().toPx() }
                                return (freePx / 2f / slotPx).toInt().coerceAtLeast(0)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                ) {
                                    DockItem(shown(DockElement.CLOCK) && !isUltraNarrow) {
                                        ClockText(timeFormat = settings.timeFormat)
                                    }
                                    DockItem(shown(DockElement.APPS)) {
                                        FilledTonalIconButton(
                                            onClick = openApps,
                                            modifier = Modifier.size(btnSize),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Apps,
                                                contentDescription = stringResource(R.string.apps_title),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    // Always-visible 3-zone CarPlay HUD launcher button (even with SpeedScene active)
                                    Surface(
                                        onClick = launchHudMode,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                        modifier = Modifier.size(btnSize),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Layers,
                                                contentDescription = stringResource(R.string.hud_overlay_open_desc),
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    if (!isSplitWidth) {
                                        DockFavorites(
                                            apps = settings.dockLeftApps,
                                            capacity = capacity(380.dp),
                                            size = settings.dockIconSize,
                                            editing = editing,
                                            plusFirst = false,
                                            onLaunch = viewModel::onLaunchApp,
                                            onRemove = { viewModel.onDockAppRemove(DockSide.LEFT, it) },
                                            onAdd = { dockPickerSide = DockSide.LEFT },
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = shown(DockElement.ASSISTANT),
                                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                                    exit = fadeOut() + scaleOut(targetScale = 0.9f),
                                ) {
                                    VoiceMicButton(
                                        controller = voiceController,
                                        voiceState = voiceState,
                                        compact = compactMic,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                ) {
                                    if (!isSplitWidth) {
                                        DockFavorites(
                                            apps = settings.dockRightApps,
                                            capacity = capacity(380.dp),
                                            size = settings.dockIconSize,
                                            editing = editing,
                                            plusFirst = true,
                                            onLaunch = viewModel::onLaunchApp,
                                            onRemove = { viewModel.onDockAppRemove(DockSide.RIGHT, it) },
                                            onAdd = { dockPickerSide = DockSide.RIGHT },
                                        )
                                    }
                                    if (!showLeftRail) {
                                        FilledTonalIconButton(
                                            onClick = viewModel::enterRestMode,
                                            modifier = Modifier.size(btnSize),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Bedtime,
                                                contentDescription = stringResource(R.string.rest_mode_button),
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        FilledTonalIconButton(
                                            onClick = { settingsOpen = true },
                                            modifier = Modifier.size(btnSize),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Settings,
                                                contentDescription = stringResource(R.string.settings_title),
                                                modifier = Modifier.size(23.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Notification island at top center (above everything except the sheets).
            NotificationIsland(Modifier.align(Alignment.TopCenter).padding(top = 8.dp), maxWidth = islandMaxWidth)

            if (!restModeActive) {
                VoiceStatusBanner(
                    voiceState = voiceState,
                    onDismiss = voiceController::dismissBanner,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp),
                )
            }

            // The launcher's own climate popup, just above the dock (unless it floats over every app).
            val climateFloating by ClimateOverlay.active.collectAsStateWithLifecycle()
            if (settings.climateBar && !climateFloating) ClimateBar(Modifier.align(Alignment.BottomCenter).padding(bottom = 104.dp))

            if (settingsOpen) {
                val nativeAcPopup by remember(context) { ClimateSource.nativePopup(context) }.collectAsStateWithLifecycle(null)
                SettingsSheet(
                    settings = settings,
                    // Settings are in visible cells; the layout uses half cells.
                    grid = state.grid.copy(columns = state.grid.columns / LayoutDefinition.COLUMN_SCALE),
                    gridError = gridError,
                    onChange = viewModel::onSettingsChange,
                    onWeatherPositionChange = viewModel::onWeatherPositionChange,
                    onSpeedSceneChange = viewModel::onSpeedSceneChange,
                    onRocketKmhChange = viewModel::onRocketKmhChange,
                    onUiScaleChange = viewModel::onUiScaleChange,
                    onMenuIconScaleChange = viewModel::onMenuIconScaleChange,
                    onMotionGlowSensitivityChange = viewModel::onMotionGlowSensitivityChange,
                    onMotionGlowSmoothnessChange = viewModel::onMotionGlowSmoothnessChange,
                    onMotionGlowTest = {
                        settingsOpen = false
                        glowDemo = true
                    },
                    onElementVisibilityChange = viewModel::onElementVisibilityChange,
                    onGridChange = { viewModel.onGridChange(it.copy(columns = it.columns * LayoutDefinition.COLUMN_SCALE)) },
                    onDismiss = { settingsOpen = false },
                    nativeAcPopup = nativeAcPopup,
                    onNativeAcPopupChange = { show ->
                        ClimateSource.setNativePopup(context, show)
                        viewModel.onSettingsChange { it.copy(hideNativeAcPopup = !show) }
                    },
                    onTtsSpeechRateChange = viewModel::onTtsSpeechRateChange,
                    onRestModeTimeoutChange = viewModel::onRestModeTimeoutChange,
                    scrollState = settingsScroll,
                )
            }

            dockPickerSide?.let { side ->
                AppDrawerSheet(
                    apps = apps,
                    iconScale = settings.menuIconScale,
                    title = stringResource(if (side == DockSide.LEFT) R.string.dock_add_left else R.string.dock_add_right),
                    onLaunch = {
                        viewModel.onDockAppAdd(side, it.key)
                        dockPickerSide = null
                    },
                    onDismiss = { dockPickerSide = null },
                )
            }

            if (!swipeMenu && drawerOpen) {
                AppDrawerSheet(
                    apps = apps,
                    onLaunch = launchFromMenu,
                    onDismiss = { drawerOpen = false },
                    iconScale = settings.menuIconScale,
                    onUninstall = { context.requestUninstall(it.packageName) },
                )
            }

            AnimatedVisibility(
                visible = state.panelState == PanelState.OPEN,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                WidgetPickerPanel(
                    catalog = state.catalog,
                    onSelect = viewModel::onAddItem,
                    onClose = viewModel::closePanel,
                )
            }
        }
    }
    // Over everything (true screen edges, not the Scaffold's inset box) but above an opaque
    // navigation bar/taskbar, which would hide the braking glow; draw-only.
    if (settings.motionGlow || glowDemo) {
        MotionGlowOverlay(
            sensitivity = settings.motionGlowSensitivity,
            smoothness = settings.motionGlowSmoothness,
            useSensors = settings.motionSource == MotionSource.SENSORS_AND_GPS,
            color = settings.motionGlowColor.argb?.let(::Color) ?: MaterialTheme.colorScheme.primary,
            demo = glowDemo,
            onDemoEnd = {
                glowDemo = false
                settingsOpen = true
            },
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        )
    }

    AnimatedVisibility(
        visible = welcomeOrbVisible && !restModeActive && !settingsOpen,
        enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.96f),
    ) {
        WelcomeAssistantOrb(
            voiceController = voiceController,
            voiceState = voiceState,
            onDismiss = {
                markActivity()
                welcomeOrbVisible = false
            },
        )
    }

    AnimatedVisibility(
        visible = restModeActive,
        enter = fadeIn(tween(350)),
        exit = fadeOut(tween(250)),
    ) {
        RestModeScreen(
            timeFormat = settings.timeFormat,
            temperatureUnit = settings.temperatureUnit,
            voiceController = voiceController,
            voiceState = voiceState,
            onExit = {
                markActivity()
                viewModel.exitRestMode()
            },
        )
    }
}

/**
 * Top bar: weather on the left, center or right (configurable); ✓ and + on the
 * right only while editing (entered via long press). The island appears above, centered.
 */
@Composable
private fun TopBar(
    layoutMode: LayoutMode,
    showWeather: Boolean,
    weatherPosition: WeatherPosition,
    settings: LauncherSettings,
    temperatureUnit: TemperatureUnit,
    onToggleEdit: () -> Unit,
    onAdd: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenHud: () -> Unit,
    onGoHome: () -> Unit,
    onCenterGap: (Dp) -> Unit,
) {
    // Bounds of the side elements (root x), so the island stays in the free middle.
    val sides = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var center by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    fun Modifier.side(key: String) = onGloballyPositioned { sides[key] = it.boundsInRoot().let { b -> b.left to b.right } }
    val gap = IslandGap.width(center, sides.values, with(density) { 8.dp.toPx() })
    val gapDp = gap?.let { with(density) { it.toDp() } } ?: Dp.Unspecified
    LaunchedEffect(gapDp) { onCenterGap(gapDp) }
    // Without the bar (collapsed), nothing limits the island.
    DisposableEffect(Unit) { onDispose { onCenterGap(Dp.Unspecified) } }

    val useAdaptiveQuickBar = layoutMode == LayoutMode.NORMAL && !settings.speedScene && !settings.showSpeedDial
    if (useAdaptiveQuickBar) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(bottom = Dimens.ScreenPadding)
                .onGloballyPositioned { center = it.boundsInRoot().center.x },
        ) {
            val narrowBar = maxWidth < 330.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
                    if (showWeather) {
                        WeatherIndicator(unit = temperatureUnit)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (narrowBar) 6.dp else 8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenHud,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = stringResource(R.string.hud_overlay_open_desc),
                            modifier = Modifier.size(18.dp),
                        )
                        if (!narrowBar) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.hud_overlay_button),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                    if (!narrowBar) {
                        FilledTonalButton(
                            onClick = onGoHome,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.heightIn(min = 44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.nav_quick_home),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = onGoHome,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = stringResource(R.string.nav_quick_home),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    // Default circular navigation button top-right
                    Surface(
                        onClick = onOpenMaps,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = stringResource(R.string.nav_circle_desc),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        // Same bottom margin as top (ScreenPadding), so the weather is centered between edge and cards.
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(bottom = Dimens.ScreenPadding)
            .onGloballyPositioned { center = it.boundsInRoot().center.x },
        contentAlignment = Alignment.Center,
    ) {
        // On the right, it shifts while editing so it doesn't sit under ✓ and +.
        val editEndPadding by animateDpAsState(
            if (weatherPosition == WeatherPosition.RIGHT && layoutMode == LayoutMode.EDIT) 120.dp else 0.dp,
            label = "weatherPad",
        )
        AnimatedVisibility(
            showWeather,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(
                    when (weatherPosition) {
                        WeatherPosition.LEFT -> Alignment.CenterStart
                        WeatherPosition.CENTER -> Alignment.Center
                        WeatherPosition.RIGHT -> Alignment.CenterEnd
                    },
                )
                .padding(horizontal = 8.dp)
                .padding(end = editEndPadding)
                .side("weather"),
        ) {
            WeatherIndicator(unit = temperatureUnit)
        }
        // Speed scene on the side opposite the weather (never when the weather is centered).
        val sceneOnRight = weatherPosition == WeatherPosition.LEFT
        val sceneEndPadding by animateDpAsState(
            if (sceneOnRight && layoutMode == LayoutMode.EDIT) 120.dp else 0.dp,
            label = "scenePad",
        )
        // Without the scene, the speedometer goes alone on that same side (on the right if the weather is centered).
        val dialOnRight = weatherPosition != WeatherPosition.RIGHT
        val dialEndPadding by animateDpAsState(
            if (dialOnRight && layoutMode == LayoutMode.EDIT) 120.dp else 0.dp,
            label = "dialPad",
        )
        AnimatedVisibility(
            visible = !settings.speedScene && settings.showSpeedDial,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier
                .align(if (dialOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 8.dp)
                .padding(end = dialEndPadding)
                .side("dial"),
        ) {
            StandaloneSpeedometer(
                style = settings.speedDialStyle,
                source = settings.speedSource,
                rocketKmh = settings.rocketKmh,
                mph = SpeedUnits.usesMph(settings.speedUnit, androidx.compose.ui.text.intl.Locale.current.region),
            )
        }
        AnimatedVisibility(
            visible = settings.speedScene && weatherPosition != WeatherPosition.CENTER,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (sceneOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 8.dp)
                .padding(end = sceneEndPadding)
                .side("scene"),
        ) {
            SpeedScene(
                source = settings.speedSource,
                rocketKmh = settings.rocketKmh,
                vehicle = settings.vehicleShape,
                color = Color(settings.vehicleColor.argb),
                theme = settings.sceneTheme,
                showDial = settings.showSpeedDial,
                dialStyle = settings.speedDialStyle,
                mph = SpeedUnits.usesMph(settings.speedUnit, androidx.compose.ui.text.intl.Locale.current.region),
            )
        }
        AnimatedVisibility(
            visible = layoutMode == LayoutMode.NORMAL && !settings.speedScene && !settings.showSpeedDial,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).side("quickNav"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onOpenMaps,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.nav_quick_maps),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                FilledTonalButton(
                    onClick = onGoHome,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.nav_quick_home),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = layoutMode == LayoutMode.EDIT,
            enter = fadeIn() + slideInHorizontally { it / 2 },
            exit = fadeOut() + slideOutHorizontally { it / 2 },
            modifier = Modifier.align(Alignment.CenterEnd).side("edit"),
        ) {
            Row {
                FilledTonalIconButton(onClick = onToggleEdit) {
                    Icon(imageVector = Icons.Rounded.Check, contentDescription = stringResource(R.string.edit_done))
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(onClick = onAdd) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = stringResource(R.string.add))
                }
            }
        }
    }
}

private val STARTUP_PERMISSIONS = listOf(
    Manifest.permission.READ_PHONE_STATE,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/** Dock item that enters/exits by collapsing horizontally: neighbors adjust on their own. */
@Composable
private fun DockItem(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) { content() }
    }
}

/** Horizontal pager pages: the apps to the right of the home screen. */
private const val HOME_PAGE = 0
private const val APPS_PAGE = 1

/**
 * Background layer behind everything: animated gradient (theme and accent tones) or, with the
 * system wallpaper, faint scrims top and bottom so bars and text are legible over the photo.
 */
@Composable
private fun LauncherBackground(style: BackgroundStyle, particles: Boolean) {
    when (style) {
        BackgroundStyle.SOLID -> Unit
        BackgroundStyle.GRADIENT -> {
            val scheme = MaterialTheme.colorScheme
            val drift by rememberAmbientFloat(0f, 1f, 20_000, reverse = true)
            val c1 = scheme.surface
            val c2 = androidx.compose.ui.graphics.lerp(scheme.surface, scheme.primaryContainer, 0.75f)
            val c3 = androidx.compose.ui.graphics.lerp(scheme.surface, scheme.tertiaryContainer, 0.6f)
            val rise by rememberAmbientFloat(0f, 1f, 30_000)
            val glow = scheme.onSurface
            Box(
                Modifier.fillMaxSize().drawBehind {
                    drawRect(
                        Brush.linearGradient(
                            listOf(c2, c1, c3),
                            start = Offset(size.width * drift, 0f),
                            end = Offset(size.width * (1f - drift), size.height),
                        ),
                    )
                    // Light particles that rise slowly and twinkle (stable positions per index).
                    if (particles) for (i in 0 until PARTICLES) {
                        val seedX = particleHash(i, 1)
                        val speed = 0.4f + particleHash(i, 2) * 0.6f
                        val y = (1f - ((particleHash(i, 3) + rise * speed) % 1f)) * size.height
                        val x = seedX * size.width + kotlin.math.sin((rise * 6f + i) * 2f) * 12f
                        val twinkle = 0.5f + 0.5f * kotlin.math.sin(rise * 120f * speed + i)
                        val r = (1.5f + particleHash(i, 4) * 3.5f) * density
                        // Soft halo (radial gradient) + core.
                        drawCircle(
                            Brush.radialGradient(listOf(glow.copy(alpha = 0.18f * twinkle), Color.Transparent), center = Offset(x, y), radius = r * 4f),
                            radius = r * 4f,
                            center = Offset(x, y),
                        )
                        drawCircle(glow.copy(alpha = 0.25f + 0.35f * twinkle), radius = r, center = Offset(x, y))
                    }
                },
            )
        }
        // Scrim behind the bars in the theme's surface color: the bar text uses onSurface,
        // so it stays readable in light theme too (a black scrim made it dark on dark).
        BackgroundStyle.WALLPAPER -> {
            val scrim = MaterialTheme.colorScheme.surface
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to scrim.copy(alpha = 0.45f),
                        0.18f to Color.Transparent,
                        0.8f to Color.Transparent,
                        1f to scrim.copy(alpha = 0.55f),
                    ),
                ),
            )
        }
    }
}

private const val PARTICLES = 46

/** Stable pseudo-random 0..1 per index, so each particle keeps its trajectory. */
private fun particleHash(i: Int, seed: Int): Float {
    var x = i * 374761393 + seed * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0x7FFFFFFF) / 2147483647f
}

/** Wakes up the preferred music app in background using a media play key broadcast. */
private fun wakeMusicApp(context: android.content.Context, packageName: String) {
    if (MediaSessionSource.nowPlaying.value?.isPlaying == true) return
    val button = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(packageName)
    val receivers = context.packageManager.queryBroadcastReceivers(button, 0)
    if (receivers.isNotEmpty()) {
        for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            runCatching {
                context.sendBroadcast(
                    Intent(button).putExtra(
                        Intent.EXTRA_KEY_EVENT,
                        KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY),
                    ),
                )
            }
        }
    } else {
        MediaSessionSource.play(context)
    }
}

/** Matte DriveDeck-style vertical navigation rail shown on wide landscape screens. */
@Composable
private fun CockpitLeftRail(
    onHome: () -> Unit,
    onMap: () -> Unit,
    onHud: () -> Unit,
    onMusic: () -> Unit,
    onRest: () -> Unit,
    onSettings: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .width(72.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RailNavButton(Icons.Rounded.Home, stringResource(R.string.rail_home), selected = true, onClick = onHome)
                RailNavButton(Icons.Rounded.Map, stringResource(R.string.rail_map), onClick = onMap)
                RailNavButton(Icons.Rounded.Layers, stringResource(R.string.hud_overlay_button), onClick = onHud)
                RailNavButton(Icons.Rounded.MusicNote, stringResource(R.string.rail_music), onClick = onMusic)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RailNavButton(Icons.Rounded.Bedtime, stringResource(R.string.rail_rest), onClick = onRest)
                RailNavButton(Icons.Rounded.Settings, stringResource(R.string.rail_settings), onClick = onSettings)
            }
        }
    }
}

@Composable
private fun RailNavButton(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        contentColor = fg,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Compact live trip telemetry strip paired with the matte car illustration. */
@Composable
private fun TripStatsHeaderStrip(
    snapshot: org.opencarproject.launcher.core.pure.TripSnapshot,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.clickable(onClick = onReset),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.smartdrive_car_matte),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 88.dp, height = 46.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = snapshot.currentKmh.toInt().toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.trip_speed_unit),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                        maxLines = 1,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                TripStatMetric(
                    label = stringResource(R.string.trip_distance),
                    value = String.format(Locale.ROOT, "%.1f km", snapshot.distanceKm),
                )
                TripStatMetric(
                    label = stringResource(R.string.trip_time),
                    value = TripStatsTracker.formatElapsed(snapshot.elapsedMs),
                )
                TripStatMetric(
                    label = stringResource(R.string.trip_avg),
                    value = String.format(Locale.ROOT, "%.0f", snapshot.averageKmh),
                )
                TripStatMetric(
                    label = stringResource(R.string.trip_max),
                    value = String.format(Locale.ROOT, "%.0f", snapshot.maxKmh),
                )
            }
        }
    }
}

@Composable
private fun TripStatMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
