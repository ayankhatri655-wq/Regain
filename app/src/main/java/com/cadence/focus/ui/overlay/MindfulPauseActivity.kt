package com.cadence.focus.ui.overlay

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cadence.focus.MainActivity
import com.cadence.focus.data.CadenceRepository
import com.cadence.focus.ui.theme.CadenceAmber
import com.cadence.focus.ui.theme.CadenceBg
import com.cadence.focus.ui.theme.CadenceSurface
import com.cadence.focus.ui.theme.CadenceTeal
import com.cadence.focus.ui.theme.CadenceTextPrimary
import com.cadence.focus.ui.theme.CadenceTextSecondary
import com.cadence.focus.ui.theme.CadenceTheme
import com.cadence.focus.util.UsageStatsHelper
import kotlinx.coroutines.delay

class MindfulPauseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CadenceRepository.init(applicationContext)

        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: ""
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "This app"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Mindful Pause"
        val usedMinutes = intent.getIntExtra(EXTRA_USAGE_MINUTES, 0)
        val nearestExam = CadenceRepository.exams.value.minByOrNull { it.daysRemaining }

        setContent {
            CadenceTheme {
                MindfulPauseScreen(
                    appName = appName,
                    reason = reason,
                    usedMinutes = usedMinutes,
                    examTitle = nearestExam?.let { "${it.title} in ${it.daysRemaining}d" },
                    onReturnToFocus = {
                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(homeIntent)
                        finish()
                    },
                    onOpenCadence = {
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    },
                    onSnooze5Min = {
                        if (pkg.isNotEmpty()) {
                            CadenceRepository.snoozePackage(pkg, 5)
                        }
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_USAGE_MINUTES = "extra_usage_minutes"
    }
}

@Composable
private fun MindfulPauseScreen(
    appName: String,
    reason: String,
    usedMinutes: Int,
    examTitle: String?,
    onReturnToFocus: () -> Unit,
    onOpenCadence: () -> Unit,
    onSnooze5Min: () -> Unit
) {
    var breathSeconds by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) {
        while (breathSeconds > 0) {
            delay(1000L)
            breathSeconds -= 1
        }
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (breathSeconds % 2 == 0) 1.08f else 0.94f,
        animationSpec = tween(900),
        label = "breathPulse"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CadenceBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CadenceBg, CadenceSurface, CadenceBg)
                    )
                )
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(CadenceTeal.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = CadenceTeal,
                    modifier = Modifier.size(52.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Take a breath.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = CadenceTextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "$appName is paused",
                style = MaterialTheme.typography.titleMedium,
                color = CadenceAmber,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = CadenceTextSecondary,
                textAlign = TextAlign.Center
            )

            if (usedMinutes > 0 || examTitle != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CadenceSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (usedMinutes > 0) {
                            Text(
                                text = "Today's usage: ${UsageStatsHelper.formatMinutes(usedMinutes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CadenceTextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (examTitle != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Upcoming goal: $examTitle",
                                style = MaterialTheme.typography.bodySmall,
                                color = CadenceTeal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onReturnToFocus,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CadenceTeal,
                    contentColor = CadenceBg
                )
            ) {
                Text(
                    text = "Return to Focus",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenCadence,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = "Open Cadence Study Hub", color = CadenceTextPrimary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = onSnooze5Min,
                enabled = breathSeconds == 0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (breathSeconds > 0) "Wait ${breathSeconds}s to continue for 5 min"
                    else "Continue for 5 minutes",
                    color = if (breathSeconds > 0) CadenceTextSecondary else CadenceAmber
                )
            }
        }
    }
}
