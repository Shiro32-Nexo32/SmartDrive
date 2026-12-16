package org.opencarproject.launcher.presentation.widget

import android.content.Context
import android.service.notification.StatusBarNotification
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.opencarproject.launcher.data.source.LauncherNotificationListener

/** Duration (ms) a newly arrived notification stays visible at the top before sliding up. */
private const val NOTIFICATION_DISPLAY_MS = 2_000L

/**
 * Transient top-center notification banner: shows only the most recent incoming notification
 * for 2 seconds and then slides upward out of sight. Never stays permanently pinned.
 */
@Composable
fun NotificationIsland(modifier: Modifier = Modifier, maxWidth: Dp = Dp.Unspecified) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeItem by remember { mutableStateOf<IslandNotificationItem?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            LauncherNotificationListener.posted.collectLatest { sbn ->
                val item = context.toIslandNotificationItem(sbn)
                activeItem = item
                visible = true
                delay(NOTIFICATION_DISPLAY_MS)
                visible = false
                delay(280L)
                if (activeItem?.id == item.id) {
                    activeItem = null
                }
            }
        }
    }

    val item = activeItem ?: return
    val cappedMaxWidth = if (maxWidth.isSpecified) maxWidth.coerceAtMost(460.dp) else 460.dp
    var dragY by remember(item.id) { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF101318),
            contentColor = Color.White,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .widthIn(min = 200.dp, max = cappedMaxWidth)
                .fillMaxWidth(0.92f)
                .graphicsLayer { translationY = dragY.coerceAtMost(0f) }
                .pointerInput(item.id) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragY < -20.dp.toPx()) {
                                visible = false
                            }
                            dragY = 0f
                        },
                        onVerticalDrag = { _, amount -> dragY += amount },
                    )
                }
                .clickable {
                    item.onOpen()
                    visible = false
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val leading = item.avatar ?: item.appIcon
                if (leading != null) {
                    Image(
                        bitmap = leading,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.title.ifBlank { item.appName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.text.isNotBlank()) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private class IslandNotificationItem(
    val id: String,
    val appName: String,
    val appIcon: ImageBitmap?,
    val avatar: ImageBitmap?,
    val title: String,
    val text: String,
    val onOpen: () -> Unit,
)

private fun Context.toIslandNotificationItem(sbn: StatusBarNotification): IslandNotificationItem {
    val c = readContent(sbn)
    return IslandNotificationItem(
        id = "${sbn.key}@${sbn.postTime}",
        appName = c.appName,
        appIcon = c.appIcon,
        avatar = c.avatar,
        title = c.title,
        text = c.text,
        onOpen = { runCatching { sbn.notification.contentIntent?.send() } },
    )
}
