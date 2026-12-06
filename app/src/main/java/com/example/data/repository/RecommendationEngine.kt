package com.example.data.repository

import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.PacingPreference
import com.example.data.model.ReactionType
import com.example.data.model.RealismPreference
import com.example.data.model.SmartRecommendation
import com.example.data.model.TwistPreference
import com.example.data.model.UserProfile
import com.example.data.model.UserStats
import com.example.data.model.WatchStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class RecommendationEngine {

    fun rankRecommendations(
        candidates: List<MediaItem>,
        profile: UserProfile?,
        library: List<LibraryEntry>,
        excludeMediaKeys: Set<String> = emptySet()
    ): List<SmartRecommendation> {
        val libraryKeys = library.filter {
            it.watchStatus == WatchStatus.WATCHED.name || it.watchStatus == WatchStatus.DROPPED.name
        }.map { it.resolvedKey }.toSet()

        val likedGenres = library
            .filter { it.reaction == ReactionType.LIKE.name || it.favorite || it.userRating >= 8 }
            .flatMap { it.genres }
            .groupingBy { it }
            .eachCount()

        val dislikedGenres = library
            .filter { it.reaction == ReactionType.DISLIKE.name || (it.userRating in 1..4) }
            .flatMap { it.genres }
            .groupingBy { it }
            .eachCount()

        val recentWatchedGenres = library
            .filter { it.watchStatus == WatchStatus.WATCHED.name }
            .take(5)
            .flatMap { it.genres }
            .toSet()

        val rejectionText = profile?.rejectionReasons.orEmpty().joinToString(" ").lowercase(Locale.getDefault())

        return candidates
            .filter { it.compositeKey !in libraryKeys && it.compositeKey !in excludeMediaKeys }
            .map { item ->
                var score = 58.0
                val reasons = mutableListOf<String>()

                val prefGenres = if (item.mediaType == MediaType.MOVIE) {
                    profile?.movieGenres.orEmpty()
                } else {
                    profile?.seriesGenres.orEmpty()
                }
                val matchedPrefs = item.genres.filter { g ->
                    prefGenres.any { pg -> pg.equals(g, ignoreCase = true) }
                }
                if (matchedPrefs.isNotEmpty()) {
                    score += matchedPrefs.size * 11.0
                    reasons += "Sevdiğin ${matchedPrefs.joinToString(", ")} türleriyle doğrudan örtüşüyor"
                }

                val historyHits = item.genres.sumOf { likedGenres[it] ?: 0 }
                if (historyHits > 0) {
                    score += (historyHits * 4.5).coerceAtMost(15.0)
                    reasons += "Yüksek puanladığın ve beğendiğin içeriklere benzer tonda"
                }

                val recentHits = item.genres.count { it in recentWatchedGenres }
                if (recentHits > 0) {
                    score += 6.0
                    reasons += "Son dönem izleme ritminle uyumlu"
                }

                val dislikedHits = item.genres.sumOf { dislikedGenres[it] ?: 0 }
                if (dislikedHits > 0) {
                    score -= dislikedHits * 9.0
                }

                // Twist / Realism / Pacing heuristic matching
                val twistPref = TwistPreference.safeFrom(profile?.twistPreference)
                if (twistPref == TwistPreference.HIGH &&
                    item.genres.any { it in listOf("Gizem", "Gerilim", "Suç", "Bilim Kurgu") }
                ) {
                    score += 7.0
                    reasons += "Yüksek gizem ve ters köşe beklentine uygun"
                }

                val realismPref = RealismPreference.safeFrom(profile?.realismPreference)
                if (realismPref == RealismPreference.FANTASTIC &&
                    item.genres.any { it in listOf("Bilim Kurgu", "Fantastik", "Animasyon") }
                ) {
                    score += 6.0
                } else if (realismPref == RealismPreference.REALISTIC &&
                    item.genres.any { it in listOf("Dram", "Suç", "Tarih", "Belgesel") }
                ) {
                    score += 6.0
                }

                val pacingPref = PacingPreference.safeFrom(profile?.pacingPreference)
                if (pacingPref == PacingPreference.FAST_PACED && item.runtimeMinutes in 1..125) {
                    score += 4.0
                } else if (pacingPref == PacingPreference.SLOW_BURN && item.runtimeMinutes >= 120) {
                    score += 4.0
                }

                // Downweight if user previously rejected slow pacing
                if (rejectionText.contains("yavaş") && item.runtimeMinutes > 140) {
                    score -= 10.0
                }

                if (item.voteAverage >= 7.8) {
                    score += 7.0
                    reasons += "${String.format(Locale.US, "%.1f", item.voteAverage)} izleyici puanıyla yüksek kalite"
                }

                if (reasons.isEmpty()) {
                    reasons += "Keşif profiline ve popülerlik kalitesine göre seçildi"
                }

                val clampedPercent = score.roundToInt().coerceIn(62, 99)
                SmartRecommendation(
                    item = item,
                    matchPercent = clampedPercent,
                    reasons = reasons.distinct().take(3)
                )
            }
            .sortedByDescending { it.matchPercent }
    }

    fun computeUserStats(library: List<LibraryEntry>): UserStats {
        val watched = library.filter {
            it.watchStatus == WatchStatus.WATCHED.name || it.watchedEpisodes > 0
        }
        val moviesWatched = library.count {
            it.mediaType == MediaType.MOVIE.name && it.watchStatus == WatchStatus.WATCHED.name
        }
        val seriesWatched = library.count {
            it.mediaType == MediaType.TV.name &&
                (it.watchStatus == WatchStatus.WATCHED.name || it.watchStatus == WatchStatus.WATCHING.name || it.watchedEpisodes > 0)
        }
        val totalEpisodes = library.filter { it.mediaType == MediaType.TV.name }.sumOf { it.watchedEpisodes }

        val genreCounts = watched.flatMap { it.genres }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val actorCounts = watched.flatMap { it.actors }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(6)

        val rated = library.filter { it.userRating > 0 }
        val avgRating = if (rated.isNotEmpty()) rated.map { it.userRating }.average() else 0.0

        val monthFormat = SimpleDateFormat("MMM", Locale("tr", "TR"))
        val monthly = watched
            .mapNotNull { entry ->
                val ts = entry.watchedAt ?: entry.updatedAt ?: entry.createdAt
                ts?.toDate()?.let { monthFormat.format(it) }
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .map { it.key to it.value }
            .ifEmpty {
                listOf(monthFormat.format(Date()) to watched.size)
            }

        val topGenre = genreCounts.firstOrNull()?.first ?: "-"
        val evolution = when {
            watched.isEmpty() -> "İzleme geçmişin biriktikçe zevk haritan burada şekillenecek."
            genreCounts.size >= 2 ->
                "Son dönem izlemelerinde ${genreCounts[0].first} ve ${genreCounts[1].first} türleri öne çıkıyor; ortalama puanın ${String.format(Locale.US, "%.1f", avgRating)}/10."
            else ->
                "$topGenre odağında güçlü bir izleme çizgisi oluşturdun."
        }

        return UserStats(
            totalMoviesWatched = moviesWatched,
            totalSeriesWatched = seriesWatched,
            totalEpisodesWatched = totalEpisodes,
            topGenre = topGenre,
            genreDistribution = genreCounts.take(6),
            topActors = actorCounts,
            averageRating = avgRating,
            ratedCount = rated.size,
            monthlyCounts = monthly,
            tasteEvolutionSummary = evolution
        )
    }
}
