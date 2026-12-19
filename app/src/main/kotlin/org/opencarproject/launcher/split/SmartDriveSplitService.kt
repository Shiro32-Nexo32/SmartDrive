package org.opencarproject.launcher.split

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import org.opencarproject.launcher.core.model.SplitScreenMode

/**
 * Optional minimal [AccessibilityService] for Xiaomi HyperOS / MIUI devices where Android ignores
 * `FLAG_ACTIVITY_LAUNCH_ADJACENT` from a full-screen activity.
 *
 * Privacy guarantee: `canRetrieveWindowContent="false"` and no accessibility events are processed.
 * It only dispatches [GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN] when the user taps Maps or Casa.
 */
class SmartDriveSplitService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        private const val SPLIT_LAUNCH_DELAY_MS = 450L
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        private var instance: SmartDriveSplitService? = null

        /** `true` when running on a Xiaomi / Redmi / POCO device. */
        fun isXiaomiDevice(): Boolean {
            val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
            val brand = Build.BRAND.orEmpty().lowercase()
            return "xiaomi" in manufacturer ||
                "redmi" in manufacturer ||
                "poco" in manufacturer ||
                "xiaomi" in brand ||
                "redmi" in brand ||
                "poco" in brand
        }

        /** `true` when [mode] resolves to Xiaomi HyperOS split-screen behavior. */
        fun shouldUseXiaomiMode(mode: SplitScreenMode): Boolean = when (mode) {
            SplitScreenMode.XIAOMI_HYPEROS -> true
            SplitScreenMode.STANDARD -> false
            SplitScreenMode.AUTO -> isXiaomiDevice()
        }

        /** `true` when the user has enabled Smart Drive's split-screen Accessibility service. */
        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val enabledServices = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                )
            }.getOrNull().orEmpty()
            val component = ComponentName(context, SmartDriveSplitService::class.java).flattenToString()
            return enabledServices.split(':').any { it.equals(component, ignoreCase = true) }
        }

        /**
         * Triggers system split-screen (`GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN`) and launches one of
         * [candidateIntents] after a short delay so HyperOS places Maps beside Smart Drive.
         *
         * Returns `true` if the Accessibility service is active and handled the dispatch.
         */
        @Suppress("DEPRECATION")
        fun trySplitAndLaunch(
            context: Context,
            candidateIntents: List<Intent>,
        ): Boolean {
            val service = instance ?: return false
            val triggered = runCatching {
                service.performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            }.getOrDefault(false)
            if (!triggered) return false

            mainHandler.postDelayed({
                for (intent in candidateIntents) {
                    if (runCatching { context.startActivity(intent) }.isSuccess) break
                }
            }, SPLIT_LAUNCH_DELAY_MS)
            return true
        }
    }
}
