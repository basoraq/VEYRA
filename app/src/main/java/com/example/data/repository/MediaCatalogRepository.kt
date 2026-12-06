package com.example.data.repository

import android.util.Log
import com.example.data.model.CastMember
import com.example.data.model.CatalogSourceStatus
import com.example.data.model.EpisodeInfo
import com.example.data.model.ItunesMovieDto
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.PlatformCatalog
import com.example.data.model.ProviderCategory
import com.example.data.model.SeasonInfo
import com.example.data.model.TvMazeShowDto
import com.example.data.model.WatchProviderInfo
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Locale

/**
 * Live, keyless catalog provider using TVMaze (series) and Apple iTunes Search (movies).
 * Requires zero API keys and safely returns empty lists if offline.
 */
class KeylessLiveCatalogProvider : MediaCatalogProvider {
    companion object {
        private const val TAG = "KeylessCatalog"
    }

    override val providerId: String = "keyless_live"
    override val displayName: String = "TVMaze & Apple iTunes (Anahtarsız Canlı)"
    override val isEnabled: Boolean = true
    override val isSampleData: Boolean = false

    override suspend fun getTrending(): List<MediaItem> = coroutineScope {
        val tvDeferred = async {
            runCatching {
                NetworkModule.tvMazeApi.getShowsPage(0)
                    .filter { (it.rating?.average ?: 0.0) >= 7.5 }
                    .sortedByDescending { it.rating?.average ?: 0.0 }
                    .take(16)
                    .map { mapTvMazeShowToItem(it) }
            }.getOrElse { emptyList() }
        }
        val movieDeferred = async {
            val queries = listOf("inception", "interstellar", "dune", "oppenheimer")
            queries.flatMap { q ->
                runCatching {
                    NetworkModule.itunesApi.searchMovies(term = q, limit = 3)
                        .results.mapNotNull { mapItunesToItem(it) }
                }.getOrElse { emptyList() }
            }.distinctBy { it.compositeKey }
        }
        val tvList = tvDeferred.await()
        val movieList = movieDeferred.await()
        val combined = mutableListOf<MediaItem>()
        val maxSize = maxOf(tvList.size, movieList.size)
        for (i in 0 until maxSize) {
            if (i < movieList.size) combined += movieList[i]
            if (i < tvList.size) combined += tvList[i]
        }
        combined
    }

    override suspend fun getNewReleases(): List<MediaItem> {
        return runCatching {
            NetworkModule.itunesApi.searchMovies(term = "2025", limit = 10)
                .results.mapNotNull { mapItunesToItem(it) }
        }.getOrElse { emptyList() }
    }

    override suspend fun discoverByGenres(genres: List<String>, mediaType: MediaType?): List<MediaItem> {
        val base = getTrending()
        if (genres.isEmpty()) return base.filter { mediaType == null || it.mediaType == mediaType }
        val lowered = genres.map { it.lowercase(Locale.getDefault()) }
        return base.filter { item ->
            (mediaType == null || item.mediaType == mediaType) &&
                item.genres.any { g -> lowered.any { lg -> g.lowercase(Locale.getDefault()).contains(lg) } }
        }
    }

    override suspend fun search(query: String, mediaType: MediaType?): List<MediaItem> = coroutineScope {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@coroutineScope emptyList()
        val tvJob = async {
            if (mediaType == MediaType.MOVIE) emptyList()
            else runCatching {
                NetworkModule.tvMazeApi.searchShows(trimmed).mapNotNull { it.show }.map { mapTvMazeShowToItem(it) }
            }.getOrElse { e ->
                Log.w(TAG, "TVMaze search failed", e)
                emptyList()
            }
        }
        val movieJob = async {
            if (mediaType == MediaType.TV) emptyList()
            else runCatching {
                NetworkModule.itunesApi.searchMovies(trimmed).results.mapNotNull { mapItunesToItem(it) }
            }.getOrElse { e ->
                Log.w(TAG, "iTunes search failed", e)
                emptyList()
            }
        }
        (movieJob.await() + tvJob.await()).distinctBy { it.compositeKey }
    }

    override suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail? {
        return when {
            mediaId.startsWith("tvmaze_") -> fetchTvMazeDetail(mediaId.removePrefix("tvmaze_"))
            mediaId.startsWith("itunes_") -> fetchItunesDetail(mediaId.removePrefix("itunes_"))
            else -> null
        }
    }

