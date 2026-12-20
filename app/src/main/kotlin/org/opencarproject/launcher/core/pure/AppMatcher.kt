package org.opencarproject.launcher.core.pure

import java.text.Normalizer
import java.util.Locale

/** Lightweight app entry for voice-driven app launching. */
data class LaunchableApp(
    val packageName: String,
    val label: String,
)

/**
 * Pure fuzzy matcher for voice commands such as `"abre YouTube"`, `"abre Waze"`, or `"abre Spotify"`.
 * Handles Spanish aliases, accents, and case-insensitive substring matching.
 */
object AppMatcher {

    private val ALIASES: Map<String, List<String>> = mapOf(
        "yt" to listOf("youtube"),
        "you tube" to listOf("youtube"),
        "yt music" to listOf("youtube music"),
        "youtube musica" to listOf("youtube music"),
        "spoti" to listOf("spotify"),
        "spoty" to listOf("spotify"),
        "spotifi" to listOf("spotify"),
        "wace" to listOf("waze"),
        "guase" to listOf("waze"),
        "maps" to listOf("google maps", "maps"),
        "google map" to listOf("google maps", "maps"),
        "mapa" to listOf("google maps", "maps"),
        "mapas" to listOf("google maps", "maps"),
        "wasap" to listOf("whatsapp"),
        "guasa" to listOf("whatsapp"),
        "whats app" to listOf("whatsapp"),
        "insta" to listOf("instagram"),
        "tele" to listOf("telegram"),
    )

    fun findBestMatch(query: String, apps: List<LaunchableApp>): LaunchableApp? {
        val normQuery = normalize(query)
        if (normQuery.isEmpty() || apps.isEmpty()) return null

        val searchTerms = buildList {
            add(normQuery)
            ALIASES[normQuery]?.forEach { add(normalize(it)) }
        }

        // 1. Exact label match
        for (term in searchTerms) {
            apps.firstOrNull { normalize(it.label) == term }?.let { return it }
        }
        // 2. Prefix match (preferring shortest matching label, e.g. "YouTube" over "YouTube Music")
        for (term in searchTerms) {
            apps.filter { normalize(it.label).startsWith(term) }
                .minByOrNull { it.label.length }
                ?.let { return it }
        }
        // 3. Contains match on label or package name
        for (term in searchTerms) {
            apps.filter {
                val nl = normalize(it.label)
                val np = normalize(it.packageName)
                nl.contains(term) || (term.length >= 4 && np.contains(term))
            }
                .minByOrNull { it.label.length }
                ?.let { return it }
        }
        return null
    }

    internal fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT).trim(), Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
