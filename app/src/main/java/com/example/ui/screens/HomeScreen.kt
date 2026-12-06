package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.PlatformCatalog
import com.example.data.model.SmartRecommendation
import com.example.data.model.UserProfile
import com.example.data.model.WatchStatus
import com.example.ui.components.VeyraEmptyState
import com.example.ui.components.VeyraErrorState
import com.example.ui.components.VeyraLoadingState
import com.example.ui.components.VeyraPosterCard
import com.example.ui.components.VeyraPosterImage
import com.example.ui.components.VeyraSectionHeader
import com.example.ui.state.HomeFeedData
import com.example.ui.state.SmartPickerState
import com.example.ui.state.UiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraTertiary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import java.util.Locale

@Composable
fun HomeScreen(
    profile: UserProfile?,
    homeFeedState: UiState<HomeFeedData>,
    library: List<LibraryEntry>,
    unreadNotificationsCount: Int,
    smartPickerState: SmartPickerState,
    onOpenDetail: (String, MediaType) -> Unit,
    onQuickWatchlist: (MediaItem) -> Unit,
    onOpenSmartPicker: (multiMode: Boolean) -> Unit,
    onCloseSmartPicker: () -> Unit,
    onPromptReject: (MediaItem) -> Unit,
    onSubmitRejectReason: (MediaItem, String) -> Unit,
    onOpenImport: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRefresh: () -> Unit
) {
    val continueWatching = library.filter {
        it.watchStatus == WatchStatus.WATCHING.name || it.watchStatus == WatchStatus.WATCHLIST.name
    }.take(10)
    val recentlyWatched = library.filter { it.watchStatus == WatchStatus.WATCHED.name }.take(10)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VEYRA",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeyraPrimary,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "Merhaba, ${profile?.displayName?.substringBefore(" ") ?: "Sinefil"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onOpenImport,
                        modifier = Modifier.testTag("home_import_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "İzleme Geçmişi İçe Aktar",
                            tint = VeyraText
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(containerColor = VeyraPrimary, contentColor = VeyraBackground) {
                                        Text("$unreadNotificationsCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Bildirimler",
                                tint = VeyraText
                            )
                        }
                    }
                }
            }
        }

        // One-Tap Movie / Series Recommendation CTA Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onOpenSmartPicker(false) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VeyraPrimary,
                        contentColor = VeyraBackground
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(52.dp)
                        .testTag("one_tap_recommend_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tek Tuşla Öner", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenSmartPicker(true) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VeyraOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("multi_recommend_button")
                ) {
                    Icon(Icons.Rounded.ViewCarousel, contentDescription = null, tint = VeyraPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Çoklu Seçki", color = VeyraText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (homeFeedState) {
            is UiState.Loading -> {
                item { VeyraLoadingState("Kişisel sinema akışın yükleniyor...") }
            }

            is UiState.Error -> {
                item {
                    VeyraErrorState(
                        message = homeFeedState.message,
                        onRetry = onRefresh,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            is UiState.Success -> {
                val feed = homeFeedState.data

                if (feed.catalogStatus.isSampleCatalogActive) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VeyraSurface,
                            border = BorderStroke(1.dp, VeyraOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .testTag("home_catalog_status_banner")
                        ) {
                            Text(
                                text = if (feed.catalogStatus.isLiveKeylessActive) {
                                    "Test Kataloğu + Anahtarsız Canlı Katalog (TVMaze & iTunes) aktif • TMDB API ertelendi."
                                } else {
                                    "Geliştirme Test Kataloğu (Örnek Veri) aktif • TMDB API şimdilik devre dışı."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = VeyraTextMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Günün Önerisi Hero Card
                feed.dailyPick?.let { daily ->
                    item {
                        DailyPickHeroCard(
                            rec = daily,
                            onOpenDetail = { onOpenDetail(daily.item.mediaId, daily.item.mediaType) },
                            onAddWatchlist = { onQuickWatchlist(daily.item) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // İzlemeye Devam Et
                if (continueWatching.isNotEmpty()) {
                    item {
                        VeyraSectionHeader(
                            title = "İzlemeye Devam Et",
                            subtitle = "Yarım kalan dizilerin ve izleme listen",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(continueWatching, key = { it.resolvedKey }) { entry ->
                                ContinueWatchingCard(
                                    entry = entry,
                                    onClick = { onOpenDetail(entry.mediaId, MediaType.safeFrom(entry.mediaType)) }
                                )
                            }
                        }
                    }
                }

                // Sana Özel Öneriler
                if (feed.personalizedPicks.isNotEmpty()) {
                    item {
                        VeyraSectionHeader(
                            title = "Sana Özel Öneriler",
                            subtitle = "Zevk profilin ve puanlarına göre sıralandı",
                            actionLabel = "Tümü",
                            onActionClick = { onOpenSmartPicker(true) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(feed.personalizedPicks, key = { it.item.compositeKey }) { rec ->
                                VeyraPosterCard(
                                    item = rec.item,
                                    matchPercent = rec.matchPercent,
                                    onClick = { onOpenDetail(rec.item.mediaId, rec.item.mediaType) }
                                )
                            }
                        }
                    }
                }

                // Son İzlenenler
                if (recentlyWatched.isNotEmpty()) {
                    item {
                        VeyraSectionHeader(
                            title = "Son İzlenenler",
                            subtitle = "İzleme geçmişinden son yapımlar",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(recentlyWatched, key = { it.resolvedKey }) { entry ->
                                VeyraPosterCard(
                                    item = MediaItem(
                                        mediaId = entry.mediaId,
                                        mediaType = MediaType.safeFrom(entry.mediaType),
                                        title = entry.title,
                                        posterUrl = entry.posterUrl,
                                        releaseYear = entry.releaseYear,
                                        voteAverage = entry.voteAverage,
                                        genres = entry.genres
                                    ),
                                    onClick = { onOpenDetail(entry.mediaId, MediaType.safeFrom(entry.mediaType)) }
                                )
                            }
                        }
                    }
                } else {
                    item {
                        VeyraEmptyState(
                            title = "İzleme Geçmişin Henüz Boş",
                            description = "Afiş fotoğrafı yükleyerek, metin yapıştırarak veya arama yaparak izlediklerini ekle; önerilerin katlanarak akıllansın.",
                            actionLabel = "Geçmiş Ekle / İçe Aktar",
                            onAction = onOpenImport,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // Favori Türlerin
                if (feed.favoriteGenreItems.isNotEmpty()) {
                    item {
                        val favLabel = profile?.movieGenres?.take(2)?.joinToString(" & ").orEmpty()
                        VeyraSectionHeader(
                            title = "Favori Türlerin",
                            subtitle = if (favLabel.isNotBlank()) "$favLabel odağında öne çıkanlar" else "Sevdiğin türlerden seçkiler",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(feed.favoriteGenreItems, key = { it.compositeKey }) { item ->
                                VeyraPosterCard(
                                    item = item,
                                    onClick = { onOpenDetail(item.mediaId, item.mediaType) }
                                )
                            }
                        }
                    }
                }

                // Yeni Keşifler
                if (feed.trendingAll.isNotEmpty()) {
                    item {
                        VeyraSectionHeader(
                            title = "Yeni Keşifler",
                            subtitle = "Gündemdeki yüksek puanlı yapımlar",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(feed.trendingAll.reversed().take(12), key = { "disc_${it.compositeKey}" }) { item ->
                                VeyraPosterCard(
                                    item = item,
                                    onClick = { onOpenDetail(item.mediaId, item.mediaType) }
                                )
                            }
                        }
                    }
                }

                // Yeni Eklenen İçerikler
                if (feed.newReleases.isNotEmpty()) {
                    item {
                        VeyraSectionHeader(
                            title = "Yeni Eklenen İçerikler",
                            subtitle = "Güncel vizyon ve yeni yayınlar",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(feed.newReleases, key = { "new_${it.compositeKey}" }) { item ->
                                VeyraPosterCard(
                                    item = item,
                                    onClick = { onOpenDetail(item.mediaId, item.mediaType) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (smartPickerState.isOpen) {
        SmartPickerModal(
            state = smartPickerState,
            onDismiss = onCloseSmartPicker,
            onSwitchMode = onOpenSmartPicker,
            onOpenDetail = { item ->
                onCloseSmartPicker()
                onOpenDetail(item.mediaId, item.mediaType)
            },
            onAddWatchlist = onQuickWatchlist,
            onPromptReject = onPromptReject,
            onSubmitRejectReason = onSubmitRejectReason
        )
    }
}

@Composable
private fun DailyPickHeroCard(
    rec: SmartRecommendation,
    onOpenDetail: () -> Unit,
    onAddWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("daily_pick_card"),
        shape = RoundedCornerShape(24.dp),
        color = VeyraSurface,
        border = BorderStroke(1.dp, VeyraOutline)
    ) {
        Box(modifier = Modifier.height(265.dp)) {
            VeyraPosterImage(
                url = rec.item.backdropUrl ?: rec.item.posterUrl,
                contentDescription = rec.item.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to VeyraBackground.copy(alpha = 0.2f),
                            0.45f to VeyraBackground.copy(alpha = 0.72f),
                            1.0f to VeyraBackground.copy(alpha = 0.96f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VeyraPrimary
                    ) {
                        Text(
                            text = "GÜNÜN ÖNERİSİ • %${rec.matchPercent} UYUM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = VeyraBackground,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (rec.item.voteAverage > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VeyraBackground.copy(alpha = 0.8f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = VeyraTertiary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", rec.item.voteAverage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeyraText
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = rec.item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = rec.reasons.firstOrNull().orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenDetail,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VeyraPrimary,
                                contentColor = VeyraBackground
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("İncele")
                        }
                        OutlinedButton(
                            onClick = onAddWatchlist,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VeyraText.copy(alpha = 0.35f))
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, null, tint = VeyraText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Listeme Ekle", color = VeyraText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    entry: LibraryEntry,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(230.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = VeyraSurface,
        border = BorderStroke(1.dp, VeyraOutline)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VeyraPosterImage(
                url = entry.posterUrl,
                contentDescription = entry.title,
                modifier = Modifier
                    .size(width = 62.dp, height = 88.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = VeyraText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.mediaType == MediaType.TV.name && entry.totalEpisodes > 0) {
                    Text(
                        text = "S${entry.lastWatchedSeason.coerceAtLeast(1)}B${entry.lastWatchedEpisode} • ${entry.watchedEpisodes}/${entry.totalEpisodes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeyraPrimary
                    )
                    LinearProgressIndicator(
                        progress = { (entry.watchedEpisodes.toFloat() / entry.totalEpisodes.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = VeyraPrimary,
                        trackColor = VeyraSurfaceElevated
                    )
                } else {
                    Text(
                        text = WatchStatus.safeFrom(entry.watchStatus).labelTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraTextMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartPickerModal(
    state: SmartPickerState,
    onDismiss: () -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onAddWatchlist: (MediaItem) -> Unit,
    onPromptReject: (MediaItem) -> Unit,
    onSubmitRejectReason: (MediaItem, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeyraSurface,
        contentColor = VeyraText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.isMultiMode) "Kişisel Çoklu Öneri Seçkisi" else "Tek Tuşla Akıllı Öneri",
                    style = MaterialTheme.typography.titleLarge,
                    color = VeyraText
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = VeyraTextMuted)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSwitchMode(false) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, if (!state.isMultiMode) VeyraPrimary else VeyraOutline)
                ) {
                    Text("Tek Öneri", color = if (!state.isMultiMode) VeyraPrimary else VeyraTextMuted)
                }
                OutlinedButton(
                    onClick = { onSwitchMode(true) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, if (state.isMultiMode) VeyraPrimary else VeyraOutline)
                ) {
                    Text("Çoklu Öneri", color = if (state.isMultiMode) VeyraPrimary else VeyraTextMuted)
                }
            }

            if (state.showRejectReasonsFor != null) {
                val rejected = state.showRejectReasonsFor
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VeyraSurfaceElevated,
                    border = BorderStroke(1.dp, VeyraPrimary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${rejected.title} neden uygun değil?",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeyraText
                        )
                        Text(
                            text = "Seçimin sonraki önerileri ve VEYRA AI analizlerini iyileştirir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeyraTextMuted
                        )
                        PlatformCatalog.REJECTION_REASONS.forEach { reason ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VeyraSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSubmitRejectReason(rejected, reason) }
                            ) {
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VeyraText,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            } else if (state.isLoading) {
                VeyraLoadingState("Sana en uygun yapım hesaplanıyor...")
            } else if (!state.isMultiMode) {
                val pick = state.singlePick
                if (pick == null) {
                    Text("Şu an için yeni öneri bulunamadı.", color = VeyraTextMuted)
                } else {
                    SmartRecItemCard(
                        rec = pick,
                        onOpen = { onOpenDetail(pick.item) },
                        onWatchlist = { onAddWatchlist(pick.item) },
                        onReject = { onPromptReject(pick.item) }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.multiPicks, key = { it.item.compositeKey }) { rec ->
                        SmartRecItemCard(
                            rec = rec,
                            onOpen = { onOpenDetail(rec.item) },
                            onWatchlist = { onAddWatchlist(rec.item) },
                            onReject = { onPromptReject(rec.item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartRecItemCard(
    rec: SmartRecommendation,
    onOpen: () -> Unit,
    onWatchlist: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VeyraSurfaceElevated,
        border = BorderStroke(1.dp, VeyraOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VeyraPosterImage(
                    url = rec.item.posterUrl,
                    contentDescription = rec.item.title,
                    modifier = Modifier
                        .size(width = 76.dp, height = 110.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VeyraPrimaryContainer
                    ) {
                        Text(
                            text = "%${rec.matchPercent} Kişisel Uyum",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeyraPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(rec.item.title, style = MaterialTheme.typography.titleMedium, color = VeyraText)
                    Text(
                        text = rec.reasons.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraTextMuted
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Detay")
                }
                OutlinedButton(
                    onClick = onWatchlist,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Listeme Ekle", color = VeyraText)
                }
                IconButton(onClick = onReject) {
                    Icon(Icons.Rounded.ThumbDown, contentDescription = "Bana uygun değil", tint = VeyraTextMuted)
                }
            }
        }
    }
}

private val Int.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
