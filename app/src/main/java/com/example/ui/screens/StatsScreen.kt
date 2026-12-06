package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.UserStats
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraSecondary
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraTertiary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import java.util.Locale

@Composable
fun StatsScreen(
    stats: UserStats,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("stats_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = VeyraText)
            }
            Text("İzleme İstatistiklerin", style = MaterialTheme.typography.titleLarge, color = VeyraText)
        }

        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatMetricCard("İzlenen Film", "${stats.totalMoviesWatched}", Modifier.weight(1f))
                    StatMetricCard("İzlenen Dizi", "${stats.totalSeriesWatched}", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatMetricCard("İzlenen Bölüm", "${stats.totalEpisodesWatched}", Modifier.weight(1f))
                    StatMetricCard(
                        "Ortalama Puan",
                        if (stats.ratedCount > 0) String.format(Locale.US, "%.1f / 10", stats.averageRating) else "-",
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VeyraSurface,
                    border = BorderStroke(1.dp, VeyraOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("En Çok İzlenen Tür: ${stats.topGenre}", style = MaterialTheme.typography.titleMedium, color = VeyraPrimary)
                        val maxCount = (stats.genreDistribution.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                        stats.genreDistribution.forEach { (genre, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(genre, style = MaterialTheme.typography.bodySmall, color = VeyraText)
                                    Text("$count yapım", style = MaterialTheme.typography.labelSmall, color = VeyraTextMuted)
                                }
                                LinearProgressIndicator(
                                    progress = { count / maxCount.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = VeyraPrimary,
                                    trackColor = VeyraSurfaceElevated
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VeyraSurface,
                    border = BorderStroke(1.dp, VeyraOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Aylık İzleme Özeti", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                        val monthly = stats.monthlyCounts
                        val maxVal = (monthly.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            val barCount = monthly.size.coerceAtLeast(1)
                            val slotWidth = size.width / barCount
                            val barWidth = (slotWidth * 0.48f).coerceAtMost(44.dp.toPx())
                            monthly.forEachIndexed { index, (_, count) ->
                                val ratio = count / maxVal.toFloat()
                                val barHeight = (size.height * 0.85f * ratio).coerceAtLeast(8f)
                                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = VeyraPrimary,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            monthly.forEach { (label, count) ->
                                Text("$label ($count)", style = MaterialTheme.typography.labelSmall, color = VeyraTextMuted)
                            }
                        }
                    }
                }
            }

            if (stats.topActors.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = VeyraSurface,
                        border = BorderStroke(1.dp, VeyraOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("En Sevilen / Sık İzlenen Oyuncular", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                            stats.topActors.forEach { (actor, count) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(actor, style = MaterialTheme.typography.bodyMedium, color = VeyraText)
                                    Text("$count yapım", style = MaterialTheme.typography.labelSmall, color = VeyraSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VeyraSurface,
                    border = BorderStroke(1.dp, VeyraTertiary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Zaman İçindeki Zevk Değişimi", style = MaterialTheme.typography.titleMedium, color = VeyraTertiary)
                        Text(stats.tasteEvolutionSummary, style = MaterialTheme.typography.bodyMedium, color = VeyraText)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VeyraSurface,
        border = BorderStroke(1.dp, VeyraOutline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = VeyraPrimary)
        }
    }
}
