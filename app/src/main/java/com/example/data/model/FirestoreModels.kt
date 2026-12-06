package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TwistPreference(val label: String, val description: String) {
    LOW("Sakin & Doğrusal", "Sürprizsiz, net ilerleyen hikâyeler"),
    BALANCED("Dengeli", "Yerinde sürprizler ve akıcı kurgu"),
    HIGH("Yüksek Ters Köşe", "Zihin büken gizem ve şaşırtıcı finaller");

    companion object {
        fun safeFrom(raw: String?): TwistPreference =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class RealismPreference(val label: String, val description: String) {
    REALISTIC("Gerçekçi", "Hayata yakın, ayakları yere basan dünyalar"),
    BALANCED("Karışık", "Hem gerçekçi dram hem stilize evrenler"),
    FANTASTIC("Fantastik & Bilim Kurgu", "Evren kurgusu güçlü, hayal gücü yüksek yapımlar");

    companion object {
        fun safeFrom(raw: String?): RealismPreference =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class PacingPreference(val label: String, val description: String) {
    SLOW_BURN("Yavaş & Derin", "Atmosfer kuran, sabırlı anlatım"),
    BALANCED("Dengeli Tempo", "Ne çok ağır ne fazla telaşlı"),
    FAST_PACED("Hızlı & Sürükleyici", "İlk dakikadan yakalayan yüksek tempo");

    companion object {
        fun safeFrom(raw: String?): PacingPreference =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class AgeRatingPreference(val label: String, val maxAgeRank: Int) {
    GENERAL("Genel İzleyici", 0),
    AGE_13("13+ İçerik", 13),
    AGE_16("16+ İçerik", 16),
    UNRESTRICTED("18+ / Sınırsız", 99);

    companion object {
        fun safeFrom(raw: String?): AgeRatingPreference =
            entries.firstOrNull { it.name == raw } ?: UNRESTRICTED
    }
}

enum class MediaType(val labelTr: String) {
    MOVIE("Film"),
    TV("Dizi");

    companion object {
        fun safeFrom(raw: String?): MediaType =
            entries.firstOrNull { it.name == raw } ?: MOVIE
    }
}

enum class WatchStatus(val labelTr: String) {
    NONE("Kaydedilmedi"),
    WATCHLIST("İzleme Listem"),
    WATCHING("İzliyorum"),
    WATCHED("İzledim"),
    DROPPED("Yarım Bıraktım");

    companion object {
        fun safeFrom(raw: String?): WatchStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ReactionType {
    NONE,
    LIKE,
    DISLIKE;

    companion object {
        fun safeFrom(raw: String?): ReactionType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ChatRole {
    USER,
    MODEL;

    companion object {
        fun safeFrom(raw: String?): ChatRole =
            entries.firstOrNull { it.name == raw } ?: MODEL
    }
}

enum class ActionStatus {
    NONE,
    PENDING,
    APPROVED,
    DISMISSED;

    companion object {
        fun safeFrom(raw: String?): ActionStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class NotificationCategory(val labelTr: String) {
    GENRE_MATCH("Tür Eşleşmesi"),
    WATCHLIST_UPDATE("İzleme Listesi"),
    NEW_SEASON("Yeni Sezon"),
    DAILY_PICK("Günün Önerisi");

    companion object {
        fun safeFrom(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: DAILY_PICK
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val onboardingCompleted: Boolean = false,
    val movieGenres: List<String> = emptyList(),
    val seriesGenres: List<String> = emptyList(),
    val twistPreference: String = TwistPreference.BALANCED.name,
    val realismPreference: String = RealismPreference.BALANCED.name,
    val pacingPreference: String = PacingPreference.BALANCED.name,
    val favoriteActors: List<String> = emptyList(),
    val favoriteDirectors: List<String> = emptyList(),
    val ageRatingPreference: String = AgeRatingPreference.UNRESTRICTED.name,
    val selectedPlatforms: List<String> = emptyList(),
    val rejectionReasons: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val dailyPickNotifications: Boolean = true,
    val newSeasonNotifications: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "displayName" to displayName.take(100),
            "email" to email?.takeIf { it.isNotBlank() }?.take(200),
            "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
            "onboardingCompleted" to onboardingCompleted,
            "movieGenres" to movieGenres.take(20),
            "seriesGenres" to seriesGenres.take(20),
            "twistPreference" to TwistPreference.safeFrom(twistPreference).name,
            "realismPreference" to RealismPreference.safeFrom(realismPreference).name,
            "pacingPreference" to PacingPreference.safeFrom(pacingPreference).name,
            "favoriteActors" to favoriteActors.take(30),
            "favoriteDirectors" to favoriteDirectors.take(30),
            "ageRatingPreference" to AgeRatingPreference.safeFrom(ageRatingPreference).name,
            "selectedPlatforms" to selectedPlatforms.take(20),
            "rejectionReasons" to rejectionReasons.take(40),
            "notificationsEnabled" to notificationsEnabled,
            "dailyPickNotifications" to dailyPickNotifications,
            "newSeasonNotifications" to newSeasonNotifications,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val mediaType: String = MediaType.MOVIE.name,
    val title: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val releaseYear: Int = 0,
    val voteAverage: Double = 0.0,
    val runtimeMinutes: Int = 0,
    val genres: List<String> = emptyList(),
    val actors: List<String> = emptyList(),
    val directors: List<String> = emptyList(),
    val watchStatus: String = WatchStatus.NONE.name,
    val favorite: Boolean = false,
    val reaction: String = ReactionType.NONE.name,
    val userRating: Int = 0,
    val watchedSeasons: Int = 0,
    val watchedEpisodes: Int = 0,
    val totalSeasons: Int = 0,
    val totalEpisodes: Int = 0,
    val lastWatchedSeason: Int = 0,
    val lastWatchedEpisode: Int = 0,
    val watchedEpisodeKeys: List<String> = emptyList(),
    val source: String? = null,
    val watchedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedKey: String
        get() = if (id.isNotBlank()) id else "${MediaType.safeFrom(mediaType).name}_${mediaId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"

    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "mediaId" to mediaId.take(64),
            "mediaType" to MediaType.safeFrom(mediaType).name,
            "title" to title.ifBlank { "Başlıksız" }.take(300),
            "posterUrl" to posterUrl?.takeIf { it.isNotBlank() }?.take(600),
            "backdropUrl" to backdropUrl?.takeIf { it.isNotBlank() }?.take(600),
            "releaseYear" to releaseYear.coerceIn(0, 2100),
            "voteAverage" to voteAverage.coerceIn(0.0, 10.0),
            "runtimeMinutes" to runtimeMinutes.coerceIn(0, 2000),
            "genres" to genres.take(15),
            "actors" to actors.take(20),
            "directors" to directors.take(10),
            "watchStatus" to WatchStatus.safeFrom(watchStatus).name,
            "favorite" to favorite,
            "reaction" to ReactionType.safeFrom(reaction).name,
            "userRating" to userRating.coerceIn(0, 10),
            "watchedSeasons" to watchedSeasons.coerceIn(0, 100),
            "watchedEpisodes" to watchedEpisodes.coerceIn(0, 5000),
            "totalSeasons" to totalSeasons.coerceIn(0, 100),
            "totalEpisodes" to totalEpisodes.coerceIn(0, 5000),
            "lastWatchedSeason" to lastWatchedSeason.coerceIn(0, 100),
            "lastWatchedEpisode" to lastWatchedEpisode.coerceIn(0, 500),
            "watchedEpisodeKeys" to watchedEpisodeKeys.take(500),
            "source" to source?.takeIf { it.isNotBlank() }?.take(60),
            "watchedAt" to if (watchStatus == WatchStatus.WATCHED.name) FieldValue.serverTimestamp() else null,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "title" to title.ifBlank { "Başlıksız" }.take(300),
            "posterUrl" to posterUrl?.takeIf { it.isNotBlank() }?.take(600),
            "backdropUrl" to backdropUrl?.takeIf { it.isNotBlank() }?.take(600),
            "releaseYear" to releaseYear.coerceIn(0, 2100),
            "voteAverage" to voteAverage.coerceIn(0.0, 10.0),
            "runtimeMinutes" to runtimeMinutes.coerceIn(0, 2000),
            "genres" to genres.take(15),
            "actors" to actors.take(20),
            "directors" to directors.take(10),
            "watchStatus" to WatchStatus.safeFrom(watchStatus).name,
            "favorite" to favorite,
            "reaction" to ReactionType.safeFrom(reaction).name,
            "userRating" to userRating.coerceIn(0, 10),
            "watchedSeasons" to watchedSeasons.coerceIn(0, 100),
            "watchedEpisodes" to watchedEpisodes.coerceIn(0, 5000),
            "totalSeasons" to totalSeasons.coerceIn(0, 100),
            "totalEpisodes" to totalEpisodes.coerceIn(0, 5000),
            "lastWatchedSeason" to lastWatchedSeason.coerceIn(0, 100),
            "lastWatchedEpisode" to lastWatchedEpisode.coerceIn(0, 500),
            "watchedEpisodeKeys" to watchedEpisodeKeys.take(500),
            "source" to source?.takeIf { it.isNotBlank() }?.take(60),
            "watchedAt" to if (watchStatus == WatchStatus.WATCHED.name && watchedAt == null) FieldValue.serverTimestamp() else null,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class AiChatRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = ChatRole.MODEL.name,
    val text: String = "",
    val suggestedActionJson: String? = null,
    val actionStatus: String = ActionStatus.NONE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "role" to ChatRole.safeFrom(role).name,
            "text" to text.ifBlank { "..." }.take(16000),
            "suggestedActionJson" to suggestedActionJson?.takeIf { it.isNotBlank() }?.take(4000),
            "actionStatus" to ActionStatus.safeFrom(actionStatus).name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

data class SuggestedLibraryAction(
    val actionType: String, // "ADD_WATCHLIST", "MARK_WATCHED", "ADD_FAVORITE"
    val title: String,
    val mediaType: MediaType,
    val reason: String
)

@Keep
@IgnoreExtraProperties
data class SmartNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.DAILY_PICK.name,
    val mediaId: String? = null,
    val mediaType: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "title" to title.ifBlank { "VEYRA Bildirimi" }.take(200),
            "body" to body.ifBlank { "Yeni öneriniz hazır." }.take(1000),
            "category" to NotificationCategory.safeFrom(category).name,
            "mediaId" to mediaId?.takeIf { it.isNotBlank() }?.take(64),
            "mediaType" to mediaType?.takeIf { it.isNotBlank() }?.take(16),
            "read" to read,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}
