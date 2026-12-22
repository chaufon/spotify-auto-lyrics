package app.autolyrics

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How often the seek bar is read while full-screen lyrics may be in front. */
private const val RESTART_POLL_MS = 1_000L
/** A song-change broadcast arrives within this time; a restart is confirmed after it. */
private const val RESTART_CONFIRM_MS = 1_500L
/** How long to wait for Now Playing after closing full-screen lyrics, and how often to look. */
private const val LYRICS_CLOSE_MS = 3_000L
private const val LYRICS_CLOSE_POLL_MS = 250L

/**
 * Listens for Spotify song changes and opens full-screen lyrics while Now Playing is in front.
 * With the option on, it also opens them when Now Playing comes to the front, once per song.
 * While full-screen lyrics are in front, it reads the seek bar every second; when the same song
 * restarts, it closes the lyrics and opens them again, so they follow the song from the start.
 * Each finished attempt goes to recent activity. Everything runs on the main thread: the
 * receiver callback and [scope] both use it.
 */
class LyricsService : AccessibilityService() {
    private val scope = MainScope()
    private val gate = TrackGate()
    private lateinit var settings: Settings
    private lateinit var labels: SpotifyLabels
    private lateinit var screen: AccessibilityScreen
    private var flowJob: Job? = null
    private var restartWatchJob: Job? = null
    /** The song now playing, with its names for recent activity. */
    private var currentChange: TrackChange? = null
    /** The last song whose lyrics were opened or found missing. */
    private var doneTrack: String? = null
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val change = parseTrackChange(
                intent.action,
                intent.getStringExtra("id"),
                intent.getStringExtra("track"),
                intent.getStringExtra("artist"),
            ) ?: return
            settings.lastBroadcastAt = intent.getLongExtra("timeSent", 0L)
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            if (isInitialStickyBroadcast) {
                gate.seed(change.id)
                currentChange = change
            } else {
                onTrackChange(change)
            }
        }
    }

    override fun onServiceConnected() {
        settings = Settings(this)
        labels = SpotifyLabels({ spotifyFingerprint(this) }) { loadSpotifyTexts(this, it) }
        labels.refresh()
        screen = AccessibilityScreen(this, labels)
        ContextCompat.registerReceiver(
            this,
            receiver,
            IntentFilter(ACTION_METADATA_CHANGED),
            ContextCompat.RECEIVER_EXPORTED,
        )
        registered = true
        // Window events from before the connect are lost, so judge the Spotify screen by its nodes.
        screen.lastSpotifyWindowClass = screen.guessWindowClass()
        Log.d(LOG_TAG, "connected window class=${screen.lastSpotifyWindowClass}")
        updateRestartWatch()
    }

    /**
     * Records the class of each Spotify activity that comes to the front; sheets and dialogs are
     * ignored. Now Playing coming to the front can open lyrics; Spotify's page activity coming to
     * the front starts the restart watch.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (event.packageName?.toString() != SPOTIFY_PACKAGE) return
        val className = event.className?.toString() ?: return
        val isActivity = isSpotifyActivity(className)
        Log.d(LOG_TAG, "window class=$className activity=$isActivity")
        if (!isActivity) return
        screen.lastSpotifyWindowClass = className
        updateRestartWatch()
        if (className == NOW_PLAYING_ACTIVITY) onNowPlayingInFront()
    }

    /** Runs the restart watch while Spotify's page activity, which hosts full-screen lyrics, is in front. */
    private fun updateRestartWatch() {
        if (screen.lastSpotifyWindowClass != PAGE_ACTIVITY) {
            restartWatchJob?.cancel()
        } else if (restartWatchJob?.isActive != true) {
            restartWatchJob = scope.launch { watchForRestart() }
        }
    }

    /**
     * Reads the seek bar every second while full-screen lyrics are in front. Ends when Spotify
     * leaves the front; Spotify coming back sends a window event that starts it again.
     */
    private suspend fun watchForRestart() {
        var previousMs: Long? = null
        var previousId: String? = null
        while (screen.isSpotifyInFront()) {
            delay(RESTART_POLL_MS)
            val positionMs = if (screen.isFullScreenLyricsInFront()) screen.seekPositionMs() else null
            val id = gate.current
            if (positionMs != null && id == previousId && isRestart(previousMs, positionMs)) {
                delay(RESTART_CONFIRM_MS)
                // Closing the lyrics brings Now Playing to the front, which cancels this watch.
                if (gate.current == id) scope.launch { onRestart() }
                previousMs = null
                continue
            }
            previousMs = positionMs
            previousId = id
        }
    }

    /** Closes full-screen lyrics and opens them again for the song that restarted. */
    private suspend fun onRestart() {
        val change = currentChange ?: return
        if (!settings.enabled || (settings.bluetoothOnly && !isBluetoothAudioConnected())) return
        if (flowJob?.isActive == true) return
        Log.i(LOG_TAG, "track=${change.track} restarted")
        if (!screen.closeLyrics()) return
        // Closing full-screen lyrics may send no window event, so judge the screen by its nodes.
        val shown = withTimeoutOrNull(LYRICS_CLOSE_MS) {
            while (screen.guessWindowClass() != NOW_PLAYING_ACTIVITY) delay(LYRICS_CLOSE_POLL_MS)
        }
        if (shown == null) return
        screen.lastSpotifyWindowClass = NOW_PLAYING_ACTIVITY
        updateRestartWatch()
        // Another song may have started meanwhile; its own flow takes over.
        if (gate.current != change.id || flowJob?.isActive == true) return
        startFlow(change)
    }

    private fun onNowPlayingInFront() {
        val change = currentChange ?: return
        if (!settings.enabled || (settings.bluetoothOnly && !isBluetoothAudioConnected())) return
        if (!shouldOpenOnNowPlaying(settings.openOnNowPlaying, gate.current, doneTrack, flowJob?.isActive == true)) return
        startFlow(change)
    }

    private fun isSpotifyActivity(className: String): Boolean = try {
        packageManager.getActivityInfo(ComponentName(SPOTIFY_PACKAGE, className), 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (registered) unregisterReceiver(receiver)
        restartWatchJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun onTrackChange(change: TrackChange) {
        if (!gate.claim(change.id)) return
        currentChange = change
        if (!settings.enabled) return
        if (settings.bluetoothOnly && !isBluetoothAudioConnected()) {
            flowJob?.cancel()
            record(change, ActivityResult.NO_BLUETOOTH)
            return
        }
        startFlow(change)
    }

    private fun startFlow(change: TrackChange) {
        // Picks up a Spotify update or a new language pack.
        labels.refresh()
        flowJob?.cancel()
        flowJob = scope.launch {
            try {
                val waitMs = (settings.waitSeconds * 1000).toLong()
                val result = LyricsFlow(screen, { gate.current }, waitMs, isActive = { settings.enabled }).run(change.id)
                Log.i(LOG_TAG, "track=${change.track} result=$result")
                if (result == FlowResult.OPENED || result == FlowResult.NO_LYRICS_BUTTON) doneTrack = change.id
                result.toActivityResult()?.let { record(change, it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(LOG_TAG, "track=${change.track} result=ERROR", e)
                record(change, ActivityResult.ERROR)
            }
        }
    }

    private fun record(change: TrackChange, result: ActivityResult) {
        settings.addActivity(
            ActivityEntry(System.currentTimeMillis(), change.track.orEmpty(), change.artist.orEmpty(), result)
        )
    }

    private fun isBluetoothAudioConnected(): Boolean {
        val audio = getSystemService(AudioManager::class.java)
        return hasBluetoothAudio(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type })
    }
}
