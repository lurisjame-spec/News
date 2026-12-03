package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Recommend
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.model.NewsArticle
import com.example.model.ReaderThemeMode
import com.example.ui.theme.BurmaTeal
import com.example.ui.theme.UbuntuDarkBackground
import com.example.ui.theme.UbuntuDarkSurface
import com.example.ui.theme.UbuntuDarkText
import com.example.ui.theme.UbuntuDarkTextSecondary
import com.example.ui.theme.UbuntuMyanmarFamily
import com.example.ui.theme.UbuntuOrangeDark
import com.example.ui.theme.WarmPaperBackground
import com.example.ui.theme.WarmPaperInk
import com.example.ui.theme.WarmPaperSecondary
import com.example.ui.theme.WarmPaperSurface
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

private data class MaterialReaderColors(
    val background: Color,
    val surface: Color,
    val title: Color,
    val body: Color,
    val muted: Color,
    val accent: Color
)

private fun readerColorsFor(mode: ReaderThemeMode): MaterialReaderColors {
    return when (mode) {
        ReaderThemeMode.READ_MODE -> MaterialReaderColors(
            background = WarmPaperBackground,
            surface = WarmPaperSurface,
            title = WarmPaperInk,
            body = WarmPaperInk,
            muted = WarmPaperSecondary,
            accent = BurmaTeal
        )
        ReaderThemeMode.NIGHT_MODE -> MaterialReaderColors(
            background = UbuntuDarkBackground,
            surface = UbuntuDarkSurface,
            title = UbuntuDarkText,
            body = UbuntuDarkText,
            muted = UbuntuDarkTextSecondary,
            accent = UbuntuOrangeDark
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleReaderScreen(
    article: NewsArticle,
    suggestedArticles: List<NewsArticle>,
    isLoadingFullBody: Boolean,
    isBookmarked: Boolean,
    dataSaverEnabled: Boolean,
    savedReadingProgress: Float,
    hasPreviousArticle: Boolean,
    hasNextArticle: Boolean,
    readerThemeMode: ReaderThemeMode,
    fontScale: Float,
    isFullscreen: Boolean,
    showBackButton: Boolean,
    publisherCount: Int = 1,
    onOpenComparison: (() -> Unit)? = null,
    onSelectTheme: (ReaderThemeMode) -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPreviousArticle: () -> Unit,
    onNextArticle: () -> Unit,
    onSelectSuggestedArticle: (NewsArticle) -> Unit,
    onSaveReadingProgress: (String, Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = isFullscreen || showBackButton) {
        if (isFullscreen) {
            onToggleFullscreen()
        } else {
            onBack()
        }
    }

    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(isFullscreen, view) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    var activeListState by remember { mutableStateOf<LazyListState?>(null) }

    val colors = readerColorsFor(readerThemeMode)
    val fullBodyText = article.content.ifBlank { article.summary }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Non-interfering sibling shield behind Scaffold prevents taps on empty space from reaching NewsFeedScreen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            topBar = {
                if (!isFullscreen) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colors.surface,
                            titleContentColor = colors.title,
                            navigationIconContentColor = colors.title,
                            actionIconContentColor = colors.title
                        ),
                        navigationIcon = {
                            if (showBackButton) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("reader_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "သတင်းစာရင်းသို့ ပြန်သွားရန်"
                                    )
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = article.sourceName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${article.category.burmeseLabel} • ${article.publishedLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    maxLines = 1
                                )
                            }
                        },
                        actions = {
                            if (publisherCount > 1 && onOpenComparison != null) {
                                IconButton(
                                    onClick = onOpenComparison,
                                    modifier = Modifier.testTag("reader_compare_sources_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CompareArrows,
                                        contentDescription = "သတင်းဌာန $publisherCount ခု နှိုင်းယှဉ်ရန်",
                                        tint = colors.accent
                                    )
                                }
                            }
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("reader_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) {
                                        Icons.Default.Bookmark
                                    } else {
                                        Icons.Default.BookmarkBorder
                                    },
                                    contentDescription = if (isBookmarked) "သိမ်းထားမှုဖြုတ်ရန်" else "သိမ်းဆည်းရန်",
                                    tint = if (isBookmarked) colors.accent else colors.title
                                )
                            }
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.testTag("reader_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "မျက်နှာပြင်အပြည့် ဖတ်ရန်",
                                    tint = colors.accent
                                )
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, article.title)
                                        putExtra(Intent.EXTRA_TEXT, "${article.title}\n\n$fullBodyText\n\n${article.articleUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "သတင်းမျှဝေရန်"))
                                },
                                modifier = Modifier.testTag("reader_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "မျှဝေရန်"
                                )
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!isFullscreen) {
                    Surface(
                        color = colors.surface,
                        tonalElevation = 3.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = onPreviousArticle,
                                enabled = hasPreviousArticle,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("reader_previous_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "ယခင်",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            ReaderProgressLabel(
                                listState = activeListState,
                                accentColor = colors.accent
                            )

                            TextButton(
                                onClick = onNextArticle,
                                enabled = hasNextArticle,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("reader_next_button")
                            ) {
                                Text(
                                    text = "နောက်တစ်ပုဒ်",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
            ) {
                AnimatedContent(
                    targetState = article,
                    contentKey = { it.id },
                    transitionSpec = {
                        (slideInHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            initialOffsetX = { it / 6 }
                        ) + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                targetOffsetX = { -it / 6 }
                            ) + fadeOut(tween(150)))
                    },
                    label = "reader_article_switch",
                    modifier = Modifier.fillMaxSize()
                ) { activeArticle ->
                    ArticleScrollableBody(
                        article = activeArticle,
                        suggestedArticles = suggestedArticles,
                        isLoadingFullBody = isLoadingFullBody,
                        savedReadingProgress = savedReadingProgress,
                        dataSaverEnabled = dataSaverEnabled,
                        readerThemeMode = readerThemeMode,
                        fontScale = fontScale,
                        isFullscreen = isFullscreen,
                        colors = colors,
                        onSelectTheme = onSelectTheme,
                        onAdjustFontScale = onAdjustFontScale,
                        onSelectSuggestedArticle = onSelectSuggestedArticle,
                        onSaveReadingProgress = onSaveReadingProgress,
                        onListStateReady = { state ->
                            if (activeArticle.id == article.id) {
                                activeListState = state
                            }
                        }
                    )
                }

                ReaderTopProgressBar(
                    isLoadingFullBody = isLoadingFullBody,
                    listState = activeListState,
                    accentColor = colors.accent,
                    trackColor = colors.surface,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        AnimatedVisibility(
            visible = isFullscreen,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPreviousArticle,
                        enabled = hasPreviousArticle,
                        modifier = Modifier.testTag("fullscreen_previous_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                            contentDescription = "ယခင်သတင်း"
                        )
                    }
                    IconButton(
                        onClick = { onAdjustFontScale(-0.1f) },
                        modifier = Modifier.testTag("fullscreen_font_decrease")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextDecrease,
                            contentDescription = "စာလုံးသေးရန်",
                            tint = colors.title
                        )
                    }
                    IconButton(
                        onClick = { onAdjustFontScale(0.1f) },
                        modifier = Modifier.testTag("fullscreen_font_increase")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextIncrease,
                            contentDescription = "စာလုံးကြီးရန်",
                            tint = colors.title
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("fullscreen_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) {
                                Icons.Default.Bookmark
                            } else {
                                Icons.Default.BookmarkBorder
                            },
                            contentDescription = "သိမ်းဆည်းရန်",
                            tint = if (isBookmarked) colors.accent else colors.title
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = if (readerThemeMode == ReaderThemeMode.NIGHT_MODE) {
                                ReaderThemeMode.READ_MODE
                            } else {
                                ReaderThemeMode.NIGHT_MODE
                            }
                            onSelectTheme(next)
                        },
                        modifier = Modifier.testTag("fullscreen_theme_cycle")
                    ) {
                        Icon(
                            imageVector = if (readerThemeMode == ReaderThemeMode.NIGHT_MODE) {
                                Icons.Default.MenuBook
                            } else {
                                Icons.Default.DarkMode
                            },
                            contentDescription = "စာဖတ်မုဒ် / ညမုဒ် ပြောင်းရန်",
                            tint = colors.accent
                        )
                    }
                    IconButton(
                        onClick = onNextArticle,
                        enabled = hasNextArticle,
                        modifier = Modifier.testTag("fullscreen_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                            contentDescription = "နောက်သတင်း"
                        )
                    }
                    FilledTonalButton(
                        onClick = onToggleFullscreen,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("reader_exit_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "ပုံမှန်မြင်ကွင်း",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("ပုံမှန်")
                    }
                }
            }
        }
    }
}

