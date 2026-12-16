package org.opencarproject.launcher.core.pure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppNotificationParserTest {

    @Test
    fun extractsDirectMessageFromWhatsAppAndBusiness() {
        val raw = RawWhatsAppNotification(
            packageName = "com.whatsapp",
            isOngoing = false,
            isGroupSummary = false,
            category = "msg",
            title = "Laura (2 mensajes)",
            text = "Llego en cinco minutos",
            isGroupConversation = false,
            messageTimestamp = 1_000L,
        )
        val parsed = WhatsAppNotificationParser.extract(raw, includeGroups = false)
        assertNotNull(parsed)
        assertEquals("Laura", parsed!!.sender)
        assertEquals("Llego en cinco minutos", parsed.text)
        assertFalse(parsed.isGroup)
        assertEquals(
            "Mensaje de Laura: Llego en cinco minutos",
            WhatsAppNotificationParser.formatAnnouncement(parsed),
        )

        val business = raw.copy(packageName = "com.whatsapp.w4b", title = "Taller", text = "Coche listo")
        val parsedBusiness = WhatsAppNotificationParser.extract(business, includeGroups = false)
        assertNotNull(parsedBusiness)
        assertEquals("Taller", parsedBusiness!!.sender)
    }

    @Test
    fun ignoresNonWhatsAppPackagesCallsAndOngoingNotifications() {
        val telegram = RawWhatsAppNotification(
            packageName = "org.telegram.messenger",
            isOngoing = false,
            isGroupSummary = false,
            category = "msg",
            title = "Pedro",
            text = "Hola",
        )
        assertNull(WhatsAppNotificationParser.extract(telegram, includeGroups = true))

        val call = telegram.copy(packageName = "com.whatsapp", category = "call", text = "Llamada entrante")
        assertNull(WhatsAppNotificationParser.extract(call, includeGroups = true))

        val ongoing = telegram.copy(packageName = "com.whatsapp", isOngoing = true)
        assertNull(WhatsAppNotificationParser.extract(ongoing, includeGroups = true))
    }

    @Test
    fun filtersAndroidAndTextualSummaryNotifications() {
        val flagSummary = RawWhatsAppNotification(
            packageName = "com.whatsapp",
            isOngoing = false,
            isGroupSummary = true,
            category = "msg",
            title = "Laura",
            text = "Hola",
        )
        assertNull(WhatsAppNotificationParser.extract(flagSummary, includeGroups = true))

        val summaryTexts = listOf(
            "3 mensajes nuevos",
            "1 mensaje nuevo",
            "5 mensajes de 2 chats",
            "2 new messages",
            "4 messages from 2 chats",
            "Buscando mensajes nuevos",
            "Checking for new messages",
            "WhatsApp Web está activo",
        )
        for (summary in summaryTexts) {
            val notif = RawWhatsAppNotification(
                packageName = "com.whatsapp",
                isOngoing = false,
                isGroupSummary = false,
                category = "msg",
                title = "WhatsApp",
                text = summary,
            )
            assertNull("Expected summary '$summary' to be filtered", WhatsAppNotificationParser.extract(notif, includeGroups = true))
        }
    }

    @Test
    fun filtersGroupsByDefaultAndReadsThemWhenEnabled() {
        val messagingStyleGroup = RawWhatsAppNotification(
            packageName = "com.whatsapp",
            isOngoing = false,
            isGroupSummary = false,
            category = "msg",
            title = "Familia",
            text = "Nos vemos luego",
            conversationTitle = "Familia",
            isGroupConversation = true,
            lastMessageSender = "Mamá",
            lastMessageText = "Nos vemos luego",
            messageTimestamp = 2_000L,
        )
        assertNull(WhatsAppNotificationParser.extract(messagingStyleGroup, includeGroups = false))

        val allowed = WhatsAppNotificationParser.extract(messagingStyleGroup, includeGroups = true)
        assertNotNull(allowed)
        assertTrue(allowed!!.isGroup)
        assertEquals("Mamá", allowed.sender)
        assertEquals("Nos vemos luego", allowed.text)

        val titleColonGroup = RawWhatsAppNotification(
            packageName = "com.whatsapp",
            isOngoing = false,
            isGroupSummary = false,
            category = "msg",
            title = "Pádel (4 mensajes): Carlos",
            text = "Pista reservada a las 19:00",
        )
        assertNull(WhatsAppNotificationParser.extract(titleColonGroup, includeGroups = false))
        val allowedTitleGroup = WhatsAppNotificationParser.extract(titleColonGroup, includeGroups = true)
        assertNotNull(allowedTitleGroup)
        assertEquals("Carlos", allowedTitleGroup!!.sender)
        assertEquals("Pista reservada a las 19:00", allowedTitleGroup.text)
    }
}
