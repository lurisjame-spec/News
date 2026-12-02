package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.NewsSource
import com.example.model.ReaderProfile
import com.example.model.ReaderThemeMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.newsDataStore by preferencesDataStore(name = "burma_news_prefs_v2")

class SourcePreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val sourcesListType = Types.newParameterizedType(List::class.java, NewsSource::class.java)
    private val sourcesAdapter = moshi.adapter<List<NewsSource>>(sourcesListType)
    private val profileAdapter = moshi.adapter(ReaderProfile::class.java)

    private object Keys {
        val SOURCES_JSON = stringPreferencesKey("news_sources_json")
        val AUTO_TRANSLATE_BURMESE = booleanPreferencesKey("auto_translate_burmese")
        val READER_PROFILE_JSON = stringPreferencesKey("reader_profile_json")
        val READER_THEME = stringPreferencesKey("reader_theme_mode")
        val READER_FONT_SCALE = floatPreferencesKey("reader_font_scale")
    }

    val sourcesFlow: Flow<List<NewsSource>> = context.newsDataStore.data.map { prefs ->
        val json = prefs[Keys.SOURCES_JSON]
        if (json.isNullOrBlank()) {
            DefaultNewsSources.presets
        } else {
            runCatching { sourcesAdapter.fromJson(json) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: DefaultNewsSources.presets
        }
    }

    val autoTranslateFlow: Flow<Boolean> = context.newsDataStore.data.map { prefs ->
        prefs[Keys.AUTO_TRANSLATE_BURMESE] ?: true
    }

    val profileFlow: Flow<ReaderProfile> = context.newsDataStore.data.map { prefs ->
        val json = prefs[Keys.READER_PROFILE_JSON]
        if (json.isNullOrBlank()) {
            ReaderProfile(displayName = "", email = "", isGuest = false, isSignedIn = false)
        } else {
            runCatching { profileAdapter.fromJson(json) }.getOrNull()
                ?: ReaderProfile(displayName = "", email = "", isGuest = false, isSignedIn = false)
        }
    }

    val readerThemeFlow: Flow<ReaderThemeMode> = context.newsDataStore.data.map { prefs ->
        val raw = prefs[Keys.READER_THEME]
        ReaderThemeMode.entries.find { it.name == raw } ?: ReaderThemeMode.MIDNIGHT_GLASS
    }

    val readerFontScaleFlow: Flow<Float> = context.newsDataStore.data.map { prefs ->
        (prefs[Keys.READER_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.5f)
    }

    suspend fun saveSources(sources: List<NewsSource>) {
        val json = sourcesAdapter.toJson(sources)
        context.newsDataStore.edit { prefs ->
            prefs[Keys.SOURCES_JSON] = json
        }
    }

    suspend fun setAutoTranslate(enabled: Boolean) {
        context.newsDataStore.edit { prefs ->
            prefs[Keys.AUTO_TRANSLATE_BURMESE] = enabled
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
}
