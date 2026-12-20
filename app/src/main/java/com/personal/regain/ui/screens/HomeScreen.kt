package com.personal.regain.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.personal.regain.data.AppUsageInfo
import com.personal.regain.data.RegainPreferences
import com.personal.regain.data.UsageStatsHelper
import com.personal.regain.service.RegainAccessibilityService

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val prefs = remember { RegainPreferences(context) }

    var hasUsagePerm by remember { mutableStateOf(UsageStatsHelper.hasUsageStatsPermission(context)) }
    var hasOverlayPerm by remember { mutableStateOf(UsageStatsHelper.hasOverlayPermission(context)) }
    var hasAccessibilityPerm by remember {
        mutableStateOf(
            UsageStatsHelper.isAccessibilityServiceEnabled(
                context,
                RegainAccessibilityService::class.java.name
            )
        )
    }
    var usageList by remember { mutableStateOf<List<AppUsageInfo>>(emptyList()) }
    var dailyGoalMinutes by remember { mutableIntStateOf(prefs.dailyGoalMinutes) }
    var streakDays by remember { mutableIntStateOf(prefs.currentStreakDays) }

    fun refreshStats() {
        hasUsagePerm = UsageStatsHelper.hasUsageStatsPermission(context)
        hasOverlayPerm = UsageStatsHelper.hasOverlayPermission(context)
        hasAccessibilityPerm = UsageStatsHelper.isAccessibilityServiceEnabled(
            context,
            RegainAccessibilityService::class.java.name
        )
        if (hasUsagePerm) {
            usageList = UsageStatsHelper.getTodayAppUsageList(context)
            val totalMinutes = (usageList.sumOf { it.usageMillis } / 60_000L).toInt()
            prefs.updateStreakIfGoalMet(totalMinutes)
            streakDays = prefs.currentStreakDays
        }
    }

    LaunchedEffect(Unit) {
        refreshStats()
    }

    val totalUsageMillis = usageList.sumOf { it.usageMillis }
    val totalMinutes = (totalUsageMillis / 60_000L).toInt()
    val progress = (totalMinutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Personal • Ad-free • Offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { refreshStats() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh stats")
                }
            }
        }

        // Permissions Banner
        if (!hasUsagePerm || !hasOverlayPerm || !hasAccessibilityPerm) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Setup Permissions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!hasUsagePerm) {
                            PermissionRow(
                                label = "Usage Access (required for screen time)",
                                onClick = {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                }
                            )
                        }
                        if (!hasAccessibilityPerm) {
                            PermissionRow(
                                label = "Accessibility (required for Blocker & Shorts)",
                                onClick = {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            )
                        }
                        if (!hasOverlayPerm) {
                            PermissionRow(
                                label = "Display Over Apps (Reality Check overlay)",
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "All protections active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Screen Time & Streak Summary Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Screen Time",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = UsageStatsHelper.formatDuration(totalUsageMillis),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${streakDays}d streak",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (totalMinutes > dailyGoalMinutes) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Daily Goal: ${dailyGoalMinutes / 60}h ${dailyGoalMinutes % 60}m",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = dailyGoalMinutes.toFloat(),
                        onValueChange = {
                            dailyGoalMinutes = (it.toInt() / 15) * 15
                            prefs.dailyGoalMinutes = dailyGoalMinutes
                        },
                        valueRange = 30f..480f
                    )
                }
            }
        }

        // Top Apps Header
        item {
            Text(
                text = "App Usage Today",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (!hasUsagePerm) {
            item {
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grant Usage Access to View App Stats")
                }
            }
        } else if (usageList.isEmpty()) {
            item {
                Text(
                    text = "No significant app usage recorded today yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        } else {
            val maxMillis = usageList.first().usageMillis.coerceAtLeast(1L)
            items(usageList, key = { it.packageName }) { app ->
                AppUsageRow(app = app, maxMillis = maxMillis)
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(onClick = onClick) {
            Text("Enable")
        }
    }
}

@Composable
private fun AppUsageRow(app: AppUsageInfo, maxMillis: Long) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bitmap = remember(app.packageName) {
                app.icon?.toBitmap(96, 96)?.asImageBitmap()
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = UsageStatsHelper.formatDuration(app.usageMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (app.usageMillis.toFloat() / maxMillis.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}
