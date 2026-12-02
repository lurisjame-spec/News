package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FacebookPageSource
import com.example.model.FacebookViewMode
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.TimeFilter
import com.example.ui.theme.AmberSaffronAccent
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.MidnightIndigo
import com.example.ui.theme.VioletGlowAccent

@Composable
fun CategorySlideBarContent(
    activeFacebookPage: FacebookPageSource,
    viewMode: FacebookViewMode,
    timeFilter: TimeFilter,
    facebookPages: List<FacebookPageSource>,
    rssSources: List<NewsSource>,
    autoTranslateBurmese: Boolean,
    onSelectFacebookPage: (FacebookPageSource) -> Unit,
    onRemoveFacebookPage: (String) -> Unit,
    onSelectViewMode: (FacebookViewMode) -> Unit,
    onSelectTimeFilter: (TimeFilter) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onRemoveRssSource: (String) -> Unit,
    onOpenAddPage: () -> Unit,
    onCloseDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(304.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepObsidian.copy(alpha = 0.96f),
                        MidnightIndigo.copy(alpha = 0.94f),
                        DeepObsidian.copy(alpha = 0.97f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(GlassBorderBright, GlassBorderSubtle)
                ),
                shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.burma_news_icon_1796192262519),
                    contentDescription = "Burma News logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, GlassBorderBright, RoundedCornerShape(12.dp))
                )
                Column {
                    Text(
                        text = "Burma News",
                        style = MaterialTheme.typography.titleLarge,
                        color = GlassTextPrimary
                    )
                    Text(
                        text = "Facebook Page Reader",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanGlassAccent
                    )
                }
            }
            if (onCloseDrawer != null) {
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.testTag("close_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close navigation slide bar",
                        tint = GlassTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Auto-Translate Glass Card
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevated = true,
            tintColor = EmeraldBurmaAccent,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Auto translate to Burmese",
                            tint = EmeraldBurmaAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Burmese Auto-Translate",
                                style = MaterialTheme.typography.labelMedium,
                                color = GlassTextPrimary
                            )
                            Text(
                                text = "မြန်မာဘာသာသို့ အလိုအလျောက်ပြန်ရန်",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = autoTranslateBurmese,
                        onCheckedChange = onToggleAutoTranslate,
                        modifier = Modifier.testTag("drawer_translate_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepObsidian,
                            checkedTrackColor = EmeraldBurmaAccent
                        )
                    )
                }
                if (autoTranslateBurmese) {
                    Text(
                        text = "Sample preview mode — enable Firebase AI Logic for live Gemini translation.",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "POST TIME WINDOW",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            items(TimeFilter.entries) { filter ->
                val selected = timeFilter == filter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) AmberSaffronAccent.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) AmberSaffronAccent.copy(alpha = 0.45f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectTimeFilter(filter) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = filter.label,
                        tint = if (selected) AmberSaffronAccent else GlassTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) GlassTextPrimary else GlassTextSecondary
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = GlassBorderSubtle)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FACEBOOK PAGES (${facebookPages.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextMuted
                    )
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        tintColor = CyanGlassAccent,
                        onClick = onOpenAddPage,
                        modifier = Modifier.testTag("drawer_add_website_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Facebook page",
                                tint = CyanGlassAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add Page",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent
                            )
                        }
                    }
                }
            }

            items(facebookPages, key = { it.id }) { fbPage ->
                val isSelected = fbPage.id == activeFacebookPage.id && viewMode == FacebookViewMode.LIVE_PAGE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) VioletGlowAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) VioletGlowAccent.copy(alpha = 0.50f) else GlassBorderSubtle,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            onSelectFacebookPage(fbPage)
                            onSelectViewMode(FacebookViewMode.LIVE_PAGE)
                        }
                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(VioletGlowAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = fbPage.name,
                            tint = VioletGlowAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fbPage.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = fbPage.pageUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = GlassTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (facebookPages.size > 1) {
                        IconButton(
                            onClick = { onRemoveFacebookPage(fbPage.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove ${fbPage.name}",
                                tint = GlassTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (rssSources.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "FACEBOOK RSS FEEDS (${rssSources.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextMuted,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                items(rssSources, key = { it.id }) { rss ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable { onSelectViewMode(FacebookViewMode.POST_CARDS) }
                            .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RssFeed,
                            contentDescription = rss.name,
                            tint = CyanGlassAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = rss.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onRemoveRssSource(rss.id) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove ${rss.name}",
                                tint = GlassTextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun categoryIcon(category: NewsCategory): ImageVector {
    return when (category) {
        NewsCategory.ALL -> Icons.Default.Newspaper
        NewsCategory.BURMA -> Icons.Default.Public
        NewsCategory.WORLD_POLITICS -> Icons.Default.Public
        NewsCategory.TECHNOLOGY -> Icons.Default.Science
        NewsCategory.SPORTS -> Icons.Default.SportsSoccer
    }
}

fun categoryAccentColor(category: NewsCategory): Color {
    return when (category) {
        NewsCategory.ALL -> CyanGlassAccent
        NewsCategory.BURMA -> AmberSaffronAccent
        NewsCategory.WORLD_POLITICS -> VioletGlowAccent
        NewsCategory.TECHNOLOGY -> CyanGlassAccent
        NewsCategory.SPORTS -> EmeraldBurmaAccent
    }
}
