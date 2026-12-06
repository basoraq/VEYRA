package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiChatRecord
import com.example.data.model.ChatRole
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaDetail
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SuggestedLibraryAction
import com.example.data.model.UserProfile
import com.example.data.model.WatchStatus
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class DetailAiPromptType(val buttonLabel: String, val instruction: String) {
    WOULD_I_LIKE("Bu yapımı sever miyim?", "Kullanıcının izleme geçmişi, puanları ve tercih testine göre bu yapımı sevip sevmeyeceğini dürüstçe analiz et ve yüzde uyum tahmini ver."),
    SIMILAR_FINDS("Bana benzer yapımlar bul", "Bu yapıma atmosfer, tema veya kurgu olarak benzeyen 4 gerçek film/dizi öner ve nedenlerini kısaca yaz."),
    MORE_IMMERSIVE("Daha sürükleyici bir alternatif öner", "Bundan daha tempolu, sürükleyici ve ters köşesi güçlü 3 gerçek alternatif öner."),
    NO_SPOILER_EXPLAIN("Spoiler vermeden açıkla", "Bu yapımın temasını, tonunu ve kime hitap ettiğini kesinlikle spoiler vermeden anlat."),
    SIMILAR_TO_MY_WATCHED("İzlediğim hangi içeriklere benziyor?", "Kullanıcının kütüphanesindeki izlediği/beğendiği içeriklerle bu yapımı karşılaştır ve en yakın eşleşmeleri açıkla.")
}

class VeyraAiRepository {
    companion object {
        private const val TAG = "VeyraAiRepo"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPrompt?.let { content { text(it) } }
    )

