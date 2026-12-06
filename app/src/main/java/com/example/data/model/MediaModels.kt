package com.example.data.model

data class MediaItem(
    val mediaId: String,
    val mediaType: MediaType,
    val title: String,
    val originalTitle: String = "",
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val releaseYear: Int = 0,
    val voteAverage: Double = 0.0,
    val genres: List<String> = emptyList(),
    val runtimeMinutes: Int = 0,
    val ageRating: String = "",
    val sourceProvider: String = "Test Kataloğu",
    val externalUrl: String? = null,
    val isSampleData: Boolean = false
) {
    val compositeKey: String
        get() = "${mediaType.name}_${mediaId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
}

data class CastMember(
    val name: String,
    val character: String = "",
    val profileUrl: String? = null
)

data class EpisodeInfo(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val name: String,
    val overview: String = "",
    val runtimeMinutes: Int = 0,
    val airDate: String = ""
) {
    val key: String get() = "S${seasonNumber}E${episodeNumber}"
}

data class SeasonInfo(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
    val airYear: Int = 0,
    val episodes: List<EpisodeInfo> = emptyList()
)

data class WatchProviderInfo(
    val name: String,
    val logoUrl: String? = null,
    val category: ProviderCategory,
    val deepLinkUrl: String,
    val supportsOfflineDownload: Boolean,
    val downloadNote: String,
    val isVerified: Boolean = false,
    val verificationSource: String = ""
)

enum class ProviderCategory(val labelTr: String) {
    STREAM("Abonelik / İzle"),
    RENT_BUY("Kirala / Satın Al"),
    OFFICIAL_PAGE("Resmî Platform Sayfası")
}

data class CatalogSourceStatus(
    val activeProviders: List<String>,
    val deferredProviders: List<String>,
    val isSampleCatalogActive: Boolean,
    val isLiveKeylessActive: Boolean
)

data class MediaDetail(
    val item: MediaItem,
    val directors: List<String> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val trailerUrl: String? = null,
    val imdbId: String? = null,
    val seasons: List<SeasonInfo> = emptyList(),
    val totalSeasons: Int = 0,
    val totalEpisodes: Int = 0,
    val watchProviders: List<WatchProviderInfo> = emptyList(),
    val similarItems: List<MediaItem> = emptyList()
)

data class SmartRecommendation(
    val item: MediaItem,
    val matchPercent: Int,
    val reasons: List<String>
)

data class ImportCandidate(
    val queryTitle: String,
    val matchedItem: MediaItem? = null,
    val targetStatus: WatchStatus = WatchStatus.WATCHED,
    val source: String = "MANUAL",
    val isDuplicate: Boolean = false,
    val isSelected: Boolean = true
)

data class UserStats(
    val totalMoviesWatched: Int = 0,
    val totalSeriesWatched: Int = 0,
    val totalEpisodesWatched: Int = 0,
    val topGenre: String = "-",
    val genreDistribution: List<Pair<String, Int>> = emptyList(),
    val topActors: List<Pair<String, Int>> = emptyList(),
    val averageRating: Double = 0.0,
    val ratedCount: Int = 0,
    val monthlyCounts: List<Pair<String, Int>> = emptyList(),
    val tasteEvolutionSummary: String = ""
)

data class GithubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelog: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long?,
    val expectedSha256: String?,
    val isMandatory: Boolean,
    val isUpdateAvailable: Boolean,
    val publishedAt: String
)

object PlatformCatalog {
    val ALL_PLATFORMS = listOf(
        "Netflix",
        "Prime Video",
        "Disney+",
        "Apple TV+",
        "BluTV / Max",
        "MUBI",
        "YouTube",
        "Gain",
        "Tabii"
    )

    val MOVIE_GENRES = listOf(
        "Bilim Kurgu", "Gerilim", "Gizem", "Dram", "Suç",
        "Aksiyon", "Fantastik", "Animasyon", "Komedi",
        "Korku", "Romantik", "Belgesel", "Tarih", "Macera"
    )

    val SERIES_GENRES = listOf(
        "Gizem", "Suç", "Bilim Kurgu", "Dram", "Gerilim",
        "Fantastik", "Komedi", "Aksiyon & Macera", "Animasyon",
        "Belgesel", "Tarih", "Aile"
    )

    val SUGGESTED_ACTORS = listOf(
        "Cillian Murphy", "Leonardo DiCaprio", "Emma Stone", "Pedro Pascal",
        "Zendaya", "Ryan Gosling", "Anya Taylor-Joy", "Mads Mikkelsen",
        "Christian Bale", "Natalie Portman", "Bryan Cranston", "Haluk Bilginer"
    )

    val SUGGESTED_DIRECTORS = listOf(
        "Christopher Nolan", "Denis Villeneuve", "David Fincher", "Martin Scorsese",
        "Quentin Tarantino", "Bong Joon-ho", "Nuri Bilge Ceylan", "Greta Gerwig",
        "Ridley Scott", "Alfonso Cuarón", "Darren Aronofsky", "Mike Flanagan"
    )

    val REJECTION_REASONS = listOf(
        "Daha önce izledim",
        "Türü ilgimi çekmedi",
        "Temposu çok yavaş geldi",
        "Platformumda bulunmuyor",
        "Atmosferi ruh halime uymuyor"
    )

    fun officialSearchUrlForPlatform(platformName: String, title: String): String {
        val q = java.net.URLEncoder.encode(title, "UTF-8")
        return when {
            platformName.contains("Netflix", ignoreCase = true) -> "https://www.netflix.com/search?q=$q"
            platformName.contains("Prime", ignoreCase = true) -> "https://www.primevideo.com/search/ref=atv_nb_sr?phrase=$q"
            platformName.contains("Disney", ignoreCase = true) -> "https://www.disneyplus.com/search/$q"
            platformName.contains("Apple", ignoreCase = true) -> "https://tv.apple.com/search?term=$q"
            platformName.contains("MUBI", ignoreCase = true) -> "https://mubi.com/en/search?query=$q"
            platformName.contains("BluTV", ignoreCase = true) || platformName.contains("Max", ignoreCase = true) ->
                "https://www.max.com/search?q=$q"
            platformName.contains("YouTube", ignoreCase = true) -> "https://www.youtube.com/results?search_query=$q+official"
            platformName.contains("Gain", ignoreCase = true) -> "https://www.gain.tv/ara?q=$q"
            platformName.contains("Tabii", ignoreCase = true) -> "https://www.tabii.com/tr/search?q=$q"
            else -> "https://www.themoviedb.org/search?query=$q"
        }
    }

    fun platformSupportsOfflineDownload(platformName: String): Boolean {
        return listOf("Netflix", "Prime Video", "Disney+", "Apple TV+", "BluTV", "Max", "MUBI", "YouTube", "Gain", "Tabii")
            .any { platformName.contains(it, ignoreCase = true) }
    }
}
