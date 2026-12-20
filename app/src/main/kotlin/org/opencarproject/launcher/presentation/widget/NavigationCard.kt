package org.opencarproject.launcher.presentation.widget

import org.opencarproject.launcher.presentation.common.rememberAmbientFloat
import org.opencarproject.launcher.R
import androidx.compose.ui.res.stringResource
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.service.notification.StatusBarNotification
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.opencarproject.launcher.core.model.SplitScreenMode
import org.opencarproject.launcher.core.util.dpInt
import org.opencarproject.launcher.core.util.toBoundedImageBitmap
import org.opencarproject.launcher.core.util.toImageBitmap
import org.opencarproject.launcher.data.source.LauncherNotificationListener
import org.opencarproject.launcher.split.SmartDriveSplitService

/**
 * Navigation module. No map of its own: Google Maps / Waze don't share their route, so
 * while they're guiding their next turn is shown (read from their notification) and, when not navigating,
 * an animated button that opens the default navigation app.
 */
@Composable
fun NavigationCard(
    modifier: Modifier = Modifier,
    homeAddress: String = "",
    preferredPackage: String = "",
    splitMode: SplitScreenMode = SplitScreenMode.AUTO,
    onConfigureHome: () -> Unit = {},
) {
    val navigation by LauncherNotificationListener.navigation.collectAsStateWithLifecycle()
    AnimatedContent(
        targetState = navigation,
        contentKey = { it != null },
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut() },
        label = "navigation",
        modifier = modifier.fillMaxSize(),
    ) { sbn ->
        if (sbn != null) {
            GuidanceContent(sbn)
        } else {
            NavigateIdleView(
                homeAddress = homeAddress,
                preferredPackage = preferredPackage,
                splitMode = splitMode,
                onConfigureHome = onConfigureHome,
            )
        }
    }
}

// ---- Navigating: next turn ----

