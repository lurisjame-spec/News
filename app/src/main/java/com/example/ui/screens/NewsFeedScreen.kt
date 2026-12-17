package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.model.ArticleCluster
import com.example.model.DateFilterOption
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.ReaderThemeMode
import com.example.model.SearchSortOption
import com.example.ui.FeedStatus
import com.example.ui.NewsUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    showDrawerButton: Boolean,
    selectedArticleId: String?,
    onOpenDrawer: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (NewsCategory) -> Unit,
    onSelectSourceFilter: (String?) -> Unit,
    onSelectDateFilter: (DateFilterOption) -> Unit,
    onSelectSortOption: (SearchSortOption) -> Unit,
    onResetSearchFilters: () -> Unit,
    onRefresh: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleUnreadOnly: () -> Unit,
    onToggleSuggestedOnly: () -> Unit,
    onToggleSavedOnly: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onOpenComparison: (ArticleCluster) -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onDismissBanner: () -> Unit,
    onClearPendingNewArticles: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val visibleClusters = uiState.visibleClusters
    val currentClusterKeys = remember(visibleClusters) { visibleClusters.map { it.clusterId } }
    var previousClusterKeys by remember { mutableStateOf<List<String>>(emptyList()) }

    val isScrolledDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    // Preserve reader scroll position when background refresh prepends new stories
    LaunchedEffect(currentClusterKeys) {
        val prevKeys = previousClusterKeys
        val anchorIdx = listState.firstVisibleItemIndex
        val anchorOffset = listState.firstVisibleItemScrollOffset
        val anchorKey = prevKeys.getOrNull(anchorIdx)
        if (prevKeys.isNotEmpty() &&
            (anchorIdx > 0 || anchorOffset > 0) &&
            anchorKey != null &&
            prevKeys != currentClusterKeys
        ) {
            val newIdx = currentClusterKeys.indexOf(anchorKey)
            if (newIdx >= 0 && newIdx != anchorIdx) {
                listState.scrollToItem(newIdx, anchorOffset)
            }
        }
        previousClusterKeys = currentClusterKeys
    }

    // Clear "new articles available" indicator once user returns to the top of the feed
    LaunchedEffect(isScrolledDown, uiState.pendingNewArticlesCount) {
        if (!isScrolledDown && uiState.pendingNewArticlesCount > 0) {
            onClearPendingNewArticles()
        }
    }

    val activeSourceName = remember(uiState.sources, uiState.selectedSourceId) {
        uiState.sources.find { it.id == uiState.selectedSourceId }?.name
    }
    val isNightMode = uiState.readerThemeMode == ReaderThemeMode.NIGHT_MODE
    val hasUnreadVisible by remember(visibleClusters, uiState.readArticleIds) {
        derivedStateOf {
            visibleClusters.any { cluster ->
                cluster.primaryArticle.id !in uiState.readArticleIds
            }
        }
    }
    val hasActiveSearchFilters = uiState.searchQuery.isNotBlank() ||
        uiState.selectedCategory != NewsCategory.ALL ||
        uiState.selectedSourceId != null ||
        uiState.dateFilter != DateFilterOption.ALL_7_DAYS ||
        uiState.sortOption != SearchSortOption.NEWEST

    val showLeadHero = !uiState.showSavedOnly &&
        !uiState.showSuggestedOnly &&
        !uiState.showUnreadOnly &&
        uiState.searchQuery.isBlank() &&
        uiState.selectedSourceId == null &&
        uiState.sortOption == SearchSortOption.NEWEST

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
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
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = when {
                                    uiState.showSavedOnly -> "သိမ်းဆည်းထားသော"
                                    uiState.showSuggestedOnly -> "သင့်အတွက် အကြံပြု"
                                    activeSourceName != null -> activeSourceName
                                    else -> "Burma News"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val statusText = when {
                                uiState.showSavedOnly -> "အော့ဖ်လိုင်း • ${visibleClusters.size} ပုဒ်"
                                uiState.showSuggestedOnly -> "စိတ်ဝင်စားမှုအလိုက် • ${visibleClusters.size} ပုဒ်"
                                uiState.isOfflineMode -> "အော့ဖ်လိုင်းမုဒ် • ${visibleClusters.size} ပုဒ်"
                                uiState.dataSaverEnabled -> "ဒေတာချွေတာ • ${visibleClusters.size} ပုဒ်"
                                uiState.lastUpdatedLabel.isNotBlank() ->
                                    "မြန်မာသတင်း • ${visibleClusters.size} ပုဒ် • ${uiState.lastUpdatedLabel}"
                                else -> "မြန်မာသတင်းစုံ • အလိုအလျောက် ၁မိနစ်တိုင်း"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (uiState.isOfflineMode) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = "အော့ဖ်လိုင်း",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else if (uiState.dataSaverEnabled) {
                                    Icon(
                                        imageVector = Icons.Default.DataSaverOn,
                                        contentDescription = "ဒေတာချွေတာ",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.isOfflineMode) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Editorial Category Strip (sticky text tabs with crimson underline bar)
            if (!uiState.showSavedOnly) {
                val visibleCategories = remember(uiState.categoryCounts) {
                    NewsCategory.entries.filter { category ->
                        category != NewsCategory.SPORTS || (uiState.categoryCounts[category] ?: 0) > 0
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleCategories.forEach { category ->
                        val selected = uiState.selectedCategory == category && uiState.selectedSourceId == null
                        EditorialSectionTab(
                            label = category.burmeseLabel,
                            selected = selected,
                            onClick = { onSelectCategory(category) },
                            modifier = Modifier.testTag("feed_tab_${category.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }

            // Slim View & Quick Utility Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorialFilterTag(
                    label = "အကြံပြု",
                    selected = uiState.showSuggestedOnly && !uiState.showSavedOnly,
                    onClick = onToggleSuggestedOnly,
                    modifier = Modifier.testTag("filter_suggested_only_chip")
                )

                EditorialFilterTag(
                    label = "မဖတ်ရသေး (${uiState.unreadCountInFeed})",
                    selected = uiState.showUnreadOnly,
                    onClick = onToggleUnreadOnly,
                    modifier = Modifier.testTag("filter_unread_only_chip")
                )

                EditorialFilterTag(
                    label = "သိမ်းပြီး (${uiState.savedArticles.size})",
                    selected = uiState.showSavedOnly,
                    onClick = onToggleSavedOnly,
                    modifier = Modifier.testTag("filter_saved_only_chip")
                )

                AnimatedVisibility(visible = uiState.dataSaverEnabled) {
                    EditorialFilterTag(
                        label = "ဒေတာချွေတာ ×",
                        selected = true,
                        onClick = { onToggleDataSaver(false) },
                        modifier = Modifier.testTag("filter_data_saver_chip")
                    )
                }

                if (hasUnreadVisible) {
                    Text(
                        text = "အားလုံးဖတ်ပြီး",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onMarkAllRead)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("mark_all_read_button")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

            // Expandable Search & Filter Drawer
            AnimatedVisibility(
                visible = searchExpanded || uiState.searchQuery.isNotEmpty(),
                enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = 8.dp, bottom = 8.dp)
                        .testTag("advanced_search_panel"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "ခေါင်းစဉ်၊ စကားလုံး သို့မဟုတ် သတင်းဌာန (မြန်မာ / English)...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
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
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("search_news_input")
                    )

                    if (uiState.searchQuery.isBlank() && uiState.suggestedSearchTopics.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ခေါင်းစဉ်:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            uiState.suggestedSearchTopics.forEach { topic ->
                                EditorialFilterTag(
                                    label = topic,
                                    selected = false,
                                    onClick = { onSearchChange(topic) },
                                    modifier = Modifier.testTag("search_suggestion_$topic")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SearchSortOption.entries.forEach { option ->
                            EditorialFilterTag(
                                label = option.burmeseLabel,
                                selected = uiState.sortOption == option,
                                onClick = { onSelectSortOption(option) },
                                modifier = Modifier.testTag("search_sort_${option.name.lowercase()}")
                            )
                        }
                        DateFilterOption.entries.forEach { dateOption ->
                            EditorialFilterTag(
                                label = dateOption.burmeseLabel,
                                selected = uiState.dateFilter == dateOption,
                                onClick = { onSelectDateFilter(dateOption) },
                                modifier = Modifier.testTag("search_date_${dateOption.name.lowercase()}")
                            )
                        }
                        if (hasActiveSearchFilters) {
                            Text(
                                text = "ပြန်စရန်",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable(onClick = onResetSearchFilters)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("reset_search_filters_button")
                            )
                        }
                    }

                    if (!uiState.showSavedOnly) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            uiState.sources.filter { it.isEnabled }.forEach { src ->
                                EditorialFilterTag(
                                    label = src.name,
                                    selected = uiState.selectedSourceId == src.id,
                                    onClick = {
                                        onSelectSourceFilter(if (uiState.selectedSourceId == src.id) null else src.id)
                                    },
                                    modifier = Modifier.testTag("search_source_${src.id}")
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }

            // Status / Notice Banner
            AnimatedVisibility(
                visible = uiState.statusBanner != null,
                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(130))
            ) {
                uiState.statusBanner?.let { banner ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissBanner) {
                                Text("ပိတ်မည်")
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            when (val status = uiState.feedStatus) {
                is FeedStatus.Loading -> {
                    EditorialLoadingSkeleton(modifier = Modifier.weight(1f))
                }

                is FeedStatus.Error -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("retry_feed_button")
                            ) {
                                Text("ထပ်မံကြိုးစားမည်")
                            }
                        }
                    }
                }

                is FeedStatus.Ready -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (visibleClusters.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.widthIn(max = 420.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Newspaper,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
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
                                            uiState.showSavedOnly -> "သတင်းဘေးရှိ Bookmark ခလုတ်ကိုနှိပ်ပြီး အော့ဖ်လိုင်းဖတ်ရန် သိမ်းနိုင်ပါသည်။"
                                            uiState.showUnreadOnly -> "သတင်းအားလုံးကြည့်ရန် 'မဖတ်ရသေး' ကို ပြန်နှိပ်ပါ။"
                                            else -> "အခြားကဏ္ဍ ရွေးချယ်ပါ သို့မဟုတ် စစ်ထုတ်ချက် ပြန်စပါ။"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasActiveSearchFilters || uiState.showUnreadOnly || uiState.showSuggestedOnly) {
                                        TextButton(onClick = onResetSearchFilters) {
                                            Text("စစ်ထုတ်ချက်အားလုံး ပြန်စရန်")
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                userScrollEnabled = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("news_feed_list"),
                                contentPadding = PaddingValues(bottom = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                itemsIndexed(
                                    items = visibleClusters,
                                    key = { _, cluster -> cluster.clusterId },
                                    contentType = { index, _ ->
                                        if (index == 0 && showLeadHero) "lead_story" else "wire_row"
                                    }
                                ) { index, cluster ->
                                    val article = cluster.primaryArticle
                                    val isRead = article.id in uiState.readArticleIds
                                    val isBookmarked = article.id in uiState.bookmarkedArticleIds
                                    val readingProgress = uiState.readingProgressMap[article.id] ?: 0f
                                    val isSelected = article.id == selectedArticleId

                                    if (index == 0 && showLeadHero) {
                                        EditorialLeadStoryItem(
                                            cluster = cluster,
                                            isRead = isRead,
                                            isBookmarked = isBookmarked,
                                            dataSaverEnabled = uiState.dataSaverEnabled,
                                            readingProgress = readingProgress,
                                            isSelected = isSelected,
                                            onToggleBookmark = { onToggleBookmark(article) },
                                            onOpenComparison = { onOpenComparison(cluster) },
                                            onClick = { onArticleClick(article) },
                                            modifier = Modifier.widthIn(max = 780.dp)
                                        )
                                    } else {
                                        EditorialWireRow(
                                            cluster = cluster,
                                            isRead = isRead,
                                            isBookmarked = isBookmarked,
                                            dataSaverEnabled = uiState.dataSaverEnabled,
                                            readingProgress = readingProgress,
                                            isSelected = isSelected,
                                            onToggleBookmark = { onToggleBookmark(article) },
                                            onOpenComparison = { onOpenComparison(cluster) },
                                            onClick = { onArticleClick(article) },
                                            modifier = Modifier.widthIn(max = 780.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Jump-free New Stories Indicator Pill when user is scrolled down
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.pendingNewArticlesCount > 0 && isScrolledDown,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    onClearPendingNewArticles()
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(0)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shadowElevation = 4.dp,
                                modifier = Modifier.testTag("new_articles_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "သတင်းအသစ် ${uiState.pendingNewArticlesCount} ပုဒ် • အပေါ်သို့",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (uiState.isRefreshing) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .align(Alignment.TopCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSectionTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(28.dp)
                .height(2.5.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                )
        )
    }
}

@Composable
private fun EditorialFilterTag(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun EditorialLeadStoryItem(
    cluster: ArticleCluster,
    isRead: Boolean,
    isBookmarked: Boolean,
    dataSaverEnabled: Boolean,
    readingProgress: Float,
    isSelected: Boolean,
    onToggleBookmark: () -> Unit,
    onOpenComparison: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val article = cluster.primaryArticle
    val context = LocalContext.current
    val leadImageUrl = cluster.leadImageUrl ?: article.imageUrl
    val rowBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.background
    }
    val readAlpha = if (isRead) Modifier.graphicsLayer { alpha = 0.62f } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .testTag("article_card_${article.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!dataSaverEnabled && !leadImageUrl.isNullOrBlank()) {
                val imageRequest = remember(leadImageUrl) {
                    ImageRequest.Builder(context)
                        .data(leadImageUrl)
                        .size(960, 540)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = article.sourceName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "• ${article.category.burmeseLabel} • ${article.publishedLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isRead) {
                        Text(
                            text = if (readingProgress in 0.05f..0.94f) {
                                "• ${(readingProgress * 100).roundToInt()}%"
                            } else {
                                "• ဖတ်ပြီး"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.testTag("read_tag_${article.id}")
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_card_${article.id}")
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
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = readAlpha
            )

            val summaryText = article.summary.trim()
            if (summaryText.isNotEmpty() && !summaryText.equals(article.title.trim(), ignoreCase = true)) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = readAlpha
                )
            }

            if (cluster.hasMultiplePublishers) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenComparison)
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("compare_sources_${article.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "သတင်းဌာန ${cluster.publisherCount} ခု နှိုင်းယှဉ်ရန်",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (readingProgress in 0.05f..0.95f) {
                LinearProgressIndicator(
                    progress = { readingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun EditorialWireRow(
    cluster: ArticleCluster,
    isRead: Boolean,
    isBookmarked: Boolean,
    dataSaverEnabled: Boolean,
    readingProgress: Float,
    isSelected: Boolean,
    onToggleBookmark: () -> Unit,
    onOpenComparison: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val article = cluster.primaryArticle
    val context = LocalContext.current
    val thumbUrl = cluster.leadImageUrl ?: article.imageUrl
    val rowBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.background
    }
    val readAlpha = if (isRead) Modifier.graphicsLayer { alpha = 0.62f } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .testTag("article_card_${article.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = article.sourceName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "• ${article.category.burmeseLabel} • ${article.publishedLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isRead) {
                        Text(
                            text = if (readingProgress in 0.05f..0.94f) {
                                "• ${(readingProgress * 100).roundToInt()}%"
                            } else {
                                "• ဖတ်ပြီး"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.testTag("read_tag_${article.id}")
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_card_${article.id}")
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(readAlpha),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    val summaryText = article.summary.trim()
                    if (summaryText.isNotEmpty() &&
                        !summaryText.equals(article.title.trim(), ignoreCase = true)
                    ) {
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!dataSaverEnabled && !thumbUrl.isNullOrBlank()) {
                    val imageRequest = remember(thumbUrl) {
                        ImageRequest.Builder(context)
                            .data(thumbUrl)
                            .size(240, 180)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 96.dp, height = 70.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }

            if (cluster.hasMultiplePublishers) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenComparison)
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("compare_sources_${article.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "သတင်းဌာန ${cluster.publisherCount} ခု နှိုင်းယှဉ်ရန်",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (readingProgress in 0.05f..0.95f) {
                LinearProgressIndicator(
                    progress = { readingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun EditorialLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
        )
        Text(
            text = "မြန်မာသတင်းများ ရယူနေပါသည်...",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Lead skeleton block
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(20.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 68.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}
