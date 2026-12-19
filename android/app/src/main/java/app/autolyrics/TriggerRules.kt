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
