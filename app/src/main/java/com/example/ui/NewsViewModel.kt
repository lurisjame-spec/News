package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DefaultNewsSources
import com.example.data.NewsFeedService
import com.example.data.PlaceholderTranslationRepository
import com.example.data.SourcePreferencesRepository
import com.example.data.TranslationRepository
import com.example.model.FacebookPageSource
import com.example.model.FacebookViewMode
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.TimeFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray

private const val TAG = "NewsViewModel"
private const val THREE_DAYS_MILLIS = 3L * 24L * 60L * 60L * 1000L

sealed interface FeedStatus {
    data object Loading : FeedStatus
    data object Ready : FeedStatus
    data class Error(val message: String) : FeedStatus
}

data class NewsUiState(
    val viewMode: FacebookViewMode = FacebookViewMode.LIVE_PAGE,
    val timeFilter: TimeFilter = TimeFilter.LAST_3_DAYS,
    val searchQuery: String = "",
    val autoTranslateBurmese: Boolean = true,
    val sources: List<NewsSource> = emptyList(),
    val facebookPages: List<FacebookPageSource> = DefaultNewsSources.defaultFacebookPages,
    val activeFacebookPage: FacebookPageSource = DefaultNewsSources.defaultFacebookPages.first(),
    val articles: List<NewsArticle> = emptyList(),
    val selectedArticle: NewsArticle? = null,
    val isExtractingPosts: Boolean = false,
    val isRefreshing: Boolean = false,
    val isAddingSource: Boolean = false,
    val addSourceError: String? = null,
    val showAddSourceDialog: Boolean = false,
    val statusBanner: String? = null
) {
    val visibleArticles: List<NewsArticle>
        get() {
            val query = searchQuery.trim()
            val minEpoch = if (timeFilter == TimeFilter.LAST_3_DAYS) {
                System.currentTimeMillis() - THREE_DAYS_MILLIS
            } else {
                0L
            }
            return articles.filter { article ->
                val timeMatches = article.publishedEpochMillis >= minEpoch
                val queryMatches = query.isEmpty() ||
                    article.originalTitle.contains(query, ignoreCase = true) ||
                    article.originalSummary.contains(query, ignoreCase = true) ||
                    (article.translatedTitle?.contains(query, ignoreCase = true) == true) ||
                    article.sourceName.contains(query, ignoreCase = true)
                timeMatches && queryMatches
            }
        }
}

class NewsViewModel(application: Application) : AndroidViewModel(application) {

    private val translationRepository: TranslationRepository = PlaceholderTranslationRepository()
    private val feedService = NewsFeedService(translationRepository)
    private val prefsRepository = SourcePreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(NewsUiState())
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val initialSources = prefsRepository.sourcesFlow.first()
            val initialFbPages = prefsRepository.facebookPagesFlow.first()
            val initialAutoTranslate = prefsRepository.autoTranslateFlow.first()
            _uiState.update {
                it.copy(
                    sources = initialSources,
                    facebookPages = initialFbPages,
                    activeFacebookPage = initialFbPages.first(),
                    autoTranslateBurmese = initialAutoTranslate
                )
            }
            if (initialSources.isNotEmpty()) {
                refreshRssFeeds()
            }

