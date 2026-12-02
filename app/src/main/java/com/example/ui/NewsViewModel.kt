package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NewsFeedService
import com.example.data.PlaceholderTranslationRepository
import com.example.data.SourcePreferencesRepository
import com.example.data.TranslationRepository
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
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

private const val TAG = "NewsViewModel"

sealed interface FeedStatus {
    data object Loading : FeedStatus
    data object Ready : FeedStatus
    data class Error(val message: String) : FeedStatus
}

data class NewsUiState(
    val selectedCategory: NewsCategory = NewsCategory.ALL,
    val selectedSourceId: String? = null,
    val searchQuery: String = "",
    val autoTranslateBurmese: Boolean = true,
    val sources: List<NewsSource> = emptyList(),
    val articles: List<NewsArticle> = emptyList(),
    val selectedArticle: NewsArticle? = null,
    val isLoadingFullArticle: Boolean = false,
    val feedStatus: FeedStatus = FeedStatus.Loading,
    val isRefreshing: Boolean = false,
    val isAddingSource: Boolean = false,
    val addSourceError: String? = null,
    val showAddSourceDialog: Boolean = false,
    val statusBanner: String? = null
) {
    val visibleArticles: List<NewsArticle>
        get() {
            val query = searchQuery.trim()
            return articles.filter { article ->
                val categoryMatches = selectedCategory == NewsCategory.ALL ||
                    article.category == selectedCategory
                val sourceMatches = selectedSourceId == null ||
                    article.sourceId == selectedSourceId
                val queryMatches = query.isEmpty() ||
                    article.originalTitle.contains(query, ignoreCase = true) ||
                    article.originalSummary.contains(query, ignoreCase = true) ||
                    (article.translatedTitle?.contains(query, ignoreCase = true) == true) ||
                    article.sourceName.contains(query, ignoreCase = true)
                categoryMatches && sourceMatches && queryMatches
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
            val initialAutoTranslate = prefsRepository.autoTranslateFlow.first()
            _uiState.update {
                it.copy(
                    sources = initialSources,
                    autoTranslateBurmese = initialAutoTranslate
                )
            }
            refreshFeeds(showFullLoader = true)

            launch {
                prefsRepository.sourcesFlow.collect { latestSources ->
                    _uiState.update { it.copy(sources = latestSources) }
                }
            }
            launch {
                prefsRepository.autoTranslateFlow.collect { enabled ->
                    _uiState.update { it.copy(autoTranslateBurmese = enabled) }
                }
            }
        }
    }

    fun selectCategory(category: NewsCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedSourceId = null
            )
        }
    }

    fun selectSourceFilter(sourceId: String?) {
        _uiState.update {
            it.copy(
                selectedSourceId = sourceId,
                selectedCategory = if (sourceId != null) NewsCategory.ALL else it.selectedCategory
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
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

    fun refreshFeeds(showFullLoader: Boolean = false) {
        viewModelScope.launch {
            val activeSources = _uiState.value.sources.filter { it.isEnabled }
            if (activeSources.isEmpty()) {
                _uiState.update {
                    it.copy(
                        articles = emptyList(),
                        feedStatus = FeedStatus.Ready,
                        isRefreshing = false
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    feedStatus = if (showFullLoader) FeedStatus.Loading else it.feedStatus,
                    isRefreshing = !showFullLoader,
                    statusBanner = null
                )
            }

            try {
                val autoTranslate = _uiState.value.autoTranslateBurmese
                val allArticles = coroutineScope {
                    activeSources.map { source ->
                        async {
                            runCatching {
                                feedService.fetchArticles(source, autoTranslate)
                            }.onFailure { err ->
                                Log.w(TAG, "Source fetch failed for ${source.name}", err)
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll()
                }.flatten()
                    .distinctBy { it.articleUrl }
                    .sortedByDescending { it.publishedEpochMillis }

                _uiState.update {
                    it.copy(
                        articles = allArticles,
                        feedStatus = if (allArticles.isEmpty()) {
                            FeedStatus.Error("Unable to reach news feeds right now. Check connection and pull to refresh.")
                        } else {
                            FeedStatus.Ready
                        },
                        isRefreshing = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed refreshing feeds", e)
                _uiState.update {
                    it.copy(
                        feedStatus = FeedStatus.Error(e.localizedMessage ?: "Failed to load news feeds."),
                        isRefreshing = false
                    )
                }
            }
        }
    }

    fun openArticle(article: NewsArticle) {
        _uiState.update { it.copy(selectedArticle = article, isLoadingFullArticle = true) }
        viewModelScope.launch {
            try {
                val fullBody = feedService.fetchFullArticleParagraphs(article.articleUrl)
                if (!fullBody.isNullOrBlank() && fullBody.length > article.originalContent.length) {
                    val autoTranslate = _uiState.value.autoTranslateBurmese
                    val updatedArticle = if (!article.isBurmeseNative && autoTranslate) {
                        val translation = translationRepository.translateArticleToBurmese(
                            title = article.originalTitle,
                            summary = article.originalSummary,
                            body = fullBody,
                            category = article.category
                        )
                        article.copy(
                            originalContent = fullBody,
                            translatedTitle = translation.titleMy,
                            translatedSummary = translation.summaryMy,
                            translatedContent = translation.bodyMy,
                            isSampleTranslation = translation.isSamplePlaceholder,
                            translationNotice = translation.notice
                        )
                    } else {
                        article.copy(originalContent = fullBody)
                    }
                    _uiState.update { state ->
                        state.copy(
                            selectedArticle = if (state.selectedArticle?.id == article.id) updatedArticle else state.selectedArticle,
                            articles = state.articles.map { if (it.id == article.id) updatedArticle else it },
                            isLoadingFullArticle = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoadingFullArticle = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingFullArticle = false) }
            }
        }
    }

    fun closeArticle() {
        _uiState.update { it.copy(selectedArticle = null, isLoadingFullArticle = false) }
    }

    fun openAddSourceDialog() {
        _uiState.update { it.copy(showAddSourceDialog = true, addSourceError = null) }
    }

    fun dismissAddSourceDialog() {
        _uiState.update { it.copy(showAddSourceDialog = false, addSourceError = null, isAddingSource = false) }
    }

    fun addWebsiteSource(url: String, customName: String, category: NewsCategory) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) {
            _uiState.update { it.copy(addSourceError = "Please enter a website or RSS feed URL.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAddingSource = true, addSourceError = null) }
            try {
                val discovered = feedService.discoverWebsiteFeed(trimmedUrl, customName)
                val newSource = NewsSource(
                    id = "custom_${discovered.feedUrl.hashCode()}_${System.currentTimeMillis()}",
                    name = discovered.name,
                    websiteUrl = discovered.websiteUrl,
                    feedUrl = discovered.feedUrl,
                    category = if (category == NewsCategory.ALL) NewsCategory.WORLD_POLITICS else category,
                    isEnabled = true,
                    isDefault = false
                )

                val existing = _uiState.value.sources
                if (existing.any { it.feedUrl.equals(newSource.feedUrl, ignoreCase = true) }) {
                    _uiState.update {
                        it.copy(
                            isAddingSource = false,
                            addSourceError = "This news website is already in your sources."
                        )
                    }
                    return@launch
                }

                val updatedSources = listOf(newSource) + existing
                prefsRepository.saveSources(updatedSources)
                _uiState.update {
                    it.copy(
                        sources = updatedSources,
                        isAddingSource = false,
                        showAddSourceDialog = false,
                        selectedCategory = newSource.category,
                        selectedSourceId = null,
                        statusBanner = "Added ${newSource.name} to ${newSource.category.displayName}"
                    )
                }
                refreshFeeds(showFullLoader = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error adding website source", e)
                _uiState.update {
                    it.copy(
                        isAddingSource = false,
                        addSourceError = "Could not connect to that website. Check the URL and try again."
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
            _uiState.update {
                it.copy(
                    sources = updated,
                    selectedSourceId = if (it.selectedSourceId == sourceId) null else it.selectedSourceId
                )
            }
            refreshFeeds(showFullLoader = false)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}
