package com.personal.studyhelper.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.studyhelper.data.StudyGoalItem
import com.personal.studyhelper.data.StudyPreferences
import com.personal.studyhelper.widget.StudyStreakWidgetProvider
import java.time.LocalDate

@Composable
fun StudyGoalsScreen() {
    val context = LocalContext.current
    val prefs = remember { StudyPreferences(context) }

    var goals by remember { mutableStateOf(prefs.getStudyGoals()) }
    var calendar by remember { mutableStateOf(prefs.getStudyCalendar()) }
    var dailyStudyGoal by remember { mutableIntStateOf(prefs.dailyStudyGoalMinutes) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun reload() {
        goals = prefs.getStudyGoals()
        calendar = prefs.getStudyCalendar()
        StudyStreakWidgetProvider.updateAllWidgets(context)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add study goal")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Study Goals & Calendar",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Daily Study Target Card
            item {
                val todayMins = prefs.getTodayStudyMinutes()
                val progress = (todayMins.toFloat() / dailyStudyGoal.toFloat()).coerceIn(0f, 1f)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Today's Study Progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${todayMins}m / ${dailyStudyGoal}m",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Daily Study Target: $dailyStudyGoal min",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = dailyStudyGoal.toFloat(),
                            onValueChange = {
                                dailyStudyGoal = (it.toInt() / 15).coerceAtLeast(1) * 15
                                prefs.dailyStudyGoalMinutes = dailyStudyGoal
                            },
                            valueRange = 15f..360f
                        )
                    }
                }
            }

            // 28-Day Study Calendar Heatmap
            item {
                StudyCalendarCard(calendar = calendar, dailyGoal = dailyStudyGoal)
            }

            item {
                Text(
                    text = "Study Subjects",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (goals.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "No study subjects added yet.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { showAddDialog = true }) {
                                Text("Add Your First Subject")
                            }
                        }
                    }
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    StudyGoalCard(
                        goal = goal,
                        onLog15Min = {
                            prefs.logStudyMinutes(15, goal.id)
                            reload()
                        },
                        onDelete = {
                            prefs.removeStudyGoal(goal.id)
                            reload()
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableIntStateOf(60) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Study Subject") },
            text = {
                Column {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Subject (e.g. Math, Coding)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Daily Target: $target min")
                    Slider(
                        value = target.toFloat(),
                        onValueChange = { target = (it.toInt() / 15).coerceAtLeast(1) * 15 },
                        valueRange = 15f..240f
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            prefs.addStudyGoal(title, target)
                            reload()
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudyCalendarCard(calendar: Map<String, Int>, dailyGoal: Int) {
    val today = LocalDate.now()
    val days = remember(today) { (27 downTo 0).map { today.minusDays(it.toLong()) } }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "28-Day Study Calendar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            for (row in 0 until 4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val date = days[row * 7 + col]
                        val mins = calendar[date.toString()] ?: 0
                        val intensity = (mins.toFloat() / dailyGoal.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                        val color = if (mins == 0) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + 0.75f * intensity)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyGoalCard(
    goal: StudyGoalItem,
    onLog15Min: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = (goal.completedMinutesToday.toFloat() / goal.targetMinutesPerDay.coerceAtLeast(1))
        .coerceIn(0f, 1f)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${goal.completedMinutesToday}m / ${goal.targetMinutesPerDay}m today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(onClick = onLog15Min) {
                    Text("+15m")
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete goal")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}
