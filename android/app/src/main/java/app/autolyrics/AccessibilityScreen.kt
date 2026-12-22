package app.autolyrics

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

const val NOW_PLAYING_ACTIVITY = "com.spotify.nowplaying.musicinstallation.NowPlayingActivity"
const val LOG_TAG = "AutoLyrics"

/** Spotify's generic page activity; it hosts full-screen lyrics, the queue and other pages. */
const val PAGE_ACTIVITY = "com.spotify.tome.pageactivity.PageActivity"

/** Labels that together mark full-screen lyrics: its close and translate buttons. */
private val FULLSCREEN_LYRICS_MARKERS = listOf(SpotifyLabel.LYRICS_CLOSE, SpotifyLabel.LYRICS_TRANSLATE)
/**
 * Labels that together mark Now Playing: the queue button and the seek bar. The "More options"
 * sheet also has a queue item, and full-screen lyrics also has the seek bar.
 */
private val NOW_PLAYING_MARKERS = listOf(SpotifyLabel.QUEUE_BUTTON, SpotifyLabel.SEEK_BAR)
private const val SCROLL_MS = 400L
private const val SCROLL_SETTLE_MS = 300L
private const val TAP_MS = 50L
/** The scroll view that holds the Now Playing page. */
private const val NOW_PLAYING_SCROLL_ID = "com.spotify.music:id/scroll_container"

/**
 * [SpotifyScreen] backed by the accessibility node tree and dispatched gestures. Elements are
 * found by their accessibility label, in any of Spotify's installed languages.
 */
