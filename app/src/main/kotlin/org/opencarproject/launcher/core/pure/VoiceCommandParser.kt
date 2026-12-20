package org.opencarproject.launcher.core.pure

import java.text.Normalizer
import java.util.Locale

/** Deterministic intent parsed locally from a Spanish (`es-ES`) voice utterance. */
sealed interface VoiceCommand {
    // Media / Spotify
    data object PlayMusic : VoiceCommand
    data object PauseMusic : VoiceCommand
    data object NextTrack : VoiceCommand
    data object PreviousTrack : VoiceCommand

    // Google Maps navigation
    data object NavigateHome : VoiceCommand
    data class NavigateTo(val destination: String) : VoiceCommand
    data class SearchPlace(val query: String) : VoiceCommand

    // Rest mode
    data object EnterRestMode : VoiceCommand
    data object ExitRestMode : VoiceCommand

    // App launching & overlay HUD
    data class OpenApp(val query: String) : VoiceCommand
    data object EnterHudMode : VoiceCommand
    data object ExitHudMode : VoiceCommand

    // Unmatched utterance
    data class Unknown(val rawText: String) : VoiceCommand
}

/**
 * Pure rule-based Spanish (`es-ES`) voice command parser.
 *
 * Operates strictly locally in memory with zero network or LLM calls. Accents and punctuation are
 * normalized for command matching while preserving the user's original destination casing/accents.
 */
object VoiceCommandParser {

    private val PUNCTUATION_EDGE = Regex("^[¿?¡!.,;:«»\"'\\s]+|[¿?¡!.,;:«»\"'\\s]+$")
    private val WHITESPACE = Regex("\\s+")

    private val EXIT_REST_COMMANDS = setOf(
        "salir de modo descanso",
        "salir del modo descanso",
        "salir modo descanso",
        "sal de modo descanso",
        "sal del modo descanso",
        "desactiva modo descanso",
        "desactiva el modo descanso",
        "desactivar modo descanso",
        "desactivar el modo descanso",
        "quita modo descanso",
        "quitar modo descanso",
        "volver",
        "volver al panel",
        "volver a inicio",
    )

    private val ENTER_REST_COMMANDS = setOf(
        "activa modo descanso",
        "activa el modo descanso",
        "activar modo descanso",
        "activar el modo descanso",
        "pon modo descanso",
        "pon el modo descanso",
        "poner modo descanso",
        "entrar en modo descanso",
        "modo descanso",
    )

    private val PLAY_COMMANDS = setOf(
        "reproduce",
        "reproducir",
        "reproduce musica",
        "reproduce la musica",
        "reproducir musica",
        "pon musica",
        "pon la musica",
        "poner musica",
        "pon spotify",
        "reproduce spotify",
        "continua",
        "continuar",
        "continua la musica",
        "reanuda",
        "reanudar",
        "reanuda la musica",
        "sigue reproduciendo",
        "play",
    )

    private val PAUSE_COMMANDS = setOf(
        "pausa",
        "pausar",
        "pausa musica",
        "pausa la musica",
        "pausar musica",
        "para",
        "parar",
        "para musica",
        "para la musica",
        "parar musica",
        "deten",
        "detener",
        "deten la musica",
        "detener musica",
    )

    private val NEXT_COMMANDS = setOf(
        "siguiente",
        "siguiente cancion",
        "cancion siguiente",
        "siguiente pista",
        "pista siguiente",
        "pasa cancion",
        "pasar cancion",
        "salta cancion",
        "saltar cancion",
        "proxima",
        "proxima cancion",
    )

    private val PREVIOUS_COMMANDS = setOf(
        "anterior",
        "anterior cancion",
        "cancion anterior",
        "pista anterior",
        "anterior pista",
        "cancion previa",
        "atras",
    )

    private val NAV_HOME_EXACT = setOf(
        "llevame a casa",
        "llevame a mi casa",
        "navega a casa",
        "navega a mi casa",
        "navegar a casa",
        "navegar a mi casa",
        "ir a casa",
        "ir a mi casa",
        "ve a casa",
        "vamos a casa",
        "volver a casa",
        "ruta a casa",
    )

    private val NAV_PREFIXES: List<List<String>> = listOf(
        listOf("llevame", "a"),
        listOf("llevame", "al"),
        listOf("llevame", "hacia"),
        listOf("llevarme", "a"),
        listOf("llevarme", "al"),
        listOf("navega", "a"),
        listOf("navega", "al"),
        listOf("navega", "hacia"),
        listOf("navegar", "a"),
        listOf("navegar", "al"),
        listOf("navegar", "hacia"),
        listOf("dirigeme", "a"),
        listOf("dirigeme", "al"),
        listOf("ruta", "a"),
        listOf("ruta", "al"),
        listOf("ir", "a"),
        listOf("ir", "al"),
        listOf("ve", "a"),
        listOf("ve", "al"),
        listOf("vamos", "a"),
        listOf("vamos", "al"),
    )

    private val SEARCH_PREFIXES: List<List<String>> = listOf(
        listOf("busca", "en", "el", "mapa"),
        listOf("busca", "en", "maps"),
        listOf("buscar", "en", "el", "mapa"),
        listOf("buscar", "en", "maps"),
        listOf("busca"),
        listOf("buscar"),
    )

