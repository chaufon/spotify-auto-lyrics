package app.autolyrics

import android.media.AudioDeviceInfo

private val BLUETOOTH_OUTPUTS = setOf(
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    AudioDeviceInfo.TYPE_BLE_HEADSET,
    AudioDeviceInfo.TYPE_BLE_SPEAKER,
    AudioDeviceInfo.TYPE_BLE_BROADCAST,
    AudioDeviceInfo.TYPE_HEARING_AID,
)

/** True when one of the audio output [types] is a Bluetooth device: headphones, a speaker or a car. */
fun hasBluetoothAudio(types: List<Int>): Boolean = types.any { it in BLUETOOTH_OUTPUTS }

/**
 * True when Now Playing coming to the front should open lyrics: the [option] is on, a song is
 * known, no flow is running, and lyrics were not opened (or found missing) for this song yet.
 * Each song is handled once, so closing lyrics by hand does not reopen them.
 */
fun shouldOpenOnNowPlaying(option: Boolean, current: String?, done: String?, running: Boolean): Boolean =
    option && current != null && current != done && !running

/** A song counts as restarted when it had played at least this long... */
const val RESTART_FROM_MS = 5_000L
/** ...and its position is now below this. */
const val RESTART_TO_MS = 3_000L

/**
 * True when the seek position jumped from [previousMs] back to the start of the same song:
 * Previous pressed mid-song, a seek to the start, or the song repeating. Spotify sends no
 * broadcast for these.
 */
fun isRestart(previousMs: Long?, currentMs: Long): Boolean =
    previousMs != null && previousMs >= RESTART_FROM_MS && currentMs < RESTART_TO_MS
