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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.NewsArticle
import com.example.model.ReaderThemeMode
import com.example.ui.components.GlassBadge
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.AmberSaffronAccent
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.MidnightIndigo
import com.example.ui.theme.VioletGlowAccent

private data class ReaderPalette(
    val backgroundGradient: List<Color>,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassBorder: Color,
    val titleColor: Color,
    val bodyColor: Color,
    val mutedColor: Color,
    val accentColor: Color,
    val buttonContentColor: Color
)

private fun readerPaletteFor(mode: ReaderThemeMode): ReaderPalette {
    return when (mode) {
        ReaderThemeMode.MIDNIGHT_GLASS -> ReaderPalette(
            backgroundGradient = listOf(DeepObsidian, MidnightIndigo, DeepObsidian),
            glowPrimary = CyanGlassAccent.copy(alpha = 0.24f),
            glowSecondary = VioletGlowAccent.copy(alpha = 0.20f),
            glassFillTop = Color.White.copy(alpha = 0.16f),
            glassFillBottom = Color.White.copy(alpha = 0.07f),
            glassBorder = Color.White.copy(alpha = 0.28f),
            titleColor = GlassTextPrimary,
            bodyColor = GlassTextSecondary,
            mutedColor = GlassTextMuted,
            accentColor = CyanGlassAccent,
            buttonContentColor = DeepObsidian
        )

        ReaderThemeMode.DEEP_OCEAN -> ReaderPalette(
            backgroundGradient = listOf(Color(0xFF031521), Color(0xFF08283D), Color(0xFF031521)),
            glowPrimary = Color(0xFF2DD4BF).copy(alpha = 0.24f),
            glowSecondary = CyanGlassAccent.copy(alpha = 0.20f),
            glassFillTop = Color(0xFF7DD3FC).copy(alpha = 0.15f),
            glassFillBottom = Color(0xFF0EA5E9).copy(alpha = 0.06f),
            glassBorder = Color(0xFF7DD3FC).copy(alpha = 0.30f),
            titleColor = Color(0xFFF0FDFA),
            bodyColor = Color(0xFFCCFBF1),
            mutedColor = Color(0xFF99F6E4),
            accentColor = Color(0xFF2DD4BF),
            buttonContentColor = Color(0xFF031521)
        )

        ReaderThemeMode.WARM_SEPIA -> ReaderPalette(
            backgroundGradient = listOf(Color(0xFF1F160E), Color(0xFF2E2014), Color(0xFF1A120B)),
            glowPrimary = AmberSaffronAccent.copy(alpha = 0.22f),
            glowSecondary = Color(0xFFD97706).copy(alpha = 0.16f),
            glassFillTop = Color(0xFFFDE68A).copy(alpha = 0.13f),
            glassFillBottom = Color(0xFFF59E0B).copy(alpha = 0.06f),
            glassBorder = Color(0xFFFCD34D).copy(alpha = 0.28f),
            titleColor = Color(0xFFFFFBEB),
            bodyColor = Color(0xFFF5E6CC),
            mutedColor = Color(0xFFD6BE9A),
            accentColor = AmberSaffronAccent,
            buttonContentColor = Color(0xFF1F160E)
        )

        ReaderThemeMode.FROST_LIGHT -> ReaderPalette(
            backgroundGradient = listOf(Color(0xFFE2EEF9), Color(0xFFF4F8FD), Color(0xFFE6EFFA)),
            glowPrimary = Color(0xFF38BDF8).copy(alpha = 0.22f),
            glowSecondary = Color(0xFF818CF8).copy(alpha = 0.18f),
            glassFillTop = Color.White.copy(alpha = 0.78f),
            glassFillBottom = Color.White.copy(alpha = 0.56f),
            glassBorder = Color.White.copy(alpha = 0.92f),
            titleColor = Color(0xFF0F172A),
            bodyColor = Color(0xFF1E293B),
            mutedColor = Color(0xFF475569),
            accentColor = Color(0xFF0284C7),
            buttonContentColor = Color.White
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArticleReaderScreen(
    article: NewsArticle,
    isLoadingFullBody: Boolean,
    autoTranslateEnabled: Boolean,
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

    // True Full-Screen System Bar Control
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

    val palette = readerPaletteFor(readerThemeMode)
    val hasTranslation = !article.isBurmeseNative && !article.translatedTitle.isNullOrBlank()
    var showBurmeseView by remember(article.id, autoTranslateEnabled, hasTranslation) {
        mutableStateOf(autoTranslateEnabled && hasTranslation)
    }

    val activeTitle = if (showBurmeseView && hasTranslation) {
        article.translatedTitle.orEmpty()
    } else {
        article.originalTitle
    }
    val activeBody = if (showBurmeseView && hasTranslation) {
        article.translatedContent
            ?: article.translatedSummary
            ?: article.originalContent.ifBlank { article.originalSummary }
    } else {
        article.originalContent.ifBlank { article.originalSummary }
    }

    val containerInsetsModifier = if (isFullscreen) {
        Modifier.displayCutoutPadding()
    } else {
        Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(palette.backgroundGradient))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.14f),
                        radius = size.maxDimension * 0.45f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.78f),
                        radius = size.maxDimension * 0.42f
                    )
                )
            }
            .then(containerInsetsModifier)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Glass Reader Toolbar (hidden in Fullscreen mode)
            AnimatedVisibility(visible = !isFullscreen) {
                ReaderGlassBox(
                    palette = palette,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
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
                            if (showBackButton) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("reader_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "သတင်းစာရင်းသို့ ပြန်သွားရန်",
                                        tint = palette.titleColor
                                    )
                                }
                            }
                            Column(modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = article.sourceName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.titleColor
                                )
                                Text(
                                    text = "${article.category.burmeseLabel} • ${article.publishedLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedColor
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.testTag("reader_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "မျက်နှာပြင်အပြည့် ဖတ်ရန် (Fullscreen)",
                                    tint = palette.accentColor
                                )
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, activeTitle)
                                        putExtra(Intent.EXTRA_TEXT, "$activeTitle\n\n$activeBody\n\n${article.articleUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "သတင်းမျှဝေရန်"))
                                },
                                modifier = Modifier.testTag("reader_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "မျှဝေရန်",
                                    tint = palette.titleColor
                                )
                            }
                        }
                    }
                }
            }

            if (isLoadingFullBody) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    color = palette.accentColor,
                    trackColor = palette.glassBorder.copy(alpha = 0.3f)
                )
            }

            // Main Scrollable Full-Article Glass Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (isFullscreen) 18.dp else 8.dp,
                        bottom = if (isFullscreen) 96.dp else 24.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 780.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Reader Theme & Font Controls Card (visible when not fullscreen)
                    if (!isFullscreen) {
                        ReaderGlassBox(
                            palette = palette,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = null,
                                            tint = palette.accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "စာဖတ်မုဒ် ဖန်သားအရောင် & စာလုံးအရွယ်",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.titleColor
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
                                                tint = palette.titleColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "${(fontScale * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentColor
                                        )
                                        IconButton(
                                            onClick = { onAdjustFontScale(0.1f) },
                                            modifier = Modifier.testTag("reader_font_increase")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TextIncrease,
                                                contentDescription = "စာလုံးကြီးရန်",
                                                tint = palette.titleColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReaderThemeMode.entries.forEach { mode ->
                                        val selected = readerThemeMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) {
                                                palette.accentColor.copy(alpha = 0.22f)
                                            } else {
                                                Color.Transparent
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.accentColor else palette.glassBorder
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onSelectTheme(mode) }
                                                .testTag("reader_theme_${mode.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = mode.burmeseName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) palette.accentColor else palette.bodyColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cover Image
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        if (!article.imageUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = article.imageUrl,
                                contentDescription = activeTitle,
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
                                        listOf(Color.Transparent, DeepObsidian.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassBadge(
                                text = article.category.burmeseLabel,
                                accentColor = categoryAccentColor(article.category)
                            )
                            if (article.isBurmeseNative) {
                                GlassBadge(text = "မြန်မာမူရင်း", accentColor = EmeraldBurmaAccent)
                            } else if (hasTranslation) {
                                GlassBadge(text = "မြန်မာဘာသာပြန်", accentColor = EmeraldBurmaAccent)
                            }
                        }
                    }

                    // Language Switcher Card (when translated)
                    if (hasTranslation && !isFullscreen) {
                        ReaderGlassBox(
                            palette = palette,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Translate,
                                            contentDescription = null,
                                            tint = EmeraldBurmaAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "ဖတ်ရှုမည့်ဘာသာစကား",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.titleColor
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (showBurmeseView) EmeraldBurmaAccent.copy(alpha = 0.22f) else Color.Transparent,
                                            border = BorderStroke(
                                                1.dp,
                                                if (showBurmeseView) EmeraldBurmaAccent else palette.glassBorder
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { showBurmeseView = true }
                                                .testTag("reader_lang_burmese")
                                        ) {
                                            Text(
                                                text = "မြန်မာ (MY)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (showBurmeseView) EmeraldBurmaAccent else palette.bodyColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (!showBurmeseView) palette.accentColor.copy(alpha = 0.22f) else Color.Transparent,
                                            border = BorderStroke(
                                                1.dp,
                                                if (!showBurmeseView) palette.accentColor else palette.glassBorder
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { showBurmeseView = false }
                                                .testTag("reader_lang_original")
                                        ) {
                                            Text(
                                                text = "မူရင်း (Original)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (!showBurmeseView) palette.accentColor else palette.bodyColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (showBurmeseView && !article.translationEngineLabel.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = EmeraldBurmaAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = article.translationEngineLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Complete Uncropped Glass Article Body Card
                    ReaderGlassBox(
                        palette = palette,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = activeTitle,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = (23f * fontScale).sp,
                                    lineHeight = (33f * fontScale).sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.titleColor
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
                                    color = palette.accentColor
                                )
                                Text(
                                    text = article.publishedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedColor
                                )
                            }

                            // Complete uncropped article paragraphs
                            Text(
                                text = activeBody,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (16f * fontScale).sp,
                                    lineHeight = (28f * fontScale).sp
                                ),
                                color = palette.bodyColor
                            )
                        }
                    }

                    // Original Source Button & Developer Credit Card
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.articleUrl)))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentColor,
                            contentColor = palette.buttonContentColor
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_original_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "${article.sourceName} မူရင်းဝက်ဘ်ဆိုဒ်တွင် ဖတ်ရန်",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    ReaderGlassBox(
                        palette = palette,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCreditsPolicy)
                            .testTag("reader_credits_policy_card"),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Credit: ${article.sourceName} (${article.sourceWebsiteUrl})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.titleColor
                                )
                                Text(
                                    text = "Developer: YODA (603) • မူဝါဒနှင့် ခရက်ဒစ်များ ကြည့်ရန်",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentColor
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Policy,
                                contentDescription = "မူဝါဒနှင့် ခရက်ဒစ်",
                                tint = palette.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Floating Frosted-Glass Dock in Fullscreen Reader Mode
        AnimatedVisibility(
            visible = isFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            ReaderGlassBox(
                palette = palette,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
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
                            tint = palette.titleColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = { onAdjustFontScale(0.1f) },
                        modifier = Modifier.testTag("fullscreen_font_increase")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextIncrease,
                            contentDescription = "စာလုံးကြီးရန်",
                            tint = palette.titleColor,
                            modifier = Modifier.size(19.dp)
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
                            contentDescription = "အပြင်အဆင်ပြောင်းရန်",
                            tint = palette.accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (hasTranslation) {
                        IconButton(
                            onClick = { showBurmeseView = !showBurmeseView },
                            modifier = Modifier.testTag("fullscreen_toggle_lang")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "ဘာသာစကားပြောင်းရန်",
                                tint = EmeraldBurmaAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleFullscreen)
                            .testTag("reader_exit_fullscreen_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FullscreenExit,
                                contentDescription = "ပုံမှန်မြင်ကွင်း",
                                tint = palette.buttonContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ပုံမှန်",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.buttonContentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderGlassBox(
    palette: ReaderPalette,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.glassFillTop, palette.glassFillBottom)
                )
            )
            .border(1.dp, palette.glassBorder, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
