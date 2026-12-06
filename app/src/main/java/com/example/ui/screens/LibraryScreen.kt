package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaType
import com.example.data.model.WatchStatus
import com.example.ui.components.VeyraEmptyState
import com.example.ui.components.VeyraErrorState
import com.example.ui.components.VeyraLoadingState
import com.example.ui.components.VeyraPosterImage
import com.example.ui.state.UiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraError
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraTertiary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted

@Composable
fun LibraryScreen(
    libraryState: UiState<List<LibraryEntry>>,
    onOpenDetail: (String, MediaType) -> Unit,
    onIncrementEpisode: (LibraryEntry) -> Unit,
    onOpenImport: () -> Unit,
    onOpenStats: () -> Unit
) {
    val tabs = listOf(
        "İzlediklerim",
        "İzleme Listem",
        "Favorilerim",
        "Yarım Bıraktıklarım",
        "Puanladıklarım"
    )
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kütüphanem",
                style = MaterialTheme.typography.headlineMedium,
                color = VeyraText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onOpenStats, modifier = Modifier.testTag("library_stats_button")) {
                    Icon(Icons.Rounded.BarChart, contentDescription = "İstatistikler", tint = VeyraPrimary)
                }
                Button(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("library_import_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Geçmiş Ekle")
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = VeyraBackground,
            contentColor = VeyraPrimary,
            edgePadding = 16.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == idx) VeyraPrimary else VeyraTextMuted
                        )
                    }
                )
            }
        }

        when (libraryState) {
            is UiState.Loading -> VeyraLoadingState("Kütüphanen senkronize ediliyor...")
            is UiState.Error -> VeyraErrorState(
                message = libraryState.message,
                modifier = Modifier.padding(20.dp)
            )
            is UiState.Success -> {
                val all = libraryState.data
                val filtered = when (selectedTab) {
                    0 -> all.filter { it.watchStatus == WatchStatus.WATCHED.name || it.watchStatus == WatchStatus.WATCHING.name }
                    1 -> all.filter { it.watchStatus == WatchStatus.WATCHLIST.name }
                    2 -> all.filter { it.favorite }
                    3 -> all.filter { it.watchStatus == WatchStatus.DROPPED.name }
                    else -> all.filter { it.userRating > 0 }.sortedByDescending { it.userRating }
                }

                if (filtered.isEmpty()) {
                    VeyraEmptyState(
                        title = "${tabs[selectedTab]} Boş",
                        description = "İzlediğin veya izlemek istediğin yapımları arama, fotoğraf tanıma ya da dosya içe aktarma ile kolayca ekleyebilirsin.",
                        actionLabel = "İçerik Ekle",
                        onAction = onOpenImport,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.resolvedKey }) { entry ->
                            LibraryItemCard(
                                entry = entry,
                                onClick = { onOpenDetail(entry.mediaId, MediaType.safeFrom(entry.mediaType)) },
                                onIncrementEpisode = { onIncrementEpisode(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryItemCard(
    entry: LibraryEntry,
    onClick: () -> Unit,
    onIncrementEpisode: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VeyraSurface,
        border = BorderStroke(1.dp, VeyraOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VeyraPosterImage(
                url = entry.posterUrl,
                contentDescription = entry.title,
                modifier = Modifier
                    .size(width = 68.dp, height = 98.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VeyraText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (entry.favorite) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "Favori", tint = VeyraError, modifier = Modifier.size(16.dp))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = VeyraPrimaryContainer) {
                        Text(
                            text = WatchStatus.safeFrom(entry.watchStatus).labelTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = VeyraPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (entry.userRating > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, null, tint = VeyraTertiary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("${entry.userRating}/10", style = MaterialTheme.typography.labelSmall, color = VeyraText)
                        }
                    }
                }

                if (entry.mediaType == MediaType.TV.name) {
                    val total = entry.totalEpisodes.coerceAtLeast(1)
                    val progress = (entry.watchedEpisodes.toFloat() / total).coerceIn(0f, 1f)
                    Text(
                        text = "Kaldığın yer: S${entry.lastWatchedSeason.coerceAtLeast(1)}E${entry.lastWatchedEpisode} • ${entry.watchedSeasons} Sezon / ${entry.watchedEpisodes} Bölüm",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraTextMuted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = VeyraPrimary,
                            trackColor = VeyraSurfaceElevated
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VeyraSurfaceElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onIncrementEpisode)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Bölüm artır", tint = VeyraPrimary, modifier = Modifier.size(14.dp))
                                Text("1 Bölüm", style = MaterialTheme.typography.labelSmall, color = VeyraPrimary)
                            }
                        }
                    }
                } else if (entry.genres.isNotEmpty()) {
                    Text(
                        text = entry.genres.take(3).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraTextMuted
                    )
                }
            }
        }
    }
}