@OptIn(FlowPreview::class)
@Composable
private fun ArticleScrollableBody(
    article: NewsArticle,
    suggestedArticles: List<NewsArticle>,
    isLoadingFullBody: Boolean,
    savedReadingProgress: Float,
    dataSaverEnabled: Boolean,
    readerThemeMode: ReaderThemeMode,
    fontScale: Float,
    isFullscreen: Boolean,
    colors: MaterialReaderColors,
    onSelectTheme: (ReaderThemeMode) -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onSelectSuggestedArticle: (NewsArticle) -> Unit,
    onSaveReadingProgress: (String, Float) -> Unit,
    onListStateReady: (LazyListState) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var initialRestoreDone by remember(article.id) { mutableStateOf(false) }

    val activeBodyText = article.content.ifBlank { article.summary }
    val paragraphs = remember(activeBodyText) {
        activeBodyText
            .split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    LaunchedEffect(article.id, listState) {
        onListStateReady(listState)
    }

    // Cancel auto-restore immediately once user touches/scrolls so downward swipes are never interrupted
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            initialRestoreDone = true
        }
    }

    // Restore saved reading position ONCE on initial open when still at top
    LaunchedEffect(article.id, paragraphs.size) {
        if (!initialRestoreDone &&
            paragraphs.size > 1 &&
            listState.firstVisibleItemIndex == 0 &&
            listState.firstVisibleItemScrollOffset == 0 &&
            !listState.isScrollInProgress
        ) {
            if (savedReadingProgress in 0.05f..0.96f) {
                val totalApprox = paragraphs.size + 3
                val targetIndex = (savedReadingProgress * (totalApprox - 1)).roundToInt()
                    .coerceIn(0, totalApprox - 1)
                if (targetIndex > 0) {
                    listState.scrollToItem(targetIndex)
                }
            }
            initialRestoreDone = true
        }
    }

    LaunchedEffect(article.id) {
        snapshotFlow { computeLazyListProgress(listState) }
            .debounce(800)
            .distinctUntilChanged()
            .collect { progress ->
                if (initialRestoreDone && !listState.isScrollInProgress && progress > 0.02f) {
                    onSaveReadingProgress(article.id, progress)
                }
            }
    }

    DisposableEffect(article.id) {
        onDispose {
            if (initialRestoreDone) {
                val finalProgress = computeLazyListProgress(listState)
                if (finalProgress > 0.02f) {
                    onSaveReadingProgress(article.id, finalProgress)
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        userScrollEnabled = true,
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_article_body_list"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = if (isFullscreen) 18.dp else 12.dp,
            bottom = if (isFullscreen) 96.dp else 36.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isFullscreen) {
            item(key = "reader_controls", contentType = "controls") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = readerThemeMode == ReaderThemeMode.READ_MODE,
                                onClick = { onSelectTheme(ReaderThemeMode.READ_MODE) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("စာဖတ်မုဒ်") },
                                modifier = Modifier.testTag("reader_theme_read_mode")
                            )
                            FilterChip(
                                selected = readerThemeMode == ReaderThemeMode.NIGHT_MODE,
                                onClick = { onSelectTheme(ReaderThemeMode.NIGHT_MODE) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DarkMode,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("ညမုဒ်") },
                                modifier = Modifier.testTag("reader_theme_night_mode")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustFontScale(-0.1f) },
                                modifier = Modifier.testTag("reader_font_decrease")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TextDecrease,
                                    contentDescription = "စာလုံးသေးရန်",
                                    tint = colors.title,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${(fontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                            IconButton(
                                onClick = { onAdjustFontScale(0.1f) },
                                modifier = Modifier.testTag("reader_font_increase")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TextIncrease,
                                    contentDescription = "စာလုံးကြီးရန်",
                                    tint = colors.title,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!dataSaverEnabled && !article.imageUrl.isNullOrBlank()) {
            item(key = "reader_hero", contentType = "hero") {
                val heroRequest = remember(article.imageUrl) {
                    ImageRequest.Builder(context)
                        .data(article.imageUrl)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = heroRequest,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                )
            }
        }

        item(key = "reader_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 740.dp)
                    .padding(top = 4.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = buildString {
                                append(article.sourceName)
                                if (!article.author.isNullOrBlank()) {
                                    append(" • ${article.author}")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = article.publishedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }

                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = UbuntuMyanmarFamily,
                        fontSize = (23f * fontScale).sp,
                        lineHeight = (34f * fontScale).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.title
                )

                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp),
                    color = colors.accent.copy(alpha = 0.28f),
                    thickness = 1.5.dp
                )
            }
        }

        itemsIndexed(
            items = paragraphs,
            key = { index, _ -> "${article.id}_p_$index" },
            contentType = { _, _ -> "paragraph" }
        ) { _, paragraph ->
            Text(
                text = paragraph,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = UbuntuMyanmarFamily,
                    fontSize = (16.5f * fontScale).sp,
                    lineHeight = (30f * fontScale).sp
                ),
                color = colors.body,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 740.dp)
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }

        if (isLoadingFullBody) {
            item(key = "reader_loading_body", contentType = "loading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 740.dp)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "သတင်းအပြည့်အစုံ ဆက်လက်ရယူနေပါသည်...",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.muted
                    )
                }
            }
        }

        item(key = "reader_end_divider", contentType = "end") {
            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 740.dp)
                    .padding(top = 8.dp),
                color = colors.muted.copy(alpha = 0.25f)
            )
        }

        if (suggestedArticles.isNotEmpty()) {
            item(key = "reader_suggestions_header", contentType = "suggestions_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 740.dp)
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Recommend,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "သင့်အတွက် အကြံပြုသတင်းများ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.title
                    )
                }
            }

            items(
                items = suggestedArticles,
                key = { "suggest_${it.id}" },
                contentType = { "suggestion_card" }
            ) { suggested ->
                Surface(
                    onClick = { onSelectSuggestedArticle(suggested) },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 740.dp)
                        .testTag("suggested_article_${suggested.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = suggested.sourceName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent
                                )
                                Text(
                                    text = "• ${suggested.publishedLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = suggested.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = UbuntuMyanmarFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 22.sp
                                ),
                                color = colors.title,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!dataSaverEnabled && !suggested.imageUrl.isNullOrBlank()) {
                            val thumbRequest = remember(suggested.imageUrl) {
                                ImageRequest.Builder(context)
                                    .data(suggested.imageUrl)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .networkCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = thumbRequest,
                                contentDescription = suggested.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.background)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "ဖတ်ရှုရန်",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeLazyListProgress(listState: LazyListState): Float {
    val layoutInfo = listState.layoutInfo
    val totalItems = layoutInfo.totalItemsCount
    if (totalItems <= 1) return 0f
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return 0f
    if (!listState.canScrollForward) return 1f
    val lastVisible = visible.last()
    val viewportEnd = layoutInfo.viewportEndOffset
    val itemFraction = if (lastVisible.size > 0) {
        ((viewportEnd - lastVisible.offset).toFloat() / lastVisible.size.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    return ((lastVisible.index.toFloat() + itemFraction) / totalItems.toFloat()).coerceIn(0f, 1f)
}

@Composable
private fun ReaderTopProgressBar(
    isLoadingFullBody: Boolean,
    listState: LazyListState?,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    if (isLoadingFullBody) {
        LinearProgressIndicator(
            modifier = modifier.fillMaxWidth(),
            color = accentColor
        )
    } else {
        val progress by remember(listState) {
            derivedStateOf {
                listState?.let { computeLazyListProgress(it) } ?: 0f
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = modifier
                .fillMaxWidth()
                .height(3.dp),
            color = accentColor,
            trackColor = trackColor
        )
    }
}

@Composable
private fun ReaderProgressLabel(
    listState: LazyListState?,
    accentColor: Color
) {
    val percent by remember(listState) {
        derivedStateOf {
            val progress = listState?.let { computeLazyListProgress(it) } ?: 0f
            (progress * 100f).roundToInt()
        }
    }
    Text(
        text = "$percent% ဖတ်ပြီး",
        style = MaterialTheme.typography.labelMedium,
        color = accentColor
    )
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
