package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.NewsArticle
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassSurface
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary

@Composable
fun ArticleReaderScreen(
    article: NewsArticle,
    isLoadingFullBody: Boolean,
    autoTranslateEnabled: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val hasTranslation = !article.isBurmeseNative && article.translatedTitle != null
    var showBurmeseView by remember(article.id, autoTranslateEnabled) {
        mutableStateOf(autoTranslateEnabled && hasTranslation)
    }

    val activeTitle = if (showBurmeseView && hasTranslation) {
        article.translatedTitle.orEmpty()
    } else {
        article.originalTitle
    }
    val activeBody = if (showBurmeseView && hasTranslation) {
        article.translatedContent ?: article.translatedSummary.orEmpty()
    } else {
        article.originalContent.ifBlank { article.originalSummary }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Glass Top Navigation Bar
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(20.dp),
            elevated = true,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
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
                                contentDescription = "Back to news feed",
                                tint = GlassTextPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = article.sourceName,
                            style = MaterialTheme.typography.titleMedium,
                            color = GlassTextPrimary
                        )
                        Text(
                            text = "${article.category.displayName} • ${article.publishedLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GlassTextMuted
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, activeTitle)
                            putExtra(Intent.EXTRA_TEXT, "$activeTitle\n\n${article.articleUrl}")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share article"))
                    },
                    modifier = Modifier.testTag("reader_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share article",
                        tint = GlassTextPrimary
                    )
                }
            }
        }

        if (isLoadingFullBody) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                color = CyanGlassAccent,
                trackColor = GlassBorderSubtle
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        text = article.category.displayName,
                        accentColor = categoryAccentColor(article.category)
                    )
                    if (article.isBurmeseNative) {
                        GlassBadge(text = "Native Burmese", accentColor = EmeraldBurmaAccent)
                    } else if (hasTranslation) {
                        GlassBadge(text = "Burmese Auto-Translate", accentColor = EmeraldBurmaAccent)
                    }
                }
            }

            // Language Switcher for International Articles
            if (hasTranslation) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    tintColor = EmeraldBurmaAccent,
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = EmeraldBurmaAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Reading Language",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GlassTextPrimary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassSurface(
                                    shape = RoundedCornerShape(50),
                                    elevated = showBurmeseView,
                                    tintColor = if (showBurmeseView) EmeraldBurmaAccent else null,
                                    onClick = { showBurmeseView = true },
                                    modifier = Modifier.testTag("reader_lang_burmese"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "မြန်မာ (MY)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (showBurmeseView) EmeraldBurmaAccent else GlassTextSecondary
                                    )
                                }
                                GlassSurface(
                                    shape = RoundedCornerShape(50),
                                    elevated = !showBurmeseView,
                                    tintColor = if (!showBurmeseView) CyanGlassAccent else null,
                                    onClick = { showBurmeseView = false },
                                    modifier = Modifier.testTag("reader_lang_original"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Original",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!showBurmeseView) CyanGlassAccent else GlassTextSecondary
                                    )
                                }
                            }
                        }

                        if (showBurmeseView && article.translationNotice != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = EmeraldBurmaAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = article.translationNotice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GlassTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Glass Article Body Container
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = GlassTextPrimary
                    )

                    if (!article.author.isNullOrBlank()) {
                        Text(
                            text = "By ${article.author}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanGlassAccent
                        )
                    }

                    Text(
                        text = activeBody,
                        style = MaterialTheme.typography.bodyLarge,
                        color = GlassTextSecondary
                    )
                }
            }

            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.articleUrl))
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanGlassAccent,
                    contentColor = DeepObsidian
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
                    text = "Read Full Story on ${article.sourceName}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
