package com.regain.personal.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    state: RegainUiState,
    viewModel: RegainViewModel
) {
    val ctx = LocalContext.current
    val goalMin = state.prefs.dailyScreenTimeGoalMinutes.coerceAtLeast(1)
    val progress = (state.totalMinutesToday.toFloat() / goalMin.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Regain",
                        color = RegainColors.Mint,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${state.prefs.currentStreakDays} day focus streak",
                        color = RegainColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = RegainColors.Mint)
                }
            }
        }

        if (!state.hasUsagePermission || !state.hasOverlayPermission || !state.hasAccessibilityPermission) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = RegainColors.SurfaceElevated),
                    border = BorderStroke(1.dp, RegainColors.Amber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = RegainColors.Amber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Setup Permissions",
                                color = RegainColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (!state.hasUsagePermission) {
                            TextButton(onClick = {
                                ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            }) {
                                Text("Grant Usage Access (Required for Screen Time & Limits)", color = RegainColors.Mint)
                            }
                        }
                        if (!state.hasOverlayPermission) {
                            TextButton(onClick = {
                                ctx.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${ctx.packageName}")
                                    )
                                )
                            }) {
                                Text("Grant Display Over Apps (Required for Blockers & Bubble)", color = RegainColors.Mint)
                            }
                        }
                        if (!state.hasAccessibilityPermission) {
                            TextButton(onClick = {
                                ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }) {
                                Text("Enable Accessibility (Required for Shorts/Reels Guard)", color = RegainColors.Sky)
                            }
                        }
                    }
                }
            }
        }

        // Rega AI Coach Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = RegainColors.Mint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "REGA COACH",
                                color = RegainColors.Mint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            )
                        }
                        TextButton(onClick = { viewModel.newCoachQuote() }) {
                            Text("Next tip", color = RegainColors.Sky, fontSize = 12.sp)
                        }
                    }
                    Text(
                        text = state.coachQuote.ifBlank { "Stay intentional with your screen time today." },
                        color = RegainColors.TextPrimary,
                        fontSize = 15.sp,
                        lineHeight = 21.sp
                    )
                }
            }
        }

        // Today's Screen Time Ring + Stats
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(110.dp)) {
                        Canvas(modifier = Modifier.size(100.dp)) {
                            drawArc(
                                color = RegainColors.Border,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = if (progress >= 1f) RegainColors.Coral else RegainColors.Mint,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatMinutes(state.totalMinutesToday),
                                color = RegainColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "of ${formatMinutes(goalMin)}",
                                color = RegainColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatLine("Phone Unlocks", "${state.unlocksToday}")
                        StatLine("Focus Today", "${state.todayStudyMinutes}m")
                        StatLine("Shorts Blocked", "${state.prefs.shortsBlockedCount}")
                    }
                }
            }
        }

        // Productive Mode + Floating Bubble + Strict Mode
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = RegainColors.Mint)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Productive Mode", color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Block all apps except whitelisted", color = RegainColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                        Switch(
                            checked = state.prefs.productiveModeActive,
                            onCheckedChange = { viewModel.toggleProductiveMode() },
                            colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Mint)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Floating Bubble", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                            Text("Toggle Productive Mode from any app", color = RegainColors.TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = state.prefs.floatingBubbleEnabled,
                            onCheckedChange = { viewModel.toggleFloatingBubble() },
                            enabled = state.hasOverlayPermission,
                            colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Mint)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = RegainColors.Amber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Strict Mode", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                                Text("Hide 'Mindful Pass' bypass on blocked apps", color = RegainColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                        Switch(
                            checked = state.prefs.strictModeActive,
                            onCheckedChange = { viewModel.toggleStrictMode() },
                            colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Amber)
                        )
                    }
                }
            }
        }

        // Top Used Apps Today
        item {
            Text(
                text = "Most Used Today",
                color = RegainColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        val topApps = state.apps.filter { it.minutesToday > 0 }.take(6)
        if (topApps.isEmpty()) {
            item {
                Text(
                    text = if (state.hasUsagePermission) "No app usage recorded today yet." else "Grant Usage Access above to see live app usage.",
                    color = RegainColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            items(topApps, key = { it.packageName }) { app ->
                val maxRef = (topApps.first().minutesToday).coerceAtLeast(1)
                Card(
                    colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(app.appName, color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (app.limitMinutes > 0) "${app.minutesToday}m / ${app.limitMinutes}m" else "${app.minutesToday}m",
                                color = if (app.limitMinutes in 1..app.minutesToday) RegainColors.Coral else RegainColors.Mint,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (app.minutesToday.toFloat() / maxRef.toFloat()).coerceIn(0f, 1f) },
                            color = RegainColors.Mint,
                            trackColor = RegainColors.Border,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Column {
        Text(label, color = RegainColors.TextSecondary, fontSize = 11.sp)
        Text(value, color = RegainColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

fun formatMinutes(total: Int): String {
    val h = total / 60
    val m = total % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
