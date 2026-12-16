package com.bluetv.iptv.data

import android.content.Context

class SettingsPrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences("bluetv_tivimate_settings", Context.MODE_PRIVATE)

    // Sıralama Tercihi: false = Sunucu Sırası (Varsayılan), true = Alfabetik (A-Z)
    var sortChannelsAlphabetically: Boolean
        get() = prefs.getBoolean("sort_channels_alphabetically", false)
        set(value) = prefs.edit().putBoolean("sort_channels_alphabetically", value).apply()

    // Genel (General)
    var autoStartLastChannel: Boolean
        get() = prefs.getBoolean("auto_start_last_channel", true)
        set(value) = prefs.edit().putBoolean("auto_start_last_channel", value).apply()

    var confirmExitOnBack: Boolean
        get() = prefs.getBoolean("confirm_exit_on_back", true)
        set(value) = prefs.edit().putBoolean("confirm_exit_on_back", value).apply()

    // Oynatma (Playback - TiviMate & 4K HEVC & VOD Sarma)
    var defaultHardwareDecoder: Boolean
        get() = prefs.getBoolean("default_hw_decoder", true)
        set(value) = prefs.edit().putBoolean("default_hw_decoder", value).apply()

    var networkCachingMs: Int
        get() = prefs.getInt("network_caching_ms", 3500)
        set(value) = prefs.edit().putInt("network_caching_ms", value).apply()

    var vodSeekStepSeconds: Int
        get() = prefs.getInt("vod_seek_step_seconds", 10)
        set(value) = prefs.edit().putInt("vod_seek_step_seconds", value).apply()

    var autoFrameRate: Boolean
        get() = prefs.getBoolean("auto_frame_rate", false)
        set(value) = prefs.edit().putBoolean("auto_frame_rate", value).apply()

    var audioPassthrough: Boolean
        get() = prefs.getBoolean("audio_passthrough", false)
        set(value) = prefs.edit().putBoolean("audio_passthrough", value).apply()

    // TV Rehberi (EPG)
    var epgUpdateIntervalHours: Int
        get() = prefs.getInt("epg_update_interval_hours", 24)
        set(value) = prefs.edit().putInt("epg_update_interval_hours", value).apply()

    var epgPastDaysToKeep: Int
        get() = prefs.getInt("epg_past_days", 1)
        set(value) = prefs.edit().putInt("epg_past_days", value).apply()

    // Görünüm (Appearance)
    var showChannelPreview: Boolean
        get() = prefs.getBoolean("show_channel_preview", true)
        set(value) = prefs.edit().putBoolean("show_channel_preview", value).apply()

    var use24HourFormat: Boolean
        get() = prefs.getBoolean("use_24h_format", true)
        set(value) = prefs.edit().putBoolean("use_24h_format", value).apply()

    var fontScalePercent: Int
        get() = prefs.getInt("font_scale_percent", 100)
        set(value) = prefs.edit().putInt("font_scale_percent", value).apply()

    // Ebeveyn Kontrolü (Parental Control)
    var parentalPin: String
        get() = prefs.getString("parental_pin", "") ?: ""
        set(value) = prefs.edit().putString("parental_pin", value).apply()

    var hideAdultCategories: Boolean
        get() = prefs.getBoolean("hide_adult_categories", false)
        set(value) = prefs.edit().putBoolean("hide_adult_categories", value).apply()
}
