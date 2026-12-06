package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.VeyraFirestoreRepository
import com.example.data.firebase.signOut
import com.example.data.model.CatalogSourceStatus
import com.example.data.model.MediaType
import com.example.data.repository.GithubUpdateRepository
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.RecommendationEngine
import com.example.data.repository.VeyraAiRepository
import com.example.ui.components.VeyraErrorState
import com.example.ui.components.VeyraLoadingState
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GithubUpdateDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NotificationsBottomSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlatformSelectionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.VeyraSplashScreen
import com.example.ui.screens.WatchHistoryImportScreen
import com.example.ui.state.HomeFeedData
import com.example.ui.state.UiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import com.example.ui.viewmodel.VeyraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class VeyraTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Ana Sayfa", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Keşfet", Icons.Rounded.Explore, Icons.Outlined.Explore),
    LIBRARY("library", "Kütüphanem", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
    AI("ai", "VEYRA AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILE("profile", "Profil", Icons.Rounded.Person, Icons.Outlined.Person)
}

private const val ROUTE_DETAIL = "detail/{mediaType}/{mediaId}"
private const val ROUTE_IMPORT = "import"
private const val ROUTE_STATS = "stats"
private const val ROUTE_PLATFORMS = "platforms"

@Composable
fun VeyraApp() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (showSplash) {
        VeyraSplashScreen(onFinished = { showSplash = false })
        return
    }

    if (currentUser == null) {
        AuthScreen(
            onAuthSuccess = { signedInUser ->
                currentUser = signedInUser ?: Firebase.auth.currentUser
            }
        )
        return
    }

    val activeUid = currentUser!!.uid
    key(activeUid) {
        VeyraAuthenticatedContent(uid = activeUid)
    }
}

