package app.autolyrics

/** Remembers the current track ID so each song change is handled once. */
class TrackGate {
    var current: String? = null
        private set

    fun seed(id: String) {
        current = id
    }

    fun claim(id: String): Boolean {
        val isNew = id != current
        current = id
        return isNew
    }
}
