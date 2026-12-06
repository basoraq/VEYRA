package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- TMDB DTOs ---
@JsonClass(generateAdapter = true)
data class TmdbPagedResponse(
    val page: Int = 1,
    val results: List<TmdbMediaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbMediaDto(
    val id: Long = 0L,
    @Json(name = "media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    @Json(name = "original_title") val originalTitle: String? = null,
    @Json(name = "original_name") val originalName: String? = null,
    val overview: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null,
    @Json(name = "genre_ids") val genreIds: List<Int>? = null,
    val genres: List<TmdbGenreDto>? = null,
    val adult: Boolean? = null,
    val runtime: Int? = null,
    @Json(name = "episode_run_time") val episodeRunTime: List<Int>? = null,
    @Json(name = "number_of_seasons") val numberOfSeasons: Int? = null,
    @Json(name = "number_of_episodes") val numberOfEpisodes: Int? = null,
    val seasons: List<TmdbSeasonSummaryDto>? = null,
    @Json(name = "created_by") val createdBy: List<TmdbCreatorDto>? = null,
    val credits: TmdbCreditsDto? = null,
    val videos: TmdbVideosResponseDto? = null,
    @Json(name = "watch/providers") val watchProviders: TmdbWatchProvidersResponseDto? = null,
    @Json(name = "external_ids") val externalIds: TmdbExternalIdsDto? = null
)

@JsonClass(generateAdapter = true)
data class TmdbGenreDto(
    val id: Int = 0,
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class TmdbSeasonSummaryDto(
    @Json(name = "season_number") val seasonNumber: Int = 0,
    val name: String? = null,
    @Json(name = "episode_count") val episodeCount: Int? = null,
    @Json(name = "air_date") val airDate: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbSeasonDetailDto(
    @Json(name = "season_number") val seasonNumber: Int = 1,
    val name: String? = null,
    val episodes: List<TmdbEpisodeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbEpisodeDto(
    @Json(name = "episode_number") val episodeNumber: Int = 1,
    @Json(name = "season_number") val seasonNumber: Int = 1,
    val name: String? = null,
    val overview: String? = null,
    val runtime: Int? = null,
    @Json(name = "air_date") val airDate: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCreatorDto(
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbCastDto(
    val name: String? = null,
    val character: String? = null,
    @Json(name = "profile_path") val profilePath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCrewDto(
    val name: String? = null,
    val job: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbVideosResponseDto(
    val results: List<TmdbVideoDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbVideoDto(
    val key: String? = null,
    val site: String? = null,
    val type: String? = null,
    val official: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class TmdbWatchProvidersResponseDto(
    val results: Map<String, TmdbCountryProvidersDto> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class TmdbCountryProvidersDto(
    val link: String? = null,
    val flatrate: List<TmdbProviderItemDto>? = null,
    val rent: List<TmdbProviderItemDto>? = null,
    val buy: List<TmdbProviderItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class TmdbProviderItemDto(
    @Json(name = "provider_name") val providerName: String? = null,
    @Json(name = "logo_path") val logoPath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbExternalIdsDto(
    @Json(name = "imdb_id") val imdbId: String? = null
)

// --- TVMaze DTOs (Keyless Live TV Fallback) ---
@JsonClass(generateAdapter = true)
data class TvMazeSearchResultDto(
    val score: Double? = null,
    val show: TvMazeShowDto? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeShowDto(
    val id: Long = 0L,
    val url: String? = null,
    val name: String? = null,
    val genres: List<String>? = null,
    val runtime: Int? = null,
    val averageRuntime: Int? = null,
    val premiered: String? = null,
    val officialSite: String? = null,
    val rating: TvMazeRatingDto? = null,
    val network: TvMazeChannelDto? = null,
    val webChannel: TvMazeChannelDto? = null,
    val externals: TvMazeExternalsDto? = null,
    val image: TvMazeImageDto? = null,
    val summary: String? = null,
    @Json(name = "_embedded") val embedded: TvMazeEmbeddedDto? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeRatingDto(val average: Double? = null)

@JsonClass(generateAdapter = true)
data class TvMazeChannelDto(
    val name: String? = null,
    val officialSite: String? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeExternalsDto(val imdb: String? = null)

@JsonClass(generateAdapter = true)
data class TvMazeImageDto(
    val medium: String? = null,
    val original: String? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeEmbeddedDto(
    val episodes: List<TvMazeEpisodeDto>? = null,
    val cast: List<TvMazeCastWrapperDto>? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeEpisodeDto(
    val season: Int? = null,
    val number: Int? = null,
    val name: String? = null,
    val airdate: String? = null,
    val runtime: Int? = null,
    val summary: String? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeCastWrapperDto(
    val person: TvMazePersonDto? = null,
    val character: TvMazeCharacterDto? = null
)

@JsonClass(generateAdapter = true)
data class TvMazePersonDto(
    val name: String? = null,
    val image: TvMazeImageDto? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeCharacterDto(val name: String? = null)

// --- iTunes Search DTOs (Keyless Live Movie Fallback) ---
@JsonClass(generateAdapter = true)
data class ItunesSearchResponseDto(
    val resultCount: Int = 0,
    val results: List<ItunesMovieDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesMovieDto(
    val trackId: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val trackViewUrl: String? = null,
    val previewUrl: String? = null,
    val artworkUrl100: String? = null,
    val releaseDate: String? = null,
    val trackTimeMillis: Long? = null,
    val primaryGenreName: String? = null,
    val contentAdvisoryRating: String? = null,
    val longDescription: String? = null,
    val shortDescription: String? = null
)

// --- GitHub Releases DTOs ---
@JsonClass(generateAdapter = true)
data class GithubReleaseDto(
    @Json(name = "tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "published_at") val publishedAt: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GithubAssetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GithubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @Json(name = "browser_download_url") val browserDownloadUrl: String = ""
)
