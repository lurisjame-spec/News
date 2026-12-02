package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.NewsViewModel
import com.example.ui.components.AddSourceDialog
import com.example.ui.components.CategorySlideBarContent
import com.example.ui.components.GlassBackdrop
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.FacebookHomeScreen
import com.example.ui.theme.BurmaNewsTheme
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

    GlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 840.dp

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    CategorySlideBarContent(
                        activeFacebookPage = uiState.activeFacebookPage,
                        viewMode = uiState.viewMode,
                        timeFilter = uiState.timeFilter,
                        facebookPages = uiState.facebookPages,
                        rssSources = uiState.sources,
                        autoTranslateBurmese = uiState.autoTranslateBurmese,
                        onSelectFacebookPage = { viewModel.selectFacebookPage(it) },
                        onRemoveFacebookPage = { viewModel.removeFacebookPage(it) },
                        onSelectViewMode = { viewModel.setViewMode(it) },
                        onSelectTimeFilter = { viewModel.setTimeFilter(it) },
                        onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                        onRemoveRssSource = { viewModel.removeRssSource(it) },
                        onOpenAddPage = { viewModel.openAddSourceDialog() }
                    )

                    Box(
                        modifier = Modifier
                            .weight(if (uiState.selectedArticle != null) 0.52f else 1f)
                            .fillMaxHeight()
                    ) {
                        FacebookHomeScreen(
                            uiState = uiState,
                            showDrawerButton = false,
                            selectedArticleId = uiState.selectedArticle?.id,
                            onOpenDrawer = {},
                            onSelectFacebookPage = { viewModel.selectFacebookPage(it) },
                            onSelectViewMode = { viewModel.setViewMode(it) },
                            onToggleTimeFilter = { viewModel.setTimeFilter(it) },
                            onStartExtracting = { viewModel.setExtractingPosts(true) },
                            onPostsExtracted = { page, raw ->
                                viewModel.onExtractedFacebookPosts(page, raw, switchToCards = true)
                            },
                            onRefreshRss = { viewModel.refreshRssFeeds() },
                            onArticleClick = { viewModel.openArticle(it) },
                            onOpenAddPage = { viewModel.openAddSourceDialog() },
                            onDismissBanner = { viewModel.dismissBanner() }
                        )
                    }

                    uiState.selectedArticle?.let { article ->
                        Box(
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxHeight()
                                .padding(end = 8.dp)
                        ) {
                            ArticleReaderScreen(
                                article = article,
                                isLoadingFullBody = false,
                                autoTranslateEnabled = uiState.autoTranslateBurmese,
                                showBackButton = true,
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
                            activeFacebookPage = uiState.activeFacebookPage,
                            viewMode = uiState.viewMode,
                            timeFilter = uiState.timeFilter,
                            facebookPages = uiState.facebookPages,
                            rssSources = uiState.sources,
                            autoTranslateBurmese = uiState.autoTranslateBurmese,
                            onSelectFacebookPage = {
                                viewModel.selectFacebookPage(it)
                                scope.launch { drawerState.close() }
                            },
                            onRemoveFacebookPage = { viewModel.removeFacebookPage(it) },
                            onSelectViewMode = {
                                viewModel.setViewMode(it)
                                scope.launch { drawerState.close() }
                            },
                            onSelectTimeFilter = {
                                viewModel.setTimeFilter(it)
                                scope.launch { drawerState.close() }
                            },
                            onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                            onRemoveRssSource = { viewModel.removeRssSource(it) },
                            onOpenAddPage = {
                                scope.launch { drawerState.close() }
                                viewModel.openAddSourceDialog()
                            },
                            onCloseDrawer = { scope.launch { drawerState.close() } }
                        )
                    }
                ) {
                    val selectedArticle = uiState.selectedArticle
                    if (selectedArticle != null) {
                        ArticleReaderScreen(
                            article = selectedArticle,
                            isLoadingFullBody = false,
                            autoTranslateEnabled = uiState.autoTranslateBurmese,
                            showBackButton = true,
                            onBack = { viewModel.closeArticle() }
                        )
                    } else {
                        FacebookHomeScreen(
                            uiState = uiState,
                            showDrawerButton = true,
                            selectedArticleId = null,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onSelectFacebookPage = { viewModel.selectFacebookPage(it) },
                            onSelectViewMode = { viewModel.setViewMode(it) },
                            onToggleTimeFilter = { viewModel.setTimeFilter(it) },
                            onStartExtracting = { viewModel.setExtractingPosts(true) },
                            onPostsExtracted = { page, raw ->
                                viewModel.onExtractedFacebookPosts(page, raw, switchToCards = true)
                            },
                            onRefreshRss = { viewModel.refreshRssFeeds() },
                            onArticleClick = { viewModel.openArticle(it) },
                            onOpenAddPage = { viewModel.openAddSourceDialog() },
                            onDismissBanner = { viewModel.dismissBanner() }
                        )
                    }
                }
            }
        }

        if (uiState.showAddSourceDialog) {
            AddSourceDialog(
                isLoading = uiState.isAddingSource,
                errorMessage = uiState.addSourceError,
                onDismiss = { viewModel.dismissAddSourceDialog() },
                onAddFacebookPage = { url, name ->
                    viewModel.addFacebookOrFeedSource(url, name)
                }
            )
        }
    }
}
