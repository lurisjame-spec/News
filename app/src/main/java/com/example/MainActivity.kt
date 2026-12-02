package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.NewsCategory
import com.example.model.ReaderThemeMode
import com.example.ui.NewsViewModel
import com.example.ui.components.AddSourceDialog
import com.example.ui.components.CategorySlideBarContent
import com.example.ui.components.CreditsPolicyDialog
import com.example.ui.components.GlassBackdrop
import com.example.ui.screens.AnimatedLoginScreen
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.theme.BurmaNewsTheme
import com.example.ui.theme.CyanGlassAccent
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BurmaNewsTheme {
                BurmaNewsApp()
            }
        }
    }
}

@Composable
fun BurmaNewsApp(
    viewModel: NewsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val articleCounts = remember(uiState.articles) {
        buildMap {
            put(NewsCategory.ALL, uiState.articles.size)
            NewsCategory.entries.filter { it != NewsCategory.ALL }.forEach { category ->
                put(category, uiState.articles.count { it.category == category })
            }
        }
    }

    val cycleTheme: () -> Unit = {
        val entries = ReaderThemeMode.entries
        val next = entries[(entries.indexOf(uiState.readerThemeMode) + 1) % entries.size]
        viewModel.setReaderTheme(next)
    }

    GlassBackdrop {
        if (!uiState.profileInitialized) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CyanGlassAccent)
            }
        } else {
            AnimatedContent(
                targetState = uiState.profile.isSignedIn,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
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
                    if (uiState.isFullscreenReader && selectedArticle != null) {
                        ArticleReaderScreen(
                            article = selectedArticle,
                            isLoadingFullBody = uiState.isLoadingFullArticle,
                            autoTranslateEnabled = uiState.autoTranslateBurmese,
                            readerThemeMode = uiState.readerThemeMode,
                            fontScale = uiState.readerFontScale,
                            isFullscreen = true,
                            showBackButton = true,
                            onSelectTheme = { viewModel.setReaderTheme(it) },
                            onAdjustFontScale = { viewModel.adjustReaderFontScale(it) },
                            onToggleFullscreen = { viewModel.setFullscreenReader(false) },
                            onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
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
                                        sources = uiState.sources,
                                        articleCounts = articleCounts,
                                        autoTranslateBurmese = uiState.autoTranslateBurmese,
                                        readerThemeMode = uiState.readerThemeMode,
                                        onSelectCategory = { viewModel.selectCategory(it) },
                                        onSelectSourceFilter = { viewModel.selectSourceFilter(it) },
                                        onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                                        onSelectReaderTheme = { viewModel.setReaderTheme(it) },
                                        onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
                                        onRemoveSource = { viewModel.removeSource(it) },
                                        onOpenAddWebsite = { viewModel.openAddSourceDialog() },
                                        onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
                                        onSignOut = { viewModel.signOutReader() }
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(if (selectedArticle != null) 0.48f else 1f)
                                            .fillMaxHeight()
                                    ) {
                                        NewsFeedScreen(
                                            uiState = uiState,
                                            showDrawerButton = false,
                                            selectedArticleId = selectedArticle?.id,
                                            onOpenDrawer = {},
                                            onSelectCategory = { viewModel.selectCategory(it) },
                                            onSearchChange = { viewModel.updateSearchQuery(it) },
                                            onRefresh = { viewModel.refreshFeeds(showFullLoader = false) },
                                            onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                                            onCycleReaderTheme = cycleTheme,
                                            onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
                                            onArticleClick = { viewModel.openArticle(it) },
                                            onOpenAddWebsite = { viewModel.openAddSourceDialog() },
                                            onDismissBanner = { viewModel.dismissBanner() }
                                        )
                                    }

                                    selectedArticle?.let { article ->
                                        Box(
                                            modifier = Modifier
                                                .weight(0.52f)
                                                .fillMaxHeight()
                                                .padding(end = 8.dp)
                                        ) {
                                            ArticleReaderScreen(
                                                article = article,
                                                isLoadingFullBody = uiState.isLoadingFullArticle,
                                                autoTranslateEnabled = uiState.autoTranslateBurmese,
                                                readerThemeMode = uiState.readerThemeMode,
                                                fontScale = uiState.readerFontScale,
                                                isFullscreen = false,
                                                showBackButton = true,
                                                onSelectTheme = { viewModel.setReaderTheme(it) },
                                                onAdjustFontScale = { viewModel.adjustReaderFontScale(it) },
                                                onToggleFullscreen = { viewModel.setFullscreenReader(true) },
                                                onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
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
                                            sources = uiState.sources,
                                            articleCounts = articleCounts,
                                            autoTranslateBurmese = uiState.autoTranslateBurmese,
                                            readerThemeMode = uiState.readerThemeMode,
                                            onSelectCategory = {
                                                viewModel.selectCategory(it)
                                                scope.launch { drawerState.close() }
                                            },
                                            onSelectSourceFilter = {
                                                viewModel.selectSourceFilter(it)
                                                scope.launch { drawerState.close() }
                                            },
                                            onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                                            onSelectReaderTheme = { viewModel.setReaderTheme(it) },
                                            onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
                                            onRemoveSource = { viewModel.removeSource(it) },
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
                                    if (selectedArticle != null) {
                                        ArticleReaderScreen(
                                            article = selectedArticle,
                                            isLoadingFullBody = uiState.isLoadingFullArticle,
                                            autoTranslateEnabled = uiState.autoTranslateBurmese,
                                            readerThemeMode = uiState.readerThemeMode,
                                            fontScale = uiState.readerFontScale,
                                            isFullscreen = false,
                                            showBackButton = true,
                                            onSelectTheme = { viewModel.setReaderTheme(it) },
                                            onAdjustFontScale = { viewModel.adjustReaderFontScale(it) },
                                            onToggleFullscreen = { viewModel.setFullscreenReader(true) },
                                            onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
                                            onBack = { viewModel.closeArticle() }
                                        )
                                    } else {
                                        NewsFeedScreen(
                                            uiState = uiState,
                                            showDrawerButton = true,
                                            selectedArticleId = null,
                                            onOpenDrawer = { scope.launch { drawerState.open() } },
                                            onSelectCategory = { viewModel.selectCategory(it) },
                                            onSearchChange = { viewModel.updateSearchQuery(it) },
                                            onRefresh = { viewModel.refreshFeeds(showFullLoader = false) },
                                            onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                                            onCycleReaderTheme = cycleTheme,
                                            onOpenCreditsPolicy = { viewModel.openCreditsPolicyDialog() },
                                            onArticleClick = { viewModel.openArticle(it) },
                                            onOpenAddWebsite = { viewModel.openAddSourceDialog() },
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
