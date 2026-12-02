package com.example.model

import com.squareup.moshi.JsonClass

enum class NewsCategory(
    val displayName: String,
    val burmeseLabel: String
) {
    ALL("All News", "သတင်းအားလုံး"),
    BURMA("Burma News", "မြန်မာ့သတင်း"),
    WORLD_POLITICS("World Politics", "ကမ္ဘာ့နိုင်ငံရေး"),
    TECHNOLOGY("Technology", "နည်းပညာ"),
    SPORTS("Sports", "အားကစား")
}

enum class ReaderThemeMode(val burmeseName: String, val englishName: String) {
    MIDNIGHT_GLASS("ညဉ့်နက် ဖန်သား", "Midnight Glass"),
    DEEP_OCEAN("ပင်လယ်ပြာ ဖန်သား", "Ocean Glass"),
    WARM_SEPIA("စာအုပ်ရောင် ဖန်သား", "Sepia Glass"),
    FROST_LIGHT("အလင်း ဖန်သား", "Frost Light")
}

@JsonClass(generateAdapter = true)
data class NewsSource(
    val id: String,
    val name: String,
    val websiteUrl: String,
    val feedUrl: String,
    val category: NewsCategory,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ReaderProfile(
    val displayName: String,
    val email: String,
    val isGuest: Boolean = false,
    val isSignedIn: Boolean = false
)

data class NewsArticle(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val sourceWebsiteUrl: String,
    val category: NewsCategory,
    val originalTitle: String,
    val originalSummary: String,
    val originalContent: String,
    val translatedTitle: String? = null,
    val translatedSummary: String? = null,
    val translatedContent: String? = null,
    val translationEngineLabel: String? = null,
    val isBurmeseNative: Boolean,
    val articleUrl: String,
    val imageUrl: String? = null,
    val publishedLabel: String,
    val publishedEpochMillis: Long,
    val author: String? = null
)
