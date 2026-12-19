package app.autolyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityLogTest {
    private fun entry(n: Int, result: ActivityResult = ActivityResult.OPENED) =
        ActivityEntry(time = 1_000L * n, track = "Song $n", artist = "Artist $n", result = result)

    @Test
    fun encodeThenDecodeKeepsEveryField() {
        val entries = listOf(entry(2, ActivityResult.NO_LYRICS), entry(1, ActivityResult.NO_BLUETOOTH))
        assertEquals(entries, decodeActivity(encodeActivity(entries)))
    }

    @Test
    fun tabsAndNewlinesInNamesBecomeSpaces() {
        val raw = ActivityEntry(5L, "A\tB\nC", "D\rE", ActivityResult.ERROR)
        val decoded = decodeActivity(encodeActivity(listOf(raw))).single()
        assertEquals("A B C", decoded.track)
        assertEquals("D E", decoded.artist)
    }

    @Test
    fun decodeSkipsBrokenLinesAndUnknownResults() {
        val text = "1\tSong\tArtist\tOPENED\nnot a line\n2\tSong\tArtist\tSOMETHING_NEW\n"
        assertEquals(listOf(ActivityEntry(1L, "Song", "Artist", ActivityResult.OPENED)), decodeActivity(text))
    }

    @Test
    fun decodeOfEmptyTextIsEmpty() {
        assertEquals(emptyList<ActivityEntry>(), decodeActivity(""))
    }

    @Test
    fun addPutsNewestFirstAndKeepsTheLimit() {
        var list = emptyList<ActivityEntry>()
        for (n in 1..ACTIVITY_LIMIT + 5) list = addActivity(list, entry(n))
        assertEquals(ACTIVITY_LIMIT, list.size)
        assertEquals(entry(ACTIVITY_LIMIT + 5), list.first())
        assertEquals(entry(6), list.last())
    }

    @Test
    fun onlyFinalFlowResultsAreLogged() {
        assertEquals(ActivityResult.OPENED, FlowResult.OPENED.toActivityResult())
        assertEquals(ActivityResult.NO_LYRICS, FlowResult.NO_LYRICS_BUTTON.toActivityResult())
        assertEquals(ActivityResult.NOT_IN_FRONT, FlowResult.NOT_IN_FRONT.toActivityResult())
        assertEquals(null, FlowResult.SONG_CHANGED.toActivityResult())
        assertEquals(null, FlowResult.DISABLED.toActivityResult())
    }
}
