package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.DefaultNewsSources
import com.example.data.NewsClusterEngine
import com.example.data.NewsFeedService
import com.example.data.NewsNotificationHelper
import com.example.data.NewsSyncScheduler
import com.example.data.OfflineArticleCache
import com.example.data.SourcePreferencesRepository
import com.example.data.WeeklyCacheCleanup
import com.example.model.ArticleCluster
import com.example.model.DateFilterOption
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.ReaderProfile
import com.example.model.ReaderThemeMode
import com.example.model.SearchSortOption
import com.example.model.StorageStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "NewsViewModel"
private const val AUTO_UPDATE_INTERVAL_MS = 1L * 60L * 1000L // 1 minute
private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

sealed interface FeedStatus {
    data object Loading : FeedStatus
    data object Ready : FeedStatus
    data class Error(val message: String) : FeedStatus
}

@Immutable
data class NewsUiState(
    val profile: ReaderProfile = ReaderProfile(displayName = "", email = "", isSignedIn = false),
    val profileInitialized: Boolean = false,
    val selectedCategory: NewsCategory = NewsCategory.ALL,
    val selectedSourceId: String? = null,
    val dateFilter: DateFilterOption = DateFilterOption.ALL_7_DAYS,
    val sortOption: SearchSortOption = SearchSortOption.NEWEST,
    val showSavedOnly: Boolean = false,
    val showUnreadOnly: Boolean = false,
    val showSuggestedOnly: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val searchQuery: String = "",
    val readerThemeMode: ReaderThemeMode = ReaderThemeMode.READ_MODE,
    val readerFontScale: Float = 1.0f,
    val isFullscreenReader: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val notificationBreakingOnly: Boolean = false,
    val notificationSourceIds: Set<String> = emptySet(),
    val notificationCategories: Set<NewsCategory> = emptySet(),
    val isOfflineMode: Boolean = false,
    val sources: List<NewsSource> = emptyList(),
    val articles: List<NewsArticle> = emptyList(),
    val savedArticles: List<NewsArticle> = emptyList(),
    val allClusters: List<ArticleCluster> = emptyList(),
    val visibleClusters: List<ArticleCluster> = emptyList(),
    val categoryCounts: Map<NewsCategory, Int> = emptyMap(),
    val suggestedSearchTopics: List<String> = emptyList(),
    val unreadCountInFeed: Int = 0,
    val readArticleIds: Set<String> = emptySet(),
    val bookmarkedArticleIds: Set<String> = emptySet(),
    val readingProgressMap: Map<String, Float> = emptyMap(),
    val readerQueueIds: List<String> = emptyList(),
    val selectedArticle: NewsArticle? = null,
    val comparisonCluster: ArticleCluster? = null,
    val isLoadingFullArticle: Boolean = false,
    val feedStatus: FeedStatus = FeedStatus.Loading,
    val isRefreshing: Boolean = false,
    val isSyncingOffline: Boolean = false,
    val lastUpdatedLabel: String = "",
    val isAddingSource: Boolean = false,
    val addSourceError: String? = null,
    val showAddSourceDialog: Boolean = false,
    val showCreditsPolicyDialog: Boolean = false,
    val showNotificationPrefsDialog: Boolean = false,
    val showCacheManagerDialog: Boolean = false,
    val storageStats: StorageStats = StorageStats(),
    val pendingNewArticlesCount: Int = 0,
    val statusBanner: String? = null
) {
    val visibleArticles: List<NewsArticle>
        get() = visibleClusters.map { it.primaryArticle }

    fun suggestedArticlesFor(current: NewsArticle, limit: Int = 4): List<NewsArticle> {
        val currentTokens = NewsClusterEngine.extractTopicTokens(current.title)
        val now = System.currentTimeMillis()
        return articles
            .asSequence()
            .filter { it.id != current.id }
            .map { candidate ->
                val candidateTokens = NewsClusterEngine.extractTopicTokens(candidate.title)
                val overlap = currentTokens.count { it in candidateTokens }
                val unreadScore = if (candidate.id !in readArticleIds) 4 else 0
                val sameCategoryScore = if (candidate.category == current.category) 2 else 0
                val differentSourceScore = if (candidate.sourceId != current.sourceId) 1 else 0
                val ageHours = ((now - candidate.publishedEpochMillis).coerceAtLeast(0L)) / 3_600_000L
                val recencyScore = when {
                    ageHours <= 12L -> 3
                    ageHours <= 36L -> 2
                    else -> 0
                }
                val totalScore = (overlap * 5) + unreadScore + sameCategoryScore + differentSourceScore + recencyScore
                candidate to totalScore
            }
            .sortedWith(
                compareByDescending<Pair<NewsArticle, Int>> { it.second }
                    .thenByDescending { it.first.publishedEpochMillis }
            )
            .map { it.first }
            .take(limit)
            .toList()
    }

    fun clusterForArticle(article: NewsArticle): ArticleCluster? {
        return allClusters.find { cluster ->
            cluster.primaryArticle.id == article.id ||
                cluster.relatedReports.any { it.id == article.id }
        }
    }

    val activeReaderQueue: List<NewsArticle>
        get() {
            val allById = (articles + savedArticles).associateBy { it.id }
            val fromQueue = readerQueueIds.mapNotNull { allById[it] }
            return fromQueue.ifEmpty { visibleArticles }
        }

    val hasPreviousArticle: Boolean
        get() {
            val currentId = selectedArticle?.id ?: return false
            val idx = activeReaderQueue.indexOfFirst { it.id == currentId }
            return idx > 0
        }

    val hasNextArticle: Boolean
        get() {
            val currentId = selectedArticle?.id ?: return false
            val queue = activeReaderQueue
            val idx = queue.indexOfFirst { it.id == currentId }
            return idx in 0 until (queue.size - 1)
        }
}

class NewsViewModel(application: Application) : AndroidViewModel(application) {

    private val feedService = NewsFeedService(application.applicationContext)
    private val prefsRepository = SourcePreferencesRepository(application.applicationContext)
    private val offlineCache = OfflineArticleCache(application.applicationContext)
    private val notificationHelper = NewsNotificationHelper(application.applicationContext)

