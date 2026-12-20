package org.opencarproject.launcher.presentation.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import org.opencarproject.launcher.R
import org.opencarproject.launcher.audio.AudioCoordinator
import org.opencarproject.launcher.core.model.AccentColor
import org.opencarproject.launcher.core.model.AppLanguage
import org.opencarproject.launcher.core.model.AppMenuStyle
import org.opencarproject.launcher.core.model.BackgroundStyle
import org.opencarproject.launcher.core.model.DockElement
import org.opencarproject.launcher.core.model.DockIconSize
import org.opencarproject.launcher.core.model.GlowColor
import org.opencarproject.launcher.core.model.GridSpec
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.model.LayoutDefinition
import org.opencarproject.launcher.core.model.MotionSource
import org.opencarproject.launcher.core.model.SceneTheme
import org.opencarproject.launcher.core.model.SpeedDialStyle
import org.opencarproject.launcher.core.model.SpeedSource
import org.opencarproject.launcher.core.model.SpeedUnit
import org.opencarproject.launcher.core.model.SplitScreenMode
import org.opencarproject.launcher.core.model.TemperatureUnit
import org.opencarproject.launcher.core.model.ThemeMode
import org.opencarproject.launcher.core.model.TimeFormat
import org.opencarproject.launcher.core.model.VehicleColor
import org.opencarproject.launcher.core.model.VehicleShape
import org.opencarproject.launcher.core.model.WeatherPosition
import org.opencarproject.launcher.core.pure.AppVersion
import org.opencarproject.launcher.core.pure.GridColumnsRange
import org.opencarproject.launcher.core.pure.GridRowsRange
import org.opencarproject.launcher.core.pure.MenuIconScaleRange
import org.opencarproject.launcher.core.pure.ModuleCornerRange
import org.opencarproject.launcher.core.pure.MotionGlowSensitivityRange
import org.opencarproject.launcher.core.pure.MotionGlowSmoothnessRange
import org.opencarproject.launcher.core.pure.RestModeTimeoutMinutesRange
import org.opencarproject.launcher.core.pure.SpeedUnits
import org.opencarproject.launcher.core.pure.TtsSpeechRateRange
import org.opencarproject.launcher.core.pure.UiScaleRange
import org.opencarproject.launcher.core.ui.theme.swatch
import org.opencarproject.launcher.core.util.hasNotificationAccess
import org.opencarproject.launcher.data.source.AppRelease
import org.opencarproject.launcher.data.source.ForegroundSource
import org.opencarproject.launcher.data.source.UpdateSource
import org.opencarproject.launcher.presentation.common.MatchSystemBarsInDialog
import org.opencarproject.launcher.presentation.common.MusicLevels
import org.opencarproject.launcher.presentation.common.SceneThumbnail
import org.opencarproject.launcher.presentation.common.VehicleThumbnail
import org.opencarproject.launcher.presentation.common.rememberAppIcon
import org.opencarproject.launcher.presentation.update.UpdateNotifier
import org.opencarproject.launcher.presentation.overlay.CarOverlayHud
import org.opencarproject.launcher.presentation.widget.FloatingIsland
import org.opencarproject.launcher.presentation.widget.openNavigationAppFullscreen
import org.opencarproject.launcher.split.SmartDriveSplitService
import kotlin.math.roundToInt

/** Left-rail categories in the two-column landscape Settings screen. */
internal enum class SettingsCategory(val titleRes: Int, val icon: ImageVector) {
    SMART_DRIVE(R.string.settings_cat_smart_drive, Icons.Rounded.DirectionsCar),
    VOICE_WHATSAPP(R.string.settings_cat_voice_notifications, Icons.Rounded.GraphicEq),
    APPEARANCE(R.string.settings_cat_appearance, Icons.Rounded.Palette),
    PANEL_DOCK(R.string.settings_cat_panel_dock, Icons.Rounded.DashboardCustomize),
}

/**
 * Landscape two-column Settings bottom sheet designed for in-car horizontal screens.
 * Left column shows large category buttons (defaulting to [SettingsCategory.SMART_DRIVE]);
 * right column presents grouped Material 3 cards with generous driving touch targets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    grid: GridSpec,
    gridError: GridSpec?,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onWeatherPositionChange: (WeatherPosition) -> Unit,
    onSpeedSceneChange: (Boolean) -> Unit,
    onRocketKmhChange: (Int) -> Unit,
    onUiScaleChange: (Float) -> Unit,
    onMenuIconScaleChange: (Float) -> Unit,
    onMotionGlowSensitivityChange: (Float) -> Unit,
    onMotionGlowSmoothnessChange: (Float) -> Unit,
    onMotionGlowTest: () -> Unit,
    onElementVisibilityChange: (DockElement, Boolean) -> Unit,
    onGridChange: (GridSpec) -> Unit,
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    nativeAcPopup: Boolean?,
    @Suppress("UNUSED_PARAMETER")
    onNativeAcPopupChange: (Boolean) -> Unit,
    onTtsSpeechRateChange: (Float) -> Unit = { v -> onChange { it.copy(ttsSpeechRate = v) } },
    onRestModeTimeoutChange: (Int) -> Unit = { v -> onChange { it.copy(restModeTimeoutMinutes = v) } },
    scrollState: ScrollState = rememberScrollState(),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = null,
    ) {
        MatchSystemBarsInDialog()
        SettingsTwoPaneContent(
            settings = settings,
            grid = grid,
            gridError = gridError,
            onChange = onChange,
            onWeatherPositionChange = onWeatherPositionChange,
            onSpeedSceneChange = onSpeedSceneChange,
            onRocketKmhChange = onRocketKmhChange,
            onUiScaleChange = onUiScaleChange,
            onMenuIconScaleChange = onMenuIconScaleChange,
            onMotionGlowSensitivityChange = onMotionGlowSensitivityChange,
            onMotionGlowSmoothnessChange = onMotionGlowSmoothnessChange,
            onMotionGlowTest = onMotionGlowTest,
            onElementVisibilityChange = onElementVisibilityChange,
            onGridChange = onGridChange,
            onTtsSpeechRateChange = onTtsSpeechRateChange,
            onRestModeTimeoutChange = onRestModeTimeoutChange,
            onClose = onDismiss,
            scrollState = scrollState,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f),
        )
    }
}

/**
 * Pure two-pane Settings layout, decoupled from [ModalBottomSheet] so Android Studio `@Preview`
 * renders the full landscape UI directly without needing a popup dialog window.
 */
