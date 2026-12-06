package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaDetail
import com.example.data.model.MediaType
import com.example.data.model.ReactionType
import com.example.data.model.WatchProviderInfo
import com.example.data.model.WatchStatus
import com.example.data.repository.DetailAiPromptType
import com.example.ui.components.VeyraErrorState
import com.example.ui.components.VeyraLoadingState
import com.example.ui.components.VeyraPosterCard
import com.example.ui.components.VeyraPosterImage
import com.example.ui.state.AiStreamState
import com.example.ui.state.DetailUiState
import com.example.ui.state.UiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraError
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSuccess
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraTertiary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    detailUiState: DetailUiState,
    libraryEntry: LibraryEntry?,
    userSelectedPlatforms: List<String> = emptyList(),
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenOtherDetail: (String, MediaType) -> Unit,
    onOpenPlatformsManager: () -> Unit = {},
    onUpdateLibrary: (
        detail: MediaDetail,
        watchStatus: WatchStatus?,
        favorite: Boolean?,
        reaction: ReactionType?,
        userRating: Int?
    ) -> Unit,
    onToggleEpisode: (MediaDetail, Int, Int) -> Unit,
    onAskAi: (DetailAiPromptType, MediaDetail) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showProvidersSheet by remember { mutableStateOf(false) }
    var providersSheetMode by remember { mutableStateOf("WATCH") }
    var selectedSeasonIndex by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
    ) {
        when (val state = detailUiState.detailState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = VeyraText)
                    }
                    VeyraLoadingState("Yapım detayları yükleniyor...")
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(20.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = VeyraText)
                    }
                    VeyraErrorState(message = state.message, onRetry = onRetry)
                }
            }

            is UiState.Success -> {
                val detail = state.data
                val item = detail.item
                val currentStatus = WatchStatus.safeFrom(libraryEntry?.watchStatus)
                val isFavorite = libraryEntry?.favorite == true
                val currentReaction = ReactionType.safeFrom(libraryEntry?.reaction)
                val currentRating = libraryEntry?.userRating ?: 0
                val watchedKeys = libraryEntry?.watchedEpisodeKeys.orEmpty().toSet()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Backdrop + Poster Header
                    item {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            VeyraPosterImage(
                                url = item.backdropUrl ?: item.posterUrl,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to VeyraBackground.copy(alpha = 0.45f),
                                            0.55f to VeyraBackground.copy(alpha = 0.78f),
                                            1.0f to VeyraBackground
                                        )
                                    )
                            )
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .padding(12.dp)
                                    .clip(CircleShape)
                                    .background(VeyraBackground.copy(alpha = 0.65f))
                                    .testTag("detail_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = VeyraText)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 150.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                VeyraPosterImage(
                                    url = item.posterUrl,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .size(width = 112.dp, height = 164.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = VeyraText,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(item.mediaType.labelTr)
                                            if (item.releaseYear > 0) append(" • ${item.releaseYear}")
                                            if (item.runtimeMinutes > 0) append(" • ${item.runtimeMinutes} dk")
                                            if (item.ageRating.isNotBlank()) append(" • ${item.ageRating}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VeyraTextMuted
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (item.voteAverage > 0.0) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = VeyraSurfaceElevated
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.Star, null, tint = VeyraTertiary, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Puan ${String.format(Locale.US, "%.1f", item.voteAverage)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = VeyraText
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = VeyraPrimaryContainer
                                        ) {
                                            Text(
                                                text = item.sourceProvider,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeyraPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (item.isSampleData) {
                        item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = VeyraSurfaceElevated,
                                        border = BorderStroke(1.dp, VeyraPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                            .testTag("detail_sample_notice")
                                    ) {
                                        Text(
                                            text = "Örnek Test Verisi • Geliştirme ve arayüz testi için yerel katalogdan yüklendi (Gerçek IMDb/TMDB verisi değildir).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VeyraPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                    // Genres
                    if (item.genres.isNotEmpty()) {
                        item {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item.genres.forEach { genre ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VeyraSurface,
                                        border = BorderStroke(1.dp, VeyraOutline)
                                    ) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VeyraTextMuted,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Watch / Trailer / Download Options Bar
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        providersSheetMode = "WATCH"
                                        showProvidersSheet = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VeyraPrimary,
                                        contentColor = VeyraBackground
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("where_to_watch_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("İzle / Nerede?")
                                }
                                OutlinedButton(
                                    onClick = {
                                        providersSheetMode = "DOWNLOAD"
                                        showProvidersSheet = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, VeyraOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("download_options_button")
                                ) {
                                    Icon(Icons.Rounded.Download, null, tint = VeyraPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("İndirme Seçenekleri", color = VeyraText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (!detail.trailerUrl.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(detail.trailerUrl)))
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, VeyraOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = VeyraTextMuted, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Fragmanı Aç", color = VeyraText)
                                }
                            }
                        }
                    }

                    // Library Status, Favorite, Like/Dislike, 1-10 Rating
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = VeyraSurface,
                            border = BorderStroke(1.dp, VeyraOutline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Kütüphane ve Değerlendirme", style = MaterialTheme.typography.titleMedium, color = VeyraText)

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val statusOptions = listOf(
                                        WatchStatus.WATCHLIST to "İzleme Listem",
                                        WatchStatus.WATCHED to "İzledim",
                                        WatchStatus.WATCHING to "İzliyorum",
                                        WatchStatus.DROPPED to "Yarım Bıraktım",
                                        WatchStatus.NONE to "İzlemedim"
                                    )
                                    statusOptions.forEach { (status, label) ->
                                        val selected = currentStatus == status
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onUpdateLibrary(detail, status, null, null, null) },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = VeyraPrimaryContainer,
                                                selectedLabelColor = VeyraText
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onUpdateLibrary(detail, null, !isFavorite, null, null) },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(1.dp, if (isFavorite) VeyraError else VeyraOutline)
                                    ) {
                                        Icon(
                                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            null,
                                            tint = if (isFavorite) VeyraError else VeyraTextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isFavorite) "Favoride" else "Favori", color = VeyraText)
                                    }

                                    IconButton(
                                        onClick = {
                                            val next = if (currentReaction == ReactionType.LIKE) ReactionType.NONE else ReactionType.LIKE
                                            onUpdateLibrary(detail, null, null, next, null)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ThumbUp,
                                            contentDescription = "Beğen",
                                            tint = if (currentReaction == ReactionType.LIKE) VeyraSuccess else VeyraTextMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = if (currentReaction == ReactionType.DISLIKE) ReactionType.NONE else ReactionType.DISLIKE
                                            onUpdateLibrary(detail, null, null, next, null)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ThumbDown,
                                            contentDescription = "Beğenme",
                                            tint = if (currentReaction == ReactionType.DISLIKE) VeyraError else VeyraTextMuted
                                        )
                                    }
                                }

                                Text(
                                    text = if (currentRating > 0) "Senin Puanın: $currentRating / 10" else "10 Üzerinden Puanla",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VeyraPrimary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items((1..10).toList()) { score ->
                                        val active = score == currentRating
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) VeyraPrimary else VeyraSurfaceElevated,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val nextScore = if (active) 0 else score
                                                    onUpdateLibrary(detail, null, null, null, nextScore)
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$score",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) VeyraBackground else VeyraText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Synopsis + Director + Cast
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Spoilersız Konu Özeti", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                            Text(item.overview, style = MaterialTheme.typography.bodyMedium, color = VeyraTextMuted)

                            if (detail.directors.isNotEmpty()) {
                                Text(
                                    text = "Yönetmen / Yaratıcı: ${detail.directors.joinToString(", ")}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VeyraSecondaryText()
                                )
                            }
                        }
                    }

                    if (detail.cast.isNotEmpty()) {
                        item {
                            Text(
                                text = "Oyuncular",
                                style = MaterialTheme.typography.titleMedium,
                                color = VeyraText,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(detail.cast) { member ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = VeyraSurface,
                                        border = BorderStroke(1.dp, VeyraOutline),
                                        modifier = Modifier.width(132.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = VeyraText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (member.character.isNotBlank()) {
                                                Text(
                                                    text = member.character,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = VeyraTextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // VEYRA AI Detail Features
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = VeyraSurface,
                            border = BorderStroke(1.dp, VeyraPrimary.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = VeyraPrimary)
                                    Text("VEYRA AI İle Analiz Et", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DetailAiPromptType.entries.forEach { promptType ->
                                        AssistChip(
                                            onClick = { onAskAi(promptType, detail) },
                                            label = { Text(promptType.buttonLabel) }
                                        )
                                    }
                                }

                                when (val aiState = detailUiState.aiAnalysisState) {
                                    is AiStreamState.Idle -> Unit
                                    is AiStreamState.Loading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VeyraPrimary)
                                            Text("${detailUiState.activePromptTitle} analiz ediliyor...", style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                                        }
                                    }
                                    is AiStreamState.Streaming -> {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = VeyraSurfaceElevated
                                        ) {
                                            Text(
                                                text = aiState.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = VeyraText,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                    is AiStreamState.Success -> {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = VeyraSurfaceElevated
                                        ) {
                                            Text(
                                                text = aiState.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = VeyraText,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                    is AiStreamState.Error -> {
                                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = VeyraError)
                                    }
                                }
                            }
                        }
                    }

                    // TV Seasons & Episodes Tracker
                    if (detail.seasons.isNotEmpty()) {
                        item {
                            val safeIdx = selectedSeasonIndex.coerceIn(0, detail.seasons.lastIndex)
                            val activeSeason = detail.seasons[safeIdx]
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Tv, null, tint = VeyraPrimary)
                                    Text(
                                        text = "Sezonlar ve Bölümler (${detail.totalSeasons} Sezon • ${detail.totalEpisodes} Bölüm)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VeyraText
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(detail.seasons.indices.toList()) { idx ->
                                        val s = detail.seasons[idx]
                                        FilterChip(
                                            selected = idx == safeIdx,
                                            onClick = { selectedSeasonIndex = idx },
                                            label = { Text(s.name) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = VeyraPrimaryContainer,
                                                selectedLabelColor = VeyraText
                                            )
                                        )
                                    }
                                }
                                activeSeason.episodes.forEach { ep ->
                                    val isWatched = ep.key in watchedKeys
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = VeyraSurface,
                                        border = BorderStroke(1.dp, if (isWatched) VeyraPrimary else VeyraOutline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onToggleEpisode(detail, ep.seasonNumber, ep.episodeNumber) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isWatched) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = if (isWatched) "İzlendi" else "İzlenmedi",
                                                tint = if (isWatched) VeyraPrimary else VeyraTextMuted
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${ep.key} • ${ep.name}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = VeyraText
                                                )
                                                if (ep.overview.isNotBlank()) {
                                                    Text(
                                                        text = ep.overview,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = VeyraTextMuted,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Similar Items
                    if (detail.similarItems.isNotEmpty()) {
                        item {
                            Text(
                                text = "Benzer Yapımlar",
                                style = MaterialTheme.typography.titleMedium,
                                color = VeyraText,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(detail.similarItems, key = { it.compositeKey }) { sim ->
                                    VeyraPosterCard(
                                        item = sim,
                                        onClick = { onOpenOtherDetail(sim.mediaId, sim.mediaType) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showProvidersSheet) {
                    ProvidersBottomSheet(
                        title = item.title,
                        mode = providersSheetMode,
                        providers = detail.watchProviders,
                        userSelectedPlatforms = userSelectedPlatforms,
                        onOpenPlatformsManager = {
                            showProvidersSheet = false
                            onOpenPlatformsManager()
                        },
                        onDismiss = { showProvidersSheet = false },
                        onOpenProvider = { url ->
                            if (url.startsWith("https://")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VeyraSecondaryText(): Color = VeyraPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProvidersBottomSheet(
    title: String,
    mode: String,
    providers: List<WatchProviderInfo>,
    userSelectedPlatforms: List<String>,
    onOpenPlatformsManager: () -> Unit,
    onDismiss: () -> Unit,
    onOpenProvider: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Enforce rule: Do NOT show unverified platform links to the user.
    val verifiedProviders = providers.filter { it.isVerified }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (mode == "DOWNLOAD") "$title — Resmî İndirme Seçenekleri" else "$title — Doğrulanmış Platformlar",
                style = MaterialTheme.typography.titleLarge,
                color = VeyraText
            )

            if (verifiedProviders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VeyraSurfaceElevated,
                    border = BorderStroke(1.dp, VeyraOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Doğrulanmış Platform Bağlantısı Mevcut Değil",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeyraPrimary
                        )
                        Text(
                            text = "VEYRA, doğrulanmamış veya tahmini izleme/indirme bağlantılarını göstermez. TMDB Watch Providers veya yetkili bir katalog sağlayıcısı bağlandığında bu yapım için doğrulanmış platformlar burada listelenecektir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeyraTextMuted
                        )
                        if (userSelectedPlatforms.isNotEmpty()) {
                            Text(
                                text = "Seçili Platformların: ${userSelectedPlatforms.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeyraText
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenPlatformsManager,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Platform Seçimlerini Yönet", color = VeyraPrimary)
                }
            } else {
                Text(
                    text = if (mode == "DOWNLOAD") {
                        "İçeriğin bulunduğu doğrulanmış ve yetkili platformu seçin. İlgili uygulama/sayfa açıldığında platformun kendi çevrimdışı indirme özelliğini kullanabilirsiniz."
                    } else {
                        "Yalnızca resmî kaynaklardan doğrulanmış izleme ve kiralama bağlantıları listelenir:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VeyraTextMuted
                )

                verifiedProviders.forEach { provider ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VeyraSurfaceElevated,
                        border = BorderStroke(1.dp, VeyraOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenProvider(provider.deepLinkUrl) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(provider.name, style = MaterialTheme.typography.titleSmall, color = VeyraText)
                                    Surface(shape = RoundedCornerShape(6.dp), color = VeyraPrimaryContainer) {
                                        Text(
                                            text = provider.verificationSource.ifBlank { provider.category.labelTr },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeyraPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = provider.downloadNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VeyraTextMuted
                                )
                            }
                            Icon(
                                imageVector = if (mode == "DOWNLOAD" && provider.supportsOfflineDownload) {
                                    Icons.Rounded.Download
                                } else {
                                    Icons.AutoMirrored.Rounded.OpenInNew
                                },
                                contentDescription = "Platformu Aç",
                                tint = VeyraPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