    private val _uiState = MutableStateFlow(NewsUiState())
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    private var offlineSyncJob: Job? = null
    private var autoUpdateJob: Job? = null
    private var bannerAutoCloseJob: Job? = null
    private var recomputeJob: Job? = null
    private var refreshJob: Job? = null
    private var knownArticleUrls: Set<String> = emptySet()
    private var notifiedClusterKeys: Set<String> = emptySet()
    private var isAppInForeground: Boolean = true
    private var lastFetchCompletedMillis: Long = 0L
    private var lastScheduledBanner: String? = null
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    init {
        NewsSyncScheduler.schedulePeriodicSync(application.applicationContext)
        registerConnectivityMonitor()

        viewModelScope.launch {
            prefsRepository.ensureBurmeseOnlyDefaultsMigrated()
            val initialProfile = prefsRepository.profileFlow.first()
            val initialSources = prefsRepository.sourcesFlow.first()
            val initialTheme = prefsRepository.readerThemeFlow.first()
            val initialFontScale = prefsRepository.readerFontScaleFlow.first()
            val initialReadIds = prefsRepository.readArticleIdsFlow.first()
            val initialNotifications = prefsRepository.notificationsEnabledFlow.first()
            val initialBreakingOnly = prefsRepository.notificationBreakingOnlyFlow.first()
            val initialNotifSources = prefsRepository.notificationSourceIdsFlow.first()
            val initialNotifCategories = prefsRepository.notificationCategoriesFlow.first()
            val initialBookmarks = prefsRepository.bookmarkedArticleIdsFlow.first()
            val initialProgress = prefsRepository.readingProgressFlow.first()
            val initialUnreadOnly = prefsRepository.unreadOnlyFilterFlow.first()
            val initialDataSaver = prefsRepository.dataSaverEnabledFlow.first()
            knownArticleUrls = prefsRepository.knownArticleUrlsFlow.first()
            notifiedClusterKeys = prefsRepository.notifiedClusterKeysFlow.first()

            val cleanedWeekly = WeeklyCacheCleanup.runIfDue(
                context = application.applicationContext,
                prefs = prefsRepository,
                feedService = feedService,
                offlineCache = offlineCache
            )

            val enabledSourceIds = initialSources.filter { it.isEnabled }.map { it.id }.toSet()
            val cachedArticles = offlineCache.loadArticles()
                .filter { it.sourceId in enabledSourceIds }
            val savedArticles = offlineCache.loadSavedArticles()
            val syncedBookmarkIds = (initialBookmarks + savedArticles.map { it.id }).toSet()
            val onlineNow = isDeviceOnline()

            val initialClusters = withContext(Dispatchers.Default) {
                NewsClusterEngine.clusterAndDeduplicate(cachedArticles)
            }
            val initialVisible = withContext(Dispatchers.Default) {
                computeVisibleClusters(
                    allFeedClusters = initialClusters,
                    savedArticles = savedArticles,
                    readIds = initialReadIds,
                    selectedCategory = NewsCategory.ALL,
                    selectedSourceId = null,
                    dateFilter = DateFilterOption.ALL_7_DAYS,
                    sortOption = SearchSortOption.NEWEST,
                    showSavedOnly = false,
                    showUnreadOnly = initialUnreadOnly,
                    showSuggestedOnly = false,
                    searchQuery = ""
                )
            }
            val initialCounts = withContext(Dispatchers.Default) {
                computeCategoryCounts(cachedArticles)
            }
            val initialTopics = withContext(Dispatchers.Default) {
                computeSearchTopics(cachedArticles)
            }

            _uiState.update {
                it.copy(
                    profile = initialProfile,
                    profileInitialized = true,
                    sources = initialSources,
                    readerThemeMode = initialTheme,
                    readerFontScale = initialFontScale,
                    readArticleIds = initialReadIds,
                    notificationsEnabled = initialNotifications,
                    notificationBreakingOnly = initialBreakingOnly,
                    notificationSourceIds = initialNotifSources,
                    notificationCategories = initialNotifCategories,
                    bookmarkedArticleIds = syncedBookmarkIds,
                    savedArticles = savedArticles,
                    readingProgressMap = initialProgress,
                    showUnreadOnly = initialUnreadOnly,
                    dataSaverEnabled = initialDataSaver,
                    isOfflineMode = !onlineNow,
                    articles = cachedArticles,
                    allClusters = initialClusters,
                    visibleClusters = initialVisible,
                    categoryCounts = initialCounts,
                    suggestedSearchTopics = initialTopics,
                    unreadCountInFeed = cachedArticles.count { a -> a.id !in initialReadIds },
                    feedStatus = if (cachedArticles.isNotEmpty() || savedArticles.isNotEmpty()) {
                        FeedStatus.Ready
                    } else {
                        FeedStatus.Loading
                    },
                    statusBanner = if (cleanedWeekly) {
                        "အပတ်စဉ် ဖိုင်ဟောင်းနှင့် ပုံဟောင်းများ ရှင်းလင်းပြီးပါပြီ"
                    } else {
                        null
                    }
                )
            }

            refreshFeeds(showFullLoader = cachedArticles.isEmpty())
            if (isAppInForeground) {
                startAutoUpdateLoop()
            }

            launch {
                prefsRepository.sourcesFlow.collect { latestSources ->
                    _uiState.update { it.copy(sources = latestSources) }
                }
            }
            launch {
                prefsRepository.readerThemeFlow.collect { theme ->
                    _uiState.update { it.copy(readerThemeMode = theme) }
                }
            }
            launch {
                prefsRepository.readerFontScaleFlow.collect { scale ->
                    _uiState.update { it.copy(readerFontScale = scale) }
                }
            }
            launch {
                prefsRepository.notificationsEnabledFlow.collect { enabled ->
                    _uiState.update { it.copy(notificationsEnabled = enabled) }
                }
            }
            launch {
                prefsRepository.dataSaverEnabledFlow.collect { enabled ->
                    _uiState.update { it.copy(dataSaverEnabled = enabled) }
                }
            }
            launch {
                _uiState.collect { state ->
                    val banner = state.statusBanner
                    if (banner == null) {
                        bannerAutoCloseJob?.cancel()
                        lastScheduledBanner = null
                    } else if (banner != lastScheduledBanner) {
                        lastScheduledBanner = banner
                        scheduleBannerAutoClose()
                    }
                }
            }
        }
    }

    private fun registerConnectivityMonitor() {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val wasOffline = _uiState.value.isOfflineMode
                    _uiState.update { it.copy(isOfflineMode = false) }
                    if (wasOffline && isAppInForeground) {
                        refreshFeeds(showFullLoader = false, isAutoUpdate = true)
                    }
                }

