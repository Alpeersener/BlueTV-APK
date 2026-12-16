package com.bluetv.iptv.data

import android.content.Context
import com.bluetv.iptv.model.PlaylistConfig
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class PlaylistPrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences("bluetv_playlists_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getAllPlaylists(): MutableList<PlaylistConfig> {
        val json = prefs.getString("playlists_json", null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<PlaylistConfig>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    fun saveAllPlaylists(list: List<PlaylistConfig>) {
        prefs.edit().putString("playlists_json", gson.toJson(list)).apply()
    }

    fun addOrUpdatePlaylist(playlist: PlaylistConfig) {
        val list = getAllPlaylists()
        val index = list.indexOfFirst { it.id == playlist.id }
        if (playlist.isActive) {
            list.forEach { it.isActive = false }
        }
        if (index >= 0) {
            list[index] = playlist
        } else {
            if (list.isEmpty()) {
                list.add(playlist.copy(isActive = true))
            } else {
                list.add(playlist)
            }
        }
        saveAllPlaylists(list)
    }

    fun setActivePlaylist(playlistId: String) {
        val list = getAllPlaylists()
        list.forEach { it.isActive = (it.id == playlistId) }
        saveAllPlaylists(list)
    }

    fun deletePlaylist(playlistId: String) {
        val list = getAllPlaylists()
        val wasActive = list.find { it.id == playlistId }?.isActive == true
        list.removeAll { it.id == playlistId }
        if (wasActive && list.isNotEmpty()) {
            list.first().isActive = true
        }
        saveAllPlaylists(list)
    }

    fun getActivePlaylist(): PlaylistConfig? {
        val list = getAllPlaylists()
        return list.firstOrNull { it.isActive } ?: list.firstOrNull()
    }
}
