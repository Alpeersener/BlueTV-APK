package com.bluetv.iptv.player

import android.content.Context
import android.net.Uri
import com.bluetv.iptv.data.SettingsPrefsManager
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class BlueTvPlayerManager(private val context: Context) {

    private val settings = SettingsPrefsManager(context)
    private var libVLC: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentUrl: String? = null
    var isHardwareDecoding: Boolean = settings.defaultHardwareDecoder
        private set

    init {
        initLibVlc()
    }

    private fun initLibVlc() {
        val cacheMs = settings.networkCachingMs
        val options = ArrayList<String>().apply {
            add("--avcodec-hw=any")
            add("--network-caching=$cacheMs")
            add("--vout=android-display")
            add("--android-display-chroma=RV32") // 4K 10-bit HEVC siyah ekran koruması
            add("--deinterlace=0")
            add("--drop-late-frames")
            add("--skip-frames")
            add("--audio-time-stretch")
            if (settings.audioPassthrough) {
                add("--spdif")
            }
        }
        libVLC = LibVLC(context, options)
        mediaPlayer = MediaPlayer(libVLC)
    }

    fun attachView(videoLayout: VLCVideoLayout) {
        mediaPlayer?.detachViews()
        mediaPlayer?.attachViews(videoLayout, null, false, false)
    }

    fun playStream(url: String, useHwDecoder: Boolean = isHardwareDecoding) {
        val vlc = libVLC ?: return
        val player = mediaPlayer ?: return

        currentUrl = url
        isHardwareDecoding = useHwDecoder

        if (player.isPlaying) {
            player.stop()
        }

        val media = Media(vlc, Uri.parse(url)).apply {
            if (useHwDecoder) {
                setHWDecoderEnabled(true, false)
                addOption(":codec=mediacodec_ndk,mediacodec_jni,all")
            } else {
                setHWDecoderEnabled(false, false)
                addOption(":codec=avcodec,all")
            }
            addOption(":network-caching=${settings.networkCachingMs}")
        }

        player.media = media
        media.release()
        player.play()
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    fun togglePlayPause(): Boolean {
        val player = mediaPlayer ?: return false
        return if (player.isPlaying) {
            player.pause()
            false
        } else {
            player.play()
            true
        }
    }

    fun getCurrentPositionMs(): Long {
        val t = mediaPlayer?.time ?: 0L
        return if (t < 0L) 0L else t
    }

    fun getDurationMs(): Long {
        val len = mediaPlayer?.length ?: 0L
        return if (len < 0L) 0L else len
    }

    fun seekToMs(targetMs: Long) {
        val player = mediaPlayer ?: return
        val duration = getDurationMs()
        val clamped = if (duration > 0L) {
            targetMs.coerceIn(0L, duration)
        } else {
            targetMs.coerceAtLeast(0L)
        }
        player.time = clamped
    }

    fun toggleDecoder(): Boolean {
        val url = currentUrl ?: return isHardwareDecoding
        val nextMode = !isHardwareDecoding
        val savedTime = getCurrentPositionMs()
        playStream(url, nextMode)
        if (savedTime > 0L) {
            seekToMs(savedTime)
        }
        return nextMode
    }

    fun reloadSettingsAndRestart() {
        isHardwareDecoding = settings.defaultHardwareDecoder
        val url = currentUrl
        release()
        initLibVlc()
        if (url != null) {
            playStream(url, isHardwareDecoding)
        }
    }

    fun release() {
        mediaPlayer?.stop()
        mediaPlayer?.detachViews()
        mediaPlayer?.release()
        libVLC?.release()
        mediaPlayer = null
        libVLC = null
    }
}
