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
import androidx.compose.foundation.layout.padding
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
    var customName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(NewsCategory.WORLD_POLITICS) }

    val selectableCategories = remember {
        listOf(
            NewsCategory.BURMA,
            NewsCategory.WORLD_POLITICS,
            NewsCategory.TECHNOLOGY,
            NewsCategory.SPORTS
        )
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
                    text = "Add News Website",
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassTextPrimary
                )
                Text(
                    text = "Paste any website or RSS link (e.g. bbc.com/burmese, burma.irrawaddy.com/category/news, techcrunch.com).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTextSecondary
                )

                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("Website or RSS URL") },
                    placeholder = { Text("https://www.bbc.com/burmese") },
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
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Display Name (optional)") },
                    placeholder = { Text("Auto-detected from site") },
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
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = GlassTextSecondary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableCategories.forEach { category ->
                        val isSelected = selectedCategory == category
                        val accent = categoryAccentColor(category)
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            elevated = isSelected,
                            tintColor = if (isSelected) accent else null,
                            onClick = { if (!isLoading) selectedCategory = category },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) accent else GlassTextSecondary
                            )
                        }
                    }
                }

                // Quick-fill Test Chips
                Text(
                    text = "Quick Test Sites",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "TechCrunch" to ("https://techcrunch.com/feed/" to NewsCategory.TECHNOLOGY),
                        "Al Jazeera" to ("https://www.aljazeera.com/xml/rss/all.xml" to NewsCategory.WORLD_POLITICS),
                        "DVB Burmese" to ("https://burmese.dvb.no/feed" to NewsCategory.BURMA)
                    ).forEach { (label, pair) ->
                        GlassSurface(
                            shape = RoundedCornerShape(50),
                            onClick = {
                                if (!isLoading) {
                                    websiteUrl = pair.first
                                    customName = label
                                    selectedCategory = pair.second
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "+ $label",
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
                        Text("Cancel", color = GlassTextSecondary)
                    }
                    Button(
                        onClick = { onAddWebsite(websiteUrl, customName, selectedCategory) },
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
                            Text("Add to Feed")
                        }
                    }
                }
            }
        }
    }
}