    private val titleExtractionSchema = Schema.obj(
        properties = mapOf(
            "titles" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Exact official movie or TV show title"),
                        "mediaType" to Schema.enumeration(
                            values = listOf("MOVIE", "TV"),
                            description = "Whether the title is a MOVIE or TV series"
                        )
                    )
                ),
                description = "Recognized movie and TV titles"
            )
        )
    )

    private fun jsonModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = titleExtractionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildUserContextSummary(profile: UserProfile?, library: List<LibraryEntry>): String {
        val watched = library.filter { it.watchStatus == WatchStatus.WATCHED.name }.take(20)
            .joinToString(", ") { "${it.title} (${it.mediaType}, puan:${it.userRating}/10)" }
        val favorites = library.filter { it.favorite }.take(10).joinToString(", ") { it.title }
        val watchlist = library.filter { it.watchStatus == WatchStatus.WATCHLIST.name }.take(10).joinToString(", ") { it.title }
        val disliked = library.filter { it.reaction == "DISLIKE" || it.userRating in 1..4 }.take(10).joinToString(", ") { it.title }
        return buildString {
            appendLine("KULLANICI PROFİLİ:")
            appendLine("- Sevilen film türleri: ${profile?.movieGenres?.joinToString(", ").orEmpty()}")
            appendLine("- Sevilen dizi türleri: ${profile?.seriesGenres?.joinToString(", ").orEmpty()}")
            appendLine("- Ters köşe/gizem: ${profile?.twistPreference ?: "BALANCED"}, Gerçekçilik: ${profile?.realismPreference ?: "BALANCED"}, Tempo: ${profile?.pacingPreference ?: "BALANCED"}")
            appendLine("- Sevilen oyuncular: ${profile?.favoriteActors?.joinToString(", ").orEmpty()}")
            appendLine("- Sevilen yönetmenler: ${profile?.favoriteDirectors?.joinToString(", ").orEmpty()}")
            appendLine("- Platformlar: ${profile?.selectedPlatforms?.joinToString(", ").orEmpty()}")
            appendLine("- Reddetme nedenleri: ${profile?.rejectionReasons?.joinToString("; ").orEmpty()}")
            appendLine("- İzlenenler: ${watched.ifBlank { "Henüz kayıt yok" }}")
            appendLine("- Favoriler: ${favorites.ifBlank { "Yok" }}")
            appendLine("- İzleme Listesi: ${watchlist.ifBlank { "Yok" }}")
            appendLine("- Beğenilmeyenler: ${disliked.ifBlank { "Yok" }}")
        }
    }

    suspend fun streamChatReply(
        userMessage: String,
        chatHistory: List<AiChatRecord>,
        profile: UserProfile?,
        library: List<LibraryEntry>,
        catalogItems: List<MediaItem> = LocalSampleCatalog.allItems,
        onChunk: (String) -> Unit
    ): String {
        val catalogContext = catalogItems.take(18).joinToString("\n") { item ->
            val tag = if (item.isSampleData) "Örnek Test Verisi" else item.sourceProvider
            "- ${item.title} [${item.mediaType.labelTr}, ${item.releaseYear}, Tür: ${item.genres.joinToString(", ")}, Kaynak: $tag]"
        }

        val systemInstruction = """
            Sen VEYRA'sın — kullanıcının kişisel sinema ve dizi zekâsı.
            Türkçe yanıt ver. Üslubun zarif, sinematografik, net ve spoiler vermeyen nitelikte olsun.
            ${buildUserContextSummary(profile, library)}
            UYGULAMADAKİ AKTİF KATALOG VERİLERİ (TMDB şu an devre dışı):
            ${catalogContext.ifBlank { "Şu an aktif katalog listesi boş." }}

            KURALLAR:
            1. Kullanıcının zevk tercihlerini, izleme geçmişini, puanlarını ve reddetme nedenlerini analiz et.
            2. Önerilerini öncelikle yukarıdaki AKTİF KATALOG VERİLERİ içinden oluştur. Örnek test kataloğundan bir yapım öneriyorsan bunu kullanıcıya "örnek test kataloğumuzdan" şeklinde açıkça belirt.
            3. Gerçek olmayan veya test amaçlı film/dizi bilgilerini kesin gerçek IMDb/TMDB verisi gibi sunma; doğrulanmış yayın platformu uydurma.
            4. Katalogda kullanıcının istediği kritere uygun doğrulanmış gerçek veri bulunmuyorsa, bunu kullanıcıya dürüstçe ve açıkça belirt (TMDB bağlantısı ertelendiği için canlı katalog kapsamının sınırlı olduğunu hatırlat).
            5. Kullanıcı bir yapımı izleme listesine, favorilere veya izledim geçmişine eklemeni isterse ya da güçlü bir öneri sunup eklemeyi teklif edersen, doğrudan eklediğini söyleme — önce onay iste ve yanıtının EN SON SATIRINA yalnızca şu JSON etiketini ekle:
               [VEYRA_ACTION:{"actionType":"ADD_WATCHLIST","title":"Yapım Adı","mediaType":"MOVIE","reason":"Kısa neden"}]
               Geçerli actionType değerleri: ADD_WATCHLIST, MARK_WATCHED, ADD_FAVORITE. Geçerli mediaType: MOVIE veya TV.
        """.trimIndent()

        val primary = buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        val fallback = buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)

        val historyContents: List<Content> = chatHistory.takeLast(14).map { rec ->
            val roleStr = if (rec.role == ChatRole.USER.name) "user" else "model"
            content(roleStr) { text(rec.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContents)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val displayOnly = stripActionTagForStreaming(buffer.toString())
                    onChunk(displayOnly)
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamDetailAnalysis(
        promptType: DetailAiPromptType,
        detail: MediaDetail,
        profile: UserProfile?,
        library: List<LibraryEntry>,
        onChunk: (String) -> Unit
    ): String {
        val systemInstruction = """
            Sen VEYRA'sın. Kullanıcının seçtiği yapım hakkında kişisel analiz sunuyorsun. Türkçe ve spoilersız yaz.
            Eğer içerik "Örnek Test Verisi" olarak işaretliyse, bunun gerçek bir sinema yapımı olmadığını bil ve sahte IMDb puanı veya sahte yayın platformu bilgisi uydurmadan yalnızca verilen özet, tür ve yönetmen/kadro bilgilerine dayanarak analiz yap.
            ${buildUserContextSummary(profile, library)}
        """.trimIndent()

        val sourceLabel = if (detail.item.isSampleData) "Örnek Test Verisi (Gerçek Katalog API Bağlı Değil)" else detail.item.sourceProvider
        val prompt = """
            İçerik: ${detail.item.title} (${detail.item.mediaType.labelTr}, ${detail.item.releaseYear})
            Veri Kaynağı: $sourceLabel
            Türler: ${detail.item.genres.joinToString(", ")}
            Yönetmen/Yaratıcı: ${detail.directors.joinToString(", ")}
            Oyuncular: ${detail.cast.take(6).joinToString(", ") { it.name }}
            Özet: ${detail.item.overview}
            Katalog Puanı: ${if (detail.item.voteAverage > 0.0) detail.item.voteAverage.toString() else "Doğrulanmış puan mevcut değil"}

            Görev: ${promptType.instruction}
        """.trimIndent()

        val primary = buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        val fallback = buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun extractTitlesFromImage(bitmap: Bitmap): List<Pair<String, MediaType>> {
        val scaled = scaleBitmapForAi(bitmap)
        val prompt = content {
            image(scaled)
            text(
                "Bu görselde (film/dizi afişi, ekran görüntüsü veya izleme listesi fotoğrafı) yer alan film ve dizi adlarını tanı ve JSON olarak listele. Emin olmadığın uydurma isimler ekleme."
            )
        }
        val jsonString = runWithFallback(primaryJsonModel, fallbackJsonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseTitlesJson(jsonString)
    }

    suspend fun extractTitlesFromText(rawText: String): List<Pair<String, MediaType>> {
        val prompt = "Aşağıdaki metinde geçen tüm film ve dizi isimlerini ayıkla ve JSON olarak döndür:\n\n${rawText.take(6000)}"
        val jsonString = runWithFallback(primaryJsonModel, fallbackJsonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseTitlesJson(jsonString)
    }

    fun parseSuggestedAction(fullReply: String): Pair<String, SuggestedLibraryAction?> {
        val marker = "[VEYRA_ACTION:"
        val idx = fullReply.indexOf(marker)
        if (idx == -1) return fullReply.trim() to null

        val cleanText = fullReply.substring(0, idx).trim()
        val jsonPart = fullReply.substring(idx + marker.length).trim().removeSuffix("]").trim()
        val parsed = runCatching {
            val obj = JSONObject(jsonPart)
            SuggestedLibraryAction(
                actionType = obj.optString("actionType", "ADD_WATCHLIST"),
                title = obj.optString("title", ""),
                mediaType = MediaType.safeFrom(obj.optString("mediaType", "MOVIE")),
                reason = obj.optString("reason", "")
            )
        }.getOrNull()?.takeIf { it.title.isNotBlank() }

        return cleanText to parsed
    }

    private fun stripActionTagForStreaming(text: String): String {
        val idx = text.indexOf("[VEYRA_ACTION:")
        return if (idx >= 0) text.substring(0, idx).trim() else text
    }

    private fun parseTitlesJson(jsonString: String): List<Pair<String, MediaType>> {
        if (jsonString.isBlank()) return emptyList()
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("titles") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = obj.optString("title").trim()
            if (title.isBlank()) return@mapNotNull null
            val type = MediaType.safeFrom(obj.optString("mediaType", "MOVIE"))
            title to type
        }.distinctBy { it.first.lowercase() }
    }

    private fun scaleBitmapForAi(bitmap: Bitmap): Bitmap {
        val maxDim = 1024
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
