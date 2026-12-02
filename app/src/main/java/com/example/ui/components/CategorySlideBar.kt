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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Language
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
import com.example.model.NewsCategory
import com.example.model.NewsSource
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
    selectedCategory: NewsCategory,
    selectedSourceId: String?,
    sources: List<NewsSource>,
    articleCountsByCategory: Map<NewsCategory, Int>,
    autoTranslateBurmese: Boolean,
    onSelectCategory: (NewsCategory) -> Unit,
    onSelectSource: (String?) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onToggleSourceEnabled: (String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onOpenAddWebsite: () -> Unit,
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
                        text = "Glass Reader • MY Auto-Translate",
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

        Spacer(modifier = Modifier.height(16.dp))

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

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text(
                    text = "CATEGORIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            items(NewsCategory.entries) { category ->
                val isSelected = selectedSourceId == null && selectedCategory == category
                val accent = categoryAccentColor(category)
                val count = articleCountsByCategory[category] ?: 0
                CategoryDrawerRow(
                    category = category,
                    icon = categoryIcon(category),
                    accentColor = accent,
                    count = count,
                    selected = isSelected,
                    onClick = { onSelectCategory(category) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = GlassBorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WEBSITES (${sources.count { it.isEnabled }})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextMuted
                    )
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        tintColor = CyanGlassAccent,
                        onClick = onOpenAddWebsite,
                        modifier = Modifier.testTag("drawer_add_website_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add website",
                                tint = CyanGlassAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add Site",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(sources, key = { it.id }) { source ->
                val isSelected = selectedSourceId == source.id
                SourceDrawerRow(
                    source = source,
                    selected = isSelected,
                    onSelect = { onSelectSource(if (isSelected) null else source.id) },
                    onToggleEnabled = { onToggleSourceEnabled(source.id) },
                    onRemove = { onRemoveSource(source.id) }
                )
            }
        }
    }
}

@Composable
private fun CategoryDrawerRow(
    category: NewsCategory,
    icon: ImageVector,
    accentColor: Color,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent
    val borderColor = if (selected) accentColor.copy(alpha = 0.50f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("drawer_category_${category.name.lowercase()}")
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (selected) 0.25f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = category.displayName,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) GlassTextPrimary else GlassTextSecondary
                )
                Text(
                    text = category.burmeseLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accentColor else GlassTextMuted
                )
            }
        }
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor else GlassTextMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun SourceDrawerRow(
    source: NewsSource,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggleEnabled: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) CyanGlassAccent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
            .border(
                width = 1.dp,
                color = if (selected) CyanGlassAccent.copy(alpha = 0.4f) else GlassBorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect)
            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Language,
            contentDescription = source.name,
            tint = if (source.isEnabled) CyanGlassAccent else GlassTextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = source.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (source.isEnabled) GlassTextPrimary else GlassTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = source.category.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = GlassTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = source.isEnabled,
            onCheckedChange = { onToggleEnabled() },
            modifier = Modifier.padding(end = 2.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepObsidian,
                checkedTrackColor = CyanGlassAccent
            )
        )
        if (!source.isDefault) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove ${source.name}",
                    tint = GlassTextMuted,
                    modifier = Modifier.size(16.dp)
                )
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
