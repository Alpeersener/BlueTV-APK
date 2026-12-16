package com.bluetv.iptv.ui

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bluetv.iptv.R
import com.bluetv.iptv.data.CategoryPrefsManager
import com.bluetv.iptv.data.IptvRepository
import com.bluetv.iptv.data.PlaylistPrefsManager
import com.bluetv.iptv.data.SettingsPrefsManager
import com.bluetv.iptv.model.CategoryItem
import com.bluetv.iptv.model.ChannelItem
import com.bluetv.iptv.player.BlueTvPlayerManager
import org.videolan.libvlc.util.VLCVideoLayout

class LiveTvActivity : AppCompatActivity() {

    private lateinit var playerManager: BlueTvPlayerManager
    private lateinit var categoryPrefs: CategoryPrefsManager
    private lateinit var settingsPrefs: SettingsPrefsManager
    private lateinit var playlistPrefs: PlaylistPrefsManager
    private val iptvRepository = IptvRepository()

    private lateinit var rvCategories: RecyclerView
    private lateinit var rvChannels: RecyclerView
    private lateinit var previewContainer: FrameLayout
    private lateinit var vlcLayout: VLCVideoLayout
    private lateinit var tvProgramTitle: TextView
    private lateinit var tvProgramDesc: TextView
    private lateinit var btnOpenSettings: TextView

