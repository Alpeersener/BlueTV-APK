package com.bluetv.iptv.ui

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bluetv.iptv.R
import com.bluetv.iptv.data.PlaylistPrefsManager
import com.bluetv.iptv.model.PlaylistConfig
import com.bluetv.iptv.model.PlaylistType
import java.util.UUID

class PlaylistsActivity : AppCompatActivity() {

    private lateinit var playlistPrefs: PlaylistPrefsManager
    private lateinit var rvPlaylists: RecyclerView
    private lateinit var btnAddXtream: TextView
    private lateinit var btnAddM3u: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playlists)

        playlistPrefs = PlaylistPrefsManager(this)
        rvPlaylists = findViewById(R.id.rvPlaylists)
        btnAddXtream = findViewById(R.id.btnAddXtream)
        btnAddM3u = findViewById(R.id.btnAddM3u)

        btnAddXtream.applyTvFocusAnimation(1.03f)
        btnAddM3u.applyTvFocusAnimation(1.03f)

        btnAddXtream.setOnClickListener {
            showPlaylistEditorDialog(PlaylistType.XTREAM_CODES, existing = null)
        }
        btnAddM3u.setOnClickListener {
            showPlaylistEditorDialog(PlaylistType.M3U_URL, existing = null)
        }

        renderPlaylists()
    }

    private fun renderPlaylists() {
        val playlists = playlistPrefs.getAllPlaylists()
        rvPlaylists.layoutManager = LinearLayoutManager(this)
        rvPlaylists.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val row = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 8, 0, 8) }
                    setPadding(24, 20, 24, 20)
                    setBackgroundResource(R.drawable.bg_tv_focus_selector)
                    applyTvFocusAnimation(1.02f)
                }

                val leftCol = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                val tvTitle = TextView(parent.context).apply {
                    id = android.R.id.text1
                    textSize = 18f
                    setTextColor(Color.parseColor("#F8FAFC"))
                }
                val tvSub = TextView(parent.context).apply {
                    id = android.R.id.text2
                    textSize = 13f
                    setTextColor(Color.parseColor("#94A3B8"))
                }
                leftCol.addView(tvTitle)
                leftCol.addView(tvSub)

                val tvStatus = TextView(parent.context).apply {
                    id = android.R.id.summary
                    textSize = 15f
                    setPadding(16, 0, 0, 0)
                }

                row.addView(leftCol)
                row.addView(tvStatus)
                return object : RecyclerView.ViewHolder(row) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val item = playlists[position]
                val typeTag = if (item.type == PlaylistType.XTREAM_CODES) "Xtream Codes" else "M3U URL"
                holder.itemView.findViewById<TextView>(android.R.id.text1).text = "${item.name} ($typeTag)"
                holder.itemView.findViewById<TextView>(android.R.id.text2).text =
                    if (item.type == PlaylistType.XTREAM_CODES) {
                        "${item.serverUrl}  •  Kullanıcı: ${item.username}"
                    } else {
                        item.serverUrl
                    }

                val tvStatus = holder.itemView.findViewById<TextView>(android.R.id.summary)
                if (item.isActive) {
                    tvStatus.text = "● Aktif Liste"
                    tvStatus.setTextColor(Color.parseColor("#38BDF8"))
                } else {
                    tvStatus.text = "Pasif"
                    tvStatus.setTextColor(Color.parseColor("#64748B"))
                }

                holder.itemView.setOnClickListener {
                    showPlaylistActionMenu(item)
                }
            }

            override fun getItemCount(): Int = playlists.size
        }
    }

    private fun showPlaylistActionMenu(item: PlaylistConfig) {
        val options = arrayOf(
            "Aktif Oynatma Listesi Olarak Seç",
            "Düzenle (URL / Kullanıcı Bilgileri)",
            "Listeyi Sil"
        )
        AlertDialog.Builder(this)
            .setTitle(item.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        playlistPrefs.setActivePlaylist(item.id)
                        Toast.makeText(this, "${item.name} aktif liste yapıldı", Toast.LENGTH_SHORT).show()
                        renderPlaylists()
                    }
                    1 -> showPlaylistEditorDialog(item.type, existing = item)
                    2 -> {
                        playlistPrefs.deletePlaylist(item.id)
                        Toast.makeText(this, "Oynatma listesi silindi", Toast.LENGTH_SHORT).show()
                        renderPlaylists()
                    }
                }
            }
            .show()
    }

    private fun showPlaylistEditorDialog(type: PlaylistType, existing: PlaylistConfig?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 12)
        }

        val etName = EditText(this).apply {
            hint = "Liste Adı (Örn: Ana IPTV)"
            setText(existing?.name ?: "")
        }
        val etUrl = EditText(this).apply {
            hint = if (type == PlaylistType.XTREAM_CODES) {
                "Sunucu URL (http://sunucu.com:8080)"
            } else {
                "M3U URL (http://sunucu.com/get.php?...)"
            }
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setText(existing?.serverUrl ?: "")
        }

        container.addView(etName)
        container.addView(etUrl)

        var etUser: EditText? = null
        var etPass: EditText? = null

        if (type == PlaylistType.XTREAM_CODES) {
            etUser = EditText(this).apply {
                hint = "Kullanıcı Adı"
                setText(existing?.username ?: "")
            }
            etPass = EditText(this).apply {
                hint = "Şifre"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                setText(existing?.password ?: "")
            }
            container.addView(etUser)
            container.addView(etPass)
        }

        val dialogTitle = when {
            existing != null -> "Oynatma Listesini Düzenle"
            type == PlaylistType.XTREAM_CODES -> "Yeni Xtream Codes Girişi"
            else -> "Yeni M3U URL Ekle"
        }

        AlertDialog.Builder(this)
            .setTitle(dialogTitle)
            .setView(container)
            .setPositiveButton("Kaydet") { _, _ ->
                val name = etName.text.toString().trim().ifEmpty { "BlueTV Liste" }
                val url = etUrl.text.toString().trim()
                val user = etUser?.text?.toString()?.trim().orEmpty()
                val pass = etPass?.text?.toString()?.trim().orEmpty()

                if (url.isEmpty()) {
                    Toast.makeText(this, "Sunucu URL alanı boş bırakılamaz", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (type == PlaylistType.XTREAM_CODES && (user.isEmpty() || pass.isEmpty())) {
                    Toast.makeText(this, "Kullanıcı adı ve şifre zorunludur", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val config = PlaylistConfig(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    name = name,
                    type = type,
                    serverUrl = url,
                    username = user,
                    password = pass,
                    isActive = existing?.isActive ?: true
                )
                playlistPrefs.addOrUpdatePlaylist(config)
                Toast.makeText(this, "Oynatma listesi kaydedildi", Toast.LENGTH_SHORT).show()
                renderPlaylists()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}
