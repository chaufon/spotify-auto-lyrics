package app.autolyrics

import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.text.SpannableStringBuilder
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar
import java.util.Date

/**
 * Main screen: the state and on/off switch, setup steps while something is missing, the
 * options, and recent activity. It refreshes while open when the service records a song.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var settings: Settings
    private lateinit var enabledSwitch: MaterialSwitch
    private lateinit var nowPlayingSwitch: MaterialSwitch
    private lateinit var bluetoothSwitch: MaterialSwitch
    private lateinit var waitSlider: Slider
    private lateinit var activityList: LinearLayout

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            SystemBarStyle.dark(Color.TRANSPARENT),
            SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)

        val content = findViewById<View>(R.id.content)
        val base = Rect(content.paddingLeft, content.paddingTop, content.paddingRight, content.paddingBottom)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scroll)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            content.updatePadding(
                left = base.left + bars.left,
                top = base.top + bars.top,
                right = base.right + bars.right,
                bottom = base.bottom + bars.bottom,
            )
            insets
        }

        enabledSwitch = findViewById(R.id.enabled_switch)
        nowPlayingSwitch = findViewById(R.id.now_playing_switch)
        bluetoothSwitch = findViewById(R.id.bluetooth_switch)
        waitSlider = findViewById(R.id.wait_slider)
        activityList = findViewById(R.id.activity_list)

        enabledSwitch.setOnCheckedChangeListener { _, checked -> settings.enabled = checked }
        nowPlayingSwitch.setOnCheckedChangeListener { _, checked -> settings.openOnNowPlaying = checked }
        bluetoothSwitch.setOnCheckedChangeListener { _, checked -> settings.bluetoothOnly = checked }
        findViewById<View>(R.id.now_playing_row).setOnClickListener { nowPlayingSwitch.toggle() }
        findViewById<View>(R.id.bluetooth_row).setOnClickListener { bluetoothSwitch.toggle() }
        waitSlider.setLabelFormatter { getString(R.string.wait_value, it) }
        waitSlider.addOnChangeListener { _, value, fromUser ->
            showWait(value)
            if (fromUser) settings.waitSeconds = value
        }

        findViewById<MaterialButton>(R.id.open_accessibility_settings).setOnClickListener {
            startActivity(Intent(ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<MaterialButton>(R.id.open_app_info).setOnClickListener {
            startActivity(Intent(ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
        findViewById<MaterialButton>(R.id.open_spotify).setOnClickListener {
            packageManager.getLaunchIntentForPackage(SPOTIFY_PACKAGE)?.let(::startActivity)
        }
        findViewById<MaterialButton>(R.id.clear_activity).setOnClickListener { clearActivity() }
    }

    override fun onResume() {
        super.onResume()
        settings.prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        refresh()
    }

    override fun onPause() {
        settings.prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onPause()
    }

    private fun refresh() {
        val enabled = settings.enabled
        val serviceOn = isServiceEnabled()
        val lastBroadcast = settings.lastBroadcastAt
        val ready = serviceOn && lastBroadcast != 0L

        enabledSwitch.isChecked = enabled
        nowPlayingSwitch.isChecked = settings.openOnNowPlaying
        bluetoothSwitch.isChecked = settings.bluetoothOnly
        waitSlider.value = snapWait(settings.waitSeconds)
        showWait(waitSlider.value)

        val (title, detail, color) = when {
            !enabled -> Triple(R.string.state_off, R.string.state_off_detail, R.color.text_secondary)
            !ready -> Triple(R.string.state_setup, R.string.state_setup_detail, R.color.warning)
            else -> Triple(R.string.state_ready, R.string.state_ready_detail, R.color.green)
        }
        findViewById<TextView>(R.id.status_title).setText(title)
        findViewById<TextView>(R.id.status_detail).setText(detail)
        findViewById<View>(R.id.status_dot).background.setTint(ContextCompat.getColor(this, color))
        findViewById<MaterialCardView>(R.id.status_card).setCardBackgroundColor(
            ContextCompat.getColor(this, if (enabled && ready) R.color.container_ready else R.color.container)
        )
        findViewById<TextView>(R.id.broadcast_status).apply {
            isVisible = lastBroadcast != 0L
            if (lastBroadcast != 0L) text = getString(R.string.last_broadcast, formatTime(lastBroadcast))
        }

        findViewById<View>(R.id.setup_section).isVisible = !ready
        findViewById<View>(R.id.setup_service).isVisible = !serviceOn
        findViewById<View>(R.id.setup_broadcast).isVisible = lastBroadcast == 0L
        findViewById<View>(R.id.setup_divider).isVisible = !serviceOn && lastBroadcast == 0L

        showActivity(settings.activity)
    }

    private fun showWait(seconds: Float) {
        findViewById<TextView>(R.id.wait_value).text = getString(R.string.wait_value, seconds)
    }

    private fun showActivity(entries: List<ActivityEntry>) {
        findViewById<View>(R.id.activity_empty).isVisible = entries.isEmpty()
        findViewById<View>(R.id.clear_activity).isVisible = entries.isNotEmpty()
        activityList.isVisible = entries.isNotEmpty()
        activityList.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for (entry in entries) {
            val row = inflater.inflate(R.layout.item_activity, activityList, false)
            row.findViewById<TextView>(R.id.track).text = entry.track.ifBlank { getString(R.string.unknown_track) }
            row.findViewById<TextView>(R.id.detail).text = detailText(entry)
            row.findViewById<TextView>(R.id.time).text = formatTime(entry.time)
            activityList.addView(row)
        }
    }

    /** "Result · Artist", with the result in green when lyrics opened and red on an error. */
    private fun detailText(entry: ActivityEntry): CharSequence {
        val (label, color) = when (entry.result) {
            ActivityResult.OPENED -> R.string.result_opened to R.color.green
            ActivityResult.NO_LYRICS -> R.string.result_no_lyrics to null
            ActivityResult.NOT_IN_FRONT -> R.string.result_not_in_front to null
            ActivityResult.NO_BLUETOOTH -> R.string.result_no_bluetooth to null
            ActivityResult.ERROR -> R.string.result_error to R.color.error
        }
        val text = SpannableStringBuilder(getString(label))
        color?.let { text.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, it)), 0, text.length, 0) }
        if (entry.artist.isNotBlank()) text.append(" · ").append(entry.artist)
        return text
    }

    private fun clearActivity() {
        val previous = settings.activity
        settings.activity = emptyList()
        Snackbar.make(findViewById(R.id.root), R.string.activity_cleared, Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) { settings.activity = previous }
            .show()
    }

    /** The time for today, the date for earlier days. */
    private fun formatTime(millis: Long): String =
        if (DateUtils.isToday(millis)) {
            DateFormat.getTimeFormat(this).format(Date(millis))
        } else {
            DateUtils.formatDateTime(this, millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
        }

    private fun isServiceEnabled(): Boolean {
        val enabled = android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val target = ComponentName(this, LyricsService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == target }
    }
}

/** Rounds to the slider's 0.5 s steps inside its range. */
private fun snapWait(seconds: Float): Float =
    (Math.round(seconds * 2) / 2f).coerceIn(WAIT_MIN_SECONDS, WAIT_MAX_SECONDS)
