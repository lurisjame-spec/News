package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "သတင်းဝက်ဘ်ဆိုဒ် အသစ်ထည့်ရန်",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "RSS ပါသော ဆိုဒ်များအပြင် RSS မရှိသော သတင်းဝက်ဘ်ဆိုဒ်များ (ဥပမာ - elevenmyanmar.com) ကိုပါ တိုက်ရိုက်ထည့်သွင်းနိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("ဝက်ဘ်ဆိုဒ် သို့မဟုတ် RSS URL") },
                    placeholder = { Text("https://elevenmyanmar.com/") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(6.dp),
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
                    shape = RoundedCornerShape(6.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    selectableCategories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { if (!isLoading) selectedCategory = category },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(category.burmeseLabel, style = MaterialTheme.typography.labelSmall) },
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val quickSites = listOf(
                        Triple("Eleven Myanmar", "https://elevenmyanmar.com/", NewsCategory.BURMA),
                        Triple("BNI မြန်မာ", "https://www.bnionline.net/mm", NewsCategory.BURMA),
                        Triple("Narinjara မြန်မာ", "https://burmese.narinjara.com", NewsCategory.BURMA)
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
                            shape = RoundedCornerShape(4.dp),
                            label = { Text("+ $qName", style = MaterialTheme.typography.labelSmall) }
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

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
                    Spacer(modifier = Modifier.size(6.dp))
                    Button(
                        onClick = { onAddWebsite(websiteUrl, websiteName, selectedCategory) },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(6.dp),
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
