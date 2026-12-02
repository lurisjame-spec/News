package com.example.data

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.TimeUnit

private const val TAG = "NewsSyncWorker"
private const val FOUR_DAYS_MILLIS = 4L * 24L * 60L * 60L * 1000L

class NewsSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = SourcePreferencesRepository(applicationContext)
            val feedService = NewsFeedService(applicationContext)
            val offlineCache = OfflineArticleCache(applicationContext)
            val notificationHelper = NewsNotificationHelper(applicationContext)

            val activeSources = prefs.sourcesFlow.first().filter { it.isEnabled }
            if (activeSources.isEmpty()) return Result.success()

            val cutoffMillis = System.currentTimeMillis() - FOUR_DAYS_MILLIS
            val fetchedRecent = coroutineScope {
                activeSources.map { source ->
                    async {
                        runCatching { feedService.fetchArticles(source) }
                            .onFailure { Log.w(TAG, "Background fetch failed for ${source.name}", it) }
                            .getOrDefault(emptyList())
                    }
                }.awaitAll()
            }.flatten()
                .filter { it.publishedEpochMillis >= cutoffMillis }
                .distinctBy { it.articleUrl }
                .sortedByDescending { it.publishedEpochMillis }

            if (fetchedRecent.isEmpty()) return Result.success()

            val existingArticles = offlineCache.loadArticles().associateBy { it.articleUrl }
            val merged = fetchedRecent.map { fresh ->
                val prev = existingArticles[fresh.articleUrl]
                if (prev != null && prev.content.length > fresh.content.length) {
                    fresh.copy(content = prev.content)
                } else {
                    fresh
                }
            }

            // Download full text for newly arrived or incomplete articles so offline reading is ready
            val limiter = Semaphore(4)
            val enriched = coroutineScope {
                merged.map { article ->
                    async {
                        val needsFullBody = article.content.length < 450 || !article.content.contains("\n\n")
                        if (!needsFullBody) return@async article
                        limiter.withPermit {
                            val fullBody = runCatching {
                                feedService.fetchFullArticleParagraphs(article.articleUrl)
                            }.getOrNull()
                            if (!fullBody.isNullOrBlank() && fullBody.length > article.content.length) {
                                article.copy(content = fullBody)
                            } else {
                                article
                            }
                        }
                    }
                }.awaitAll()
            }

            offlineCache.saveArticles(enriched)

            // Pre-cache images to Coil disk cache for offline viewing
            val imageLoader = applicationContext.imageLoader
            enriched.mapNotNull { it.imageUrl }
                .distinct()
                .take(40)
                .forEach { imageUrl ->
                    val request = ImageRequest.Builder(applicationContext)
                        .data(imageUrl)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .build()
                    imageLoader.enqueue(request)
                }

            val knownUrls = prefs.knownArticleUrlsFlow.first()
            val notificationsEnabled = prefs.notificationsEnabledFlow.first()
            if (knownUrls.isEmpty()) {
                prefs.saveKnownArticleUrls(enriched.map { it.articleUrl }.take(450).toSet())
            } else {
                val newlyAdded = enriched.filter { it.articleUrl !in knownUrls }
                if (newlyAdded.isNotEmpty()) {
                    val updatedKnown = (enriched.map { it.articleUrl } + knownUrls)
                        .distinct()
                        .take(450)
                        .toSet()
                    prefs.saveKnownArticleUrls(updatedKnown)
                    if (notificationsEnabled) {
                        notificationHelper.notifyNewArticles(newlyAdded)
                    }
                }
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Background sync error", e)
            Result.retry()
        }
    }
}

object NewsSyncScheduler {
    private const val UNIQUE_SYNC_WORK = "burma_news_periodic_sync"

    fun schedulePeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<NewsSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
