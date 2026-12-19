package app.autolyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyBroadcastTest {
    @Test fun parsesMetadataChanged() = assertEquals(TrackChange("spotify:track:1", "Song"), parseTrackChange(ACTION_METADATA_CHANGED, "spotify:track:1", "Song"))
    @Test fun ignoresOtherActions() = assertNull(parseTrackChange("com.spotify.music.playbackstatechanged", "spotify:track:1", "Song"))
    @Test fun ignoresAd() = assertNull(parseTrackChange(ACTION_METADATA_CHANGED, "spotify:ad:1", "Ad"))
    @Test fun ignoresEpisode() = assertNull(parseTrackChange(ACTION_METADATA_CHANGED, "spotify:episode:1", "Episode"))
    @Test fun ignoresBlankId() = assertNull(parseTrackChange(ACTION_METADATA_CHANGED, " ", "Song"))
}
