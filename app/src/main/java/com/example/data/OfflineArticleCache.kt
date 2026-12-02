package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.NewsArticle
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "OfflineArticleCache"
private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

class OfflineArticleCache(context: Context) {

    private val cacheFile = File(context.filesDir, "offline_articles_v1.json")
    private val tempFile = File(context.filesDir, "offline_articles_v1.json.tmp")
    private val savedFile = File(context.filesDir, "saved_articles_v1.json")
    private val savedTempFile = File(context.filesDir, "saved_articles_v1.json.tmp")
    private val mutex = Mutex()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, NewsArticle::class.java)
    private val adapter = moshi.adapter<List<NewsArticle>>(listType)

    suspend fun loadArticles(): List<NewsArticle> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!cacheFile.exists()) return@withContext emptyList()
            runCatching {
                val raw = cacheFile.readText(Charsets.UTF_8)
                val parsed = adapter.fromJson(raw).orEmpty()
                val cutoff = System.currentTimeMillis() - SEVEN_DAYS_MILLIS
                parsed
                    .filter { it.publishedEpochMillis >= cutoff }
                    .sortedByDescending { it.publishedEpochMillis }
            }.onFailure { err ->
                Log.w(TAG, "Failed reading offline cache", err)
            }.getOrDefault(emptyList())
        }
    }

    suspend fun saveArticles(articles: List<NewsArticle>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val cutoff = System.currentTimeMillis() - SEVEN_DAYS_MILLIS
                val filtered = articles
                    .filter { it.publishedEpochMillis >= cutoff }
                    .distinctBy { it.articleUrl }
                    .sortedByDescending { it.publishedEpochMillis }
                writeAtomically(cacheFile, tempFile, adapter.toJson(filtered))
            }.onFailure { err ->
                Log.w(TAG, "Failed writing offline cache", err)
            }
        }
    }

    suspend fun loadSavedArticles(): List<NewsArticle> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!savedFile.exists()) return@withContext emptyList()
            runCatching {
                val raw = savedFile.readText(Charsets.UTF_8)
                adapter.fromJson(raw).orEmpty()
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedEpochMillis }
            }.onFailure { err ->
                Log.w(TAG, "Failed reading saved articles", err)
            }.getOrDefault(emptyList())
        }
    }

    suspend fun saveSavedArticles(articles: List<NewsArticle>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val cleaned = articles
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedEpochMillis }
                writeAtomically(savedFile, savedTempFile, adapter.toJson(cleaned))
            }.onFailure { err ->
                Log.w(TAG, "Failed writing saved articles", err)
            }
        }
    }

    private fun writeAtomically(target: File, temp: File, json: String) {
        temp.writeText(json, Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            target.writeText(json, Charsets.UTF_8)
            temp.delete()
        }
    }
}
