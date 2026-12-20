package org.opencarproject.launcher.presentation.voice

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.opencarproject.launcher.R
import org.opencarproject.launcher.audio.AudioCoordinator
import org.opencarproject.launcher.voice.VoiceCommandController
import org.opencarproject.launcher.voice.VoicePhase
import org.opencarproject.launcher.voice.VoiceUiState

/**
 * Startup voice greeting overlay displaying a soft light-blue matte assistant orb.
 * Speaks `"¿Qué tenemos pensado hoy?"` via [AudioCoordinator] and automatically opens the
 * microphone once TTS completes (only if `RECORD_AUDIO` is already granted; otherwise offers
 * a single-tap button to grant and listen).
 */
@Composable
fun WelcomeAssistantOrb(
    voiceController: VoiceCommandController,
    voiceState: VoiceUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val promptText = stringResource(R.string.welcome_orb_prompt)
    var listeningTriggered by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            listeningTriggered = true
            voiceController.startListening()
        } else {
            voiceController.onPermissionDenied()
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        delay(350)
        AudioCoordinator.speak(context, promptText) {
            if (!listeningTriggered && voiceController.hasAudioPermission()) {
                listeningTriggered = true
                voiceController.startListening()
            }
        }
    }

    // Automatically close the greeting orb after a recognized command completes or errors.
    LaunchedEffect(listeningTriggered, voiceState.phase) {
        if (listeningTriggered &&
            (voiceState.phase == VoicePhase.FEEDBACK || voiceState.phase == VoicePhase.ERROR)
        ) {
            delay(450)
            onDismiss()
        }
    }

    WelcomeAssistantOrbContent(
        voiceState = voiceState,
        onOrbClick = {
            AudioCoordinator.stopSpeaking()
            if (voiceState.phase == VoicePhase.LISTENING || voiceState.phase == VoicePhase.PROCESSING) {
                voiceController.cancelListening()
                onDismiss()
            } else if (voiceController.hasAudioPermission()) {
                listeningTriggered = true
                voiceController.startListening()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onDismiss = {
            AudioCoordinator.stopSpeaking()
            if (voiceState.phase == VoicePhase.LISTENING) {
                voiceController.cancelListening()
            }
            onDismiss()
        },
        modifier = modifier,
    )
}

/** Stateless visual content for [WelcomeAssistantOrb], reusable in Android Studio `@Preview`. */
@Composable
internal fun WelcomeAssistantOrbContent(
    voiceState: VoiceUiState,
    onOrbClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isListening = voiceState.phase == VoicePhase.LISTENING
    val transition = rememberInfiniteTransition(label = "welcomeOrb")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isListening) 1.10f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 700 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbPulse",
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = if (isListening) 0.50f else 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 700 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "haloAlpha",
    )

    val iceBlue = Color(0xFF7CD4F0)
    val skyBlue = Color(0xFF38BDF8)
    val deepSlate = Color(0xFF0E141B)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(deepSlate.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color(0xFF161F29).copy(alpha = 0.94f),
            border = BorderStroke(1.dp, Color(0xFF263342)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .padding(24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Outer breathing halo
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(pulse * 1.06f)
                            .alpha(haloAlpha)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(skyBlue, Color.Transparent),
                                ),
                                shape = CircleShape,
                            ),
                    )
                    // Inner matte light-blue assistant orb
                    Surface(
                        onClick = onOrbClick,
                        shape = CircleShape,
                        shadowElevation = 12.dp,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(96.dp)
                            .scale(pulse),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFC8F0FF),
                                            iceBlue,
                                            skyBlue,
                                        ),
                                    ),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.voice_mic_button),
                                tint = deepSlate,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.welcome_orb_prompt),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE2EBF2),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = if (isListening) {
                        voiceState.transcript.ifBlank { stringResource(R.string.welcome_orb_listening) }
                    } else {
                        stringResource(R.string.welcome_orb_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isListening) iceBlue else Color(0xFF9EB0C2),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )

                Spacer(Modifier.height(16.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.welcome_orb_dismiss),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF9EB0C2),
                    )
                }
            }
        }
    }
}
