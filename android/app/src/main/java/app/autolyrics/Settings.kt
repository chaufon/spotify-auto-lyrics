package app.autolyrics

import android.content.Context
import android.content.SharedPreferences

const val WAIT_MIN_SECONDS = 1f
const val WAIT_MAX_SECONDS = 5f
const val WAIT_DEFAULT_SECONDS = 2f

/** User settings, service state and recent activity, stored in the `autolyrics` SharedPreferences. */
class Settings(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("autolyrics", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** Seconds to wait before scrolling and before tapping the lyrics button. */
    var waitSeconds: Float
        get() = prefs.getFloat(KEY_WAIT_SECONDS, WAIT_DEFAULT_SECONDS).coerceIn(WAIT_MIN_SECONDS, WAIT_MAX_SECONDS)
        set(value) = prefs.edit().putFloat(KEY_WAIT_SECONDS, value).apply()

    /** Also open lyrics when Now Playing comes to the front, once per song. */
    var openOnNowPlaying: Boolean
        get() = prefs.getBoolean(KEY_OPEN_ON_NOW_PLAYING, false)
        set(value) = prefs.edit().putBoolean(KEY_OPEN_ON_NOW_PLAYING, value).apply()

    /** Act only while a Bluetooth audio output is connected. */
    var bluetoothOnly: Boolean
        get() = prefs.getBoolean(KEY_BLUETOOTH_ONLY, false)
        set(value) = prefs.edit().putBoolean(KEY_BLUETOOTH_ONLY, value).apply()

    /** Epoch milliseconds of the last Spotify metadata broadcast, or 0 if none arrived. */
    var lastBroadcastAt: Long
        get() = prefs.getLong(KEY_LAST_BROADCAST_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_BROADCAST_AT, value).apply()

    /** Recent activity, newest first. */
    var activity: List<ActivityEntry>
        get() = decodeActivity(prefs.getString(KEY_ACTIVITY, "") ?: "")
        set(value) = prefs.edit().putString(KEY_ACTIVITY, encodeActivity(value)).apply()

    fun addActivity(entry: ActivityEntry) {
        activity = addActivity(activity, entry)
    }

    companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_WAIT_SECONDS = "wait_seconds"
        const val KEY_OPEN_ON_NOW_PLAYING = "open_on_now_playing"
        const val KEY_BLUETOOTH_ONLY = "bluetooth_only"
        const val KEY_LAST_BROADCAST_AT = "last_broadcast_at"
        const val KEY_ACTIVITY = "activity"
    }
}
