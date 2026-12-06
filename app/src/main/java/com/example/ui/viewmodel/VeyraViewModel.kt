package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.VeyraFirestoreRepository
import com.example.data.model.ActionStatus
import com.example.data.model.AgeRatingPreference
import com.example.data.model.AiChatRecord
import com.example.data.model.ChatRole
import com.example.data.model.ImportCandidate
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.NotificationCategory
import com.example.data.model.PacingPreference
import com.example.data.model.ReactionType
import com.example.data.model.RealismPreference
import com.example.data.model.SmartNotification
import com.example.data.model.SmartRecommendation
import com.example.data.model.SuggestedLibraryAction
import com.example.data.model.TwistPreference
import com.example.data.model.UserProfile
import com.example.data.model.UserStats
import com.example.data.model.WatchStatus
import com.example.data.repository.DetailAiPromptType
import com.example.data.repository.GithubUpdateRepository
import com.example.data.repository.LocalSampleCatalog
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.NotificationHelper
import com.example.data.repository.RecommendationEngine
import com.example.data.repository.VeyraAiRepository
import com.example.ui.state.AiStreamState
import com.example.ui.state.DetailUiState
import com.example.ui.state.HomeFeedData
import com.example.ui.state.ImportUiState
import com.example.ui.state.SmartPickerState
import com.example.ui.state.UiState
import com.example.ui.state.UpdateUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class VeyraViewModel(
    private val currentUserId: String,
    private val firestoreRepo: VeyraFirestoreRepository,
    private val catalogRepo: MediaCatalogRepository,
    private val aiRepo: VeyraAiRepository,
    private val recommendationEngine: RecommendationEngine,
    private val githubRepo: GithubUpdateRepository
) : ViewModel() {

    companion object {
        private const val TAG = "VeyraViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    private fun unwrapError(error: Throwable): Throwable {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        return fsError ?: error
    }

    val profileState: StateFlow<UiState<UserProfile?>> = firestoreRepo.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapError(err)
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.localizedMessage ?: "Profil yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val libraryState: StateFlow<UiState<List<LibraryEntry>>> = firestoreRepo.observeLibrary(currentUserId)
        .map<List<LibraryEntry>, UiState<List<LibraryEntry>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapError(err)
            Log.w(TAG, "Library stream error", root)
            emit(UiState.Error(root.localizedMessage ?: "Kütüphane yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val chatMessagesState: StateFlow<UiState<List<AiChatRecord>>> = firestoreRepo.observeChatMessages(currentUserId)
        .map<List<AiChatRecord>, UiState<List<AiChatRecord>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapError(err)
            Log.w(TAG, "Chat stream error", root)
            emit(UiState.Error(root.localizedMessage ?: "Sohbet geçmişi yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<SmartNotification>>> = firestoreRepo.observeNotifications(currentUserId)
        .map<List<SmartNotification>, UiState<List<SmartNotification>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapError(err)
            Log.w(TAG, "Notifications stream error", root)
            emit(UiState.Error(root.localizedMessage ?: "Bildirimler yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userStats: StateFlow<UserStats> = libraryState
        .map { state ->
            val entries = (state as? UiState.Success)?.data.orEmpty()
            recommendationEngine.computeUserStats(entries)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserStats())

    private val rawCatalog = MutableStateFlow<List<MediaItem>>(emptyList())
    private val rawNewReleases = MutableStateFlow<List<MediaItem>>(emptyList())
    private val rawGenreItems = MutableStateFlow<List<MediaItem>>(emptyList())
    private val catalogError = MutableStateFlow<String?>(null)
    private val isCatalogLoading = MutableStateFlow(true)

    val homeFeedState: StateFlow<UiState<HomeFeedData>> = combine(
        isCatalogLoading,
        catalogError,
        rawCatalog,
        rawNewReleases,
        rawGenreItems,
        profileState,
        libraryState
    ) { values ->
        val loading = values[0] as Boolean
        val error = values[1] as String?
        @Suppress("UNCHECKED_CAST")
        val trending = values[2] as List<MediaItem>
        @Suppress("UNCHECKED_CAST")
        val releases = values[3] as List<MediaItem>
        @Suppress("UNCHECKED_CAST")
        val genreItems = values[4] as List<MediaItem>
        @Suppress("UNCHECKED_CAST")
        val pState = values[5] as UiState<UserProfile?>
        @Suppress("UNCHECKED_CAST")
        val lState = values[6] as UiState<List<LibraryEntry>>

        if (loading && trending.isEmpty()) {
            UiState.Loading
        } else if (error != null && trending.isEmpty()) {
            UiState.Error(error)
        } else {
            val profile = (pState as? UiState.Success)?.data
            val library = (lState as? UiState.Success)?.data.orEmpty()
            val pool = (trending + genreItems + releases).distinctBy { it.compositeKey }
            val ranked = recommendationEngine.rankRecommendations(
                candidates = pool,
                profile = profile,
                library = library,
                excludeMediaKeys = sessionDismissedKeys.value
            )
            UiState.Success(
                HomeFeedData(
                    dailyPick = ranked.firstOrNull(),
                    personalizedPicks = ranked.drop(1).take(12),
                    favoriteGenreItems = genreItems.ifEmpty { trending }.take(12),
                    newReleases = releases.ifEmpty { trending }.take(12),
                    trendingAll = trending,
                    catalogStatus = catalogRepo.getCatalogStatus(hasLiveItems = pool.any { !it.isSampleData })
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _exploreResults = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Loading)
    val exploreResults: StateFlow<UiState<List<MediaItem>>> = _exploreResults.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _chatStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val chatStreamState: StateFlow<AiStreamState> = _chatStreamState.asStateFlow()

    private val _smartPickerState = MutableStateFlow(SmartPickerState())
    val smartPickerState: StateFlow<SmartPickerState> = _smartPickerState.asStateFlow()

    private val _importState = MutableStateFlow(ImportUiState())
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val sessionDismissedKeys = MutableStateFlow<Set<String>>(emptySet())

    init {
        initializeUserAndCatalog()
        observeRepoConfig()
        checkGithubUpdates(silent = true)
    }

    private fun initializeUserAndCatalog() {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                firestoreRepo.ensureProfileInitialized(
                    uid = user.uid,
                    displayName = user.displayName ?: "VEYRA İzleyicisi",
                    email = user.email,
                    photoUrl = user.photoUrl?.toString()
                )
            }
            refreshHomeCatalog()
        }
    }

    private fun observeRepoConfig() {
        viewModelScope.launch {
            githubRepo.repoConfigFlow.collect { (owner, repo) ->
                _updateState.update { it.copy(repoOwner = owner, repoName = repo) }
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun refreshHomeCatalog() {
        viewModelScope.launch {
            isCatalogLoading.value = true
            catalogError.value = null
            try {
                val trending = catalogRepo.getTrendingCatalog()
                val releases = catalogRepo.getNewReleases()
                val profile = (profileState.value as? UiState.Success)?.data
                val prefGenres = (profile?.movieGenres.orEmpty() + profile?.seriesGenres.orEmpty()).distinct()
                val genreItems = if (prefGenres.isNotEmpty()) {
                    catalogRepo.discoverByGenres(prefGenres)
                } else {
                    trending
                }
                rawCatalog.value = trending
                rawNewReleases.value = releases
                rawGenreItems.value = genreItems
                _exploreResults.value = UiState.Success(trending)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Catalog refresh failed", e)
                catalogError.value = "Katalog yüklenirken bağlantı hatası oluştu: ${e.localizedMessage ?: "Bilinmeyen hata"}"
                if (rawCatalog.value.isEmpty()) {
                    _exploreResults.value = UiState.Error(catalogError.value!!)
                }
            } finally {
                isCatalogLoading.value = false
            }
        }
    }

    fun savePreferences(
        movieGenres: List<String>,
        seriesGenres: List<String>,
        twistPreference: TwistPreference,
        realismPreference: RealismPreference,
        pacingPreference: PacingPreference,
        favoriteActors: List<String>,
        favoriteDirectors: List<String>,
        ageRatingPreference: AgeRatingPreference,
        selectedPlatforms: List<String>
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.savePreferences(
                uid = currentUserId,
                movieGenres = movieGenres,
                seriesGenres = seriesGenres,
                twistPreference = twistPreference,
                realismPreference = realismPreference,
                pacingPreference = pacingPreference,
                favoriteActors = favoriteActors,
                favoriteDirectors = favoriteDirectors,
                ageRatingPreference = ageRatingPreference,
                selectedPlatforms = selectedPlatforms,
                onboardingCompleted = true
            )
            res.onSuccess {
                _bannerMessage.value = "Kişisel zevk profilin güncellendi."
                refreshHomeCatalog()
            }.onFailure {
                _bannerMessage.value = "Tercihler kaydedilemedi: ${it.localizedMessage}"
            }
        }
    }

    fun updateSelectedPlatforms(platforms: List<String>) {
        viewModelScope.launch {
            firestoreRepo.updateSelectedPlatforms(currentUserId, platforms)
                .onSuccess { _bannerMessage.value = "İzleme platformların güncellendi." }
                .onFailure { _bannerMessage.value = "Platformlar kaydedilemedi: ${it.localizedMessage}" }
        }
    }

    fun searchExplore(query: String, typeFilter: MediaType?, genreFilter: String?) {
        viewModelScope.launch {
            _exploreResults.value = UiState.Loading
            try {
                val results = when {
                    query.isNotBlank() -> catalogRepo.searchCatalog(query, typeFilter)
                    !genreFilter.isNullOrBlank() -> catalogRepo.discoverByGenres(listOf(genreFilter), typeFilter)
                    else -> catalogRepo.getTrendingCatalog().filter { typeFilter == null || it.mediaType == typeFilter }
                }
                _exploreResults.value = UiState.Success(results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Explore search failed", e)
                _exploreResults.value = UiState.Error("Arama başarısız: ${e.localizedMessage}")
            }
        }
    }

    fun openDetail(mediaId: String, mediaType: MediaType) {
        viewModelScope.launch {
            _detailState.value = DetailUiState(detailState = UiState.Loading, aiAnalysisState = AiStreamState.Idle)
            try {
                val platforms = ((profileState.value as? UiState.Success)?.data?.selectedPlatforms).orEmpty()
                val detail = catalogRepo.getMediaDetail(mediaId, mediaType, platforms)
                _detailState.update { it.copy(detailState = UiState.Success(detail)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Detail load failed", e)
                _detailState.update {
                    it.copy(detailState = UiState.Error("İçerik detayı yüklenemedi: ${e.localizedMessage}"))
                }
            }
        }
    }

    private fun currentLibraryMap(): Map<String, LibraryEntry> {
        return ((libraryState.value as? UiState.Success)?.data.orEmpty()).associateBy { it.resolvedKey }
    }

    fun updateMediaLibraryState(
        detail: MediaDetail,
        watchStatus: WatchStatus? = null,
        favorite: Boolean? = null,
        reaction: ReactionType? = null,
        userRating: Int? = null,
        source: String = "MANUAL"
    ) {
        viewModelScope.launch {
            val item = detail.item
            val existing = currentLibraryMap()[item.compositeKey]
            val newStatus = watchStatus?.name ?: existing?.watchStatus ?: WatchStatus.NONE.name
            val newFavorite = favorite ?: existing?.favorite ?: false
            val newReaction = reaction?.name ?: existing?.reaction ?: ReactionType.NONE.name
            val newRating = userRating ?: existing?.userRating ?: 0

            val entry = (existing ?: LibraryEntry(
                userId = currentUserId,
                mediaId = item.mediaId,
                mediaType = item.mediaType.name,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                releaseYear = item.releaseYear,
                voteAverage = item.voteAverage,
                runtimeMinutes = item.runtimeMinutes,
                genres = item.genres,
                actors = detail.cast.take(10).map { it.name },
                directors = detail.directors.take(5),
                totalSeasons = detail.totalSeasons,
                totalEpisodes = detail.totalEpisodes,
                source = source
            )).copy(
                title = item.title,
                posterUrl = item.posterUrl ?: existing?.posterUrl,
                backdropUrl = item.backdropUrl ?: existing?.backdropUrl,
                genres = item.genres.ifEmpty { existing?.genres.orEmpty() },
                actors = detail.cast.take(10).map { it.name }.ifEmpty { existing?.actors.orEmpty() },
                directors = detail.directors.take(5).ifEmpty { existing?.directors.orEmpty() },
                totalSeasons = detail.totalSeasons.coerceAtLeast(existing?.totalSeasons ?: 0),
                totalEpisodes = detail.totalEpisodes.coerceAtLeast(existing?.totalEpisodes ?: 0),
                watchStatus = newStatus,
                favorite = newFavorite,
                reaction = newReaction,
                userRating = newRating
            )

            firestoreRepo.upsertLibraryEntry(currentUserId, entry)
                .onFailure { _bannerMessage.value = "Kayıt güncellenemedi: ${it.localizedMessage}" }
        }
    }

    fun updateMediaItemQuick(
        item: MediaItem,
        watchStatus: WatchStatus? = null,
        favorite: Boolean? = null,
        source: String = "MANUAL"
    ) {
        viewModelScope.launch {
            val existing = currentLibraryMap()[item.compositeKey]
            val entry = (existing ?: LibraryEntry(
                userId = currentUserId,
                mediaId = item.mediaId,
                mediaType = item.mediaType.name,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                releaseYear = item.releaseYear,
                voteAverage = item.voteAverage,
                runtimeMinutes = item.runtimeMinutes,
                genres = item.genres,
                source = source
            )).copy(
                watchStatus = watchStatus?.name ?: existing?.watchStatus ?: WatchStatus.WATCHLIST.name,
                favorite = favorite ?: existing?.favorite ?: false
            )
            firestoreRepo.upsertLibraryEntry(currentUserId, entry)
                .onSuccess { _bannerMessage.value = "${item.title} güncellendi." }
                .onFailure { _bannerMessage.value = "Hata: ${it.localizedMessage}" }
        }
    }

    fun toggleEpisodeWatched(detail: MediaDetail, seasonNumber: Int, episodeNumber: Int) {
        viewModelScope.launch {
            val item = detail.item
            val existing = currentLibraryMap()[item.compositeKey] ?: LibraryEntry(
                userId = currentUserId,
                mediaId = item.mediaId,
                mediaType = MediaType.TV.name,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                releaseYear = item.releaseYear,
                voteAverage = item.voteAverage,
                runtimeMinutes = item.runtimeMinutes,
                genres = item.genres,
                actors = detail.cast.take(10).map { it.name },
                directors = detail.directors.take(5),
                totalSeasons = detail.totalSeasons,
                totalEpisodes = detail.totalEpisodes
            )
            val epKey = "S${seasonNumber}E${episodeNumber}"
            val updatedKeys = existing.watchedEpisodeKeys.toMutableList()
            val added: Boolean
            if (epKey in updatedKeys) {
                updatedKeys.remove(epKey)
                added = false
            } else {
                updatedKeys.add(epKey)
                added = true
            }
            val totalEps = detail.totalEpisodes.coerceAtLeast(existing.totalEpisodes)
            val watchedSeasonsCount = updatedKeys.mapNotNull {
                it.substringAfter("S", "").substringBefore("E", "").toIntOrNull()
            }.distinct().size

            val newStatus = when {
                totalEps > 0 && updatedKeys.size >= totalEps -> WatchStatus.WATCHED.name
                updatedKeys.isNotEmpty() -> WatchStatus.WATCHING.name
                else -> existing.watchStatus
            }

            val updated = existing.copy(
                watchedEpisodeKeys = updatedKeys.take(500),
                watchedEpisodes = updatedKeys.size,
                watchedSeasons = watchedSeasonsCount,
                totalSeasons = detail.totalSeasons.coerceAtLeast(existing.totalSeasons),
                totalEpisodes = totalEps,
                lastWatchedSeason = if (added) seasonNumber else existing.lastWatchedSeason,
                lastWatchedEpisode = if (added) episodeNumber else existing.lastWatchedEpisode,
                watchStatus = newStatus
            )
            firestoreRepo.upsertLibraryEntry(currentUserId, updated)
        }
    }

    fun incrementNextEpisode(entry: LibraryEntry) {
        viewModelScope.launch {
            val nextSeason = if (entry.lastWatchedSeason <= 0) 1 else entry.lastWatchedSeason
            val nextEp = entry.lastWatchedEpisode + 1
            val epKey = "S${nextSeason}E${nextEp}"
            val keys = (entry.watchedEpisodeKeys + epKey).distinct().take(500)
            val completed = entry.totalEpisodes > 0 && keys.size >= entry.totalEpisodes
            val updated = entry.copy(
                watchedEpisodeKeys = keys,
                watchedEpisodes = keys.size,
                watchedSeasons = maxOf(entry.watchedSeasons, nextSeason),
                lastWatchedSeason = nextSeason,
                lastWatchedEpisode = nextEp,
                watchStatus = if (completed) WatchStatus.WATCHED.name else WatchStatus.WATCHING.name
            )
            firestoreRepo.upsertLibraryEntry(currentUserId, updated)
        }
    }

    fun askDetailAi(promptType: DetailAiPromptType, detail: MediaDetail) {
        viewModelScope.launch {
            _detailState.update {
                it.copy(
                    aiAnalysisState = AiStreamState.Loading,
                    activePromptTitle = promptType.buttonLabel
                )
            }
            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val library = (libraryState.value as? UiState.Success)?.data.orEmpty()
                val fullText = aiRepo.streamDetailAnalysis(promptType, detail, profile, library) { partial ->
                    _detailState.update { it.copy(aiAnalysisState = AiStreamState.Streaming(partial)) }
                }
                if (fullText.isNotBlank()) {
                    _detailState.update { it.copy(aiAnalysisState = AiStreamState.Success(fullText)) }
                } else {
                    _detailState.update { it.copy(aiAnalysisState = AiStreamState.Error("VEYRA AI boş yanıt döndürdü.")) }
                }
            } catch (e: TimeoutCancellationException) {
                _detailState.update {
                    it.copy(aiAnalysisState = AiStreamState.Error("Yanıt zaman aşımına uğradı. Lütfen tekrar deneyin."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Detail AI analysis failed", e)
                _detailState.update {
                    it.copy(aiAnalysisState = AiStreamState.Error(e.localizedMessage ?: "AI analizi başarısız."))
                }
            }
        }
    }

    fun openSmartPicker(multiMode: Boolean) {
        viewModelScope.launch {
            _smartPickerState.update { it.copy(isOpen = true, isMultiMode = multiMode, isLoading = true, showRejectReasonsFor = null) }
            val pool = (rawCatalog.value + rawGenreItems.value + rawNewReleases.value).distinctBy { it.compositeKey }
            val effectivePool = pool.ifEmpty { runCatching { catalogRepo.getTrendingCatalog() }.getOrDefault(emptyList()) }
            val profile = (profileState.value as? UiState.Success)?.data
            val library = (libraryState.value as? UiState.Success)?.data.orEmpty()
            val ranked = recommendationEngine.rankRecommendations(
                candidates = effectivePool,
                profile = profile,
                library = library,
                excludeMediaKeys = sessionDismissedKeys.value
            )
            _smartPickerState.update {
                it.copy(
                    isLoading = false,
                    singlePick = ranked.firstOrNull(),
                    multiPicks = ranked.take(6)
                )
            }
        }
    }

    fun closeSmartPicker() {
        _smartPickerState.update { it.copy(isOpen = false, showRejectReasonsFor = null) }
    }

    fun promptRejectReason(item: MediaItem) {
        _smartPickerState.update { it.copy(showRejectReasonsFor = item) }
    }

    fun submitRejectReason(item: MediaItem, reason: String) {
        viewModelScope.launch {
            sessionDismissedKeys.update { it + item.compositeKey }
            firestoreRepo.addRejectionReason(currentUserId, "${item.title}: $reason")
            _smartPickerState.update { it.copy(showRejectReasonsFor = null) }
            openSmartPicker(_smartPickerState.value.isMultiMode)
        }
    }

    // --- Watch History Import (4 Methods) ---
    fun searchForImport(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _importState.update { it.copy(isProcessing = true, errorMessage = null, statusMessage = "Katalogda aranıyor...") }
            try {
                val results = catalogRepo.searchCatalog(query).take(8)
                val existingKeys = currentLibraryMap().keys
                val candidates = results.map { item ->
                    val dup = item.compositeKey in existingKeys
                    ImportCandidate(
                        queryTitle = item.title,
                        matchedItem = item,
                        targetStatus = WatchStatus.WATCHED,
                        source = "MANUAL",
                        isDuplicate = dup,
                        isSelected = !dup
                    )
                }
                _importState.update {
                    it.copy(
                        isProcessing = false,
                        candidates = candidates,
                        statusMessage = if (candidates.isEmpty()) "Eşleşen içerik bulunamadı." else "${candidates.size} sonuç bulundu."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _importState.update { it.copy(isProcessing = false, errorMessage = "Arama hatası: ${e.localizedMessage}") }
            }
        }
    }

    fun recognizeFromBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _importState.update { it.copy(isProcessing = true, errorMessage = null, statusMessage = "Görsel VEYRA AI ile analiz ediliyor...") }
            try {
                val extracted = aiRepo.extractTitlesFromImage(bitmap)
                resolveExtractedTitles(extracted, source = "IMAGE_SCAN")
            } catch (e: TimeoutCancellationException) {
                _importState.update { it.copy(isProcessing = false, errorMessage = "Görsel tanıma zaman aşımına uğradı.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _importState.update { it.copy(isProcessing = false, errorMessage = "Görsel tanınamadı: ${e.localizedMessage}") }
            }
        }
    }

    fun recognizeFromText(rawText: String) {
        if (rawText.isBlank()) return
        viewModelScope.launch {
            _importState.update { it.copy(isProcessing = true, errorMessage = null, statusMessage = "Metindeki yapımlar ayıklanıyor...") }
            try {
                val extracted = aiRepo.extractTitlesFromText(rawText)
                resolveExtractedTitles(extracted, source = "TEXT_SCAN")
            } catch (e: TimeoutCancellationException) {
                _importState.update { it.copy(isProcessing = false, errorMessage = "Metin analizi zaman aşımına uğradı.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _importState.update { it.copy(isProcessing = false, errorMessage = "Metin çözümlenemedi: ${e.localizedMessage}") }
            }
        }
    }

    fun parseExportFile(fileName: String, content: String) {
        viewModelScope.launch {
            _importState.update { it.copy(isProcessing = true, errorMessage = null, statusMessage = "$fileName dosyası çözümleniyor...") }
            try {
                val extractedTitles = mutableListOf<Pair<String, MediaType>>()
                val trimmed = content.trim()
                if (fileName.endsWith(".json", true) || trimmed.startsWith("[") || trimmed.startsWith("{")) {
                    runCatching {
                        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
                        else JSONObject(trimmed).optJSONArray("items") ?: JSONObject(trimmed).optJSONArray("history") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i)
                            val title = obj?.optString("title")?.ifBlank { obj.optString("Title") }
                                ?: arr.optString(i)
                            if (title.isNotBlank()) extractedTitles += title to MediaType.MOVIE
                        }
                    }
                } else {
                    val lines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }
                    lines.drop(if (lines.firstOrNull()?.contains("Title", true) == true) 1 else 0)
                        .take(25)
                        .forEach { line ->
                            val firstCol = line.split(",", ";").firstOrNull()
                                ?.trim('"', ' ')
                                ?.substringBefore(":") // Netflix ViewingActivity "Show: Season 1: Ep"
                                ?.trim()
                            if (!firstCol.isNullOrBlank() && !firstCol.equals("Name", true)) {
                                val type = if (line.contains("Season", true) || line.contains("Episode", true)) {
                                    MediaType.TV
                                } else {
                                    MediaType.MOVIE
                                }
                                extractedTitles += firstCol to type
                            }
                        }
                }
                val finalTitles = if (extractedTitles.isNotEmpty()) {
                    extractedTitles.distinctBy { it.first.lowercase() }.take(15)
                } else {
                    aiRepo.extractTitlesFromText(content.take(4000))
                }
                resolveExtractedTitles(finalTitles, source = "EXPORT_IMPORT")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _importState.update { it.copy(isProcessing = false, errorMessage = "Dosya ayrıştırılamadı: ${e.localizedMessage}") }
            }
        }
    }

    private suspend fun resolveExtractedTitles(
        titles: List<Pair<String, MediaType>>,
        source: String
    ) {
        if (titles.isEmpty()) {
            _importState.update {
                it.copy(isProcessing = false, candidates = emptyList(), statusMessage = "Geçerli film veya dizi adı tespit edilemedi.")
            }
            return
        }
        val existingKeys = currentLibraryMap().keys
        val existingTitles = currentLibraryMap().values.map { it.title.lowercase() }.toSet()
        val candidates = titles.take(15).map { (title, hintedType) ->
            val match = runCatching {
                catalogRepo.searchCatalog(title, null).firstOrNull()
            }.getOrNull()
            val isDup = (match?.compositeKey in existingKeys) || (title.lowercase() in existingTitles)
            ImportCandidate(
                queryTitle = title,
                matchedItem = match ?: MediaItem(
                    mediaId = "manual_${title.lowercase().replace(Regex("[^a-z0-9]"), "_").take(40)}",
                    mediaType = hintedType,
                    title = title,
                    sourceProvider = "Kullanıcı Geçmişi"
                ),
                targetStatus = WatchStatus.WATCHED,
                source = source,
                isDuplicate = isDup,
                isSelected = !isDup
            )
        }
        _importState.update {
            it.copy(
                isProcessing = false,
                candidates = candidates,
                statusMessage = "${candidates.size} yapım tespit edildi. Onaylayıp kütüphanene kaydedebilirsin."
            )
        }
    }

    fun toggleImportCandidate(index: Int) {
        _importState.update { state ->
            val updated = state.candidates.mapIndexed { idx, c ->
                if (idx == index) c.copy(isSelected = !c.isSelected) else c
            }
            state.copy(candidates = updated)
        }
    }

    fun confirmImportCandidates() {
        val selected = _importState.value.candidates.filter { it.isSelected && it.matchedItem != null }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            _importState.update { it.copy(isProcessing = true) }
            var savedCount = 0
            selected.forEach { candidate ->
                val item = candidate.matchedItem ?: return@forEach
                val entry = LibraryEntry(
                    userId = currentUserId,
                    mediaId = item.mediaId,
                    mediaType = item.mediaType.name,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    backdropUrl = item.backdropUrl,
                    releaseYear = item.releaseYear,
                    voteAverage = item.voteAverage,
                    runtimeMinutes = item.runtimeMinutes,
                    genres = item.genres,
                    watchStatus = candidate.targetStatus.name,
                    source = candidate.source
                )
                firestoreRepo.upsertLibraryEntry(currentUserId, entry).onSuccess { savedCount++ }
            }
            _importState.update {
                it.copy(
                    isProcessing = false,
                    candidates = emptyList(),
                    statusMessage = "$savedCount içerik izleme geçmişine kaydedildi."
                )
            }
        }
    }

    // --- VEYRA AI Chat ---
    fun sendChatMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _chatStreamState.value = AiStreamState.Loading
            val historySnapshot = ((chatMessagesState.value as? UiState.Success)?.data).orEmpty()
            val userMsg = AiChatRecord(
                userId = currentUserId,
                role = ChatRole.USER.name,
                text = trimmed,
                actionStatus = ActionStatus.NONE.name
            )
            firestoreRepo.addChatMessage(currentUserId, userMsg)

            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val library = (libraryState.value as? UiState.Success)?.data.orEmpty()
                val activeCatalog = (rawCatalog.value + rawGenreItems.value + rawNewReleases.value)
                    .distinctBy { it.compositeKey }
                    .ifEmpty { LocalSampleCatalog.allItems }
                val rawReply = aiRepo.streamChatReply(
                    userMessage = trimmed,
                    chatHistory = historySnapshot,
                    profile = profile,
                    library = library,
                    catalogItems = activeCatalog
                ) { partial ->
                    _chatStreamState.value = AiStreamState.Streaming(partial)
                }
                val (cleanText, action) = aiRepo.parseSuggestedAction(rawReply)
                val actionJson = action?.let {
                    JSONObject().apply {
                        put("actionType", it.actionType)
                        put("title", it.title)
                        put("mediaType", it.mediaType.name)
                        put("reason", it.reason)
                    }.toString()
                }
                val modelMsg = AiChatRecord(
                    userId = currentUserId,
                    role = ChatRole.MODEL.name,
                    text = cleanText.ifBlank { "Senin için önerilerimi hazırladım." },
                    suggestedActionJson = actionJson,
                    actionStatus = if (action != null) ActionStatus.PENDING.name else ActionStatus.NONE.name
                )
                firestoreRepo.addChatMessage(currentUserId, modelMsg)
                _chatStreamState.value = AiStreamState.Idle
            } catch (e: TimeoutCancellationException) {
                _chatStreamState.value = AiStreamState.Error("VEYRA AI yanıtı zaman aşımına uğradı. Lütfen tekrar dene.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatStreamState.value = AiStreamState.Error(e.localizedMessage ?: "VEYRA AI yanıt üretemedi.")
            }
        }
    }

    fun approveChatAction(record: AiChatRecord, action: SuggestedLibraryAction) {
        viewModelScope.launch {
            val matched = runCatching {
                catalogRepo.searchCatalog(action.title, action.mediaType).firstOrNull()
            }.getOrNull() ?: MediaItem(
                mediaId = "ai_${action.title.lowercase().replace(Regex("[^a-z0-9]"), "_").take(40)}",
                mediaType = action.mediaType,
                title = action.title,
                sourceProvider = "VEYRA AI"
            )
            val status = when (action.actionType) {
                "MARK_WATCHED" -> WatchStatus.WATCHED
                else -> WatchStatus.WATCHLIST
            }
            val fav = action.actionType == "ADD_FAVORITE"
            val existing = currentLibraryMap()[matched.compositeKey]
            val entry = (existing ?: LibraryEntry(
                userId = currentUserId,
                mediaId = matched.mediaId,
                mediaType = matched.mediaType.name,
                title = matched.title,
                posterUrl = matched.posterUrl,
                backdropUrl = matched.backdropUrl,
                releaseYear = matched.releaseYear,
                voteAverage = matched.voteAverage,
                runtimeMinutes = matched.runtimeMinutes,
                genres = matched.genres,
                source = "VEYRA_AI"
            )).copy(
                watchStatus = status.name,
                favorite = fav || (existing?.favorite ?: false)
            )
            firestoreRepo.upsertLibraryEntry(currentUserId, entry)
            firestoreRepo.updateChatActionStatus(currentUserId, record.id, ActionStatus.APPROVED)
            _bannerMessage.value = "${matched.title} onayınızla kütüphaneye eklendi."
        }
    }

    fun dismissChatAction(record: AiChatRecord) {
        viewModelScope.launch {
            firestoreRepo.updateChatActionStatus(currentUserId, record.id, ActionStatus.DISMISSED)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            firestoreRepo.clearChatHistory(currentUserId)
        }
    }

    // --- Notifications ---
    fun updateNotificationSettings(
        context: Context,
        enabled: Boolean,
        dailyPick: Boolean,
        newSeason: Boolean
    ) {
        viewModelScope.launch {
            firestoreRepo.updateNotificationSettings(currentUserId, enabled, dailyPick, newSeason)
            if (enabled) {
                val daily = (homeFeedState.value as? UiState.Success)?.data?.dailyPick
                val title = "VEYRA Akıllı Bildirimleri Aktif"
                val body = daily?.let {
                    "Günün önerisi hazır: ${it.item.title} (%${it.matchPercent} uyum)"
                } ?: "Sevdiğin türlerde yeni içerikler ve sezon duyuruları için bildirimler açık."
                NotificationHelper.showSmartNotification(context, title, body)
                firestoreRepo.createNotification(
                    uid = currentUserId,
                    title = title,
                    body = body,
                    category = NotificationCategory.DAILY_PICK,
                    mediaId = daily?.item?.mediaId,
                    mediaType = daily?.item?.mediaType?.name
                )
            }
        }
    }

    fun triggerSmartNotificationDigest(context: Context) {
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data
            if (profile?.notificationsEnabled == false) return@launch
            val library = (libraryState.value as? UiState.Success)?.data.orEmpty()
            val daily = (homeFeedState.value as? UiState.Success)?.data?.dailyPick
            val watchingSeries = library.firstOrNull {
                it.mediaType == MediaType.TV.name && it.watchStatus == WatchStatus.WATCHING.name
            }

            if (daily != null) {
                val msg = "${daily.item.title} (%${daily.matchPercent} uyum): ${daily.reasons.firstOrNull().orEmpty()}"
                firestoreRepo.createNotification(
                    uid = currentUserId,
                    title = "Günün Kişisel Önerisi",
                    body = msg,
                    category = NotificationCategory.DAILY_PICK,
                    mediaId = daily.item.mediaId,
                    mediaType = daily.item.mediaType.name
                )
                NotificationHelper.showSmartNotification(context, "Günün Önerisi: ${daily.item.title}", msg, 101)
            }
            if (watchingSeries != null) {
                val msg = "${watchingSeries.title} dizisinde kaldığın yer: S${watchingSeries.lastWatchedSeason}E${watchingSeries.lastWatchedEpisode}. Yeni bölümleri kontrol et."
                firestoreRepo.createNotification(
                    uid = currentUserId,
                    title = "Dizi Takibi Hatırlatıcısı",
                    body = msg,
                    category = NotificationCategory.NEW_SEASON,
                    mediaId = watchingSeries.mediaId,
                    mediaType = MediaType.TV.name
                )
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(currentUserId, notificationId)
        }
    }

    // --- GitHub Releases Update Checker ---
    fun checkGithubUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            _updateState.update { it.copy(isChecking = true, errorMessage = null) }
            val result = githubRepo.checkLatestRelease()
            result.onSuccess { info ->
                _updateState.update {
                    it.copy(
                        isChecking = false,
                        releaseInfo = info,
                        showDialog = if (silent) info.isUpdateAvailable else true,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _updateState.update {
                    it.copy(
                        isChecking = false,
                        errorMessage = if (silent) null else "GitHub sürüm kontrolü yapılamadı (${err.localizedMessage ?: "Bağlantı veya depo bulunamadı"})."
                    )
                }
            }
        }
    }

    fun saveGithubRepo(owner: String, repo: String) {
        viewModelScope.launch {
            githubRepo.saveRepoConfig(owner, repo)
            checkGithubUpdates(silent = false)
        }
    }

    fun dismissUpdateDialog() {
        _updateState.update { it.copy(showDialog = false) }
    }
}