                override fun onLost(network: Network) {
                    if (!isDeviceOnline()) {
                        _uiState.update { it.copy(isOfflineMode = true) }
                    }
                }
            }
            connectivityCallback = callback
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
        }.onFailure { err ->
            Log.w(TAG, "Unable to register NetworkCallback", err)
        }
    }

    override fun onCleared() {
        super.onCleared()
        connectivityCallback?.let { cb ->
            val cm = getApplication<Application>()
                .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
        }
        connectivityCallback = null
    }

    fun setAppForeground(inForeground: Boolean) {
        if (isAppInForeground == inForeground) return
        isAppInForeground = inForeground
        if (inForeground) {
            startAutoUpdateLoop()
            val staleMillis = System.currentTimeMillis() - lastFetchCompletedMillis
            if (staleMillis >= 45_000L && _uiState.value.profileInitialized) {
                refreshFeeds(showFullLoader = false, isAutoUpdate = true)
            }
        } else {
            autoUpdateJob?.cancel()
            autoUpdateJob = null
        }
    }

    private fun scheduleBannerAutoClose() {
        bannerAutoCloseJob?.cancel()
        bannerAutoCloseJob = viewModelScope.launch {
            delay(3200L)
            lastScheduledBanner = null
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    private fun startAutoUpdateLoop() {
        autoUpdateJob?.cancel()
        autoUpdateJob = viewModelScope.launch {
            while (isActive) {
                delay(AUTO_UPDATE_INTERVAL_MS)
                if (isAppInForeground) {
                    refreshFeeds(showFullLoader = false, isAutoUpdate = true)
                }
            }
        }
    }

    private fun scheduleRecompute(debounceMs: Long = 0L) {
        recomputeJob?.cancel()
        recomputeJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val snapshot = _uiState.value
            val computed = withContext(Dispatchers.Default) {
                val allClusters = NewsClusterEngine.clusterAndDeduplicate(snapshot.articles)
                val visible = computeVisibleClusters(
                    allFeedClusters = allClusters,
                    savedArticles = snapshot.savedArticles,
                    readIds = snapshot.readArticleIds,
                    selectedCategory = snapshot.selectedCategory,
                    selectedSourceId = snapshot.selectedSourceId,
                    dateFilter = snapshot.dateFilter,
                    sortOption = snapshot.sortOption,
                    showSavedOnly = snapshot.showSavedOnly,
                    showUnreadOnly = snapshot.showUnreadOnly,
                    showSuggestedOnly = snapshot.showSuggestedOnly,
                    searchQuery = snapshot.searchQuery
                )
                val counts = computeCategoryCounts(snapshot.articles)
                val topics = computeSearchTopics(snapshot.articles)
                val unread = snapshot.articles.count { it.id !in snapshot.readArticleIds }
                Triple(allClusters, visible, Triple(counts, topics, unread))
            }
            _uiState.update { current ->
                current.copy(
                    allClusters = computed.first,
                    visibleClusters = computed.second,
                    categoryCounts = computed.third.first,
                    suggestedSearchTopics = computed.third.second,
                    unreadCountInFeed = computed.third.third
                )
            }
        }
    }

    private fun computeVisibleClusters(
        allFeedClusters: List<ArticleCluster>,
        savedArticles: List<NewsArticle>,
        readIds: Set<String>,
        selectedCategory: NewsCategory,
        selectedSourceId: String?,
        dateFilter: DateFilterOption,
        sortOption: SearchSortOption,
        showSavedOnly: Boolean,
        showUnreadOnly: Boolean,
        showSuggestedOnly: Boolean,
        searchQuery: String
    ): List<ArticleCluster> {
        val baseClusters = if (showSavedOnly) {
            savedArticles.map { saved ->
                ArticleCluster(
                    clusterId = "saved_${saved.id}",
                    primaryArticle = saved,
                    relatedReports = listOf(saved)
                )
            }
        } else {
            allFeedClusters
        }

        val effectiveDateFilter = if (showSavedOnly) DateFilterOption.ALL_7_DAYS else dateFilter
        val effectiveCategory = if (showSavedOnly) NewsCategory.ALL else selectedCategory
        val effectiveSource = if (showSavedOnly) null else selectedSourceId

        val filtered = if (showSavedOnly) {
            // For saved bookmarks, include any saved item regardless of 7-day age unless filtered by query/unread
            NewsClusterEngine.filterAndSortClusters(
                clusters = baseClusters,
                query = searchQuery,
                selectedCategory = NewsCategory.ALL,
                selectedSourceId = null,
                dateFilter = DateFilterOption.ALL_7_DAYS,
                unreadOnly = showUnreadOnly,
                readArticleIds = readIds,
                sortOption = sortOption,
                nowMillis = Long.MAX_VALUE / 2
            )
        } else {
            NewsClusterEngine.filterAndSortClusters(
                clusters = baseClusters,
                query = searchQuery,
                selectedCategory = effectiveCategory,
                selectedSourceId = effectiveSource,
                dateFilter = effectiveDateFilter,
                unreadOnly = showUnreadOnly,
                readArticleIds = readIds,
                sortOption = sortOption
            )
        }

        return if (showSuggestedOnly && !showSavedOnly && searchQuery.isBlank()) {
            rankSuggestedClusters(filtered, readIds, savedArticles)
        } else {
            filtered
        }
    }

    private fun rankSuggestedClusters(
        candidates: List<ArticleCluster>,
        readArticleIds: Set<String>,
        savedArticles: List<NewsArticle>
    ): List<ArticleCluster> {
        if (candidates.isEmpty()) return candidates
        val now = System.currentTimeMillis()
        val readArticles = _uiState.value.articles.filter { it.id in readArticleIds }
        val preferredSourceIds = (readArticles + savedArticles)
            .groupingBy { it.sourceId }
            .eachCount()
        val preferredTokens = (readArticles.take(15) + savedArticles.take(15))
            .flatMap { NewsClusterEngine.extractTopicTokens(it.title) }
            .toSet()

        val scored = candidates.map { cluster ->
            val article = cluster.primaryArticle
            val unreadScore = if (article.id !in readArticleIds) 6 else 0
            val multiPublisherScore = if (cluster.publisherCount > 1) cluster.publisherCount * 2 else 0
            val sourceAffinity = (preferredSourceIds[article.sourceId] ?: 0).coerceAtMost(4)
            val topicOverlap = NewsClusterEngine.extractTopicTokens(article.title)
                .count { it in preferredTokens }.coerceAtMost(3) * 3
            val ageHours = ((now - article.publishedEpochMillis).coerceAtLeast(0L)) / 3_600_000L
            val freshnessScore = when {
                ageHours <= 6L -> 5
                ageHours <= 24L -> 3
                ageHours <= 48L -> 1
                else -> 0
            }
            val score = unreadScore + multiPublisherScore + sourceAffinity + topicOverlap + freshnessScore
            cluster to score
        }.sortedWith(
            compareByDescending<Pair<ArticleCluster, Int>> { it.second }
                .thenByDescending { it.first.primaryArticle.publishedEpochMillis }
        )

        val remaining = scored.map { it.first }.toMutableList()
        val result = mutableListOf<ArticleCluster>()
        var lastSourceId: String? = null
        while (remaining.isNotEmpty()) {
            val pickIndex = remaining.indexOfFirst { it.primaryArticle.sourceId != lastSourceId }
                .takeIf { it >= 0 } ?: 0
            val chosen = remaining.removeAt(pickIndex)
            result.add(chosen)
            lastSourceId = chosen.primaryArticle.sourceId
        }
        return result
    }

    private fun computeCategoryCounts(articles: List<NewsArticle>): Map<NewsCategory, Int> {
        return buildMap {
            put(NewsCategory.ALL, articles.size)
            NewsCategory.entries.filter { it != NewsCategory.ALL }.forEach { category ->
                put(category, articles.count { it.category == category })
            }
        }
    }

    private fun computeSearchTopics(articles: List<NewsArticle>): List<String> {
        if (articles.isEmpty()) return emptyList()
        val sourceChips = articles
            .groupingBy { it.sourceName }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(4)

        val keywordChips = articles
            .take(45)
            .flatMap { NewsClusterEngine.extractTopicTokens(it.title) }
            .filter { it.length >= 4 }
            .groupingBy { it }
            .eachCount()
            .entries
            .filter { it.value >= 2 }
            .sortedByDescending { it.value }
            .map { it.key }
            .take(5)

        return (keywordChips + sourceChips).distinct().take(8)
    }

    fun signInReader(name: String, email: String) {
        val cleanName = name.trim().ifBlank { "စာဖတ်သူ" }
        val cleanEmail = email.trim()
        val newProfile = ReaderProfile(
            displayName = cleanName,
            email = cleanEmail,
            isGuest = false,
            isSignedIn = true
        )
        viewModelScope.launch {
            prefsRepository.saveProfile(newProfile)
            _uiState.update { it.copy(profile = newProfile) }
        }
    }

    fun continueAsGuest() {
        val guestProfile = ReaderProfile(
            displayName = "ဧည့်သည် စာဖတ်သူ",
            email = "",
            isGuest = true,
            isSignedIn = true
        )
        viewModelScope.launch {
            prefsRepository.saveProfile(guestProfile)
            _uiState.update { it.copy(profile = guestProfile) }
        }
    }

    fun signOutReader() {
        val signedOut = ReaderProfile(displayName = "", email = "", isGuest = false, isSignedIn = false)
        viewModelScope.launch {
            prefsRepository.saveProfile(signedOut)
            _uiState.update {
                it.copy(
                    profile = signedOut,
                    selectedArticle = null,
                    isFullscreenReader = false
                )
            }
        }
    }

    fun selectCategory(category: NewsCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedSourceId = null,
                showSavedOnly = false,
                showSuggestedOnly = false
            )
        }
        scheduleRecompute()
    }

    fun selectSourceFilter(sourceId: String?) {
        _uiState.update {
            it.copy(
                selectedSourceId = sourceId,
                selectedCategory = if (sourceId != null) NewsCategory.ALL else it.selectedCategory,
                showSavedOnly = false,
                showSuggestedOnly = false
            )
        }
        scheduleRecompute()
    }

    fun setDateFilter(dateFilter: DateFilterOption) {
        _uiState.update { it.copy(dateFilter = dateFilter) }
        scheduleRecompute()
    }

    fun setSortOption(sortOption: SearchSortOption) {
        _uiState.update { it.copy(sortOption = sortOption) }
        scheduleRecompute()
    }

    fun resetSearchFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCategory = NewsCategory.ALL,
                selectedSourceId = null,
                dateFilter = DateFilterOption.ALL_7_DAYS,
                sortOption = SearchSortOption.NEWEST,
                showUnreadOnly = false,
                showSuggestedOnly = false,
                showSavedOnly = false
            )
        }
        scheduleRecompute()
    }

    fun selectSavedOnly(enabled: Boolean = true) {
        _uiState.update {
            it.copy(
                showSavedOnly = enabled,
                showSuggestedOnly = if (enabled) false else it.showSuggestedOnly,
                selectedSourceId = if (enabled) null else it.selectedSourceId
            )
        }
        scheduleRecompute()
    }

    fun toggleSuggestedOnly() {
        _uiState.update {
            val next = !it.showSuggestedOnly
            it.copy(
                showSuggestedOnly = next,
                showSavedOnly = if (next) false else it.showSavedOnly
            )
        }
        scheduleRecompute()
    }

    fun toggleUnreadOnly() {
        val next = !_uiState.value.showUnreadOnly
        viewModelScope.launch {
            prefsRepository.setUnreadOnlyFilter(next)
            _uiState.update { it.copy(showUnreadOnly = next) }
            scheduleRecompute()
        }
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDataSaverEnabled(enabled)
            _uiState.update {
                it.copy(
                    dataSaverEnabled = enabled,
                    statusBanner = if (enabled) {
                        "ဒေတာချွေတာမုဒ် ဖွင့်လိုက်ပါပြီ"
                    } else {
                        null
                    }
                )
            }
            if (enabled) {
                offlineSyncJob?.cancel()
            } else if (isDeviceOnline() && _uiState.value.articles.isNotEmpty()) {
                syncAllArticlesForOffline(_uiState.value.articles)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        scheduleRecompute(debounceMs = if (query.isEmpty()) 0L else 120L)
    }

    fun setReaderTheme(mode: ReaderThemeMode) {
        viewModelScope.launch {
            prefsRepository.setReaderTheme(mode)
            _uiState.update { it.copy(readerThemeMode = mode) }
        }
    }

    fun toggleNightMode() {
        val next = if (_uiState.value.readerThemeMode == ReaderThemeMode.NIGHT_MODE) {
            ReaderThemeMode.READ_MODE
        } else {
            ReaderThemeMode.NIGHT_MODE
        }
        setReaderTheme(next)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotificationsEnabled(enabled)
            _uiState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun openNotificationPrefsDialog() {
        _uiState.update { it.copy(showNotificationPrefsDialog = true) }
    }

    fun dismissNotificationPrefsDialog() {
        _uiState.update { it.copy(showNotificationPrefsDialog = false) }
    }

    fun setNotificationBreakingOnly(breakingOnly: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotificationBreakingOnly(breakingOnly)
            _uiState.update { it.copy(notificationBreakingOnly = breakingOnly) }
        }
    }

    fun toggleNotificationSource(sourceId: String) {
        viewModelScope.launch {
            val current = _uiState.value.notificationSourceIds
            val updated = if (sourceId in current) current - sourceId else current + sourceId
            prefsRepository.setNotificationSourceIds(updated)
            _uiState.update { it.copy(notificationSourceIds = updated) }
        }
    }

    fun toggleNotificationCategory(category: NewsCategory) {
        if (category == NewsCategory.ALL) {
            viewModelScope.launch {
                prefsRepository.setNotificationCategories(emptySet())
                _uiState.update { it.copy(notificationCategories = emptySet()) }
            }
            return
        }
        viewModelScope.launch {
            val current = _uiState.value.notificationCategories
            val updated = if (category in current) current - category else current + category
            prefsRepository.setNotificationCategories(updated)
            _uiState.update { it.copy(notificationCategories = updated) }
        }
    }

    fun resetNotificationFilters() {
        viewModelScope.launch {
            prefsRepository.setNotificationBreakingOnly(false)
            prefsRepository.setNotificationSourceIds(emptySet())
            prefsRepository.setNotificationCategories(emptySet())
            _uiState.update {
                it.copy(
                    notificationBreakingOnly = false,
                    notificationSourceIds = emptySet(),
                    notificationCategories = emptySet()
                )
            }
        }
    }

    fun openCacheManagerDialog() {
        _uiState.update { it.copy(showCacheManagerDialog = true) }
        refreshStorageStats()
    }

    fun dismissCacheManagerDialog() {
        _uiState.update { it.copy(showCacheManagerDialog = false) }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val snapshot = _uiState.value
            val stats = offlineCache.calculateStorageStats(
                feedArticleCount = snapshot.articles.size,
                savedArticleCount = snapshot.savedArticles.size
            )
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    fun syncOfflineNow() {
        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(statusBanner = "အင်တာနက်ချိတ်ဆက်မှုမရှိပါ။ အွန်လိုင်းပြန်ရလျှင် အလိုအလျောက် Sync လုပ်ပေးပါမည်။")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingOffline = true) }
            refreshFeeds(showFullLoader = false)
            if (_uiState.value.articles.isNotEmpty() && !_uiState.value.dataSaverEnabled) {
                syncAllArticlesForOffline(_uiState.value.articles)
            }
            refreshStorageStats()
            _uiState.update {
                it.copy(
                    isSyncingOffline = false,
                    statusBanner = "အော့ဖ်လိုင်းသတင်းများ Sync လုပ်ပြီးပါပြီ"
                )
            }
        }
    }

    fun clearTemporaryCaches() {
        viewModelScope.launch {
            offlineCache.clearNonBookmarkCaches(feedService = feedService, clearFeedJson = false)
            refreshStorageStats()
            _uiState.update {
                it.copy(statusBanner = "ယာယီဖိုင်နှင့် ပုံ Cache များ ရှင်းလင်းပြီးပါပြီ (သိမ်းပြီးသတင်းများ မပျက်ပါ)")
            }
        }
    }

    fun clearAllBookmarks() {
        viewModelScope.launch {
            offlineCache.clearSavedArticles()
            prefsRepository.setBookmarkedIds(emptySet())
            _uiState.update {
                it.copy(
                    savedArticles = emptyList(),
                    bookmarkedArticleIds = emptySet(),
                    showSavedOnly = false,
                    statusBanner = "သိမ်းဆည်းထားသော သတင်းအားလုံး ဖျက်ပြီးပါပြီ"
                )
            }
            scheduleRecompute()
            refreshStorageStats()
        }
    }

    fun openComparisonSheet(cluster: ArticleCluster) {
        _uiState.update { it.copy(comparisonCluster = cluster) }
    }

    fun openComparisonForArticle(article: NewsArticle) {
        val cluster = _uiState.value.clusterForArticle(article) ?: ArticleCluster(
            clusterId = "cluster_${article.id}",
            primaryArticle = article,
            relatedReports = listOf(article)
        )
        _uiState.update { it.copy(comparisonCluster = cluster) }
    }

    fun dismissComparisonSheet() {
        _uiState.update { it.copy(comparisonCluster = null) }
    }

    fun adjustReaderFontScale(delta: Float) {
        viewModelScope.launch {
            val next = (_uiState.value.readerFontScale + delta).coerceIn(0.85f, 1.5f)
            prefsRepository.setReaderFontScale(next)
            _uiState.update { it.copy(readerFontScale = next) }
        }
    }

    fun setFullscreenReader(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreenReader = fullscreen) }
    }

    fun markAllVisibleAsRead() {
        val unreadIds = _uiState.value.visibleClusters
            .flatMap { cluster -> cluster.relatedReports.map { it.id } }
            .filter { it !in _uiState.value.readArticleIds }
            .distinct()
        if (unreadIds.isEmpty()) return

        viewModelScope.launch {
            prefsRepository.markAllArticlesRead(unreadIds)
            _uiState.update {
                it.copy(
                    readArticleIds = it.readArticleIds + unreadIds,
                    statusBanner = "သတင်း ${unreadIds.size} ပုဒ်ကို ဖတ်ပြီးသားအဖြစ် မှတ်သားပြီးပါပြီ"
                )
            }
            scheduleRecompute()
        }
    }

    fun toggleBookmark(article: NewsArticle) {
        viewModelScope.launch {
            val state = _uiState.value
            val isCurrentlySaved = article.id in state.bookmarkedArticleIds ||
                state.savedArticles.any { it.id == article.id }

            val updatedSavedList = if (isCurrentlySaved) {
                state.savedArticles.filterNot { it.id == article.id }
            } else {
                val cachedBody = feedService.getCachedFullArticle(article.articleUrl)
                val bestArticle = if (!cachedBody.isNullOrBlank() && cachedBody.length > article.content.length) {
                    article.copy(content = cachedBody)
                } else {
                    article
                }
                listOf(bestArticle) + state.savedArticles.filterNot { it.id == article.id }
            }
            val updatedBookmarkIds = updatedSavedList.map { it.id }.toSet()

            prefsRepository.setBookmarkedIds(updatedBookmarkIds)
            offlineCache.saveSavedArticles(updatedSavedList)

            _uiState.update {
                it.copy(
                    savedArticles = updatedSavedList,
                    bookmarkedArticleIds = updatedBookmarkIds,
                    statusBanner = if (isCurrentlySaved) {
                        "သိမ်းဆည်းထားမှုမှ ဖယ်ရှားပြီးပါပြီ"
                    } else {
                        "အော့ဖ်လိုင်းဖတ်ရန် သိမ်းဆည်းပြီးပါပြီ"
                    }
                )
            }
            scheduleRecompute()

            if (!isCurrentlySaved && isDeviceOnline() &&
                (article.content.length < 450 || !article.content.contains("\n\n"))
            ) {
                val fullText = runCatching {
                    feedService.fetchFullArticleParagraphs(article.articleUrl)
                }.getOrNull()
                if (!fullText.isNullOrBlank() && fullText.length > article.content.length) {
                    val enriched = article.copy(content = fullText)
                    val refreshedSaved = _uiState.value.savedArticles.map {
                        if (it.id == article.id) enriched else it
                    }
                    offlineCache.saveSavedArticles(refreshedSaved)
                    _uiState.update { current ->
                        current.copy(
                            savedArticles = refreshedSaved,
                            selectedArticle = if (current.selectedArticle?.id == article.id) enriched else current.selectedArticle
                        )
                    }
                    scheduleRecompute()
                }
            }
        }
    }

    fun saveReadingProgress(articleId: String, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        val prev = _uiState.value.readingProgressMap[articleId] ?: 0f
        if (kotlin.math.abs(clamped - prev) < 0.03f && clamped < 0.98f) return

        viewModelScope.launch {
            prefsRepository.saveReadingProgress(articleId, clamped)
            _uiState.update {
                it.copy(readingProgressMap = it.readingProgressMap + (articleId to clamped))
            }
        }
    }

    fun refreshFeeds(
        showFullLoader: Boolean = false,
        isAutoUpdate: Boolean = false
    ) {
        if (refreshJob?.isActive == true && isAutoUpdate) {
            return
        }
        if (!isAutoUpdate) {
            refreshJob?.cancel()
        }
        refreshJob = viewModelScope.launch {
            val activeSources = _uiState.value.sources.filter { it.isEnabled }
            if (activeSources.isEmpty()) {
                offlineCache.saveArticles(emptyList())
                _uiState.update {
                    it.copy(
                        articles = emptyList(),
                        feedStatus = FeedStatus.Ready,
                        isRefreshing = false
                    )
                }
                scheduleRecompute()
                return@launch
            }

            val onlineNow = isDeviceOnline()
            val cutoffMillis = System.currentTimeMillis() - SEVEN_DAYS_MILLIS
            val activeSourceIds = activeSources.map { it.id }.toSet()

            if (!onlineNow) {
                val cached = offlineCache.loadArticles()
                    .filter { it.sourceId in activeSourceIds && it.publishedEpochMillis >= cutoffMillis }
                _uiState.update {
                    it.copy(
                        articles = cached,
                        isOfflineMode = true,
                        isRefreshing = false,
                        feedStatus = if (cached.isNotEmpty() || it.savedArticles.isNotEmpty()) {
                            FeedStatus.Ready
                        } else {
                            FeedStatus.Error("အင်တာနက်ချိတ်ဆက်မှုမရှိပါ။ အွန်လိုင်းချိတ်ဆက်ပြီး သတင်းများကို သိမ်းဆည်းပါ။")
                        }
                    )
                }
                scheduleRecompute()
                return@launch
            }

            _uiState.update {
                it.copy(
                    isOfflineMode = false,
                    feedStatus = if (showFullLoader && it.articles.isEmpty()) FeedStatus.Loading else it.feedStatus,
                    isRefreshing = !isAutoUpdate || it.articles.isEmpty(),
                    statusBanner = if (isAutoUpdate) it.statusBanner else null
                )
            }

            try {
                val fetchedRecent = coroutineScope {
                    activeSources.map { source ->
                        async {
                            withTimeoutOrNull(14_000L) {
                                runCatching {
                                    feedService.fetchArticles(source)
                                }.onFailure { err ->
                                    Log.w(TAG, "Source fetch failed for ${source.name}", err)
                                }.getOrDefault(emptyList())
                            } ?: emptyList()
                        }
                    }.awaitAll()
                }.flatten()
                    .filter { it.publishedEpochMillis >= cutoffMillis }
                    .distinctBy { it.articleUrl }
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedEpochMillis }

                val existingMap = _uiState.value.articles.associateBy { it.articleUrl }
                val htmlSourceIds = activeSources.filter { it.isHtmlWebsite }.map { it.id }.toSet()

                val mergedArticles = if (fetchedRecent.isNotEmpty()) {
                    fetchedRecent.map { fresh ->
                        val existing = existingMap[fresh.articleUrl]
                        if (existing != null) {
                            val stableEpoch = if (
                                fresh.sourceId in htmlSourceIds ||
                                (fresh.publishedEpochMillis > existing.publishedEpochMillis &&
                                    (fresh.publishedEpochMillis - existing.publishedEpochMillis) < 3_600_000L)
                            ) {
                                existing.publishedEpochMillis
                            } else {
                                fresh.publishedEpochMillis
                            }
                            val stableLabel = if (stableEpoch == existing.publishedEpochMillis) {
                                existing.publishedLabel
                            } else {
                                fresh.publishedLabel
                            }
                            fresh.copy(
                                content = if (existing.content.length > fresh.content.length) existing.content else fresh.content,
                                publishedEpochMillis = stableEpoch,
                                publishedLabel = stableLabel
                            )
                        } else {
                            fresh
                        }
                    }.sortedWith(
                        compareByDescending<NewsArticle> { it.publishedEpochMillis }
                            .thenBy { it.id }
                    )
                } else {
                    _uiState.value.articles
                        .filter { it.sourceId in activeSourceIds && it.publishedEpochMillis >= cutoffMillis }
                }

                // Compute clustering, counts, and visible feed off the Main thread
                val snapshotBefore = _uiState.value
                val derived = withContext(Dispatchers.Default) {
                    val clusters = NewsClusterEngine.clusterAndDeduplicate(mergedArticles)
                    val visible = computeVisibleClusters(
                        allFeedClusters = clusters,
                        savedArticles = snapshotBefore.savedArticles,
                        readIds = snapshotBefore.readArticleIds,
                        selectedCategory = snapshotBefore.selectedCategory,
                        selectedSourceId = snapshotBefore.selectedSourceId,
                        dateFilter = snapshotBefore.dateFilter,
                        sortOption = snapshotBefore.sortOption,
                        showSavedOnly = snapshotBefore.showSavedOnly,
                        showUnreadOnly = snapshotBefore.showUnreadOnly,
                        showSuggestedOnly = snapshotBefore.showSuggestedOnly,
                        searchQuery = snapshotBefore.searchQuery
                    )
                    val counts = computeCategoryCounts(mergedArticles)
                    val topics = computeSearchTopics(mergedArticles)
                    val unread = mergedArticles.count { it.id !in snapshotBefore.readArticleIds }
                    Triple(clusters, visible, Triple(counts, topics, unread))
                }

                val updatedTime = formatCurrentMyanmarTime()
                var bannerMessage = _uiState.value.statusBanner
                var newlyAddedCount = 0

                if (fetchedRecent.isNotEmpty()) {
                    if (knownArticleUrls.isEmpty()) {
                        knownArticleUrls = fetchedRecent.map { it.articleUrl }.take(1500).toSet()
                        notifiedClusterKeys = derived.first.map { it.clusterId }.take(600).toSet()
                        prefsRepository.saveKnownArticleUrls(knownArticleUrls)
                        prefsRepository.saveNotifiedClusterKeys(notifiedClusterKeys)
                    } else {
                        val newlyAdded = fetchedRecent.filter { it.articleUrl !in knownArticleUrls }
                        if (newlyAdded.isNotEmpty()) {
                            newlyAddedCount = newlyAdded.size
                            knownArticleUrls = (fetchedRecent.map { it.articleUrl } + knownArticleUrls)
                                .distinct()
                                .take(1500)
                                .toSet()
                            prefsRepository.saveKnownArticleUrls(knownArticleUrls)

                            val newUrlSet = newlyAdded.map { it.articleUrl }.toSet()
                            val stateNow = _uiState.value
                            val updatedSites = newlyAdded.map { it.sourceName }.distinct()
                            bannerMessage = "သတင်းအသစ် ${newlyAdded.size} ပုဒ် • ${updatedSites.joinToString(", ")}"

                            if (stateNow.notificationsEnabled) {
                                val candidateClusters = derived.first.filter { cluster ->
                                    cluster.clusterId !in notifiedClusterKeys &&
                                        cluster.relatedReports.any { it.articleUrl in newUrlSet } &&
                                        (stateNow.notificationSourceIds.isEmpty() ||
                                            cluster.relatedReports.any { it.sourceId in stateNow.notificationSourceIds }) &&
                                        (stateNow.notificationCategories.isEmpty() ||
                                            cluster.relatedReports.any { it.category in stateNow.notificationCategories }) &&
                                        (!stateNow.notificationBreakingOnly ||
                                            NewsClusterEngine.isImportantBreakingStory(cluster))
                                }

                                if (candidateClusters.isNotEmpty()) {
                                    val hasBreaking = candidateClusters.any {
                                        NewsClusterEngine.isImportantBreakingStory(it)
                                    }
                                    notificationHelper.notifyNewArticles(
                                        newArticles = candidateClusters.map { it.primaryArticle },
                                        isBreakingHighlight = hasBreaking
                                    )
                                    notifiedClusterKeys = (candidateClusters.map { it.clusterId } + notifiedClusterKeys)
                                        .distinct()
                                        .take(600)
                                        .toSet()
                                    prefsRepository.saveNotifiedClusterKeys(notifiedClusterKeys)
                                }
                            }
                        }
                    }
                }

                offlineCache.saveArticles(mergedArticles)
                lastFetchCompletedMillis = System.currentTimeMillis()

                _uiState.update { state ->
                    val updatedSelected = state.selectedArticle?.let { sel ->
                        val found = mergedArticles.find { it.id == sel.id }
                        if (found != null && found.content.length > sel.content.length) found else sel
                    }
                    val updatedComparison = state.comparisonCluster?.let { prevCluster ->
                        derived.first.find { it.clusterId == prevCluster.clusterId } ?: prevCluster
                    }
                    state.copy(
                        articles = mergedArticles,
                        allClusters = derived.first,
                        visibleClusters = derived.second,
                        categoryCounts = derived.third.first,
                        suggestedSearchTopics = derived.third.second,
                        unreadCountInFeed = derived.third.third,
                        selectedArticle = updatedSelected,
                        comparisonCluster = updatedComparison,
                        isOfflineMode = fetchedRecent.isEmpty() && mergedArticles.isNotEmpty(),
                        feedStatus = if (mergedArticles.isEmpty() && state.savedArticles.isEmpty()) {
                            FeedStatus.Error("လွန်ခဲ့သော ၇ ရက်အတွင်း သတင်းများ ရယူ၍မရနိုင်ပါ။")
                        } else {
                            FeedStatus.Ready
                        },
                        isRefreshing = false,
                        pendingNewArticlesCount = if (isAutoUpdate && newlyAddedCount > 0) newlyAddedCount else 0,
                        lastUpdatedLabel = if (fetchedRecent.isNotEmpty()) updatedTime else state.lastUpdatedLabel,
                        statusBanner = bannerMessage
                    )
                }

                if (mergedArticles.isNotEmpty() && !_uiState.value.dataSaverEnabled) {
                    syncAllArticlesForOffline(mergedArticles)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed refreshing feeds", e)
                val cached = offlineCache.loadArticles()
                _uiState.update {
                    it.copy(
                        articles = cached.ifEmpty { it.articles },
                        isOfflineMode = cached.isNotEmpty(),
                        feedStatus = if (cached.isNotEmpty() || it.articles.isNotEmpty() || it.savedArticles.isNotEmpty()) {
                            FeedStatus.Ready
                        } else {
                            FeedStatus.Error(e.localizedMessage ?: "သတင်းများ ဖွင့်၍မရပါ။")
                        },
                        isRefreshing = false
                    )
                }
                scheduleRecompute()
            }
        }
    }

    private fun syncAllArticlesForOffline(articles: List<NewsArticle>) {
        if (_uiState.value.dataSaverEnabled) return

        offlineSyncJob?.cancel()
        offlineSyncJob = viewModelScope.launch {
            val app = getApplication<Application>()
            val imageLoader = app.imageLoader
            articles.mapNotNull { it.imageUrl }
                .distinct()
                .take(45)
                .forEach { imageUrl ->
                    val request = ImageRequest.Builder(app)
                        .data(imageUrl)
                        .size(320, 280)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .build()
                    imageLoader.enqueue(request)
                }

            val pendingArticles = articles
                .filter { it.content.length < 450 || !it.content.contains("\n\n") }
                .take(36)
            if (pendingArticles.isEmpty()) return@launch

            val limiter = Semaphore(3)
            val resolvedMap = ConcurrentHashMap<String, String>()

            coroutineScope {
                pendingArticles.map { article ->
                    async {
                        limiter.withPermit {
                            runCatching {
                                val fullText = feedService.fetchFullArticleParagraphs(article.articleUrl)
                                if (!fullText.isNullOrBlank() && fullText.length > article.content.length) {
                                    resolvedMap[article.id] = fullText
                                }
                            }
                        }
                    }
                }.awaitAll()
            }

            if (resolvedMap.isEmpty()) return@launch

            _uiState.update { state ->
                val updatedList = state.articles.map { art ->
                    val body = resolvedMap[art.id]
                    if (body != null && body.length > art.content.length) art.copy(content = body) else art
                }
                val updatedSaved = state.savedArticles.map { art ->
                    val body = resolvedMap[art.id]
                    if (body != null && body.length > art.content.length) art.copy(content = body) else art
                }
                val updatedSelected = state.selectedArticle?.let { sel ->
                    val body = resolvedMap[sel.id]
                    if (body != null && body.length > sel.content.length) sel.copy(content = body) else sel
                }
                state.copy(
                    articles = updatedList,
                    savedArticles = updatedSaved,
                    selectedArticle = updatedSelected
                )
            }
            scheduleRecompute()

            offlineCache.saveArticles(_uiState.value.articles)
            if (_uiState.value.savedArticles.isNotEmpty()) {
                offlineCache.saveSavedArticles(_uiState.value.savedArticles)
            }
        }
    }

    fun openArticleByUrl(articleUrl: String) {
        val match = _uiState.value.articles.find { it.articleUrl == articleUrl }
            ?: _uiState.value.savedArticles.find { it.articleUrl == articleUrl }
        if (match != null) {
            openArticle(match)
        }
    }

    fun openArticle(article: NewsArticle, preserveQueue: Boolean = false) {
        viewModelScope.launch {
            prefsRepository.markArticleRead(article.id)
        }

        val queueIds = if (preserveQueue && _uiState.value.readerQueueIds.isNotEmpty()) {
            _uiState.value.readerQueueIds
        } else {
            val currentVisible = _uiState.value.visibleArticles.map { it.id }
            if (article.id in currentVisible) currentVisible else listOf(article.id) + currentVisible
        }

        val cachedBody = feedService.getCachedFullArticle(article.articleUrl)
        val initialArticle = if (!cachedBody.isNullOrBlank() && cachedBody.length > article.content.length) {
            article.copy(content = cachedBody)
        } else {
            article
        }

        val alreadyComplete = initialArticle.content.length >= 450 && initialArticle.content.contains("\n\n")
        val onlineNow = isDeviceOnline()

        _uiState.update {
            it.copy(
                readArticleIds = it.readArticleIds + article.id,
                readerQueueIds = queueIds,
                selectedArticle = initialArticle,
                comparisonCluster = null,
                isLoadingFullArticle = onlineNow && cachedBody == null && !alreadyComplete
            )
        }
        scheduleRecompute()

        if (!onlineNow || cachedBody != null || alreadyComplete) return

        viewModelScope.launch {
            try {
                val fetchedFullBody = feedService.fetchFullArticleParagraphs(article.articleUrl)
                val bestBody = if (!fetchedFullBody.isNullOrBlank() && fetchedFullBody.length > initialArticle.content.length) {
                    fetchedFullBody
                } else {
                    initialArticle.content
                }
                val updatedArticle = initialArticle.copy(content = bestBody)
                var updatedListSnapshot: List<NewsArticle> = emptyList()
                var updatedSavedSnapshot: List<NewsArticle> = emptyList()
                _uiState.update { state ->
                    val newList = state.articles.map { if (it.id == article.id) updatedArticle else it }
                    val newSaved = state.savedArticles.map { if (it.id == article.id) updatedArticle else it }
                    updatedListSnapshot = newList
                    updatedSavedSnapshot = newSaved
                    state.copy(
                        selectedArticle = if (state.selectedArticle?.id == article.id) updatedArticle else state.selectedArticle,
                        articles = newList,
                        savedArticles = newSaved,
                        isLoadingFullArticle = false
                    )
                }
                if (updatedListSnapshot.isNotEmpty()) {
                    offlineCache.saveArticles(updatedListSnapshot)
                }
                if (updatedSavedSnapshot.isNotEmpty()) {
                    offlineCache.saveSavedArticles(updatedSavedSnapshot)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingFullArticle = false) }
            }
        }
    }

    fun openPreviousArticle() {
        val state = _uiState.value
        val currentId = state.selectedArticle?.id ?: return
        val queue = state.activeReaderQueue
        val idx = queue.indexOfFirst { it.id == currentId }
        if (idx > 0) {
            openArticle(queue[idx - 1], preserveQueue = true)
        }
    }

    fun openNextArticle() {
        val state = _uiState.value
        val currentId = state.selectedArticle?.id ?: return
        val queue = state.activeReaderQueue
        val idx = queue.indexOfFirst { it.id == currentId }
        if (idx in 0 until (queue.size - 1)) {
            openArticle(queue[idx + 1], preserveQueue = true)
        }
    }

    fun closeArticle() {
        _uiState.update {
            it.copy(
                selectedArticle = null,
                readerQueueIds = emptyList(),
                isLoadingFullArticle = false,
                isFullscreenReader = false
            )
        }
    }

    fun openAddSourceDialog() {
        _uiState.update { it.copy(showAddSourceDialog = true, addSourceError = null) }
    }

    fun dismissAddSourceDialog() {
        _uiState.update { it.copy(showAddSourceDialog = false, addSourceError = null, isAddingSource = false) }
    }

    fun openCreditsPolicyDialog() {
        _uiState.update { it.copy(showCreditsPolicyDialog = true) }
    }

    fun dismissCreditsPolicyDialog() {
        _uiState.update { it.copy(showCreditsPolicyDialog = false) }
    }

    fun addWebsiteSource(url: String, customName: String, category: NewsCategory) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) {
            _uiState.update { it.copy(addSourceError = "သတင်းဝက်ဘ်ဆိုဒ် သို့မဟုတ် RSS လင့်ခ် ထည့်သွင်းပါ။") }
            return
        }

        val targetCategory = if (category == NewsCategory.ALL) NewsCategory.BURMA else category

        viewModelScope.launch {
            _uiState.update { it.copy(isAddingSource = true, addSourceError = null) }
            try {
                val discovered = feedService.discoverWebsiteFeed(trimmedUrl, customName, targetCategory)
                val newSource = NewsSource(
                    id = discovered.sourceId,
                    name = discovered.name,
                    websiteUrl = discovered.websiteUrl,
                    feedUrl = discovered.feedUrl,
                    category = targetCategory,
                    isEnabled = true,
                    isDefault = false,
                    isHtmlWebsite = discovered.isHtmlWebsite
                )

                val existing = _uiState.value.sources
                val existingSource = existing.find {
                    it.feedUrl.equals(newSource.feedUrl, ignoreCase = true) ||
                        it.websiteUrl.equals(newSource.websiteUrl, ignoreCase = true)
                }
                if (existingSource != null) {
                    _uiState.update {
                        it.copy(
                            isAddingSource = false,
                            addSourceError = "ဤသတင်းဝက်ဘ်ဆိုဒ်ကို ထည့်သွင်းပြီးသား ဖြစ်ပါသည်။"
                        )
                    }
                    return@launch
                }

                val updatedSources = listOf(newSource) + existing
                prefsRepository.saveSources(updatedSources)

                val cutoffMillis = System.currentTimeMillis() - SEVEN_DAYS_MILLIS
                val immediateArticles = discovered.initialArticles
                    .filter { it.publishedEpochMillis >= cutoffMillis }

                val mergedArticles = (immediateArticles + _uiState.value.articles)
                    .distinctBy { it.articleUrl }
                    .sortedByDescending { it.publishedEpochMillis }

                if (immediateArticles.isNotEmpty()) {
                    knownArticleUrls = (immediateArticles.map { it.articleUrl } + knownArticleUrls)
                        .distinct()
                        .take(1500)
                        .toSet()
                    prefsRepository.saveKnownArticleUrls(knownArticleUrls)
                    offlineCache.saveArticles(mergedArticles)
                }

                val updatedTime = formatCurrentMyanmarTime()
                _uiState.update {
                    it.copy(
                        sources = updatedSources,
                        articles = mergedArticles,
                        feedStatus = FeedStatus.Ready,
                        isOfflineMode = false,
                        isAddingSource = false,
                        showAddSourceDialog = false,
                        selectedCategory = NewsCategory.ALL,
                        selectedSourceId = newSource.id,
                        showSavedOnly = false,
                        lastUpdatedLabel = updatedTime,
                        statusBanner = "${newSource.name} မှ သတင်း ${immediateArticles.size} ပုဒ် ချက်ချင်းတင်ပြီးပါပြီ"
                    )
                }
                scheduleRecompute()

                if (immediateArticles.isNotEmpty() && !_uiState.value.dataSaverEnabled) {
                    syncAllArticlesForOffline(immediateArticles)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error adding website source", e)
                _uiState.update {
                    it.copy(
                        isAddingSource = false,
                        addSourceError = e.message ?: "ဝက်ဘ်ဆိုဒ်သို့ ချိတ်ဆက်၍မရပါ။ URL ကို စစ်ဆေးပါ။"
                    )
                }
            }
        }
    }

    fun toggleSourceEnabled(sourceId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.sources.map {
                if (it.id == sourceId) it.copy(isEnabled = !it.isEnabled) else it
            }
            prefsRepository.saveSources(updated)
            _uiState.update { it.copy(sources = updated) }
            refreshFeeds(showFullLoader = false)
        }
    }

    fun removeSource(sourceId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.sources.filterNot { it.id == sourceId }
            prefsRepository.saveSources(updated)
            val remainingArticles = _uiState.value.articles.filterNot { it.sourceId == sourceId }
            offlineCache.saveArticles(remainingArticles)
            _uiState.update {
                it.copy(
                    sources = updated,
                    articles = remainingArticles,
                    selectedSourceId = if (it.selectedSourceId == sourceId) null else it.selectedSourceId
                )
            }
            scheduleRecompute()
        }
    }

    fun restoreDefaultSources() {
        viewModelScope.launch {
            val current = _uiState.value.sources
            val merged = (current + DefaultNewsSources.presets).distinctBy { it.feedUrl.lowercase() }
            prefsRepository.saveSources(merged)
            _uiState.update { it.copy(sources = merged) }
            refreshFeeds(showFullLoader = false)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun clearPendingNewArticlesCount() {
        if (_uiState.value.pendingNewArticlesCount > 0) {
            _uiState.update { it.copy(pendingNewArticlesCount = 0) }
        }
    }

    private fun isDeviceOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun formatCurrentMyanmarTime(): String {
        val fmt = SimpleDateFormat("dd MMM • hh:mm a", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("Asia/Yangon")
        }
        return "${fmt.format(Date())} MMT"
    }
}
