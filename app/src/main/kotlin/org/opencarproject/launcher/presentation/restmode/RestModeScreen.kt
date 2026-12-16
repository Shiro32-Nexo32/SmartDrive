package org.opencarproject.launcher.presentation.restmode

import android.Manifest
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.opencarproject.launcher.R
import org.opencarproject.launcher.core.model.TemperatureUnit
import org.opencarproject.launcher.core.model.TimeFormat
import org.opencarproject.launcher.core.pure.RestModePolicy
import org.opencarproject.launcher.core.pure.Temperature
import org.opencarproject.launcher.core.pure.WeatherSchedule
import org.opencarproject.launcher.data.source.WeatherSource
import org.opencarproject.launcher.presentation.common.CurrentWeather
import org.opencarproject.launcher.presentation.voice.VoiceMicButton
import org.opencarproject.launcher.presentation.voice.VoiceStatusBanner
import org.opencarproject.launcher.voice.VoiceCommandController
import org.opencarproject.launcher.voice.VoicePhase
import org.opencarproject.launcher.voice.VoiceUiState
import java.util.Date
import java.util.Locale

private val RestBackground = Color(0xFF050608)
private val RestClockText = Color(0xFFE8ECF2)
private val RestSecondaryText = Color(0xFF9AA3B2)
private val RestPillSurface = Color(0xFF12151C)
private val RestPillBorder = Color(0xFF262C38)

/**
 * Low-glare dark Rest Mode screen displaying a large clock, Spanish date, and live Open-Meteo
 * temperature. Tapping anywhere or pressing the dashboard button returns to the main screen.
 */
@Composable
fun RestModeScreen(
    timeFormat: TimeFormat,
    temperatureUnit: TemperatureUnit,
    voiceController: VoiceCommandController,
    voiceState: VoiceUiState,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true, onBack = onExit)

    val context = LocalContext.current
    val weatherSource = remember(context) { WeatherSource(context.applicationContext) }
    val weather by CurrentWeather.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        while (true) {
            if (CurrentWeather.value == null && weatherSource.hasPermission()) {
                weatherSource.current()?.let { CurrentWeather.value = it }
            }
            delay(WeatherSchedule.FRESH_MS)
        }
    }

    val use24h = when (timeFormat) {
        TimeFormat.SYSTEM -> DateFormat.is24HourFormat(context)
        TimeFormat.H12 -> false
        TimeFormat.H24 -> true
    }
    val timePattern = remember(use24h) {
        DateFormat.getBestDateTimePattern(Locale.forLanguageTag("es-ES"), if (use24h) "Hm" else "hma")
    }
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val usesFahrenheit = Temperature.usesFahrenheit(
        temperatureUnit,
        androidx.compose.ui.text.intl.Locale.current.region,
    )
    val temperatureLabel = weather?.let { currentWeather ->
        val tempDegrees = Temperature.display(currentWeather.celsius, usesFahrenheit)
        val formattedTemp = if (usesFahrenheit) {
            stringResource(R.string.rest_mode_degree_f, tempDegrees)
        } else {
            stringResource(R.string.rest_mode_degree_c, tempDegrees)
        }
        if (!currentWeather.city.isNullOrBlank()) {
            stringResource(R.string.rest_mode_temp_city, formattedTemp, currentWeather.city)
        } else {
            formattedTemp
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) voiceController.startListening() else voiceController.onPermissionDenied()
    }

    RestModeContent(
        timeText = DateFormat.format(timePattern, now).toString(),
        dateText = RestModePolicy.formatSpanishDate(now),
        temperatureLabel = temperatureLabel,
        voiceState = voiceState,
        onMicClick = {
            val busy = voiceState.phase == VoicePhase.LISTENING || voiceState.phase == VoicePhase.PROCESSING
            if (busy) {
                voiceController.cancelListening()
            } else if (voiceController.hasAudioPermission()) {
                voiceController.startListening()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onDismissVoiceBanner = voiceController::dismissBanner,
        onExit = onExit,
        modifier = modifier,
    )
}

/**
 * Pure visual body of Rest Mode, free of system services so it renders reliably in Android Studio
 * `@Preview`.
 */
@Composable
internal fun RestModeContent(
    timeText: String,
    dateText: String,
    temperatureLabel: String?,
    voiceState: VoiceUiState,
    onMicClick: () -> Unit,
    onDismissVoiceBanner: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tapSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(RestBackground)
            .clickable(interactionSource = tapSource, indication = null, onClick = onExit)
            .padding(horizontal = 32.dp, vertical = 22.dp),
    ) {
        val compact = maxHeight < 340.dp
        val clockSize = if (compact) 78.sp else 106.sp

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = timeText,
                fontSize = clockSize,
                lineHeight = clockSize,
                fontWeight = FontWeight.Light,
                color = RestClockText,
            )
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Text(
                text = dateText,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                color = RestSecondaryText,
            )
            if (!temperatureLabel.isNullOrBlank()) {
                Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = RestSecondaryText,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = temperatureLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = RestClockText.copy(alpha = 0.9f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            VoiceMicButton(
                voiceState = voiceState,
                onClick = onMicClick,
                compact = true,
            )
            Surface(
                onClick = onExit,
                shape = RoundedCornerShape(28.dp),
                color = RestPillSurface,
                contentColor = RestClockText,
                border = BorderStroke(1.dp, RestPillBorder),
                modifier = Modifier.heightIn(min = 52.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dashboard,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.rest_mode_exit),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.rest_mode_hint),
            style = MaterialTheme.typography.labelLarge,
            color = RestSecondaryText.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.TopCenter),
        )

        VoiceStatusBanner(
            voiceState = voiceState,
            onDismiss = onDismissVoiceBanner,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp),
        )
    }
}
