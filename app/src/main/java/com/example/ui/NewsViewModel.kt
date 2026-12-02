package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BuiltInBurmeseTranslationEngine
import com.example.data.NewsFeedService
import com.example.data.SourcePreferencesRepository
import com.example.data.TranslationRepository
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.ReaderProfile
import com.example.model.ReaderThemeMode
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
    val profile: ReaderProfile = ReaderProfile(displayName = "", email = "", isSignedIn = false),
    val profileInitialized: Boolean = false,
    val selectedCategory: NewsCategory = NewsCategory.ALL,
    val selectedSourceId: String? = null,
    val searchQuery: String = "",
    val autoTranslateBurmese: Boolean = true,
    val readerThemeMode: ReaderThemeMode = ReaderThemeMode.MIDNIGHT_GLASS,
    val readerFontScale: Float = 1.0f,
    val isFullscreenReader: Boolean = false,
    val sources: List<NewsSource> = emptyList(),
    val articles: List<NewsArticle> = emptyList(),
    val selectedArticle: NewsArticle? = null,
    val isLoadingFullArticle: Boolean = false,
    val feedStatus: FeedStatus = FeedStatus.Loading,
    val isRefreshing: Boolean = false,
    val isAddingSource: Boolean = false,
    val addSourceError: String? = null,
    val showAddSourceDialog: Boolean = false,
    val showCreditsPolicyDialog: Boolean = false,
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
                    article.originalContent.contains(query, ignoreCase = true) ||
                    (article.translatedTitle?.contains(query, ignoreCase = true) == true) ||
                    (article.translatedSummary?.contains(query, ignoreCase = true) == true) ||
                    article.sourceName.contains(query, ignoreCase = true)
                categoryMatches && sourceMatches && queryMatches
            }
        }
}

class NewsViewModel(application: Application) : AndroidViewModel(application) {

    private val translationRepository: TranslationRepository = BuiltInBurmeseTranslationEngine()
    private val feedService = NewsFeedService(translationRepository)
    private val prefsRepository = SourcePreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(NewsUiState())
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val initialProfile = prefsRepository.profileFlow.first()
            val initialSources = prefsRepository.sourcesFlow.first()
            val initialAutoTranslate = prefsRepository.autoTranslateFlow.first()
            val initialTheme = prefsRepository.readerThemeFlow.first()
            val initialFontScale = prefsRepository.readerFontScaleFlow.first()

            _uiState.update {
                it.copy(
                    profile = initialProfile,
                    profileInitialized = true,
                    sources = initialSources,
                    autoTranslateBurmese = initialAutoTranslate,
                    readerThemeMode = initialTheme,
                    readerFontScale = initialFontScale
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
        }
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

    fun setReaderTheme(mode: ReaderThemeMode) {
        viewModelScope.launch {
            prefsRepository.setReaderTheme(mode)
            _uiState.update { it.copy(readerThemeMode = mode) }
        }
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
                                translationEngineLabel = null
                            )
                        },
                        selectedArticle = state.selectedArticle?.let { sel ->
                            if (sel.isBurmeseNative) sel
                            else sel.copy(
                                translatedTitle = null,
                                translatedSummary = null,
                                translatedContent = null,
                                translationEngineLabel = null
                            )
                        }
                    )
                }
            }
        }
    }

    private suspend fun translateExistingArticles() {
        val currentArticles = _uiState.value.articles
        val updated = coroutineScope {
            currentArticles.map { article ->
                async {
                    if (!article.isBurmeseNative && article.translatedTitle == null) {
                        val translation = translationRepository.translateSummaryToBurmese(
                            title = article.originalTitle,
                            summary = article.originalSummary,
                            category = article.category
                        )
                        article.copy(
                            translatedTitle = translation.titleMy,
                            translatedSummary = translation.summaryMy,
                            translationEngineLabel = translation.engineLabel
                        )
                    } else {
                        article
                    }
                }
            }.awaitAll()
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
                            FeedStatus.Error("သတင်းများ ရယူ၍မရနိုင်ပါ။ အင်တာနက်ချိတ်ဆက်မှု စစ်ဆေးပြီး ထပ်မံကြိုးစားပါ။")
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
                        feedStatus = FeedStatus.Error(e.localizedMessage ?: "သတင်းများ ဖွင့်၍မရပါ။"),
                        isRefreshing = false
                    )
                }
            }
        }
    }

    fun openArticle(article: NewsArticle) {
        _uiState.update {
            it.copy(
                selectedArticle = article,
                isLoadingFullArticle = true,
                isFullscreenReader = false
            )
        }
        viewModelScope.launch {
            try {
                val fetchedFullBody = feedService.fetchFullArticleParagraphs(article.articleUrl)
                val bestOriginalBody = when {
                    !fetchedFullBody.isNullOrBlank() && fetchedFullBody.length > article.originalContent.length -> fetchedFullBody
                    else -> article.originalContent
                }

                val autoTranslate = _uiState.value.autoTranslateBurmese
                val updatedArticle = if (!article.isBurmeseNative && autoTranslate) {
                    val translation = translationRepository.translateFullArticleToBurmese(
                        title = article.originalTitle,
                        summary = article.originalSummary,
                        body = bestOriginalBody,
                        category = article.category
                    )
                    article.copy(
                        originalContent = bestOriginalBody,
                        translatedTitle = translation.titleMy,
                        translatedSummary = translation.summaryMy,
                        translatedContent = translation.bodyMy,
                        translationEngineLabel = translation.engineLabel
                    )
                } else {
                    article.copy(originalContent = bestOriginalBody)
                }

                _uiState.update { state ->
                    state.copy(
                        selectedArticle = if (state.selectedArticle?.id == article.id) updatedArticle else state.selectedArticle,
                        articles = state.articles.map { if (it.id == article.id) updatedArticle else it },
                        isLoadingFullArticle = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingFullArticle = false) }
            }
        }
    }

    fun closeArticle() {
        _uiState.update {
            it.copy(
                selectedArticle = null,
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
                            addSourceError = "ဤသတင်းဝက်ဘ်ဆိုဒ်ကို ထည့်သွင်းပြီးသား ဖြစ်ပါသည်။"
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
                        statusBanner = "${newSource.name} ကို ${newSource.category.burmeseLabel} ထဲသို့ ထည့်သွင်းပြီးပါပြီ"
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
                        addSourceError = "ဝက်ဘ်ဆိုဒ်သို့ ချိတ်ဆက်၍မရပါ။ URL ကို စစ်ဆေးပြီး ထပ်စမ်းကြည့်ပါ။"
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