    private var isFullScreen = false
    private var loadedChannelsMap: Map<String, List<ChannelItem>> = emptyMap()
    private var lastLoadedPlaylistId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_live_tv)

        playerManager = BlueTvPlayerManager(this)
        categoryPrefs = CategoryPrefsManager(this)
        settingsPrefs = SettingsPrefsManager(this)
        playlistPrefs = PlaylistPrefsManager(this)

        rvCategories = findViewById(R.id.rvCategories)
        rvChannels = findViewById(R.id.rvChannels)
        previewContainer = findViewById(R.id.playerPreviewContainer)
        vlcLayout = findViewById(R.id.vlcPreviewLayout)
        tvProgramTitle = findViewById(R.id.tvCurrentProgramTitle)
        tvProgramDesc = findViewById(R.id.tvCurrentProgramDesc)
        btnOpenSettings = findViewById(R.id.btnOpenSettings)

        playerManager.attachView(vlcLayout)
        previewContainer.applyTvFocusAnimation(1.02f)
        previewContainer.setOnClickListener { toggleFullScreen() }

        btnOpenSettings.applyTvFocusAnimation(1.04f)
        btnOpenSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        loadActiveIptvContent()
    }

    override fun onResume() {
        super.onResume()
        playerManager.reloadSettingsAndRestart()
        previewContainer.visibility = if (settingsPrefs.showChannelPreview || isFullScreen) View.VISIBLE else View.GONE

        val activePlaylist = playlistPrefs.getActivePlaylist()
        btnOpenSettings.text = if (activePlaylist != null) {
            "⚙ Ayarlar • ${activePlaylist.name}"
        } else {
            "⚙ Ayarlar (Liste Ekle)"
        }

        if (activePlaylist?.id != lastLoadedPlaylistId) {
            loadActiveIptvContent()
        }
    }

    private fun loadActiveIptvContent() {
        val activePlaylist = playlistPrefs.getActivePlaylist()
        lastLoadedPlaylistId = activePlaylist?.id

        if (activePlaylist == null) {
            loadedChannelsMap = emptyMap()
            bindCategories(getFallbackDemoCategories())
            return
        }

        tvProgramTitle.text = "Sunucudan Yükleniyor..."
        tvProgramDesc.text = "${activePlaylist.name} listesi sunucunun verdiği orijinal sıraya göre alınıyor..."

        iptvRepository.loadPlaylistInServerOrder(
            playlist = activePlaylist,
            onSuccess = { content ->
                // Sunucudan gelen orijinal sırayı hiçbir alfabetik sıralama olmadan bağla
                loadedChannelsMap = content.channelsByCategory
                tvProgramTitle.text = "${activePlaylist.name} Yüklendi"
                tvProgramDesc.text = "Toplam ${content.categories.size} kategori sunucu sırasına göre listelendi."
                bindCategories(content.categories)
            },
            onError = { errMsg ->
                Toast.makeText(this, "Sunucu hatası: $errMsg", Toast.LENGTH_LONG).show()
                loadedChannelsMap = emptyMap()
                bindCategories(getFallbackDemoCategories())
            }
        )
    }

    private fun getFallbackDemoCategories(): List<CategoryItem> = listOf(
        CategoryItem("tr_ulusal", "TR - Ulusal Kanallar", sortOrder = 0),
        CategoryItem("tr_spor", "TR - Spor & 4K UHD", sortOrder = 1),
        CategoryItem("tr_belgesel", "TR - Belgesel", sortOrder = 2),
        CategoryItem("vod_diziler", "Diziler (VOD - Direkt Sarma)", sortOrder = 3),
        CategoryItem("de_sky", "DE - Almanya", sortOrder = 4)
    )

    private fun bindCategories(serverCategories: List<CategoryItem>) {
        // Varsayılan olarak sunucunun gönderdiği sırayı (serverCategories) korur
        val orderedCategories = categoryPrefs.mergeWithSavedStates(
            serverOrderedCategories = serverCategories,
            includeHidden = false,
            useAlphabeticalSort = settingsPrefs.sortChannelsAlphabetically
        ).toMutableList()

        rvCategories.layoutManager = LinearLayoutManager(this)
        rvCategories.adapter = CategoryAdapter(
            items = orderedCategories,
            onCategorySelected = { selectedCat ->
                if (selectedCat.categoryId == "vod_diziler") {
                    startActivity(Intent(this, SeriesDetailActivity::class.java))
                } else {
                    loadChannelsForCategory(selectedCat)
                }
            },
            onCategoriesUpdated = { updatedList ->
                categoryPrefs.saveCategoryStates(updatedList, markAsCustomOrder = true)
                Toast.makeText(this, "Özel kategori sırası kaydedildi", Toast.LENGTH_SHORT).show()
            }
        )

        if (orderedCategories.isNotEmpty()) {
            loadChannelsForCategory(orderedCategories.first())
        }
    }

    private fun loadChannelsForCategory(category: CategoryItem) {
        val serverChannels = loadedChannelsMap[category.categoryId]
        val rawChannels = if (!serverChannels.isNullOrEmpty()) {
            serverChannels
        } else {
            listOf(
                ChannelItem(
                    streamId = "101",
                    name = "${category.categoryName} 1 (4K HEVC)",
                    categoryId = category.categoryId,
                    streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    serverIndex = 0,
                    currentProgramTitle = "Canlı Yayın (Demo Akışı)",
                    currentProgramDesc = "Ayarlar > Oynatma Listeleri menüsünden kendi Xtream/M3U hesabınızı ekleyebilirsiniz."
                )
            )
        }

        // Sunucu sırası (serverIndex) varsayılan olarak korunur
        val channelsToShow = if (settingsPrefs.sortChannelsAlphabetically) {
            rawChannels.sortedBy { it.name.lowercase() }
        } else {
            rawChannels.sortedBy { it.serverIndex }
        }

        rvChannels.layoutManager = LinearLayoutManager(this)
        rvChannels.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val tv = TextView(parent.context).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 6, 0, 6) }
                    setPadding(24, 20, 24, 20)
                    textSize = 17f * (settingsPrefs.fontScalePercent / 100f)
                    setTextColor(0xFFF8FAFC.toInt())
                    setBackgroundResource(R.drawable.bg_tv_focus_selector)
                    applyTvFocusAnimation(1.03f)
                }
                return object : RecyclerView.ViewHolder(tv) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val ch = channelsToShow[position]
                (holder.itemView as TextView).text = ch.name
                holder.itemView.setOnClickListener {
                    tvProgramTitle.text = ch.currentProgramTitle
                    tvProgramDesc.text = ch.currentProgramDesc
                    playerManager.playStream(ch.streamUrl)
                }
            }

            override fun getItemCount(): Int = channelsToShow.size
        }
    }

    private fun toggleFullScreen() {
        isFullScreen = !isFullScreen
        val visibility = if (isFullScreen) View.GONE else View.VISIBLE
        btnOpenSettings.visibility = visibility
        rvCategories.visibility = visibility
        rvChannels.visibility = visibility
        findViewById<View>(R.id.epgDetailContainer).visibility = visibility

        val params = previewContainer.layoutParams as ConstraintLayout.LayoutParams
        if (isFullScreen) {
            params.width = ConstraintLayout.LayoutParams.MATCH_PARENT
            params.height = ConstraintLayout.LayoutParams.MATCH_PARENT
            params.marginStart = 0
        } else {
            params.width = 0
            params.height = 0
            params.marginStart = 20
        }
        previewContainer.layoutParams = params
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            val isHw = playerManager.toggleDecoder()
            val modeText = if (isHw) "Donanım Çözücü (HW)" else "Yazılım Çözücü (SW - 4K Uyumlu)"
            Toast.makeText(this, "Çözücü Değiştirildi: $modeText", Toast.LENGTH_SHORT).show()
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && isFullScreen) {
            toggleFullScreen()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        playerManager.release()
        super.onDestroy()
    }
}
