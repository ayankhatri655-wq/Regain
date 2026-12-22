package com.regain.personal.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regain.personal.data.FocusTimerState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    state: RegainUiState,
    timer: FocusTimerState,
    viewModel: RegainViewModel
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var isBreak by remember { mutableStateOf(false) }
    var isStrict by remember { mutableStateOf(false) }
    var selectedSubject by remember { mutableStateOf("Deep Focus") }
    var showAddSchedule by remember { mutableStateOf(false) }

    val totalSec = if (timer.isRunning) timer.totalSeconds.coerceAtLeast(1) else (selectedMinutes * 60).coerceAtLeast(1)
    val remSec = if (timer.isRunning) timer.remainingSeconds else selectedMinutes * 60
    val progress = (remSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Focus & Schedules",
                color = RegainColors.Mint,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Timer Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (timer.isRunning) timer.label else selectedSubject,
                        color = RegainColors.Sky,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                        Canvas(modifier = Modifier.size(170.dp)) {
                            drawArc(
                                color = RegainColors.Border,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = if (timer.isBreak || isBreak) RegainColors.Sky else RegainColors.Mint,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format("%02d:%02d", remSec / 60, remSec % 60),
                                color = RegainColors.TextPrimary,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (timer.isRunning) (if (timer.isPaused) "Paused" else "Focusing") else "Ready",
                                color = RegainColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!timer.isRunning) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(15, 25, 50, 90).forEach { mins ->
                                FilterChip(
                                    selected = !isBreak && selectedMinutes == mins,
                                    onClick = {
                                        isBreak = false
                                        selectedMinutes = mins
                                    },
                                    label = { Text("${mins}m") }
                                )
                            }
                            FilterChip(
                                selected = isBreak,
                                onClick = {
                                    isBreak = true
                                    selectedMinutes = 5
                                    selectedSubject = "Short Break"
                                },
                                label = { Text("5m Break") }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (state.subjects.isNotEmpty() && !isBreak) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.subjects.forEach { subj ->
                                    FilterChip(
                                        selected = selectedSubject == subj.name,
                                        onClick = { selectedSubject = subj.name },
                                        label = { Text(subj.name) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Strict Focus Blocking", color = RegainColors.TextPrimary, fontSize = 14.sp)
                            Switch(
                                checked = isStrict,
                                onCheckedChange = { isStrict = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Amber)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.startFocusTimer(selectedMinutes, selectedSubject, isBreak, isStrict)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RegainColors.Mint,
                                contentColor = RegainColors.Bg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Start Session", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { viewModel.togglePauseTimer() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RegainColors.Mint,
                                    contentColor = RegainColors.Bg
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (timer.isPaused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.stopTimer() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("End", color = RegainColors.Coral)
                            }
                        }
                    }
                }
            }
        }

        // Bedtime Zen Mode Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Bedtime, contentDescription = null, tint = RegainColors.Sky)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Bedtime Zen Mode", color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = String.format(
                                    "%02d:%02d – %02d:%02d daily",
                                    state.prefs.bedtimeStartHour,
                                    state.prefs.bedtimeStartMinute,
                                    state.prefs.bedtimeEndHour,
                                    state.prefs.bedtimeEndMinute
                                ),
                                color = RegainColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Switch(
                        checked = state.prefs.bedtimeEnabled,
                        onCheckedChange = {
                            viewModel.updateBedtime(
                                it,
                                state.prefs.bedtimeStartHour,
                                state.prefs.bedtimeStartMinute,
                                state.prefs.bedtimeEndHour,
                                state.prefs.bedtimeEndMinute
                            )
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Sky)
                    )
                }
            }
        }

        // Focus Schedules Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Focus Schedules", color = RegainColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { showAddSchedule = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RegainColors.Mint)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = RegainColors.Mint)
                }
            }
        }

        items(state.schedules, key = { it.id }) { sched ->
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sched.name, color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = String.format(
                                "%02d:%02d – %02d:%02d%s",
                                sched.startHour, sched.startMinute,
                                sched.endHour, sched.endMinute,
                                if (sched.isStrict) " • Strict" else ""
                            ),
                            color = RegainColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = sched.enabled,
                        onCheckedChange = { viewModel.toggleSchedule(sched.id, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = RegainColors.Bg, checkedTrackColor = RegainColors.Mint)
                    )
                    IconButton(onClick = { viewModel.deleteSchedule(sched.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RegainColors.TextSecondary)
                    }
                }
            }
        }
    }

    if (showAddSchedule) {
        AddScheduleDialog(
            onDismiss = { showAddSchedule = false },
            onSave = { name, sh, eh, strict ->
                viewModel.addSchedule(name, sh, 0, eh, 0, strict)
                showAddSchedule = false
            }
        )
    }
}

@Composable
private fun AddScheduleDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("Study Block") }
    var startHour by remember { mutableStateOf("14") }
    var endHour by remember { mutableStateOf("17") }
    var strict by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Focus Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter { c -> c.isDigit() } },
                        label = { Text("Start Hr (0-23)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter { c -> c.isDigit() } },
                        label = { Text("End Hr (0-23)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Strict Mode")
                    Switch(checked = strict, onCheckedChange = { strict = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val sh = (startHour.toIntOrNull() ?: 14).coerceIn(0, 23)
                val eh = (endHour.toIntOrNull() ?: 17).coerceIn(0, 23)
                onSave(name, sh, eh, strict)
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
