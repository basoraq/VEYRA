# CHANGELOG — VEYRA

Tüm önemli sürüm değişiklikleri ve yol haritası bu dosyada takip edilir.

## [V1.0.0] — İlk Kararlı Sürüm
### Eklenenler
- **VEYRA Marka & Sinematik Arayüz:** Koyu obsidian tema (`#100E16`), projektör ışığı açılış animasyonu ve adaptive başlatıcı ikonu.
- **Firebase Auth & Cloud Firestore:** Google ile güvenli giriş, oturumu hatırlama ve UID tabanlı veri izolasyonu.
- **Kişisel Zevk Testi:** Film/dizi türleri, ters köşe, gerçekçilik, tempo, oyuncu/yönetmen, yaş sınırı ve platform tercihleri.
- **Akıllı Öneri Motoru:** Tek tuşla öneri, çoklu seçki, uyum yüzdesi ve reddetme nedeni geri bildirimi.
- **İçerik Detay & Dizi Takibi:** Fragman bağlantısı, resmî platform/indirme yönlendirmeleri, 1–10 puan, favori/beğeni ve sezon/bölüm bazlı işaretleme.
- **4 Yöntemle Geçmiş Aktarımı:** Manuel arama, Gemini görsel/afiş tanıma, metin analizi ve CSV/JSON/TXT dışa aktarım içe aktarma.
- **VEYRA AI (Gemini):** Detay sayfasında 5 özel analiz komutu + onay gerektiren çok turlu sohbet asistanı.
- **İstatistikler, Bildirimler & GitHub Releases:** Kişisel grafikler, `POST_NOTIFICATIONS` akıllı bildirimleri ve GitHub sürüm kontrolü.

## [V1.0.1] — Modüler Katalog & Platform Altyapısı
- **TMDB Bağımlılığı Kaldırıldı:** `TMDB_API_KEY` zorunluluğu kaldırıldı; `MediaCatalogProvider` ve `PlatformLinkProvider` arayüzleri ile gelecekteki katalog sağlayıcıları için tak-çıkar mimari kuruldu.
- **Yerel Örnek Test Kataloğu:** `TEST VERİSİ` etiketiyle açıkça işaretlenmiş film, dizi, sezon/bölüm ve yerel poster varlıkları eklendi.
- **Doğrulanmış Platform Seçim Ekranı:** `PlatformSelectionScreen` eklendi ve yalnızca `isVerified = true` olan platform bağlantılarının gösterilmesi kuralı getirildi.

## [V1.1.0] — Planlanan / Hazır Modüller
- Gelişmiş kişisel istatistik grafikleri ve zevk değişimi analizi.
- Genişletilmiş keşif filtreleri (tür + format kombinasyonları).
- Günlük öneri ve yeni sezon akıllı bildirim özeti.

## [V1.2.0] — Yol Haritası
- Yeni keşif algoritması ve daha hızlı çoklu kaynak önbellekli öneri motoru.
- Geliştirilmiş sezon takvimi ve platform filtresi ağırlıklandırması.

## [V2.0.0] — Yol Haritası
- Yapay zekâ destekli kişisel film asistanı geliştirmeleri (derin ruh hali eşleştirme ve gelişmiş konuşma hafızası).
