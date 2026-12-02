package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NewsNotificationHelper
import com.example.model.NewsCategory
import com.example.model.ReaderThemeMode
import com.example.ui.NewsUiState
import com.example.ui.NewsViewModel
import com.example.ui.components.AddSourceDialog
import com.example.ui.components.CategorySlideBarContent
import com.example.ui.components.CreditsPolicyDialog
import com.example.ui.screens.AnimatedLoginScreen
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.theme.BurmaNewsTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pendingNotificationUrl = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingNotificationUrl.value = intent?.getStringExtra(NewsNotificationHelper.EXTRA_ARTICLE_URL)
        setContent {
            BurmaNewsAppHost(
                notificationArticleUrl = pendingNotificationUrl.value,
                onConsumedNotificationUrl = { pendingNotificationUrl.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNotificationUrl.value = intent.getStringExtra(NewsNotificationHelper.EXTRA_ARTICLE_URL)
    }
}

@Composable
fun BurmaNewsAppHost(
    notificationArticleUrl: String?,
    onConsumedNotificationUrl: () -> Unit,
    viewModel: NewsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isNightMode = uiState.readerThemeMode == ReaderThemeMode.NIGHT_MODE

    LaunchedEffect(notificationArticleUrl, uiState.articles, uiState.savedArticles) {
        if (!notificationArticleUrl.isNullOrBlank() &&
            (uiState.articles.isNotEmpty() || uiState.savedArticles.isNotEmpty())
        ) {
            viewModel.openArticleByUrl(notificationArticleUrl)
            onConsumedNotificationUrl()
        }
    }

    BurmaNewsTheme(darkTheme = isNightMode) {
        BurmaNewsApp(
            uiState = uiState,
            viewModel = viewModel
        )
    }
}

@Composable
fun BurmaNewsApp(
    uiState: NewsUiState,
    viewModel: NewsViewModel
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val feedListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    LaunchedEffect(uiState.profile.isSignedIn, uiState.notificationsEnabled) {
        if (uiState.profile.isSignedIn &&
            uiState.notificationsEnabled &&
            !askedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            askedNotificationPermission = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val handleToggleNotifications: (Boolean) -> Unit = { enabled ->
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.setNotificationsEnabled(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.setNotificationsEnabled(enabled)
        }
    }

    val articleCounts = remember(uiState.articles) {
        buildMap {
            put(NewsCategory.ALL, uiState.articles.size)
            NewsCategory.entries.filter { it != NewsCategory.ALL }.forEach { category ->
                put(category, uiState.articles.count { it.category == category })
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (!uiState.profileInitialized) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            AnimatedContent(
                targetState = uiState.profile.isSignedIn,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "auth_gate_transition"
            ) { isSignedIn ->
                if (!isSignedIn) {
                    AnimatedLoginScreen(
                        onSignIn = { name, email -> viewModel.signInReader(name, email) },
                        onContinueGuest = { viewModel.continueAsGuest() },
                        onOpenPolicy = { viewModel.openCreditsPolicyDialog() }
                    )
                } else {
                    val selectedArticle = uiState.selectedArticle
                    AnimatedContent(
                        targetState = uiState.isFullscreenReader && selectedArticle != null,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(180))
                        },
                        label = "fullscreen_transition"
                    ) { fullscreenActive ->
                        if (fullscreenActive && selectedArticle != null) {
                            ArticleReaderScreen(
                                article = selectedArticle,
                                isLoadingFullBody = uiState.isLoadingFullArticle,
                                isBookmarked = selectedArticle.id in uiState.bookmarkedArticleIds,
                                dataSaverEnabled = uiState.dataSaverEnabled,
                                savedReadingProgress = uiState.readingProgressMap[selectedArticle.id] ?: 0f,
                                hasPreviousArticle = uiState.hasPreviousArticle,
                                hasNextArticle = uiState.hasNextArticle,
                                readerThemeMode = uiState.readerThemeMode,
                                fontScale = uiState.readerFontScale,
                                isFullscreen = true,
                                showBackButton = true,
                                onSelectTheme = { viewModel.setReaderTheme(it) },
                                onAdjustFontScale = { viewModel.adjustReaderFontScale(it) },
                                onToggleFullscreen = { viewModel.setFullscreenReader(false) },
                                onToggleBookmark = { viewModel.toggleBookmark(selectedArticle) },
                                onPreviousArticle = { viewModel.openPreviousArticle() },
                                onNextArticle = { viewModel.openNextArticle() },
                                onSaveReadingProgress = { id, progress ->
                                    viewModel.saveReadingProgress(id, progress)
                                },
                                onBack = { viewModel.closeArticle() }
                            )
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val isWideScreen = maxWidth >= 840.dp

                                if (isWideScreen) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        CategorySlideBarContent(
                                            profile = uiState.profile,
                                            selectedCategory = uiState.selectedCategory,
                                            selectedSourceId = uiState.selectedSourceId,
                                            showSavedOnly = uiState.showSavedOnly,
                                            savedCount = uiState.savedArticles.size,
                                            sources = uiState.sources,
                                            articleCounts = articleCounts,
                                            notificationsEnabled = uiState.notificationsEnabled,
                                            dataSaverEnabled = uiState.dataSaverEnabled,
                                            onSelectCategory = { viewModel.selectCategory(it) },
                                            onSelectSavedOnly = { viewModel.selectSavedOnly(true) },
                                            onSelectSourceFilter = { viewModel.selectSourceFilter(it) },
                                            onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
                                            onRemoveSource = { viewModel.removeSource(it) },
                                            onRestoreDefaults = { viewModel.restoreDefaultSources() },
                                            onToggleNotifications = handleToggleNotifications,
                                            onToggleDataSaver = { viewModel.setDataSaverEnabled(it) },
                                            onOpenAddWebsite = { viewModel.openAddSourceDialog() },
                                            onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
                                            onSignOut = { viewModel.signOutReader() }
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(if (selectedArticle != null) 0.45f else 1f)
                                                .fillMaxHeight()
                                        ) {
                                            NewsFeedScreen(
                                                uiState = uiState,
                                                listState = feedListState,
                                                showDrawerButton = false,
                                                selectedArticleId = selectedArticle?.id,
                                                onOpenDrawer = {},
                                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                                onRefresh = { viewModel.refreshFeeds(showFullLoader = false) },
                                                onToggleNightMode = { viewModel.toggleNightMode() },
                                                onToggleUnreadOnly = { viewModel.toggleUnreadOnly() },
                                                onToggleSavedOnly = { viewModel.selectSavedOnly(!uiState.showSavedOnly) },
                                                onToggleDataSaver = { viewModel.setDataSaverEnabled(it) },
                                                onMarkAllRead = { viewModel.markAllVisibleAsRead() },
                                                onPreviousPage = { viewModel.goToPreviousPage() },
                                                onNextPage = { viewModel.goToNextPage() },
                                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                                onArticleClick = { viewModel.openArticle(it) },
                                                onDismissBanner = { viewModel.dismissBanner() }
                                            )
                                        }

                                        selectedArticle?.let { article ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.55f)
                                                    .fillMaxHeight()
                                            ) {
                                                ArticleReaderScreen(
                                                    article = article,
                                                    isLoadingFullBody = uiState.isLoadingFullArticle,
                                                    isBookmarked = article.id in uiState.bookmarkedArticleIds,
                                                    dataSaverEnabled = uiState.dataSaverEnabled,
                                                    savedReadingProgress = uiState.readingProgressMap[article.id] ?: 0f,
                                                    hasPreviousArticle = uiState.hasPreviousArticle,
                                                    hasNextArticle = uiState.hasNextArticle,
                                                    readerThemeMode = uiState.readerThemeMode,
                                                    fontScale = uiState.readerFontScale,
                                                    isFullscreen = false,
                                                    showBackButton = true,
                                                    onSelectTheme = { viewModel.setReaderTheme(it) },
                                                    onAdjustFontScale = { viewModel.adjustReaderFontScale(it) },
                                                    onToggleFullscreen = { viewModel.setFullscreenReader(true) },
                                                    onToggleBookmark = { viewModel.toggleBookmark(article) },
                                                    onPreviousArticle = { viewModel.openPreviousArticle() },
                                                    onNextArticle = { viewModel.openNextArticle() },
                                                    onSaveReadingProgress = { id, progress ->
                                                        viewModel.saveReadingProgress(id, progress)
                                                    },
                                                    onBack = { viewModel.closeArticle() }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    ModalNavigationDrawer(
                                        drawerState = drawerState,
                                        drawerContent = {
                                            CategorySlideBarContent(
                                                profile = uiState.profile,
                                                selectedCategory = uiState.selectedCategory,
                                                selectedSourceId = uiState.selectedSourceId,
                                                showSavedOnly = uiState.showSavedOnly,
                                                savedCount = uiState.savedArticles.size,
                                                sources = uiState.sources,
                                                articleCounts = articleCounts,
                                                notificationsEnabled = uiState.notificationsEnabled,
                                                dataSaverEnabled = uiState.dataSaverEnabled,
                                                onSelectCategory = {
                                                    viewModel.selectCategory(it)
                                                    scope.launch { drawerState.close() }
                                                },
                                                onSelectSavedOnly = {
                                                    viewModel.selectSavedOnly(true)
                                                    scope.launch { drawerState.close() }
                                                },
                                                onSelectSourceFilter = {
                                                    viewModel.selectSourceFilter(it)
                                                    scope.launch { drawerState.close() }
                                                },
                                                onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
                                                onRemoveSource = { viewModel.removeSource(it) },
                                                onRestoreDefaults = { viewModel.restoreDefaultSources() },
                                                onToggleNotifications = handleToggleNotifications,
                                                onToggleDataSaver = {
                                                    viewModel.setDataSaverEnabled(it)
                                                    scope.launch { drawerState.close() }
                                                },
                                                onOpenAddWebsite = {
                                                    scope.launch { drawerState.close() }
                                                    viewModel.openAddSourceDialog()
                                                },
                                                onOpenCreditsPolicy = {
                                                    scope.launch { drawerState.close() }
                                                    viewModel.openCreditsPolicyDialog()
                                                },
                                                onSignOut = {
                                                    scope.launch { drawerState.close() }
                                                    viewModel.signOutReader()
                                                },
                                                onCloseDrawer = { scope.launch { drawerState.close() } }
                                            )
                                        }
                                    ) {
                                        AnimatedContent(
                                            targetState = selectedArticle != null,
                                            transitionSpec = {
                                                if (targetState) {
                                                    // Entering Reader
                                                    (slideInHorizontally(
                                                        animationSpec = tween(250, easing = FastOutSlowInEasing),
                                                        initialOffsetX = { it / 3 }
                                                    ) + fadeIn(tween(220))) togetherWith
                                                        (slideOutHorizontally(
                                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                                            targetOffsetX = { -it / 6 }
                                                        ) + fadeOut(tween(160)))
                                                } else {
                                                    // Returning to Feed
                                                    (slideInHorizontally(
                                                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                                                        initialOffsetX = { -it / 5 }
                                                    ) + fadeIn(tween(220))) togetherWith
                                                        (slideOutHorizontally(
                                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                                            targetOffsetX = { it / 3 }
                                                        ) + fadeOut(tween(160)))
                                                }
                                            },
                                            label = "feed_reader_navigation"
                                        ) { showingReader ->
                                            val activeArticle = uiState.selectedArticle
                                            if (showingReader && activeArticle != null) {
                                                ArticleReaderScreen(
                                                    article = activeArticle,
                                                    isLoadingFullBody = uiState.isLoadingFullArticle,
                                                    isBookmarked = activeArticle.id in uiState.bookmarkedArticleIds,
                                                    dataSaverEnabled = uiState.dataSaverEnabled,
                                                    savedReadingProgress = uiState.readingProgressMap[activeArticle.id] ?: 0f,
                                                    hasPreviousArticle = uiState.hasPreviousArticle,
                                                    hasNextArticle = uiState.hasNextArticle,
                                                    readerThemeMode = uiState.readerThemeMode,
                                                    fontScale = uiState.readerFontScale,
                                                    isFullscreen = false,
                                                    showBackButton = true,
                                                    onSelectTheme = { viewModel.setReaderTheme(it) },
                                                    onAdjustFontScale = { viewModel.adjustReaderFontScale(it) },
                                                    onToggleFullscreen = { viewModel.setFullscreenReader(true) },
                                                    onToggleBookmark = { viewModel.toggleBookmark(activeArticle) },
                                                    onPreviousArticle = { viewModel.openPreviousArticle() },
                                                    onNextArticle = { viewModel.openNextArticle() },
                                                    onSaveReadingProgress = { id, progress ->
                                                        viewModel.saveReadingProgress(id, progress)
                                                    },
                                                    onBack = { viewModel.closeArticle() }
                                                )
                                            } else {
                                                NewsFeedScreen(
                                                    uiState = uiState,
                                                    listState = feedListState,
                                                    showDrawerButton = true,
                                                    selectedArticleId = null,
                                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                                    onSearchChange = { viewModel.updateSearchQuery(it) },
                                                    onRefresh = { viewModel.refreshFeeds(showFullLoader = false) },
                                                    onToggleNightMode = { viewModel.toggleNightMode() },
                                                    onToggleUnreadOnly = { viewModel.toggleUnreadOnly() },
                                                    onToggleSavedOnly = { viewModel.selectSavedOnly(!uiState.showSavedOnly) },
                                                    onToggleDataSaver = { viewModel.setDataSaverEnabled(it) },
                                                    onMarkAllRead = { viewModel.markAllVisibleAsRead() },
                                                    onPreviousPage = { viewModel.goToPreviousPage() },
                                                    onNextPage = { viewModel.goToNextPage() },
                                                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                                                    onArticleClick = { viewModel.openArticle(it) },
                                                    onDismissBanner = { viewModel.dismissBanner() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.showAddSourceDialog) {
            AddSourceDialog(
                isLoading = uiState.isAddingSource,
                errorMessage = uiState.addSourceError,
                onDismiss = { viewModel.dismissAddSourceDialog() },
                onAddWebsite = { url, name, category ->
                    viewModel.addWebsiteSource(url, name, category)
                }
            )
        }

        if (uiState.showCreditsPolicyDialog) {
            CreditsPolicyDialog(
                sources = uiState.sources,
                onDismiss = { viewModel.dismissCreditsPolicyDialog() }
            )
        }
    }
}