@Composable
internal fun SettingsTwoPaneContent(
    settings: LauncherSettings,
    grid: GridSpec,
    gridError: GridSpec?,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onWeatherPositionChange: (WeatherPosition) -> Unit,
    onSpeedSceneChange: (Boolean) -> Unit,
    onRocketKmhChange: (Int) -> Unit,
    onUiScaleChange: (Float) -> Unit,
    onMenuIconScaleChange: (Float) -> Unit,
    onMotionGlowSensitivityChange: (Float) -> Unit,
    onMotionGlowSmoothnessChange: (Float) -> Unit,
    onMotionGlowTest: () -> Unit,
    onElementVisibilityChange: (DockElement, Boolean) -> Unit,
    onGridChange: (GridSpec) -> Unit,
    onTtsSpeechRateChange: (Float) -> Unit,
    onRestModeTimeoutChange: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initialCategory: SettingsCategory = SettingsCategory.SMART_DRIVE,
    @Suppress("UNUSED_PARAMETER")
    scrollState: ScrollState = rememberScrollState(),
) {
    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Row(Modifier.fillMaxSize()) {
            // Left Panel: header + large category buttons
            Column(
                modifier = Modifier
                    .width(256.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    FilledTonalIconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsCategory.entries.forEach { category ->
                        CategoryRailItem(
                            category = category,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                        )
                    }
                }
            }

            VerticalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // Right Panel: clean spaced cards for the active category
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "settingsPane",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) { category ->
                val paneScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(paneScroll)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    when (category) {
                        SettingsCategory.SMART_DRIVE -> SmartDriveCategoryPane(
                            settings = settings,
                            onChange = onChange,
                            onTtsSpeechRateChange = onTtsSpeechRateChange,
                            onRestModeTimeoutChange = onRestModeTimeoutChange,
                        )
                        SettingsCategory.VOICE_WHATSAPP -> VoiceAndWhatsAppCategoryPane(
                            settings = settings,
                            onChange = onChange,
                            onTtsSpeechRateChange = onTtsSpeechRateChange,
                        )
                        SettingsCategory.APPEARANCE -> AppearanceCategoryPane(
                            settings = settings,
                            onChange = onChange,
                            onUiScaleChange = onUiScaleChange,
                        )
                        SettingsCategory.PANEL_DOCK -> PanelAndDockCategoryPane(
                            settings = settings,
                            grid = grid,
                            gridError = gridError,
                            onChange = onChange,
                            onWeatherPositionChange = onWeatherPositionChange,
                            onSpeedSceneChange = onSpeedSceneChange,
                            onRocketKmhChange = onRocketKmhChange,
                            onMenuIconScaleChange = onMenuIconScaleChange,
                            onMotionGlowSensitivityChange = onMotionGlowSensitivityChange,
                            onMotionGlowSmoothnessChange = onMotionGlowSmoothnessChange,
                            onMotionGlowTest = onMotionGlowTest,
                            onElementVisibilityChange = onElementVisibilityChange,
                            onGridChange = onGridChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRailItem(
    category: SettingsCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        contentColor = contentColor,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = stringResource(category.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

// ---- Category 1: Smart Drive (Default) ----

@Composable
private fun SmartDriveCategoryPane(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onTtsSpeechRateChange: (Float) -> Unit,
    onRestModeTimeoutChange: (Int) -> Unit,
) {
    var homeDraft by remember(settings.homeAddress) { mutableStateOf(settings.homeAddress) }

    SettingsCard(
        title = stringResource(R.string.settings_card_home_title),
        subtitle = stringResource(R.string.settings_home_address_desc),
    ) {
        OutlinedTextField(
            value = homeDraft,
            onValueChange = { next ->
                homeDraft = next
                onChange { it.copy(homeAddress = next) }
            },
            label = { Text(stringResource(R.string.settings_home_address)) },
            placeholder = { Text(stringResource(R.string.settings_home_address_placeholder)) },
            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    DefaultAppsAndHudCard(
        settings = settings,
        onChange = onChange,
    )

    SplitScreenDeviceCard(
        settings = settings,
        onChange = onChange,
    )

    if (!LocalInspectionMode.current) {
        SettingsCard(
            title = stringResource(R.string.settings_updates),
            subtitle = stringResource(R.string.settings_updates_try_beta_desc),
        ) {
            UpdateSettings(settings, onChange)
        }
    }

    WhatsAppAndVoiceQuickCard(
        settings = settings,
        onChange = onChange,
        onTtsSpeechRateChange = onTtsSpeechRateChange,
        showVoiceHints = false,
    )

    SettingsCard(
        title = stringResource(R.string.settings_card_rest_title),
        subtitle = stringResource(R.string.settings_auto_rest_mode_desc),
    ) {
        SwitchRow(
            title = stringResource(R.string.settings_auto_rest_mode),
            subtitle = null,
            checked = settings.autoRestMode,
        ) { v -> onChange { it.copy(autoRestMode = v) } }

        AnimatedVisibility(settings.autoRestMode) {
            Stepper(
                label = stringResource(R.string.settings_rest_mode_timeout),
                value = settings.restModeTimeoutMinutes,
                range = RestModeTimeoutMinutesRange,
                step = 1,
                onChange = onRestModeTimeoutChange,
            )
        }
    }
}

@Composable
private fun DefaultAppsAndHudCard(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    var canOverlay by remember {
        mutableStateOf(if (inspection) true else CarOverlayHud.canDraw(context))
    }
    if (!inspection) {
        LifecycleResumeEffect(Unit) {
            canOverlay = CarOverlayHud.canDraw(context)
            onPauseOrDispose { }
        }
    }

    val navOptions = remember(context, inspection) {
        val base = listOf(
            "" to "Auto",
            "com.google.android.apps.maps" to "Google Maps",
            "com.waze" to "Waze",
        )
        if (inspection) base
        else base.filter { (pkg, _) ->
            pkg.isEmpty() || context.packageManager.getLaunchIntentForPackage(pkg) != null
        }
    }

    val musicOptions = remember(context, inspection) {
        val base = listOf(
            "com.spotify.music" to "Spotify",
            "com.google.android.apps.youtube.music" to "YT Music",
            "com.apple.android.music" to "Apple Music",
        )
        if (inspection) base
        else base.filter { (pkg, _) ->
            pkg == settings.defaultMusicApp || context.packageManager.getLaunchIntentForPackage(pkg) != null
        }.ifEmpty { listOf("com.spotify.music" to "Spotify") }
    }

    SettingsCard(
        title = stringResource(R.string.settings_card_default_apps_title),
        subtitle = stringResource(R.string.settings_card_default_apps_desc),
    ) {
        // Default navigation app selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.settings_default_nav_app),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                navOptions.forEach { (pkg, label) ->
                    val selected = settings.defaultNavigationApp == pkg
                    Surface(
                        onClick = { onChange { it.copy(defaultNavigationApp = pkg) } },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (pkg.isEmpty()) stringResource(R.string.settings_app_auto) else label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Default music app selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.settings_default_music_app),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                musicOptions.forEach { (pkg, label) ->
                    val selected = settings.defaultMusicApp == pkg
                    Surface(
                        onClick = { onChange { it.copy(defaultMusicApp = pkg) } },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        SwitchRow(
            title = stringResource(R.string.settings_auto_open_music),
            subtitle = stringResource(R.string.settings_auto_open_music_desc),
            checked = settings.autoOpenMusicApp,
        ) { v -> onChange { it.copy(autoOpenMusicApp = v) } }

        SwitchRow(
            title = stringResource(R.string.settings_voice_greeting),
            subtitle = stringResource(R.string.settings_voice_greeting_desc),
            checked = settings.voiceGreetingOnStart,
        ) { v -> onChange { it.copy(voiceGreetingOnStart = v) } }

        SwitchRow(
            title = stringResource(R.string.settings_hud_overlay),
            subtitle = stringResource(R.string.settings_hud_overlay_desc),
            checked = settings.hudOverlayEnabled,
        ) { v -> onChange { it.copy(hudOverlayEnabled = v) } }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!canOverlay) {
                FilledTonalButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}"),
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(stringResource(R.string.hud_overlay_permission))
                }
            } else {
                FilledTonalButton(
                    onClick = {
                        CarOverlayHud.show(context, settings)
                        context.openNavigationAppFullscreen(settings.defaultNavigationApp)
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.hud_overlay_button))
                }
            }
        }

        SwitchRow(
            title = stringResource(R.string.settings_matte_theme),
            subtitle = stringResource(R.string.settings_matte_theme_desc),
            checked = settings.matteTheme,
        ) { v -> onChange { it.copy(matteTheme = v) } }
    }
}

@Composable
private fun SplitScreenDeviceCard(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    var accessibilityEnabled by remember {
        mutableStateOf(if (inspection) false else SmartDriveSplitService.isEnabled(context))
    }
    if (!inspection) {
        LifecycleResumeEffect(Unit) {
            accessibilityEnabled = SmartDriveSplitService.isEnabled(context)
            onPauseOrDispose { }
        }
    }
    val usesXiaomiMode = SmartDriveSplitService.shouldUseXiaomiMode(settings.splitScreenMode)

    SettingsCard(
        title = stringResource(R.string.settings_card_split_title),
        subtitle = stringResource(R.string.settings_card_split_desc),
    ) {
        Choice(
            title = stringResource(R.string.settings_split_mode),
            options = listOf(
                SplitScreenMode.AUTO to stringResource(R.string.split_mode_auto),
                SplitScreenMode.STANDARD to stringResource(R.string.split_mode_standard),
                SplitScreenMode.XIAOMI_HYPEROS to stringResource(R.string.split_mode_xiaomi),
            ),
            selected = settings.splitScreenMode,
            onSelect = { v -> onChange { it.copy(splitScreenMode = v) } },
        )

        AnimatedVisibility(usesXiaomiMode) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_xiaomi_accessibility_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (accessibilityEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.settings_xiaomi_accessibility_ok),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(stringResource(R.string.settings_xiaomi_accessibility_btn))
                    }
                }
            }
        }
    }
}

// ---- Category 2: Voice & WhatsApp ----

@Composable
private fun VoiceAndWhatsAppCategoryPane(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onTtsSpeechRateChange: (Float) -> Unit,
) {
    WhatsAppAndVoiceQuickCard(
        settings = settings,
        onChange = onChange,
        onTtsSpeechRateChange = onTtsSpeechRateChange,
        showVoiceHints = true,
    )

    AnimatedVisibility(settings.whatsappAutoRead) {
        NotificationAppsSelectorCard(
            mutedApps = settings.notificationMutedApps,
            onChange = onChange,
        )
    }
}

private data class NotifiableAppEntry(
    val packageName: String,
    val label: String,
)

private fun Context.loadNotifiableApps(): List<NotifiableAppEntry> {
    val pm = packageManager
    val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(query, 0)
    }
    return resolved
        .asSequence()
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == packageName) return@mapNotNull null
            val label = info.loadLabel(pm).toString().trim().ifEmpty { pkg }
            NotifiableAppEntry(pkg, label)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
        .toList()
}

