package com.bluetv.iptv.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bluetv.iptv.R
import com.bluetv.iptv.data.SettingsPrefsManager
import com.bluetv.iptv.player.BlueTvPlayerManager
import org.videolan.libvlc.util.VLCVideoLayout
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class VodPlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TITLE = "extra_vod_title"
        const val EXTRA_SUBTITLE = "extra_vod_subtitle"
        const val EXTRA_STREAM_URL = "extra_vod_stream_url"
    }

    private lateinit var playerManager: BlueTvPlayerManager
    private lateinit var settingsPrefs: SettingsPrefsManager

    private lateinit var vlcVodLayout: VLCVideoLayout
    private lateinit var vodOsdContainer: View
    private lateinit var tvVodTitle: TextView
    private lateinit var tvVodSubtitle: TextView
    private lateinit var tvSeekBadge: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalDuration: TextView
    private lateinit var seekProgressBar: ProgressBar

    private val handler = Handler(Looper.getMainLooper())

    private var isSeekingInProgress = false
    private var pendingTargetMs = 0L
    private var accumulatedDeltaMs = 0L

    private val applyPendingSeekRunnable = Runnable {
        if (isSeekingInProgress) {
            playerManager.seekToMs(pendingTargetMs)
            isSeekingInProgress = false
            accumulatedDeltaMs = 0L
            handler.postDelayed({ tvSeekBadge.visibility = View.GONE }, 700L)
        }
    }

    private val hideOsdRunnable = Runnable {
        if (!isSeekingInProgress && playerManager.isPlaying()) {
            vodOsdContainer.visibility = View.GONE
        }
    }

    private val progressUpdaterRunnable = object : Runnable {
        override fun run() {
            updateProgressUi()
            handler.postDelayed(this, 500L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vod_player)

        playerManager = BlueTvPlayerManager(this)
        settingsPrefs = SettingsPrefsManager(this)

        vlcVodLayout = findViewById(R.id.vlcVodLayout)
        vodOsdContainer = findViewById(R.id.vodOsdContainer)
        tvVodTitle = findViewById(R.id.tvVodTitle)
        tvVodSubtitle = findViewById(R.id.tvVodSubtitle)
        tvSeekBadge = findViewById(R.id.tvSeekBadge)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvTotalDuration = findViewById(R.id.tvTotalDuration)
        seekProgressBar = findViewById(R.id.seekProgressBar)

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Dizi / Film Oynatıcı"
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: "Sağ/Sol ok tuşları ile doğrudan ileri/geri sarabilirsiniz"
        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL)
            ?.takeIf { it.isNotBlank() }
            ?: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"

        tvVodTitle.text = title
        tvVodSubtitle.text = subtitle

        playerManager.attachView(vlcVodLayout)
        playerManager.playStream(streamUrl)

        showOsdTemporarily()
        handler.post(progressUpdaterRunnable)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    val stepMs = settingsPrefs.vodSeekStepSeconds * 1000L
                    handleDirectSeek(stepMs)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    val stepMs = settingsPrefs.vodSeekStepSeconds * 1000L
                    handleDirectSeek(-stepMs)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    val nowPlaying = playerManager.togglePlayPause()
                    tvSeekBadge.text = if (nowPlaying) "▶ Oynatılıyor" else "⏸ Duraklatıldı"
                    tvSeekBadge.visibility = View.VISIBLE
                    showOsdTemporarily()
                    if (nowPlaying) {
                        handler.postDelayed({ tvSeekBadge.visibility = View.GONE }, 900L)
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                    showOsdTemporarily()
                    return true
                }
                KeyEvent.KEYCODE_MENU -> {
                    val isHw = playerManager.toggleDecoder()
                    val modeText = if (isHw) "Donanım Çözücü (HW)" else "Yazılım Çözücü (SW)"
                    Toast.makeText(this, "Çözücü: $modeText", Toast.LENGTH_SHORT).show()
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (vodOsdContainer.visibility == View.VISIBLE && playerManager.isPlaying()) {
                        vodOsdContainer.visibility = View.GONE
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleDirectSeek(deltaMs: Long) {
        val duration = playerManager.getDurationMs()
        val basePosition = if (isSeekingInProgress) {
            pendingTargetMs
        } else {
            playerManager.getCurrentPositionMs()
        }

        isSeekingInProgress = true
        accumulatedDeltaMs += deltaMs

        val rawTarget = basePosition + deltaMs
        pendingTargetMs = if (duration > 0L) {
            rawTarget.coerceIn(0L, duration)
        } else {
            rawTarget.coerceAtLeast(0L)
        }

        vodOsdContainer.visibility = View.VISIBLE
        tvSeekBadge.visibility = View.VISIBLE

        val totalSecondsDelta = abs(accumulatedDeltaMs / 1000L)
        tvSeekBadge.text = if (accumulatedDeltaMs >= 0) {
            "⏩ +$totalSecondsDelta sn"
        } else {
            "⏪ -$totalSecondsDelta sn"
        }

        tvCurrentTime.text = formatDurationMs(pendingTargetMs)
        if (duration > 0L) {
            tvTotalDuration.text = formatDurationMs(duration)
            seekProgressBar.max = 1000
            seekProgressBar.progress = ((pendingTargetMs * 1000L) / duration).toInt().coerceIn(0, 1000)
        }

        handler.removeCallbacks(applyPendingSeekRunnable)
        handler.removeCallbacks(hideOsdRunnable)
        handler.postDelayed(applyPendingSeekRunnable, 280L)
        handler.postDelayed(hideOsdRunnable, 3500L)
    }

    private fun updateProgressUi() {
        if (isSeekingInProgress) return
        val current = playerManager.getCurrentPositionMs()
        val duration = playerManager.getDurationMs()

        tvCurrentTime.text = formatDurationMs(current)
        if (duration > 0L) {
            tvTotalDuration.text = formatDurationMs(duration)
            seekProgressBar.max = 1000
            seekProgressBar.progress = ((current * 1000L) / duration).toInt().coerceIn(0, 1000)
        } else {
            tvTotalDuration.text = "--:--"
        }
    }

    private fun showOsdTemporarily() {
        vodOsdContainer.visibility = View.VISIBLE
        handler.removeCallbacks(hideOsdRunnable)
        handler.postDelayed(hideOsdRunnable, 3500L)
    }

    private fun formatDurationMs(millis: Long): String {
        val totalSeconds = millis.coerceAtLeast(0L) / 1000L
        val hours = TimeUnit.SECONDS.toHours(totalSeconds)
        val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) % 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        playerManager.release()
        super.onDestroy()
    }
}
