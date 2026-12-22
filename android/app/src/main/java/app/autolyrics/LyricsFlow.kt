package app.autolyrics

import kotlinx.coroutines.delay

const val WAIT_MS = 2_000L
const val MAX_SCROLLS = 3
/** Upper bound on page-up steps when going back to the top of Now Playing. */
const val MAX_SCROLLS_BACK = 10

enum class FlowResult { OPENED, NOT_IN_FRONT, SONG_CHANGED, NO_LYRICS_BUTTON, DISABLED }

/**
 * Opens full-screen lyrics for one song: wait, scroll until the lyrics button is fully visible,
 * wait, tap. When the button is above the screen the page scrolls up; when it is below the
 * screen or missing, the page scrolls down. When the button stays out of view, the page scrolls
 * back to the top, so the song title and artist show again. Before the first step,
 * after each wait and before every scroll it stops if the feature was switched off, another song
 * started, or Now Playing left the front.
 */
class LyricsFlow(
    private val screen: SpotifyScreen,
    private val currentId: () -> String?,
    private val waitMs: Long = WAIT_MS,
    private val isActive: () -> Boolean = { true },
) {
    suspend fun run(id: String): FlowResult {
        checkStillValid(id)?.let { return it }

        delay(waitMs)
        checkStillValid(id)?.let { return it }

        var scrolls = 0
        while (true) {
            val button = screen.lyricsButton()
            if (button is LyricsButton.Visible) break
            if (scrolls == MAX_SCROLLS) {
                scrollToTop(id)?.let { return it }
                return FlowResult.NO_LYRICS_BUTTON
            }
            checkStillValid(id)?.let { return it }
            screen.scroll((button as? LyricsButton.PartlyVisible)?.direction ?: PageDirection.DOWN)
            scrolls++
        }

        delay(waitMs)
        checkStillValid(id)?.let { return it }

        val button = screen.lyricsButton()
        if (button !is LyricsButton.Visible) return FlowResult.NO_LYRICS_BUTTON
        screen.tap(button.x, button.y)
        return FlowResult.OPENED
    }

    /** Pages up until Now Playing is at its top. */
    private suspend fun scrollToTop(id: String): FlowResult? {
        repeat(MAX_SCROLLS_BACK) {
            checkStillValid(id)?.let { return it }
            if (!screen.pageUp()) return null
        }
        return null
    }

    private fun checkStillValid(id: String): FlowResult? = when {
        !isActive() -> FlowResult.DISABLED
        currentId() != id -> FlowResult.SONG_CHANGED
        !screen.isNowPlayingInFront() -> FlowResult.NOT_IN_FRONT
        else -> null
    }
}
