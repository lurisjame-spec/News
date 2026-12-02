package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.ReaderThemeMode
import com.example.ui.FeedStatus
import com.example.ui.NewsUiState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassSurface
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.AmberSaffronAccent
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.RoseAlertAccent
import com.example.ui.theme.VioletGlowAccent

@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    showDrawerButton: Boolean,
    selectedArticleId: String?,
    onOpenDrawer: () -> Unit,
    onSelectCategory: (NewsCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onCycleReaderTheme: () -> Unit,
    onOpenCreditsPolicy: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onOpenAddWebsite: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleArticles = uiState.visibleArticles
    val activeSourceName = uiState.sources.find { it.id == uiState.selectedSourceId }?.name

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenAddWebsite,
                containerColor = CyanGlassAccent,
                contentColor = DeepObsidian,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("fab_add_website"),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "သတင်းဝက်ဘ်ဆိုဒ်အသစ်ထည့်ရန်"
                    )
                },
                text = {
                    Text(
                        text = "ဆိုဒ်ထည့်မည်",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Top Glass App Bar
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (showDrawerButton) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "မီနူးဖွင့်ရန်",
                                    tint = GlassTextPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(start = if (showDrawerButton) 2.dp else 8.dp)) {
                            Text(
                                text = activeSourceName ?: uiState.selectedCategory.burmeseLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "မြန်မာဘာသာပြန်အင်ဂျင် • YODA (603)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCycleReaderTheme,
                            modifier = Modifier.testTag("feed_theme_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "စာဖတ်မုဒ် အပြင်အဆင်ပြောင်းရန်",
                                tint = VioletGlowAccent
                            )
                        }
                        IconButton(
                            onClick = onOpenCreditsPolicy,
                            modifier = Modifier.testTag("feed_policy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Policy,
                                contentDescription = "မူဝါဒနှင့် ခရက်ဒစ်များ",
                                tint = AmberSaffronAccent
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("refresh_feed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "သတင်းများ ပြန်လည်ရယူရန်",
                                tint = GlassTextPrimary
                            )
                        }
                    }
                }
            }

            if (uiState.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    color = CyanGlassAccent,
                    trackColor = GlassBorderSubtle
                )
            }

            // Search & Quick Language/Theme Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "သတင်းခေါင်းစဉ် သို့မဟုတ် အကြောင်းအရာ ရှာရန်...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GlassTextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "ရှာရန်",
                            tint = CyanGlassAccent
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "ရှာဖွေမှု ရှင်းရန်",
                                    tint = GlassTextMuted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanGlassAccent,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = GlassTextPrimary,
                        unfocusedTextColor = GlassTextPrimary,
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.03f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_news_input")
                )

                // Horizontal Category Chips + Auto-Translate Quick Pill
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item {
                        val active = uiState.autoTranslateBurmese
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            elevated = active,
                            tintColor = if (active) EmeraldBurmaAccent else null,
                            onClick = { onToggleAutoTranslate(!active) },
                            modifier = Modifier.testTag("feed_translate_pill"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = if (active) EmeraldBurmaAccent else GlassTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (active) "မြန်မာဘာသာပြန်: ဖွင့်" else "မူရင်းဘာသာ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) EmeraldBurmaAccent else GlassTextSecondary
                                )
                            }
                        }
                    }

                    items(NewsCategory.entries) { category ->
                        val selected = uiState.selectedCategory == category && uiState.selectedSourceId == null
                        val accent = categoryAccentColor(category)
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            elevated = selected,
                            tintColor = if (selected) accent else null,
                            onClick = { onSelectCategory(category) },
                            modifier = Modifier.testTag("feed_category_${category.name.lowercase()}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = category.burmeseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) GlassTextPrimary else GlassTextSecondary
                            )
                        }
                    }
                }
            }

            // Status Banner
            uiState.statusBanner?.let { banner ->
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    tintColor = EmeraldBurmaAccent,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldBurmaAccent,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissBanner) {
                            Text("ပိတ်မည်", color = GlassTextPrimary)
                        }
                    }
                }
            }

            // Feed Content
            when (val status = uiState.feedStatus) {
                is FeedStatus.Loading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevated = true,
                            contentPadding = PaddingValues(26.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = CyanGlassAccent)
                                Text(
                                    text = "သတင်းဝက်ဘ်ဆိုဒ်များမှ ဆောင်းပါးအပြည့်အစုံ ရယူပြီး\nမြန်မာဘာသာသို့ ပြန်ဆိုနေပါသည်...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GlassTextPrimary
                                )
                            }
                        }
                    }
                }

                is FeedStatus.Error -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            tintColor = RoseAlertAccent,
                            elevated = true,
                            contentPadding = PaddingValues(22.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = RoseAlertAccent,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GlassTextPrimary
                                )
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyanGlassAccent,
                                        contentColor = DeepObsidian
                                    ),
                                    modifier = Modifier.testTag("retry_feed_button")
                                ) {
                                    Text("ထပ်မံကြိုးစားမည်")
                                }
                            }
                        }
                    }
                }

                is FeedStatus.Ready -> {
                    if (visibleArticles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassSurface(
                                shape = RoundedCornerShape(24.dp),
                                elevated = true,
                                contentPadding = PaddingValues(22.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuOpen,
                                        contentDescription = null,
                                        tint = CyanGlassAccent,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "ရွေးချယ်ထားသော ကဏ္ဍအတွက် သတင်းမတွေ့ရှိသေးပါ။",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GlassTextPrimary
                                    )
                                    Text(
                                        text = "အခြားသတင်းကဏ္ဍ ရွေးချယ်ပါ သို့မဟုတ် ဝက်ဘ်ဆိုဒ်အသစ် ထည့်သွင်းပါ။",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GlassTextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Adaptive(minSize = 330.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("news_feed_list"),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 8.dp,
                                bottom = 92.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalItemSpacing = 12.dp
                        ) {
                            items(visibleArticles, key = { it.id }) { article ->
                                FullArticleFeedCard(
                                    article = article,
                                    autoTranslateBurmese = uiState.autoTranslateBurmese,
                                    readerThemeMode = uiState.readerThemeMode,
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
private fun FullArticleFeedCard(
    article: NewsArticle,
    autoTranslateBurmese: Boolean,
    readerThemeMode: ReaderThemeMode,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = categoryAccentColor(article.category)
    val useBurmese = autoTranslateBurmese && !article.isBurmeseNative && !article.translatedTitle.isNullOrBlank()
    val displayTitle = if (useBurmese) article.translatedTitle.orEmpty() else article.originalTitle

    // Show full uncropped article text in feed cards (no truncation or ellipsis)
    val displayBody = if (useBurmese) {
        article.translatedContent
            ?: article.translatedSummary
            ?: article.originalContent.ifBlank { article.originalSummary }
    } else {
        article.originalContent.ifBlank { article.originalSummary }
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("article_card_${article.id}"),
        shape = RoundedCornerShape(22.dp),
        elevated = isSelected,
        tintColor = if (isSelected) accent else null,
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cover image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            ) {
                if (!article.imageUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = article.imageUrl,
                        contentDescription = displayTitle,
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
                                listOf(Color.Transparent, DeepObsidian.copy(alpha = 0.72f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassBadge(
                        text = article.category.burmeseLabel,
                        accentColor = accent
                    )
                    if (article.isBurmeseNative) {
                        GlassBadge(text = "မြန်မာမူရင်း", accentColor = EmeraldBurmaAccent)
                    } else if (useBurmese) {
                        GlassBadge(text = "မြန်မာဘာသာပြန်", accentColor = EmeraldBurmaAccent)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${article.sourceName} • ${article.publishedLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanGlassAccent,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "စာဖတ်မုဒ်ဖြင့် ဖွင့်ရန်",
                        tint = GlassTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Full uncropped headline
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        lineHeight = 25.sp
                    ),
                    color = GlassTextPrimary,
                    fontWeight = FontWeight.Bold
                )

                // Full uncropped article content (never cropped or removed)
                Text(
                    text = displayBody,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 24.sp
                    ),
                    color = GlassTextSecondary
                )

                if (useBurmese && !article.translationEngineLabel.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldBurmaAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = article.translationEngineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBurmaAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Credit: ${article.sourceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSaffronAccent,
                        modifier = Modifier.weight(1f)
                    )
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        tintColor = CyanGlassAccent,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "စာဖတ်မုဒ် (${readerThemeMode.burmeseName})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                    }
                }
            }
        }
    }
}