    private suspend fun fetchTvMazeDetail(rawId: String): MediaDetail {
        val show = NetworkModule.tvMazeApi.getShowDetail(rawId)
        val item = mapTvMazeShowToItem(show)
        val cast = show.embedded?.cast.orEmpty().take(12).mapNotNull { c ->
            val name = c.person?.name ?: return@mapNotNull null
            CastMember(
                name = name,
                character = c.character?.name.orEmpty(),
                profileUrl = c.person.image?.medium?.replace("http://", "https://")
            )
        }
        val episodes = show.embedded?.episodes.orEmpty().mapNotNull { ep ->
            val sn = ep.season ?: return@mapNotNull null
            val en = ep.number ?: return@mapNotNull null
            EpisodeInfo(
                seasonNumber = sn,
                episodeNumber = en,
                name = ep.name ?: "Bölüm $en",
                overview = stripHtml(ep.summary.orEmpty()),
                runtimeMinutes = ep.runtime ?: (show.averageRuntime ?: 45),
                airDate = ep.airdate.orEmpty()
            )
        }
        val seasons = episodes.groupBy { it.seasonNumber }.toSortedMap().map { (sn, eps) ->
            SeasonInfo(
                seasonNumber = sn,
                name = "Sezon $sn",
                episodeCount = eps.size,
                airYear = eps.firstOrNull()?.airDate?.take(4)?.toIntOrNull() ?: 0,
                episodes = eps
            )
        }

        // Only include VERIFIED official broadcaster links; never show unverified links.
        val verifiedProviders = buildList {
            val channelName = show.webChannel?.name ?: show.network?.name
            val verifiedOfficialUrl = show.officialSite
                ?: show.webChannel?.officialSite
                ?: show.network?.officialSite
            if (!channelName.isNullOrBlank() && !verifiedOfficialUrl.isNullOrBlank() &&
                verifiedOfficialUrl.startsWith("https://")
            ) {
                add(
                    WatchProviderInfo(
                        name = channelName,
                        category = ProviderCategory.STREAM,
                        deepLinkUrl = verifiedOfficialUrl,
                        supportsOfflineDownload = PlatformCatalog.platformSupportsOfflineDownload(channelName),
                        downloadNote = if (PlatformCatalog.platformSupportsOfflineDownload(channelName))
                            "$channelName resmî uygulamasında çevrimdışı indirme desteklenir."
                        else "$channelName resmî yayıncı bağlantısı.",
                        isVerified = true,
                        verificationSource = "TVMaze Resmî Yayıncı"
                    )
                )
            }
        }

        val trailerQuery = java.net.URLEncoder.encode("${item.title} official trailer", "UTF-8")
        return MediaDetail(
            item = item,
            directors = listOfNotNull(show.network?.name ?: show.webChannel?.name),
            cast = cast,
            trailerUrl = "https://www.youtube.com/results?search_query=$trailerQuery",
            imdbId = show.externals?.imdb,
            seasons = seasons,
            totalSeasons = seasons.size,
            totalEpisodes = episodes.size,
            watchProviders = verifiedProviders,
            similarItems = emptyList()
        )
    }

    private suspend fun fetchItunesDetail(rawId: String): MediaDetail {
        val res = NetworkModule.itunesApi.lookupMovie(rawId)
        val dto = res.results.firstOrNull() ?: throw IllegalStateException("Film detayı bulunamadı.")
        val item = mapItunesToItem(dto) ?: throw IllegalStateException("Film ayrıştırılamadı.")
        val related = runCatching {
            NetworkModule.itunesApi.searchMovies(term = dto.primaryGenreName ?: item.title, limit = 8)
                .results.mapNotNull { mapItunesToItem(it) }
                .filter { it.mediaId != item.mediaId }
                .take(6)
        }.getOrDefault(emptyList())

        // Only include VERIFIED Apple TV / iTunes link returned by Apple API.
        val verifiedProviders = buildList {
            val viewUrl = dto.trackViewUrl
            if (!viewUrl.isNullOrBlank() && viewUrl.startsWith("https://")) {
                add(
                    WatchProviderInfo(
                        name = "Apple TV",
                        category = ProviderCategory.RENT_BUY,
                        deepLinkUrl = viewUrl,
                        supportsOfflineDownload = true,
                        downloadNote = "Apple TV uygulamasında satın alma/kiralama sonrası çevrimdışı indirilebilir.",
                        isVerified = true,
                        verificationSource = "Apple iTunes Doğrulandı"
                    )
                )
            }
        }

        val trailerUrl = dto.previewUrl
            ?: "https://www.youtube.com/results?search_query=${java.net.URLEncoder.encode("${item.title} trailer", "UTF-8")}"

        return MediaDetail(
            item = item,
            directors = listOfNotNull(dto.artistName?.takeIf { it.isNotBlank() }),
            cast = emptyList(),
            trailerUrl = trailerUrl,
            seasons = emptyList(),
            watchProviders = verifiedProviders,
            similarItems = related
        )
    }

