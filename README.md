# auzef-basucu
# AUZEF Tarih Asistanı (`auzef-basucu`)

İstanbul Üniversitesi **AUZEF Tarih Bölümü** öğrencileri için geliştirilmiş; soru bankası çözümü, akıllı tekrar, çevrimdışı destekli sesli dersler, günlük bildirimler ve detaylı başarı istatistiklerini tek çatı altında toplayan modern bir Android (Kotlin & Jetpack Compose) uygulamasıdır.

---

## Özellikler

### Soru Bankası ve Akıllı Çalışma
- **Kategori Bazlı Testler:** Vize, Final, Deneme, Yanlışlarım ve Yıldızlı Sorularım havuzları.
- **Paket ve JSON Yönetimi:** Dışarıdan `.json` formatında toplu soru paketi içe aktarma, silme ve manuel soru ekleme/düzenleme.
- **Soru Arama & Sınav Modu:** Havuz içinde kelime bazlı arama, soru sayısı limiti seçimi ve süreli sınav modu (soru başına 90 sn).
- **Kaldığın Yerden Devam Et:** Yarım kalan test oturumlarını kaydetme ve kaldığın sorudan devam etme.
- **Günlük Hedef & Hatırlatıcılar:** Günlük çözülen soru hedefi takibi ve sabah / öğle / akşam ayarlanabilir mini test bildirimleri.
- **Sınav Geri Sayımı:** Ana ekranda yaklaşan AUZEF sınavına kalan gün sayacı.

### Sesli Dersler (Media3 / ExoPlayer)
- **40 Sesli Ders Kaydı:** GitHub Releases (`ses-v1`) üzerinden barındırılan, ders bazlı gruplanmış 6 ana ders / 40 MP3 kaydı.
- **Arka Plan Oynatma (`MediaSessionService`):** Uygulamadan çıkıldığında veya ekran kilitlendiğinde kesintisiz oynatma ve bildirim/kilit ekranı kontrolleri.
- **Kaldığın Yerden Devam Et:** Her ders kaydı için son kalınan saniye otomatik olarak hafızada tutulur.
- **Çevrimdışı Dinleme:** Her kaydı cihazın dahili belleğine indirerek internet olmadan dinleme ve istenildiğinde silme.
- **Gelişmiş Oynatıcı Kontrolleri:** 15 saniye geri/ileri sarma, `1.0x / 1.25x / 1.5x / 2.0x` oynatma hızı ayarı.
- **Uyku Zamanlayıcısı (Sleep Timer):** `15 / 30 / 45 / 60 dk` sonunda otomatik duraklatma.
- **Otomatik Sıradaki Derse Geçiş:** Bir kayıt bittiğinde aynı dersin bir sonraki haftası otomatik başlar.
- **Tamamlandı İşareti (✓) & İlerleme:** Kaydın %95'i dinlendiğinde otomatik tamamlandı işareti ve ders bazlı ilerleme çubuğu.

### Profil, İstatistik ve Kişiselleştirme
- **Splash Screen (Açılış Ekranı):** Animasyonlu logo ve kullanıcıya özel *"Hoş geldin, [İsim]"* karşılama ekranı.
- **Kullanıcı Profili & Üst Bar Avatarı:** İsim düzenleme, galeriden profil fotoğrafı seçme ve seçilen fotoğrafın üst barda yuvarlak avatar olarak anlık görüntülenmesi.
- **Ders Bazlı Başarı Oranları:** Çözülen test geçmişine göre renkli başarı çubukları, toplam doğru/yanlış sayıları ve sesli ders tamamlama özeti (`X / 40`).
- **Tema ve Görünüm:** Açık / Koyu / Sistem tema modu, 3 farklı renk paleti (**Bordo**, **Turkuaz**, **Zeytin**), yazı boyutu ölçeği, ses ve titreşim (haptic) ayarları.
- **Yedekleme ve Geri Yükleme:** Tüm ayarları, geçmişi ve yıldızlı soruları `.json` olarak dışa/içe aktarma.

---

## Kullanılan Teknolojiler

- **Dil:** Kotlin
- **Arayüz:** Jetpack Compose & Material 3 (`material-icons-extended`)
- **Yerel Veritabanı:** Room Database (KSP)
- **Medya Oynatma:** AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-ui`)
- **Asenkron İşlemler:** Kotlin Coroutines & Flow
- **CI/CD:** GitHub Actions (Otomatik `assembleDebug` APK derlemesi)

---

## Proje Yapısı

```text
app/src/main/java/com/auzef/basucu/
├── alarm/
│   └── AlarmHelper.kt           # Günlük bildirim zamanlayıcısı
├── audio/
│   └── SesliDersService.kt      # MediaSessionService (arka plan ses servisi)
├── data/                        # Room DB, Entity, DAO ve yardımcı sınıflar
├── ui/
│   ├── HomeScreen.kt            # Ana ekran, arama ve sınav sayacı
│   ├── QuizScreen.kt            # Test çözme ve sonuç ekranları
│   ├── JsonManagerScreen.kt     # JSON içe aktarma ve manuel soru yönetimi
│   ├── StatsScreen.kt           # Test geçmişi ve istatistikler
│   ├── SettingsScreen.kt        # Tema, bildirim ve yedekleme ayarları
│   ├── SesliDerslerScreen.kt    # Sesli dersler listesi ve mini oynatıcı
│   ├── ProfileScreen.kt         # Profil, fotoğraf ve ders başarı oranları
│   └── SplashScreen.kt          # Açılış ekranı
└── MainActivity.kt              # Ana aktivite, tema ve navigasyon yönetimi
