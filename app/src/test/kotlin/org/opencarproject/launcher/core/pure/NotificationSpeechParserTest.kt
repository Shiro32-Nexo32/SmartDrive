package org.opencarproject.launcher.core.pure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationSpeechParserTest {

    @Test
    fun readsAnyAllowedAppNotification() {
        val raw = RawAppNotification(
            packageName = "org.telegram.messenger",
            appName = "Telegram",
            isOngoing = false,
            isGroupSummary = false,
            category = "msg",
            title = "Carlos",
            text = "Ya estoy saliendo",
        )
        val parsed = NotificationSpeechParser.extract(
            raw = raw,
            mutedPackages = emptySet(),
            includeWhatsAppGroups = false,
            ownPackageName = "com.smartdrive",
        )
        assertNotNull(parsed)
        assertEquals("Notificación de Telegram: Carlos. Ya estoy saliendo", parsed!!.utterance)
    }

    @Test
    fun skipsMutedAppsOwnAppAndNavigationOrMediaNoise() {
        val base = RawAppNotification(
            packageName = "com.google.android.gm",
            appName = "Gmail",
            isOngoing = false,
            isGroupSummary = false,
            category = "email",
            title = "Banco",
            text = "Confirmación de pago",
        )
        assertNull(
            NotificationSpeechParser.extract(
                raw = base,
                mutedPackages = setOf("com.google.android.gm"),
                includeWhatsAppGroups = false,
                ownPackageName = "com.smartdrive",
            ),
        )
        assertNull(
            NotificationSpeechParser.extract(
                raw = base.copy(packageName = "com.smartdrive"),
                mutedPackages = emptySet(),
                includeWhatsAppGroups = false,
                ownPackageName = "com.smartdrive",
            ),
        )
        assertNull(
            NotificationSpeechParser.extract(
                raw = base.copy(packageName = "com.google.android.apps.maps", category = "navigation"),
                mutedPackages = emptySet(),
                includeWhatsAppGroups = false,
                ownPackageName = "com.smartdrive",
            ),
        )
    }

    @Test
    fun delegatesWhatsAppAndRespectsGroupPreference() {
        val waGroup = RawAppNotification(
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            isOngoing = false,
            isGroupSummary = false,
            category = "msg",
            title = "Familia",
            text = "Nos vemos luego",
            conversationTitle = "Familia",
            isGroupConversation = true,
            lastMessageSender = "Mamá",
            lastMessageText = "Nos vemos luego",
        )
        assertNull(
            NotificationSpeechParser.extract(
                raw = waGroup,
                mutedPackages = emptySet(),
                includeWhatsAppGroups = false,
                ownPackageName = "com.smartdrive",
            ),
        )
        val allowed = NotificationSpeechParser.extract(
            raw = waGroup,
            mutedPackages = emptySet(),
            includeWhatsAppGroups = true,
            ownPackageName = "com.smartdrive",
        )
        assertNotNull(allowed)
        assertEquals("Mensaje de Mamá: Nos vemos luego", allowed!!.utterance)
    }
}
