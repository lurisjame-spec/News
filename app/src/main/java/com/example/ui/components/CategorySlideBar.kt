package com.example.ui.components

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Translate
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
import com.example.model.ReaderProfile
import com.example.model.ReaderThemeMode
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
import com.example.ui.theme.RoseAlertAccent
import com.example.ui.theme.VioletGlowAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySlideBarContent(
    profile: ReaderProfile,
    selectedCategory: NewsCategory,
    selectedSourceId: String?,
    sources: List<NewsSource>,
    articleCounts: Map<NewsCategory, Int>,
    autoTranslateBurmese: Boolean,
    readerThemeMode: ReaderThemeMode,
    onSelectCategory: (NewsCategory) -> Unit,
    onSelectSourceFilter: (String?) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onSelectReaderTheme: (ReaderThemeMode) -> Unit,
    onToggleSourceEnabled: (String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onOpenAddWebsite: () -> Unit,
    onOpenCreditsPolicy: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(308.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepObsidian.copy(alpha = 0.96f),
                        MidnightIndigo.copy(alpha = 0.94f),
                        DeepObsidian.copy(alpha = 0.98f)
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
        // Brand Header + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.burma_news_icon_1796192262519),
                    contentDescription = "Burma News logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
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
                        text = "မြန်မာသတင်းနှင့် ဘာသာပြန်အက်ပ်",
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
                        contentDescription = "ဘေးဘားပိတ်ရန်",
                        tint = GlassTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Reader Profile Glass Card
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            tintColor = CyanGlassAccent,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CyanGlassAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = CyanGlassAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = profile.displayName.ifBlank { "စာဖတ်သူ" },
                            style = MaterialTheme.typography.labelMedium,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile.email.ifBlank {
                                if (profile.isGuest) "ဧည့်သည် စာဖတ်သူ" else "တက်ကြွစာဖတ်သူ"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = GlassTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("drawer_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "အကောင့်ထွက်မည်",
                        tint = RoseAlertAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Auto-Translate Glass Card
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevated = true,
            tintColor = EmeraldBurmaAccent,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            contentDescription = "မြန်မာဘာသာသို့ အလိုအလျောက်ပြန်ရန်",
                            tint = EmeraldBurmaAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "မြန်မာဘာသာပြန်အင်ဂျင်",
                                style = MaterialTheme.typography.labelMedium,
                                color = GlassTextPrimary
                            )
                            Text(
                                text = "ဝက်ဘ်ဆိုဒ်အားလုံး အလိုအလျောက်ပြန်မည်",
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
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Categories Section
            item {
                Text(
                    text = "သတင်းကဏ္ဍများ (CATEGORIES)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            items(NewsCategory.entries) { category ->
                val isSelected = selectedCategory == category && selectedSourceId == null
                val accent = categoryAccentColor(category)
                val count = articleCounts[category] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (isSelected) accent.copy(alpha = 0.48f) else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectCategory(category) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("drawer_category_${category.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = category.burmeseLabel,
                            tint = if (isSelected) accent else GlassTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = category.burmeseLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) GlassTextPrimary else GlassTextSecondary
                            )
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextMuted
                            )
                        }
                    }
                    GlassBadge(
                        text = count.toString(),
                        accentColor = if (isSelected) accent else GlassTextMuted
                    )
                }
            }

            // Reader Glass Themes Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = GlassBorderSubtle)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = VioletGlowAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "ဖန်သားအပြင်အဆင် (READER THEME)",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextMuted
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReaderThemeMode.entries.forEach { mode ->
                        val active = readerThemeMode == mode
                        GlassSurface(
                            shape = RoundedCornerShape(12.dp),
                            elevated = active,
                            tintColor = if (active) VioletGlowAccent else null,
                            onClick = { onSelectReaderTheme(mode) },
                            modifier = Modifier.testTag("drawer_theme_${mode.name.lowercase()}"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = mode.burmeseName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) GlassTextPrimary else GlassTextSecondary
                            )
                        }
                    }
                }
            }

            // Websites Header + Add Button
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
                        text = "သတင်းဝက်ဘ်ဆိုဒ်များ (${sources.size})",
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
                                contentDescription = "ဝက်ဘ်ဆိုဒ်အသစ်ထည့်ရန်",
                                tint = CyanGlassAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ထည့်မည်",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent
                            )
                        }
                    }
                }
            }

            // Website Sources List
            items(sources, key = { it.id }) { source ->
                val isSourceFiltered = selectedSourceId == source.id
                val accent = categoryAccentColor(source.category)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSourceFiltered) accent.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.04f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSourceFiltered) accent.copy(alpha = 0.5f) else GlassBorderSubtle,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            onSelectSourceFilter(if (isSourceFiltered) null else source.id)
                        }
                        .padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onToggleSourceEnabled(source.id) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (source.isEnabled) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.RadioButtonUnchecked
                            },
                            contentDescription = if (source.isEnabled) "ပိတ်ထားရန်" else "ဖွင့်ထားရန်",
                            tint = if (source.isEnabled) EmeraldBurmaAccent else GlassTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = source.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSourceFiltered) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (source.isEnabled) GlassTextPrimary else GlassTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = source.category.burmeseLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.copy(alpha = if (source.isEnabled) 0.9f else 0.5f),
                            maxLines = 1
                        )
                    }
                    if (!source.isDefault) {
                        IconButton(
                            onClick = { onRemoveSource(source.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "${source.name} ဖျက်ရန်",
                                tint = GlassTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Developer YODA (603) + Credits & Policy Button
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_credits_policy_button"),
            shape = RoundedCornerShape(16.dp),
            tintColor = AmberSaffronAccent,
            onClick = onOpenCreditsPolicy,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Policy,
                    contentDescription = "မူဝါဒနှင့် ခရက်ဒစ်များ",
                    tint = AmberSaffronAccent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "မူဝါဒနှင့် ဝက်ဘ်ဆိုဒ် ခရက်ဒစ်",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassTextPrimary
                    )
                    Text(
                        text = "Developer: YODA (603)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSaffronAccent
                    )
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
