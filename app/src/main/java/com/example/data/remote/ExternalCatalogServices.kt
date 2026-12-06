package com.example.data.remote

import com.example.data.model.GithubReleaseDto
import com.example.data.model.ItunesSearchResponseDto
import com.example.data.model.TvMazeSearchResultDto
import com.example.data.model.TvMazeShowDto
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

interface TvMazeApiService {
    @GET("search/shows")
    suspend fun searchShows(@Query("q") query: String): List<TvMazeSearchResultDto>

    @GET("shows")
    suspend fun getShowsPage(@Query("page") page: Int = 0): List<TvMazeShowDto>

    @GET("shows/{id}")
    suspend fun getShowDetail(
        @Path("id") id: String,
        @Query("embed[]") embed: List<String> = listOf("episodes", "cast")
    ): TvMazeShowDto
}

interface ItunesApiService {
    @GET("search")
    suspend fun searchMovies(
        @Query("term") term: String,
        @Query("media") media: String = "movie",
        @Query("entity") entity: String = "movie",
        @Query("country") country: String = "tr",
        @Query("limit") limit: Int = 25
    ): ItunesSearchResponseDto

    @GET("lookup")
    suspend fun lookupMovie(
        @Query("id") id: String,
        @Query("country") country: String = "tr"
    ): ItunesSearchResponseDto
}

interface GithubApiService {
    @Headers("Accept: application/vnd.github+json", "User-Agent: VEYRA-Android-Updater")
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GithubReleaseDto

    @Headers("Accept: application/vnd.github+json", "User-Agent: VEYRA-Android-Updater")
    @GET("repos/{owner}/{repo}/releases")
    suspend fun getReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 10
    ): List<GithubReleaseDto>
}
