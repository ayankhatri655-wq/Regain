package com.cadence.focus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cadence.focus.data.FocusSchedule
import com.cadence.focus.data.StudySubject
import com.cadence.focus.ui.theme.CadenceAmber
import com.cadence.focus.ui.theme.CadenceBg
import com.cadence.focus.ui.theme.CadenceBorder
import com.cadence.focus.ui.theme.CadenceSurface
import com.cadence.focus.ui.theme.CadenceTeal
import com.cadence.focus.ui.theme.CadenceTextPrimary
import com.cadence.focus.ui.theme.CadenceTextSecondary
import com.cadence.focus.util.UsageStatsHelper
import java.util.Locale

@Composable
fun SchedulesScreen(
    schedules: List<FocusSchedule>,
    subjects: List<StudySubject>,
    dailyGoalMinutes: Int,
    pausesSaved: Int,
    onToggleSchedule: (String) -> Unit,
    onAddSchedule: (name: String, startH: Int, startM: Int, endH: Int, endM: Int, subtitle: String) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var goalSlider by remember(dailyGoalMinutes) { mutableFloatStateOf(dailyGoalMinutes.toFloat()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CadenceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Smart Study & Sleep Schedules",
                    style = MaterialTheme.typography.titleMedium,
                    color = CadenceTextPrimary
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CadenceTeal, contentColor = CadenceBg),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(schedules, key = { it.id }) { schedule ->
            val timeRange = String.format(
                Locale.US,
                "%02d:%02d – %02d:%02d",
                schedule.startHour,
                schedule.startMinute,
                schedule.endHour,
                schedule.endMinute
            )
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (schedule.enabled) CadenceTeal else CadenceTextSecondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = schedule.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = CadenceTextPrimary
                            )
                            Text(
                                text = timeRange,
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (schedule.subtitle.isNotBlank()) {
                                Text(
                                    text = schedule.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CadenceTextSecondary
                                )
                            }
                        }
                    }
                    Switch(
                        checked = schedule.enabled,
                        onCheckedChange = { onToggleSchedule(schedule.id) },
                        colors = SwitchDefaults.colors(checkedThumbColor = CadenceBg, checkedTrackColor = CadenceTeal)
                    )
                }
            }
        }

        // Daily Study Goal Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Daily Study Goal: ${UsageStatsHelper.formatMinutes(goalSlider.toInt())}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CadenceTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = goalSlider,
                        onValueChange = { goalSlider = it },
                        onValueChangeFinished = { onUpdateDailyGoal(goalSlider.toInt()) },
                        valueRange = 30f..360f,
                        steps = 10,
                        colors = SliderDefaults.colors(thumbColor = CadenceTeal, activeTrackColor = CadenceTeal)
                    )
                    Text(
                        text = "Total distraction pauses saved: $pausesSaved",
                        style = MaterialTheme.typography.bodySmall,
                        color = CadenceTextSecondary
                    )
                }
            }
        }

        // Subject Time Breakdown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Study Time by Subject",
                        style = MaterialTheme.typography.titleMedium,
                        color = CadenceTextPrimary
                    )
                    val maxSubj = (subjects.maxOfOrNull { it.totalMinutes } ?: 1).coerceAtLeast(1)
                    subjects.forEach { subj ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(subj.name, style = MaterialTheme.typography.bodyMedium, color = CadenceTextPrimary)
                                Text(
                                    UsageStatsHelper.formatMinutes(subj.totalMinutes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CadenceTeal
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (subj.totalMinutes.toFloat() / maxSubj).coerceIn(0.04f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = Color(subj.colorHex),
                                trackColor = CadenceBorder
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var startHour by remember { mutableStateOf("14") }
        var endHour by remember { mutableStateOf("17") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Focus Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Schedule Name (e.g. Lab Prep)") }, singleLine = true)
                    OutlinedTextField(value = startHour, onValueChange = { startHour = it.filter { c -> c.isDigit() } }, placeholder = { Text("Start hour (0-23)") }, singleLine = true)
                    OutlinedTextField(value = endHour, onValueChange = { endHour = it.filter { c -> c.isDigit() } }, placeholder = { Text("End hour (0-23)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val sH = (startHour.toIntOrNull() ?: 14).coerceIn(0, 23)
                    val eH = (endHour.toIntOrNull() ?: 17).coerceIn(0, 23)
                    onAddSchedule(name, sH, 0, eH, 0, "Custom study block")
                    showAddDialog = false
                }) { Text("Create", color = CadenceTeal) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
