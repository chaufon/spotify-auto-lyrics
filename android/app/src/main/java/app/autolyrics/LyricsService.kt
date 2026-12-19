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
import kotlinx.coroutines.launch

/**
 * Listens for Spotify song changes and opens full-screen lyrics while Now Playing is in front.
 * With the option on, it also opens them when Now Playing comes to the front, once per song.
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
    }

    /**
     * Records the class of each Spotify activity that comes to the front; sheets and dialogs are
     * ignored. Now Playing coming to the front can open lyrics.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (event.packageName?.toString() != SPOTIFY_PACKAGE) return
        val className = event.className?.toString() ?: return
        val isActivity = isSpotifyActivity(className)
        Log.d(LOG_TAG, "window class=$className activity=$isActivity")
        if (!isActivity) return
        screen.lastSpotifyWindowClass = className
        if (className == NOW_PLAYING_ACTIVITY) onNowPlayingInFront()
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
