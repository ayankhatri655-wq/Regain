package com.personal.regain.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.personal.regain.data.AppLimitConfig
import com.personal.regain.data.InstalledAppInfo
import com.personal.regain.data.RegainPreferences
import com.personal.regain.data.UsageStatsHelper

@Composable
fun BlockerScreen() {
    val context = LocalContext.current
    val prefs = remember { RegainPreferences(context) }

    var blockYtShorts by remember { mutableStateOf(prefs.blockYouTubeShorts) }
    var blockIgReels by remember { mutableStateOf(prefs.blockInstagramReels) }
    var blockFbReels by remember { mutableStateOf(prefs.blockFacebookReels) }

    val installedApps = remember { UsageStatsHelper.getInstalledLauncherApps(context) }
    var appLimits by remember { mutableStateOf(prefs.getAppLimits()) }
    var searchQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val filteredApps = remember(installedApps, searchQuery, appLimits) {
        installedApps
            .filter {
                searchQuery.isBlank() || it.appName.contains(searchQuery, ignoreCase = true)
            }
            .sortedByDescending { appLimits.containsKey(it.packageName) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "App & Shorts Blocker",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Shorts & Reels Blocker Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Short-Form Video Blocker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Automatically exits Shorts & Reels using Accessibility",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow("Block YouTube Shorts", blockYtShorts) {
                        blockYtShorts = it
                        prefs.blockYouTubeShorts = it
                    }
                    ToggleRow("Block Instagram Reels", blockIgReels) {
                        blockIgReels = it
                        prefs.blockInstagramReels = it
                    }
                    ToggleRow("Block Facebook Reels", blockFbReels) {
                        blockFbReels = it
                        prefs.blockFacebookReels = it
                    }
                }
            }
        }

        // App Limits Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search apps to limit or block") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredApps, key = { it.packageName }) { app ->
            val config = appLimits[app.packageName]
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingApp = app }
            ) {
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
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = when {
                                config == null -> "No limit set"
                                config.alwaysBlocked -> "Always Blocked"
                                else -> "Daily limit: ${config.dailyLimitMinutes} min"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (config != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            }
                        )
                    }
                    if (config != null) {
                        Icon(
                            imageVector = if (config.alwaysBlocked) {
                                Icons.Rounded.Block
                            } else {
                                Icons.Rounded.Timer
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    editingApp?.let { app ->
        val existing = appLimits[app.packageName]
        var alwaysBlocked by remember(app.packageName) {
            mutableStateOf(existing?.alwaysBlocked ?: false)
        }
        var limitMinutes by remember(app.packageName) {
            mutableIntStateOf(existing?.dailyLimitMinutes ?: 30)
        }

        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text(app.appName) },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Always Block")
                        Switch(
                            checked = alwaysBlocked,
                            onCheckedChange = { alwaysBlocked = it }
                        )
                    }
                    if (!alwaysBlocked) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Daily Limit: $limitMinutes minutes")
                        Slider(
                            value = limitMinutes.toFloat(),
                            onValueChange = { limitMinutes = (it.toInt() / 5).coerceAtLeast(1) * 5 },
                            valueRange = 5f..180f
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    prefs.setAppLimit(
                        AppLimitConfig(
                            packageName = app.packageName,
                            dailyLimitMinutes = limitMinutes,
                            alwaysBlocked = alwaysBlocked
                        )
                    )
                    appLimits = prefs.getAppLimits()
                    editingApp = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row {
                    if (existing != null) {
                        TextButton(onClick = {
                            prefs.removeAppLimit(app.packageName)
                            appLimits = prefs.getAppLimits()
                            editingApp = null
                        }) {
                            Text("Remove")
                        }
                    }
                    TextButton(onClick = { editingApp = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
