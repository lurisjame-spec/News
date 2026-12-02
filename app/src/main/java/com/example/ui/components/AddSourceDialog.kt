package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.NewsCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSourceDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onAddWebsite: (url: String, name: String, category: NewsCategory) -> Unit
) {
    var websiteUrl by remember { mutableStateOf("") }
    var websiteName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(NewsCategory.BURMA) }

    val selectableCategories = remember {
        NewsCategory.entries.filter { it != NewsCategory.ALL }
    }

    Dialog(onDismissRequest = { if (!isLoading) onDismiss() }) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "သတင်းဝက်ဘ်ဆိုဒ် အသစ်ထည့်ရန်",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "RSS ပါသော ဆိုဒ်များအပြင် RSS မရှိသော သတင်းဝက်ဘ်ဆိုဒ်များ (ဥပမာ - elevenmyanmar.com) ကိုပါ တိုက်ရိုက်ထည့်သွင်းနိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("ဝက်ဘ်ဆိုဒ် သို့မဟုတ် RSS URL") },
                    placeholder = { Text("https://elevenmyanmar.com/") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_source_url_input")
                )

                OutlinedTextField(
                    value = websiteName,
                    onValueChange = { websiteName = it },
                    label = { Text("ဝက်ဘ်ဆိုဒ်အမည် (မထည့်လည်းရသည်)") },
                    placeholder = { Text("ဥပမာ - Eleven Myanmar") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_source_name_input")
                )

                Text(
                    text = "သတင်းကဏ္ဍ ရွေးချယ်ရန်",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectableCategories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { if (!isLoading) selectedCategory = category },
                            label = { Text(category.burmeseLabel) },
                            modifier = Modifier.testTag("add_source_cat_${category.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "အမြန်ထည့်သွင်းရန်",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickSites = listOf(
                        Triple("Eleven Myanmar", "https://elevenmyanmar.com/", NewsCategory.BURMA),
                        Triple("Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml", NewsCategory.WORLD),
                        Triple("The Verge", "https://www.theverge.com/rss/index.xml", NewsCategory.SPORTS)
                    )
                    quickSites.forEach { (qName, qUrl, qCat) ->
                        SuggestionChip(
                            onClick = {
                                if (!isLoading) {
                                    websiteUrl = qUrl
                                    websiteName = qName
                                    selectedCategory = qCat
                                }
                            },
                            label = { Text("+ $qName") }
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.size(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isLoading
                    ) {
                        Text("မလုပ်တော့ပါ")
                    }
                    Button(
                        onClick = { onAddWebsite(websiteUrl, websiteName, selectedCategory) },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_add_source_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("ထည့်သွင်းမည်")
                        }
                    }
                }
            }
        }
    }
}
