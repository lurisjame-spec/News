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
import com.example.model.NewsArticle
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

private const val TAG = "NewsSyncWorker"
private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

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

            WeeklyCacheCleanup.runIfDue(
                context = applicationContext,
                prefs = prefs,
                feedService = feedService,
                offlineCache = offlineCache
            )

            prefs.ensureBurmeseOnlyDefaultsMigrated()
            val activeSources = prefs.sourcesFlow.first().filter { it.isEnabled }
            if (activeSources.isEmpty()) return Result.success()

            val dataSaverEnabled = prefs.dataSaverEnabledFlow.first()
            val cutoffMillis = System.currentTimeMillis() - SEVEN_DAYS_MILLIS

            val fetchedRecent = coroutineScope {
                activeSources.map { source ->
                    async {
                        withTimeoutOrNull(14_000L) {
                            runCatching { feedService.fetchArticles(source) }
                                .onFailure { Log.w(TAG, "Background fetch failed for ${source.name}", it) }
                                .getOrDefault(emptyList())
                        } ?: emptyList()
                    }
                }.awaitAll()
            }.flatten()
                .filter { it.publishedEpochMillis >= cutoffMillis }
                .distinctBy { it.articleUrl }
                .distinctBy { it.id }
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

            // In Data Saver mode, skip bulk full-body & image downloads in background
            val finalArticles = if (dataSaverEnabled) {
                merged
            } else {
                val limiter = Semaphore(3)
                val targetIds = merged
                    .filter { it.content.length < 450 || !it.content.contains("\n\n") }
                    .take(40)
                    .map { it.id }
                    .toSet()
                val enriched = coroutineScope {
                    merged.map { article ->
                        async {
                            if (article.id !in targetIds) return@async article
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
                enriched
            }

            offlineCache.saveArticles(finalArticles)

            val knownUrls = prefs.knownArticleUrlsFlow.first()
            val notifiedClusters = prefs.notifiedClusterKeysFlow.first()
            val notificationsEnabled = prefs.notificationsEnabledFlow.first()
            val breakingOnly = prefs.notificationBreakingOnlyFlow.first()
            val preferredSources = prefs.notificationSourceIdsFlow.first()
            val preferredCategories = prefs.notificationCategoriesFlow.first()

            val clusters = NewsClusterEngine.clusterAndDeduplicate(finalArticles)

            if (knownUrls.isEmpty()) {
                prefs.saveKnownArticleUrls(finalArticles.map { it.articleUrl }.take(1500).toSet())
                prefs.saveNotifiedClusterKeys(clusters.map { it.clusterId }.take(600).toSet())
            } else {
                val newlyAdded = finalArticles.filter { it.articleUrl !in knownUrls }
                if (newlyAdded.isNotEmpty()) {
                    val updatedKnown = (finalArticles.map { it.articleUrl } + knownUrls)
                        .distinct()
                        .take(1500)
                        .toSet()
                    prefs.saveKnownArticleUrls(updatedKnown)

                    if (notificationsEnabled) {
                        val candidateClusters = clusters.filter { cluster ->
                            cluster.clusterId !in notifiedClusters &&
                                cluster.relatedReports.any { it.articleUrl in newlyAdded.map { a -> a.articleUrl }.toSet() } &&
                                (preferredSources.isEmpty() || cluster.relatedReports.any { it.sourceId in preferredSources }) &&
                                (preferredCategories.isEmpty() || cluster.relatedReports.any { it.category in preferredCategories }) &&
                                (!breakingOnly || NewsClusterEngine.isImportantBreakingStory(cluster))
                        }

                        if (candidateClusters.isNotEmpty()) {
                            val articlesToNotify: List<NewsArticle> = candidateClusters.map { it.primaryArticle }
                            val hasBreaking = candidateClusters.any { NewsClusterEngine.isImportantBreakingStory(it) }
                            notificationHelper.notifyNewArticles(
                                newArticles = articlesToNotify,
                                isBreakingHighlight = hasBreaking
                            )
                            val updatedNotifiedKeys = (candidateClusters.map { it.clusterId } + notifiedClusters)
                                .distinct()
                                .take(600)
                                .toSet()
                            prefs.saveNotifiedClusterKeys(updatedNotifiedKeys)
                        }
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

        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_SYNC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