    private fun mapTvMazeShowToItem(show: TvMazeShowDto): MediaItem {
        val imgOriginal = show.image?.original?.replace("http://", "https://")
        val imgMed = show.image?.medium?.replace("http://", "https://")
        return MediaItem(
            mediaId = "tvmaze_${show.id}",
            mediaType = MediaType.TV,
            title = show.name.orEmpty().ifBlank { "İsimsiz Dizi" },
            overview = stripHtml(show.summary.orEmpty()).ifBlank { "Dizi özeti mevcut değil." },
            posterUrl = imgOriginal ?: imgMed,
            backdropUrl = imgOriginal ?: imgMed,
            releaseYear = show.premiered?.take(4)?.toIntOrNull() ?: 0,
            voteAverage = show.rating?.average ?: 0.0,
            genres = show.genres.orEmpty().map { translateGenreToTurkish(it) },
            runtimeMinutes = show.averageRuntime ?: show.runtime ?: 45,
            ageRating = "16+",
            sourceProvider = "TVMaze",
            externalUrl = show.officialSite ?: show.url,
            isSampleData = false
        )
    }

    private fun mapItunesToItem(dto: ItunesMovieDto): MediaItem? {
        val id = dto.trackId ?: return null
        val title = dto.trackName ?: return null
        val art = dto.artworkUrl100?.replace("100x100bb", "600x600bb")
        val backdrop = dto.artworkUrl100?.replace("100x100bb", "1000x1000bb")
        val mins = ((dto.trackTimeMillis ?: 0L) / 60000L).toInt()
        return MediaItem(
            mediaId = "itunes_$id",
            mediaType = MediaType.MOVIE,
            title = title,
            overview = dto.longDescription ?: dto.shortDescription ?: "Film özeti mevcut değil.",
            posterUrl = art,
            backdropUrl = backdrop ?: art,
            releaseYear = dto.releaseDate?.take(4)?.toIntOrNull() ?: 0,
            voteAverage = 0.0, // iTunes Search does not provide IMDb scores; do not fabricate one
            genres = listOfNotNull(dto.primaryGenreName?.let { translateGenreToTurkish(it) }),
            runtimeMinutes = mins,
            ageRating = dto.contentAdvisoryRating.orEmpty().ifBlank { "13+" },
            sourceProvider = "Apple iTunes",
            externalUrl = dto.trackViewUrl,
            isSampleData = false
        )
    }

    private fun translateGenreToTurkish(raw: String): String = when (raw.lowercase(Locale.ENGLISH)) {
        "science-fiction", "sci-fi", "sci-fi & fantasy" -> "Bilim Kurgu"
        "thriller" -> "Gerilim"
        "mystery" -> "Gizem"
        "drama" -> "Dram"
        "crime" -> "Suç"
        "action", "action & adventure" -> "Aksiyon"
        "fantasy" -> "Fantastik"
        "animation" -> "Animasyon"
        "comedy" -> "Komedi"
        "horror" -> "Korku"
        "romance" -> "Romantik"
        "documentary" -> "Belgesel"
        "history" -> "Tarih"
        "adventure" -> "Macera"
        "supernatural" -> "Fantastik"
        else -> raw
    }

    private fun stripHtml(html: String): String {
        return html.replace(Regex("<[^>]*>"), "").replace("&amp;", "&").trim()
    }
}