            launch {
                prefsRepository.sourcesFlow.collect { latestSources ->
                    _uiState.update { it.copy(sources = latestSources) }
                }
            }
            launch {
                prefsRepository.facebookPagesFlow.collect { latestPages ->
                    _uiState.update { state ->
                        val activeStillExists = latestPages.find { it.id == state.activeFacebookPage.id }
                        state.copy(
                            facebookPages = latestPages,
                            activeFacebookPage = activeStillExists ?: latestPages.first()
                        )
                    }
                }
            }
            launch {
                prefsRepository.autoTranslateFlow.collect { enabled ->
                    _uiState.update { it.copy(autoTranslateBurmese = enabled) }
                }
            }
        }
    }

    fun selectFacebookPage(page: FacebookPageSource) {
        _uiState.update {
            it.copy(
                activeFacebookPage = page,
                selectedArticle = null
            )
        }
    }

    fun setViewMode(mode: FacebookViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setTimeFilter(filter: TimeFilter) {
        _uiState.update { it.copy(timeFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setExtractingPosts(extracting: Boolean) {
        _uiState.update { it.copy(isExtractingPosts = extracting) }
    }

    fun onExtractedFacebookPosts(
        page: FacebookPageSource,
        rawJsonArrayString: String,
        switchToCards: Boolean = true
    ) {
        viewModelScope.launch {
            try {
                val cleanJson = rawJsonArrayString.trim()
                    .removeSurrounding("\"")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")

                val array = runCatching { JSONArray(rawJsonArrayString) }.getOrNull()
                    ?: runCatching { JSONArray(cleanJson) }.getOrNull()

                if (array == null || array.length() == 0) {
                    _uiState.update {
                        it.copy(
                            isExtractingPosts = false,
                            viewMode = if (switchToCards) FacebookViewMode.POST_CARDS else it.viewMode,
                            statusBanner = "No posts detected yet. Scroll down on Live Page or log in if prompted, then tap Extract Posts."
                        )
                    }
                    return@launch
                }

                val autoTranslate = _uiState.value.autoTranslateBurmese
                val extracted = mutableListOf<NewsArticle>()
                val now = System.currentTimeMillis()

                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.length < 15) continue
                    val link = obj.optString("url").trim().ifBlank { page.pageUrl }
                    val image = obj.optString("image").trim().takeIf { it.startsWith("http") }
                    val timeLabel = obj.optString("time").trim().ifBlank { "Recent" }
                    val epoch = parseRelativeFacebookTime(timeLabel, now - i * 60_000L)

                    val headline = text.lineSequence().firstOrNull { it.isNotBlank() }?.take(120) ?: text.take(120)
                    val isBurmese = translationRepository.containsBurmeseScript(text)

                    val baseArticle = NewsArticle(
                        id = "fb_${page.id}_${text.hashCode()}",
                        sourceId = page.id,
                        sourceName = page.name,
                        category = NewsCategory.ALL,
                        originalTitle = headline,
                        originalSummary = text.take(260),
                        originalContent = text,
                        isBurmeseNative = isBurmese,
                        articleUrl = link,
                        imageUrl = image,
                        publishedLabel = timeLabel,
                        publishedEpochMillis = epoch,
                        author = page.name
                    )

                    val finalArticle = if (!isBurmese && autoTranslate) {
                        val tr = translationRepository.translateArticleToBurmese(
                            title = baseArticle.originalTitle,
                            summary = baseArticle.originalSummary,
                            body = baseArticle.originalContent,
                            category = NewsCategory.ALL
                        )
                        baseArticle.copy(
                            translatedTitle = tr.titleMy,
                            translatedSummary = tr.summaryMy,
                            translatedContent = tr.bodyMy,
                            isSampleTranslation = tr.isSamplePlaceholder,
                            translationNotice = tr.notice
                        )
                    } else {
                        baseArticle
                    }
                    extracted.add(finalArticle)
                }

                val merged = (extracted + _uiState.value.articles)
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedEpochMillis }

                _uiState.update {
                    it.copy(
                        articles = merged,
                        isExtractingPosts = false,
                        viewMode = if (switchToCards) FacebookViewMode.POST_CARDS else it.viewMode,
                        statusBanner = if (extracted.isNotEmpty()) {
                            "Extracted ${extracted.size} posts from ${page.name}"
                        } else {
                            "No posts detected yet. Scroll on Live Page and try extracting again."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed parsing extracted Facebook posts", e)
                _uiState.update {
                    it.copy(
                        isExtractingPosts = false,
                        statusBanner = "Could not extract posts from this view."
                    )
                }
            }
        }
    }

    private fun parseRelativeFacebookTime(label: String, fallbackMillis: Long): Long {
        val lower = label.lowercase().trim()
        val now = System.currentTimeMillis()
        val num = Regex("(\\d+)").find(lower)?.groupValues?.getOrNull(1)?.toLongOrNull()
        return when {
            lower.contains("just now") -> now
            lower.contains("yesterday") -> now - 24L * 3600_000L
            num != null && (lower.endsWith("m") || lower.contains("min")) -> now - num * 60_000L
            num != null && (lower.endsWith("h") || lower.contains("hr") || lower.contains("hour")) ->
                now - num * 3600_000L
            num != null && (lower.endsWith("d") || lower.contains("day")) ->
                now - num * 24L * 3600_000L
            num != null && (lower.endsWith("w") || lower.contains("wk") || lower.contains("week")) ->
                now - num * 7L * 24L * 3600_000L
            else -> fallbackMillis
        }
    }

    fun toggleAutoTranslate(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAutoTranslate(enabled)
            _uiState.update { it.copy(autoTranslateBurmese = enabled) }
            if (enabled) {
                translateExistingArticles()
            } else {
                _uiState.update { state ->
                    state.copy(
                        articles = state.articles.map { article ->
                            if (article.isBurmeseNative) article
                            else article.copy(
                                translatedTitle = null,
                                translatedSummary = null,
                                translatedContent = null,
                                isSampleTranslation = false,
                                translationNotice = null
                            )
                        },
                        selectedArticle = state.selectedArticle?.let { sel ->
                            if (sel.isBurmeseNative) sel
                            else sel.copy(
                                translatedTitle = null,
                                translatedSummary = null,
                                translatedContent = null,
                                isSampleTranslation = false,
                                translationNotice = null
                            )
                        }
                    )
                }
            }
        }
    }

    private suspend fun translateExistingArticles() {
        val currentArticles = _uiState.value.articles
        val updated = currentArticles.map { article ->
            if (!article.isBurmeseNative && article.translatedTitle == null) {
                val translation = translationRepository.translateArticleToBurmese(
                    title = article.originalTitle,
                    summary = article.originalSummary,
                    body = article.originalContent,
                    category = article.category
                )
                article.copy(
                    translatedTitle = translation.titleMy,
                    translatedSummary = translation.summaryMy,
                    translatedContent = translation.bodyMy,
                    isSampleTranslation = translation.isSamplePlaceholder,
                    translationNotice = translation.notice
                )
            } else {
                article
            }
        }
        _uiState.update { state ->
            val updatedSelected = state.selectedArticle?.let { sel ->
                updated.find { it.id == sel.id } ?: sel
            }
            state.copy(articles = updated, selectedArticle = updatedSelected)
        }
    }

    fun refreshRssFeeds() {
        viewModelScope.launch {
            val activeSources = _uiState.value.sources.filter { it.isEnabled }
            if (activeSources.isEmpty()) return@launch

            _uiState.update { it.copy(isRefreshing = true) }
            try {
                val autoTranslate = _uiState.value.autoTranslateBurmese
                val rssArticles = coroutineScope {
                    activeSources.map { source ->
                        async {
                            runCatching {
                                feedService.fetchArticles(source, autoTranslate)
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll()
                }.flatten()

                val merged = (rssArticles + _uiState.value.articles)
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedEpochMillis }

                _uiState.update {
                    it.copy(
                        articles = merged,
                        isRefreshing = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed refreshing Facebook RSS bridges", e)
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun openArticle(article: NewsArticle) {
        _uiState.update { it.copy(selectedArticle = article) }
    }

    fun closeArticle() {
        _uiState.update { it.copy(selectedArticle = null) }
    }

    fun openAddSourceDialog() {
        _uiState.update { it.copy(showAddSourceDialog = true, addSourceError = null) }
    }

    fun dismissAddSourceDialog() {
        _uiState.update { it.copy(showAddSourceDialog = false, addSourceError = null, isAddingSource = false) }
    }

    fun addFacebookOrFeedSource(url: String, customName: String) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) {
            _uiState.update { it.copy(addSourceError = "Please enter a Facebook page URL or Facebook RSS feed URL.") }
            return
        }

        val normalizedUrl = if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
            trimmedUrl
        } else {
            "https://$trimmedUrl"
        }

        val lowerUrl = normalizedUrl.lowercase()
        val isRssBridge = lowerUrl.contains(".xml") ||
            lowerUrl.contains("/rss") ||
            lowerUrl.contains("rss.app") ||
            lowerUrl.contains("fetchrss") ||
            lowerUrl.contains("rsshub")

        if (!isRssBridge) {
            viewModelScope.launch {
                val existingFb = _uiState.value.facebookPages
                if (existingFb.any { it.pageUrl.equals(normalizedUrl, ignoreCase = true) }) {
                    _uiState.update {
                        it.copy(addSourceError = "This Facebook page is already in your list.")
                    }
                    return@launch
                }
                val newPage = FacebookPageSource(
                    id = "fb_${normalizedUrl.hashCode()}_${System.currentTimeMillis()}",
                    name = customName.trim().ifBlank { "Facebook Page #${existingFb.size + 1}" },
                    pageUrl = normalizedUrl,
                    isDefault = false
                )
                val updatedPages = listOf(newPage) + existingFb
                prefsRepository.saveFacebookPages(updatedPages)
                _uiState.update {
                    it.copy(
                        facebookPages = updatedPages,
                        activeFacebookPage = newPage,
                        viewMode = FacebookViewMode.LIVE_PAGE,
                        showAddSourceDialog = false,
                        isAddingSource = false,
                        statusBanner = "Added ${newPage.name}"
                    )
                }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAddingSource = true, addSourceError = null) }
            try {
                val discovered = feedService.discoverWebsiteFeed(normalizedUrl, customName)
                val newSource = NewsSource(
                    id = "fb_rss_${discovered.feedUrl.hashCode()}_${System.currentTimeMillis()}",
                    name = discovered.name,
                    websiteUrl = discovered.websiteUrl,
                    feedUrl = discovered.feedUrl,
                    category = NewsCategory.ALL,
                    isEnabled = true,
                    isDefault = false
                )
                val updatedSources = listOf(newSource) + _uiState.value.sources
                prefsRepository.saveSources(updatedSources)
                _uiState.update {
                    it.copy(
                        sources = updatedSources,
                        isAddingSource = false,
                        showAddSourceDialog = false,
                        viewMode = FacebookViewMode.POST_CARDS,
                        statusBanner = "Added Facebook RSS feed: ${newSource.name}"
                    )
                }
                refreshRssFeeds()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error adding Facebook RSS feed", e)
                _uiState.update {
                    it.copy(
                        isAddingSource = false,
                        addSourceError = "Could not load that RSS URL. Check the link and try again."
                    )
                }
            }
        }
    }

    fun removeFacebookPage(pageId: String) {
        viewModelScope.launch {
            val current = _uiState.value.facebookPages
            if (current.size <= 1) return@launch
            val updated = current.filterNot { it.id == pageId }
            prefsRepository.saveFacebookPages(updated)
            _uiState.update { state ->
                state.copy(
                    facebookPages = updated,
                    activeFacebookPage = if (state.activeFacebookPage.id == pageId) updated.first() else state.activeFacebookPage
                )
            }
        }
    }

    fun removeRssSource(sourceId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.sources.filterNot { it.id == sourceId }
            prefsRepository.saveSources(updated)
            _uiState.update {
                it.copy(
                    sources = updated,
                    articles = it.articles.filterNot { art -> art.sourceId == sourceId }
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}
