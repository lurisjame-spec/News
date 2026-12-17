package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.ReaderProfile
import com.example.model.ReaderThemeMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.newsDataStore by preferencesDataStore(name = "burma_news_prefs_v4")

class SourcePreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val sourcesListType = Types.newParameterizedType(List::class.java, NewsSource::class.java)
    private val sourcesAdapter = moshi.adapter<List<NewsSource>>(sourcesListType)
    private val profileAdapter = moshi.adapter(ReaderProfile::class.java)
    private val progressMapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Float::class.javaObjectType
    )
    private val progressAdapter = moshi.adapter<Map<String, Float>>(progressMapType)

    private object Keys {
        val SOURCES_JSON = stringPreferencesKey("news_sources_json")
        val READER_PROFILE_JSON = stringPreferencesKey("reader_profile_json")
        val READER_THEME = stringPreferencesKey("reader_theme_mode")
        val READER_FONT_SCALE = floatPreferencesKey("reader_font_scale")
        val READ_ARTICLE_IDS = stringSetPreferencesKey("read_article_ids")
        val KNOWN_ARTICLE_URLS = stringSetPreferencesKey("known_article_urls")
        val NOTIFIED_CLUSTER_KEYS = stringSetPreferencesKey("notified_cluster_keys")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_BREAKING_ONLY = booleanPreferencesKey("notification_breaking_only")
        val NOTIFICATION_SOURCE_IDS = stringSetPreferencesKey("notification_source_ids")
        val NOTIFICATION_CATEGORIES = stringSetPreferencesKey("notification_categories")
        val BOOKMARKED_ARTICLE_IDS = stringSetPreferencesKey("bookmarked_article_ids")
        val READING_PROGRESS_JSON = stringPreferencesKey("reading_progress_json")
        val UNREAD_ONLY_FILTER = booleanPreferencesKey("unread_only_filter")
        val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
        val LAST_WEEKLY_CLEANUP_MILLIS = longPreferencesKey("last_weekly_cleanup_millis")
        val BURMESE_ONLY_MIGRATED_V1 = booleanPreferencesKey("burmese_only_migrated_v1")
    }

    val sourcesFlow: Flow<List<NewsSource>> = context.newsDataStore.data.map { prefs ->
        val json = prefs[Keys.SOURCES_JSON]
        if (json == null) {
            DefaultNewsSources.presets
        } else {
            runCatching { sourcesAdapter.fromJson(json) }.getOrNull() ?: DefaultNewsSources.presets
        }
    }

    val profileFlow: Flow<ReaderProfile> = context.newsDataStore.data.map { prefs ->
        val json = prefs[Keys.READER_PROFILE_JSON]
        if (json.isNullOrBlank()) {
            ReaderProfile(displayName = "စာဖတ်သူ", email = "", isGuest = true, isSignedIn = true)
        } else {
            runCatching { profileAdapter.fromJson(json) }.getOrNull()
                ?: ReaderProfile(displayName = "စာဖတ်သူ", email = "", isGuest = true, isSignedIn = true)
        }
    }

    val readerThemeFlow: Flow<ReaderThemeMode> = context.newsDataStore.data.map { prefs ->
        val raw = prefs[Keys.READER_THEME]
        ReaderThemeMode.entries.find { it.name == raw } ?: ReaderThemeMode.READ_MODE
    }

    val readerFontScaleFlow: Flow<Float> = context.newsDataStore.data.map { prefs ->
        (prefs[Keys.READER_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.5f)
    }

    val readArticleIdsFlow: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.READ_ARTICLE_IDS] ?: emptySet()
    }

    val knownArticleUrlsFlow: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.KNOWN_ARTICLE_URLS] ?: emptySet()
    }

    val notifiedClusterKeysFlow: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFIED_CLUSTER_KEYS] ?: emptySet()
    }

    val notificationsEnabledFlow: Flow<Boolean> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    val notificationBreakingOnlyFlow: Flow<Boolean> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATION_BREAKING_ONLY] ?: false
    }

    val notificationSourceIdsFlow: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATION_SOURCE_IDS] ?: emptySet()
    }

    val notificationCategoriesFlow: Flow<Set<NewsCategory>> = context.newsDataStore.data.map { prefs ->
        (prefs[Keys.NOTIFICATION_CATEGORIES] ?: emptySet())
            .mapNotNull { name -> NewsCategory.entries.find { it.name == name } }
            .toSet()
    }

    val bookmarkedArticleIdsFlow: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.BOOKMARKED_ARTICLE_IDS] ?: emptySet()
    }

    val readingProgressFlow: Flow<Map<String, Float>> = context.newsDataStore.data.map { prefs ->
        val json = prefs[Keys.READING_PROGRESS_JSON]
        if (json.isNullOrBlank()) {
            emptyMap()
        } else {
            runCatching { progressAdapter.fromJson(json) }.getOrNull() ?: emptyMap()
        }
    }

    val unreadOnlyFilterFlow: Flow<Boolean> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.UNREAD_ONLY_FILTER] ?: false
    }

    val dataSaverEnabledFlow: Flow<Boolean> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.DATA_SAVER_ENABLED] ?: false
    }

    val lastWeeklyCleanupMillisFlow: Flow<Long> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.LAST_WEEKLY_CLEANUP_MILLIS] ?: 0L
    }

    suspend fun ensureBurmeseOnlyDefaultsMigrated() {
        context.newsDataStore.edit { prefs ->
            if (prefs[Keys.BURMESE_ONLY_MIGRATED_V1] == true) return@edit
            val existing = prefs[Keys.SOURCES_JSON]?.let {
                runCatching { sourcesAdapter.fromJson(it) }.getOrNull()
            }
            val updated = if (existing == null) {
                DefaultNewsSources.presets
            } else {
                val filtered = existing.filterNot { src ->
                    src.id in DefaultNewsSources.removedEnglishSourceIds ||
                        src.feedUrl.contains("feeds.bbci.co.uk/news/", ignoreCase = true) ||
                        src.feedUrl.contains("feeds.bbci.co.uk/sport/", ignoreCase = true)
                }
                (filtered + DefaultNewsSources.presets)
                    .distinctBy { it.feedUrl.trimEnd('/').lowercase() }
            }
            prefs[Keys.SOURCES_JSON] = sourcesAdapter.toJson(updated)
            prefs[Keys.BURMESE_ONLY_MIGRATED_V1] = true
        }
    }

    suspend fun saveSources(sources: List<NewsSource>) {
        val json = sourcesAdapter.toJson(sources)
        context.newsDataStore.edit { prefs ->
            prefs[Keys.SOURCES_JSON] = json
        }
    }

    suspend fun saveProfile(profile: ReaderProfile) {
        val json = profileAdapter.toJson(profile)
        context.newsDataStore.edit { prefs ->
            prefs[Keys.READER_PROFILE_JSON] = json
        }
    }

    suspend fun setReaderTheme(mode: ReaderThemeMode) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.READER_THEME] = mode.name
        }
    }

    suspend fun setReaderFontScale(scale: Float) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.READER_FONT_SCALE] = scale.coerceIn(0.85f, 1.5f)
        }
    }

    suspend fun markArticleRead(articleId: String) {
        context.newsDataStore.edit { prefs ->
            val current = prefs[Keys.READ_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.READ_ARTICLE_IDS] = (current + articleId).toList().takeLast(1200).toSet()
        }
    }

    suspend fun markAllArticlesRead(articleIds: Collection<String>) {
        if (articleIds.isEmpty()) return
        context.newsDataStore.edit { prefs ->
            val current = prefs[Keys.READ_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.READ_ARTICLE_IDS] = (current + articleIds).toList().takeLast(1200).toSet()
        }
    }

    suspend fun saveKnownArticleUrls(urls: Set<String>) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.KNOWN_ARTICLE_URLS] = urls.toList().takeLast(1500).toSet()
        }
    }

    suspend fun saveNotifiedClusterKeys(keys: Set<String>) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.NOTIFIED_CLUSTER_KEYS] = keys.toList().takeLast(600).toSet()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setNotificationBreakingOnly(breakingOnly: Boolean) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_BREAKING_ONLY] = breakingOnly
        }
    }

    suspend fun setNotificationSourceIds(sourceIds: Set<String>) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_SOURCE_IDS] = sourceIds
        }
    }

    suspend fun setNotificationCategories(categories: Set<NewsCategory>) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_CATEGORIES] = categories.map { it.name }.toSet()
        }
    }

    suspend fun setBookmarkedIds(ids: Set<String>) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.BOOKMARKED_ARTICLE_IDS] = ids
        }
    }

    suspend fun saveReadingProgress(articleId: String, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        context.newsDataStore.edit { prefs ->
            val current = prefs[Keys.READING_PROGRESS_JSON]?.let {
                runCatching { progressAdapter.fromJson(it) }.getOrNull()
            } ?: emptyMap()
            val updated = current.toMutableMap()
            updated.remove(articleId)
            updated[articleId] = clamped
            val trimmed = if (updated.size > 300) {
                updated.entries.toList().takeLast(300).associate { it.key to it.value }
            } else {
                updated
            }
            prefs[Keys.READING_PROGRESS_JSON] = progressAdapter.toJson(trimmed)
        }
    }

    suspend fun setUnreadOnlyFilter(enabled: Boolean) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.UNREAD_ONLY_FILTER] = enabled
        }
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.DATA_SAVER_ENABLED] = enabled
        }
    }

    suspend fun setLastWeeklyCleanupMillis(millis: Long) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.LAST_WEEKLY_CLEANUP_MILLIS] = millis
        }
    }
}
