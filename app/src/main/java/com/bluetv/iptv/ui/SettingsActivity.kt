package com.bluetv.iptv.ui

import android.app.AlertDialog
import android.content.Intent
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
import com.bluetv.iptv.data.CategoryPrefsManager
import com.bluetv.iptv.data.PlaylistPrefsManager
import com.bluetv.iptv.data.SettingsPrefsManager

class SettingsActivity : AppCompatActivity() {

    private lateinit var settingsPrefs: SettingsPrefsManager
    private lateinit var categoryPrefs: CategoryPrefsManager
    private lateinit var playlistPrefs: PlaylistPrefsManager
    private lateinit var rvSettingsCategories: RecyclerView
    private lateinit var rvSettingsItems: RecyclerView
    private lateinit var tvSelectedSectionTitle: TextView

    enum class SettingsSection(val title: String, val subtitle: String) {
        PLAYLISTS("Oynatma Listeleri", "Xtream Codes, M3U URL ve sunucu sırası"),
        PLAYBACK("Oynatma", "Dizi/Film sarma süresi, 4K HEVC çözücü ve tampon"),
        GENERAL("Genel", "Uygulama başlangıcı ve kumanda davranışı"),
        EPG("TV Rehberi (EPG)", "Yayın akışı güncelleme ve önbellek süresi"),
        APPEARANCE("Görünüm", "Önizleme penceresi, saat formatı ve yazı boyutu"),
        PARENTAL("Ebeveyn Kontrolü", "PIN kilidi ve kısıtlı kategori gizleme")
    }

    data class SettingOptionItem(
        val title: String,
        val summary: String,
        val valueLabel: String,
        val onClick: () -> Unit
    )

    private var currentSection = SettingsSection.PLAYLISTS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        settingsPrefs = SettingsPrefsManager(this)
        categoryPrefs = CategoryPrefsManager(this)
        playlistPrefs = PlaylistPrefsManager(this)

        rvSettingsCategories = findViewById(R.id.rvSettingsCategories)
        rvSettingsItems = findViewById(R.id.rvSettingsItems)
        tvSelectedSectionTitle = findViewById(R.id.tvSelectedSectionTitle)

