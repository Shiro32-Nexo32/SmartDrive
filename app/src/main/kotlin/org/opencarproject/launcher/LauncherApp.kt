package org.opencarproject.launcher

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.opencarproject.launcher.audio.AudioCoordinator
import org.opencarproject.launcher.data.source.SettingsDataSource
import org.opencarproject.launcher.presentation.overlay.CarOverlayHud
import org.opencarproject.launcher.presentation.update.UpdateNotifier
import org.opencarproject.launcher.presentation.widget.VolumeOverlay
import org.opencarproject.launcher.presentation.widget.FloatingIsland
import org.opencarproject.launcher.presentation.common.MusicLevels
import org.opencarproject.launcher.whatsapp.WhatsAppReader

/**
 * Starts what must work without the home screen being open: audio coordination, WhatsApp reader
 * preferences, the floating music island, volume overlay, and update notifier follow the settings
 * from process start.
 */
class LauncherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MainScope().launch { SettingsDataSource(this@LauncherApp).settingsFlow.collect {
            AudioCoordinator.apply(this@LauncherApp, it)
            WhatsAppReader.apply(it)
            FloatingIsland.apply(this@LauncherApp, it)
            CarOverlayHud.updateSettings(it)
            MusicLevels.apply(it)
            VolumeOverlay.apply(this@LauncherApp, it)
            UpdateNotifier.apply(this@LauncherApp, it)
        } }
    }
}
