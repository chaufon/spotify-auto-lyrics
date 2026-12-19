package app.autolyrics

const val ACTIVITY_LIMIT = 50

/** What the app did for one song, as shown in recent activity. */
enum class ActivityResult { OPENED, NO_LYRICS, NOT_IN_FRONT, NO_BLUETOOTH, ERROR }

data class ActivityEntry(val time: Long, val track: String, val artist: String, val result: ActivityResult)

/** The activity entry for a finished flow, or null when the flow stopped for a newer song or the switch. */
fun FlowResult.toActivityResult(): ActivityResult? = when (this) {
    FlowResult.OPENED -> ActivityResult.OPENED
    FlowResult.NO_LYRICS_BUTTON -> ActivityResult.NO_LYRICS
    FlowResult.NOT_IN_FRONT -> ActivityResult.NOT_IN_FRONT
    FlowResult.SONG_CHANGED, FlowResult.DISABLED -> null
}

/** Puts [entry] first and keeps at most [ACTIVITY_LIMIT] entries. */
fun addActivity(entries: List<ActivityEntry>, entry: ActivityEntry): List<ActivityEntry> =
    (listOf(entry) + entries).take(ACTIVITY_LIMIT)

/** One entry per line: time, track, artist and result, separated by tabs. */
fun encodeActivity(entries: List<ActivityEntry>): String = entries.joinToString("\n") {
    listOf(it.time.toString(), clean(it.track), clean(it.artist), it.result.name).joinToString("\t")
}

/** Reads [encodeActivity] text; lines that do not parse are skipped. */
fun decodeActivity(text: String): List<ActivityEntry> = text.lineSequence().mapNotNull { line ->
    val parts = line.split('\t')
    if (parts.size != 4) return@mapNotNull null
    val time = parts[0].toLongOrNull() ?: return@mapNotNull null
    val result = ActivityResult.entries.find { it.name == parts[3] } ?: return@mapNotNull null
    ActivityEntry(time, parts[1], parts[2], result)
}.toList()

private fun clean(text: String): String = text.replace(Regex("[\t\r\n]"), " ")
