package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.ReaderProfile

@Composable
fun CategorySlideBarContent(
    profile: ReaderProfile,
    selectedCategory: NewsCategory,
    selectedSourceId: String?,
    sources: List<NewsSource>,
    articleCounts: Map<NewsCategory, Int>,
    onSelectCategory: (NewsCategory) -> Unit,
    onSelectSourceFilter: (String?) -> Unit,
    onToggleSourceEnabled: (String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onOpenAddWebsite: () -> Unit,
    onOpenCreditsPolicy: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier
            .fillMaxHeight()
            .width(304.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // App Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            text = "Burma News",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "မြန်မာသတင်းစုံ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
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
                            contentDescription = "မီနူးပိတ်ရန်"
                        )
                    }
                }
            }

            // Reader Profile Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = profile.displayName.ifBlank { "စာဖတ်သူ" },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.email.ifBlank {
                                    if (profile.isGuest) "ဧည့်သည် စာဖတ်သူ" else "တက်ကြွစာဖတ်သူ"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Text(
                        text = "သတင်းကဏ္ဍများ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                items(NewsCategory.entries) { category ->
                    val isSelected = selectedCategory == category && selectedSourceId == null
                    val count = articleCounts[category] ?: 0
                    NavigationDrawerItem(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        icon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = category.burmeseLabel
                            )
                        },
                        label = {
                            Text(
                                text = category.burmeseLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        badge = {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("drawer_category_${category.name.lowercase()}")
                    )
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "သတင်းဝက်ဘ်ဆိုဒ်များ (${sources.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onOpenAddWebsite,
                            modifier = Modifier.testTag("drawer_add_website_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ထည့်မည်")
                        }
                    }
                }

                items(sources, key = { it.id }) { source ->
                    val isSourceFiltered = selectedSourceId == source.id
                    NavigationDrawerItem(
                        selected = isSourceFiltered,
                        onClick = {
                            onSelectSourceFilter(if (isSourceFiltered) null else source.id)
                        },
                        icon = {
                            IconButton(
                                onClick = { onToggleSourceEnabled(source.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (source.isEnabled) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = if (source.isEnabled) "ပိတ်ရန်" else "ဖွင့်ရန်",
                                    tint = if (source.isEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        },
                        label = {
                            Text(
                                text = source.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (source.isEnabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        },
                        badge = {
                            if (!source.isDefault) {
                                IconButton(
                                    onClick = { onRemoveSource(source.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "${source.name} ဖျက်ရန်",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            NavigationDrawerItem(
                selected = false,
                onClick = onOpenCreditsPolicy,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Policy,
                        contentDescription = "မူဝါဒနှင့် ခရက်ဒစ်များ"
                    )
                },
                label = {
                    Column {
                        Text("မူဝါဒနှင့် ဝက်ဘ်ဆိုဒ် ခရက်ဒစ်")
                        Text(
                            text = "Developer: YODA (603)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                modifier = Modifier.testTag("drawer_credits_policy_button")
            )
        }
    }
}

fun categoryIcon(category: NewsCategory): ImageVector {
    return when (category) {
        NewsCategory.ALL -> Icons.Default.Newspaper
        NewsCategory.BURMA -> Icons.Default.Public
        NewsCategory.WORLD -> Icons.Default.Public
        NewsCategory.SPORTS -> Icons.Default.SportsSoccer
    }
}
