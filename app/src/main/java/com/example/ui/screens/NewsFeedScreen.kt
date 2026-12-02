package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.model.NewsArticle
import com.example.model.ReaderThemeMode
import com.example.ui.FeedStatus
import com.example.ui.NewsUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    listState: LazyListState,
    showDrawerButton: Boolean,
    selectedArticleId: String?,
    onOpenDrawer: () -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleUnreadOnly: () -> Unit,
    onToggleSavedOnly: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val visibleArticles = remember(
        uiState.articles,
        uiState.savedArticles,
        uiState.showSavedOnly,
        uiState.selectedCategory,
        uiState.selectedSourceId,
        uiState.showUnreadOnly,
        uiState.readArticleIds,
        uiState.searchQuery
    ) {
        uiState.visibleArticles
    }
    val pagedArticles = remember(visibleArticles, uiState.safeCurrentPage, uiState.pageSize) {
        val start = uiState.safeCurrentPage * uiState.pageSize
        visibleArticles.drop(start).take(uiState.pageSize)
    }

    val activeSourceName = remember(uiState.sources, uiState.selectedSourceId) {
        uiState.sources.find { it.id == uiState.selectedSourceId }?.name
    }
    val isNightMode = uiState.readerThemeMode == ReaderThemeMode.NIGHT_MODE
    val hasUnreadVisible by remember(visibleArticles, uiState.readArticleIds) {
        derivedStateOf { visibleArticles.any { it.id !in uiState.readArticleIds } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    if (showDrawerButton) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "မီနူးဖွင့်ရန်"
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = when {
                                uiState.showSavedOnly -> "သိမ်းဆည်းထားသော"
                                activeSourceName != null -> activeSourceName
                                else -> uiState.selectedCategory.burmeseLabel
                            },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subText = when {
                            uiState.showSavedOnly -> "အော့ဖ်လိုင်းသိမ်းပြီး • ${visibleArticles.size} ပုဒ်"
                            uiState.isOfflineMode -> "အော့ဖ်လိုင်းမုဒ် • ${visibleArticles.size} ပုဒ် (၇ ရက်)"
                            uiState.dataSaverEnabled -> "ဒေတာချွေတာမုဒ် • ${visibleArticles.size} ပုဒ် (၇ ရက်)"
                            uiState.lastUpdatedLabel.isNotBlank() -> "၇ ရက်သတင်း • ${uiState.lastUpdatedLabel}"
                            else -> "၃မိနစ်တိုင်း အလိုအလျောက် • ၇ ရက်သတင်း"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (uiState.isOfflineMode) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = "အော့ဖ်လိုင်း",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else if (uiState.dataSaverEnabled) {
                                Icon(
                                    imageVector = Icons.Default.DataSaverOn,
                                    contentDescription = "ဒေတာချွေတာမုဒ်",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = subText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.isOfflineMode) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleNightMode,
                        modifier = Modifier.testTag("toggle_night_mode_button")
                    ) {
                        Icon(
                            imageVector = if (isNightMode) Icons.Default.MenuBook else Icons.Default.DarkMode,
                            contentDescription = if (isNightMode) "စာဖတ်မုဒ်သို့ ပြောင်းရန်" else "ညမုဒ်သို့ ပြောင်းရန်"
                        )
                    }
                    IconButton(
                        onClick = {
                            if (searchExpanded && uiState.searchQuery.isNotEmpty()) {
                                onSearchChange("")
                            }
                            searchExpanded = !searchExpanded
                        },
                        modifier = Modifier.testTag("toggle_search_button")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "သတင်းရှာရန်"
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_feed_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "သတင်းအသစ်ယူရန်"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isRefreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Compact Filter Strip (Data Saver chip only appears while active and auto-hides when closed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.showUnreadOnly,
                    onClick = onToggleUnreadOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.MarkEmailUnread,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "မဖတ်ရသေး (${uiState.unreadCountInFeed})",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag("filter_unread_only_chip")
                )

                FilterChip(
                    selected = uiState.showSavedOnly,
                    onClick = onToggleSavedOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Bookmarks,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "သိမ်းပြီး (${uiState.savedArticles.size})",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag("filter_saved_only_chip")
                )

                AnimatedVisibility(visible = uiState.dataSaverEnabled) {
                    FilterChip(
                        selected = true,
                        onClick = { onToggleDataSaver(false) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DataSaverOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "ဒေတာချွေတာမုဒ် ပိတ်ရန်",
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "ဒေတာချွေတာ",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("filter_data_saver_chip")
                    )
                }

                if (hasUnreadVisible) {
                    TextButton(
                        onClick = onMarkAllRead,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("mark_all_read_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "အားလုံးဖတ်ပြီး",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = searchExpanded || uiState.searchQuery.isNotEmpty(),
                enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("သတင်းခေါင်းစဉ် ရှာဖွေရန်...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "ရှင်းရန်")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("search_news_input")
                )
            }

            AnimatedVisibility(
                visible = uiState.statusBanner != null,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                uiState.statusBanner?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissBanner) {
                                Text("ပိတ်မည်")
                            }
                        }
                    }
                }
            }

            when (val status = uiState.feedStatus) {
                is FeedStatus.Loading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "မြန်မာသတင်းများ ရယူနေပါသည်...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is FeedStatus.Error -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = status.message,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Button(
                                        onClick = onRefresh,
                                        modifier = Modifier.testTag("retry_feed_button")
                                    ) {
                                        Text("ထပ်မံကြိုးစားမည်")
                                    }
                                }
                            }
                        }
                    }
                }

                is FeedStatus.Ready -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (pagedArticles.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.showSavedOnly) {
                                            Icons.Default.Bookmarks
                                        } else {
                                            Icons.Default.Newspaper
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = when {
                                            uiState.showSavedOnly -> "သိမ်းဆည်းထားသော သတင်း မရှိသေးပါ"
                                            uiState.showUnreadOnly -> "မဖတ်ရသေးသော သတင်း မကျန်တော့ပါ"
                                            else -> "သတင်းခေါင်းစဉ် မတွေ့ရှိသေးပါ"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = when {
                                            uiState.showSavedOnly -> "သတင်းကဒ်ရှိ Bookmark ခလုတ်ကိုနှိပ်ပြီး အော့ဖ်လိုင်းဖတ်ရန် သိမ်းနိုင်ပါသည်။"
                                            uiState.showUnreadOnly -> "သတင်းအားလုံးကြည့်ရန် 'မဖတ်ရသေး' ကို ပြန်နှိပ်ပါ။"
                                            else -> "ဘေးဘားမီနူးမှ အခြားကဏ္ဍ ရွေးချယ်ပါ သို့မဟုတ် အောက်သို့ဆွဲ၍ ပြန်စစ်ပါ။"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("news_feed_list"),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 6.dp,
                                    bottom = 24.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                items(
                                    items = pagedArticles,
                                    key = { it.id },
                                    contentType = { "article_header" }
                                ) { article ->
                                    ArticleHeaderCard(
                                        article = article,
                                        isRead = article.id in uiState.readArticleIds,
                                        isBookmarked = article.id in uiState.bookmarkedArticleIds,
                                        dataSaverEnabled = uiState.dataSaverEnabled,
                                        readingProgress = uiState.readingProgressMap[article.id] ?: 0f,
                                        isSelected = article.id == selectedArticleId,
                                        onToggleBookmark = { onToggleBookmark(article) },
                                        onClick = { onArticleClick(article) },
                                        modifier = Modifier
                                            .widthIn(max = 760.dp)
                                            .animateItem(
                                                fadeInSpec = tween(200),
                                                fadeOutSpec = tween(150)
                                            )
                                    )
                                }

                                // 10-per-page bottom pagination icons revealed when scrolling down
                                item(key = "feed_pagination_footer", contentType = "pagination") {
                                    FeedPaginationBar(
                                        currentPage = uiState.safeCurrentPage,
                                        totalPages = uiState.totalPages,
                                        totalCount = visibleArticles.size,
                                        onPreviousPage = {
                                            onPreviousPage()
                                            scope.launch { listState.animateScrollToItem(0) }
                                        },
                                        onNextPage = {
                                            onNextPage()
                                            scope.launch { listState.animateScrollToItem(0) }
                                        },
                                        modifier = Modifier
                                            .widthIn(max = 760.dp)
                                            .padding(top = 6.dp, bottom = 10.dp)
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

@Composable
private fun FeedPaginationBar(
    currentPage: Int,
    totalPages: Int,
    totalCount: Int,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilledTonalIconButton(
                onClick = onPreviousPage,
                enabled = currentPage > 0,
                modifier = Modifier.testTag("feed_previous_page_icon")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                    contentDescription = "ယခင် စာမျက်နှာ"
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "စာမျက်နှာ ${currentPage + 1} / $totalPages",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "စုစုပေါင်း $totalCount ပုဒ် (တစ်မျက်နှာ ၁၀ ပုဒ်)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalIconButton(
                onClick = onNextPage,
                enabled = currentPage < totalPages - 1,
                modifier = Modifier.testTag("feed_next_page_icon")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                    contentDescription = "နောက် စာမျက်နှာ"
                )
            }
        }
    }
}

@Composable
private fun ArticleHeaderCard(
    article: NewsArticle,
    isRead: Boolean,
    isBookmarked: Boolean,
    dataSaverEnabled: Boolean,
    readingProgress: Float,
    isSelected: Boolean,
    onToggleBookmark: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val contentBlurModifier = if (isRead) {
        Modifier
            .blur(1.6.dp)
            .graphicsLayer { alpha = 0.60f }
    } else {
        Modifier
    }

    ElevatedCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("article_card_${article.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                isRead -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isRead) 0.5.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = article.sourceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = article.publishedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isRead) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.testTag("read_tag_${article.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = "ဖတ်ပြီးသား",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (readingProgress in 0.05f..0.94f) {
                                        "${(readingProgress * 100).roundToInt()}%"
                                    } else {
                                        "ဖတ်ပြီးသား"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("bookmark_card_${article.id}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) {
                                Icons.Default.Bookmark
                            } else {
                                Icons.Default.BookmarkBorder
                            },
                            contentDescription = if (isBookmarked) "သိမ်းထားမှုဖြုတ်ရန်" else "သိမ်းဆည်းရန်",
                            tint = if (isBookmarked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(contentBlurModifier),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isRead) "ထပ်မံဖတ်ရှုရန်" else "အပြည့်အစုံ ဖတ်ရှုရန်",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (!dataSaverEnabled && !article.imageUrl.isNullOrBlank()) {
                    val imageRequest = remember(article.imageUrl, dataSaverEnabled) {
                        ImageRequest.Builder(context)
                            .data(article.imageUrl)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = imageRequest,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 96.dp, height = 84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Newspaper,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }

            if (readingProgress in 0.05f..0.95f) {
                LinearProgressIndicator(
                    progress = { readingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}
