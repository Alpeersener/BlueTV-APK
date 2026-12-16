package com.bluetv.iptv.model

enum class PlaylistType {
    XTREAM_CODES,
    M3U_URL
}

data class PlaylistConfig(
    val id: String,
    val name: String,
    val type: PlaylistType,
    val serverUrl: String,
    val username: String = "",
    val password: String = "",
    var isActive: Boolean = true
) {
    fun buildXtreamApiBaseUrl(): String {
        val cleanUrl = serverUrl.trimEnd('/')
        return "$cleanUrl/player_api.php?username=$username&password=$password"
    }

    fun buildM3uDownloadUrl(): String {
        return if (type == PlaylistType.M3U_URL) {
            serverUrl.trim()
        } else {
            val cleanUrl = serverUrl.trimEnd('/')
            "$cleanUrl/get.php?username=$username&password=$password&type=m3u_plus&output=ts"
        }
    }
}

data class CategoryItem(
    val categoryId: String,
    val categoryName: String,
    var isVisible: Boolean = true,
    var sortOrder: Int = 0,
    var isCustomOrder: Boolean = false
)

data class ChannelItem(
    val streamId: String,
    val name: String,
    val categoryId: String,
    val streamUrl: String,
    val serverIndex: Int = 0,
    val logoUrl: String? = null,
    val currentProgramTitle: String = "Canlı Yayın",
    val currentProgramDesc: String = "Yayın akışı bilgisi bekleniyor."
)

data class EpisodeItem(
    val episodeId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val duration: String,
    val streamUrl: String
)

data class LoadedIptvContent(
    val categories: List<CategoryItem>,
    val channelsByCategory: Map<String, List<ChannelItem>>
)
