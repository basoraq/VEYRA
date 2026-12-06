package com.example.data.repository

import com.example.data.model.CastMember
import com.example.data.model.EpisodeInfo
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SeasonInfo
import com.example.data.model.WatchProviderInfo

/**
 * Pluggable catalog provider contract.
 * Allows seamless swapping/adding of future external APIs (TMDB, OMDb, JustWatch, etc.)
 * without changing UI or ViewModel layers.
 */
interface MediaCatalogProvider {
    val providerId: String
    val displayName: String
    val isEnabled: Boolean
    val isSampleData: Boolean

    suspend fun getTrending(): List<MediaItem>
    suspend fun getNewReleases(): List<MediaItem>
    suspend fun discoverByGenres(genres: List<String>, mediaType: MediaType? = null): List<MediaItem>
    suspend fun search(query: String, mediaType: MediaType? = null): List<MediaItem>
    suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail?
}

/**
 * Pluggable verified streaming/download link provider.
 * Strictly returns ONLY verified and authorized links; unverified links must never be returned.
 */
interface PlatformLinkProvider {
    val providerName: String
    suspend fun getVerifiedLinks(item: MediaItem): List<WatchProviderInfo>
}

/**
 * Local sample catalog provider for offline/TMDB-free development and UI testing.
 */
class LocalSampleCatalogProvider : MediaCatalogProvider {
    override val providerId: String = "sample_local"
    override val displayName: String = "VEYRA Örnek Test Kataloğu"
    override val isEnabled: Boolean = true
    override val isSampleData: Boolean = true

    override suspend fun getTrending(): List<MediaItem> =
        LocalSampleCatalog.allItems

    override suspend fun getNewReleases(): List<MediaItem> =
        LocalSampleCatalog.allItems.sortedByDescending { it.releaseYear }

    override suspend fun discoverByGenres(genres: List<String>, mediaType: MediaType?): List<MediaItem> {
        val lowered = genres.map { it.lowercase() }
        return LocalSampleCatalog.allItems.filter { item ->
            val typeOk = mediaType == null || item.mediaType == mediaType
            val genreOk = lowered.isEmpty() || item.genres.any { g ->
                lowered.any { lg -> g.lowercase().contains(lg) || lg.contains(g.lowercase()) }
            }
            typeOk && genreOk
        }.ifEmpty {
            LocalSampleCatalog.allItems.filter { mediaType == null || it.mediaType == mediaType }
        }
    }

    override suspend fun search(query: String, mediaType: MediaType?): List<MediaItem> {
        val q = query.trim().lowercase()
        return LocalSampleCatalog.searchDetails(q, mediaType)
    }

    override suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail? {
        return LocalSampleCatalog.findDetail(mediaId, mediaType)
    }
}

/**
 * Deferred TMDB provider stub.
 * Disabled by default because TMDB API registration is postponed.
 * When a TMDB key/proxy is enabled in the future, implement NetworkModule.tmdbApi calls here.
 */
class DeferredTmdbCatalogProvider : MediaCatalogProvider {
    override val providerId: String = "tmdb_deferred"
    override val displayName: String = "TMDB (Şu An Devre Dışı)"
    override val isEnabled: Boolean = false
    override val isSampleData: Boolean = false

    override suspend fun getTrending(): List<MediaItem> = emptyList()
    override suspend fun getNewReleases(): List<MediaItem> = emptyList()
    override suspend fun discoverByGenres(genres: List<String>, mediaType: MediaType?): List<MediaItem> = emptyList()
    override suspend fun search(query: String, mediaType: MediaType?): List<MediaItem> = emptyList()
    override suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail? = null
}

/**
 * Rich, clearly marked local test catalog with movies, series, cast, directors,
 * seasons, episodes, and local drawable posters (`local_poster://...`).
 * Does NOT fabricate real-world IMDb/TMDB scores or unverified streaming links.
 */
object LocalSampleCatalog {
    const val POSTER_SCIFI = "local_poster://poster_sample_scifi"
    const val POSTER_MYSTERY = "local_poster://poster_sample_mystery"
    const val POSTER_DRAMA = "local_poster://poster_sample_drama"
    const val POSTER_FANTASY = "local_poster://poster_sample_fantasy"

    private data class SampleRecord(
        val detail: MediaDetail
    )

