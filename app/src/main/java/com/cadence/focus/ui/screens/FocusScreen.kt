package com.cadence.focus.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.cadence.focus.data.CadenceRepository
import com.cadence.focus.data.ExamCountdown
import com.cadence.focus.data.FocusTimerState
import com.cadence.focus.data.StudySubject
import com.cadence.focus.data.StudyTask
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
fun FocusScreen(
    timerState: FocusTimerState,
    subjects: List<StudySubject>,
    tasks: List<StudyTask>,
    exams: List<ExamCountdown>,
    onStartTimer: (minutes: Int, preset: String, subjectId: String, subjectName: String, strict: Boolean, intention: String) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onAddSubject: (String) -> Unit,
    onAddTask: (String, String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddExam: (String, String, Int) -> Unit,
    onDeleteExam: (String) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(CadenceRepository.defaultPresets.first()) }
    var customMinutes by remember { mutableFloatStateOf(25f) }
    var selectedSubject by remember(subjects) {
        mutableStateOf(subjects.firstOrNull() ?: StudySubject("cs", "Computer Science", 0xFF2DD4BF))
    }
    var strictMode by remember { mutableStateOf(true) }
    var intention by remember { mutableStateOf("") }
    var newTaskTitle by remember { mutableStateOf("") }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showAddExamDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CadenceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Timer Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val displaySeconds = if (timerState.isRunning) {
                        timerState.remainingSeconds
                    } else {
                        customMinutes.toInt() * 60
                    }
                    val totalSecs = if (timerState.isRunning) timerState.totalSeconds.coerceAtLeast(1) else (customMinutes.toInt() * 60).coerceAtLeast(1)
                    val progress = (displaySeconds.toFloat() / totalSecs).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier.size(190.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = CadenceBorder,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = if (timerState.isBreak) CadenceAmber else CadenceTeal,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = UsageStatsHelper.formatSeconds(displaySeconds),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = CadenceTextPrimary
                            )
                            Text(
                                text = if (timerState.isRunning) {
                                    "${timerState.subjectName} • ${if (timerState.isPaused) "Paused" else "Focusing"}"
                                } else {
                                    "${selectedSubject.name} • ${selectedPreset.name}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceTeal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!timerState.isRunning) {
                        // Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CadenceRepository.defaultPresets.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset.name == preset.name,
                                    onClick = {
                                        selectedPreset = preset
                                        customMinutes = preset.focusMinutes.toFloat()
                                    },
                                    label = { Text("${preset.name} (${preset.focusMinutes}m)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CadenceTeal.copy(alpha = 0.2f),
                                        selectedLabelColor = CadenceTeal
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Duration: ${customMinutes.toInt()} minutes",
                            style = MaterialTheme.typography.bodySmall,
                            color = CadenceTextSecondary
                        )
                        Slider(
                            value = customMinutes,
                            onValueChange = { customMinutes = it },
                            valueRange = 5f..120f,
                            steps = 22,
                            colors = SliderDefaults.colors(
                                thumbColor = CadenceTeal,
                                activeTrackColor = CadenceTeal
                            )
                        )

                        // Subjects
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            subjects.forEach { subject ->
                                FilterChip(
                                    selected = selectedSubject.id == subject.id,
                                    onClick = { selectedSubject = subject },
                                    label = { Text(subject.name) }
                                )
                            }
                            TextButton(onClick = { showAddSubjectDialog = true }) {
                                Text("+ Subject", color = CadenceTeal)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = intention,
                            onValueChange = { intention = it },
                            placeholder = { Text("What will you accomplish this block?") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Strict Focus Guard",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CadenceTextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Block distracting apps while timer runs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CadenceTextSecondary
                                )
                            }
                            Switch(
                                checked = strictMode,
                                onCheckedChange = { strictMode = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = CadenceBg, checkedTrackColor = CadenceTeal)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                onStartTimer(
                                    customMinutes.toInt(),
                                    selectedPreset.name,
                                    selectedSubject.id,
                                    selectedSubject.name,
                                    strictMode,
                                    intention
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CadenceTeal, contentColor = CadenceBg)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Focus Session", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        if (timerState.intention.isNotBlank()) {
                            Text(
                                text = "Goal: ${timerState.intention}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CadenceTextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { if (timerState.isPaused) onResumeTimer() else onPauseTimer() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CadenceTeal, contentColor = CadenceBg)
                            ) {
                                Icon(
                                    imageVector = if (timerState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (timerState.isPaused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onStopTimer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, tint = CadenceCoral)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("End", color = CadenceCoral)
                            }
                        }
                    }
                }
            }
        }

        // Exam Countdowns
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = CadenceAmber, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exam Countdowns", style = MaterialTheme.typography.titleMedium, color = CadenceTextPrimary)
                }
                Text(
                    text = "+ Add Exam",
                    style = MaterialTheme.typography.bodySmall,
                    color = CadenceTeal,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showAddExamDialog = true }
                )
            }
        }

        items(exams, key = { it.id }) { exam ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exam.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = CadenceTextPrimary)
                        Text(exam.subjectName, style = MaterialTheme.typography.bodySmall, color = CadenceTextSecondary)
                    }
                    Text(
                        text = "${exam.daysRemaining}d left",
                        style = MaterialTheme.typography.titleMedium,
                        color = CadenceAmber,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onDeleteExam(exam.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CadenceTextSecondary)
                    }
                }
            }
        }

        // Study Tasks Queue
        item {
            Text(
                text = "Study Tasks",
                style = MaterialTheme.typography.titleMedium,
                color = CadenceTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    placeholder = { Text("Add chapter, problem set, or flashcard deck") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newTaskTitle.isNotBlank()) {
                            onAddTask(newTaskTitle, selectedSubject.id)
                            newTaskTitle = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CadenceTeal, contentColor = CadenceBg)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add task")
                }
            }
        }

        items(tasks, key = { it.id }) { task ->
            val subjName = subjects.firstOrNull { it.id == task.subjectId }?.name ?: "Study"
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CadenceCard)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = task.completed,
                        onCheckedChange = { onToggleTask(task.id) },
                        colors = CheckboxDefaults.colors(checkedColor = CadenceTeal, checkmarkColor = CadenceBg)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.completed) CadenceTextSecondary else CadenceTextPrimary,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            text = subjName,
                            style = MaterialTheme.typography.bodySmall,
                            color = CadenceTeal
                        )
                    }
                    IconButton(onClick = { onDeleteTask(task.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CadenceTextSecondary)
                    }
                }
            }
        }
    }

    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("Add Study Subject") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Organic Chemistry") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onAddSubject(name)
                    showAddSubjectDialog = false
                }) { Text("Add", color = CadenceTeal) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddExamDialog) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf(selectedSubject.name) }
        var days by remember { mutableStateOf("14") }
        AlertDialog(
            onDismissRequest = { showAddExamDialog = false },
            title = { Text("Add Exam Countdown") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, placeholder = { Text("Exam Name (e.g. Calculus Final)") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, placeholder = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = days, onValueChange = { days = it.filter { ch -> ch.isDigit() } }, placeholder = { Text("Days remaining") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = days.toIntOrNull() ?: 7
                    if (title.isNotBlank()) onAddExam(title, subject, d)
                    showAddExamDialog = false
                }) { Text("Save", color = CadenceTeal) }
            },
            dismissButton = {
                TextButton(onClick = { showAddExamDialog = false }) { Text("Cancel") }
            }
        )
    }
}
