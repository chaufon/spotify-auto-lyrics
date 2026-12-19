package app.autolyrics

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.util.Log
import java.util.Locale

/** Reads the fingerprint of the installed Spotify, or null when Spotify is not installed. */
fun spotifyFingerprint(context: Context): SpotifyFingerprint? = try {
    val info = context.packageManager.getPackageInfo(SPOTIFY_PACKAGE, 0)
    SpotifyFingerprint(
        info.longVersionCode,
        info.lastUpdateTime,
        info.applicationInfo?.splitNames?.toList().orEmpty(),
    )
} catch (e: PackageManager.NameNotFoundException) {
    null
}

/** Reads each [SpotifyLabel]'s texts from Spotify's resources in every installed language. */
fun loadSpotifyTexts(context: Context, fingerprint: SpotifyFingerprint): Map<SpotifyLabel, Set<String>> {
    val spotify = context.createPackageContext(SPOTIFY_PACKAGE, 0)
    val resources = spotify.resources
    val ids = SpotifyLabel.entries.associateWith { label ->
        label.resourceNames
            .map { resources.getIdentifier(it, "string", SPOTIFY_PACKAGE) }
            .filter { it != 0 }
    }
    val locales = localesToRead(
        resources.assets.locales.map { it.replace('_', '-') },
        splitLanguages(fingerprint.splitNames),
    )
    val texts = SpotifyLabel.entries.associateWith { mutableSetOf<String>() }
    for (tag in locales) {
        val config = Configuration(resources.configuration).apply {
            setLocale(if (tag.isEmpty()) Locale.ROOT else Locale.forLanguageTag(tag))
        }
        val localized = spotify.createConfigurationContext(config).resources
        for ((label, labelIds) in ids) {
            labelIds.forEach { texts.getValue(label) += localized.getString(it) }
        }
    }
    Log.d(LOG_TAG, "labels locales=$locales texts=$texts")
    return texts
}
