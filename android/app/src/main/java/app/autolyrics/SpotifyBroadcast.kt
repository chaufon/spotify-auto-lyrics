package app.autolyrics

const val SPOTIFY_PACKAGE = "com.spotify.music"
const val ACTION_METADATA_CHANGED = "com.spotify.music.metadatachanged"
private const val TRACK_ID_PREFIX = "spotify:track:"

data class TrackChange(val id: String, val track: String?, val artist: String? = null)

/** Returns the song change, or null for other actions and for non-track ids such as ads and episodes. */
fun parseTrackChange(action: String?, id: String?, track: String?, artist: String? = null): TrackChange? {
    if (action != ACTION_METADATA_CHANGED || id == null || !id.startsWith(TRACK_ID_PREFIX)) return null
    return TrackChange(id, track, artist)
}
