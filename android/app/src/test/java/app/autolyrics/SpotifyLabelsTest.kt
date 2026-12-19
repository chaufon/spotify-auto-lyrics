package app.autolyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyLabelsTest {
    @Test
    fun splitLanguagesKeepsOnlyLanguagePacks() {
        val splits = listOf("config.arm64_v8a", "config.en", "config.es", "config.xxhdpi", "config.fil")
        assertEquals(setOf("en", "es", "fil"), splitLanguages(splits))
    }

    @Test
    fun localesToReadKeepsDefaultAndInstalledLanguages() {
        val assetLocales = listOf("en-GB", "es", "es-419", "es-AR", "fr", "ja", "es")
        assertEquals(
            listOf("", "en-GB", "es", "es-419", "es-AR"),
            localesToRead(assetLocales, setOf("en", "es")),
        )
    }

    @Test
    fun reloadsOnlyWhenFingerprintChanges() {
        var fingerprint = SpotifyFingerprint(1, 10, listOf("config.en"))
        var loads = 0
        val labels = SpotifyLabels({ fingerprint }) {
            loads++
            mapOf(SpotifyLabel.LYRICS_BUTTON to setOf("Open fullscreen lyrics $loads"))
        }

        labels.refresh()
        labels.refresh()
        assertEquals(1, loads)
        assertEquals(setOf("Open fullscreen lyrics 1"), labels[SpotifyLabel.LYRICS_BUTTON])

        fingerprint = fingerprint.copy(splitNames = listOf("config.en", "config.es"))
        labels.refresh()
        labels.refresh()
        assertEquals(2, loads)
        assertEquals(setOf("Open fullscreen lyrics 2"), labels[SpotifyLabel.LYRICS_BUTTON])
    }

    @Test
    fun hasNoTextsWhenSpotifyIsMissing() {
        var loads = 0
        val labels = SpotifyLabels({ null }) {
            loads++
            emptyMap()
        }
        labels.refresh()
        assertEquals(0, loads)
        assertEquals(emptySet<String>(), labels[SpotifyLabel.QUEUE_BUTTON])
    }
}
