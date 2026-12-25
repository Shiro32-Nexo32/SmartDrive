package org.opencarproject.launcher.presentation.overlay

import android.annotation.SuppressLint
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.opencarproject.launcher.R
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.ui.theme.LauncherTheme
import org.opencarproject.launcher.core.util.appIcon
import org.opencarproject.launcher.core.util.dpInt
import org.opencarproject.launcher.data.source.LauncherNotificationListener
import org.opencarproject.launcher.data.source.MediaSessionSource
import org.opencarproject.launcher.data.source.NowPlaying
import org.opencarproject.launcher.presentation.LauncherActivity
import org.opencarproject.launcher.presentation.common.OverlayOwner
import org.opencarproject.launcher.presentation.common.localized
import org.opencarproject.launcher.presentation.widget.navigateToDestination
import org.opencarproject.launcher.presentation.widget.openNavigationAppFullscreen
import org.opencarproject.launcher.presentation.widget.readContent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CarPlay / Android Auto-style **3-zone floating cockpit frame** (`SYSTEM_ALERT_WINDOW`)
 * anchored strictly to the edges around the real full-screen navigation/media app:
 *
 * 1. **Left vertical rail** (`62.dp`): live clock, quick app shortcuts (Maps/Waze, Spotify,
 *    WhatsApp/YouTube, Settings) that launch full-screen *behind* the frame, plus Home & Close.
 * 2. **Right dashboard panel** (collapsible to a slim `32.dp` handle tab): quick-action circles
 *    (Home route, Voice mic, Collapse) + full Spotify/media card with large cover art, live
 *    progress bar, and `⏮ ⏸/▶ ⏭` controls.
 * 3. **Top transient notification banner** (detached when idle so Google Maps' search bar is
 *    never blocked): slides down for 3.5 s on incoming notifications while
 *    [org.opencarproject.launcher.whatsapp.WhatsAppReader] reads them aloud in memory.
 *
 * The entire **center area** has **zero overlay window**, so every pinch, drag, search, and
 * navigation gesture passes 100% straight through to real Google Maps / Waze / YouTube.
 */
private const val RIGHT_HANDLE_WIDTH_DP = 32

object CarOverlayHud {

    const val EXTRA_START_VOICE = "smartdrive_start_voice"

    private const val TAG = "SmartDrive.HUD"
    private const val LEFT_RAIL_WIDTH_DP = 62
    private const val RIGHT_PANEL_WIDTH_DP = 232
    private const val NOTIFICATION_SHOW_MS = 3_500L

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private val currentSettings = MutableStateFlow(LauncherSettings())
    private val rightCollapsed = MutableStateFlow(false)
    private val topNotif = MutableStateFlow<HudNotification?>(null)

    private var scope: CoroutineScope? = null
    private var notifDismissJob: Job? = null
    private var configListener: ComponentCallbacks? = null

    private var leftView: ComposeView? = null
    private var leftOwner: OverlayOwner? = null

    private var rightView: ComposeView? = null
    private var rightOwner: OverlayOwner? = null
    private var rightParams: WindowManager.LayoutParams? = null

    private var notifView: ComposeView? = null
    private var notifOwner: OverlayOwner? = null

    fun canDraw(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun show(context: Context, settings: LauncherSettings = currentSettings.value): Boolean {
        val app = context.applicationContext
        currentSettings.value = settings
        if (!canDraw(app)) return false
        if (_active.value) return true

        val wm = app.getSystemService(WindowManager::class.java) ?: return false
        val dm = app.resources.displayMetrics
        val isPortrait = dm.heightPixels > dm.widthPixels
        rightCollapsed.value = isPortrait

        MediaSessionSource.start(app)
        val localized = app.localized(settings.appLanguage)

        val leftOk = attachLeftRail(app, localized, wm)
        if (!leftOk) {
            MediaSessionSource.stop()
            return false
        }
        attachRightPanel(app, localized, wm)

        _active.value = true
        val callbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                val nowPortrait = newConfig.orientation == Configuration.ORIENTATION_PORTRAIT
                toggleRightCollapsed(app, wm, nowPortrait)
            }
            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = Unit
        }
        configListener = callbacks
        app.registerComponentCallbacks(callbacks)

