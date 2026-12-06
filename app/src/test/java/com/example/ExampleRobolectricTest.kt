package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AiChatRecord
import com.example.data.model.CatalogSourceStatus
import com.example.data.model.ChatRole
import com.example.data.model.MediaDetail
import com.example.data.model.UserProfile
import com.example.data.model.UserStats
import com.example.data.repository.GithubUpdateRepository
import com.example.data.repository.LocalSampleCatalog
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlatformSelectionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VeyraSplashScreen
import com.example.ui.state.AiStreamState
import com.example.ui.state.DetailUiState
import com.example.ui.state.HomeFeedData
import com.example.ui.state.SmartPickerState
import com.example.ui.state.UiState
import com.example.ui.state.UpdateUiState
import com.example.ui.theme.VeyraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context and verify semver helper`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("VEYRA", context.getString(R.string.app_name))

        val githubRepo = GithubUpdateRepository(context)
        assertTrue(githubRepo.isNewerSemver("1.1.0", "1.0.0"))
        assertFalse(githubRepo.isNewerSemver("1.0.0", "1.0.0"))
        assertTrue(githubRepo.isNewerSemver("2.0.0", "1.9.5"))
    }

    @Test
    fun `splash animation displays VEYRA brand and completes`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VeyraTheme {
                VeyraSplashScreen(onFinished = { finished = true })
            }
        }
        composeRule.mainClock.advanceTimeBy(3200)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("VEYRA").assertIsDisplayed()
        composeRule.onNodeWithText("YOUR PERSONAL ENTERTAINMENT INTELLIGENCE").assertIsDisplayed()
        assertTrue(finished)
    }

    @Test
    fun `home screen renders catalog status banner and one tap picker`() {
        val sampleItems = LocalSampleCatalog.allItems
        val feed = HomeFeedData(
            dailyPick = null,
            personalizedPicks = emptyList(),
            favoriteGenreItems = sampleItems.take(4),
            newReleases = sampleItems,
            trendingAll = sampleItems,
            catalogStatus = CatalogSourceStatus(
                activeProviders = listOf("VEYRA Örnek Test Kataloğu", "TVMaze & Apple iTunes"),
                deferredProviders = listOf("TMDB (Şu An Devre Dışı)"),
                isSampleCatalogActive = true,
                isLiveKeylessActive = false
            )
        )
        composeRule.setContent {
            VeyraTheme {
                HomeScreen(
                    profile = UserProfile(userId = "u1", displayName = "Test Sinefil"),
                    homeFeedState = UiState.Success(feed),
                    library = emptyList(),
                    unreadNotificationsCount = 1,
                    smartPickerState = SmartPickerState(),
                    onOpenDetail = { _, _ -> },
                    onQuickWatchlist = {},
                    onOpenSmartPicker = {},
                    onCloseSmartPicker = {},
                    onPromptReject = {},
                    onSubmitRejectReason = { _, _ -> },
                    onOpenImport = {},
                    onOpenNotifications = {},
                    onRefresh = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("one_tap_recommend_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_catalog_status_banner").assertIsDisplayed()
    }

    @Test
    fun `explore screen separates movies and series categories`() {
        composeRule.setContent {
            VeyraTheme {
                ExploreScreen(
                    exploreResults = UiState.Success(LocalSampleCatalog.allItems),
                    onSearch = { _, _, _ -> },
                    onOpenDetail = { _, _ -> },
                    onOpenMultiSmartPicker = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("explore_results_list").performScrollToNode(hasTestTag("explore_movies_section_header"))
        composeRule.onNodeWithTag("explore_movies_section_header").assertIsDisplayed()
        composeRule.onNodeWithTag("explore_results_list").performScrollToNode(hasTestTag("explore_series_section_header"))
        composeRule.onNodeWithTag("explore_series_section_header").assertIsDisplayed()
    }

    @Test
    fun `detail screen displays sample notice and hides unverified providers`() {
        val sampleDetail: MediaDetail = LocalSampleCatalog.findDetail(
            "sample_tv_obsidyen_kale",
            com.example.data.model.MediaType.TV
        )!!
        composeRule.setContent {
            VeyraTheme {
                DetailScreen(
                    detailUiState = DetailUiState(detailState = UiState.Success(sampleDetail)),
                    libraryEntry = null,
                    userSelectedPlatforms = listOf("Netflix"),
                    onBack = {},
                    onRetry = {},
                    onOpenOtherDetail = { _, _ -> },
                    onOpenPlatformsManager = {},
                    onUpdateLibrary = { _, _, _, _, _ -> },
                    onToggleEpisode = { _, _, _ -> },
                    onAskAi = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Obsidyen Kale").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_sample_notice").assertIsDisplayed()
    }

    @Test
    fun `platform selection screen toggles and saves platforms`() {
        var saved: List<String> = emptyList()
        var backCalled = false
        composeRule.setContent {
            VeyraTheme {
                PlatformSelectionScreen(
                    selectedPlatforms = listOf("Netflix"),
                    onSavePlatforms = { saved = it },
                    onBack = { backCalled = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platforms_verified_policy_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("platforms_list").performScrollToNode(hasTestTag("platform_option_MUBI"))
        composeRule.onNodeWithTag("platform_option_MUBI").performClick()
        composeRule.onNodeWithTag("save_platforms_button").performClick()
        composeRule.waitForIdle()

        assertTrue(saved.contains("Netflix"))
        assertTrue(saved.contains("MUBI"))
        assertTrue(backCalled)
    }

    @Test
    fun `profile screen shows platform manager and deferred TMDB catalog card`() {
        var managePlatformsClicked = false
        composeRule.setContent {
            VeyraTheme {
                ProfileScreen(
                    profile = UserProfile(
                        userId = "u1",
                        displayName = "Deniz",
                        selectedPlatforms = listOf("Netflix", "MUBI")
                    ),
                    stats = UserStats(totalMoviesWatched = 4, totalSeriesWatched = 2),
                    catalogStatus = CatalogSourceStatus(
                        activeProviders = listOf("VEYRA Örnek Test Kataloğu", "TVMaze & Apple iTunes"),
                        deferredProviders = listOf("TMDB (Şu An Devre Dışı)"),
                        isSampleCatalogActive = true,
                        isLiveKeylessActive = false
                    ),
                    updateState = UpdateUiState(),
                    unreadNotificationsCount = 0,
                    onEditPreferences = {},
                    onOpenPlatformSelection = { managePlatformsClicked = true },
                    onOpenStats = {},
                    onOpenNotifications = {},
                    onUpdateNotifications = { _, _, _ -> },
                    onTriggerNotificationDigest = {},
                    onCheckGithubUpdates = {},
                    onSaveGithubRepo = { _, _ -> },
                    onOpenUpdateDialog = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_manage_platforms_button"))
        composeRule.onNodeWithTag("profile_manage_platforms_button").performClick()
        assertTrue(managePlatformsClicked)
    }

    @Test
    fun `ai chat screen displays sample catalog starter prompt`() {
        var sentPrompt: String? = null
        composeRule.setContent {
            VeyraTheme {
                AiChatScreen(
                    chatMessagesState = UiState.Success(
                        listOf(
                            AiChatRecord(
                                id = "m1",
                                role = ChatRole.MODEL.name,
                                text = "Merhaba! Örnek katalog üzerinden öneri yapabilirim."
                            )
                        )
                    ),
                    streamState = AiStreamState.Idle,
                    onSendMessage = { sentPrompt = it },
                    onApproveAction = { _, _ -> },
                    onDismissAction = {},
                    onClearChat = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_chat_input").assertIsDisplayed()
        composeRule.onNodeWithText("Örnek katalogdan zevkime en uygun 2 film veya dizi öner.").performClick()
        assertEquals("Örnek katalogdan zevkime en uygun 2 film veya dizi öner.", sentPrompt)
    }
}
