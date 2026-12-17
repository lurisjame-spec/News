package com.example.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class NewsCategory(
    val displayName: String,
    val burmeseLabel: String
) {
    ALL("All", "သတင်းအားလုံး"),
    BURMA("Myanmar", "မြန်မာ့သတင်း"),
    POLITICS("Politics", "နိုင်ငံရေး"),
    ECONOMY("Economy", "စီးပွားရေး"),
    BUSINESS("Business", "စီးပွားလုပ်ငန်း"),
    TECHNOLOGY("Technology", "နည်းပညာ"),
    WORLD("World News", "ကမ္ဘာ့သတင်း"),
    SPORTS("Sports", "အားကစား")
}

enum class DateFilterOption(val burmeseLabel: String, val maxAgeMillis: Long?) {
    ALL_7_DAYS("၇ ရက်အတွင်း", 7L * 24L * 60L * 60L * 1000L),
    TODAY("ယနေ့ (၂၄ နာရီ)", 24L * 60L * 60L * 1000L),
    LAST_3_DAYS("၃ ရက်အတွင်း", 3L * 24L * 60L * 60L * 1000L)
}

enum class SearchSortOption(val burmeseLabel: String) {
    NEWEST("အသစ်ဆုံး"),
    RELEVANCE("ကိုက်ညီမှုအလိုက်")
}

enum class ReaderThemeMode(val burmeseName: String) {
    READ_MODE("စာဖတ်မုဒ် (Read Mode)"),
    NIGHT_MODE("ညမုဒ် (Night Mode)")
}

@Immutable
@JsonClass(generateAdapter = true)
data class NewsSource(
    val id: String,
    val name: String,
    val websiteUrl: String,
    val feedUrl: String,
    val category: NewsCategory,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false,
    val isHtmlWebsite: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class ReaderProfile(
    val displayName: String,
    val email: String,
    val isGuest: Boolean = false,
    val isSignedIn: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class NewsArticle(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val sourceWebsiteUrl: String,
    val category: NewsCategory,
    val title: String,
    val summary: String,
    val content: String,
    val articleUrl: String,
    val imageUrl: String? = null,
    val publishedLabel: String,
    val publishedEpochMillis: Long,
    val author: String? = null
)

@Immutable
data class ArticleCluster(
    val clusterId: String,
    val primaryArticle: NewsArticle,
    val relatedReports: List<NewsArticle>
) {
    val publisherCount: Int
        get() = relatedReports.distinctBy { it.sourceId }.size

    val hasMultiplePublishers: Boolean
        get() = publisherCount > 1

    val leadImageUrl: String?
        get() = primaryArticle.imageUrl ?: relatedReports.firstOrNull { !it.imageUrl.isNullOrBlank() }?.imageUrl
}

@Immutable
data class StorageStats(
    val feedArticleCount: Int = 0,
    val savedArticleCount: Int = 0,
    val totalCacheBytes: Long = 0L
)