@Composable
private fun NotificationAppsSelectorCard(
    mutedApps: Set<String>,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val apps = remember(context, inspection) {
        if (inspection) {
            listOf(
                NotifiableAppEntry("com.whatsapp", "WhatsApp"),
                NotifiableAppEntry("org.telegram.messenger", "Telegram"),
                NotifiableAppEntry("com.google.android.gm", "Gmail"),
                NotifiableAppEntry("com.instagram.android", "Instagram"),
            )
        } else {
            context.loadNotifiableApps()
        }
    }

    SettingsCard(
        title = stringResource(R.string.settings_notif_apps_title),
        subtitle = stringResource(R.string.settings_notif_apps_desc),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalButton(
                onClick = { onChange { it.copy(notificationMutedApps = emptySet()) } },
                modifier = Modifier.height(44.dp),
            ) {
                Text(stringResource(R.string.settings_notif_apps_enable_all))
            }
            FilledTonalButton(
                onClick = {
                    val allPackages = apps.map { it.packageName }.toSet()
                    onChange { it.copy(notificationMutedApps = allPackages) }
                },
                modifier = Modifier.height(44.dp),
            ) {
                Text(stringResource(R.string.settings_notif_apps_mute_all))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            apps.forEach { app ->
                val enabled = app.packageName !in mutedApps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .toggleable(
                            value = enabled,
                            role = Role.Switch,
                            onValueChange = { allow ->
                                onChange { current ->
                                    val nextMuted = if (allow) {
                                        current.notificationMutedApps - app.packageName
                                    } else {
                                        current.notificationMutedApps + app.packageName
                                    }
                                    current.copy(notificationMutedApps = nextMuted)
                                }
                            },
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val icon = if (inspection) {
                        null
                    } else {
                        rememberAppIcon(app.packageName, sizePx = 72, withoutBackground = true)
                    }
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = app.label.take(1).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = enabled, onCheckedChange = null)
                }
            }
        }
    }
}

