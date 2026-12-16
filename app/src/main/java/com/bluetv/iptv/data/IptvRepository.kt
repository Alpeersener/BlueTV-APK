package com.bluetv.iptv.data

import android.os.Handler
import android.os.Looper
import com.bluetv.iptv.model.CategoryItem
import com.bluetv.iptv.model.ChannelItem
import com.bluetv.iptv.model.LoadedIptvContent
import com.bluetv.iptv.model.PlaylistConfig
import com.bluetv.iptv.model.PlaylistType
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Xtream Codes ve M3U kaynaklarını hiçbir alfabetik sıralama uygulamadan
 * doğrudan sunucunun gönderdiği JSON / satır sırasına göre yükler.
 */
class IptvRepository {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun loadPlaylistInServerOrder(
        playlist: PlaylistConfig,
        onSuccess: (LoadedIptvContent) -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val result = if (playlist.type == PlaylistType.XTREAM_CODES) {
                    fetchXtreamInServerOrder(playlist)
                } else {
                    fetchM3uInServerOrder(playlist.buildM3uDownloadUrl())
                }
                mainHandler.post { onSuccess(result) }
            } catch (e: Exception) {
                mainHandler.post { onError(e.message ?: "IPTV listesi sunucudan yüklenemedi") }
            }
        }
    }

    private fun fetchXtreamInServerOrder(playlist: PlaylistConfig): LoadedIptvContent {
        val baseApi = playlist.buildXtreamApiBaseUrl()
        val cleanHost = playlist.serverUrl.trimEnd('/')

        // 1. Kategorileri sunucunun gönderdiği JSON dizisi sırasıyla oku
        val catJsonStr = httpGet("$baseApi&action=get_live_categories")
        val catArray = JSONArray(catJsonStr)

        val orderedCategories = ArrayList<CategoryItem>(catArray.length())
        // LinkedHashMap kullanarak sunucudaki kategori sırasını %100 koru
        val channelsMap = LinkedHashMap<String, MutableList<ChannelItem>>()

        for (i in 0 until catArray.length()) {
            val obj = catArray.getJSONObject(i)
            val catId = obj.optString("category_id")
            val catName = obj.optString("category_name")
            if (catId.isNotEmpty()) {
                orderedCategories.add(
                    CategoryItem(
                        categoryId = catId,
                        categoryName = catName,
                        isVisible = true,
                        sortOrder = i,
                        isCustomOrder = false
                    )
                )
                channelsMap[catId] = ArrayList()
            }
        }

        // 2. Canlı yayın kanallarını sunucunun gönderdiği JSON dizisi sırasıyla oku
        val streamsJsonStr = httpGet("$baseApi&action=get_live_streams")
        val streamsArray = JSONArray(streamsJsonStr)

        for (i in 0 until streamsArray.length()) {
            val obj = streamsArray.getJSONObject(i)
            val streamId = obj.optString("stream_id")
            val name = obj.optString("name")
            val catId = obj.optString("category_id")
            val icon = obj.optString("stream_icon").takeIf { it.isNotBlank() }

            if (streamId.isNotEmpty()) {
                val streamUrl = "$cleanHost/${playlist.username}/${playlist.password}/$streamId.ts"
                val channel = ChannelItem(
                    streamId = streamId,
                    name = name,
                    categoryId = catId,
                    streamUrl = streamUrl,
                    serverIndex = i,
                    logoUrl = icon,
                    currentProgramTitle = name,
                    currentProgramDesc = "Sunucu Sırası #${i + 1} • Canlı Yayın"
                )
                channelsMap.getOrPut(catId) { ArrayList() }.add(channel)
            }
        }

        return LoadedIptvContent(
            categories = orderedCategories,
            channelsByCategory = channelsMap
        )
    }

    private fun fetchM3uInServerOrder(m3uUrl: String): LoadedIptvContent {
        val rawText = httpGet(m3uUrl)
        val lines = rawText.lines()

        // LinkedHashMap satır sırasını korur
        val categoryNameToId = LinkedHashMap<String, String>()
        val orderedCategories = ArrayList<CategoryItem>()
        val channelsMap = LinkedHashMap<String, MutableList<ChannelItem>>()

        var pendingName = ""
        var pendingGroup = "Genel"
        var pendingLogo: String? = null
        var streamCounter = 0

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingGroup = extractM3uAttr(line, "group-title").ifEmpty { "Genel" }
                pendingLogo = extractM3uAttr(line, "tvg-logo").takeIf { it.isNotEmpty() }
                val commaIdx = line.lastIndexOf(',')
                pendingName = if (commaIdx >= 0 && commaIdx < line.length - 1) {
                    line.substring(commaIdx + 1).trim()
                } else {
                    "Kanal ${streamCounter + 1}"
                }
            } else if (!line.startsWith("#")) {
                val catId = categoryNameToId.getOrPut(pendingGroup) {
                    val newId = "m3u_cat_${orderedCategories.size}"
                    orderedCategories.add(
                        CategoryItem(
                            categoryId = newId,
                            categoryName = pendingGroup,
                            isVisible = true,
                            sortOrder = orderedCategories.size,
                            isCustomOrder = false
                        )
                    )
                    channelsMap[newId] = ArrayList()
                    newId
                }

                val channel = ChannelItem(
                    streamId = "m3u_$streamCounter",
                    name = pendingName.ifEmpty { "Kanal ${streamCounter + 1}" },
                    categoryId = catId,
                    streamUrl = line,
                    serverIndex = streamCounter,
                    logoUrl = pendingLogo,
                    currentProgramTitle = pendingName,
                    currentProgramDesc = "Sunucu Sırası #${streamCounter + 1} • M3U Canlı Akış"
                )
                channelsMap[catId]?.add(channel)
                streamCounter++
                pendingName = ""
            }
        }

        return LoadedIptvContent(
            categories = orderedCategories,
            channelsByCategory = channelsMap
        )
    }

    private fun extractM3uAttr(extinfLine: String, attrName: String): String {
        val pattern = Regex("$attrName="([^"]*)"", RegexOption.IGNORE_CASE)
        return pattern.find(extinfLine)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 20000
            setRequestProperty("User-Agent", "BlueTV-AndroidTV/2.4")
        }
        return conn.inputStream.use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
        }
    }
}
