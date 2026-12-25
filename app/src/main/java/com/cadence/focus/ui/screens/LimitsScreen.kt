package com.cadence.focus.ui.screens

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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cadence.focus.data.AppLimitRule
import com.cadence.focus.data.AppUsageInfo
import com.cadence.focus.ui.theme.CadenceAmber
import com.cadence.focus.ui.theme.CadenceBg
import com.cadence.focus.ui.theme.CadenceCard
import com.cadence.focus.ui.theme.CadenceCoral
import com.cadence.focus.ui.theme.CadenceSurface
import com.cadence.focus.ui.theme.CadenceTeal
import com.cadence.focus.ui.theme.CadenceTextPrimary
import com.cadence.focus.ui.theme.CadenceTextSecondary
import com.cadence.focus.util.UsageStatsHelper

@Composable
fun LimitsScreen(
    installedApps: List<AppUsageInfo>,
    appLimits: Map<String, AppLimitRule>,
    shortsShieldEnabled: Boolean,
    accessibilityEnabled: Boolean,
    onToggleShortsShield: (Boolean) -> Unit,
    onSaveLimit: (AppLimitRule) -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppUsageInfo?>(null) }

    val filtered = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter { it.appName.contains(searchQuery, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CadenceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Shorts & Reels Shield Hero Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(CadenceAmber.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SlowMotionVideo,
                                    contentDescription = null,
                                    tint = CadenceAmber
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Shorts & Reels Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CadenceTextPrimary
                                )
                                Text(
                                    text = "Adds a mindful pause on YouTube Shorts, Reels & TikTok",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CadenceTextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = shortsShieldEnabled,
                            onCheckedChange = onToggleShortsShield,
                            colors = SwitchDefaults.colors(checkedThumbColor = CadenceBg, checkedTrackColor = CadenceTeal)
                        )
                    }
                    if (!accessibilityEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Enable Cadence Focus Guard in Accessibility Settings to activate real-time blocking →",
                            style = MaterialTheme.typography.bodySmall,
                            color = CadenceTeal,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onOpenAccessibilitySettings)
                        )
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search apps to limit or block...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.packageName }) { app ->
            val rule = appLimits[app.packageName]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CadenceSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingApp = app }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (rule?.alwaysBlocked == true) CadenceCoral.copy(alpha = 0.2f) else CadenceCard),
                        contentAlignment = Alignment.Center
                    ) {
                        if (rule?.alwaysBlocked == true) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = CadenceCoral, modifier = Modifier.size(20.dp))
                        } else {
                            Text(
                                text = app.appName.take(1).uppercase(),
                                color = if (app.isDistractingDefault) CadenceAmber else CadenceTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                        val statusText = when {
                            rule?.alwaysBlocked == true -> "Always Blocked"
                            rule != null && rule.dailyLimitMinutes > 0 -> "Limit: ${rule.dailyLimitMinutes}m/day"
                            rule?.blockDuringFocus == true -> "Blocked during focus & schedules"
                            else -> "No limit set"
                        }
                        Text(
                            text = "$statusText • Today: ${UsageStatsHelper.formatMinutes(app.usageMinutesToday)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (rule != null) CadenceTeal else CadenceTextSecondary
                        )
                    }
                    Text(
                        text = if (rule != null) "Edit" else "Set",
                        style = MaterialTheme.typography.bodySmall,
                        color = CadenceTeal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    editingApp?.let { app ->
        val existing = appLimits[app.packageName]
        var limitMins by remember(app.packageName) { mutableFloatStateOf((existing?.dailyLimitMinutes ?: 30).toFloat()) }
        var blockDuringFocus by remember(app.packageName) { mutableStateOf(existing?.blockDuringFocus ?: true) }
        var alwaysBlocked by remember(app.packageName) { mutableStateOf(existing?.alwaysBlocked ?: false) }

        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text("Limit ${app.appName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Always Block", color = CadenceTextPrimary)
                        Switch(
                            checked = alwaysBlocked,
                            onCheckedChange = { alwaysBlocked = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = CadenceBg, checkedTrackColor = CadenceCoral)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Block in Focus & Schedules", color = CadenceTextPrimary)
                        Switch(
                            checked = blockDuringFocus,
                            onCheckedChange = { blockDuringFocus = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = CadenceBg, checkedTrackColor = CadenceTeal)
                        )
                    }
                    if (!alwaysBlocked) {
                        Text(
                            text = if (limitMins.toInt() == 0) "Daily Limit: Off" else "Daily Limit: ${limitMins.toInt()} min",
                            color = CadenceTextSecondary
                        )
                        Slider(
                            value = limitMins,
                            onValueChange = { limitMins = it },
                            valueRange = 0f..180f,
                            steps = 11,
                            colors = SliderDefaults.colors(thumbColor = CadenceTeal, activeTrackColor = CadenceTeal)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveLimit(
                        AppLimitRule(
                            packageName = app.packageName,
                            appName = app.appName,
                            dailyLimitMinutes = if (alwaysBlocked) 0 else limitMins.toInt(),
                            blockDuringFocus = blockDuringFocus,
                            alwaysBlocked = alwaysBlocked
                        )
                    )
                    editingApp = null
                }) { Text("Save", color = CadenceTeal) }
            },
            dismissButton = {
                Row {
                    if (existing != null) {
                        TextButton(onClick = {
                            onSaveLimit(
                                AppLimitRule(
                                    packageName = app.packageName,
                                    appName = app.appName,
                                    dailyLimitMinutes = 0,
                                    blockDuringFocus = false,
                                    alwaysBlocked = false
                                )
                            )
                            editingApp = null
                        }) { Text("Remove", color = CadenceCoral) }
                    }
                    TextButton(onClick = { editingApp = null }) { Text("Cancel") }
                }
            }
        )
    }
}
