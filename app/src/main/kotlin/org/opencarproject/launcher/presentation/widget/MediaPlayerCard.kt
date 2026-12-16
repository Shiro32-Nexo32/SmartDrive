package org.opencarproject.launcher.presentation.widget

import android.content.Context
import android.graphics.Bitmap
import android.media.session.MediaController
import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.opencarproject.launcher.R
import org.opencarproject.launcher.core.pure.VibrantColor
import org.opencarproject.launcher.data.source.MediaSessionSource
import org.opencarproject.launcher.data.source.NowPlaying
import org.opencarproject.launcher.presentation.common.MusicLevels
import org.opencarproject.launcher.presentation.common.rememberAmbientFloat
import org.opencarproject.launcher.presentation.common.rememberAppIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Player module for the active MediaSession (Spotify, radio, BT…): artwork, title, artist,
 * album and live progress, over a background using the artwork's vibrant tones. Tuned so both
 * narrow 25 % columns (3/12 fine columns) and wider horizontal cards breathe comfortably.
 */
@Composable
fun MediaPlayerCard(modifier: Modifier = Modifier) {
    if (!rememberNotificationAccess()) {
        NotificationAccessPrompt(stringResource(R.string.media_access_prompt), modifier)
        return
    }
    val context = LocalContext.current
    DisposableEffect(context) {
        MediaSessionSource.start(context)
        onDispose { MediaSessionSource.stop() }
    }
    val current by MediaSessionSource.nowPlaying.collectAsStateWithLifecycle()

    MediaPlayerCardSurface(
        current = current,
        onPlayPause = {
            if (current?.isPlaying == true) {
                MediaSessionSource.pause()
            } else {
                MediaSessionSource.play(context)
            }
        },
        onPrevious = MediaSessionSource::skipToPrevious,
        onNext = MediaSessionSource::skipToNext,
        onOpenPlayer = { openPlayer(context, current) },
        onSkipToQueueItem = { id -> MediaSessionSource.controller?.transportControls?.skipToQueueItem(id) },
        modifier = modifier,
    )
}

/**
 * Stateless visual surface of [MediaPlayerCard], shared by the live dashboard and Android Studio
 * `@Preview`s without requiring Notification Listener access or system `MediaSessionManager`.
 */
@Composable
internal fun MediaPlayerCardSurface(
    current: NowPlaying?,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    modifier: Modifier = Modifier,
    previewPalette: List<Color>? = null,
    previewAppLabel: String? = null,
) {
    val fallback = MaterialTheme.colorScheme.primaryContainer
    val art = current?.art
    val palette = remember(art, previewPalette) {
        previewPalette ?: art?.vibrantPalette().orEmpty().map { Color(it) }
    }
    val base = palette.getOrNull(0) ?: fallback
    val first by animateColorAsState(base, tween(900), label = "c0")
    val second by animateColorAsState(palette.getOrNull(1) ?: base.darker(), tween(900), label = "c1")
    val third by animateColorAsState(palette.getOrNull(2) ?: lerp(base, Color.White, 0.25f), tween(900), label = "c2")
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest
    val phase = rememberAmbientFloat(0f, (2 * PI).toFloat(), 24_000)
    val playingAlpha by animateFloatAsState(if (current?.isPlaying == true) 1f else 0.62f, tween(600), label = "alpha")
    val tint = 0.85f * playingAlpha
    val a = lerp(surface, first, tint)
    val b = lerp(surface, second, tint)
    val c = lerp(surface, third, tint)
    val bottom = lerp(surface, first.darker(), 0.65f * playingAlpha)
    val onBg = if (lerp(lerp(a, b, 0.5f), c, 0.33f).luminance() > 0.5f) Color(0xFF111111) else Color.White

    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val t = phase.value
                drawRect(Brush.linearGradient(listOf(a, bottom), start = Offset.Zero, end = Offset(size.width, size.height)))
                drawBlob(b, 0.5f + 0.4f * cos(t), 0.5f + 0.4f * sin(2 * t))
                drawBlob(c, 0.5f + 0.45f * cos(2 * t + 2.1f), 0.5f + 0.4f * sin(t + 2.1f))
                drawBlob(a, 0.5f + 0.35f * cos(t + 4.2f), 0.5f + 0.45f * sin(t + 4.2f))
            }
            .clickable(onClick = onOpenPlayer),
    ) {
        CompositionLocalProvider(LocalContentColor provides onBg) {
            AnimatedContent(
                targetState = current == null,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.95f)) togetherWith fadeOut() },
                label = "state",
            ) { idle ->
                if (idle) {
                    IdleState()
                } else {
                    current?.let {
                        PlayerLayouts(
                            current = it,
                            onBg = onBg,
                            onPlayPause = onPlayPause,
                            onPrevious = onPrevious,
                            onNext = onNext,
                            onSkipToQueueItem = onSkipToQueueItem,
                            previewAppLabel = previewAppLabel,
                        )
                    }
                }
            }
        }
    }
}

