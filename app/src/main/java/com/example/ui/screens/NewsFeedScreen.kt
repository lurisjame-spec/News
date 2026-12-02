package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.ui.FeedStatus
import com.example.ui.NewsUiState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassSurface
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.RoseAlertAccent

@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    showDrawerButton: Boolean,
    selectedArticleId: String?,
    onOpenDrawer: () -> Unit,
    onSelectCategory: (NewsCategory) -> Unit,
    onClearSourceFilter: () -> Unit,
    onUpdateSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onOpenAddWebsite: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    val visibleArticles = uiState.visibleArticles
    val hasTranslatedCards = visibleArticles.any { it.isSampleTranslation && it.translatedTitle != null }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddWebsite,
                containerColor = CyanGlassAccent,
                contentColor = DeepObsidian,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_website_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add website"
                    )
                    Text(
                        text = "Add Site",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Glass Top Bar
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showDrawerButton) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Open category slide bar",
                                    tint = GlassTextPrimary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        ) {
                            val activeSource = uiState.sources.find { it.id == uiState.selectedSourceId }
                            Text(
                                text = activeSource?.name ?: uiState.selectedCategory.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeSource != null) {
                                    "Filtered Website • Tap chip to clear"
                                } else {
                                    uiState.selectedCategory.burmeseLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) onUpdateSearch("")
                            },
                            modifier = Modifier.testTag("toggle_search_button")
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search articles",
                                tint = GlassTextPrimary
                            )
                        }

                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("refresh_feed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh news feeds",
                                tint = CyanGlassAccent
                            )
                        }
                    }

                    AnimatedVisibility(visible = searchExpanded) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onUpdateSearch,
                            placeholder = {
                                Text(
                                    "Search headlines, topics, or sources...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GlassTextMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanGlassAccent,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = GlassTextPrimary,
                                unfocusedTextColor = GlassTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 4.dp)
                                .testTag("search_input")
                        )
                    }
                }
            }

            if (uiState.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    color = CyanGlassAccent,
                    trackColor = GlassBorderSubtle
                )
            }

            // Quick Category Glass Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.selectedSourceId != null) {
                    item {
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            tintColor = RoseAlertAccent,
                            onClick = onClearSourceFilter,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear website filter",
                                    tint = RoseAlertAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "All Sources",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoseAlertAccent
                                )
                            }
                        }
                    }
                }

                items(NewsCategory.entries) { category ->
                    val selected = uiState.selectedSourceId == null && uiState.selectedCategory == category
                    val accent = categoryAccentColor(category)
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        elevated = selected,
                        tintColor = if (selected) accent else null,
                        onClick = { onSelectCategory(category) },
                        modifier = Modifier.testTag("chip_category_${category.name.lowercase()}"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accent else GlassTextSecondary
                        )
                    }
                }
            }

            // Optional Status Banner (e.g., Added Website)
            AnimatedVisibility(visible = uiState.statusBanner != null) {
                uiState.statusBanner?.let { banner ->
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        tintColor = EmeraldBurmaAccent,
                        onClick = onDismissBanner,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldBurmaAccent,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = EmeraldBurmaAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Feed Content
            when (val status = uiState.feedStatus) {
                is FeedStatus.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevated = true,
                            contentPadding = PaddingValues(28.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(color = CyanGlassAccent)
                                Text(
                                    text = "Fetching live global & Burmese feeds...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GlassTextPrimary
                                )
                                Text(
                                    text = "BBC Burmese • The Irrawaddy • World • Tech • Sports",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GlassTextMuted
                                )
                            }
                        }
                    }
                }

                is FeedStatus.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevated = true,
                            tintColor = RoseAlertAccent,
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Newspaper,
                                    contentDescription = null,
                                    tint = RoseAlertAccent,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = GlassTextPrimary
                                )
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyanGlassAccent,
                                        contentColor = DeepObsidian
                                    )
                                ) {
                                    Text("Retry Feed Sync")
                                }
                            }
                        }
                    }
                }

                is FeedStatus.Ready -> {
                    if (visibleArticles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassSurface(
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(24.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Newspaper,
                                        contentDescription = null,
                                        tint = CyanGlassAccent,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "No matching stories found",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GlassTextPrimary
                                    )
                                    Text(
                                        text = "Try switching categories, enabling websites in the slide bar, or adding a new site.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GlassTextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 310.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 96.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (hasTranslatedCards && uiState.autoTranslateBurmese) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GlassSurface(
                                        shape = RoundedCornerShape(16.dp),
                                        tintColor = EmeraldBurmaAccent,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = EmeraldBurmaAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "International articles show sample Burmese translation previews — enable Firebase AI Logic for live Gemini translation.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GlassTextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = visibleArticles,
                                key = { it.id }
                            ) { article ->
                                NewsArticleGlassCard(
                                    article = article,
                                    autoTranslate = uiState.autoTranslateBurmese,
                                    isSelected = article.id == selectedArticleId,
                                    onClick = { onArticleClick(article) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsArticleGlassCard(
    article: NewsArticle,
    autoTranslate: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = categoryAccentColor(article.category)
    val showBurmeseTranslation = autoTranslate && !article.isBurmeseNative && article.translatedTitle != null
    val displayTitle = if (showBurmeseTranslation) {
        article.translatedTitle.orEmpty()
    } else {
        article.originalTitle
    }
    val displaySummary = if (showBurmeseTranslation) {
        article.translatedSummary.orEmpty()
    } else {
        article.originalSummary
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("article_card_${article.id}"),
        shape = RoundedCornerShape(22.dp),
        elevated = isSelected,
        tintColor = if (isSelected) CyanGlassAccent else null,
        borderWidth = if (isSelected) 1.5.dp else 1.dp,
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            ) {
                if (!article.imageUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = article.imageUrl,
                        contentDescription = article.originalTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Image(
                                painter = painterResource(id = R.drawable.img_glass_cover),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_glass_cover),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    DeepObsidian.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassBadge(
                        text = article.category.displayName,
                        accentColor = accent
                    )
                    if (showBurmeseTranslation) {
                        GlassBadge(
                            text = "MY • Sample",
                            accentColor = EmeraldBurmaAccent
                        )
                    } else if (article.isBurmeseNative) {
                        GlassBadge(
                            text = "မြန်မာ",
                            accentColor = EmeraldBurmaAccent
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = article.sourceName,
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = article.publishedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = GlassTextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (showBurmeseTranslation) {
                    Text(
                        text = article.originalTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = displaySummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (showBurmeseTranslation) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            tint = EmeraldBurmaAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auto-translated preview (Burmese)",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBurmaAccent
                        )
                    }
                }
            }
        }
    }
}