        setupLeftCategories()
        renderSectionItems(SettingsSection.PLAYLISTS)
    }

    override fun onResume() {
        super.onResume()
        renderSectionItems(currentSection)
    }

    private fun setupLeftCategories() {
        val sections = SettingsSection.values().toList()
        rvSettingsCategories.layoutManager = LinearLayoutManager(this)
        rvSettingsCategories.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val container = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 6, 0, 6) }
                    setPadding(24, 20, 24, 20)
                    setBackgroundResource(R.drawable.bg_tv_focus_selector)
                    applyTvFocusAnimation(1.03f)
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
                container.addView(tvTitle)
                container.addView(tvSub)
                return object : RecyclerView.ViewHolder(container) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val section = sections[position]
                holder.itemView.findViewById<TextView>(android.R.id.text1).text = section.title
                holder.itemView.findViewById<TextView>(android.R.id.text2).text = section.subtitle

                holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                    v.animate().scaleX(if (hasFocus) 1.03f else 1.0f)
                        .scaleY(if (hasFocus) 1.03f else 1.0f).setDuration(130).start()
                    if (hasFocus && currentSection != section) {
                        currentSection = section
                        renderSectionItems(section)
                    }
                }
                holder.itemView.setOnClickListener {
                    currentSection = section
                    renderSectionItems(section)
                }
            }

            override fun getItemCount(): Int = sections.size
        }
    }

    private fun renderSectionItems(section: SettingsSection) {
        tvSelectedSectionTitle.text = section.title
        val activePlaylist = playlistPrefs.getActivePlaylist()
        val totalPlaylists = playlistPrefs.getAllPlaylists().size

        val items = when (section) {
            SettingsSection.PLAYLISTS -> listOf(
                SettingOptionItem(
                    title = "Oynatma Listelerini Yönet (Xtream / M3U)",
                    summary = if (activePlaylist != null) {
                        "Aktif Liste: ${activePlaylist.name} (Toplam $totalPlaylists kayıtlı liste)"
                    } else {
                        "Henüz sunucu eklenmedi. Xtream Codes veya M3U URL eklemek için tıklayın"
                    },
                    valueLabel = "Yönet ➔"
                ) {
                    startActivity(Intent(this, PlaylistsActivity::class.java))
                },
                SettingOptionItem(
                    title = "Kanal ve Kategori Sıralaması",
                    summary = "IPTV yüklendiğinde sunucunun verdiği orijinal sırayı korur",
                    valueLabel = if (settingsPrefs.sortChannelsAlphabetically) "Alfabetik (A-Z)" else "Sunucu Sırası (Orijinal)"
                ) {
                    settingsPrefs.sortChannelsAlphabetically = !settingsPrefs.sortChannelsAlphabetically
                    renderSectionItems(section)
                },
                SettingOptionItem(
                    title = "Özel Kategori Düzenini Sunucu Sırasına Sıfırla",
                    summary = "Elle taşınan veya gizlenen kategorileri sunucunun gönderdiği sıraya döndürür",
                    valueLabel = "Sıfırla"
                ) {
                    categoryPrefs.resetAllCategories()
                    Toast.makeText(this, "Kategoriler sunucunun orijinal sırasına döndürüldü", Toast.LENGTH_SHORT).show()
                }
            )

            SettingsSection.PLAYBACK -> listOf(
                SettingOptionItem(
                    title = "Dizi / Film İleri-Geri Sarma Adımı",
                    summary = "Kumandadan Sağ/Sol ok tuşuna tek basışta atlanacak saniye süresi",
                    valueLabel = "${settingsPrefs.vodSeekStepSeconds} sn"
                ) {
                    val steps = intArrayOf(10, 15, 30, 60)
                    val labels = arrayOf("10 saniye", "15 saniye", "30 saniye", "60 saniye")
                    AlertDialog.Builder(this)
                        .setTitle("Dizi/Film Sarma Süresi Seçin")
                        .setItems(labels) { _, which ->
                            settingsPrefs.vodSeekStepSeconds = steps[which]
                            renderSectionItems(section)
                        }.show()
                },
                SettingOptionItem(
                    title = "Varsayılan Video Çözücü (Decoder)",
                    summary = "4K HEVC yayınlarda siyah ekran alıyorsanız Yazılım (SW) seçin",
                    valueLabel = if (settingsPrefs.defaultHardwareDecoder) "Donanım (HW)" else "Yazılım (SW)"
                ) {
                    settingsPrefs.defaultHardwareDecoder = !settingsPrefs.defaultHardwareDecoder
                    renderSectionItems(section)
                },
                SettingOptionItem(
                    title = "Tampon Boyutu (Buffer Size)",
                    summary = "Yüksek bitrate 4K yayınlarda donmayı önlemek için ağ önbelleği",
                    valueLabel = "${settingsPrefs.networkCachingMs} ms"
                ) {
                    val options = arrayOf("1500 ms (Küçük)", "3500 ms (Normal - 4K Önerilen)", "5000 ms (Büyük)", "8000 ms (Çok Büyük)")
                    val values = intArrayOf(1500, 3500, 5000, 8000)
                    AlertDialog.Builder(this)
                        .setTitle("Tampon Boyutu Seçin")
                        .setItems(options) { _, which ->
                            settingsPrefs.networkCachingMs = values[which]
                            renderSectionItems(section)
                        }.show()
                },
                SettingOptionItem(
                    title = "Otomatik Kare Hızı (AFR)",
                    summary = "TV yenileme hızını (24/50/60Hz) yayın FPS değerine eşitler",
                    valueLabel = if (settingsPrefs.autoFrameRate) "Açık" else "Kapalı"
                ) {
                    settingsPrefs.autoFrameRate = !settingsPrefs.autoFrameRate
                    renderSectionItems(section)
                },
                SettingOptionItem(
                    title = "Ses Geçişi (Audio Passthrough)",
                    summary = "Dolby Digital / DTS ses akışını doğrudan AVR/Soundbar'a iletir",
                    valueLabel = if (settingsPrefs.audioPassthrough) "Açık" else "Kapalı"
                ) {
                    settingsPrefs.audioPassthrough = !settingsPrefs.audioPassthrough
                    renderSectionItems(section)
                }
            )

            SettingsSection.GENERAL -> listOf(
                SettingOptionItem(
                    title = "Açılışta son kanalı başlat",
                    summary = "Uygulama açıldığında en son izlenen yayını otomatik oynatır",
                    valueLabel = if (settingsPrefs.autoStartLastChannel) "Açık" else "Kapalı"
                ) {
                    settingsPrefs.autoStartLastChannel = !settingsPrefs.autoStartLastChannel
                    renderSectionItems(section)
                },
                SettingOptionItem(
                    title = "Çıkış için geri tuşunu onayla",
                    summary = "Yanlışlıkla uygulamadan çıkmayı önlemek için onay ister",
                    valueLabel = if (settingsPrefs.confirmExitOnBack) "Açık" else "Kapalı"
                ) {
                    settingsPrefs.confirmExitOnBack = !settingsPrefs.confirmExitOnBack
                    renderSectionItems(section)
                }
            )

            SettingsSection.EPG -> listOf(
                SettingOptionItem(
                    title = "EPG Güncelleme Aralığı",
                    summary = "TV rehberi verilerinin otomatik yenilenme sıklığı",
                    valueLabel = "Her ${settingsPrefs.epgUpdateIntervalHours} saatte bir"
                ) {
                    val intervals = intArrayOf(6, 12, 24, 48)
                    val labels = arrayOf("6 saat", "12 saat", "24 saat", "48 saat")
                    AlertDialog.Builder(this)
                        .setTitle("EPG Güncelleme Aralığı")
                        .setItems(labels) { _, which ->
                            settingsPrefs.epgUpdateIntervalHours = intervals[which]
                            renderSectionItems(section)
                        }.show()
                },
                SettingOptionItem(
                    title = "Geçmiş EPG Gün Sayısı",
                    summary = "Catch-up / geri sarma için saklanacak geçmiş yayın akışı günü",
                    valueLabel = "${settingsPrefs.epgPastDaysToKeep} Gün"
                ) {
                    val days = intArrayOf(1, 3, 5, 7)
                    val labels = arrayOf("1 Gün", "3 Gün", "5 Gün", "7 Gün")
                    AlertDialog.Builder(this)
                        .setTitle("Geçmiş EPG Gün Sayısı")
                        .setItems(labels) { _, which ->
                            settingsPrefs.epgPastDaysToKeep = days[which]
                            renderSectionItems(section)
                        }.show()
                }
            )

            SettingsSection.APPEARANCE -> listOf(
                SettingOptionItem(
                    title = "Kanal Listesinde Önizleme Penceresi",
                    summary = "Kanal listesi açıkken sağ üstte canlı küçük ekran gösterir",
                    valueLabel = if (settingsPrefs.showChannelPreview) "Açık" else "Kapalı"
                ) {
                    settingsPrefs.showChannelPreview = !settingsPrefs.showChannelPreview
                    renderSectionItems(section)
                },
                SettingOptionItem(
                    title = "Saat Formatı",
                    summary = "EPG ve bilgi çubuğundaki saat gösterim biçimi",
                    valueLabel = if (settingsPrefs.use24HourFormat) "24 Saat" else "12 Saat (AM/PM)"
                ) {
                    settingsPrefs.use24HourFormat = !settingsPrefs.use24HourFormat
                    renderSectionItems(section)
                },
                SettingOptionItem(
                    title = "Yazı Boyutu Ölçeği",
                    summary = "Uzaktan okunabilirlik için kanal ve EPG metin boyutu",
                    valueLabel = "%${settingsPrefs.fontScalePercent}"
                ) {
                    val scales = intArrayOf(90, 100, 115, 130)
                    val labels = arrayOf("%90 (Küçük)", "%100 (Normal)", "%115 (Büyük)", "%130 (Çok Büyük)")
                    AlertDialog.Builder(this)
                        .setTitle("Yazı Boyutu Ölçeği")
                        .setItems(labels) { _, which ->
                            settingsPrefs.fontScalePercent = scales[which]
                            renderSectionItems(section)
                        }.show()
                }
            )

            SettingsSection.PARENTAL -> listOf(
                SettingOptionItem(
                    title = "Ebeveyn Kontrolü PIN Kodu",
                    summary = "Kilitli içeriklere erişim için 4 haneli güvenlik şifresi",
                    valueLabel = if (settingsPrefs.parentalPin.isEmpty()) "Ayarlanmadı" else "**** (Aktif)"
                ) {
                    showPinDialog(section)
                },
                SettingOptionItem(
                    title = "Yetişkin / Kısıtlı Kategorileri Gizle",
                    summary = "PIN girilmeden kısıtlı kategorilerin listede görünmesini engeller",
                    valueLabel = if (settingsPrefs.hideAdultCategories) "Açık" else "Kapalı"
                ) {
                    settingsPrefs.hideAdultCategories = !settingsPrefs.hideAdultCategories
                    renderSectionItems(section)
                }
            )
        }

        rvSettingsItems.layoutManager = LinearLayoutManager(this)
        rvSettingsItems.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val row = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 6, 0, 6) }
                    setPadding(24, 20, 24, 20)
                    setBackgroundResource(R.drawable.bg_tv_focus_selector)
                    applyTvFocusAnimation(1.02f)
                }

                val textCol = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                val tvTitle = TextView(parent.context).apply {
                    id = android.R.id.text1
                    textSize = 17f
                    setTextColor(Color.parseColor("#F8FAFC"))
                }
                val tvSummary = TextView(parent.context).apply {
                    id = android.R.id.text2
                    textSize = 13f
                    setTextColor(Color.parseColor("#94A3B8"))
                }
                textCol.addView(tvTitle)
                textCol.addView(tvSummary)

                val tvValue = TextView(parent.context).apply {
                    id = android.R.id.summary
                    textSize = 16f
                    setTextColor(Color.parseColor("#38BDF8"))
                    setPadding(16, 0, 0, 0)
                }

                row.addView(textCol)
                row.addView(tvValue)
                return object : RecyclerView.ViewHolder(row) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val item = items[position]
                holder.itemView.findViewById<TextView>(android.R.id.text1).text = item.title
                holder.itemView.findViewById<TextView>(android.R.id.text2).text = item.summary
                holder.itemView.findViewById<TextView>(android.R.id.summary).text = item.valueLabel
                holder.itemView.setOnClickListener { item.onClick() }
            }

            override fun getItemCount(): Int = items.size
        }
    }

    private fun showPinDialog(section: SettingsSection) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "4 Haneli PIN Girin"
        }
        AlertDialog.Builder(this)
            .setTitle("Ebeveyn Kontrolü PIN")
            .setView(input)
            .setPositiveButton("Kaydet") { _, _ ->
                val pin = input.text.toString().trim()
                if (pin.length == 4) {
                    settingsPrefs.parentalPin = pin
                    Toast.makeText(this, "PIN kaydedildi", Toast.LENGTH_SHORT).show()
                    renderSectionItems(section)
                } else {
                    Toast.makeText(this, "Lütfen 4 haneli bir sayı girin", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}
