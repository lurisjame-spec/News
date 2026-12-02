package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.RoseAlertAccent

@Composable
fun AddSourceDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onAddFacebookPage: (url: String, name: String) -> Unit
) {
    var pageUrl by remember { mutableStateOf("") }
    var pageName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isLoading) onDismiss() }) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Add Facebook Page",
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassTextPrimary
                )
                Text(
                    text = "Paste any Facebook page link (e.g. https://www.facebook.com/share/1AJr3PqEPw/) or a Facebook RSS feed URL from RSS.app / RSSHub.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTextSecondary
                )

                OutlinedTextField(
                    value = pageUrl,
                    onValueChange = { pageUrl = it },
                    label = { Text("Facebook Page or RSS URL") },
                    placeholder = { Text("https://www.facebook.com/...") },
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
                    value = pageName,
                    onValueChange = { pageName = it },
                    label = { Text("Page Name (optional)") },
                    placeholder = { Text("e.g. News Page #2") },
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
                        onClick = { onAddFacebookPage(pageUrl, pageName) },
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
                            Text("Add Page")
                        }
                    }
                }
            }
        }
    }
}