class MediaCatalogRepository(
    private val sampleProvider: MediaCatalogProvider = LocalSampleCatalogProvider(),
    private val liveKeylessProvider: MediaCatalogProvider = KeylessLiveCatalogProvider(),
    private val deferredTmdbProvider: MediaCatalogProvider = DeferredTmdbCatalogProvider()
) {
    private val activeProviders: List<MediaCatalogProvider>
        get() = listOf(sampleProvider, liveKeylessProvider, deferredTmdbProvider).filter { it.isEnabled }

    val isTmdbConfigured: Boolean
        get() = deferredTmdbProvider.isEnabled

    fun getCatalogStatus(hasLiveItems: Boolean = false): CatalogSourceStatus {
        return CatalogSourceStatus(
            activeProviders = activeProviders.map { it.displayName },
            deferredProviders = listOf(deferredTmdbProvider.displayName, "JustWatch / Bölgesel Platform API (API Bekliyor)"),
            isSampleCatalogActive = sampleProvider.isEnabled,
            isLiveKeylessActive = hasLiveItems
        )
    }

    suspend fun getTrendingCatalog(): List<MediaItem> = coroutineScope {
        val sampleDeferred = async { runCatching { sampleProvider.getTrending() }.getOrDefault(emptyList()) }
        val liveDeferred = async {
            if (liveKeylessProvider.isEnabled) {
                runCatching { liveKeylessProvider.getTrending() }.getOrDefault(emptyList())
            } else emptyList()
        }
        val sample = sampleDeferred.await()
        val live = liveDeferred.await()
        // Keep local sample catalog immediately visible & combine with live keyless items without duplicates
        (sample + live).distinctBy { it.compositeKey }
    }

    suspend fun getNewReleases(): List<MediaItem> = coroutineScope {
        val sampleDeferred = async { runCatching { sampleProvider.getNewReleases() }.getOrDefault(emptyList()) }
        val liveDeferred = async {
            if (liveKeylessProvider.isEnabled) {
                runCatching { liveKeylessProvider.getNewReleases() }.getOrDefault(emptyList())
            } else emptyList()
        }
        (sampleDeferred.await() + liveDeferred.await()).distinctBy { it.compositeKey }
    }

    suspend fun discoverByGenres(
        genreNames: List<String>,
        mediaType: MediaType? = null
    ): List<MediaItem> = coroutineScope {
        val sampleDeferred = async {
            runCatching { sampleProvider.discoverByGenres(genreNames, mediaType) }.getOrDefault(emptyList())
        }
        val liveDeferred = async {
            if (liveKeylessProvider.isEnabled) {
                runCatching { liveKeylessProvider.discoverByGenres(genreNames, mediaType) }.getOrDefault(emptyList())
            } else emptyList()
        }
        (sampleDeferred.await() + liveDeferred.await()).distinctBy { it.compositeKey }
    }

    suspend fun searchCatalog(query: String, mediaTypeFilter: MediaType? = null): List<MediaItem> = coroutineScope {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@coroutineScope getTrendingCatalog().filter {
            mediaTypeFilter == null || it.mediaType == mediaTypeFilter
        }
        val sampleJob = async {
            runCatching { sampleProvider.search(trimmed, mediaTypeFilter) }.getOrDefault(emptyList())
        }
        val liveJob = async {
            if (liveKeylessProvider.isEnabled) {
                runCatching { liveKeylessProvider.search(trimmed, mediaTypeFilter) }.getOrDefault(emptyList())
            } else emptyList()
        }
        (sampleJob.await() + liveJob.await()).distinctBy { it.compositeKey }
    }

    suspend fun getMediaDetail(
        mediaId: String,
        mediaType: MediaType,
        @Suppress("UNUSED_PARAMETER") userPlatforms: List<String> = emptyList()
    ): MediaDetail {
        sampleProvider.getDetail(mediaId, mediaType)?.let { detail ->
            val similar = LocalSampleCatalog.allItems
                .filter { it.mediaId != detail.item.mediaId && (it.mediaType == detail.item.mediaType || it.genres.any { g -> g in detail.item.genres }) }
                .take(6)
            // Enforce verified-only platform links
            return detail.copy(
                watchProviders = detail.watchProviders.filter { it.isVerified },
                similarItems = similar
            )
        }

        if (liveKeylessProvider.isEnabled) {
            try {
                liveKeylessProvider.getDetail(mediaId, mediaType)?.let { detail ->
                    return detail.copy(watchProviders = detail.watchProviders.filter { it.isVerified })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MediaCatalogRepo", "Live detail lookup failed for $mediaId", e)
            }
        }

        // Graceful fallback for manually imported or offline library items without crashing
        return MediaDetail(
            item = MediaItem(
                mediaId = mediaId,
                mediaType = mediaType,
                title = mediaId.removePrefix("manual_").removePrefix("ai_").replace("_", " ").replaceFirstChar { it.uppercase() },
                overview = "Bu içerik için şu anda harici katalog API bağlantısı yok. İleride TMDB veya başka bir katalog sağlayıcısı eklendiğinde tüm detaylar otomatik olarak zenginleştirilecektir.",
                sourceProvider = "Yerel Kayıt (API Bekliyor)",
                isSampleData = true
            ),
            watchProviders = emptyList()
        )
    }
}