@Composable
private fun VeyraAuthenticatedContent(uid: String) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VeyraViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                VeyraViewModel(
                    currentUserId = uid,
                    firestoreRepo = VeyraFirestoreRepository(appContext),
                    catalogRepo = MediaCatalogRepository(),
                    aiRepo = VeyraAiRepository(),
                    recommendationEngine = RecommendationEngine(),
                    githubRepo = GithubUpdateRepository(appContext)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val homeFeedState by viewModel.homeFeedState.collectAsStateWithLifecycle()
    val exploreResults by viewModel.exploreResults.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val smartPickerState by viewModel.smartPickerState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val userStats by viewModel.userStats.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var isEditingOnboarding by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VeyraBackground)
            ) {
                VeyraLoadingState("VEYRA profilin senkronize ediliyor...")
            }
            return
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VeyraBackground)
                    .padding(24.dp)
            ) {
                VeyraErrorState(message = pState.message)
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile?.onboardingCompleted == false || isEditingOnboarding) {
                OnboardingScreen(
                    existingProfile = profile,
                    isEditingExisting = isEditingOnboarding,
                    onCancelEdit = { isEditingOnboarding = false },
                    onSavePreferences = { movieGenres, seriesGenres, twist, realism, pacing, actors, directors, ageRating, platforms ->
                        viewModel.savePreferences(
                            movieGenres = movieGenres,
                            seriesGenres = seriesGenres,
                            twistPreference = twist,
                            realismPreference = realism,
                            pacingPreference = pacing,
                            favoriteActors = actors,
                            favoriteDirectors = directors,
                            ageRatingPreference = ageRating,
                            selectedPlatforms = platforms
                        )
                        isEditingOnboarding = false
                    }
                )
                return
            }
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val library = (libraryState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelTab = VeyraTab.entries.any { it.route == currentRoute }

    fun openDetail(mediaId: String, mediaType: MediaType) {
        viewModel.openDetail(mediaId, mediaType)
        val encodedId = android.net.Uri.encode(mediaId)
        navController.navigate("detail/${mediaType.name}/$encodedId")
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = VeyraBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && isTopLevelTab) {
                    NavigationBar(containerColor = VeyraSurface) {
                        VeyraTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(VeyraTab.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VeyraPrimary,
                                    selectedTextColor = VeyraPrimary,
                                    indicatorColor = VeyraPrimaryContainer,
                                    unselectedIconColor = VeyraTextMuted,
                                    unselectedTextColor = VeyraTextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && isTopLevelTab) {
                    NavigationRail(containerColor = VeyraSurface) {
                        VeyraTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(VeyraTab.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VeyraPrimary,
                                    selectedTextColor = VeyraPrimary,
                                    indicatorColor = VeyraPrimaryContainer,
                                    unselectedIconColor = VeyraTextMuted,
                                    unselectedTextColor = VeyraTextMuted
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = VeyraTab.HOME.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(VeyraTab.HOME.route) {
                        HomeScreen(
                            profile = profile,
                            homeFeedState = homeFeedState,
                            library = library,
                            unreadNotificationsCount = unreadCount,
                            smartPickerState = smartPickerState,
                            onOpenDetail = ::openDetail,
                            onQuickWatchlist = { item ->
                                viewModel.updateMediaItemQuick(item, watchStatus = com.example.data.model.WatchStatus.WATCHLIST)
                            },
                            onOpenSmartPicker = { multi -> viewModel.openSmartPicker(multi) },
                            onCloseSmartPicker = { viewModel.closeSmartPicker() },
                            onPromptReject = { item -> viewModel.promptRejectReason(item) },
                            onSubmitRejectReason = { item, reason -> viewModel.submitRejectReason(item, reason) },
                            onOpenImport = { navController.navigate(ROUTE_IMPORT) },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onRefresh = { viewModel.refreshHomeCatalog() }
                        )
                    }

                    composable(VeyraTab.EXPLORE.route) {
                        ExploreScreen(
                            exploreResults = exploreResults,
                            onSearch = { q, type, genre -> viewModel.searchExplore(q, type, genre) },
                            onOpenDetail = ::openDetail,
                            onOpenMultiSmartPicker = { viewModel.openSmartPicker(true) }
                        )
                    }

                    composable(VeyraTab.LIBRARY.route) {
                        LibraryScreen(
                            libraryState = libraryState,
                            onOpenDetail = ::openDetail,
                            onIncrementEpisode = { entry -> viewModel.incrementNextEpisode(entry) },
                            onOpenImport = { navController.navigate(ROUTE_IMPORT) },
                            onOpenStats = { navController.navigate(ROUTE_STATS) }
                        )
                    }

                    composable(VeyraTab.AI.route) {
                        AiChatScreen(
                            chatMessagesState = chatMessagesState,
                            streamState = chatStreamState,
                            onSendMessage = { msg -> viewModel.sendChatMessage(msg) },
                            onApproveAction = { rec, act -> viewModel.approveChatAction(rec, act) },
                            onDismissAction = { rec -> viewModel.dismissChatAction(rec) },
                            onClearChat = { viewModel.clearChatHistory() }
                        )
                    }

                    composable(VeyraTab.PROFILE.route) {
                        val catalogStatus = (homeFeedState as? UiState.Success<HomeFeedData>)?.data?.catalogStatus
                            ?: CatalogSourceStatus(
                                activeProviders = listOf("VEYRA Örnek Test Kataloğu"),
                                deferredProviders = listOf("TMDB (Şu An Devre Dışı)"),
                                isSampleCatalogActive = true,
                                isLiveKeylessActive = false
                            )
                        ProfileScreen(
                            profile = profile,
                            stats = userStats,
                            catalogStatus = catalogStatus,
                            updateState = updateState,
                            unreadNotificationsCount = unreadCount,
                            onEditPreferences = { isEditingOnboarding = true },
                            onOpenPlatformSelection = { navController.navigate(ROUTE_PLATFORMS) },
                            onOpenStats = { navController.navigate(ROUTE_STATS) },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onUpdateNotifications = { enabled, daily, season ->
                                viewModel.updateNotificationSettings(appContext, enabled, daily, season)
                            },
                            onTriggerNotificationDigest = { viewModel.triggerSmartNotificationDigest(appContext) },
                            onCheckGithubUpdates = { viewModel.checkGithubUpdates(silent = false) },
                            onSaveGithubRepo = { owner, repo -> viewModel.saveGithubRepo(owner, repo) },
                            onOpenUpdateDialog = {
                                if (updateState.releaseInfo != null) {
                                    viewModel.checkGithubUpdates(silent = false)
                                }
                            },
                            onSignOut = {
                                signOut(credentialManager, scope)
                            }
                        )
                    }

                    composable(
                        route = ROUTE_DETAIL,
                        arguments = listOf(
                            navArgument("mediaType") { type = NavType.StringType },
                            navArgument("mediaId") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val typeArg = MediaType.safeFrom(entry.arguments?.getString("mediaType"))
                        val idArg = android.net.Uri.decode(entry.arguments?.getString("mediaId").orEmpty())
                        val matchingLibEntry = (detailState.detailState as? UiState.Success)?.data?.item?.compositeKey?.let { key ->
                            library.firstOrNull { it.resolvedKey == key }
                        }
                        DetailScreen(
                            detailUiState = detailState,
                            libraryEntry = matchingLibEntry,
                            userSelectedPlatforms = profile?.selectedPlatforms.orEmpty(),
                            onBack = { navController.popBackStack() },
                            onRetry = { viewModel.openDetail(idArg, typeArg) },
                            onOpenOtherDetail = ::openDetail,
                            onOpenPlatformsManager = { navController.navigate(ROUTE_PLATFORMS) },
                            onUpdateLibrary = { detail, status, fav, reaction, rating ->
                                viewModel.updateMediaLibraryState(detail, status, fav, reaction, rating)
                            },
                            onToggleEpisode = { detail, seasonNum, epNum ->
                                viewModel.toggleEpisodeWatched(detail, seasonNum, epNum)
                            },
                            onAskAi = { promptType, detail ->
                                viewModel.askDetailAi(promptType, detail)
                            }
                        )
                    }

                    composable(ROUTE_IMPORT) {
                        WatchHistoryImportScreen(
                            importState = importState,
                            onBack = { navController.popBackStack() },
                            onSearchManual = { q -> viewModel.searchForImport(q) },
                            onRecognizeBitmap = { bmp -> viewModel.recognizeFromBitmap(bmp) },
                            onRecognizeText = { txt -> viewModel.recognizeFromText(txt) },
                            onParseExportFile = { name, content -> viewModel.parseExportFile(name, content) },
                            onToggleCandidate = { idx -> viewModel.toggleImportCandidate(idx) },
                            onConfirmSave = { viewModel.confirmImportCandidates() }
                        )
                    }

                    composable(ROUTE_STATS) {
                        StatsScreen(
                            stats = userStats,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_PLATFORMS) {
                        PlatformSelectionScreen(
                            selectedPlatforms = profile?.selectedPlatforms.orEmpty(),
                            onSavePlatforms = { selected -> viewModel.updateSelectedPlatforms(selected) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = notifications,
            onDismiss = { showNotificationsSheet = false },
            onMarkRead = { id -> viewModel.markNotificationRead(id) },
            onOpenMedia = ::openDetail,
            onTriggerDigest = { viewModel.triggerSmartNotificationDigest(appContext) }
        )
    }

    val releaseInfo = updateState.releaseInfo
    if (updateState.showDialog && releaseInfo != null) {
        GithubUpdateDialog(
            releaseInfo = releaseInfo,
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }
}
