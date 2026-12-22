package app.autolyrics

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private class FakeScreen(
    var inFront: () -> Boolean = { true },
    var button: () -> LyricsButton = { LyricsButton.Missing },
) : SpotifyScreen {
    val taps = mutableListOf<Pair<Float, Float>>()
    val scrollDirections = mutableListOf<PageDirection>()
    /** Page-up steps left before the page reaches its top. */
    var pagesAboveTop = 0
    var pageUps = 0
    val scrolls get() = scrollDirections.size

    override fun isNowPlayingInFront(): Boolean = inFront()
    override fun lyricsButton(): LyricsButton = button()
    override suspend fun scroll(direction: PageDirection) {
        scrollDirections += direction
    }
    override suspend fun pageUp(): Boolean {
        if (pagesAboveTop == 0) return false
        pagesAboveTop--
        pageUps++
        return true
    }
    override suspend fun tap(x: Float, y: Float) {
        taps += x to y
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsFlowTest {
    @Test
    fun opensLyricsWhenButtonVisible() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Visible(500f, 1100f) })
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.OPENED, result)
        assertEquals(listOf(500f to 1100f), screen.taps)
        assertEquals(0, screen.scrolls)
        assertEquals(4_000L, currentTime)
    }

    @Test
    fun scrollsUntilButtonVisible() = runTest {
        val screen = FakeScreen()
        screen.button = {
            if (screen.scrolls >= 1) LyricsButton.Visible(1f, 2f) else LyricsButton.PartlyVisible(PageDirection.DOWN)
        }
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.OPENED, result)
        assertEquals(1, screen.scrolls)
        assertEquals(1, screen.taps.size)
    }

    @Test
    fun scrollsUpWhenButtonIsAbove() = runTest {
        val screen = FakeScreen()
        screen.button = {
            if (screen.scrolls >= 2) LyricsButton.Visible(1f, 2f) else LyricsButton.PartlyVisible(PageDirection.UP)
        }
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.OPENED, result)
        assertEquals(listOf(PageDirection.UP, PageDirection.UP), screen.scrollDirections)
    }

    @Test
    fun scrollsDownWhenButtonIsMissing() = runTest {
        val screen = FakeScreen()
        screen.button = {
            if (screen.scrolls >= 1) LyricsButton.Visible(1f, 2f) else LyricsButton.Missing
        }
        LyricsFlow(screen, { "a" }).run("a")
        assertEquals(listOf(PageDirection.DOWN), screen.scrollDirections)
    }

    @Test
    fun givesUpAfterThreeScrollsAndPagesBackToTheTop() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Missing })
        screen.pagesAboveTop = 2
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NO_LYRICS_BUTTON, result)
        assertEquals(List(3) { PageDirection.DOWN }, screen.scrollDirections)
        assertEquals(2, screen.pageUps)
        assertEquals(0, screen.taps.size)
    }

    @Test
    fun stopsPagingUpAfterTheLimit() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Missing })
        screen.pagesAboveTop = 50
        LyricsFlow(screen, { "a" }).run("a")
        assertEquals(MAX_SCROLLS_BACK, screen.pageUps)
    }

    @Test
    fun doesNotPageUpAfterNowPlayingLeaves() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Missing })
        screen.pagesAboveTop = 3
        screen.inFront = { screen.scrolls < 3 }
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NOT_IN_FRONT, result)
        assertEquals(0, screen.pageUps)
    }

    @Test
    fun doesNothingWhenNotInFront() = runTest {
        val screen = FakeScreen(inFront = { false }, button = { LyricsButton.Visible(1f, 1f) })
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NOT_IN_FRONT, result)
        assertEquals(0, screen.scrolls)
        assertEquals(0, screen.taps.size)
        assertEquals(0L, currentTime)
    }

    @Test
    fun stopsWhenSongChangesDuringWait() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Visible(1f, 1f) })
        val flow = LyricsFlow(screen, { if (currentTime >= 2_000) "b" else "a" })
        assertEquals(FlowResult.SONG_CHANGED, flow.run("a"))
        assertEquals(0, screen.taps.size)
        assertEquals(0, screen.scrolls)
        assertEquals(2_000L, currentTime)
    }

    @Test
    fun stopsWhenNowPlayingLeavesDuringWait() = runTest {
        val screen = FakeScreen(
            inFront = { currentTime < 2_000 },
            button = { LyricsButton.Visible(1f, 1f) },
        )
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NOT_IN_FRONT, result)
        assertEquals(0, screen.taps.size)
        assertEquals(0, screen.scrolls)
        assertEquals(2_000L, currentTime)
    }

    @Test
    fun stopsScrollingWhenNowPlayingLeaves() = runTest {
        val screen = FakeScreen(button = { LyricsButton.PartlyVisible(PageDirection.DOWN) })
        screen.inFront = { screen.scrolls < 1 }
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NOT_IN_FRONT, result)
        assertEquals(1, screen.scrolls)
        assertEquals(0, screen.taps.size)
    }

    @Test
    fun stopsScrollingWhenSongChanges() = runTest {
        val screen = FakeScreen(button = { LyricsButton.PartlyVisible(PageDirection.DOWN) })
        val flow = LyricsFlow(screen, { if (screen.scrolls >= 1) "b" else "a" })
        assertEquals(FlowResult.SONG_CHANGED, flow.run("a"))
        assertEquals(1, screen.scrolls)
        assertEquals(0, screen.taps.size)
    }

    @Test
    fun stopsWhenNowPlayingLeavesBeforeTap() = runTest {
        val screen = FakeScreen(
            inFront = { currentTime < 4_000 },
            button = { LyricsButton.Visible(1f, 1f) },
        )
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NOT_IN_FRONT, result)
        assertEquals(0, screen.taps.size)
    }

    @Test
    fun givesUpWhenButtonVanishesBeforeTap() = runTest {
        val screen = FakeScreen(
            button = { if (currentTime >= 4_000) LyricsButton.Missing else LyricsButton.Visible(1f, 1f) },
        )
        val result = LyricsFlow(screen, { "a" }).run("a")
        assertEquals(FlowResult.NO_LYRICS_BUTTON, result)
        assertEquals(0, screen.taps.size)
    }

    @Test
    fun stopsWhenSwitchedOffDuringWait() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Visible(1f, 1f) })
        val flow = LyricsFlow(screen, { "a" }, isActive = { currentTime < 2_000 })
        assertEquals(FlowResult.DISABLED, flow.run("a"))
        assertEquals(0, screen.scrolls)
        assertEquals(0, screen.taps.size)
        assertEquals(2_000L, currentTime)
    }

    @Test
    fun stopsScrollingWhenSwitchedOff() = runTest {
        val screen = FakeScreen(button = { LyricsButton.PartlyVisible(PageDirection.DOWN) })
        val flow = LyricsFlow(screen, { "a" }, isActive = { screen.scrolls < 1 })
        assertEquals(FlowResult.DISABLED, flow.run("a"))
        assertEquals(1, screen.scrolls)
        assertEquals(0, screen.taps.size)
    }

    @Test
    fun stopsWhenSongChangesBeforeTap() = runTest {
        val screen = FakeScreen(button = { LyricsButton.Visible(1f, 1f) })
        val flow = LyricsFlow(screen, { if (currentTime >= 4_000) "b" else "a" })
        assertEquals(FlowResult.SONG_CHANGED, flow.run("a"))
        assertEquals(0, screen.taps.size)
    }
}