@Composable
private fun GuidanceContent(sbn: StatusBarNotification) {
    val context = LocalContext.current
    val extras = sbn.notification.extras
    val distance = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val instruction = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
    val arrival = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
    val arrow = remember(sbn.key, sbn.postTime) {
        runCatching { sbn.notification.getLargeIcon()?.loadDrawable(context)?.toBoundedImageBitmap(context.dpInt(96f)) }.getOrNull()
    }
    val app = remember(sbn.packageName) { context.appLabelAndIcon(sbn.packageName) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable { runCatching { sbn.notification.contentIntent?.send() } },
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        BoxWithConstraints(Modifier.padding(16.dp)) {
            val w = maxWidth
            val h = maxHeight
            // Three layouts depending on card size (without clipping content):
            // compact (turn and distance only), wide-short (arrow on the left) and tall (column).
            val compact = h < 180.dp || w < 200.dp
            val wide = !compact && w > h * 1.5f
            val distanceStyle = when {
                compact -> MaterialTheme.typography.headlineSmall
                w < 320.dp -> MaterialTheme.typography.headlineLarge
                else -> MaterialTheme.typography.displayMedium
            }
            val distanceText: @Composable () -> Unit = {
                // The distance rolls up when it updates, like a counter.
                AnimatedContent(
                    targetState = distance,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                    },
                    label = "distance",
                ) {
                    Text(
                        text = it,
                        style = distanceStyle,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
            }
            val instructionText: @Composable (Int, TextAlign) -> Unit = { lines, align ->
                if (instruction.isNotEmpty()) {
                    Text(
                        text = instruction,
                        style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = align,
                        maxLines = lines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val arrivalText: @Composable () -> Unit = {
                if (arrival.isNotEmpty()) {
                    Text(
                        text = arrival,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            when {
                compact -> Row(
                    Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (arrow != null) {
                        Image(arrow, contentDescription = null, modifier = Modifier.size((minOf(w, h) * 0.5f).coerceIn(32.dp, 72.dp)))
                    }
                    Column(Modifier.weight(1f)) {
                        distanceText()
                        instructionText(2, TextAlign.Start)
                    }
                }
                wide -> Row(
                    Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    if (arrow != null) {
                        Image(arrow, contentDescription = null, modifier = Modifier.size((h * 0.7f).coerceIn(56.dp, 180.dp)))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (h > 220.dp) AppHeader(app, stringResource(R.string.nav_navigating))
                        distanceText()
                        instructionText(2, TextAlign.Start)
                        arrivalText()
                    }
                }
                else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (h > 300.dp) AppHeader(app, stringResource(R.string.nav_navigating))
                    Column(
                        Modifier.weight(1f).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        if (arrow != null) {
                            Image(arrow, contentDescription = null, modifier = Modifier.size((minOf(w, h) * 0.38f).coerceIn(56.dp, 180.dp)))
                        }
                        distanceText()
                        instructionText(3, TextAlign.Center)
                        arrivalText()
                    }
                }
            }
        }
    }
}

// ---- Not navigating: driving-ready hero card ----

@Composable
private fun NavigateIdleView(
    homeAddress: String,
    preferredPackage: String,
    splitMode: SplitScreenMode,
    onConfigureHome: () -> Unit,
) {
    val context = LocalContext.current
    val app = remember(preferredPackage) { context.defaultNavigationApp(preferredPackage) }
    val trimmedHome = homeAddress.trim()

    NavigationIdleCardContent(
        appName = app?.label,
        appIcon = app?.icon,
        homeAddress = trimmedHome,
        onOpenMaps = {
            context.openNavigationApp(
                packageName = preferredPackage.ifBlank { app?.packageName ?: GOOGLE_MAPS_PACKAGE },
                splitMode = splitMode,
            )
        },
        onNavigateHome = {
            if (trimmedHome.isNotEmpty()) {
                context.navigateToDestination(
                    destination = trimmedHome,
                    splitMode = splitMode,
                    preferredPackage = preferredPackage,
                )
            } else {
                onConfigureHome()
            }
        },
        onConfigureHome = onConfigureHome,
    )
}

/**
 * Pure idle navigation hero card for the 75% dashboard slot (and Android Studio `@Preview`).
 * Displays driving status, a prominent "Open Google Maps" CTA, and a quick "Go home" / "Set Home"
 * action alongside an animated compass/radar stage.
 */
@Composable
internal fun NavigationIdleCardContent(
    appName: String?,
    appIcon: ImageBitmap?,
    homeAddress: String,
    onOpenMaps: () -> Unit,
    onNavigateHome: () -> Unit,
    onConfigureHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pressSource = remember { MutableInteractionSource() }
    val pressed by pressSource.collectIsPressedAsState()
    val pressScale = animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    val pulse = rememberAmbientFloat(0f, 1f, 2400)
    val sway = rememberAmbientFloat(-1f, 1f, 1600, FastOutSlowInEasing, reverse = true)
    val dash = rememberAmbientFloat(0f, 1f, 950)
    val scheme = MaterialTheme.colorScheme
    val trimmedHome = homeAddress.trim()
    val hasHome = trimmedHome.isNotEmpty()

    Surface(
        color = scheme.surfaceContainerHigh,
        modifier = modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            scheme.surfaceContainerHigh,
                            scheme.primaryContainer.copy(alpha = 0.34f),
                        ),
                    ),
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            val w = maxWidth
            val h = maxHeight
            val compact = h < 155.dp || w < 240.dp
            val showRadarBeside = !compact && w >= 420.dp && h >= 175.dp

            if (compact) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(interactionSource = pressSource, indication = null, onClick = onOpenMaps),
                    contentAlignment = Alignment.Center,
                ) {
                    NavigateStage(
                        stageSize = minOf(w, h).coerceAtLeast(56.dp),
                        primary = scheme.primary,
                        pulse = { pulse.value },
                        dash = { dash.value },
                        sway = { sway.value },
                        pressScale = { pressScale.value },
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Top status pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scheme.primary.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .background(scheme.primary, CircleShape),
                                    )
                                    Text(
                                        text = stringResource(R.string.nav_ready_badge),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.primary,
                                    )
                                }
                            }
                            if (!appName.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (appIcon != null) {
                                        Image(appIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = appName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // Center greeting & destination summary
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.nav_idle_headline),
                                style = if (h >= 250.dp) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (hasHome) {
                                    stringResource(R.string.nav_idle_subtitle_with_home, trimmedHome)
                                } else {
                                    stringResource(R.string.nav_idle_subtitle_no_home)
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Primary & Quick Home actions (driving-sized touch targets ≥ 56 dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = onOpenMaps,
                                shape = RoundedCornerShape(18.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                modifier = Modifier.heightIn(min = 56.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.nav_open_google_maps),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }

                            FilledTonalButton(
                                onClick = if (hasHome) onNavigateHome else onConfigureHome,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.heightIn(min = 56.dp),
                            ) {
                                Icon(
                                    imageVector = if (hasHome) Icons.Rounded.Home else Icons.Rounded.AddLocationAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(if (hasHome) R.string.nav_go_home else R.string.nav_set_home),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (showRadarBeside) {
                        Box(
                            modifier = Modifier
                                .clickable(interactionSource = pressSource, indication = null, onClick = onOpenMaps),
                            contentAlignment = Alignment.Center,
                        ) {
                            NavigateStage(
                                stageSize = (h * 0.78f).coerceIn(112.dp, 188.dp),
                                primary = scheme.primary,
                                pulse = { pulse.value },
                                dash = { dash.value },
                                sway = { sway.value },
                                pressScale = { pressScale.value },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Radar rings, dotted route and circle with the arrow, scaled to [size]. */
@Composable
private fun NavigateStage(
    stageSize: Dp,
    primary: Color,
    pulse: () -> Float,
    dash: () -> Float,
    sway: () -> Float,
    pressScale: () -> Float,
) {
    Box(Modifier.size(stageSize), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val maxRadius = size.minDimension / 2
                // Two out-of-phase rings that expand and fade out (radar).
                for (k in 0..1) {
                    val p = (pulse() + k * 0.5f) % 1f
                    drawCircle(
                        color = primary.copy(alpha = (1f - p) * 0.45f),
                        radius = maxRadius * (0.42f + 0.58f * p),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
                // Dotted route that "advances" under the arrow.
                val step = 14.dp.toPx()
                drawLine(
                    color = primary.copy(alpha = 0.6f),
                    start = center.copy(y = center.y + maxRadius * 0.95f),
                    end = center.copy(y = center.y + maxRadius * 0.45f),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(step * 0.4f, step * 0.6f), phase = dash() * step),
                )
            }
            Surface(
                shape = CircleShape,
                color = primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(stageSize * 0.42f)
                    .graphicsLayer {
                        scaleX = pressScale()
                        scaleY = pressScale()
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(stageSize * 0.22f)
                            .graphicsLayer {
                                val sway = sway()
                                rotationZ = sway * 8f
                                translationY = -sway * 3.dp.toPx()
                            },
                    )
                }
            }
        }
}

// ---- Shared ----

internal class NavApp(val packageName: String, val label: String, val icon: ImageBitmap?)

@Composable
private fun AppHeader(app: NavApp?, status: String?) {
    if (app == null) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (app.icon != null) Image(app.icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Text(
            text = when (status) {
                null -> stringResource(R.string.nav_with_app, app.label)
                else -> listOf(app.label, status).joinToString(stringResource(R.string.separator))
            },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Context.appLabelAndIcon(packageName: String): NavApp? = runCatching {
    val pm = packageManager
    val info = pm.getApplicationInfo(packageName, 0)
    NavApp(packageName, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info).toImageBitmap(dpInt(22f)))
}.getOrNull()

/**
 * Default navigation app: the one the user chose for opening directions (`geo:`);
 * if they chose none (Android would resolve to the chooser), the first installed one from
 * [LauncherNotificationListener.NAVIGATION_PACKAGES].
 */
internal fun Context.defaultNavigationApp(preferredPackage: String = ""): NavApp? {
    val pm = packageManager
    val preferred = preferredPackage.trim().takeIf {
        it.isNotEmpty() && pm.getLaunchIntentForPackage(it) != null
    }
    if (preferred != null) return appLabelAndIcon(preferred)
    val chosen = pm.resolveActivity(Intent(Intent.ACTION_VIEW, "geo:0,0".toUri()), PackageManager.MATCH_DEFAULT_ONLY)
        ?.activityInfo?.packageName
        ?.takeIf { it != "android" && pm.getLaunchIntentForPackage(it) != null }
    val pkg = chosen ?: LauncherNotificationListener.NAVIGATION_PACKAGES.firstOrNull { pm.getLaunchIntentForPackage(it) != null }
    return pkg?.let { appLabelAndIcon(it) }
}

/** Navigation apps from [LauncherNotificationListener.NAVIGATION_PACKAGES] that are installed. */
internal fun Context.installedNavigationApps(): List<NavApp> =
    LauncherNotificationListener.NAVIGATION_PACKAGES
        .filter { packageManager.getLaunchIntentForPackage(it) != null }
        .mapNotNull { appLabelAndIcon(it) }

/**
 * Opens the given navigation app in split-screen adjacent mode (`FLAG_ACTIVITY_LAUNCH_ADJACENT`),
 * using Xiaomi HyperOS Accessibility split-screen when [splitMode] resolves to Xiaomi and the
 * service is enabled, falling back to full screen otherwise.
 */
internal fun Context.openNavigationApp(
    packageName: String?,
    splitMode: SplitScreenMode = SplitScreenMode.AUTO,
) {
    val resolvedPkg = packageName?.takeIf { it.isNotBlank() } ?: defaultNavigationApp()?.packageName
    fun buildIntent(adjacent: Boolean): Intent {
        val base = resolvedPkg?.let { packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(Intent.ACTION_VIEW, "geo:0,0".toUri())
        return base.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (adjacent) addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        }
    }

    launchWithSplitMode(
        candidates = listOf(buildIntent(adjacent = true), buildIntent(adjacent = false)),
        splitMode = splitMode,
    )
}

/** Opens the preferred navigation app directly fullscreen (ideal underneath [CarOverlayHud]). */
internal fun Context.openNavigationAppFullscreen(preferredPackage: String = "") {
    val pkg = preferredPackage.trim().ifEmpty { defaultNavigationApp()?.packageName ?: GOOGLE_MAPS_PACKAGE }
    val intent = (packageManager.getLaunchIntentForPackage(pkg)
        ?: Intent(Intent.ACTION_VIEW, "geo:0,0".toUri())).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { startActivity(intent) }
}

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
private const val WAZE_PACKAGE = "com.waze"

/**
 * Starts turn-by-turn navigation to [destination] in the preferred navigation app (Waze or
 * Google Maps), adapting for Xiaomi HyperOS or standard Android split-screen with fallback.
 */
internal fun Context.navigateToDestination(
    destination: String,
    splitMode: SplitScreenMode = SplitScreenMode.AUTO,
    preferredPackage: String = "",
) {
    val encoded = android.net.Uri.encode(destination.trim())
    val targetPkg = preferredPackage.trim().ifEmpty { defaultNavigationApp()?.packageName ?: GOOGLE_MAPS_PACKAGE }
    val primaryUri = if (targetPkg == WAZE_PACKAGE) {
        "waze://?q=$encoded&navigate=yes".toUri()
    } else {
        "google.navigation:q=$encoded".toUri()
    }
    val geoFallbackUri = "geo:0,0?q=$encoded".toUri()
    launchMapsUriWithFallback(
        primaryUri = primaryUri,
        fallbackUri = geoFallbackUri,
        targetPackage = targetPkg,
        splitMode = splitMode,
    )
}

/**
 * Searches [query] in the preferred navigation app (`geo:0,0?q=...` / Waze search URI),
 * adapting for Xiaomi HyperOS or standard Android split-screen with full-screen fallback.
 */
internal fun Context.searchInMaps(
    query: String,
    splitMode: SplitScreenMode = SplitScreenMode.AUTO,
    preferredPackage: String = "",
) {
    val encoded = android.net.Uri.encode(query.trim())
    val targetPkg = preferredPackage.trim().ifEmpty { defaultNavigationApp()?.packageName ?: GOOGLE_MAPS_PACKAGE }
    val geoUri = if (targetPkg == WAZE_PACKAGE) {
        "waze://?q=$encoded".toUri()
    } else {
        "geo:0,0?q=$encoded".toUri()
    }
    launchMapsUriWithFallback(
        primaryUri = geoUri,
        fallbackUri = "geo:0,0?q=$encoded".toUri(),
        targetPackage = targetPkg,
        splitMode = splitMode,
    )
}

private fun Context.launchMapsUriWithFallback(
    primaryUri: android.net.Uri,
    fallbackUri: android.net.Uri,
    targetPackage: String,
    splitMode: SplitScreenMode,
) {
    val candidates = buildList {
        add(Intent(Intent.ACTION_VIEW, primaryUri).setPackage(targetPackage) to true)
        add(Intent(Intent.ACTION_VIEW, primaryUri).setPackage(targetPackage) to false)
        add(Intent(Intent.ACTION_VIEW, fallbackUri).setPackage(targetPackage) to true)
        add(Intent(Intent.ACTION_VIEW, fallbackUri).setPackage(targetPackage) to false)
        add(Intent(Intent.ACTION_VIEW, fallbackUri) to true)
        add(Intent(Intent.ACTION_VIEW, fallbackUri) to false)
    }.map { (intent, adjacent) ->
        intent.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (adjacent) addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        }
    }
    launchWithSplitMode(candidates, splitMode)
}

private fun Context.launchWithSplitMode(
    candidates: List<Intent>,
    splitMode: SplitScreenMode,
) {
    if (SmartDriveSplitService.shouldUseXiaomiMode(splitMode) &&
        SmartDriveSplitService.trySplitAndLaunch(this, candidates)
    ) {
        return
    }
    for (intent in candidates) {
        if (runCatching { startActivity(intent) }.isSuccess) return
    }
}
