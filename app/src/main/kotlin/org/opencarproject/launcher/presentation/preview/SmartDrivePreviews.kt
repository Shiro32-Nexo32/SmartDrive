package org.opencarproject.launcher.presentation.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.opencarproject.launcher.core.model.AccentColor
import org.opencarproject.launcher.core.model.GridSpec
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.model.ThemeMode
import org.opencarproject.launcher.core.ui.theme.LauncherTheme
import org.opencarproject.launcher.data.source.NowPlaying
import org.opencarproject.launcher.presentation.restmode.RestModeContent
import org.opencarproject.launcher.presentation.settings.SettingsTwoPaneContent
import org.opencarproject.launcher.presentation.voice.VoiceMicButton
import org.opencarproject.launcher.presentation.voice.VoiceStatusBanner
import org.opencarproject.launcher.presentation.voice.WelcomeAssistantOrbContent
import org.opencarproject.launcher.presentation.widget.MediaPlayerCardSurface
import org.opencarproject.launcher.voice.VoicePhase
import org.opencarproject.launcher.voice.VoiceUiState

private val PreviewSpotifyPalette = listOf(
    Color(0xFF1DB954),
    Color(0xFF134E4A),
    Color(0xFF38BDF8),
)

private fun sampleSpotifyTrack() = NowPlaying(
    packageName = "com.spotify.music",
    title = "Blinding Lights",
    artist = "The Weeknd",
    album = "After Hours",
    art = null,
    isPlaying = true,
    durationMs = 200_000L,
    positionMs = 102_000L,
    positionUpdatedAt = 0L,
    speed = 1f,
    sessionActivity = null,
)

private fun sampleSettings() = LauncherSettings(
    themeMode = ThemeMode.DARK,
    accentColor = AccentColor.BLUE,
    homeAddress = "Calle Alcalá 50, Madrid",
    whatsappAutoRead = true,
    whatsappIncludeGroups = false,
    ttsSpeechRate = 1.0f,
    autoRestMode = true,
    restModeTimeoutMinutes = 2,
    moduleCornerDp = 22,
)

/**
 * 1) Split-Screen (50%) Dashboard Preview:
 * Compact top bar (Weather + Maps/Home pills), 100% Spotify player card, and non-overlapping dock.
 */
@Preview(
    name = "1. Smart Drive — Split 50% (Spotify)",
    widthDp = 445,
    heightDp = 412,
    showBackground = true,
)
@Composable
private fun SmartDriveDashboardPreview() {
    LauncherTheme(themeMode = ThemeMode.DARK, accent = AccentColor.BLUE) {
        PreviewDashboardFrame(
            voiceState = VoiceUiState(phase = VoicePhase.IDLE),
        )
    }
}

/**
 * 2) Rest Mode Preview:
 * Low-glare dark screen with large clock, Spanish date, and Open-Meteo temperature.
 */
@Preview(
    name = "2. Smart Drive — Modo Descanso",
    widthDp = 890,
    heightDp = 412,
    showBackground = true,
)
@Composable
private fun SmartDriveRestModePreview() {
    LauncherTheme(themeMode = ThemeMode.DARK, accent = AccentColor.BLUE) {
        RestModeContent(
            timeText = "22:15",
            dateText = "Miércoles, 16 de diciembre",
            temperatureLabel = "18 °C · Madrid",
            voiceState = VoiceUiState(phase = VoicePhase.IDLE),
            onMicClick = {},
            onDismissVoiceBanner = {},
            onExit = {},
        )
    }
}

/**
 * 3) Redesigned 2-Column Landscape Settings Preview:
 * Left category rail (Smart Drive selected) + right pane with clean Material 3 cards.
 */
@Preview(
    name = "3. Smart Drive — Ajustes (2 Columnas)",
    widthDp = 890,
    heightDp = 412,
    showBackground = true,
)
@Composable
private fun SmartDriveSettingsPreview() {
    LauncherTheme(themeMode = ThemeMode.DARK, accent = AccentColor.BLUE) {
        SettingsTwoPaneContent(
            settings = sampleSettings(),
            grid = GridSpec(columns = 6, rows = 4),
            gridError = null,
            onChange = {},
            onWeatherPositionChange = {},
            onSpeedSceneChange = {},
            onRocketKmhChange = {},
            onUiScaleChange = {},
            onMenuIconScaleChange = {},
            onMotionGlowSensitivityChange = {},
            onMotionGlowSmoothnessChange = {},
            onMotionGlowTest = {},
            onElementVisibilityChange = { _, _ -> },
            onGridChange = {},
            onTtsSpeechRateChange = {},
            onRestModeTimeoutChange = {},
            onClose = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * 4) Active Voice Command Listening Preview (50% Split-Screen):
 * Compact dock microphone button + floating status banner with live partial Spanish transcript.
 */
@Preview(
    name = "4. Smart Drive — Voz Escuchando",
    widthDp = 445,
    heightDp = 412,
    showBackground = true,
)
@Composable
private fun SmartDriveVoiceListeningPreview() {
    LauncherTheme(themeMode = ThemeMode.DARK, accent = AccentColor.BLUE) {
        PreviewDashboardFrame(
            voiceState = VoiceUiState(
                phase = VoicePhase.LISTENING,
                statusText = "Escuchando…",
                transcript = "Llévame a Plaza de España",
            ),
        )
    }
}

/**
 * 5) V2 Welcome Assistant Orb Preview (matte slate theme).
 */
@Preview(
    name = "5. Smart Drive V2 — Orbe de Bienvenida",
    widthDp = 890,
    heightDp = 412,
    showBackground = true,
)
@Composable
private fun SmartDriveWelcomeOrbPreview() {
    LauncherTheme(themeMode = ThemeMode.DARK, matte = true) {
        WelcomeAssistantOrbContent(
            voiceState = VoiceUiState(phase = VoicePhase.LISTENING, transcript = "Abre YouTube"),
            onOrbClick = {},
            onDismiss = {},
        )
    }
}

@Composable
private fun PreviewDashboardFrame(voiceState: VoiceUiState) {
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Compact top bar: Weather on the left, quick Maps & Home pills on the right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = Color(0xFFFFCA28),
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "18 °C · Madrid",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {},
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Maps", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = {},
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Casa", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 100% Spotify / Music card
            Card(
                shape = cardShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp),
            ) {
                MediaPlayerCardSurface(
                    current = sampleSpotifyTrack(),
                    onPlayPause = {},
                    onPrevious = {},
                    onNext = {},
                    onOpenPlayer = {},
                    onSkipToQueueItem = {},
                    previewPalette = PreviewSpotifyPalette,
                    previewAppLabel = "Spotify",
                )
            }

            // Adaptive non-overlapping bottom dock
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    val compactMic = maxWidth < 380.dp
                    val btnSize = if (maxWidth < 540.dp) 48.dp else 52.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column {
                                Text(
                                    text = "18:42",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "mié 16 dic",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalIconButton(onClick = {}, modifier = Modifier.size(btnSize)) {
                                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(24.dp))
                            }
                        }

                        VoiceMicButton(
                            voiceState = voiceState,
                            onClick = {},
                            compact = compactMic,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalIconButton(onClick = {}, modifier = Modifier.size(btnSize)) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                            FilledTonalIconButton(onClick = {}, modifier = Modifier.size(btnSize)) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(23.dp))
                            }
                        }
                    }
                }
            }
        }

        VoiceStatusBanner(
            voiceState = voiceState,
            onDismiss = {},
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 82.dp),
        )
    }
}
