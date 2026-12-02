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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import coil.compose.SubcomposeAsyncImage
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

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ArticleReaderScreen(
    article: NewsArticle,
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
    onSelectTheme: (ReaderThemeMode) -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPreviousArticle: () -> Unit,
    onNextArticle: () -> Unit,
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

    val scrollState = rememberScrollState()
    var restoredArticleId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(article.id) {
        if (restoredArticleId != article.id) {
            if (savedReadingProgress <= 0.02f) {
                scrollState.scrollTo(0)
                restoredArticleId = article.id
            } else {
                restoredArticleId = null
            }
        }
    }

    LaunchedEffect(article.id, scrollState.maxValue) {
        if (restoredArticleId != article.id && scrollState.maxValue > 0) {
            val targetScroll = (savedReadingProgress * scrollState.maxValue).roundToInt()
            scrollState.scrollTo(targetScroll.coerceIn(0, scrollState.maxValue))
            restoredArticleId = article.id
        }
    }

    val liveProgress by remember {
        derivedStateOf {
            val max = scrollState.maxValue
            if (max <= 0) 0f else (scrollState.value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(article.id) {
        snapshotFlow {
            val max = scrollState.maxValue
            if (max <= 0) 0f else (scrollState.value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }
            .debounce(350)
            .distinctUntilChanged()
            .collect { progress ->
                if (restoredArticleId == article.id && progress > 0.01f) {
                    onSaveReadingProgress(article.id, progress)
                }
            }
    }

    DisposableEffect(article.id) {
        onDispose {
            val max = scrollState.maxValue
            if (max > 0 && restoredArticleId == article.id) {
                val finalProgress = (scrollState.value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                if (finalProgress > 0.01f) {
                    onSaveReadingProgress(article.id, finalProgress)
                }
            }
        }
    }

    val colors = readerColorsFor(readerThemeMode)
    val fullBodyText = article.content.ifBlank { article.summary }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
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

                            Text(
                                text = "${(liveProgress * 100).roundToInt()}% ဖတ်ပြီး",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
            ) {
                if (isLoadingFullBody) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { liveProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = colors.accent,
                        trackColor = colors.surface
                    )
                }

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
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { activeArticle ->
                    val activeBodyText = activeArticle.content.ifBlank { activeArticle.summary }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = if (isFullscreen) 18.dp else 12.dp,
                                bottom = if (isFullscreen) 96.dp else 24.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (!isFullscreen) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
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

                            if (!dataSaverEnabled && !activeArticle.imageUrl.isNullOrBlank()) {
                                val heroRequest = remember(activeArticle.imageUrl, dataSaverEnabled) {
                                    ImageRequest.Builder(context)
                                        .data(activeArticle.imageUrl)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .networkCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(true)
                                        .build()
                                }
                                SubcomposeAsyncImage(
                                    model = heroRequest,
                                    contentDescription = activeArticle.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                            }

                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.elevatedCardColors(containerColor = colors.surface),
                                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = activeArticle.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = UbuntuMyanmarFamily,
                                            fontSize = (22f * fontScale).sp,
                                            lineHeight = (33f * fontScale).sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.title
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                append(activeArticle.sourceName)
                                                if (!activeArticle.author.isNullOrBlank()) {
                                                    append(" • ${activeArticle.author}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accent
                                        )
                                        Text(
                                            text = activeArticle.publishedLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.muted
                                        )
                                    }

                                    Text(
                                        text = activeBodyText,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = UbuntuMyanmarFamily,
                                            fontSize = (16f * fontScale).sp,
                                            lineHeight = (29f * fontScale).sp
                                        ),
                                        color = colors.body
                                    )
                                }
                            }
                        }
                    }
                }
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

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
