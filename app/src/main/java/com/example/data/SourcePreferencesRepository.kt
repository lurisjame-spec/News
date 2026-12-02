package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.NewsSource
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.newsDataStore by preferencesDataStore(name = "burma_news_prefs")

class SourcePreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, NewsSource::class.java)
    private val sourcesAdapter = moshi.adapter<List<NewsSource>>(listType)

    private object Keys {
        val SOURCES_JSON = stringPreferencesKey("sources_json")
        val AUTO_TRANSLATE_BURMESE = booleanPreferencesKey("auto_translate_burmese")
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
}
