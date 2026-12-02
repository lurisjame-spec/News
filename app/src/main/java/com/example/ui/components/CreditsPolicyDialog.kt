package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.NewsSource
import com.example.ui.theme.AmberSaffronAccent
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.VioletGlowAccent

@Composable
fun CreditsPolicyDialog(
    sources: List<NewsSource>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(26.dp),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "မူဝါဒနှင့် ခရက်ဒစ်များ (Credits & Policy)",
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassTextPrimary
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Developer Credit Card
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = AmberSaffronAccent,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "Developer",
                                tint = AmberSaffronAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "Developer: YODA (603)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberSaffronAccent
                                )
                                Text(
                                    text = "Burma News Glass Reader • ဖန်တီးသူ YODA (603)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GlassTextSecondary
                                )
                            }
                        }
                    }

                    // All Website Credits
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = CyanGlassAccent,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = CyanGlassAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "သတင်းမီဒီယာ ဝက်ဘ်ဆိုဒ် ခရက်ဒစ်များ (Website Credits)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GlassTextPrimary
                                )
                            }

                            Text(
                                text = "သတင်းဆောင်းပါးများ၊ ခေါင်းစဉ်များနှင့် ဓာတ်ပုံများအားလုံး၏ မူပိုင်ခွင့်သည် သက်ဆိုင်ရာ သတင်းဌာနအသီးသီးနှင့်သာ သက်ဆိုင်ပါသည်။",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextSecondary
                            )

                            sources.forEach { source ->
                                GlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(source.websiteUrl))
                                            )
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = source.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = GlassTextPrimary
                                            )
                                            Text(
                                                text = source.websiteUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanGlassAccent
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Visit ${source.name}",
                                            tint = GlassTextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // App Policy & Privacy
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = VioletGlowAccent,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Policy,
                                    contentDescription = null,
                                    tint = EmeraldBurmaAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "အက်ပ်မူဝါဒနှင့် ကိုယ်ရေးလုံခြုံမှု (Policy)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GlassTextPrimary
                                )
                            }
                            Text(
                                text = "၁။ မူပိုင်ခွင့်မူဝါဒ - ဆောင်းပါးအပြည့်အစုံတိုင်းတွင် မူရင်းဝက်ဘ်ဆိုဒ်အမည်နှင့် လင့်ခ်ကို အမြဲဖော်ပြပေးထားပြီး မူရင်းစာမျက်နှာသို့ တိုက်ရိုက်သွားရောက်ဖတ်ရှုနိုင်ပါသည်။",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextSecondary
                            )
                            Text(
                                text = "၂။ ဘာသာပြန်စနစ်မူဝါဒ - နိုင်ငံတကာသတင်းများကို အက်ပ်တွင်း မြန်မာဘာသာပြန်အင်ဂျင်ဖြင့် အလိုအလျောက် ဘာသာပြန်ဆိုပေးပါသည်။",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextSecondary
                            )
                            Text(
                                text = "၃။ ကိုယ်ရေးအချက်အလက်မူဝါဒ - စာဖတ်သူအမည်နှင့် စိတ်ကြိုက်ဝက်ဘ်ဆိုဒ်စာရင်းများကို သင့်စက်အတွင်း၌သာ သိမ်းဆည်းထားပြီး ပြင်ပသို့ မျှဝေခြင်းမရှိပါ။",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextSecondary
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanGlassAccent,
                        contentColor = DeepObsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("close_policy_dialog_button")
                ) {
                    Text("ပိတ်မည် (Close)")
                }
            }
        }
    }
}