/** Nothing playing: clean musical emblem with voice hint. */
@Composable
private fun IdleState() {
    val breathe by rememberAmbientFloat(0.88f, 1.08f, 1700, FastOutSlowInEasing, reverse = true)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                }
                .background(LocalContentColor.current.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = stringResource(R.string.media_nothing_playing),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = LocalContentColor.current.copy(alpha = 0.9f),
        )
        Text(
            text = stringResource(R.string.media_idle_hint),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = LocalContentColor.current.copy(alpha = 0.7f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlayerLayouts(
    current: NowPlaying,
    onBg: Color,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    previewAppLabel: String?,
) {
    var showQueue by remember { mutableStateOf(false) }
    val hasQueue = current.queue.isNotEmpty()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        val w = maxWidth
        val h = maxHeight
        val mini = h < 96.dp || (w < 140.dp && h < 165.dp)
        // Column layout handles narrow split-screen widths (25%..50%) without clipping controls.
        val columnCard = !mini && (w < 310.dp || h >= w * 0.92f) && h >= 165.dp
        val sideCover = Modifier.widthIn(max = w * 0.38f).aspectRatio(1f)

        when {
            showQueue && hasQueue && h >= 170.dp -> QueueList(
                current = current,
                onSkipToQueueItem = onSkipToQueueItem,
                onClose = { showQueue = false },
            )
            mini -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Cover(current, Modifier.fillMaxSize())
                ControlsRow(
                    isPlaying = current.isPlaying,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onBg = onBg,
                    spreadFullWidth = true,
                    compact = true,
                )
            }
            columnCard -> Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Header: subtle player label/icon + live equalizer (keeps bottom clear for buttons)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppLogo(current.packageName, Modifier.size(20.dp))
                        if (!previewAppLabel.isNullOrBlank()) {
                            Text(
                                text = previewAppLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = LocalContentColor.current.copy(alpha = 0.8f),
                                maxLines = 1,
                            )
                        }
                    }
                    Equalizer(current.isPlaying, Modifier.size(22.dp, 16.dp))
                }

                // Album cover: scales cleanly to leave room for title, artist, progress, and buttons
                Cover(
                    current = current,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(vertical = 4.dp)
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp, maxWidth = 136.dp, maxHeight = 136.dp)
                        .aspectRatio(1f, matchHeightConstraintsFirst = true),
                )

                // Song title (up to 2 lines so titles aren't cut prematurely) + artist
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TrackText(
                        current = current,
                        center = true,
                        titleStyle = MaterialTheme.typography.titleMedium,
                        titleMaxLines = if (h >= 245.dp) 2 else 1,
                        artistOnly = true,
                    )
                    Progress(
                        current = current,
                        modifier = Modifier.fillMaxWidth(),
                        showTimes = h >= 285.dp && w >= 175.dp,
                    )
                }

                // 3 transport buttons (<, Play/Pause, >) evenly distributed across any split width
                ControlsRow(
                    isPlaying = current.isPlaying,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onBg = onBg,
                    spreadFullWidth = true,
                    compact = w < 240.dp,
                )
            }
            h < 175.dp -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Cover(current, sideCover)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackText(current, center = false, titleStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Equalizer(current.isPlaying, Modifier.size(24.dp, 20.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ControlsRow(current.isPlaying, onPrevious, onPlayPause, onNext, onBg, spreadFullWidth = false, compact = true)
                        Progress(current, Modifier.weight(1f).padding(start = 8.dp, end = 32.dp), showTimes = w > 360.dp)
                    }
                }
                AppLogo(current.packageName, Modifier.size(24.dp))
            }
            else -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Cover(current, sideCover)
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackText(current, center = false, titleStyle = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                        Equalizer(current.isPlaying, Modifier.size(28.dp, 24.dp))
                    }
                    Progress(current, Modifier.fillMaxWidth(), showTimes = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ControlsRow(current.isPlaying, onPrevious, onPlayPause, onNext, onBg, spreadFullWidth = false, compact = w < 460.dp)
                        if (hasQueue) QueueButton { showQueue = true }
                        Spacer(Modifier.weight(1f))
                        AppLogo(current.packageName, Modifier.size(26.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Cover(current: NowPlaying, modifier: Modifier) {
    AnimatedContent(
        targetState = current.art,
        transitionSpec = { (fadeIn(tween(450)) + scaleIn(initialScale = 0.92f)) togetherWith fadeOut(tween(280)) },
        label = "cover",
        modifier = modifier,
    ) { art ->
        val shape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(LocalContentColor.current.copy(alpha = 0.14f))
                .border(1.dp, LocalContentColor.current.copy(alpha = 0.16f), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (art != null) {
                Image(
                    bitmap = art.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Stylized vinyl/disc fallback when bitmap art isn't provided (or in @Preview)
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.62f)
                        .aspectRatio(1f)
                        .background(LocalContentColor.current.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackText(
    current: NowPlaying,
    center: Boolean,
    titleStyle: TextStyle,
    modifier: Modifier = Modifier,
    titleMaxLines: Int = 1,
    artistOnly: Boolean = false,
) {
    val align = if (center) TextAlign.Center else TextAlign.Start
    val secondary = LocalContentColor.current.copy(alpha = 0.8f)
    val subtitle = if (artistOnly) {
        current.artist.ifBlank { current.album }
    } else {
        listOf(current.artist, current.album).filter { it.isNotBlank() }.joinToString(stringResource(R.string.separator))
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AnimatedContent(
            targetState = current.title,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "title",
        ) { title ->
            Text(
                text = title.ifBlank { stringResource(R.string.media_unknown) },
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                textAlign = align,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = align,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Progress(current: NowPlaying, modifier: Modifier, showTimes: Boolean) {
    if (current.durationMs <= 0) return
    val inspection = LocalInspectionMode.current
    val position by produceState(if (inspection) current.positionMs else current.positionAt(), current) {
        if (inspection) return@produceState
        while (true) {
            value = current.positionAt()
            delay(if (current.isPlaying) 500 else 2000)
        }
    }
    val fraction by animateFloatAsState(
        targetValue = (position.toFloat() / current.durationMs).coerceIn(0f, 1f),
        animationSpec = tween(500, easing = LinearEasing),
        label = "progress",
    )
    val color = LocalContentColor.current
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(5.dp)) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(color.copy(alpha = 0.25f), cornerRadius = r)
            drawRoundRect(color, size = Size(size.width * fraction, size.height), cornerRadius = r)
        }
        if (showTimes) {
            Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
                Text(
                    DateUtils.formatElapsedTime(position / 1000),
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.78f),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    DateUtils.formatElapsedTime(current.durationMs / 1000),
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun QueueButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = stringResource(R.string.media_queue_open),
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun QueueList(
    current: NowPlaying,
    onSkipToQueueItem: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val active = current.queue.indexOfFirst { it.id == current.activeQueueId }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = active.coerceAtLeast(0))
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.media_queue_close))
            }
            Text(
                current.queueTitle.ifBlank { stringResource(R.string.media_queue) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 16.dp)) {
            itemsIndexed(current.queue, key = { _, item -> item.id }) { index, item ->
                val playing = index == active
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (playing) LocalContentColor.current.copy(alpha = 0.15f) else Color.Transparent)
                        .clickable {
                            onSkipToQueueItem(item.id)
                            onClose()
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LocalContentColor.current.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val art = item.art
                        if (art != null) {
                            Image(art.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title.ifBlank { stringResource(R.string.media_unknown) },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.subtitle.isNotBlank()) {
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalContentColor.current.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (playing) Equalizer(current.isPlaying, Modifier.size(20.dp, 16.dp))
                }
            }
        }
    }
}

@Composable
private fun AppLogo(packageName: String, modifier: Modifier) {
    if (LocalInspectionMode.current) return
    val icon = rememberAppIcon(packageName, sizePx = with(LocalDensity.current) { 26.dp.roundToPx() }, withoutBackground = true) ?: return
    Image(icon, contentDescription = null, modifier = modifier)
}

@Composable
private fun Equalizer(playing: Boolean, modifier: Modifier) {
    val phase by rememberAmbientFloat(0f, (2 * PI).toFloat(), 1100)
    val energy by animateFloatAsState(if (playing) 1f else 0f, tween(500), label = "energy")
    val color = LocalContentColor.current
    val live = if (LocalInspectionMode.current) null else MusicLevels.rememberLevels(playing)
    Canvas(modifier) {
        val bars = 4
        val gap = size.width * 0.14f
        val barW = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val wave = live?.getOrNull(i)?.value ?: (0.5f + 0.5f * sin(phase * (1 + i % 2) + i * 1.7f))
            val hFrac = 0.2f + energy * 0.8f * wave
            val bh = size.height * hFrac
            drawRoundRect(
                color = color.copy(alpha = 0.6f + 0.4f * energy),
                topLeft = Offset(i * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2),
            )
        }
    }
}

/** Shared transport controls overload used by [FloatingIsland] and [NotificationIsland]. */
@Composable
internal fun Controls(
    isPlaying: Boolean,
    controls: MediaController.TransportControls?,
    compact: Boolean,
    onBg: Color,
) {
    val context = LocalContext.current
    ControlsRow(
        isPlaying = isPlaying,
        onPrevious = { controls?.skipToPrevious() },
        onPlayPause = { if (isPlaying) controls?.pause() else MediaSessionSource.play(context) },
        onNext = { controls?.skipToNext() },
        onBg = onBg,
        spreadFullWidth = false,
        compact = compact,
    )
}

/** Previous · Play/Pause · Next with ≥ 48 dp touch targets and full-width breathing room in 25% cards. */
@Composable
private fun ControlsRow(
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onBg: Color,
    spreadFullWidth: Boolean,
    compact: Boolean,
) {
    val sideButtonSize = if (compact) 42.dp else 50.dp
    val mainButtonSize = if (compact) 48.dp else 58.dp

    Row(
        modifier = if (spreadFullWidth) Modifier.fillMaxWidth() else Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (spreadFullWidth) Arrangement.SpaceEvenly else Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(sideButtonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.media_previous),
                modifier = Modifier.size(28.dp),
            )
        }
        PlayPauseButton(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            size = mainButtonSize,
            onBg = onBg,
        )
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(sideButtonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.media_next),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    size: Dp,
    onBg: Color,
) {
    FilledIconButton(
        onClick = onPlayPause,
        modifier = Modifier.size(size),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = onBg,
            contentColor = if (onBg == Color.White) Color(0xFF111111) else Color.White,
        ),
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith fadeOut() },
            label = "pp",
        ) { playing ->
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) stringResource(R.string.media_pause) else stringResource(R.string.media_play),
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}

private fun NowPlaying.positionAt(): Long {
    if (!isPlaying || positionUpdatedAt <= 0) return positionMs.coerceIn(0, durationMs)
    val elapsed = SystemClock.elapsedRealtime() - positionUpdatedAt
    return (positionMs + (elapsed * speed).toLong()).coerceIn(0, durationMs)
}

internal fun openPlayer(context: Context, current: NowPlaying?) {
    current ?: return
    val sent = current.sessionActivity?.let { runCatching { it.send() }.isSuccess } == true
    if (!sent) {
        context.packageManager.getLaunchIntentForPackage(current.packageName)?.let {
            runCatching { context.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}

private fun Bitmap.vibrantPalette(): List<Int> = runCatching {
    val small = scale(24, 24)
    val pixels = IntArray(24 * 24)
    small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
    VibrantColor.palette(pixels)
}.getOrDefault(emptyList())

private fun DrawScope.drawBlob(color: Color, fx: Float, fy: Float) {
    val center = Offset(size.width * fx, size.height * fy)
    val radius = maxOf(size.width, size.height) * 0.7f
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, radius), radius, center)
}

private fun Color.darker(): Color = lerp(this, Color.Black, 0.35f)
