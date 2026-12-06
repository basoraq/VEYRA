# VEYRA — YOUR PERSONAL ENTERTAINMENT INTELLIGENCE

**VEYRA**, kullanıcının izleme geçmişini öğrenen, sinema zevkini analiz eden, doğrulanmış izleme platformlarını bulan ve **Gemini (Firebase AI Logic)** destekli kişisel öneriler sunan modern Android film ve dizi keşif platformudur.

---

## Temel Özellikler

- **Sinematik Koyu Tasarım:** Obsidian `#100E16` arka plan, `#1D1925` kart yüzeyi, `#A77BFF` vurgu ve açılış ışık demeti animasyonu.
- **Google Hesabı & UID İzolasyonu:** Jetpack Credential Manager ile Google Sign-In ve her kullanıcının verisinin kendi `uid` alanı altında Cloud Firestore'da güvenle saklanması.
- **İlk Kullanım Tercih Testi:** 9 boyutlu zevk testi (film/dizi türleri, ters köşe, gerçekçilik, tempo, oyuncular, yönetmenler, yaş sınırı ve platform seçimi).
- **5 Ana Sekme & Akıllı Öneri Motoru:**
  - *Ana Sayfa:* Günün önerisi, sana özel öneriler, izlemeye devam et, son izlenenler, yeni keşifler, tek tuşla & çoklu akıllı öneri + reddetme nedeni öğrenmesi.
  - *Keşfet:* Film ve dizileri ayrı kategorilerde sunan arama, tür filtreleme ve yerel test kataloğu + anahtarsız açık katalog (`TVMaze` & `Apple iTunes`) desteği.
  - *Kütüphanem:* İzlediklerim, İzleme Listem, Favorilerim, Yarım Bıraktıklarım, Puanladıklarım + dizi sezon/bölüm ilerleme çubuğu ve tek dokunuşla `+1 Bölüm`.
  - *VEYRA AI:* Çok turlu akan Gemini sohbeti, aktif katalog bağlamıyla çalışan öneriler, izleme listesine/geçmişine eklemeden önce onay kartı (`Onayla` / `İptal`) ve içerik detayında 5 özel analiz komutu.
  - *Profil & İstatistikler:* İzlenen film/dizi/bölüm sayıları, aylık Canvas grafik özeti, tür dağılımı, akıllı bildirim ayarları, **İzleme Platformları** yöneticisi ve GitHub Releases güncelleme denetleyicisi.
- **4 Yöntemle İzleme Geçmişi Aktarımı:** Manuel arama, görsel/afiş tanıma (Android Photo Picker + Gemini multimodal), metin ayıklama ve CSV/JSON/TXT dosya içe aktarma (tekrar algılama ve kullanıcı onaylı kayıt).
- **Doğrulanmış Platform Altyapısı:** Yalnızca `isVerified = true` olan yetkili/doğrulanmış platform bağlantıları gösterilir; doğrulanmamış bağlantılar gizlenir.

---

## Kurulum ve Yapılandırma

1. **Firebase:** Proje `Firebase Auth` (Google Sign-In), `Cloud Firestore`, `Firebase App Check` ve `Firebase AI Logic` ile yapılandırılmıştır (`app/google-services.json`).
2. **Modüler Katalog Mimarisi (TMDB Anahtarı Gerektirmez):**
   - `TMDB_API_KEY` zorunlu değildir; TMDB entegrasyonu `DeferredTmdbCatalogProvider` arkasında geçici olarak devre dışı bırakılmıştır.
   - Uygulama `LocalSampleCatalogProvider` (açıkça **"TEST VERİSİ"** etiketiyle işaretlenmiş örnek film/dizi kataloğu) ve `KeylessLiveCatalogProvider` (`TVMaze` + `Apple iTunes`) üzerinden sorunsuz çalışır.
   - İleride yeni bir katalog veya bölgesel platform sağlayıcısı `MediaCatalogProvider` / `PlatformLinkProvider` arayüzü uygulanarak doğrudan eklenebilir.
3. **GitHub Releases Güncelleme Denetleyicisi:**
   - Uygulama içinden **Profil → Uygulama Sürümü & GitHub → Depo** bölümünden kendi `owner/repo` bilginizi tanımlayabilirsiniz.
   - `v*` etiketi pushlandığında `.github/workflows/android-apk.yml` otomatik olarak imzalı Release APK derler, SHA-256 özetini hesaplar ve GitHub Release olarak yayınlar.

---

## Sürüm Yol Haritası

- **V1.0.0:** Temel keşif, kütüphane, sezon/bölüm takibi, 4 yöntemle geçmiş aktarımı ve VEYRA AI.
- **V1.1.0:** Kişisel istatistikler, gelişmiş filtreler ve akıllı bildirimler.
- **V1.2.0:** Yeni keşif algoritması ve daha hızlı öneri motoru.
- **V2.0.0:** Yapay zekâ destekli kişisel film asistanı geliştirmeleri.
