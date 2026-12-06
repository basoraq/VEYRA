package com.example.ui.state

import com.example.data.model.CatalogSourceStatus
import com.example.data.model.GithubReleaseInfo
import com.example.data.model.ImportCandidate
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.SmartRecommendation

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class HomeFeedData(
    val dailyPick: SmartRecommendation? = null,
    val personalizedPicks: List<SmartRecommendation> = emptyList(),
    val favoriteGenreItems: List<MediaItem> = emptyList(),
    val newReleases: List<MediaItem> = emptyList(),
    val trendingAll: List<MediaItem> = emptyList(),
    val catalogStatus: CatalogSourceStatus = CatalogSourceStatus(
        activeProviders = listOf("VEYRA Örnek Test Kataloğu"),
        deferredProviders = listOf("TMDB (Şu An Devre Dışı)"),
        isSampleCatalogActive = true,
        isLiveKeylessActive = false
    )
)

data class SmartPickerState(
    val isOpen: Boolean = false,
    val isMultiMode: Boolean = false,
    val singlePick: SmartRecommendation? = null,
    val multiPicks: List<SmartRecommendation> = emptyList(),
    val isLoading: Boolean = false,
    val showRejectReasonsFor: MediaItem? = null
)

data class ImportUiState(
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val candidates: List<ImportCandidate> = emptyList()
)

data class DetailUiState(
    val detailState: UiState<MediaDetail> = UiState.Loading,
    val aiAnalysisState: AiStreamState = AiStreamState.Idle,
    val activePromptTitle: String = ""
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val releaseInfo: GithubReleaseInfo? = null,
    val showDialog: Boolean = false,
    val errorMessage: String? = null,
    val repoOwner: String = "",
    val repoName: String = ""
)