    private val ENTER_HUD_COMMANDS = setOf(
        "modo hud",
        "activa modo hud",
        "activar modo hud",
        "activar overlay",
        "activa overlay",
        "pon encima de maps",
        "encima de maps",
        "superponer en maps",
    )

    private val EXIT_HUD_COMMANDS = setOf(
        "cerrar hud",
        "cierra hud",
        "salir de modo hud",
        "desactiva modo hud",
        "volver a smart drive",
    )

    private val OPEN_APP_PREFIXES: List<List<String>> = listOf(
        listOf("abre", "la", "app", "de"),
        listOf("abre", "la", "aplicacion", "de"),
        listOf("abrir", "la", "app", "de"),
        listOf("abrir", "la", "aplicacion", "de"),
        listOf("abre", "la", "app"),
        listOf("abre", "el"),
        listOf("abre", "la"),
        listOf("abre"),
        listOf("abrir"),
        listOf("inicia"),
        listOf("iniciar"),
        listOf("lanza"),
        listOf("lanzar"),
    )

    /**
     * Evaluates recognition hypotheses ordered by confidence and returns the first recognized
     * command, or [VoiceCommand.Unknown] with the top transcript if none matches.
     */
    fun parseBest(candidates: List<String>): VoiceCommand {
        for (candidate in candidates) {
            val parsed = parse(candidate)
            if (parsed !is VoiceCommand.Unknown) return parsed
        }
        return VoiceCommand.Unknown(candidates.firstOrNull()?.trim().orEmpty())
    }

    /** Parses a single Spanish voice transcript into a [VoiceCommand]. */
    fun parse(rawText: String): VoiceCommand {
        val cleaned = rawText.replace(PUNCTUATION_EDGE, "").trim()
        if (cleaned.isEmpty()) return VoiceCommand.Unknown("")

        val rawWords = cleaned.split(WHITESPACE).filter { it.isNotEmpty() }
        val normWords = rawWords.map(::normalizeToken)
        val normalizedFull = normWords.joinToString(" ")

        // 1. Rest mode & HUD overlay (check exit before enter)
        if (normalizedFull in EXIT_REST_COMMANDS) return VoiceCommand.ExitRestMode
        if (normalizedFull in ENTER_REST_COMMANDS) return VoiceCommand.EnterRestMode
        if (normalizedFull in EXIT_HUD_COMMANDS) return VoiceCommand.ExitHudMode
        if (normalizedFull in ENTER_HUD_COMMANDS) return VoiceCommand.EnterHudMode

        // 2. Exact media commands
        if (normalizedFull in PLAY_COMMANDS) return VoiceCommand.PlayMusic
        if (normalizedFull in PAUSE_COMMANDS) return VoiceCommand.PauseMusic
        if (normalizedFull in NEXT_COMMANDS) return VoiceCommand.NextTrack
        if (normalizedFull in PREVIOUS_COMMANDS) return VoiceCommand.PreviousTrack

        // 3. Home navigation
        if (normalizedFull in NAV_HOME_EXACT) return VoiceCommand.NavigateHome

        // 4. Destination navigation ("llévame a <destino>", "navega a <destino>")
        extractRemainder(rawWords, normWords, NAV_PREFIXES)?.let { (rawTarget, normTarget) ->
            return if (normTarget == "casa" || normTarget == "mi casa") {
                VoiceCommand.NavigateHome
            } else {
                VoiceCommand.NavigateTo(rawTarget)
            }
        }

        // 5. Place search ("busca <lugar>")
        extractRemainder(rawWords, normWords, SEARCH_PREFIXES)?.let { (rawQuery, _) ->
            return VoiceCommand.SearchPlace(rawQuery)
        }

        // 6. Open installed app ("abre YouTube", "abrir Waze", "abre Spotify")
        extractRemainder(rawWords, normWords, OPEN_APP_PREFIXES)?.let { (rawApp, normApp) ->
            return if (normApp == "maps" || normApp == "google maps") {
                VoiceCommand.OpenApp("Google Maps")
            } else {
                VoiceCommand.OpenApp(rawApp)
            }
        }

        return VoiceCommand.Unknown(cleaned)
    }

    private fun extractRemainder(
        rawWords: List<String>,
        normWords: List<String>,
        prefixes: List<List<String>>,
    ): Pair<String, String>? {
        for (prefix in prefixes) {
            if (normWords.size > prefix.size && normWords.subList(0, prefix.size) == prefix) {
                val rawRemainder = rawWords.subList(prefix.size, rawWords.size)
                    .joinToString(" ")
                    .replace(PUNCTUATION_EDGE, "")
                    .trim()
                val normRemainder = normWords.subList(prefix.size, normWords.size)
                    .joinToString(" ")
                    .trim()
                if (rawRemainder.isNotEmpty()) {
                    return rawRemainder to normRemainder
                }
            }
        }
        return null
    }

    internal fun normalizeToken(token: String): String {
        val lower = token.lowercase(Locale.ROOT)
        val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(ch)
            }
        }
        return sb.toString().replace(PUNCTUATION_EDGE, "")
    }
}
