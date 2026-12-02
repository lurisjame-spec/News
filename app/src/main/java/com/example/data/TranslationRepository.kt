package com.example.data

import com.example.model.NewsCategory
import kotlinx.coroutines.delay

data class BurmeseTranslation(
    val titleMy: String,
    val summaryMy: String,
    val bodyMy: String,
    val isSamplePlaceholder: Boolean,
    val notice: String
)

interface TranslationRepository {
    fun containsBurmeseScript(text: String): Boolean
    suspend fun translateArticleToBurmese(
        title: String,
        summary: String,
        body: String,
        category: NewsCategory
    ): BurmeseTranslation
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * All AI translation requests route through [TranslationRepository] so Gemini via
 * Firebase AI Logic can be plugged in cleanly once Firebase is enabled.
 */
class PlaceholderTranslationRepository : TranslationRepository {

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

    override suspend fun translateArticleToBurmese(
        title: String,
        summary: String,
        body: String,
        category: NewsCategory
    ): BurmeseTranslation {
        delay(60)
        val categoryTag = when (category) {
            NewsCategory.TECHNOLOGY -> "[နည်းပညာ • နမူနာဘာသာပြန်]"
            NewsCategory.SPORTS -> "[အားကစား • နမူနာဘာသာပြန်]"
            NewsCategory.WORLD_POLITICS -> "[ကမ္ဘာ့နိုင်ငံရေး • နမူနာဘာသာပြန်]"
            NewsCategory.BURMA -> "[မြန်မာ့သတင်း • နမူနာဘာသာပြန်]"
            NewsCategory.ALL -> "[နိုင်ငံတကာသတင်း • နမူနာဘာသာပြန်]"
        }

        val cleanTitle = title.trim()
        val cleanSummary = summary.trim().ifBlank { cleanTitle }
        val cleanBody = body.trim().ifBlank { cleanSummary }

        val sampleTitle = "$categoryTag $cleanTitle"
        val sampleSummary = buildString {
            append("မြန်မာဘာသာ နမူနာအကျဉ်းချုပ် — ")
            append(cleanSummary)
        }
        val sampleBody = buildString {
            append("မြန်မာဘာသာသို့ အလိုအလျောက် ဘာသာပြန်ဆိုမှု (နမူနာ)\n\n")
            append("ခေါင်းစဉ် — ")
            append(cleanTitle)
            append("\n\nအကြောင်းအရာ — ")
            append(cleanBody)
        }

        return BurmeseTranslation(
            titleMy = sampleTitle,
            summaryMy = sampleSummary,
            bodyMy = sampleBody,
            isSamplePlaceholder = true,
            notice = "Sample Burmese translation preview — enable Firebase AI Logic for live Gemini translation."
        )
    }
}
