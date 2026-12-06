package com.example

import com.example.data.model.LibraryEntry
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.ProviderCategory
import com.example.data.model.ReactionType
import com.example.data.model.UserProfile
import com.example.data.model.WatchProviderInfo
import com.example.data.model.WatchStatus
import com.example.data.repository.DeferredTmdbCatalogProvider
import com.example.data.repository.LocalSampleCatalog
import com.example.data.repository.LocalSampleCatalogProvider
import com.example.data.repository.MediaCatalogProvider
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.RecommendationEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VeyraCatalogAndLogicTest {

    private class DisabledLiveProvider : MediaCatalogProvider {
        override val providerId: String = "test_live_disabled"
        override val displayName: String = "Test Live Disabled"
        override val isEnabled: Boolean = false
        override val isSampleData: Boolean = false

        override suspend fun getTrending(): List<MediaItem> = emptyList()
        override suspend fun getNewReleases(): List<MediaItem> = emptyList()
        override suspend fun discoverByGenres(genres: List<String>, mediaType: MediaType?): List<MediaItem> = emptyList()
        override suspend fun search(query: String, mediaType: MediaType?): List<MediaItem> = emptyList()
        override suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail? = null
    }

    @Test
    fun `tmdb is disabled and sample catalog powers trending search and detail`() = runTest {
        val repo = MediaCatalogRepository(
            sampleProvider = LocalSampleCatalogProvider(),
            liveKeylessProvider = DisabledLiveProvider(),
            deferredTmdbProvider = DeferredTmdbCatalogProvider()
        )

        assertFalse(repo.isTmdbConfigured)
        val status = repo.getCatalogStatus(hasLiveItems = false)
        assertTrue(status.isSampleCatalogActive)
        assertTrue(status.deferredProviders.any { it.contains("TMDB") })

        val trending = repo.getTrendingCatalog()
        assertTrue(trending.isNotEmpty())
        assertTrue(trending.all { it.isSampleData })
        assertTrue(trending.any { it.mediaType == MediaType.MOVIE })
        assertTrue(trending.any { it.mediaType == MediaType.TV })

        val moviesOnly = repo.searchCatalog("Kuantum", MediaType.MOVIE)
        assertEquals(1, moviesOnly.size)
        assertEquals("Kuantum Ufku", moviesOnly.first().title)

        val seriesDetail = repo.getMediaDetail("sample_tv_obsidyen_kale", MediaType.TV)
        assertEquals("Obsidyen Kale", seriesDetail.item.title)
        assertTrue(seriesDetail.item.isSampleData)
        assertTrue(seriesDetail.seasons.isNotEmpty())
        assertTrue(seriesDetail.totalEpisodes > 0)
        assertTrue(seriesDetail.cast.isNotEmpty())
        assertTrue(seriesDetail.directors.isNotEmpty())
        // Sample items must not expose unverified platform links
        assertTrue(seriesDetail.watchProviders.isEmpty())
    }

    @Test
    fun `unverified watch provider links are strictly filtered out`() = runTest {
        val fakeProviderWithUnverifiedLink = object : MediaCatalogProvider {
            override val providerId: String = "fake"
            override val displayName: String = "Fake"
            override val isEnabled: Boolean = true
            override val isSampleData: Boolean = false

            override suspend fun getTrending(): List<MediaItem> = emptyList()
            override suspend fun getNewReleases(): List<MediaItem> = emptyList()
            override suspend fun discoverByGenres(genres: List<String>, mediaType: MediaType?): List<MediaItem> = emptyList()
            override suspend fun search(query: String, mediaType: MediaType?): List<MediaItem> = emptyList()
            override suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail {
                return MediaDetail(
                    item = MediaItem(mediaId = mediaId, mediaType = mediaType, title = "Live Item"),
                    watchProviders = listOf(
                        WatchProviderInfo(
                            name = "Unverified Mirror",
                            category = ProviderCategory.STREAM,
                            deepLinkUrl = "https://unverified.example.com",
                            supportsOfflineDownload = false,
                            downloadNote = "",
                            isVerified = false
                        ),
                        WatchProviderInfo(
                            name = "Apple TV",
                            category = ProviderCategory.RENT_BUY,
                            deepLinkUrl = "https://tv.apple.com/movie/example",
                            supportsOfflineDownload = true,
                            downloadNote = "Resmî indirme",
                            isVerified = true,
                            verificationSource = "Apple iTunes"
                        )
                    )
                )
            }
        }

        val repo = MediaCatalogRepository(
            sampleProvider = LocalSampleCatalogProvider(),
            liveKeylessProvider = fakeProviderWithUnverifiedLink,
            deferredTmdbProvider = DeferredTmdbCatalogProvider()
        )

        val detail = repo.getMediaDetail("live_custom_1", MediaType.MOVIE)
        assertEquals(1, detail.watchProviders.size)
        assertTrue(detail.watchProviders.all { it.isVerified })
        assertEquals("Apple TV", detail.watchProviders.first().name)
    }

    @Test
    fun `missing external catalog detail returns safe fallback without crashing`() = runTest {
        val repo = MediaCatalogRepository(
            sampleProvider = LocalSampleCatalogProvider(),
            liveKeylessProvider = DisabledLiveProvider(),
            deferredTmdbProvider = DeferredTmdbCatalogProvider()
        )

        val fallback = repo.getMediaDetail("manual_unknown_movie", MediaType.MOVIE)
        assertNotNull(fallback)
        assertTrue(fallback.item.isSampleData)
        assertTrue(fallback.watchProviders.isEmpty())
    }

    @Test
    fun `recommendation engine ranks matching genres highest and computes stats`() {
        val engine = RecommendationEngine()
        val profile = UserProfile(
            userId = "u1",
            movieGenres = listOf("Bilim Kurgu", "Gizem"),
            seriesGenres = listOf("Fantastik"),
            twistPreference = "HIGH",
            realismPreference = "FANTASTIC",
            pacingPreference = "FAST_PACED"
        )
        val library = listOf(
            LibraryEntry(
                mediaId = "seen_1",
                mediaType = MediaType.MOVIE.name,
                title = "Seen SciFi",
                genres = listOf("Bilim Kurgu"),
                watchStatus = WatchStatus.WATCHED.name,
                reaction = ReactionType.LIKE.name,
                userRating = 9,
                actors = listOf("Selin Demir")
            ),
            LibraryEntry(
                mediaId = "seen_tv_1",
                mediaType = MediaType.TV.name,
                title = "Seen Series",
                genres = listOf("Fantastik"),
                watchStatus = WatchStatus.WATCHING.name,
                watchedEpisodes = 5,
                userRating = 8
            )
        )

        val ranked = engine.rankRecommendations(
            candidates = LocalSampleCatalog.allItems,
            profile = profile,
            library = library
        )
        assertTrue(ranked.isNotEmpty())
        assertEquals("Kuantum Ufku", ranked.first().item.title)
        assertTrue(ranked.first().matchPercent >= 80)

        val stats = engine.computeUserStats(library)
        assertEquals(1, stats.totalMoviesWatched)
        assertEquals(1, stats.totalSeriesWatched)
        assertEquals(5, stats.totalEpisodesWatched)
        assertEquals(8.5, stats.averageRating, 0.01)
    }
}