@Composable
private fun WhatsAppAndVoiceQuickCard(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onTtsSpeechRateChange: (Float) -> Unit,
    showVoiceHints: Boolean,
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    var hasNotifAccess by remember {
        mutableStateOf(if (inspection) true else context.hasNotificationAccess())
    }
    if (!inspection) {
        LifecycleResumeEffect(Unit) {
            hasNotifAccess = context.hasNotificationAccess()
            onPauseOrDispose { }
        }
    }

    SettingsCard(
        title = stringResource(R.string.settings_card_notif_reader_title),
        subtitle = stringResource(R.string.settings_notif_auto_read_desc),
    ) {
        SwitchRow(
            title = stringResource(R.string.settings_notif_auto_read),
            subtitle = null,
            checked = settings.whatsappAutoRead,
        ) { v -> onChange { it.copy(whatsappAutoRead = v) } }

        AnimatedVisibility(settings.whatsappAutoRead) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwitchRow(
                    title = stringResource(R.string.settings_whatsapp_include_groups),
                    subtitle = stringResource(R.string.settings_whatsapp_include_groups_desc),
                    checked = settings.whatsappIncludeGroups,
                ) { v -> onChange { it.copy(whatsappIncludeGroups = v) } }

                if (!hasNotifAccess) {
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(stringResource(R.string.settings_whatsapp_grant_access))
                    }
                } else if (showVoiceHints) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.settings_whatsapp_access_granted),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SliderRow(
                title = stringResource(R.string.settings_tts_speech_rate),
                value = settings.ttsSpeechRate,
                range = TtsSpeechRateRange,
                steps = 7,
                onChange = onTtsSpeechRateChange,
            )
            val sampleText = stringResource(R.string.settings_tts_test_sample)
            FilledTonalButton(
                onClick = { if (!inspection) AudioCoordinator.speak(context, sampleText) },
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_tts_test))
            }
            if (showVoiceHints) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.settings_voice_commands_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}

// ---- Category 3: Appearance ----

@Composable
private fun AppearanceCategoryPane(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUiScaleChange: (Float) -> Unit,
) {
    SettingsCard(title = stringResource(R.string.settings_card_theme_title)) {
        Choice(
            title = stringResource(R.string.settings_theme),
            options = listOf(
                ThemeMode.SYSTEM to stringResource(R.string.option_system),
                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                ThemeMode.DARK to stringResource(R.string.theme_dark),
            ),
            selected = settings.themeMode,
            onSelect = { v -> onChange { it.copy(themeMode = v) } },
        )

        AccentPicker(selected = settings.accentColor, onSelect = { v -> onChange { it.copy(accentColor = v) } })

        Choice(
            title = stringResource(R.string.settings_background),
            options = listOf(
                BackgroundStyle.SOLID to stringResource(R.string.background_solid),
                BackgroundStyle.WALLPAPER to stringResource(R.string.background_wallpaper),
                BackgroundStyle.GRADIENT to stringResource(R.string.background_gradient),
            ),
            selected = settings.background,
            onSelect = { v -> onChange { it.copy(background = v) } },
        )
        AnimatedVisibility(settings.background == BackgroundStyle.SOLID) {
            BackgroundColorPicker(settings.backgroundColor) { v -> onChange { it.copy(backgroundColor = v) } }
        }
        AnimatedVisibility(settings.background == BackgroundStyle.GRADIENT) {
            SwitchRow(
                stringResource(R.string.settings_particles),
                stringResource(R.string.settings_particles_desc),
                settings.gradientParticles,
            ) { v -> onChange { it.copy(gradientParticles = v) } }
        }

        SwitchRow(
            stringResource(R.string.settings_fullscreen),
            stringResource(R.string.settings_fullscreen_desc),
            settings.fullscreen,
        ) { v -> onChange { it.copy(fullscreen = v) } }
    }

    SettingsCard(title = stringResource(R.string.settings_card_display_title)) {
        Choice(
            title = stringResource(R.string.settings_language),
            options = listOf(
                AppLanguage.SYSTEM to stringResource(R.string.option_system),
                AppLanguage.ES to stringResource(R.string.language_es),
                AppLanguage.EN to stringResource(R.string.language_en),
            ),
            selected = settings.appLanguage,
            onSelect = { v -> onChange { it.copy(appLanguage = v) } },
        )

        SliderRow(
            title = stringResource(R.string.settings_ui_scale),
            value = settings.uiScale,
            range = UiScaleRange,
            steps = 9,
            onChange = onUiScaleChange,
        )

        Choice(
            title = stringResource(R.string.settings_time_format),
            options = listOf(
                TimeFormat.SYSTEM to stringResource(R.string.option_auto),
                TimeFormat.H12 to stringResource(R.string.time_12h),
                TimeFormat.H24 to stringResource(R.string.time_24h),
            ),
            selected = settings.timeFormat,
            onSelect = { v -> onChange { it.copy(timeFormat = v) } },
        )

        Choice(
            title = stringResource(R.string.settings_temperature),
            options = listOf(
                TemperatureUnit.AUTO to stringResource(R.string.option_auto),
                TemperatureUnit.CELSIUS to stringResource(R.string.temperature_celsius),
                TemperatureUnit.FAHRENHEIT to stringResource(R.string.temperature_fahrenheit),
            ),
            selected = settings.temperatureUnit,
            onSelect = { v -> onChange { it.copy(temperatureUnit = v) } },
        )
    }
}

