package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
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
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.model.NewsArticle
import com.example.model.ReaderThemeMode
import com.example.ui.theme.BurmaTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.UbuntuDarkBackground
import com.example.ui.theme.UbuntuDarkSurface
import com.example.ui.theme.UbuntuDarkText
import com.example.ui.theme.UbuntuDarkTextSecondary
import com.example.ui.theme.UbuntuMyanmarFamily
import com.example.ui.theme.UbuntuOrangeDark
import com.example.ui.theme.WarmPaperAccent
import com.example.ui.theme.WarmPaperBackground
import com.example.ui.theme.WarmPaperInk
import com.example.ui.theme.WarmPaperSecondary
import com.example.ui.theme.WarmPaperSurface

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
        ReaderThemeMode.LIGHT_PAPER -> MaterialReaderColors(
            background = PaperBackground,
            surface = PaperSurface,
            title = InkPrimary,
            body = InkPrimary,
            muted = InkSecondary,
            accent = BurmaTeal
        )
        ReaderThemeMode.WARM_SEPIA -> MaterialReaderColors(
            background = WarmPaperBackground,
            surface = WarmPaperSurface,
            title = WarmPaperInk,
            body = WarmPaperInk,
            muted = WarmPaperSecondary,
            accent = WarmPaperAccent
        )
        ReaderThemeMode.UBUNTU_DARK -> MaterialReaderColors(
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
    isLoadingFullBody: Boolean,
    readerThemeMode: ReaderThemeMode,
    fontScale: Float,
    isFullscreen: Boolean,
    showBackButton: Boolean,
    onSelectTheme: (ReaderThemeMode) -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onOpenCreditsPolicy: () -> Unit,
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
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (isFullscreen) 18.dp else 12.dp,
                            bottom = if (isFullscreen) 96.dp else 28.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Reader Theme & Font Controls (Material 3 chips)
                        if (!isFullscreen) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "စာဖတ်မုဒ် အရောင်နှင့် စာလုံးအရွယ်",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.muted
                                        )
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

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ReaderThemeMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = readerThemeMode == mode,
                                                onClick = { onSelectTheme(mode) },
                                                label = {
                                                    Text(
                                                        text = when (mode) {
                                                            ReaderThemeMode.LIGHT_PAPER -> "အလင်း"
                                                            ReaderThemeMode.WARM_SEPIA -> "စာရွက်"
                                                            ReaderThemeMode.UBUNTU_DARK -> "ညမုဒ်"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                modifier = Modifier.testTag("reader_theme_${mode.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Cover Image (if provided)
                        if (!article.imageUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = article.imageUrl,
                                contentDescription = article.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        }

                        // Complete Full Website Article Card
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
                                    text = article.title,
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
                                            append(article.sourceName)
                                            if (!article.author.isNullOrBlank()) {
                                                append(" • ${article.author}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                    Text(
                                        text = article.publishedLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted
                                    )
                                }

                                // Full uncropped article text
                                Text(
                                    text = fullBodyText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = UbuntuMyanmarFamily,
                                        fontSize = (16f * fontScale).sp,
                                        lineHeight = (29f * fontScale).sp
                                    ),
                                    color = colors.body
                                )
                            }
                        }

                        // Original Webpage Link
                        FilledTonalButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.articleUrl)))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_original_browser_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("${article.sourceName} မူရင်းစာမျက်နှာတွင် ကြည့်ရန်")
                        }

                        // Developer YODA (603) + Website Credit Footer
                        OutlinedCard(
                            onClick = onOpenCreditsPolicy,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reader_credits_policy_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Credit: ${article.sourceName} (${article.sourceWebsiteUrl})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Developer: YODA (603) • မူဝါဒနှင့် ခရက်ဒစ်များ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Policy,
                                    contentDescription = "မူဝါဒနှင့် ခရက်ဒစ်",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen Floating Material Dock
        AnimatedVisibility(
            visible = isFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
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
                        onClick = {
                            val entries = ReaderThemeMode.entries
                            val next = entries[(entries.indexOf(readerThemeMode) + 1) % entries.size]
                            onSelectTheme(next)
                        },
                        modifier = Modifier.testTag("fullscreen_theme_cycle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "အရောင်ပြောင်းရန်",
                            tint = colors.accent
                        )
                    }
                    FilledTonalButton(
                        onClick = onToggleFullscreen,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("reader_exit_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "ပုံမှန်မြင်ကွင်း",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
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
