package com.cadence.focus.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cadence.focus.data.AppUsageInfo
import com.cadence.focus.data.DailyDayBar
import com.cadence.focus.data.PermissionStatus
import com.cadence.focus.ui.theme.CadenceAmber
import com.cadence.focus.ui.theme.CadenceBg
import com.cadence.focus.ui.theme.CadenceBorder
import com.cadence.focus.ui.theme.CadenceCard
import com.cadence.focus.ui.theme.CadenceCoral
import com.cadence.focus.ui.theme.CadenceSurface
import com.cadence.focus.ui.theme.CadenceTeal
import com.cadence.focus.ui.theme.CadenceTextPrimary
import com.cadence.focus.ui.theme.CadenceTextSecondary
import com.cadence.focus.util.UsageStatsHelper

@Composable
fun DashboardScreen(
    todayFocusMinutes: Int,
    dailyGoalMinutes: Int,
    streakDays: Int,
    pausesSaved: Int,
    permissions: PermissionStatus,
    todayUsage: List<AppUsageInfo>,
    weeklyBars: List<DailyDayBar>,
    onGrantUsageAccess: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantAccessibility: () -> Unit,
    onQuickStartFocus: (minutes: Int, presetName: String) -> Unit,
    onNavigateToLimits: () -> Unit
) {
    val totalScreenMinutes = todayUsage.sumOf { it.usageMinutesToday }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CadenceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Focus & Streak Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val progress = (todayFocusMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = CadenceBorder,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = CadenceTeal,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${todayFocusMinutes}m",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CadenceTextPrimary
                            )
                            Text(
                                text = "/ ${dailyGoalMinutes}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = CadenceAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$streakDays day study streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Today's Rhythm",
                            style = MaterialTheme.typography.titleLarge,
                            color = CadenceTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (permissions.usageStatsGranted) {
                                "Screen time: ${UsageStatsHelper.formatMinutes(totalScreenMinutes)} • $pausesSaved distractions paused"
                            } else {
                                "$pausesSaved distractions paused • Grant usage access for live stats"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CadenceTextSecondary
                        )
                    }
                }
            }
        }

        // Permissions Health Banner (shown if any permission is missing)
        if (!permissions.usageStatsGranted || !permissions.overlayGranted || !permissions.accessibilityEnabled) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CadenceCard)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = CadenceTeal
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Complete Focus Guard Setup",
                                style = MaterialTheme.typography.titleMedium,
                                color = CadenceTextPrimary
                            )
                        }
                        PermissionRow(
                            title = "Usage Access (Screen Time)",
                            granted = permissions.usageStatsGranted,
                            onClick = onGrantUsageAccess
                        )
                        PermissionRow(
                            title = "Focus Guard (Accessibility)",
                            granted = permissions.accessibilityEnabled,
                            onClick = onGrantAccessibility
                        )
                        PermissionRow(
                            title = "Display Over Other Apps",
                            granted = permissions.overlayGranted,
                            onClick = onGrantOverlay
                        )
                    }
                }
            }
        }

        // Quick Start Focus Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Start Study Session",
                    style = MaterialTheme.typography.titleMedium,
                    color = CadenceTextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickFocusTile(
                        title = "Pomodoro",
                        subtitle = "25 min",
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickStartFocus(25, "Pomodoro") }
                    )
                    QuickFocusTile(
                        title = "Deep Study",
                        subtitle = "50 min",
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickStartFocus(50, "Deep Study") }
                    )
                    QuickFocusTile(
                        title = "Exam Sprint",
                        subtitle = "90 min",
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickStartFocus(90, "Exam Sprint") }
                    )
                }
            }
        }

        // 7-Day Screen Time vs Focus Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "7-Day Screen Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = CadenceTextPrimary
                        )
                        Text(
                            text = "Teal = Focus • Slate = Screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = CadenceTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    val maxMins = (weeklyBars.maxOfOrNull { maxOf(it.screenMinutes, it.focusMinutes) } ?: 60)
                        .coerceAtLeast(60)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val barGroupWidth = size.width / weeklyBars.size.coerceAtLeast(1)
                        val barWidth = (barGroupWidth * 0.28f).coerceAtMost(24.dp.toPx())
                        weeklyBars.forEachIndexed { idx, day ->
                            val centerX = idx * barGroupWidth + barGroupWidth / 2f
                            val screenH = (day.screenMinutes.toFloat() / maxMins) * (size.height - 8.dp.toPx())
                            val focusH = (day.focusMinutes.toFloat() / maxMins) * (size.height - 8.dp.toPx())

                            drawRoundRect(
                                color = CadenceBorder,
                                topLeft = Offset(centerX - barWidth - 2.dp.toPx(), size.height - screenH.coerceAtLeast(4f)),
                                size = Size(barWidth, screenH.coerceAtLeast(4f)),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawRoundRect(
                                color = CadenceTeal,
                                topLeft = Offset(centerX + 2.dp.toPx(), size.height - focusH.coerceAtLeast(4f)),
                                size = Size(barWidth, focusH.coerceAtLeast(4f)),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weeklyBars.forEach { day ->
                            Text(
                                text = day.label,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceTextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Top Used Apps Today
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Most Used Today",
                    style = MaterialTheme.typography.titleMedium,
                    color = CadenceTextPrimary
                )
                Text(
                    text = "Manage Limits",
                    style = MaterialTheme.typography.bodySmall,
                    color = CadenceTeal,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onNavigateToLimits)
                )
            }
        }

        if (!permissions.usageStatsGranted) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CadenceSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Enable Usage Access to see your per-app screen time breakdown.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CadenceTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onGrantUsageAccess,
                            colors = ButtonDefaults.buttonColors(containerColor = CadenceTeal, contentColor = CadenceBg)
                        ) {
                            Text("Grant Usage Access", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (todayUsage.isEmpty()) {
            item {
                Text(
                    text = "No foreground app usage recorded yet today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CadenceTextSecondary
                )
            }
        } else {
            items(todayUsage.take(6), key = { it.packageName }) { app ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CadenceSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateToLimits)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (app.isDistractingDefault) CadenceCoral.copy(alpha = 0.16f) else CadenceCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.appName.take(1).uppercase(),
                                color = if (app.isDistractingDefault) CadenceCoral else CadenceTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CadenceTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (app.isDistractingDefault) "High-distraction category" else "Installed app",
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceTextSecondary
                            )
                        }
                        Text(
                            text = UsageStatsHelper.formatMinutes(app.usageMinutesToday),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (app.isDistractingDefault) CadenceAmber else CadenceTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (granted) CadenceTeal else CadenceAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = CadenceTextPrimary
            )
        }
        if (!granted) {
            OutlinedButton(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Enable", color = CadenceTeal, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            Text(
                text = "Active",
                style = MaterialTheme.typography.bodySmall,
                color = CadenceTeal,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun QuickFocusTile(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CadenceSurface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = CadenceTeal,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = CadenceTextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CadenceTextSecondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = CadenceTeal,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