// ---- Category 4: Dashboard & Dock (+ Collapsed Advanced) ----

private val ESSENTIAL_DOCK_ELEMENTS = listOf(
    DockElement.WEATHER to R.string.element_weather,
    DockElement.CLOCK to R.string.element_clock,
    DockElement.APPS to R.string.apps,
    DockElement.ASSISTANT to R.string.voice_mic_button,
)

@Composable
private fun PanelAndDockCategoryPane(
    settings: LauncherSettings,
    grid: GridSpec,
    gridError: GridSpec?,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onWeatherPositionChange: (WeatherPosition) -> Unit,
    onSpeedSceneChange: (Boolean) -> Unit,
    onRocketKmhChange: (Int) -> Unit,
    onMenuIconScaleChange: (Float) -> Unit,
    onMotionGlowSensitivityChange: (Float) -> Unit,
    onMotionGlowSmoothnessChange: (Float) -> Unit,
    onMotionGlowTest: () -> Unit,
    onElementVisibilityChange: (DockElement, Boolean) -> Unit,
    onGridChange: (GridSpec) -> Unit,
) {
    SettingsCard(title = stringResource(R.string.settings_card_cards_dock_title)) {
        Stepper(stringResource(R.string.settings_module_roundness), settings.moduleCornerDp, ModuleCornerRange, step = 4) { v ->
            onChange { it.copy(moduleCornerDp = v.coerceIn(ModuleCornerRange)) }
        }

        Choice(
            title = stringResource(R.string.settings_dock_icon_size),
            options = listOf(
                DockIconSize.SMALL to stringResource(R.string.size_small),
                DockIconSize.MEDIUM to stringResource(R.string.size_medium),
                DockIconSize.LARGE to stringResource(R.string.size_large),
            ),
            selected = settings.dockIconSize,
            onSelect = { v -> onChange { it.copy(dockIconSize = v) } },
        )

        Choice(
            title = stringResource(R.string.settings_app_menu),
            options = listOf(
                AppMenuStyle.BOTTOM_SHEET to stringResource(R.string.app_menu_bottom_sheet),
                AppMenuStyle.SWIPE_PAGE to stringResource(R.string.app_menu_swipe_page),
            ),
            selected = settings.appMenuStyle,
            onSelect = { v -> onChange { it.copy(appMenuStyle = v) } },
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.settings_show), style = MaterialTheme.typography.titleMedium)
            ESSENTIAL_DOCK_ELEMENTS.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    pair.forEach { (element, label) ->
                        SwitchRow(
                            title = stringResource(label),
                            subtitle = null,
                            checked = element !in settings.hiddenElements,
                            onCheckedChange = { onElementVisibilityChange(element, it) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    SettingsCard(title = stringResource(R.string.settings_grid)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Stepper(stringResource(R.string.settings_columns), grid.columns, GridColumnsRange) {
                    onGridChange(grid.copy(columns = it))
                }
                Stepper(stringResource(R.string.settings_rows), grid.rows, GridRowsRange) {
                    onGridChange(grid.copy(rows = it))
                }
            }
            Spacer(Modifier.width(20.dp))
            GridPreview(grid, Modifier.width(164.dp))
        }
        var lastError by remember { mutableStateOf(gridError) }
        SideEffect { if (gridError != null) lastError = gridError }
        AnimatedVisibility(gridError != null) {
            Text(
                text = (gridError ?: lastError)?.let {
                    stringResource(R.string.settings_grid_error, it.columns / LayoutDefinition.COLUMN_SCALE, it.rows)
                }.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    // Collapsed Advanced Card: keeps legacy launcher options tucked away without losing functionality
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(if (advancedExpanded) 180f else 0f, label = "advChevron")

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { advancedExpanded = !advancedExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_card_advanced_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.settings_card_advanced_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                )
            }

            AnimatedVisibility(
                visible = advancedExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Choice(
                        title = stringResource(R.string.settings_weather_position),
                        options = listOf(
                            WeatherPosition.LEFT to stringResource(R.string.position_left),
                            WeatherPosition.CENTER to stringResource(R.string.position_center),
                            WeatherPosition.RIGHT to stringResource(R.string.position_right),
                        ),
                        selected = settings.weatherPosition,
                        onSelect = onWeatherPositionChange,
                        enabled = { it != WeatherPosition.CENTER || !settings.speedScene },
                        note = if (settings.speedScene) stringResource(R.string.settings_weather_center_unavailable) else null,
                    )

                    SwitchRow(
                        stringResource(R.string.settings_speed_scene),
                        stringResource(R.string.settings_speed_scene_desc),
                        settings.speedScene,
                        onCheckedChange = onSpeedSceneChange,
                    )
                    AnimatedVisibility(settings.speedScene) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            val mph = SpeedUnits.usesMph(settings.speedUnit, androidx.compose.ui.text.intl.Locale.current.region)
                            Stepper(
                                stringResource(R.string.settings_rocket_from, SpeedUnits.label(mph)),
                                SpeedUnits.display(settings.rocketKmh.toFloat(), mph).roundToInt(),
                                if (mph) 15..125 else 20..200,
                                step = if (mph) 5 else 10,
                                onChange = { onRocketKmhChange(SpeedUnits.toKmh(it.toFloat(), mph).roundToInt()) },
                            )
                            val vehicleColor = Color(settings.vehicleColor.argb)
                            val ground = MaterialTheme.colorScheme.outlineVariant
                            Catalog(
                                title = stringResource(R.string.settings_vehicle_shape),
                                options = listOf(
                                    VehicleShape.CAR to stringResource(R.string.vehicle_car),
                                    VehicleShape.SPORTS to stringResource(R.string.vehicle_sports),
                                    VehicleShape.SUV to stringResource(R.string.vehicle_suv),
                                    VehicleShape.PICKUP to stringResource(R.string.vehicle_pickup),
                                    VehicleShape.VAN to stringResource(R.string.vehicle_van),
                                    VehicleShape.BUS to stringResource(R.string.vehicle_bus),
                                    VehicleShape.MOTORBIKE to stringResource(R.string.vehicle_motorbike),
                                ),
                                selected = settings.vehicleShape,
                                onSelect = { v -> onChange { it.copy(vehicleShape = v) } },
                            ) { shape, preview ->
                                VehicleThumbnail(shape, vehicleColor, ground, preview.background(MaterialTheme.colorScheme.surfaceContainerHighest))
                            }
                            Catalog(
                                title = stringResource(R.string.settings_scene_theme),
                                options = listOf(
                                    SceneTheme.CITY to stringResource(R.string.scene_city),
                                    SceneTheme.COUNTRYSIDE to stringResource(R.string.scene_countryside),
                                    SceneTheme.BEACH to stringResource(R.string.scene_beach),
                                    SceneTheme.DESERT to stringResource(R.string.scene_desert),
                                    SceneTheme.SNOW to stringResource(R.string.scene_snow),
                                ),
                                selected = settings.sceneTheme,
                                onSelect = { v -> onChange { it.copy(sceneTheme = v) } },
                            ) { theme, preview -> SceneThumbnail(theme, preview) }
                        }
                    }

                    SwitchRow(
                        stringResource(R.string.settings_speed_dial),
                        stringResource(if (settings.speedScene) R.string.settings_speed_dial_desc_scene else R.string.settings_speed_dial_desc),
                        settings.showSpeedDial,
                    ) { v -> onChange { it.copy(showSpeedDial = v) } }

                    AnimatedVisibility(settings.speedScene || settings.showSpeedDial) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Choice(
                                title = stringResource(R.string.settings_speed_unit),
                                options = listOf(
                                    SpeedUnit.AUTO to stringResource(R.string.option_auto),
                                    SpeedUnit.KMH to SpeedUnits.label(mph = false),
                                    SpeedUnit.MPH to SpeedUnits.label(mph = true),
                                ),
                                selected = settings.speedUnit,
                                onSelect = { v -> onChange { it.copy(speedUnit = v) } },
                            )
                            Choice(
                                title = stringResource(R.string.settings_speed_source),
                                options = listOf(
                                    SpeedSource.GPS to stringResource(R.string.speed_source_gps),
                                    SpeedSource.SENSORS to stringResource(R.string.speed_source_sensors),
                                ),
                                selected = settings.speedSource,
                                onSelect = { v -> onChange { it.copy(speedSource = v) } },
                            )
                            Choice(
                                title = stringResource(R.string.settings_speed_dial_style),
                                options = listOf(
                                    SpeedDialStyle.CIRCLE to stringResource(R.string.speed_dial_circle),
                                    SpeedDialStyle.INLINE to stringResource(R.string.speed_dial_inline),
                                ),
                                selected = settings.speedDialStyle,
                                onSelect = { v -> onChange { it.copy(speedDialStyle = v) } },
                            )
                        }
                    }

                    SwitchRow(
                        stringResource(R.string.settings_motion_glow),
                        stringResource(R.string.settings_motion_glow_desc),
                        settings.motionGlow,
                    ) { v -> onChange { it.copy(motionGlow = v) } }
                    AnimatedVisibility(settings.motionGlow) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SliderRow(
                                title = stringResource(R.string.settings_motion_glow_sensitivity),
                                value = settings.motionGlowSensitivity,
                                range = MotionGlowSensitivityRange,
                                steps = 14,
                                onChange = onMotionGlowSensitivityChange,
                            )
                            SliderRow(
                                title = stringResource(R.string.settings_motion_glow_smoothness),
                                value = settings.motionGlowSmoothness,
                                range = MotionGlowSmoothnessRange,
                                steps = 9,
                                onChange = onMotionGlowSmoothnessChange,
                            )
                            Choice(
                                title = stringResource(R.string.settings_motion_source),
                                options = listOf(
                                    MotionSource.SENSORS_AND_GPS to stringResource(R.string.motion_source_sensors_gps),
                                    MotionSource.GPS_ONLY to stringResource(R.string.motion_source_gps),
                                ),
                                selected = settings.motionSource,
                                onSelect = { v -> onChange { it.copy(motionSource = v) } },
                            )
                            val accent = MaterialTheme.colorScheme.primary
                            ColorSwatches(
                                options = GlowColor.entries.map { it to (it.argb?.let(::Color) ?: accent) },
                                selected = settings.motionGlowColor,
                                onSelect = { v -> onChange { it.copy(motionGlowColor = v) } },
                            )
                            FilledTonalButton(onClick = onMotionGlowTest, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_motion_glow_test))
                            }
                        }
                    }

                    FloatingIslandSettings(settings, onChange)

                    SliderRow(
                        title = stringResource(R.string.settings_menu_icon_size),
                        value = settings.menuIconScale,
                        range = MenuIconScaleRange,
                        steps = 14,
                        onChange = onMenuIconScaleChange,
                    )
                    SwitchRow(
                        stringResource(R.string.settings_smooth_animations),
                        stringResource(R.string.settings_smooth_animations_desc),
                        settings.smoothAnimations,
                    ) { v -> onChange { it.copy(smoothAnimations = v) } }
                    SwitchRow(
                        stringResource(R.string.settings_app_labels),
                        stringResource(R.string.settings_app_labels_desc),
                        settings.showAppLabels,
                    ) { v -> onChange { it.copy(showAppLabels = v) } }

                    // Updates live prominently in the Smart Drive category.
                }
            }
        }
    }

    Text(
        text = stringResource(R.string.settings_weather_attribution),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

// ---- Reusable Controls ----

private val ACCENT_LABELS = listOf(
    AccentColor.BLUE to R.string.accent_blue,
    AccentColor.TEAL to R.string.accent_teal,
    AccentColor.GREEN to R.string.accent_green,
    AccentColor.PURPLE to R.string.accent_purple,
    AccentColor.PINK to R.string.accent_pink,
    AccentColor.ORANGE to R.string.accent_orange,
    AccentColor.RED to R.string.accent_red,
    AccentColor.DYNAMIC to R.string.accent_dynamic,
)

@Composable
private fun AccentPicker(selected: AccentColor, onSelect: (AccentColor) -> Unit) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val options = ACCENT_LABELS.filter { (accent, _) ->
        accent != AccentColor.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.settings_accent), style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            options.forEach { (accent, label) ->
                Column(
                    Modifier.selectable(accent == selected, role = Role.RadioButton) { onSelect(accent) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val fill = if (accent == AccentColor.DYNAMIC) DynamicSwatch else SolidColor(accent.swatch(dark))
                    Swatch(fill, accent == selected, outlined = false, checkTint = Color.White)
                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

private val BACKGROUND_PRESETS = listOf(
    0xFF000000, 0xFF1C1C1E, 0xFF0B1A2E, 0xFF0F2A1E, 0xFF2B0F14, 0xFF241334, 0xFFF2F2F7,
).map { it.toInt() }

@Composable
private fun BackgroundColorPicker(selected: Int?, onSelect: (Int?) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val custom = selected?.takeIf { it !in BACKGROUND_PRESETS }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.settings_background_color), style = MaterialTheme.typography.titleMedium)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ColorSwatches(
                options = listOf<Pair<Int?, Color>>(null to MaterialTheme.colorScheme.surface) + BACKGROUND_PRESETS.map { it to Color(it) },
                selected = selected,
                onSelect = onSelect,
            )
            Swatch(
                fill = custom?.let { SolidColor(Color(it)) } ?: CustomSwatch,
                selected = custom != null,
                outlined = true,
                checkTint = if (custom != null && Color(custom).luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.selectable(custom != null, role = Role.Button) { editing = true },
            )
            Text(stringResource(R.string.background_color_custom), style = MaterialTheme.typography.labelLarge)
        }
    }
    if (editing) {
        CustomColorDialog(
            initial = Color(selected ?: MaterialTheme.colorScheme.surface.toArgb()),
            onDismiss = { editing = false },
            onConfirm = { onSelect(it.toArgb()); editing = false },
        )
    }
}

@Composable
private fun CustomColorDialog(initial: Color, onDismiss: () -> Unit, onConfirm: (Color) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) } }
    var hue by remember { mutableStateOf(hsv[0]) }
    var saturation by remember { mutableStateOf(hsv[1]) }
    var value by remember { mutableStateOf(hsv[2]) }
    val color = Color.hsv(hue, saturation, value)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onConfirm(color) }) { Text(stringResource(R.string.background_color_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.background_color_custom)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(color)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                )
                Text(stringResource(R.string.color_hue), style = MaterialTheme.typography.labelLarge)
                Slider(value = hue, onValueChange = { hue = it }, valueRange = 0f..360f)
                Text(stringResource(R.string.color_saturation), style = MaterialTheme.typography.labelLarge)
                Slider(value = saturation, onValueChange = { saturation = it })
                Text(stringResource(R.string.color_brightness), style = MaterialTheme.typography.labelLarge)
                Slider(value = value, onValueChange = { value = it })
            }
        },
    )
}

