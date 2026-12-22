package com.regain.personal.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InsightsScreen(
    state: RegainUiState,
    viewModel: RegainViewModel
) {
    var showAddSubject by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Study & Insights",
                color = RegainColors.Mint,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Streak & Quick Log Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = RegainColors.Amber)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${state.prefs.currentStreakDays} Day Streak • ${state.todayStudyMinutes}m today",
                            color = RegainColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { viewModel.logQuickStudy(15) }) {
                            Text("+15m Study")
                        }
                        FilledTonalButton(onClick = { viewModel.logQuickStudy(30) }) {
                            Text("+30m Study")
                        }
                    }
                }
            }
        }

        // 28-Day Study Heatmap
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("28-Day Study Heatmap", color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    val weeks = state.studyStamps28d.chunked(7)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        weeks.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                week.forEach { stamp ->
                                    val cellColor = when {
                                        stamp.minutesStudied >= 60 -> RegainColors.MintStrong
                                        stamp.minutesStudied >= 25 -> RegainColors.Mint.copy(alpha = 0.7f)
                                        stamp.minutesStudied > 0 -> RegainColors.Mint.copy(alpha = 0.35f)
                                        else -> RegainColors.Border
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cellColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Screen Time Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Last 7 Days Screen Time", color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(12.dp))
                    val maxMin = (state.weeklyScreenTime.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        state.weeklyScreenTime.forEach { point ->
                            val frac = (point.minutes.toFloat() / maxMin.toFloat()).coerceIn(0.05f, 1f)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.6f)
                                        .height((90 * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(RegainColors.Sky)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(point.dayLabel, color = RegainColors.TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Study Subjects
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Study Subjects", color = RegainColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { showAddSubject = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RegainColors.Mint)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = RegainColors.Mint)
                }
            }
        }

        items(state.subjects, key = { it.id }) { subj ->
            Card(
                colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
                border = BorderStroke(1.dp, RegainColors.Border),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(subj.colorHex))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(subj.name, color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                            Text("Target: ${subj.targetMinutes}m / day", color = RegainColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteStudySubject(subj.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RegainColors.TextSecondary)
                    }
                }
            }
        }
    }

    if (showAddSubject) {
        var name by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("45") }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("Add Study Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name") })
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it.filter { c -> c.isDigit() } },
                        label = { Text("Daily Target (minutes)") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addStudySubject(name, target.toIntOrNull() ?: 45)
                    showAddSubject = false
                }) {
                    Text("Save", color = RegainColors.Mint)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubject = false }) { Text("Cancel") }
            }
        )
    }
}
