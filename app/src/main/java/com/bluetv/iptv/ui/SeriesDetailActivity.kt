package com.bluetv.iptv.ui

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bluetv.iptv.R
import com.bluetv.iptv.model.EpisodeItem
import com.google.android.material.tabs.TabLayout

class SeriesDetailActivity : AppCompatActivity() {

    private lateinit var tabSeasons: TabLayout
    private lateinit var rvEpisodes: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_series_detail)

        tabSeasons = findViewById(R.id.tabSeasons)
        rvEpisodes = findViewById(R.id.rvEpisodes)
        rvEpisodes.layoutManager = LinearLayoutManager(this)

        val allEpisodes = listOf(
            EpisodeItem("1", 1, 1, "1. Bölüm - Başlangıç", "48 dk", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"),
            EpisodeItem("2", 1, 2, "2. Bölüm - İz Sürme", "51 dk", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"),
            EpisodeItem("3", 2, 1, "1. Bölüm - Yeni Dönem", "54 dk", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8")
        )

        val seasonsMap = allEpisodes.groupBy { it.seasonNumber }.toSortedMap()
        val seasonNumbers = seasonsMap.keys.toList()

        setupTvSeasonTabs(tabSeasons, seasonNumbers, rvEpisodes) { selectedSeason ->
            val episodes = seasonsMap[selectedSeason].orEmpty()
            bindEpisodes(episodes)
        }

        if (seasonNumbers.isNotEmpty()) {
            bindEpisodes(seasonsMap[seasonNumbers.first()].orEmpty())
        }
    }

    private fun bindEpisodes(episodes: List<EpisodeItem>) {
        rvEpisodes.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val tv = TextView(parent.context).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 8, 0, 8) }
                    setPadding(28, 22, 28, 22)
                    textSize = 18f
                    setTextColor(0xFFF8FAFC.toInt())
                    setBackgroundResource(R.drawable.bg_tv_focus_selector)
                    applyTvFocusAnimation(1.02f)
                }
                return object : RecyclerView.ViewHolder(tv) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val ep = episodes[position]
                (holder.itemView as TextView).text = "${ep.seasonNumber}. Sezon • ${ep.title} (${ep.duration})"
                holder.itemView.setOnClickListener {
                    val intent = Intent(this@SeriesDetailActivity, VodPlayerActivity::class.java).apply {
                        putExtra(VodPlayerActivity.EXTRA_TITLE, ep.title)
                        putExtra(VodPlayerActivity.EXTRA_SUBTITLE, "${ep.seasonNumber}. Sezon • ${ep.duration}")
                        putExtra(VodPlayerActivity.EXTRA_STREAM_URL, ep.streamUrl)
                    }
                    startActivity(intent)
                }
            }

            override fun getItemCount(): Int = episodes.size
        }
    }
}