private val CustomSwatch = Brush.sweepGradient(
    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
)

@Composable
private fun <T> ColorSwatches(options: List<Pair<T, Color>>, selected: T, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEach { (value, color) ->
            Swatch(
                fill = SolidColor(color),
                selected = value == selected,
                outlined = true,
                checkTint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.selectable(value == selected, role = Role.RadioButton) { onSelect(value) },
            )
        }
    }
}

@Composable
private fun Swatch(fill: Brush, selected: Boolean, outlined: Boolean, checkTint: Color, modifier: Modifier = Modifier) {
    val ring = when {
        selected -> MaterialTheme.colorScheme.onSurface
        outlined -> MaterialTheme.colorScheme.outline
        else -> Color.Transparent
    }
    Box(
        modifier
            .size(48.dp)
            .border(if (selected) 3.dp else 1.dp, ring, CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = checkTint, modifier = Modifier.size(18.dp))
    }
}

private val DynamicSwatch = Brush.sweepGradient(
    listOf(Color(0xFF4285F4), Color(0xFFEA4335), Color(0xFFFBBC05), Color(0xFF34A853), Color(0xFF4285F4)),
)

@Composable
private fun <T> Catalog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    preview: @Composable (T, Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier
                        .width(128.dp)
                        .clip(shape)
                        .border(
                            if (isSelected) 3.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape,
                        )
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .selectable(isSelected, role = Role.RadioButton) { onSelect(value) }
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    preview(value, Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(10.dp)))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> Choice(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    enabled: (T) -> Boolean = { true },
    note: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (value, label) ->
                val isEnabled = enabled(value)
                SegmentedButton(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    enabled = isEnabled,
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    icon = {
                        if (!isEnabled) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        } else {
                            SegmentedButtonDefaults.Icon(selected == value)
                        }
                    },
                ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        if (note != null) {
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle == null) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            } else {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun FloatingIslandSettings(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    var canDraw by remember { mutableStateOf(if (inspection) true else FloatingIsland.canDraw(context)) }
    var canSeeFront by remember { mutableStateOf(if (inspection) true else ForegroundSource.canRead(context)) }
    if (!inspection) {
        LifecycleResumeEffect(Unit) {
            canDraw = FloatingIsland.canDraw(context)
            canSeeFront = ForegroundSource.canRead(context)
            onPauseOrDispose { }
        }
    }
    SwitchRow(
        stringResource(R.string.settings_floating_island),
        stringResource(R.string.settings_floating_island_desc),
        settings.floatingIsland,
    ) { v -> onChange { it.copy(floatingIsland = v) } }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    SwitchRow(
        stringResource(R.string.settings_music_bars),
        stringResource(R.string.settings_music_bars_desc),
        settings.musicReactiveBars,
    ) { v ->
        if (!inspection && v && !MusicLevels.canListen(context)) micPermission.launch(Manifest.permission.RECORD_AUDIO)
        onChange { it.copy(musicReactiveBars = v) }
    }
    AnimatedVisibility(settings.floatingIsland) {
        SwitchRow(
            stringResource(R.string.settings_floating_island_shrink),
            stringResource(R.string.settings_floating_island_shrink_desc),
            settings.floatingIslandShrink,
        ) { v -> onChange { it.copy(floatingIslandShrink = v) } }
    }
    AnimatedVisibility(settings.floatingIsland && !canDraw) {
        FilledTonalButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            modifier = Modifier.height(48.dp),
        ) { Text(stringResource(R.string.settings_reverse_permission)) }
    }
    AnimatedVisibility(settings.floatingIsland && !canSeeFront) {
        FilledTonalButton(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            modifier = Modifier.height(48.dp),
        ) { Text(stringResource(R.string.settings_floating_island_usage)) }
    }
}

