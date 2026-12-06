package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.PlatformCatalog
import com.example.ui.components.VeyraEmptyState
import com.example.ui.components.VeyraErrorState
import com.example.ui.components.VeyraLoadingState
import com.example.ui.components.VeyraPosterCard
import com.example.ui.components.VeyraSectionHeader
import com.example.ui.state.UiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted

@Composable
fun ExploreScreen(
    exploreResults: UiState<List<MediaItem>>,
    onSearch: (query: String, typeFilter: MediaType?, genreFilter: String?) -> Unit,
    onOpenDetail: (String, MediaType) -> Unit,
    onOpenMultiSmartPicker: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<MediaType?>(null) }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    val allGenres = remember {
        (PlatformCatalog.MOVIE_GENRES + PlatformCatalog.SERIES_GENRES).distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Keşfet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VeyraText
                )
                OutlinedButton(
                    onClick = onOpenMultiSmartPicker,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = VeyraPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Akıllı Seçki", color = VeyraText)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isBlank()) onSearch("", selectedType, selectedGenre)
                },
                placeholder = { Text("Film, dizi, oyuncu veya yönetmen ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VeyraPrimary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            onSearch("", selectedType, selectedGenre)
                        }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboard?.hide()
                        onSearch(query, selectedType, selectedGenre)
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = {
                        selectedType = null
                        onSearch(query, null, selectedGenre)
                    },
                    label = { Text("Tümü") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeyraPrimaryContainer,
                        selectedLabelColor = VeyraText
                    )
                )
                FilterChip(
                    selected = selectedType == MediaType.MOVIE,
                    onClick = {
                        selectedType = MediaType.MOVIE
                        onSearch(query, MediaType.MOVIE, selectedGenre)
                    },
                    label = { Text("Filmler") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeyraPrimaryContainer,
                        selectedLabelColor = VeyraText
                    )
                )
                FilterChip(
                    selected = selectedType == MediaType.TV,
                    onClick = {
                        selectedType = MediaType.TV
                        onSearch(query, MediaType.TV, selectedGenre)
                    },
                    label = { Text("Diziler") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeyraPrimaryContainer,
                        selectedLabelColor = VeyraText
                    )
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allGenres) { genre ->
                val isSelected = selectedGenre == genre
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val nextGenre = if (isSelected) null else genre
                        selectedGenre = nextGenre
                        onSearch(query, selectedType, nextGenre)
                    },
                    label = { Text(genre) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeyraPrimaryContainer,
                        selectedLabelColor = VeyraText
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (exploreResults) {
            is UiState.Loading -> VeyraLoadingState("Katalog taranıyor...")
            is UiState.Error -> VeyraErrorState(
                message = exploreResults.message,
                onRetry = { onSearch(query, selectedType, selectedGenre) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            is UiState.Success -> {
                val items = exploreResults.data
                if (items.isEmpty()) {
                    VeyraEmptyState(
                        title = "Sonuç Bulunamadı",
                        description = "Farklı bir başlık veya tür filtresi deneyebilirsin. TMDB devre dışı olduğu için sonuçlar Test Kataloğu ve anahtarsız kaynaklardan getirilir.",
                        modifier = Modifier.padding(20.dp)
                    )
                } else if (selectedType == null) {
                    val movies = items.filter { it.mediaType == MediaType.MOVIE }
                    val series = items.filter { it.mediaType == MediaType.TV }
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("explore_results_list")
                    ) {
                        if (items.any { it.isSampleData }) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = VeyraSurface,
                                    border = BorderStroke(1.dp, VeyraOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Text(
                                        text = "\"TEST VERİSİ\" etiketli içerikler geçici örnek katalogdur; diğer içerikler anahtarsız canlı API'lerden alınır.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeyraTextMuted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        if (movies.isNotEmpty()) {
                            item {
                                VeyraSectionHeader(
                                    title = "Filmler (${movies.size})",
                                    subtitle = "Film kategorisindeki yapımlar",
                                    actionLabel = "Tümünü Gör",
                                    onActionClick = {
                                        selectedType = MediaType.MOVIE
                                        onSearch(query, MediaType.MOVIE, selectedGenre)
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp)
                                        .testTag("explore_movies_section_header")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(movies, key = { it.compositeKey }) { item ->
                                        VeyraPosterCard(
                                            item = item,
                                            onClick = { onOpenDetail(item.mediaId, item.mediaType) }
                                        )
                                    }
                                }
                            }
                        }

                        if (series.isNotEmpty()) {
                            item {
                                VeyraSectionHeader(
                                    title = "Diziler (${series.size})",
                                    subtitle = "Sezon ve bölüm takipli diziler",
                                    actionLabel = "Tümünü Gör",
                                    onActionClick = {
                                        selectedType = MediaType.TV
                                        onSearch(query, MediaType.TV, selectedGenre)
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp)
                                        .testTag("explore_series_section_header")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(series, key = { it.compositeKey }) { item ->
                                        VeyraPosterCard(
                                            item = item,
                                            onClick = { onOpenDetail(item.mediaId, item.mediaType) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items, key = { it.compositeKey }) { item ->
                            VeyraPosterCard(
                                item = item,
                                onClick = { onOpenDetail(item.mediaId, item.mediaType) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
