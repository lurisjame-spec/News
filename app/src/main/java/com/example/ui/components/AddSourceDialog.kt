package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.RoseAlertAccent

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
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "သတင်းဝက်ဘ်ဆိုဒ် အသစ်ထည့်ရန်",
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassTextPrimary
                )
                Text(
                    text = "မည်သည့်သတင်းဝက်ဘ်ဆိုဒ် သို့မဟုတ် RSS လင့်ခ်မဆို ထည့်သွင်းပြီး မြန်မာဘာသာသို့ အလိုအလျောက် ပြန်ဆိုဖတ်ရှုနိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTextSecondary
                )

                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("ဝက်ဘ်ဆိုဒ် သို့မဟုတ် RSS URL") },
                    placeholder = { Text("https://www.aljazeera.com") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanGlassAccent,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = GlassTextPrimary,
                        unfocusedTextColor = GlassTextPrimary,
                        focusedLabelColor = CyanGlassAccent,
                        unfocusedLabelColor = GlassTextMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_source_url_input")
                )

                OutlinedTextField(
                    value = websiteName,
                    onValueChange = { websiteName = it },
                    label = { Text("ဝက်ဘ်ဆိုဒ်အမည် (မထည့်လည်းရသည်)") },
                    placeholder = { Text("ဥပမာ - Al Jazeera English") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanGlassAccent,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = GlassTextPrimary,
                        unfocusedTextColor = GlassTextPrimary,
                        focusedLabelColor = CyanGlassAccent,
                        unfocusedLabelColor = GlassTextMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_source_name_input")
                )

                Text(
                    text = "သတင်းကဏ္ဍ ရွေးချယ်ရန်",
                    style = MaterialTheme.typography.labelMedium,
                    color = GlassTextSecondary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableCategories.forEach { category ->
                        val selected = selectedCategory == category
                        val accent = categoryAccentColor(category)
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            elevated = selected,
                            tintColor = if (selected) accent else null,
                            onClick = { if (!isLoading) selectedCategory = category },
                            modifier = Modifier.testTag("add_source_cat_${category.name.lowercase()}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = category.burmeseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) GlassTextPrimary else GlassTextSecondary
                            )
                        }
                    }
                }

                // Quick add suggestions
                Text(
                    text = "အမြန်ရွေးချယ်ရန် (Quick Add)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickSites = listOf(
                        Triple("DVB Burmese", "https://burmese.dvb.no/feed", NewsCategory.BURMA),
                        Triple("Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml", NewsCategory.WORLD_POLITICS),
                        Triple("TechCrunch", "https://techcrunch.com/feed/", NewsCategory.TECHNOLOGY)
                    )
                    quickSites.forEach { (qName, qUrl, qCat) ->
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            onClick = {
                                if (!isLoading) {
                                    websiteUrl = qUrl
                                    websiteName = qName
                                    selectedCategory = qCat
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "+ $qName",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoseAlertAccent
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isLoading
                    ) {
                        Text("မလုပ်တော့ပါ", color = GlassTextSecondary)
                    }
                    Button(
                        onClick = { onAddWebsite(websiteUrl, websiteName, selectedCategory) },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanGlassAccent,
                            contentColor = DeepObsidian
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("confirm_add_source_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = DeepObsidian,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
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
