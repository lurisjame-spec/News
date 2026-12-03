package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.BuildConfig
import com.example.R
import com.example.data.DefaultNewsSources
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.ReaderProfile

@Composable
fun CategorySlideBarContent(
    profile: ReaderProfile,
    selectedCategory: NewsCategory,
    selectedSourceId: String?,
    showSavedOnly: Boolean,
    savedCount: Int,
    sources: List<NewsSource>,
    articleCounts: Map<NewsCategory, Int>,
    notificationsEnabled: Boolean,
    dataSaverEnabled: Boolean,
    onSelectCategory: (NewsCategory) -> Unit,
    onSelectSavedOnly: () -> Unit,
    onSelectSourceFilter: (String?) -> Unit,
    onToggleSourceEnabled: (String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenNotificationPrefs: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onOpenCacheManager: () -> Unit,
    onOpenAddWebsite: () -> Unit,
    onOpenCreditsPolicy: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.84f)
            .widthIn(min = 272.dp, max = 320.dp)
            .testTag("category_slide_bar"),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Compact Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.burma_news_app_icon_1796212149329),
                        contentDescription = "Burma News logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Burma News",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "မြန်မာသတင်းစုံ • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName.ifBlank { "စာဖတ်သူ" },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.email.ifBlank {
                                    if (profile.isGuest) "ဧည့်သည်" else "စာဖတ်သူ"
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
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Notifications & Data Saver Controls
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "သတင်းအသိပေးချက်",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenNotificationPrefs,
                            modifier = Modifier.testTag("drawer_notification_prefs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "အသိပေးချက် ရွေးချယ်ရန်",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            modifier = Modifier.testTag("drawer_notifications_switch")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DataSaverOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "ဒေတာချွေတာမုဒ်",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = dataSaverEnabled,
                            onCheckedChange = onToggleDataSaver,
                            modifier = Modifier.testTag("drawer_data_saver_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item {
                    Text(
                        text = "သတင်းကဏ္ဍများ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                val visibleCategories = NewsCategory.entries.filter { category ->
                    category != NewsCategory.SPORTS || (articleCounts[category] ?: 0) > 0
                }
                items(visibleCategories) { category ->
                    val isSelected = !showSavedOnly && selectedCategory == category && selectedSourceId == null
                    val count = articleCounts[category] ?: 0
                    NavigationDrawerItem(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        icon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = category.burmeseLabel,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = category.burmeseLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        badge = {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("drawer_category_${category.name.lowercase()}")
                    )
                }

                item {
                    NavigationDrawerItem(
                        selected = showSavedOnly,
                        onClick = onSelectSavedOnly,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Bookmarks,
                                contentDescription = "သိမ်းဆည်းထားသော သတင်းများ",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "သိမ်းဆည်းထားသော",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        badge = {
                            Text(
                                text = savedCount.toString(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("drawer_saved_articles_button")
                    )
                }

                item {
                    NavigationDrawerItem(
                        selected = false,
                        onClick = onOpenCacheManager,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = "အော့ဖ်လိုင်းနှင့် Cache စီမံရန်",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "အော့ဖ်လိုင်း / Cache စီမံရန်",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("drawer_cache_manager_button")
                    )
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ဝက်ဘ်ဆိုဒ်များ (${sources.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onOpenAddWebsite,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("drawer_add_website_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "ဝက်ဘ်ဆိုဒ်အသစ်ထည့်ရန်",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ထည့်",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                items(sources, key = { it.id }) { source ->
                    val isSourceFiltered = !showSavedOnly && selectedSourceId == source.id
                    NavigationDrawerItem(
                        selected = isSourceFiltered,
                        onClick = {
                            onSelectSourceFilter(if (isSourceFiltered) null else source.id)
                        },
                        icon = {
                            IconButton(
                                onClick = { onToggleSourceEnabled(source.id) },
                                modifier = Modifier.testTag("toggle_source_${source.id}")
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
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = source.name,
                                style = MaterialTheme.typography.labelMedium,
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
                            IconButton(
                                onClick = { onRemoveSource(source.id) },
                                modifier = Modifier.testTag("remove_source_${source.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "${source.name} ဖျက်ရန်",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                if (sources.size < DefaultNewsSources.presets.size) {
                    item {
                        TextButton(
                            onClick = onRestoreDefaults,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_default_sources_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "မူလဆိုဒ်များ ပြန်ထည့်ရန်",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            NavigationDrawerItem(
                selected = false,
                onClick = onOpenCreditsPolicy,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Policy,
                        contentDescription = "မူဝါဒနှင့် ခရက်ဒစ်များ",
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Column {
                        Text(
                            text = "မူဝါဒနှင့် ခရက်ဒစ်များ",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Developer: YoDa (603)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("drawer_credits_policy_button")
            )
        }
    }
}

fun categoryIcon(category: NewsCategory): ImageVector {
    return when (category) {
        NewsCategory.ALL -> Icons.Default.Newspaper
        NewsCategory.BURMA -> Icons.Default.Public
        NewsCategory.POLITICS -> Icons.Default.Gavel
        NewsCategory.ECONOMY -> Icons.Default.AccountBalance
        NewsCategory.BUSINESS -> Icons.Default.BusinessCenter
        NewsCategory.TECHNOLOGY -> Icons.Default.Computer
        NewsCategory.WORLD -> Icons.Default.Language
        NewsCategory.SPORTS -> Icons.Default.SportsSoccer
    }
}
