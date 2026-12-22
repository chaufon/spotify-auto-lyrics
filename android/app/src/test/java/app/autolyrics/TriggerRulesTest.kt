package app.autolyrics

import android.media.AudioDeviceInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriggerRulesTest {
    @Test
    fun bluetoothOutputsCount() {
        assertTrue(hasBluetoothAudio(listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)))
        assertTrue(hasBluetoothAudio(listOf(AudioDeviceInfo.TYPE_BLE_HEADSET)))
        assertTrue(hasBluetoothAudio(listOf(AudioDeviceInfo.TYPE_BLE_SPEAKER)))
    }

    @Test
    fun wiredAndBuiltInOutputsDoNotCount() {
        assertFalse(hasBluetoothAudio(listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_WIRED_HEADPHONES)))
        assertFalse(hasBluetoothAudio(emptyList()))
    }

    private fun nowPlaying(
        option: Boolean = true,
        current: String? = "spotify:track:a",
        done: String? = null,
        running: Boolean = false,
    ) = shouldOpenOnNowPlaying(option, current, done, running)

    @Test
    fun opensForASongNotHandledYet() = assertTrue(nowPlaying())

    @Test
    fun staysClosedWhenTheOptionIsOff() = assertFalse(nowPlaying(option = false))

    @Test
    fun staysClosedWithoutAKnownSong() = assertFalse(nowPlaying(current = null))

    @Test
    fun staysClosedOnceTheSongWasHandled() = assertFalse(nowPlaying(done = "spotify:track:a"))

    @Test
    fun staysClosedWhileAFlowRuns() = assertFalse(nowPlaying(running = true))

    @Test
    fun restartWhenPositionJumpsBackToTheStart() = assertTrue(isRestart(previousMs = 95_000, currentMs = 1_000))

    @Test
    fun noRestartWithoutAnEarlierPosition() = assertFalse(isRestart(previousMs = null, currentMs = 1_000))

    @Test
    fun noRestartAtTheStartOfASong() = assertFalse(isRestart(previousMs = 2_000, currentMs = 1_000))

    @Test
    fun noRestartForASeekBackThatMissesTheStart() = assertFalse(isRestart(previousMs = 95_000, currentMs = 40_000))

    @Test
    fun noRestartWhilePlayingOn() = assertFalse(isRestart(previousMs = 95_000, currentMs = 96_000))
}
