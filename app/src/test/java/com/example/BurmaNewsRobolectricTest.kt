package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultNewsSources
import com.example.data.NewsFeedService
import com.example.data.OfflineArticleCache
import com.example.model.ArticleCluster
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.ReaderProfile
import com.example.model.StorageStats
import com.example.ui.FeedStatus
import com.example.ui.NewsUiState
import com.example.ui.NewsViewModel
import com.example.ui.components.CacheStorageDialog
import com.example.ui.components.NotificationPreferencesDialog
import com.example.ui.components.SourceComparisonDialog
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.theme.BurmaNewsTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BurmaNewsRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleArticle(
        id: String,
        sourceId: String,
        sourceName: String,
        title: String,
        category: NewsCategory = NewsCategory.POLITICS,
        now: Long = System.currentTimeMillis()
    ) = NewsArticle(
        id = id,
        sourceId = sourceId,
        sourceName = sourceName,
        sourceWebsiteUrl = "https://example.com/$sourceId",
        category = category,
        title = title,
        summary = "$title summary",
        content = "$title full article body.\n\nSecond paragraph.",
        articleUrl = "https://example.com/$sourceId/$id",
        imageUrl = null,
        publishedLabel = "ယခုလေးတင်",
        publishedEpochMillis = now,
        author = null
    )

    @Test
    fun `news feed renders clusters and shows comparison button for multi-publisher events`() {
        val a1 = sampleArticle("art_1", "bbc_burmese", "BBC မြန်မာ", "စီးပွားရေး မူဝါဒသစ် ထုတ်ပြန်", NewsCategory.ECONOMY)
        val a2 = sampleArticle("art_2", "irrawaddy_mm", "ဧရာဝတီ", "စီးပွားရေး မူဝါဒသစ် အသေးစိတ်", NewsCategory.ECONOMY)
        val cluster = ArticleCluster(
            clusterId = "cluster_art_1",
            primaryArticle = a1,
            relatedReports = listOf(a1, a2)
        )
        var openedComparison: ArticleCluster? = null

        val uiState = NewsUiState(
            profile = ReaderProfile(displayName = "Reader", email = "", isGuest = true, isSignedIn = true),
            profileInitialized = true,
            sources = DefaultNewsSources.presets,
            articles = listOf(a1, a2),
            allClusters = listOf(cluster),
            visibleClusters = listOf(cluster),
            unreadCountInFeed = 2,
            feedStatus = FeedStatus.Ready
        )

        composeTestRule.setContent {
            BurmaNewsTheme {
                NewsFeedScreen(
                    uiState = uiState,
                    showDrawerButton = true,
                    selectedArticleId = null,
                    onOpenDrawer = {},
                    onSearchChange = {},
                    onSelectCategory = {},
                    onSelectSourceFilter = {},
                    onSelectDateFilter = {},
                    onSelectSortOption = {},
                    onResetSearchFilters = {},
                    onRefresh = {},
                    onToggleNightMode = {},
                    onToggleUnreadOnly = {},
                    onToggleSuggestedOnly = {},
                    onToggleSavedOnly = {},
                    onToggleDataSaver = {},
                    onMarkAllRead = {},
                    onToggleBookmark = {},
                    onOpenComparison = { openedComparison = it },
                    onArticleClick = {},
                    onDismissBanner = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("article_card_art_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compare_sources_art_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compare_sources_art_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals("cluster_art_1", openedComparison?.clusterId)

        // Open advanced search panel and verify sort + date controls are displayed
        composeTestRule.onNodeWithTag("toggle_search_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_news_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_sort_relevance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_date_today").assertIsDisplayed()
    }

    @Test
    fun `source comparison dialog displays all original sources and triggers read action`() {
        val a1 = sampleArticle("r1", "bbc_burmese", "BBC မြန်မာ", "သတင်းခေါင်းစဉ် ၁")
        val a2 = sampleArticle("r2", "dvb_mm", "DVB", "သတင်းခေါင်းစဉ် ၂")
        val cluster = ArticleCluster("c1", a1, listOf(a1, a2))
        var selectedReport: NewsArticle? = null

        composeTestRule.setContent {
            BurmaNewsTheme {
                SourceComparisonDialog(
                    cluster = cluster,
                    onReadInApp = { selectedReport = it },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("source_comparison_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("BBC မြန်မာ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("comparison_read_r1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("r1", selectedReport?.id)
    }

    @Test
    fun `notification preferences dialog toggles breaking news filter`() {
        var breakingOnly = false

        composeTestRule.setContent {
            BurmaNewsTheme {
                NotificationPreferencesDialog(
                    notificationsEnabled = true,
                    breakingOnly = breakingOnly,
                    selectedSourceIds = emptySet(),
                    selectedCategories = setOf(NewsCategory.POLITICS),
                    sources = DefaultNewsSources.presets.take(3),
                    onToggleEnabled = {},
                    onToggleBreakingOnly = { breakingOnly = it },
                    onToggleSource = {},
                    onToggleCategory = {},
                    onResetFilters = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notification_prefs_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prefs_breaking_only_switch").performClick()
        composeTestRule.waitForIdle()
        assertTrue(breakingOnly)
    }

    @Test
    fun `storage manager dialog displays stats and triggers sync and cache cleanup`() {
        var syncTriggered = false
        var clearTempTriggered = false

        composeTestRule.setContent {
            BurmaNewsTheme {
                CacheStorageDialog(
                    storageStats = StorageStats(feedArticleCount = 24, savedArticleCount = 4, totalCacheBytes = 512_000L),
                    isOfflineMode = false,
                    isSyncingOffline = false,
                    onSyncNow = { syncTriggered = true },
                    onClearTemporaryCaches = { clearTempTriggered = true },
                    onClearAllBookmarks = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cache_storage_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("24 ပုဒ်").assertIsDisplayed()
        composeTestRule.onNodeWithText("4 ပုဒ်").assertIsDisplayed()
        composeTestRule.onNodeWithTag("storage_sync_now_button").performClick()
        composeTestRule.onNodeWithTag("storage_clear_temp_cache_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(syncTriggered)
        assertTrue(clearTempTriggered)
    }

    @Test
    fun `clearing temporary caches preserves saved offline bookmarks`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val cache = OfflineArticleCache(context)
            val feedService = NewsFeedService(context)

            val feedArticle = sampleArticle("feed_1", "dvb_mm", "DVB", "Feed Article")
            val savedBookmark = sampleArticle("saved_1", "bbc_burmese", "BBC မြန်မာ", "Saved Offline Article")

            cache.saveArticles(listOf(feedArticle))
            cache.saveSavedArticles(listOf(savedBookmark))

            cache.clearNonBookmarkCaches(feedService = feedService, clearFeedJson = true)

            val remainingFeed = cache.loadArticles()
            val remainingSaved = cache.loadSavedArticles()
            assertTrue(remainingFeed.isEmpty())
            assertEquals(1, remainingSaved.size)
            assertEquals("saved_1", remainingSaved.first().id)

            cache.clearSavedArticles()
        }
    }

    @Test
    fun `sidebar starts closed by default on signed-in app launch and opens on menu tap`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NewsViewModel(app)
        viewModel.continueAsGuest()

        composeTestRule.setContent {
            BurmaNewsTheme {
                val state = NewsUiState(
                    profile = ReaderProfile(displayName = "ဧည့်သည်", email = "", isGuest = true, isSignedIn = true),
                    profileInitialized = true,
                    sources = DefaultNewsSources.presets,
                    feedStatus = FeedStatus.Ready
                )
                BurmaNewsApp(uiState = state, viewModel = viewModel)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_slide_bar").assertIsNotDisplayed()

        composeTestRule.onNodeWithTag("open_drawer_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_slide_bar").assertIsDisplayed()

        composeTestRule.onNodeWithTag("close_drawer_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_slide_bar").assertIsNotDisplayed()
    }

    @Test
    fun `top category and counter tabs are removed from main news feed`() {
        val a1 = sampleArticle("lead_1", "bbc_burmese", "BBC မြန်မာ", "အဓိကသတင်းခေါင်းစဉ်", NewsCategory.BURMA)
        val cluster = ArticleCluster("cluster_lead_1", a1, listOf(a1))

        val uiState = NewsUiState(
            profile = ReaderProfile(displayName = "စာဖတ်သူ", email = "", isGuest = true, isSignedIn = true),
            profileInitialized = true,
            sources = DefaultNewsSources.presets,
            articles = listOf(a1),
            allClusters = listOf(cluster),
            visibleClusters = listOf(cluster),
            unreadCountInFeed = 1,
            feedStatus = FeedStatus.Ready
        )

        composeTestRule.setContent {
            BurmaNewsTheme {
                NewsFeedScreen(
                    uiState = uiState,
                    showDrawerButton = true,
                    selectedArticleId = null,
                    onOpenDrawer = {},
                    onSearchChange = {},
                    onSelectCategory = {},
                    onSelectSourceFilter = {},
                    onSelectDateFilter = {},
                    onSelectSortOption = {},
                    onResetSearchFilters = {},
                    onRefresh = {},
                    onToggleNightMode = {},
                    onToggleUnreadOnly = {},
                    onToggleSuggestedOnly = {},
                    onToggleSavedOnly = {},
                    onToggleDataSaver = {},
                    onMarkAllRead = {},
                    onToggleBookmark = {},
                    onOpenComparison = {},
                    onArticleClick = {},
                    onDismissBanner = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("feed_tab_all").assertDoesNotExist()
        composeTestRule.onNodeWithTag("feed_tab_politics").assertDoesNotExist()
        composeTestRule.onNodeWithTag("filter_suggested_only_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("filter_unread_only_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("filter_saved_only_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mark_all_read_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("article_card_lead_1").assertIsDisplayed()
    }

    @Test
    fun `bottom pagination bar is removed from article reader screen`() {
        val a1 = sampleArticle("read_1", "bbc_burmese", "BBC မြန်မာ", "သတင်းအပြည့်အစုံ ခေါင်းစဉ်")

        composeTestRule.setContent {
            BurmaNewsTheme {
                ArticleReaderScreen(
                    article = a1,
                    suggestedArticles = emptyList(),
                    isLoadingFullBody = false,
                    isBookmarked = false,
                    dataSaverEnabled = false,
                    savedReadingProgress = 0.25f,
                    hasPreviousArticle = true,
                    hasNextArticle = true,
                    readerThemeMode = com.example.model.ReaderThemeMode.READ_MODE,
                    fontScale = 1.0f,
                    isFullscreen = false,
                    showBackButton = true,
                    onSelectTheme = {},
                    onAdjustFontScale = {},
                    onToggleFullscreen = {},
                    onToggleBookmark = {},
                    onPreviousArticle = {},
                    onNextArticle = {},
                    onSelectSuggestedArticle = {},
                    onSaveReadingProgress = { _, _ -> },
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reader_previous_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reader_next_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("25% ဖတ်ပြီး").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reader_article_body_list").assertIsDisplayed()
    }
}


