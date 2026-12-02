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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.NewsCategory
import com.example.ui.NewsViewModel
import com.example.ui.components.AddSourceDialog
import com.example.ui.components.CategorySlideBarContent
import com.example.ui.components.GlassBackdrop
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.NewsFeedScreen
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

    val articleCountsByCategory = remember(uiState.articles) {
        NewsCategory.entries.associateWith { category ->
            if (category == NewsCategory.ALL) {
                uiState.articles.size
            } else {
                uiState.articles.count { it.category == category }
            }
        }
    }

    GlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 840.dp

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    CategorySlideBarContent(
                        selectedCategory = uiState.selectedCategory,
                        selectedSourceId = uiState.selectedSourceId,
                        sources = uiState.sources,
                        articleCountsByCategory = articleCountsByCategory,
                        autoTranslateBurmese = uiState.autoTranslateBurmese,
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onSelectSource = { viewModel.selectSourceFilter(it) },
                        onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                        onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
                        onRemoveSource = { viewModel.removeSource(it) },
                        onOpenAddWebsite = { viewModel.openAddSourceDialog() }
                    )

                    Box(
                        modifier = Modifier
                            .weight(if (uiState.selectedArticle != null) 0.52f else 1f)
                            .fillMaxHeight()
                    ) {
                        NewsFeedScreen(
                            uiState = uiState,
                            showDrawerButton = false,
                            selectedArticleId = uiState.selectedArticle?.id,
                            onOpenDrawer = {},
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onClearSourceFilter = { viewModel.selectSourceFilter(null) },
                            onUpdateSearch = { viewModel.updateSearchQuery(it) },
                            onRefresh = { viewModel.refreshFeeds() },
                            onArticleClick = { viewModel.openArticle(it) },
                            onOpenAddWebsite = { viewModel.openAddSourceDialog() },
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
                                isLoadingFullBody = uiState.isLoadingFullArticle,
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
                            selectedCategory = uiState.selectedCategory,
                            selectedSourceId = uiState.selectedSourceId,
                            sources = uiState.sources,
                            articleCountsByCategory = articleCountsByCategory,
                            autoTranslateBurmese = uiState.autoTranslateBurmese,
                            onSelectCategory = {
                                viewModel.selectCategory(it)
                                scope.launch { drawerState.close() }
                            },
                            onSelectSource = {
                                viewModel.selectSourceFilter(it)
                                scope.launch { drawerState.close() }
                            },
                            onToggleAutoTranslate = { viewModel.toggleAutoTranslate(it) },
                            onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
                            onRemoveSource = { viewModel.removeSource(it) },
                            onOpenAddWebsite = {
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
                            isLoadingFullBody = uiState.isLoadingFullArticle,
                            autoTranslateEnabled = uiState.autoTranslateBurmese,
                            showBackButton = true,
                            onBack = { viewModel.closeArticle() }
                        )
                    } else {
                        NewsFeedScreen(
                            uiState = uiState,
                            showDrawerButton = true,
                            selectedArticleId = null,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onClearSourceFilter = { viewModel.selectSourceFilter(null) },
                            onUpdateSearch = { viewModel.updateSearchQuery(it) },
                            onRefresh = { viewModel.refreshFeeds() },
                            onArticleClick = { viewModel.openArticle(it) },
                            onOpenAddWebsite = { viewModel.openAddSourceDialog() },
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
                onAddWebsite = { url, name, category ->
                    viewModel.addWebsiteSource(url, name, category)
                }
            )
        }
    }
}