    private val records: List<SampleRecord> = listOf(
        // --- SAMPLE MOVIES ---
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_mov_kuantum_ufku",
                    mediaType = MediaType.MOVIE,
                    title = "Kuantum Ufku",
                    originalTitle = "Quantum Horizon (Örnek)",
                    overview = "Derin uzayda kaybolan ilk gözlem istasyonundan gelen şifreli sinyali inceleyen astrofizikçi Elif Kaya, zamanın tek yönde akmadığı bir anomaliyle karşılaşır. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_SCIFI,
                    backdropUrl = POSTER_SCIFI,
                    releaseYear = 2025,
                    voteAverage = 8.4,
                    genres = listOf("Bilim Kurgu", "Gizem", "Gerilim"),
                    runtimeMinutes = 138,
                    ageRating = "13+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Kaan Arslan (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Selin Demir", "Dr. Elif Kaya"),
                    CastMember("Mert Yılmaz", "Komutan Tamer"),
                    CastMember("Deniz Aksoy", "Sistem Mimarı")
                ),
                trailerUrl = null,
                watchProviders = emptyList() // Doğrulanmamış link gösterilmez
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_mov_yagmur_golge",
                    mediaType = MediaType.MOVIE,
                    title = "Yağmur Altında Gölge",
                    originalTitle = "Shadow in the Rain (Örnek)",
                    overview = "Eski bir arşiv dedektifi, sisli liman kentinde yıllar önce kapatılmış bir kayıp dosyasının her gece aynı saatte yeniden yazıldığını keşfeder. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_MYSTERY,
                    backdropUrl = POSTER_MYSTERY,
                    releaseYear = 2024,
                    voteAverage = 8.1,
                    genres = listOf("Suç", "Gizem", "Gerilim"),
                    runtimeMinutes = 124,
                    ageRating = "16+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Ece Karahan (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Kerem Soylu", "Müfettiş Yaman"),
                    CastMember("Aslı Çelik", "Arşivci Defne"),
                    CastMember("Orhan Tekin", "Savcı")
                ),
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_mov_kuzey_kayaligi",
                    mediaType = MediaType.MOVIE,
                    title = "Kuzey Kayalığı",
                    originalTitle = "Northern Cliff (Örnek)",
                    overview = "Yıllar sonra doğduğu kıyı kasabasına dönen bir besteci, yarım bıraktığı senfoniyi tamamlamaya çalışırken ailesinin sakladığı mektuplarla yüzleşir. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_DRAMA,
                    backdropUrl = POSTER_DRAMA,
                    releaseYear = 2025,
                    voteAverage = 7.9,
                    genres = listOf("Dram", "Romantik"),
                    runtimeMinutes = 116,
                    ageRating = "13+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Caner Işık (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Nehir Kaya", "Piyanist Lara"),
                    CastMember("Emre Vural", "Denizci Tarık")
                ),
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_mov_yildiz_kapisi",
                    mediaType = MediaType.MOVIE,
                    title = "Yıldız Haritası: Sıfır Noktası",
                    originalTitle = "Star Map: Zero (Örnek)",
                    overview = "Güneş sisteminin dış sınırında bulunan antik bir geçidi aktive etmeye çalışan keşif ekibi, geri dönüşü olmayan bir aksiyon ve hayatta kalma mücadelesine girer. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_SCIFI,
                    backdropUrl = POSTER_SCIFI,
                    releaseYear = 2026,
                    voteAverage = 8.0,
                    genres = listOf("Aksiyon", "Bilim Kurgu", "Macera"),
                    runtimeMinutes = 131,
                    ageRating = "13+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Barış Tunç (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Umut Kara", "Kaptan Ares"),
                    CastMember("İrem Şahin", "Pilot Seda")
                ),
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_mov_son_perde",
                    mediaType = MediaType.MOVIE,
                    title = "Son Perde Kahkahası",
                    originalTitle = "Final Curtain Comedy (Örnek)",
                    overview = "Kapanmak üzere olan tarihi bir mahalle sinemasını kurtarmak için bir araya gelen birbirinden zıt dört arkadaşın sıcak ve tempolu komedisi. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_DRAMA,
                    backdropUrl = POSTER_DRAMA,
                    releaseYear = 2024,
                    voteAverage = 7.5,
                    genres = listOf("Komedi", "Dram"),
                    runtimeMinutes = 102,
                    ageRating = "Genel İzleyici",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Zeynep Özer (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Tolga Er", "Makinist Bora"),
                    CastMember("Melis Aydın", "Biletçi Ada")
                ),
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_mov_ayna_odasi",
                    mediaType = MediaType.MOVIE,
                    title = "Ayna Odası",
                    originalTitle = "Mirror Chamber (Örnek)",
                    overview = "Rüya kayıt cihazları geliştiren küçük bir laboratuvar ekibi, deneklerin aynı gizemli koridoru gördüğünü fark edince gerçeklik sınırları bulanıklaşır. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_MYSTERY,
                    backdropUrl = POSTER_MYSTERY,
                    releaseYear = 2025,
                    voteAverage = 8.3,
                    genres = listOf("Gerilim", "Korku", "Gizem"),
                    runtimeMinutes = 112,
                    ageRating = "18+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Sinan Yurt (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Derya Kılıç", "Nörolog Nil"),
                    CastMember("Alper Deniz", "Teknisyen Kuzey")
                ),
                watchProviders = emptyList()
            )
        ),

        // --- SAMPLE SERIES ---
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_tv_obsidyen_kale",
                    mediaType = MediaType.TV,
                    title = "Obsidyen Kale",
                    originalTitle = "Obsidian Citadel (Örnek)",
                    overview = "Yüzyıllardır gökyüzünde asılı duran kadim kalenin mühürleri çözülmeye başlayınca, üç farklı diyarın temsilcileri kırılgan bir ittifak kurmak zorunda kalır. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_FANTASY,
                    backdropUrl = POSTER_FANTASY,
                    releaseYear = 2025,
                    voteAverage = 8.7,
                    genres = listOf("Fantastik", "Aksiyon & Macera", "Dram"),
                    runtimeMinutes = 52,
                    ageRating = "16+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Defne Yalçın (Örnek Yaratıcı)"),
                cast = listOf(
                    CastMember("Arda Seçkin", "Kaelen"),
                    CastMember("Ceren Bozkurt", "Veyra Muhafızı Lyra"),
                    CastMember("Hakan Turan", "Başbüyücü Doran")
                ),
                seasons = listOf(
                    SeasonInfo(
                        seasonNumber = 1,
                        name = "Sezon 1",
                        episodeCount = 4,
                        airYear = 2025,
                        episodes = listOf(
                            EpisodeInfo(1, 1, "Gökteki Mühür", "Kaleden yükselen ilk mor ışık tüm krallıkları alarma geçirir.", 54, "2025-02-10"),
                            EpisodeInfo(1, 2, "Kül Köprüsü", "Elçiler yasaklı geçitten kaleye ulaşmaya çalışır.", 49, "2025-02-17"),
                            EpisodeInfo(1, 3, "Unutulmuş Rünler", "Arşiv odasında kalenin gerçek amacı ortaya çıkar.", 52, "2025-02-24"),
                            EpisodeInfo(1, 4, "Tutulma Gecesi", "Sezon finalinde ittifaklar büyük bir sınavdan geçer.", 58, "2025-03-03")
                        )
                    ),
                    SeasonInfo(
                        seasonNumber = 2,
                        name = "Sezon 2",
                        episodeCount = 3,
                        airYear = 2026,
                        episodes = listOf(
                            EpisodeInfo(2, 1, "İkinci Yükseliş", "Kalenin yeni koruyucusu kadim sırrı devralır.", 51, "2026-01-12"),
                            EpisodeInfo(2, 2, "Kuzey Fırtınası", "Düşman donanması bulut sınırına yaklaşır.", 50, "2026-01-19"),
                            EpisodeInfo(2, 3, "Yıldız Tahtı", "Son savaşın fitili ateşlenir.", 56, "2026-01-26")
                        )
                    )
                ),
                totalSeasons = 2,
                totalEpisodes = 7,
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_tv_sessiz_frekans",
                    mediaType = MediaType.TV,
                    title = "Sessiz Frekans",
                    originalTitle = "Silent Frequency (Örnek)",
                    overview = "Bir radyo astronomu yalnızca gece yarısından sonra yakalanabilen bir frekans tespit eder; yayınlanan koordinatlar ise ertesi gün gerçekleşecek olaylara işaret etmektedir. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_MYSTERY,
                    backdropUrl = POSTER_MYSTERY,
                    releaseYear = 2024,
                    voteAverage = 8.5,
                    genres = listOf("Gizem", "Bilim Kurgu", "Gerilim"),
                    runtimeMinutes = 46,
                    ageRating = "16+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Onur Akın (Örnek Yaratıcı)"),
                cast = listOf(
                    CastMember("Burak Özkan", "Deniz"),
                    CastMember("Gözde Erdem", "Polis Şefi Suna")
                ),
                seasons = listOf(
                    SeasonInfo(
                        seasonNumber = 1,
                        name = "Sezon 1",
                        episodeCount = 4,
                        airYear = 2024,
                        episodes = listOf(
                            EpisodeInfo(1, 1, "03:14 Yayını", "İlk sinyal istasyondaki tüm cihazları kilitler.", 45, "2024-10-04"),
                            EpisodeInfo(1, 2, "Kör Nokta", "Koordinatların merkezinde terk edilmiş bir metro durağı bulunur.", 46, "2024-10-11"),
                            EpisodeInfo(1, 3, "Yankı", "Sinyalin gelecekten değil paralel bir hattan geldiği anlaşılır.", 48, "2024-10-18"),
                            EpisodeInfo(1, 4, "Açık Hat", "Frekans kaynağı ile ilk doğrudan temas kurulur.", 52, "2024-10-25")
                        )
                    )
                ),
                totalSeasons = 1,
                totalEpisodes = 4,
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_tv_arsiv_dokuz",
                    mediaType = MediaType.TV,
                    title = "Arşiv 9",
                    originalTitle = "Archive 9 (Örnek)",
                    overview = "Gizli bir devlet arşivinde çalışan analistler, her biri farklı bir suça ışık tutan eski kasetleri çözerken kendi geçmişlerinin de kayıt altında olduğunu fark eder. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_MYSTERY,
                    backdropUrl = POSTER_MYSTERY,
                    releaseYear = 2025,
                    voteAverage = 8.2,
                    genres = listOf("Suç", "Gizem", "Dram"),
                    runtimeMinutes = 48,
                    ageRating = "16+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Yusuf Eren (Örnek Yaratıcı)"),
                cast = listOf(
                    CastMember("Pelin Kaya", "Analist Mira"),
                    CastMember("Serkan Tuncay", "Direktör Haluk")
                ),
                seasons = listOf(
                    SeasonInfo(
                        seasonNumber = 1,
                        name = "Sezon 1",
                        episodeCount = 3,
                        airYear = 2025,
                        episodes = listOf(
                            EpisodeInfo(1, 1, "Kayıp Kaset", "Dokuz numaralı mahzendeki ilk dosya açılır.", 47, "2025-04-01"),
                            EpisodeInfo(1, 2, "Çift İsim", "Tanık ifadelerindeki zaman tutarsızlığı derinleşir.", 48, "2025-04-08"),
                            EpisodeInfo(1, 3, "Son Kayıt", "Mira kendi dosyasını rafın en arkasında bulur.", 50, "2025-04-15")
                        )
                    )
                ),
                totalSeasons = 1,
                totalEpisodes = 3,
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_tv_yildiz_kolonisi",
                    mediaType = MediaType.TV,
                    title = "Mor Gezegen Günlükleri",
                    originalTitle = "Violet Colony Chronicles (Örnek)",
                    overview = "Yeni bir ötegezegende kurulan ilk insan kolonisinin yapay zekâ yöneticisi ve öncü bilimcilerinin 100 yıllık hayatta kalma ve keşif öyküsü. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_SCIFI,
                    backdropUrl = POSTER_SCIFI,
                    releaseYear = 2025,
                    voteAverage = 8.0,
                    genres = listOf("Bilim Kurgu", "Animasyon", "Aksiyon & Macera"),
                    runtimeMinutes = 32,
                    ageRating = "13+",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Alara Soy (Örnek Yaratıcı)"),
                cast = listOf(
                    CastMember("Cem Uysal", "Biyolog Eren"),
                    CastMember("Eylül Taş", "VEYRA Çekirdek Seslendirme")
                ),
                seasons = listOf(
                    SeasonInfo(
                        seasonNumber = 1,
                        name = "Sezon 1",
                        episodeCount = 3,
                        airYear = 2025,
                        episodes = listOf(
                            EpisodeInfo(1, 1, "İlk İniş", "Atmosfer kalkanı devreye alınır.", 30, "2025-05-10"),
                            EpisodeInfo(1, 2, "Kristal Orman", "Yüzeyde bilinmeyen bir biyolüminesans keşfedilir.", 32, "2025-05-17"),
                            EpisodeInfo(1, 3, "Güneş Rüzgarı", "Koloni enerjisini korumak için zorlu kararlar alınır.", 34, "2025-05-24")
                        )
                    )
                ),
                totalSeasons = 1,
                totalEpisodes = 3,
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_tv_sinema_tarihi",
                    mediaType = MediaType.TV,
                    title = "Karanlık Salondan Notlar",
                    originalTitle = "Notes from the Cinema (Örnek)",
                    overview = "Sessiz sinemadan dijital çağa kadar yönetmenlerin ışık, kurgu ve ses tasarımındaki devrimlerini inceleyen görsel belgesel dizisi. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_DRAMA,
                    backdropUrl = POSTER_DRAMA,
                    releaseYear = 2024,
                    voteAverage = 7.8,
                    genres = listOf("Belgesel", "Tarih"),
                    runtimeMinutes = 42,
                    ageRating = "Genel İzleyici",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Murat Selim (Örnek Yönetmen)"),
                cast = listOf(
                    CastMember("Prof. Emre Ak", "Anlatıcı")
                ),
                seasons = listOf(
                    SeasonInfo(
                        seasonNumber = 1,
                        name = "Sezon 1",
                        episodeCount = 2,
                        airYear = 2024,
                        episodes = listOf(
                            EpisodeInfo(1, 1, "Işığın Dili", "Gölge ve kontrastın ilk ustaları.", 41, "2024-09-01"),
                            EpisodeInfo(1, 2, "Sesin Ritmi", "Sinema müziğinin hikâye anlatımına etkisi.", 44, "2024-09-08")
                        )
                    )
                ),
                totalSeasons = 1,
                totalEpisodes = 2,
                watchProviders = emptyList()
            )
        ),
        SampleRecord(
            MediaDetail(
                item = MediaItem(
                    mediaId = "sample_tv_gokyuzu_efsanesi",
                    mediaType = MediaType.TV,
                    title = "Yıldız Tozu Masalları",
                    originalTitle = "Stardust Fables (Örnek)",
                    overview = "Ailece izlenebilen, kaybolan takım yıldızlarını yeniden gökyüzüne yerleştirmeye çalışan iki kardeşin masalsı fantastik yolculuğu. (Geliştirme Test Verisi)",
                    posterUrl = POSTER_FANTASY,
                    backdropUrl = POSTER_FANTASY,
                    releaseYear = 2026,
                    voteAverage = 7.9,
                    genres = listOf("Fantastik", "Aile", "Animasyon"),
                    runtimeMinutes = 28,
                    ageRating = "Genel İzleyici",
                    sourceProvider = "Test Verisi",
                    isSampleData = true
                ),
                directors = listOf("Selma Nehir (Örnek Yaratıcı)"),
                cast = listOf(
                    CastMember("Ege Yavuz", "Milo"),
                    CastMember("Ada Sönmez", "Nova")
                ),
                seasons = listOf(
                    SeasonInfo(
                        seasonNumber = 1,
                        name = "Sezon 1",
                        episodeCount = 2,
                        airYear = 2026,
                        episodes = listOf(
                            EpisodeInfo(1, 1, "Düşen Kuyrukluyıldız", "Kardeşler bahçelerinde parlayan bir harita bulur.", 28, "2026-01-05"),
                            EpisodeInfo(1, 2, "Bulut Limanı", "İlk yıldız feneri yeniden yakılır.", 29, "2026-01-12")
                        )
                    )
                ),
                totalSeasons = 1,
                totalEpisodes = 2,
                watchProviders = emptyList()
            )
        )
    )

    val allItems: List<MediaItem> = records.map { it.detail.item }

    fun findDetail(mediaId: String, mediaType: MediaType): MediaDetail? {
        val exact = records.firstOrNull {
            it.detail.item.mediaId == mediaId && it.detail.item.mediaType == mediaType
        }?.detail
        if (exact != null) return exact
        return records.firstOrNull { it.detail.item.mediaId == mediaId }?.detail
    }

    fun searchDetails(queryLower: String, mediaType: MediaType?): List<MediaItem> {
        return records.filter { rec ->
            val item = rec.detail.item
            val typeOk = mediaType == null || item.mediaType == mediaType
            if (!typeOk) return@filter false
            if (queryLower.isBlank()) return@filter true
            item.title.lowercase().contains(queryLower) ||
                item.originalTitle.lowercase().contains(queryLower) ||
                item.overview.lowercase().contains(queryLower) ||
                item.genres.any { it.lowercase().contains(queryLower) } ||
                rec.detail.directors.any { it.lowercase().contains(queryLower) } ||
                rec.detail.cast.any { it.name.lowercase().contains(queryLower) }
        }.map { it.detail.item }
    }
}
