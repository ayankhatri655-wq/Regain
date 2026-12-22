package com.regain.personal.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regain.personal.data.AppLimitRule
import com.regain.personal.data.AppUsageInfo

@Composable
fun BlockersScreen(
    state: RegainUiState,
    viewModel: RegainViewModel
) {
    var query by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppUsageInfo?>(null) }

    val filtered = remember(state.apps, query) {
        if (query.isBlank()) state.apps
        else state.apps.filter { it.appName.contains(query, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Blockers & Limits",
                color = RegainColors.Mint,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Short-Form Video Guard
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Short-Form Video Guard", color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("${state.prefs.shortsBlockedCount} blocked", color = RegainColors.Mint, fontSize = 12.sp)
                    }
                    GuardToggle("YouTube Shorts", state.prefs.blockYoutubeShorts) {
                        viewModel.updateShortsGuard(it, state.prefs.blockInstagramReels, state.prefs.blockFacebookReels, state.prefs.blockSnapchatSpotlight)
                    }
                    GuardToggle("Instagram Reels", state.prefs.blockInstagramReels) {
                        viewModel.updateShortsGuard(state.prefs.blockYoutubeShorts, it, state.prefs.blockFacebookReels, state.prefs.blockSnapchatSpotlight)
                    }
                    GuardToggle("Facebook Reels", state.prefs.blockFacebookReels) {
                        viewModel.updateShortsGuard(state.prefs.blockYoutubeShorts, state.prefs.blockInstagramReels, it, state.prefs.blockSnapchatSpotlight)
                    }
                    GuardToggle("Snapchat Spotlight", state.prefs.blockSnapchatSpotlight) {
                        viewModel.updateShortsGuard(state.prefs.blockYoutubeShorts, state.prefs.blockInstagramReels, state.prefs.blockFacebookReels, it)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search installed apps...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.packageName }) { app ->
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingApp = app }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.appName, color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                        val subtitle = buildString {
                            append("${app.minutesToday}m today")
                            if (app.isAlwaysBlocked) append(" • Always Blocked")
                            else if (app.limitMinutes > 0) append(" • Limit ${app.limitMinutes}m")
                            if (app.isProductiveAllowed) append(" • Productive")
                        }
                        Text(subtitle, color = RegainColors.TextSecondary, fontSize = 12.sp)
                    }
                    Text("Edit", color = RegainColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    editingApp?.let { app ->
        AppRuleDialog(
            app = app,
            onDismiss = { editingApp = null },
            onSave = { rule ->
                viewModel.saveAppRule(rule)
                editingApp = null
            }
        )
    }
}

@Composable
private fun GuardToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = RegainColors.TextPrimary, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Mint)
        )
    }
}

@Composable
private fun AppRuleDialog(
    app: AppUsageInfo,
    onDismiss: () -> Unit,
    onSave: (AppLimitRule) -> Unit
) {
    var limitMin by remember { mutableFloatStateOf(app.limitMinutes.toFloat()) }
    var alwaysBlocked by remember { mutableStateOf(app.isAlwaysBlocked) }
    var productiveAllowed by remember { mutableStateOf(app.isProductiveAllowed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.appName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (limitMin.toInt() == 0) "Daily Limit: Off" else "Daily Limit: ${limitMin.toInt()} min",
                    color = RegainColors.Mint
                )
                Slider(
                    value = limitMin,
                    onValueChange = { limitMin = it },
                    valueRange = 0f..180f,
                    steps = 11
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Always Block")
                    Switch(checked = alwaysBlocked, onCheckedChange = { alwaysBlocked = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow in Productive Mode")
                    Switch(checked = productiveAllowed, onCheckedChange = { productiveAllowed = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    AppLimitRule(
                        packageName = app.packageName,
                        appName = app.appName,
                        dailyLimitMinutes = limitMin.toInt(),
                        isAlwaysBlocked = alwaysBlocked,
                        isProductiveAllowed = productiveAllowed
                    )
                )
            }) {
                Text("Save", color = RegainColors.Mint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