@Composable
private fun UpdateSettings(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installed = remember { UpdateSource.currentVersion(context) }
    val isBeta = remember(installed) { UpdateSource.isBetaInstalled(context) }
    var release by remember { mutableStateOf<AppRelease?>(null) }
    var rollbackTarget by remember { mutableStateOf<AppRelease?>(null) }
    var showRollbackDialog by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }
    var statusArg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var canNotify by remember { mutableStateOf(UpdateNotifier.canNotify(context)) }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canNotify = it }

    if (showRollbackDialog) {
        val target = rollbackTarget
        if (target != null) {
            AlertDialog(
                onDismissRequest = { showRollbackDialog = false },
                title = { Text(stringResource(R.string.settings_updates_rollback_title, target.version)) },
                text = { Text(stringResource(R.string.settings_updates_rollback_msg, target.version)) },
                confirmButton = {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(target.apkUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                    ) {
                        Text(stringResource(R.string.settings_updates_rollback_download))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                showRollbackDialog = false
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${context.packageName}"),
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                        ) {
                            Text(stringResource(R.string.settings_updates_rollback_open_settings))
                        }
                        TextButton(onClick = { showRollbackDialog = false }) {
                            Text(stringResource(R.string.close))
                        }
                    }
                },
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.settings_updates_version, installed), style = MaterialTheme.typography.bodyLarge)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isBeta) Color(0xFF38BDF8).copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(if (isBeta) R.string.settings_updates_badge_beta else R.string.settings_updates_badge_stable),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isBeta) Color(0xFF7CD4F0) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                stringResource(R.string.settings_updates_keep),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Row 1: Stable check & Beta test mode button
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    status = R.string.settings_updates_checking
                    statusArg = ""
                    scope.launch {
                        val latest = UpdateSource.latest()
                        release = latest?.takeIf { AppVersion.isNewer(it.version, installed) }
                        statusArg = release?.version.orEmpty()
                        status = when {
                            latest == null -> R.string.settings_updates_error
                            release != null -> R.string.settings_updates_available
                            else -> R.string.settings_updates_latest
                        }
                        busy = false
                    }
                },
                modifier = Modifier.height(48.dp),
            ) { Text(stringResource(R.string.settings_updates_check)) }

            FilledTonalButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    status = R.string.settings_updates_checking
                    statusArg = ""
                    scope.launch {
                        val beta = UpdateSource.latestBeta()
                        when {
                            beta == null -> {
                                release = null
                                status = R.string.settings_updates_beta_none
                            }
                            beta.version == installed -> {
                                release = null
                                statusArg = beta.version
                                status = R.string.settings_updates_beta_already
                            }
                            else -> {
                                release = beta
                                statusArg = beta.version
                                status = R.string.settings_updates_beta_available
                            }
                        }
                        busy = false
                    }
                },
                modifier = Modifier.height(48.dp),
            ) { Text(stringResource(R.string.settings_updates_try_beta)) }

            if (isBeta) {
                FilledTonalButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        status = R.string.settings_updates_checking
                        statusArg = ""
                        scope.launch {
                            val stable = UpdateSource.latest()
                            if (stable == null) {
                                status = R.string.settings_updates_rollback_unavailable
                            } else if (AppVersion.isNewer(stable.version, installed)) {
                                // Promoted to official newer version: install in-place
                                release = stable
                                statusArg = stable.version
                                status = R.string.settings_updates_available
                            } else {
                                rollbackTarget = stable
                                showRollbackDialog = true
                                status = null
                            }
                            busy = false
                        }
                    },
                    modifier = Modifier.height(48.dp),
                ) { Text(stringResource(R.string.settings_updates_rollback)) }
            }
        }

        // Install button for whichever release (stable or beta) is ready
        release?.let { r ->
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    status = R.string.settings_updates_downloading
                    scope.launch {
                        if (!UpdateSource.install(context, r)) status = R.string.settings_updates_error
                        busy = false
                    }
                },
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    stringResource(
                        if (r.isPrerelease) R.string.settings_updates_beta_install else R.string.settings_updates_install,
                    ),
                )
            }
        }

        status?.let {
            Text(stringResource(it, statusArg), style = MaterialTheme.typography.bodyMedium)
        }
        SwitchRow(
            stringResource(R.string.settings_updates_notify),
            stringResource(R.string.settings_updates_notify_desc),
            settings.updateNotify,
        ) { v -> onChange { it.copy(updateNotify = v) } }
        AnimatedVisibility(settings.updateNotify && !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            FilledTonalButton(
                onClick = { notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.height(48.dp),
            ) { Text(stringResource(R.string.settings_updates_allow_notifications)) }
        }
    }
}

@Composable
private fun SliderRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    var dragged by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.percent, (dragged * 100).roundToInt()),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = dragged,
            onValueChange = { dragged = it },
            onValueChangeFinished = { if (dragged != value) onChange(dragged) },
            valueRange = range,
            steps = steps,
        )
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, step: Int = 1, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onChange(value - step) }, enabled = value > range.first, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.stepper_decrease, label))
        }
        Text(
            text = "$value",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(48.dp),
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onChange(value + step) }, enabled = value < range.last, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.stepper_increase, label))
        }
    }
}

@Composable
private fun GridPreview(grid: GridSpec, modifier: Modifier = Modifier) {
    Column(
        modifier
            .aspectRatio(16f / 10f)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(10.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(grid.rows) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(grid.columns) {
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(3.dp)),
                    )
                }
            }
        }
    }
}
