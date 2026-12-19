package app.autolyrics

import java.util.Locale

/**
 * Spotify elements the app finds by their accessibility label. Each entry names the Spotify text
 * resources that hold the label; the resource names are the same in every language.
 */
enum class SpotifyLabel(vararg val resourceNames: String) {
    LYRICS_BUTTON("lyrics_card_expand_button_content_description"),
    QUEUE_BUTTON("np_content_desc_queue"),
    SEEK_BAR("np_content_desc_seekbar"),
    LYRICS_CLOSE("lyrics_fullscreen_close_button_accessibility_label_value"),
    LYRICS_TRANSLATE(
        "lyrics_fullscreen_translate_button_accessibility_label_value",
        "lyrics_fullscreen_chip_label_translate",
    ),
}

/** Identifies one Spotify install. A new version or a new language pack changes it. */
data class SpotifyFingerprint(val versionCode: Long, val lastUpdateTime: Long, val splitNames: List<String>)

private val LANGUAGE_SPLIT = Regex("""config\.([a-z]{2,3})""")

/** Languages of Spotify's installed language packs: "config.es" gives "es". */
fun splitLanguages(splitNames: List<String>): Set<String> =
    splitNames.mapNotNull { LANGUAGE_SPLIT.matchEntire(it)?.groupValues?.get(1) }.toSet()

/**
 * Locales to read Spotify's texts in: the default ("") and every regional variant whose
 * language has an installed pack, such as "es", "es-419" and "es-AR" for the "es" pack.
 */
fun localesToRead(assetLocales: List<String>, languages: Set<String>): List<String> =
    listOf("") + assetLocales
        .filter { it.isNotEmpty() && Locale.forLanguageTag(it).language in languages }
        .distinct()

/**
 * Spotify's label texts in every installed language. [refresh] reloads them when the
 * [fingerprint] changes; otherwise it keeps the loaded texts.
 */
class SpotifyLabels(
    private val fingerprint: () -> SpotifyFingerprint?,
    private val load: (SpotifyFingerprint) -> Map<SpotifyLabel, Set<String>>,
) {
    private var loadedFor: SpotifyFingerprint? = null
    private var texts: Map<SpotifyLabel, Set<String>> = emptyMap()

    fun refresh() {
        val current = fingerprint()
        if (current == loadedFor) return
        texts = current?.let(load).orEmpty()
        loadedFor = current
    }

    operator fun get(label: SpotifyLabel): Set<String> = texts[label].orEmpty()
}