class AccessibilityScreen(
    private val service: AccessibilityService,
    private val labels: SpotifyLabels,
) : SpotifyScreen {
    /** Class name of the last Spotify activity that came to the front. */
    var lastSpotifyWindowClass: String? = null

    /**
     * True when Now Playing is in front, or full-screen lyrics opened from it. Spotify closes
     * full-screen lyrics about a second after the song-change broadcast, so a song change seen
     * from full-screen lyrics belongs to Now Playing.
     */
    override fun isNowPlayingInFront(): Boolean {
        val active = service.rootInActiveWindow
        Log.d(LOG_TAG, "active package=${active?.packageName} window class=$lastSpotifyWindowClass")
        val root = active?.takeIf(::isSpotify) ?: return false
        return when (lastSpotifyWindowClass) {
            NOW_PLAYING_ACTIVITY -> true
            // This relies on a later window event: when Spotify closes full-screen lyrics after
            // the song change, the Now Playing window event sets the class back to Now Playing.
            PAGE_ACTIVITY -> FULLSCREEN_LYRICS_MARKERS.all { find(root, it) != null }
            else -> false
        }
    }

    /**
     * Guesses the Spotify activity in front from its nodes alone: Now Playing, full-screen
     * lyrics ([PAGE_ACTIVITY]), or null for anything else.
     */
    fun guessWindowClass(): String? {
        val root = spotifyRoot() ?: return null
        return when {
            find(root, SpotifyLabel.LYRICS_BUTTON) != null ||
                NOW_PLAYING_MARKERS.all { find(root, it) != null } -> NOW_PLAYING_ACTIVITY
            FULLSCREEN_LYRICS_MARKERS.all { find(root, it) != null } -> PAGE_ACTIVITY
            else -> null
        }
    }

    /** True when Spotify's full-screen lyrics are in front. */
    fun isFullScreenLyricsInFront(): Boolean {
        val root = spotifyRoot() ?: return false
        return FULLSCREEN_LYRICS_MARKERS.all { find(root, it) != null }
    }

    /** True when the active window belongs to Spotify. */
    fun isSpotifyInFront(): Boolean = spotifyRoot() != null

    /** The seek bar's position in milliseconds, or null when there is no seek bar on screen. */
    fun seekPositionMs(): Long? {
        val root = spotifyRoot() ?: return null
        val node = find(root, SpotifyLabel.SEEK_BAR) ?: return null
        if (!node.refresh()) return null
        val range = node.rangeInfo ?: return null
        return range.current.toLong()
    }

    /** Taps the close button of full-screen lyrics. Returns false when the button is not on screen. */
    suspend fun closeLyrics(): Boolean {
        val root = spotifyRoot() ?: return false
        val node = find(root, SpotifyLabel.LYRICS_CLOSE) ?: return false
        if (!node.refresh()) return false
        val bounds = Rect().also(node::getBoundsInScreen)
        if (bounds.isEmpty) return false
        tap(bounds.exactCenterX(), bounds.exactCenterY())
        return true
    }

    override fun lyricsButton(): LyricsButton {
        val root = spotifyRoot() ?: return LyricsButton.Missing
        val node = find(root, SpotifyLabel.LYRICS_BUTTON) ?: return LyricsButton.Missing
        // The service gets no scroll events, so the cached node keeps its old bounds until refreshed.
        if (!node.refresh()) return LyricsButton.Missing
        val bounds = Rect().also(node::getBoundsInScreen)
        val window = Rect().also(root::getBoundsInScreen)
        Log.d(LOG_TAG, "lyrics button bounds=${bounds.toShortString()} window=${window.toShortString()} visible=${node.isVisibleToUser}")
        if (bounds.isEmpty) return LyricsButton.Missing
        return when {
            bounds.top < window.top + window.height() * 0.1f -> LyricsButton.PartlyVisible(PageDirection.UP)
            bounds.bottom > window.top + window.height() * 0.9f || !node.isVisibleToUser ->
                LyricsButton.PartlyVisible(PageDirection.DOWN)
            else -> LyricsButton.Visible(bounds.exactCenterX(), bounds.exactCenterY())
        }
    }

    /**
     * Swipes inside the Spotify window to bring [direction] of the page into view, waits for the
     * gesture to end, then lets the list settle. [PageDirection.DOWN] swipes up.
     */
    override suspend fun scroll(direction: PageDirection) {
        val root = spotifyRoot() ?: return
        val window = Rect().also(root::getBoundsInScreen)
        val x = window.exactCenterX()
        val low = window.top + window.height() * 0.75f
        val high = window.top + window.height() * 0.35f
        val (from, to) = if (direction == PageDirection.DOWN) low to high else high to low
        val path = Path().apply {
            moveTo(x, from)
            lineTo(x, to)
        }
        perform(path, SCROLL_MS)
        delay(SCROLL_SETTLE_MS)
    }

    /**
     * Pages up with the scroll view's own action. Unlike a downward swipe, it cannot close Now
     * Playing at the top: it returns false there.
     */
    override suspend fun pageUp(): Boolean {
        val root = spotifyRoot() ?: return false
        val list = root.findAccessibilityNodeInfosByViewId(NOW_PLAYING_SCROLL_ID).firstOrNull() ?: return false
        if (!list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) return false
        delay(SCROLL_SETTLE_MS)
        return true
    }

    override suspend fun tap(x: Float, y: Float) {
        perform(Path().apply { moveTo(x, y) }, TAP_MS)
    }

    /** Root node of the active window, or null when that window does not belong to Spotify. */
    private fun spotifyRoot(): AccessibilityNodeInfo? =
        service.rootInActiveWindow?.takeIf(::isSpotify)

    private fun isSpotify(node: AccessibilityNodeInfo): Boolean =
        node.packageName?.toString() == SPOTIFY_PACKAGE

    /** Finds the first node whose label is one of [label]'s texts. */
    private fun find(root: AccessibilityNodeInfo, label: SpotifyLabel): AccessibilityNodeInfo? {
        val texts = labels[label]
        return if (texts.isEmpty()) null else findByDescription(root, texts)
    }

    private fun findByDescription(node: AccessibilityNodeInfo, descriptions: Set<String>): AccessibilityNodeInfo? {
        if (node.contentDescription?.toString() in descriptions) return node
        for (i in 0 until node.childCount) {
            val found = node.getChild(i)?.let { findByDescription(it, descriptions) }
            if (found != null) return found
        }
        return null
    }

    /** Dispatches a one-stroke gesture and suspends until it completes or is cancelled. */
    private suspend fun perform(path: Path, durationMs: Long) {
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        suspendCancellableCoroutine { cont ->
            val callback = object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription) {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onCancelled(gestureDescription: GestureDescription) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
            if (!service.dispatchGesture(gesture, callback, null)) cont.resume(Unit)
        }
    }
}
