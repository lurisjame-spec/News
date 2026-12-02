package com.example.model

import com.squareup.moshi.JsonClass

enum class NewsCategory(
    val displayName: String,
    val burmeseLabel: String
) {
    ALL("All Posts", "ပို့စ်အားလုံး"),
    BURMA("Burma News", "မြန်မာ့သတင်း"),
    WORLD_POLITICS("World Politics", "ကမ္ဘာ့နိုင်ငံရေး"),
    TECHNOLOGY("Technology", "နည်းပညာ"),
    SPORTS("Sports", "အားကစား")
}

enum class TimeFilter(val label: String) {
    LAST_3_DAYS("Last 3 Days"),
    ALL("All Time")
}

enum class FacebookViewMode(val label: String) {
    LIVE_PAGE("Live Page"),
    POST_CARDS("Post Cards")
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
data class FacebookPageSource(
    val id: String,
    val name: String,
    val pageUrl: String,
    val isDefault: Boolean = false
)

data class NewsArticle(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val category: NewsCategory,
    val originalTitle: String,
    val originalSummary: String,
    val originalContent: String,
    val translatedTitle: String? = null,
    val translatedSummary: String? = null,
    val translatedContent: String? = null,
    val isBurmeseNative: Boolean,
    val isSampleTranslation: Boolean = false,
    val translationNotice: String? = null,
    val articleUrl: String,
    val imageUrl: String? = null,
    val publishedLabel: String,
    val publishedEpochMillis: Long,
    val author: String? = null
)
