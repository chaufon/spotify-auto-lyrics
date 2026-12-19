package app.autolyrics

/** The part of the Now Playing page to bring into view. */
enum class PageDirection { UP, DOWN }

sealed interface LyricsButton {
    data object Missing : LyricsButton
    /** The button is near or past an edge of the screen; [direction] brings it into view. */
    data class PartlyVisible(val direction: PageDirection) : LyricsButton
    data class Visible(val x: Float, val y: Float) : LyricsButton
}

interface SpotifyScreen {
    fun isNowPlayingInFront(): Boolean
    fun lyricsButton(): LyricsButton
    suspend fun scroll(direction: PageDirection)
    suspend fun tap(x: Float, y: Float)
}
