package com.example.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class NewsCategory(
    val displayName: String,
    val burmeseLabel: String
) {
    ALL("All", "သတင်းအားလုံး"),
    BURMA("Myanmar", "မြန်မာ့သတင်း"),
    WORLD("World", "ကမ္ဘာ့သတင်း"),
    SPORTS("Sports & Tech", "အားကစားနှင့် နည်းပညာ")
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
