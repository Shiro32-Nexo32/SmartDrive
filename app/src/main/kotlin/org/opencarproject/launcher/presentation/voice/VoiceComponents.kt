package org.opencarproject.launcher.presentation.voice

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.opencarproject.launcher.R
import org.opencarproject.launcher.voice.VoiceCommandController
import org.opencarproject.launcher.voice.VoicePhase
import org.opencarproject.launcher.voice.VoiceUiState

/**
 * Large driving-safe microphone button (≥ 56 dp height) for push-to-talk voice commands.
 * Requests `RECORD_AUDIO` at runtime on first tap if not yet granted.
 */
@Composable
fun VoiceMicButton(
    controller: VoiceCommandController,
    voiceState: VoiceUiState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) controller.startListening() else controller.onPermissionDenied()
    }

    val isListening = voiceState.phase == VoicePhase.LISTENING
    val isProcessing = voiceState.phase == VoicePhase.PROCESSING

    VoiceMicButton(
        voiceState = voiceState,
        onClick = {
            if (isListening || isProcessing) {
                controller.cancelListening()
            } else if (controller.hasAudioPermission()) {
                controller.startListening()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        modifier = modifier,
        compact = compact,
    )
}

/**
 * Stateless microphone button composable shared by live driving screens and Android Studio
 * `@Preview`s without instantiating [VoiceCommandController].
 */
@Composable
fun VoiceMicButton(
    voiceState: VoiceUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val isListening = voiceState.phase == VoicePhase.LISTENING
    val isProcessing = voiceState.phase == VoicePhase.PROCESSING

    val containerColor by animateColorAsState(
        targetValue = when {
            isListening -> MaterialTheme.colorScheme.error
            isProcessing -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        label = "micBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isListening -> MaterialTheme.colorScheme.onError
            isProcessing -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        label = "micFg",
    )

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.08f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "micScale",
    )

    Surface(
        onClick = onClick,
        shape = if (compact) CircleShape else RoundedCornerShape(28.dp),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 6.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .widthIn(min = 52.dp)
            .scale(if (isListening) pulseScale else 1f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 14.dp else 22.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = stringResource(R.string.voice_mic_button),
                modifier = Modifier.size(26.dp),
            )
            if (!compact) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when (voiceState.phase) {
                        VoicePhase.LISTENING -> stringResource(R.string.voice_listening)
                        VoicePhase.PROCESSING -> stringResource(R.string.voice_processing)
                        else -> stringResource(R.string.voice_mic_Tap_hint)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * High-contrast floating banner displaying the live status of voice recognition
 * (listening, processing, spoken confirmation, or error).
 */
@Composable
fun VoiceStatusBanner(
    voiceState: VoiceUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = voiceState.phase != VoicePhase.IDLE,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        val isError = voiceState.phase == VoicePhase.ERROR
        val containerColor = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .widthIn(min = 260.dp, max = 560.dp)
                .heightIn(min = 60.dp)
                .clickable(onClick = onDismiss),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    when (voiceState.phase) {
                        VoicePhase.LISTENING -> Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        VoicePhase.PROCESSING -> CircularProgressIndicator(
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(24.dp),
                        )
                        VoicePhase.FEEDBACK -> Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        VoicePhase.ERROR -> Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(28.dp),
                        )
                        VoicePhase.IDLE -> Unit
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (voiceState.statusText.isNotEmpty()) {
                        Text(
                            text = voiceState.statusText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (voiceState.transcript.isNotEmpty() && voiceState.phase == VoicePhase.LISTENING) {
                        Text(
                            text = voiceState.transcript,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
