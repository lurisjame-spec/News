package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassSurface
import com.example.ui.theme.AmberSaffronAccent
import com.example.ui.theme.CyanGlassAccent
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldBurmaAccent
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.RoseAlertAccent
import com.example.ui.theme.VioletGlowAccent

@Composable
fun AnimatedLoginScreen(
    onSignIn: (name: String, email: String) -> Unit,
    onContinueGuest: () -> Unit,
    onOpenPolicy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var headerVisible by remember { mutableStateOf(false) }
    var cardVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        headerVisible = true
        cardVisible = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "login_aurora")
    val orbShift by infiniteTransition.animateFloat(
        initialValue = -28f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_shift"
    )
    val logoPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyanGlassAccent.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.2f + orbShift, size.height * 0.22f),
                        radius = size.maxDimension * 0.42f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(VioletGlowAccent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.82f - orbShift, size.height * 0.52f),
                        radius = size.maxDimension * 0.40f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AmberSaffronAccent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.88f + orbShift * 0.5f),
                        radius = size.maxDimension * 0.36f
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AnimatedVisibility(
                visible = headerVisible,
                enter = fadeIn(tween(600)) + slideInVertically(
                    initialOffsetY = { -40 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.burma_news_icon_1796192262519),
                        contentDescription = "Burma News emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(86.dp)
                            .scale(logoPulse)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.5.dp, GlassBorderBright, RoundedCornerShape(24.dp))
                    )
                    GlassBadge(
                        text = "Developed by YODA (603)",
                        accentColor = AmberSaffronAccent
                    )
                    Text(
                        text = "မင်္ဂလာပါ • Burma News",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GlassTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "ကမ္ဘာ့သတင်းနှင့် မြန်မာ့သတင်းစုံကို အလိုအလျောက် မြန်မာဘာသာပြန်စနစ်ဖြင့် ဖတ်ရှုပါ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            AnimatedVisibility(
                visible = cardVisible,
                enter = fadeIn(tween(750)) + slideInVertically(
                    initialOffsetY = { 70 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            ) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (orbShift * 0.08f).dp),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = EmeraldBurmaAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "စာဖတ်သူ အကောင့်ဝင်ရန် (Reader Login)",
                                style = MaterialTheme.typography.titleMedium,
                                color = GlassTextPrimary
                            )
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                errorText = null
                            },
                            label = { Text("သင့်အမည် (Reader Name)") },
                            placeholder = { Text("ဥပမာ - Mg Mg") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = CyanGlassAccent
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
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
                                .testTag("login_name_input")
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                errorText = null
                            },
                            label = { Text("အီးမေးလ် (Optional Email)") },
                            placeholder = { Text("reader@example.com") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = VioletGlowAccent
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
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
                                .testTag("login_email_input")
                        )

                        if (errorText != null) {
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseAlertAccent
                            )
                        }

                        Button(
                            onClick = {
                                if (name.trim().length < 2) {
                                    errorText = "စာဖတ်သူအမည် အနည်းဆုံး စာလုံး ၂ လုံး ထည့်သွင်းပါ။"
                                } else {
                                    onSignIn(name, email)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanGlassAccent,
                                contentColor = DeepObsidian
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("login_submit_button")
                        ) {
                            Text(
                                text = "ဝင်ရောက်ဖတ်ရှုမည်",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = onContinueGuest,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("login_guest_button")
                        ) {
                            Text(
                                text = "ဧည့်သည်အဖြစ် ဆက်ဖတ်မည် (Guest)",
                                style = MaterialTheme.typography.labelMedium,
                                color = GlassTextSecondary
                            )
                        }

                        GlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            onClick = onOpenPolicy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_policy_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "မူဝါဒနှင့် သတင်းဝက်ဘ်ဆိုဒ် ခရက်ဒစ်များ • Developer: YODA (603)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlassAccent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
