package org.opencarproject.launcher.core.pure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun parsesMediaCommandsWithAccentsAndPunctuation() {
        assertEquals(VoiceCommand.PlayMusic, VoiceCommandParser.parse("reproduce"))
        assertEquals(VoiceCommand.PlayMusic, VoiceCommandParser.parse("¡Pon música!"))
        assertEquals(VoiceCommand.PlayMusic, VoiceCommandParser.parse("continúa"))
        assertEquals(VoiceCommand.PlayMusic, VoiceCommandParser.parse("continua"))
        assertEquals(VoiceCommand.PauseMusic, VoiceCommandParser.parse("Pausa"))
        assertEquals(VoiceCommand.PauseMusic, VoiceCommandParser.parse("para"))
        assertEquals(VoiceCommand.PauseMusic, VoiceCommandParser.parse("pausa la música"))
        assertEquals(VoiceCommand.NextTrack, VoiceCommandParser.parse("siguiente"))
        assertEquals(VoiceCommand.NextTrack, VoiceCommandParser.parse("Siguiente canción"))
        assertEquals(VoiceCommand.PreviousTrack, VoiceCommandParser.parse("anterior"))
        assertEquals(VoiceCommand.PreviousTrack, VoiceCommandParser.parse("canción anterior"))
    }

    @Test
    fun parsesHomeNavigationCommands() {
        assertEquals(VoiceCommand.NavigateHome, VoiceCommandParser.parse("llévame a casa"))
        assertEquals(VoiceCommand.NavigateHome, VoiceCommandParser.parse("Llevame a casa"))
        assertEquals(VoiceCommand.NavigateHome, VoiceCommandParser.parse("navega a casa"))
        assertEquals(VoiceCommand.NavigateHome, VoiceCommandParser.parse("llévame a mi casa"))
    }

    @Test
    fun parsesDestinationNavigationPreservingOriginalText() {
        assertEquals(
            VoiceCommand.NavigateTo("Plaza de España"),
            VoiceCommandParser.parse("llévame a Plaza de España"),
        )
        assertEquals(
            VoiceCommand.NavigateTo("Calle Gran Vía 28"),
            VoiceCommandParser.parse("Navega a Calle Gran Vía 28"),
        )
        assertEquals(
            VoiceCommand.NavigateTo("aeropuerto de Barajas"),
            VoiceCommandParser.parse("llévame al aeropuerto de Barajas"),
        )
    }

    @Test
    fun parsesPlaceSearchCommands() {
        assertEquals(
            VoiceCommand.SearchPlace("gasolinera cercana"),
            VoiceCommandParser.parse("busca gasolinera cercana"),
        )
        assertEquals(
            VoiceCommand.SearchPlace("farmacia"),
            VoiceCommandParser.parse("busca en el mapa farmacia"),
        )
    }

    @Test
    fun parsesRestModeEnterAndExitWithoutCollision() {
        assertEquals(VoiceCommand.EnterRestMode, VoiceCommandParser.parse("activa modo descanso"))
        assertEquals(VoiceCommand.EnterRestMode, VoiceCommandParser.parse("modo descanso"))
        assertEquals(VoiceCommand.ExitRestMode, VoiceCommandParser.parse("salir de modo descanso"))
        assertEquals(VoiceCommand.ExitRestMode, VoiceCommandParser.parse("salir del modo descanso"))
        assertEquals(VoiceCommand.ExitRestMode, VoiceCommandParser.parse("volver"))
    }

    @Test
    fun parseBestSelectsFirstValidHypothesisOrFallsBackToUnknown() {
        val matched = VoiceCommandParser.parseBest(
            listOf("texto sin sentido", "llévame a Atocha"),
        )
        assertEquals(VoiceCommand.NavigateTo("Atocha"), matched)

        val unknown = VoiceCommandParser.parseBest(
            listOf("cuéntame un chiste", "qué tiempo hará mañana"),
        )
        assertTrue(unknown is VoiceCommand.Unknown)
        assertEquals("cuéntame un chiste", (unknown as VoiceCommand.Unknown).rawText)
    }

    @Test
    fun parsesOpenAppAndHudModeCommands() {
        assertEquals(VoiceCommand.OpenApp("YouTube"), VoiceCommandParser.parse("abre YouTube"))
        assertEquals(VoiceCommand.OpenApp("Waze"), VoiceCommandParser.parse("abrir Waze"))
        assertEquals(VoiceCommand.OpenApp("Spotify"), VoiceCommandParser.parse("abre la app de Spotify"))
        assertEquals(VoiceCommand.OpenApp("Google Maps"), VoiceCommandParser.parse("abre maps"))
        assertEquals(VoiceCommand.EnterHudMode, VoiceCommandParser.parse("modo hud"))
        assertEquals(VoiceCommand.EnterHudMode, VoiceCommandParser.parse("activa modo HUD"))
        assertEquals(VoiceCommand.ExitHudMode, VoiceCommandParser.parse("cerrar hud"))
        assertEquals(VoiceCommand.ExitHudMode, VoiceCommandParser.parse("volver a Smart Drive"))
    }

    @Test
    fun emptyOrIncompleteDestinationReturnsUnknown() {
        assertEquals(VoiceCommand.Unknown(""), VoiceCommandParser.parse("   "))
        assertTrue(VoiceCommandParser.parse("llévame a") is VoiceCommand.Unknown)
        assertTrue(VoiceCommandParser.parse("busca") is VoiceCommand.Unknown)
    }
}
