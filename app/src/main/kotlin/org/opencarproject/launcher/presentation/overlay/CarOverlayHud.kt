package org.opencarproject.launcher.presentation.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.opencarproject.launcher.R
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.pure.FloatingPosition
import org.opencarproject.launcher.core.ui.theme.LauncherTheme
import org.opencarproject.launcher.core.util.appIcon
import org.opencarproject.launcher.data.source.MediaSessionSource
import org.opencarproject.launcher.presentation.LauncherActivity
import org.opencarproject.launcher.presentation.common.OverlayOwner
import org.opencarproject.launcher.presentation.common.localized
import kotlin.math.roundToInt

/**
 * Matte transparent floating HUD overlay (`SYSTEM_ALERT_WINDOW`) designed to float on top of
 * full-screen Google Maps / Waze without blocking touches outside the pill.
 *
 * Uses `WRAP_CONTENT` + `FLAG_NOT_FOCUSABLE` + `FLAG_NOT_TOUCH_MODAL` so every tap outside
 * the compact pill passes directly through to the navigation app underneath.
 */
object CarOverlayHud {

    const val EXTRA_START_VOICE = "smartdrive_start_voice"

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private val currentSettings = MutableStateFlow(LauncherSettings())
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var params: WindowManager.LayoutParams? = null
    private var fx = 0.5f
    private var fy = 0.94f

    fun canDraw(context: Context): Boolean = Settings.canDrawOverlays(context)

    @SuppressLint("ClickableViewAccessibility")
    fun show(context: Context, settings: LauncherSettings = currentSettings.value): Boolean {
        val app = context.applicationContext
        currentSettings.value = settings
        if (!canDraw(app)) return false
        if (view != null) return true

        MediaSessionSource.start(app)
        val wm = app.getSystemService(WindowManager::class.java) ?: return false
        val localizedContext = app.localized(settings.appLanguage)
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
        params = p

        val lifecycle = OverlayOwner().also { owner = it }
        val compose = ComposeView(localizedContext).apply {
            setViewTreeLifecycleOwner(lifecycle)
            setViewTreeSavedStateRegistryOwner(lifecycle)
            setContent {
                val latest by currentSettings.collectAsStateWithLifecycle()
                LauncherTheme(
                    themeMode = latest.themeMode,
                    accent = latest.accentColor,
                    matte = latest.matteTheme,
                ) {
                    HudPill(
                        onDrag = { dx, dy -> drag(wm, dx, dy) },
                        onMicClick = { openSmartDrive(app, startVoice = true) },
                        onReturnClick = { openSmartDrive(app, startVoice = false) },
                        onCloseClick = { hide(app) },
                    )
                }
            }
            addOnLayoutChangeListener { v, l, t, r, b, ol, ot, or, ob ->
                if (r - l != or - ol || b - t != ob - ot) place(wm, v)
            }
        }

        if (runCatching { wm.addView(compose, p) }.isFailure) {
            lifecycle.destroy()
            owner = null
            params = null
            return false
        }
        view = compose
        _active.value = true
        lifecycle.resume()
        return true
    }

    fun hide(context: Context) {
        val app = context.applicationContext
        val existing = view
        if (existing != null) {
            runCatching { app.getSystemService(WindowManager::class.java)?.removeView(existing) }
            MediaSessionSource.stop()
        }
        owner?.destroy()
        view = null
        owner = null
        params = null
        _active.value = false
    }

    fun updateSettings(settings: LauncherSettings) {
        currentSettings.value = settings
    }

    private fun openSmartDrive(app: Context, startVoice: Boolean) {
        hide(app)
        val intent = Intent(app, LauncherActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (startVoice) putExtra(EXTRA_START_VOICE, true)
        }
        runCatching { app.startActivity(intent) }
    }

