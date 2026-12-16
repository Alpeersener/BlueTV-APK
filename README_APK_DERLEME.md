# BlueTV Android TV - Kurulum ve APK Derleme Rehberi (v2.4 - Sunucu Sırasına Göre Listeleme)

Bu paket; IPTV (Xtream Codes ve M3U) yüklendiğinde kategori ve kanalları **hiçbir alfabetik sıralama yapmadan doğrudan sunucunun gönderdiği orijinal sıraya göre** listeleyen `IptvRepository` modülünü, Dizi & Film direkt sağ/sol sarma oynatıcısını (`VodPlayerActivity`), TiviMate referanslı 2 sütunlu Ayarlar ekranını ve 4K HEVC siyah ekran korumasını içerir.

## Yeni Eklenen Sunucu Sırası (Server Order) Özellikleri
- **Birebir Sunucu Sırası (`IptvRepository`):** Xtream Codes API (`get_live_categories`, `get_live_streams`) ve M3U (`#EXTINF`) dosyaları ayrıştırılırken sunucunun gönderdiği JSON dizi / satır sırası (`serverIndex`) birebir korunur; alfabetik sıralama uygulanmaz.
- **Kategori Hafızası Uyumu (`CategoryPrefsManager`):** Kullanıcı kumanda ile bir kategorinin yerini manuel olarak değiştirmediği sürece tüm kategoriler sunucudan geldiği sırayla listelenir; yeni eklenen sunucu kategorileri de sunucudaki konumuna göre yerleştirilir.
- **Ayarlar Kontrolü (`SettingsActivity`):** **Ayarlar > Oynatma Listeleri > Kanal ve Kategori Sıralaması** seçeneği varsayılan olarak **Sunucu Sırası (Orijinal)** ayarlıdır.

## APK Çıktısı Alma Adımları (Android Studio)
1. Mevcut Android Studio projenizi açın (veya yeni bir **Empty Views Activity** projesi oluşturup paket adını `com.bluetv.iptv` yapın).
2. Bu ZIP içerisindeki `app/` klasörünü projenizin kök dizinindeki `app/` klasörünün üzerine kopyalayın.
3. Üst menüden **Build > Build Bundle(s) / APK(s) > Build APK(s)** seçeneğine tıklayın.
4. Derleme tamamlandığında sağ altta çıkan **locate** bağlantısına tıklayarak `.apk` dosyanızı Android TV cihazınıza kurabilirsiniz.