        scope = MainScope().apply {
            launch {
                LauncherNotificationListener.posted.collectLatest { sbn ->
                    showNotificationBanner(app, localized, wm, sbn)
                }
            }
        }
        return true
    }

    fun hide(context: Context) {
        val app = context.applicationContext
        val wm = app.getSystemService(WindowManager::class.java)

        configListener?.let { runCatching { app.unregisterComponentCallbacks(it) } }
        configListener = null

        notifDismissJob?.cancel()
        notifDismissJob = null
        scope?.cancel()
        scope = null

        detachView(wm, notifView, notifOwner)
        notifView = null
        notifOwner = null
        topNotif.value = null

        detachView(wm, rightView, rightOwner)
        rightView = null
        rightOwner = null
        rightParams = null

        if (leftView != null) {
            detachView(wm, leftView, leftOwner)
            leftView = null
            leftOwner = null
            MediaSessionSource.stop()
        }
        _active.value = false
    }

    fun updateSettings(settings: LauncherSettings) {
        currentSettings.value = settings
    }

    private fun attachLeftRail(
        app: Context,
        localized: Context,
        wm: WindowManager,
    ): Boolean {
        val p = WindowManager.LayoutParams(
            app.dpInt(LEFT_RAIL_WIDTH_DP.toFloat()),
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            edgeFlags(),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val owner = OverlayOwner()
        val view = ComposeView(localized).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val latest by currentSettings.collectAsStateWithLifecycle()
                LauncherTheme(
                    themeMode = latest.themeMode,
                    accent = latest.accentColor,
                    matte = latest.matteTheme,
                ) {
                    LeftAppRail(
                        settings = latest,
                        onOpenPackage = { pkg -> launchPackageFullscreen(app, pkg) },
                        onOpenNav = { app.openNavigationAppFullscreen(latest.defaultNavigationApp) },
                        onOpenHome = { openSmartDrive(app, startVoice = false) },
                        onCloseHud = { hide(app) },
                    )
                }
            }
        }
        val result = runCatching { wm.addView(view, p) }
        if (result.isFailure) {
            val err = result.exceptionOrNull()
            Log.e(TAG, "Failed to attach left HUD rail", err)
            Toast.makeText(
                app,
                "HUD error: ${err?.javaClass?.simpleName}: ${err?.message.orEmpty()}",
                Toast.LENGTH_LONG,
            ).show()
            owner.destroy()
            return false
        }
        leftView = view
        leftOwner = owner
        owner.resume()
        return true
    }

    private fun attachRightPanel(
        app: Context,
        localized: Context,
        wm: WindowManager,
    ) {
        val expandedWidthPx = computeRightPanelWidthPx(app)
        val collapsed = rightCollapsed.value
        val p = WindowManager.LayoutParams(
            if (collapsed) app.dpInt(RIGHT_HANDLE_WIDTH_DP.toFloat()) else expandedWidthPx,
            if (collapsed) WindowManager.LayoutParams.WRAP_CONTENT else WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            edgeFlags(),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = if (collapsed) Gravity.CENTER_VERTICAL or Gravity.END else Gravity.TOP or Gravity.END
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        rightParams = p

        val owner = OverlayOwner()
        val view = ComposeView(localized).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val latest by currentSettings.collectAsStateWithLifecycle()
                val isCollapsed by rightCollapsed.collectAsStateWithLifecycle()
                LauncherTheme(
                    themeMode = latest.themeMode,
                    accent = latest.accentColor,
                    matte = latest.matteTheme,
                ) {
                    if (isCollapsed) {
                        CollapsedRightHandle(
                            onExpand = { toggleRightCollapsed(app, wm, false) },
                        )
                    } else {
                        RightCockpitPanel(
                            settings = latest,
                            onGoHome = {
                                val home = latest.homeAddress.trim()
                                if (home.isNotEmpty()) {
                                    app.navigateToDestination(
                                        destination = home,
                                        preferredPackage = latest.defaultNavigationApp,
                                    )
                                } else {
                                    openSmartDrive(app, startVoice = false)
                                }
                            },
                            onVoiceClick = { openSmartDrive(app, startVoice = true) },
                            onCollapse = { toggleRightCollapsed(app, wm, true) },
                            onOpenMusicApp = {
                                val pkg = latest.defaultMusicApp.ifBlank { "com.spotify.music" }
                                launchPackageFullscreen(app, pkg)
                            },
                        )
                    }
                }
            }
        }
        val result = runCatching { wm.addView(view, p) }
        if (result.isFailure) {
            val err = result.exceptionOrNull()
            Log.e(TAG, "Failed to attach right HUD panel", err)
            Toast.makeText(
                app,
                "HUD panel error: ${err?.javaClass?.simpleName}: ${err?.message.orEmpty()}",
                Toast.LENGTH_LONG,
            ).show()
            owner.destroy()
            rightParams = null
            return
        }
        rightView = view
        rightOwner = owner
        owner.resume()
    }

    private fun toggleRightCollapsed(app: Context, wm: WindowManager, collapse: Boolean) {
        rightCollapsed.value = collapse
        val v = rightView ?: return
        val p = rightParams ?: return
        p.width = if (collapse) app.dpInt(RIGHT_HANDLE_WIDTH_DP.toFloat()) else computeRightPanelWidthPx(app)
        p.height = if (collapse) WindowManager.LayoutParams.WRAP_CONTENT else WindowManager.LayoutParams.MATCH_PARENT
        p.gravity = if (collapse) Gravity.CENTER_VERTICAL or Gravity.END else Gravity.TOP or Gravity.END
        runCatching { wm.updateViewLayout(v, p) }
    }

    private fun showNotificationBanner(
        app: Context,
        localized: Context,
        wm: WindowManager,
        sbn: StatusBarNotification,
    ) {
        if (!_active.value) return
        val content = runCatching { localized.readContent(sbn) }.getOrNull() ?: return
        val item = HudNotification(
            id = "${sbn.key}@${sbn.postTime}",
            title = content.title.ifBlank { content.appName },
            text = content.text,
            icon = content.avatar ?: content.appIcon,
            onOpen = {
                dismissNotificationBanner(wm)
                runCatching { sbn.notification.contentIntent?.send() }
            },
        )
        topNotif.value = item
        attachNotifWindowIfNeeded(app, localized, wm)

        configListener?.let { runCatching { app.unregisterComponentCallbacks(it) } }
        configListener = null

        notifDismissJob?.cancel()
        notifDismissJob = scope?.launch(Dispatchers.Main) {
            delay(NOTIFICATION_SHOW_MS)
            dismissNotificationBanner(wm)
        }
    }

    private fun attachNotifWindowIfNeeded(
        app: Context,
        localized: Context,
        wm: WindowManager,
    ) {
        if (notifView != null) return
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            edgeFlags(),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = app.dpInt(8f)
        }

        val owner = OverlayOwner()
        val view = ComposeView(localized).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val latest by currentSettings.collectAsStateWithLifecycle()
                val notification by topNotif.collectAsStateWithLifecycle()
                LauncherTheme(
                    themeMode = latest.themeMode,
                    accent = latest.accentColor,
                    matte = latest.matteTheme,
                ) {
                    AnimatedVisibility(
                        visible = notification != null,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                    ) {
                        notification?.let { item ->
                            TopHudNotificationBanner(
                                item = item,
                                onDismiss = { dismissNotificationBanner(wm) },
                            )
                        }
                    }
                }
            }
        }
        if (runCatching { wm.addView(view, p) }.isFailure) {
            owner.destroy()
            return
        }
        notifView = view
        notifOwner = owner
        owner.resume()
    }

    private fun dismissNotificationBanner(wm: WindowManager?) {
        notifDismissJob?.cancel()
        notifDismissJob = null
        topNotif.value = null
        detachView(wm, notifView, notifOwner)
        notifView = null
        notifOwner = null
    }

    private fun computeRightPanelWidthPx(app: Context): Int {
        val dm = app.resources.displayMetrics
        val maxFractionPx = (dm.widthPixels * 0.30f).toInt()
        val desiredPx = app.dpInt(RIGHT_PANEL_WIDTH_DP.toFloat())
        return desiredPx.coerceAtMost(maxFractionPx).coerceAtLeast(app.dpInt(184f))
    }

    private fun edgeFlags(): Int =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

    private fun detachView(wm: WindowManager?, view: ComposeView?, owner: OverlayOwner?) {
        if (view != null) {
            runCatching { wm?.removeView(view) }
        }
        owner?.destroy()
    }

    private fun launchPackageFullscreen(app: Context, packageName: String) {
        val intent = app.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return
        runCatching { app.startActivity(intent) }
    }

    private fun openSmartDrive(app: Context, startVoice: Boolean) {
        hide(app)
        val intent = Intent(app, LauncherActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (startVoice) putExtra(EXTRA_START_VOICE, true)
        }
        runCatching { app.startActivity(intent) }
    }
}

