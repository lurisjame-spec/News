package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.FacebookPageSource
import com.example.model.FacebookViewMode
import com.example.model.NewsArticle
import com.example.model.TimeFilter
import com.example.ui.NewsUiState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassSurface
import com.example.ui.theme.AmberSaffronAccent
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.VioletGlowAccent

private const val EXTRACT_POSTS_JS = """
(function() {
  var results = [];
  var seen = {};
  var candidates = document.querySelectorAll('[role="article"], article, div[data-ad-preview="message"]');
  if (!candidates || candidates.length === 0) {
    candidates = document.querySelectorAll('div[data-ft], div[dir="auto"]');
  }
  for (var i = 0; i < candidates.length && results.length < 25; i++) {
    var el = candidates[i];
    var text = (el.innerText || el.textContent || '').trim();
    if (!text || text.length < 25) continue;
    var key = text.slice(0, 80);
    if (seen[key]) continue;
    seen[key] = true;

    var linkEl = el.querySelector('a[href*="/posts/"], a[href*="/permalink/"], a[href*="story_fbid"], a[href*="/videos/"], a[href*="/photos/"]');
    var postUrl = linkEl ? linkEl.href : window.location.href;

    var imgEl = el.querySelector('img[src*="fbcdn"], img[src*="scontent"]');
    var imgUrl = imgEl ? imgEl.src : '';

    var timeEl = el.querySelector('abbr, a[aria-label*="ago"], span[id*="jsc_c"]');
    var timeText = timeEl ? (timeEl.innerText || timeEl.getAttribute('aria-label') || '').trim() : '';

    results.push({
      text: text.slice(0, 1500),
      url: postUrl,
      image: imgUrl,
      time: timeText
    });
  }
  return JSON.stringify(results);
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FacebookHomeScreen(
    uiState: NewsUiState,
    showDrawerButton: Boolean,
    selectedArticleId: String?,
    onOpenDrawer: () -> Unit,
    onSelectFacebookPage: (FacebookPageSource) -> Unit,
    onSelectViewMode: (FacebookViewMode) -> Unit,
    onToggleTimeFilter: (TimeFilter) -> Unit,
    onStartExtracting: () -> Unit,
    onPostsExtracted: (FacebookPageSource, String) -> Unit,
    onRefreshRss: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onOpenAddPage: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val activePage = uiState.activeFacebookPage
    val visibleArticles = uiState.visibleArticles

    fun triggerExtraction() {
        val wv = webViewRef
        if (wv != null) {
            onStartExtracting()
            wv.evaluateJavascript(EXTRACT_POSTS_JS) { raw ->
                onPostsExtracted(activePage, raw ?: "[]")
            }
        } else {
            onSelectViewMode(FacebookViewMode.POST_CARDS)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddPage,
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
                        contentDescription = "Add Facebook page"
                    )
                    Text(
                        text = "Add FB Page",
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    contentDescription = "Open slide bar",
                                    tint = GlassTextPrimary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = activePage.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Facebook Posts • ${uiState.timeFilter.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                if (uiState.viewMode == FacebookViewMode.LIVE_PAGE) {
                                    webViewRef?.reload()
                                } else {
                                    onRefreshRss()
                                }
                            },
                            modifier = Modifier.testTag("refresh_feed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload Facebook page",
                                tint = CyanGlassAccent
                            )
                        }

                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activePage.pageUrl))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.testTag("open_fb_external_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open in Facebook app or browser",
                                tint = GlassTextPrimary
                            )
                        }
                    }

                    // Mode Switcher: Live Page vs Post Cards + Extract Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FacebookViewMode.entries.forEach { mode ->
                            val selected = uiState.viewMode == mode
                            GlassSurface(
                                shape = RoundedCornerShape(50),
                                elevated = selected,
                                tintColor = if (selected) VioletGlowAccent else null,
                                onClick = { onSelectViewMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_${mode.name.lowercase()}"),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (mode == FacebookViewMode.POST_CARDS && visibleArticles.isNotEmpty()) {
                                            "${mode.label} (${visibleArticles.size})"
                                        } else {
                                            mode.label
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) VioletGlowAccent else GlassTextSecondary
                                    )
                                }
                            }
                        }

                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            elevated = true,
                            tintColor = EmeraldBurmaAccent,
                            onClick = { triggerExtraction() },
                            modifier = Modifier.testTag("extract_posts_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Extract visible posts to Glass cards",
                                    tint = EmeraldBurmaAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Extract",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldBurmaAccent
                                )
                            }
                        }
                    }
                }
            }

            // Page Switcher + Last 3 Days Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val is3Days = uiState.timeFilter == TimeFilter.LAST_3_DAYS
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        elevated = is3Days,
                        tintColor = if (is3Days) AmberSaffronAccent else null,
                        onClick = {
                            onToggleTimeFilter(
                                if (is3Days) TimeFilter.ALL else TimeFilter.LAST_3_DAYS
                            )
                        },
                        modifier = Modifier.testTag("chip_time_filter"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Time window",
                                tint = if (is3Days) AmberSaffronAccent else GlassTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = uiState.timeFilter.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (is3Days) AmberSaffronAccent else GlassTextSecondary
                            )
                        }
                    }
                }

                items(uiState.facebookPages, key = { it.id }) { page ->
                    val isSelected = page.id == activePage.id
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        elevated = isSelected,
                        tintColor = if (isSelected) CyanGlassAccent else null,
                        onClick = { onSelectFacebookPage(page) },
                        modifier = Modifier.testTag("chip_fb_page_${page.id}"),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Forum,
                                contentDescription = null,
                                tint = if (isSelected) CyanGlassAccent else GlassTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = page.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) CyanGlassAccent else GlassTextSecondary
                            )
                        }
                    }
                }
            }

            // Status Banner
            AnimatedVisibility(visible = uiState.statusBanner != null) {
                uiState.statusBanner?.let { banner ->
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        tintColor = EmeraldBurmaAccent,
                        onClick = onDismissBanner,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.labelSmall,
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

            if ((webProgress in 1..99 && uiState.viewMode == FacebookViewMode.LIVE_PAGE) ||
                uiState.isExtractingPosts || uiState.isRefreshing
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    color = CyanGlassAccent,
                    trackColor = GlassBorderSubtle
                )
            }

            // Keep WebView mounted so switching between Live Page & Post Cards preserves scroll/login state
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // 1. Live Facebook Page WebView
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    userAgentString =
                                        "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        return if (url.startsWith("http://") || url.startsWith("https://")) {
                                            false
                                        } else {
                                            runCatching {
                                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                            true
                                        }
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        webProgress = newProgress
                                    }
                                }
                                tag = activePage.id
                                loadUrl(activePage.pageUrl)
                                webViewRef = this
                            }
                        },
                        update = { wv ->
                            if (wv.tag != activePage.id) {
                                wv.tag = activePage.id
                                wv.loadUrl(activePage.pageUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 2. Extracted Glass Post Cards Overlay (when Post Cards mode is active)
                if (uiState.viewMode == FacebookViewMode.POST_CARDS) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DeepObsidian.copy(alpha = 0.94f))
                    ) {
                        if (visibleArticles.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassSurface(
                                    shape = RoundedCornerShape(24.dp),
                                    elevated = true,
                                    contentPadding = PaddingValues(24.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Forum,
                                            contentDescription = null,
                                            tint = VioletGlowAccent,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = "No Facebook posts extracted yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GlassTextPrimary
                                        )
                                        Text(
                                            text = "Open Live Page, scroll through the page's posts (or sign in if Facebook prompts), then tap Extract to view them as Glass cards filtered to ${uiState.timeFilter.label}.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = GlassTextSecondary
                                        )
                                        Button(
                                            onClick = { onSelectViewMode(FacebookViewMode.LIVE_PAGE) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CyanGlassAccent,
                                                contentColor = DeepObsidian
                                            )
                                        ) {
                                            Text("Go to Live Page")
                                        }
                                    }
                                }
                            }
                        } else {
                            val hasTranslated = visibleArticles.any { it.isSampleTranslation && it.translatedTitle != null }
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
                                if (hasTranslated && uiState.autoTranslateBurmese) {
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
                                                    text = "Non-Burmese Facebook posts show sample Burmese translation previews — enable Firebase AI Logic for live Gemini translation.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GlassTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                items(visibleArticles, key = { it.id }) { article ->
                                    FacebookPostGlassCard(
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
}

@Composable
private fun FacebookPostGlassCard(
    article: NewsArticle,
    autoTranslate: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val showTranslation = autoTranslate && !article.isBurmeseNative && article.translatedTitle != null
    val displayTitle = if (showTranslation) article.translatedTitle.orEmpty() else article.originalTitle
    val displaySummary = if (showTranslation) article.translatedSummary.orEmpty() else article.originalSummary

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
                                colors = listOf(Color.Transparent, DeepObsidian.copy(alpha = 0.78f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassBadge(text = "Facebook Post", accentColor = VioletGlowAccent)
                    if (showTranslation) {
                        GlassBadge(text = "MY • Sample", accentColor = EmeraldBurmaAccent)
                    } else if (article.isBurmeseNative) {
                        GlassBadge(text = "မြန်မာ", accentColor = EmeraldBurmaAccent)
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

                Text(
                    text = displaySummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTextSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                if (showTranslation) {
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
