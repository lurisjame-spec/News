package com.example.data

import android.util.Log
import com.example.model.NewsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "BurmeseTranslationEngine"

data class BurmeseTranslation(
    val titleMy: String,
    val summaryMy: String,
    val bodyMy: String,
    val engineLabel: String
)

interface TranslationRepository {
    fun containsBurmeseScript(text: String): Boolean
    suspend fun translateSummaryToBurmese(
        title: String,
        summary: String,
        category: NewsCategory
    ): BurmeseTranslation

    suspend fun translateFullArticleToBurmese(
        title: String,
        summary: String,
        body: String,
        category: NewsCategory
    ): BurmeseTranslation
}

/**
 * Multi-tier built-in Burmese Translation Engine:
 * 1. Native Myanmar Unicode detector
 * 2. In-memory translation cache
 * 3. Live MyMemory Neural EN -> MY translation with chunking (full uncropped articles)
 * 4. Built-in offline Burmese news phrase & glossary engine fallback
 */
class BuiltInBurmeseTranslationEngine : TranslationRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, String>()
    private val networkSemaphore = Semaphore(3)

    override fun containsBurmeseScript(text: String): Boolean {
        if (text.isBlank()) return false
        var burmeseCount = 0
        for (ch in text) {
            if (ch in '\u1000'..'\u109F') {
                burmeseCount++
                if (burmeseCount >= 4) return true
            }
        }
        return false
    }

    override suspend fun translateSummaryToBurmese(
        title: String,
        summary: String,
        category: NewsCategory
    ): BurmeseTranslation {
        val cleanTitle = title.trim()
        val cleanSummary = summary.trim().ifBlank { cleanTitle }

        val (translatedTitle, titleLive) = translateTextChunked(cleanTitle)
        val (translatedSummary, summaryLive) = if (cleanSummary == cleanTitle) {
            translatedTitle to titleLive
        } else {
            translateTextChunked(cleanSummary)
        }

        val engineUsed = if (titleLive || summaryLive) {
            "မြန်မာဘာသာပြန်အင်ဂျင် (Neural MY)"
        } else {
            "အက်ပ်တွင်း အော့ဖ်လိုင်း ဘာသာပြန်အင်ဂျင်"
        }

        return BurmeseTranslation(
            titleMy = translatedTitle,
            summaryMy = translatedSummary,
            bodyMy = translatedSummary,
            engineLabel = engineUsed
        )
    }

    override suspend fun translateFullArticleToBurmese(
        title: String,
        summary: String,
        body: String,
        category: NewsCategory
    ): BurmeseTranslation {
        val cleanTitle = title.trim()
        val cleanSummary = summary.trim().ifBlank { cleanTitle }
        val cleanBody = body.trim().ifBlank { cleanSummary }

        val (translatedTitle, titleLive) = translateTextChunked(cleanTitle)
        val (translatedSummary, summaryLive) = if (cleanSummary == cleanTitle) {
            translatedTitle to titleLive
        } else {
            translateTextChunked(cleanSummary)
        }
        val (translatedBody, bodyLive) = if (cleanBody == cleanSummary) {
            translatedSummary to summaryLive
        } else {
            translateTextChunked(cleanBody)
        }

        val engineUsed = if (titleLive || summaryLive || bodyLive) {
            "မြန်မာဘာသာပြန်အင်ဂျင် (Neural MY)"
        } else {
            "အက်ပ်တွင်း အော့ဖ်လိုင်း ဘာသာပြန်အင်ဂျင်"
        }

        return BurmeseTranslation(
            titleMy = translatedTitle,
            summaryMy = translatedSummary,
            bodyMy = translatedBody,
            engineLabel = engineUsed
        )
    }

    private suspend fun translateTextChunked(text: String): Pair<String, Boolean> {
        if (text.isBlank()) return "" to false
        if (containsBurmeseScript(text)) return text to true

        cache[text]?.let { return it to true }

        val paragraphs = text.split(Regex("\\n{2,}"))
        var anyLiveSuccess = false
        val translatedParagraphs = mutableListOf<String>()

        for (para in paragraphs) {
            val trimmedPara = para.trim()
            if (trimmedPara.isEmpty()) continue
            val chunks = splitIntoChunks(trimmedPara, maxLen = 440)
            val chunkResults = mutableListOf<String>()
            for (chunk in chunks) {
                val cached = cache[chunk]
                if (cached != null) {
                    chunkResults.add(cached)
                    anyLiveSuccess = true
                    continue
                }
                val live = fetchMyMemoryBurmese(chunk)
                if (!live.isNullOrBlank()) {
                    cache[chunk] = live
                    chunkResults.add(live)
                    anyLiveSuccess = true
                } else {
                    chunkResults.add(translateOfflineFallback(chunk))
                }
            }
            translatedParagraphs.add(chunkResults.joinToString(" "))
        }

        val combined = translatedParagraphs.joinToString("\n\n")
        if (anyLiveSuccess) {
            cache[text] = combined
        }
        return combined to anyLiveSuccess
    }

    private suspend fun fetchMyMemoryBurmese(chunk: String): String? = withContext(Dispatchers.IO) {
        networkSemaphore.withPermit {
            try {
                val url = "https://api.mymemory.translated.net/get".toHttpUrl().newBuilder()
                    .addQueryParameter("q", chunk)
                    .addQueryParameter("langpair", "en|my")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "BurmaNewsReader/1.0 (YODA 603)")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "MyMemory HTTP ${response.code}")
                        return@withPermit null
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@withPermit null
                    val json = JSONObject(body)
                    val status = json.optInt("responseStatus", 0)
                    val quotaFinished = json.optBoolean("quotaFinished", false)
                    if (status != 200 || quotaFinished) {
                        return@withPermit null
                    }
                    val translated = json.optJSONObject("responseData")
                        ?.optString("translatedText")
                        ?.trim()
                    if (!translated.isNullOrBlank() &&
                        !translated.contains("MYMEMORY WARNING", ignoreCase = true)
                    ) {
                        translated
                    } else {
                        null
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Translation request failed", e)
                null
            }
        }
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val chunks = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxLen) {
            val window = remaining.substring(0, maxLen)
            val splitAt = listOf(
                window.lastIndexOf(". "),
                window.lastIndexOf("! "),
                window.lastIndexOf("? "),
                window.lastIndexOf("; "),
                window.lastIndexOf(", "),
                window.lastIndexOf(' ')
            ).maxOrNull()?.takeIf { it > maxLen / 3 } ?: maxLen

            val cutIndex = if (splitAt < maxLen && remaining[splitAt] != ' ') splitAt + 1 else splitAt
            chunks.add(remaining.substring(0, cutIndex).trim())
            remaining = remaining.substring(cutIndex).trim()
        }
        if (remaining.isNotEmpty()) {
            chunks.add(remaining)
        }
        return chunks
    }

    private fun translateOfflineFallback(text: String): String {
        var result = text
        for ((en, my) in offlineNewsGlossary) {
            result = result.replace(Regex("\\b${Regex.escape(en)}\\b", RegexOption.IGNORE_CASE), "$my ($en)")
        }
        return result
    }

    companion object {
        private val offlineNewsGlossary = listOf(
            "breaking news" to "အရေးပေါ်သတင်း",
            "world politics" to "ကမ္ဘာ့နိုင်ငံရေး",
            "government" to "အစိုးရ",
            "president" to "သမ္မတ",
            "prime minister" to "ဝန်ကြီးချုပ်",
            "parliament" to "လွှတ်တော်",
            "election" to "ရွေးကောက်ပွဲ",
            "united nations" to "ကုလသမဂ္ဂ",
            "economy" to "စီးပွားရေး",
            "technology" to "နည်းပညာ",
            "artificial intelligence" to "ဉာဏ်ရည်တု",
            "cybersecurity" to "ဆိုက်ဘာလုံခြုံရေး",
            "climate change" to "ရာသီဥတုပြောင်းလဲမှု",
            "sports" to "အားကစား",
            "football" to "ဘောလုံး",
            "championship" to "ချန်ပီယံရှစ်",
            "myanmar" to "မြန်မာ",
            "burma" to "မြန်မာ",
            "international" to "နိုင်ငံတကာ",
            "global" to "ကမ္ဘာလုံးဆိုင်ရာ",
            "security" to "လုံခြုံရေး",
            "peace" to "ငြိမ်းချမ်းရေး",
            "trade" to "ကုန်သွယ်ရေး",
            "report" to "အစီရင်ခံစာ",
            "announced" to "ကြေညာခဲ့သည်",
            "according to" to "အဆိုအရ"
        )
    }
}