private data class HudNotification(
    val id: String,
    val title: String,
    val text: String,
    val icon: ImageBitmap?,
    val onOpen: () -> Unit,
)

private val MatteRailBg = Color(0xFF0E141B).copy(alpha = 0.94f)
private val MatteCardBg = Color(0xFF161F29).copy(alpha = 0.93f)
private val MatteBorder = Color(0xFF263342).copy(alpha = 0.92f)
private val IceCyan = Color(0xFF7CD4F0)
private val TextPrimary = Color(0xFFE2EBF2)
private val TextSecondary = Color(0xFF9EB0C2)

/** Zone 1: Left vertical CarPlay-style app rail. */
@Composable
private fun LeftAppRail(
    settings: LauncherSettings,
    onOpenPackage: (String) -> Unit,
    onOpenNav: () -> Unit,
    onOpenHome: () -> Unit,
    onCloseHud: () -> Unit,
) {
    val context = LocalContext.current
    var clockText by remember { mutableStateOf(formatHudClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatHudClock()
            delay(15_000L)
        }
    }

    val navPkg = remember(settings.defaultNavigationApp) {
        settings.defaultNavigationApp.ifBlank { "com.google.android.apps.maps" }
    }
    val musicPkg = remember(settings.defaultMusicApp) {
        settings.defaultMusicApp.ifBlank { "com.spotify.music" }
    }
    val extraApps = remember(context, navPkg, musicPkg) {
        listOf(
            "com.whatsapp",
            "com.google.android.youtube",
            "org.telegram.messenger",
        ).filter { pkg ->
            pkg != navPkg && pkg != musicPkg && context.packageManager.getLaunchIntentForPackage(pkg) != null
        }.take(2)
    }

    Surface(
        color = MatteRailBg,
        border = BorderStroke(1.dp, MatteBorder),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Clock header
            Text(
                text = clockText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                fontSize = 13.sp,
            )

            // Large rounded app icons that open fullscreen behind the frame
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                RailAppIconButton(
                    packageName = navPkg,
                    fallbackIcon = Icons.Rounded.Navigation,
                    contentDesc = stringResource(R.string.rail_map),
                    onClick = onOpenNav,
                )
                RailAppIconButton(
                    packageName = musicPkg,
                    fallbackIcon = Icons.Rounded.MusicNote,
                    contentDesc = stringResource(R.string.rail_music),
                    onClick = { onOpenPackage(musicPkg) },
                )
                extraApps.forEach { pkg ->
                    RailAppIconButton(
                        packageName = pkg,
                        fallbackIcon = Icons.Rounded.Apps,
                        contentDesc = pkg,
                        onClick = { onOpenPackage(pkg) },
                    )
                }
            }

            // Bottom Home (Smart Drive) + Close HUD
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = onOpenHome,
                    shape = RoundedCornerShape(14.dp),
                    color = IceCyan.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = stringResource(R.string.hud_overlay_return),
                            tint = IceCyan,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onCloseHud,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.hud_overlay_close),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RailAppIconButton(
    packageName: String,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val icon = remember(packageName) { context.appIcon(packageName, 44f) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E2A36),
        border = BorderStroke(1.dp, MatteBorder),
        modifier = Modifier.size(46.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = contentDesc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDesc,
                    tint = IceCyan,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Zone 2 (expanded): Right CarPlay-style quick actions + Spotify player panel. */
@Composable
private fun RightCockpitPanel(
    settings: LauncherSettings,
    onGoHome: () -> Unit,
    onVoiceClick: () -> Unit,
    onCollapse: () -> Unit,
    onOpenMusicApp: () -> Unit,
) {
    val context = LocalContext.current
    val track by MediaSessionSource.nowPlaying.collectAsStateWithLifecycle()

    Surface(
        color = Color(0xFF0E141B).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MatteBorder),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top Quick-Actions Card (Go Home, Voice, Collapse)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MatteCardBg,
                border = BorderStroke(1.dp, MatteBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuickActionCircle(
                        icon = if (settings.homeAddress.isNotBlank()) Icons.Rounded.Home else Icons.Rounded.Navigation,
                        label = stringResource(R.string.nav_quick_home),
                        bg = Color(0xFF1D4ED8).copy(alpha = 0.85f),
                        tint = Color.White,
                        onClick = onGoHome,
                    )
                    QuickActionCircle(
                        icon = Icons.Rounded.Mic,
                        label = stringResource(R.string.voice_mic_Tap_hint),
                        bg = Color(0xFFEF4444).copy(alpha = 0.85f),
                        tint = Color.White,
                        onClick = onVoiceClick,
                    )
                    QuickActionCircle(
                        icon = Icons.Rounded.ChevronRight,
                        label = stringResource(R.string.hud_collapse),
                        bg = Color(0xFF1E2A36),
                        tint = TextPrimary,
                        onClick = onCollapse,
                    )
                }
            }

            // Bottom Full Spotify Player Card
            RightSpotifyCard(
                track = track,
                onOpenMusicApp = onOpenMusicApp,
                onPrevious = { MediaSessionSource.skipToPrevious() },
                onPlayPause = {
                    if (track?.isPlaying == true) MediaSessionSource.pause() else MediaSessionSource.play(context)
                },
                onNext = { MediaSessionSource.skipToNext() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun QuickActionCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bg,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun RightSpotifyCard(
    track: NowPlaying?,
    onOpenMusicApp: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val art = remember(track?.art, track?.packageName) {
        val t = track ?: return@remember null
        t.art?.asImageBitmap() ?: context.appIcon(t.packageName, 160f)
    }

    var progress by remember(track?.title, track?.durationMs) { mutableFloatStateOf(0f) }
    LaunchedEffect(track?.title, track?.isPlaying, track?.positionMs, track?.positionUpdatedAt, track?.durationMs, track?.speed) {
        val t = track ?: run {
            progress = 0f
            return@LaunchedEffect
        }
        if (t.durationMs <= 0L) {
            progress = 0f
            return@LaunchedEffect
        }
        while (true) {
            val pos = if (t.isPlaying && t.positionUpdatedAt > 0L) {
                val delta = (SystemClock.elapsedRealtime() - t.positionUpdatedAt).coerceAtLeast(0L)
                t.positionMs + (delta * t.speed.coerceAtLeast(0f)).toLong()
            } else {
                t.positionMs
            }
            progress = (pos.toFloat() / t.durationMs.toFloat()).coerceIn(0f, 1f)
            if (!t.isPlaying) break
            delay(500L)
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MatteCardBg,
        border = BorderStroke(1.dp, MatteBorder),
        modifier = modifier,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF143547).copy(alpha = 0.55f),
                            MatteCardBg,
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            val artSize = (maxHeight * 0.42f).coerceIn(56.dp, 128.dp)
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Album artwork
                Surface(
                    onClick = onOpenMusicApp,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1E2A36),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(artSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (art != null) {
                            Image(
                                bitmap = art,
                                contentDescription = track?.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = IceCyan,
                                modifier = Modifier.size(artSize * 0.45f),
                            )
                        }
                    }
                }

                // Title & Artist
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMusicApp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = track?.title?.ifBlank { stringResource(R.string.media_nothing_playing) }
                            ?: stringResource(R.string.media_nothing_playing),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = track?.artist.orEmpty()
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Progress bar
                LinearProgressIndicator(
                    progress = { progress },
                    color = IceCyan,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                )

                // Large transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.media_previous),
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Surface(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        color = IceCyan,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (track?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (track?.isPlaying == true) R.string.media_pause else R.string.media_play,
                                ),
                                tint = Color(0xFF0E141B),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.media_next),
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Zone 2 (collapsed): Slim right-edge tab to expand Spotify back anytime. */
@Composable
private fun CollapsedRightHandle(onExpand: () -> Unit) {
    Surface(
        onClick = onExpand,
        shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
        color = MatteRailBg,
        border = BorderStroke(1.dp, MatteBorder),
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(RIGHT_HANDLE_WIDTH_DP.dp)
            .height(92.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = IceCyan,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Zone 3: Top-center transient notification banner (detached when idle). */
@Composable
private fun TopHudNotificationBanner(
    item: HudNotification,
    onDismiss: () -> Unit,
) {
    Surface(
        onClick = item.onOpen,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF10161E).copy(alpha = 0.96f),
        border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.35f)),
        shadowElevation = 10.dp,
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .widthIn(min = 200.dp, max = 380.dp)
            .heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (item.icon != null) {
                Image(
                    bitmap = item.icon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.text.isNotBlank()) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun formatHudClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
