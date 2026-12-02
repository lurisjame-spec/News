package com.example.data

import android.content.Context
import android.util.Log
import android.webkit.CookieManager
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "WeeklyCacheCleanup"
private const val ONE_WEEK_MILLIS = 7L * 24L * 60L * 60L * 1000L

/**
 * Automatically clears old downloaded HTTP/cookie caches, stale offline article entries,
 * and cached images once every 7 days so offline storage stays clean and fast.
 */
object WeeklyCacheCleanup {

    @OptIn(ExperimentalCoilApi::class)
    suspend fun runIfDue(
        context: Context,
        prefs: SourcePreferencesRepository,
        feedService: NewsFeedService,
        offlineCache: OfflineArticleCache
    ): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val lastCleanup = prefs.lastWeeklyCleanupMillisFlow.first()

        // First launch initializes the weekly timer without immediately wiping fresh data
        if (lastCleanup == 0L) {
            prefs.setLastWeeklyCleanupMillis(now)
            return@withContext false
        }

        if (now - lastCleanup < ONE_WEEK_MILLIS) {
            return@withContext false
        }

        runCatching {
            // 1. Clear HTTP caches and in-memory parsed article cache via single-owner OkHttp Cache
            feedService.clearHttpAndMemoryCaches()
            File(context.cacheDir, "news_http_cache_v2").deleteRecursively()
            File(context.cacheDir, "news_http_cache_v3").deleteRecursively()

            // 2. Clear WebView/app cookies if any were created
            runCatching {
                CookieManager.getInstance().apply {
                    removeAllCookies(null)
                    flush()
                }
            }

            // 3. Clear old Coil image memory & disk cache (keeps saved/active images re-cacheable on demand)
            val imageLoader = context.imageLoader
            imageLoader.memoryCache?.clear()
            imageLoader.diskCache?.clear()

            // 4. Prune offline feed articles strictly to current 7-day window
            val freshOffline = offlineCache.loadArticles()
            offlineCache.saveArticles(freshOffline)

            prefs.setLastWeeklyCleanupMillis(now)
            Log.i(TAG, "Weekly offline cache, cookies, and image cleanup completed.")
            true
        }.onFailure { err ->
            Log.w(TAG, "Weekly cleanup encountered an error", err)
        }.getOrDefault(false)
    }
}
