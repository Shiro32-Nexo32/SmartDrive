package org.opencarproject.launcher.core.pure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppMatcherTest {

    private val apps = listOf(
        LaunchableApp("com.google.android.youtube", "YouTube"),
        LaunchableApp("com.google.android.apps.youtube.music", "YouTube Music"),
        LaunchableApp("com.spotify.music", "Spotify"),
        LaunchableApp("com.waze", "Waze"),
        LaunchableApp("com.google.android.apps.maps", "Google Maps"),
        LaunchableApp("com.whatsapp", "WhatsApp"),
        LaunchableApp("com.instagram.android", "Instagram"),
    )

    @Test
    fun matchesExactAndPrefixPreferringShortest() {
        assertEquals("com.google.android.youtube", AppMatcher.findBestMatch("youtube", apps)?.packageName)
        assertEquals("com.google.android.apps.youtube.music", AppMatcher.findBestMatch("YouTube Music", apps)?.packageName)
        assertEquals("com.spotify.music", AppMatcher.findBestMatch("spotify", apps)?.packageName)
    }

    @Test
    fun matchesSpanishAliasesAndPhoneticTypos() {
        assertEquals("com.google.android.youtube", AppMatcher.findBestMatch("yt", apps)?.packageName)
        assertEquals("com.spotify.music", AppMatcher.findBestMatch("spoti", apps)?.packageName)
        assertEquals("com.waze", AppMatcher.findBestMatch("wace", apps)?.packageName)
        assertEquals("com.whatsapp", AppMatcher.findBestMatch("wasap", apps)?.packageName)
        assertEquals("com.google.android.apps.maps", AppMatcher.findBestMatch("maps", apps)?.packageName)
        assertEquals("com.instagram.android", AppMatcher.findBestMatch("insta", apps)?.packageName)
    }

    @Test
    fun returnsNullForBlankOrUnknownQuery() {
        assertNull(AppMatcher.findBestMatch("   ", apps))
        assertNull(AppMatcher.findBestMatch("aplicacioninexistente", apps))
        assertNull(AppMatcher.findBestMatch("spotify", emptyList()))
    }
}