    private fun free(v: View): Pair<Int, Int> {
        val res = v.context.resources
        val statusId = res.getIdentifier("status_bar_height", "dimen", "android")
        val status = if (statusId != 0) res.getDimensionPixelSize(statusId) else 0
        val w = (res.displayMetrics.widthPixels - v.width).coerceAtLeast(0)
        val h = (res.displayMetrics.heightPixels - status - v.height).coerceAtLeast(0)
        return w to h
    }

    private fun place(wm: WindowManager, v: View) {
        val p = params ?: return
        val (w, h) = free(v)
        p.x = FloatingPosition.toPx(fx, w)
        p.y = FloatingPosition.toPx(fy, h)
        runCatching { wm.updateViewLayout(v, p) }
    }

    private fun drag(wm: WindowManager, dx: Float, dy: Float) {
        val v = view ?: return
        val p = params ?: return
        val (w, h) = free(v)
        p.x = (p.x + dx.roundToInt()).coerceIn(0, w)
        p.y = (p.y + dy.roundToInt()).coerceIn(0, h)
        fx = FloatingPosition.toFraction(p.x, w)
        fy = FloatingPosition.toFraction(p.y, h)
        runCatching { wm.updateViewLayout(v, p) }
    }
}

@Composable
private fun HudPill(
    onDrag: (Float, Float) -> Unit,
    onMicClick: () -> Unit,
    onReturnClick: () -> Unit,
    onCloseClick: () -> Unit,
) {
    val context = LocalContext.current
    val track by MediaSessionSource.nowPlaying.collectAsStateWithLifecycle()
    val art = remember(track?.art, track?.packageName) {
        val t = track ?: return@remember null
        t.art?.asImageBitmap() ?: context.appIcon(t.packageName, 44f)
    }

    val surfaceSlate = Color(0xFF161F29).copy(alpha = 0.88f)
    val borderSlate = Color(0xFF263342).copy(alpha = 0.90f)
    val iceCyan = Color(0xFF7CD4F0)
    val textPrimary = Color(0xFFE2EBF2)
    val textSecondary = Color(0xFF9EB0C2)

    Box(Modifier.padding(8.dp)) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = surfaceSlate,
            border = BorderStroke(1.dp, borderSlate),
            shadowElevation = 10.dp,
            modifier = Modifier.pointerInput(Unit) {
                detectDragGestures { change, amount ->
                    change.consume()
                    onDrag(amount.x, amount.y)
                }
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Mini cover art (tapping opens Smart Drive)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E2A36))
                        .clickable(onClick = onReturnClick),
                    contentAlignment = Alignment.Center,
                ) {
                    if (art != null) {
                        Image(
                            bitmap = art,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(40.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = iceCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Track title + artist (compact)
                Column(
                    modifier = Modifier
                        .widthIn(min = 60.dp, max = 128.dp)
                        .padding(horizontal = 6.dp)
                        .clickable(onClick = onReturnClick),
                ) {
                    Text(
                        text = track?.title?.ifBlank { "Smart Drive" } ?: "Smart Drive",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = track?.artist.orEmpty()
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Media controls
                IconButton(
                    onClick = { MediaSessionSource.skipToPrevious() },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.media_previous),
                        tint = textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Surface(
                    onClick = {
                        if (track?.isPlaying == true) {
                            MediaSessionSource.pause()
                        } else {
                            MediaSessionSource.play(context)
                        }
                    },
                    shape = CircleShape,
                    color = iceCyan,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (track?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (track?.isPlaying == true) R.string.media_pause else R.string.media_play,
                            ),
                            tint = Color(0xFF0E141B),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { MediaSessionSource.skipToNext() },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.media_next),
                        tint = textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Ice-cyan voice orb button
                Surface(
                    onClick = onMicClick,
                    shape = CircleShape,
                    color = iceCyan.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, iceCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.voice_mic_button),
                            tint = iceCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Return to Smart Drive
                IconButton(
                    onClick = onReturnClick,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dashboard,
                        contentDescription = stringResource(R.string.hud_overlay_return),
                        tint = textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Close HUD
                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.hud_overlay_close),
                        tint = textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
