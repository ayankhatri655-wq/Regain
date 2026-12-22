package com.regain.personal.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regain.personal.data.RegainRepository
import com.regain.personal.services.MyMonitorService

class BlockOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: ""
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "This app"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Focus guard is active"
        val minutesToday = intent.getIntExtra(EXTRA_MINUTES_TODAY, 0)

        val repo = RegainRepository(this)
        val coachMsg = repo.aiCoach.getRandomCoachMessage("casual")
        val isStrict = repo.getPrefs().strictModeActive

        setContent {
            RegainTheme {
                BlockOverlayScreen(
                    appName = appName,
                    reason = reason,
                    minutesToday = minutesToday,
                    coachMsg = coachMsg,
                    isStrict = isStrict,
                    onCloseApp = { goHome() },
                    onMindfulPause = {
                        MyMonitorService.grantShortGrace(pkg, 60)
                        finish()
                    }
                )
            }
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_pkg"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_MINUTES_TODAY = "extra_minutes"
    }
}

@Composable
private fun BlockOverlayScreen(
    appName: String,
    reason: String,
    minutesToday: Int,
    coachMsg: String,
    isStrict: Boolean,
    onCloseApp: () -> Unit,
    onMindfulPause: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegainColors.Bg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = RegainColors.Mint,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "$appName is paused",
            color = RegainColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "$reason • ${minutesToday}m used today",
            color = RegainColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = RegainColors.Surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "REGA COACH",
                    color = RegainColors.Mint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "\"$coachMsg\"",
                    color = RegainColors.TextPrimary,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onCloseApp,
            colors = ButtonDefaults.buttonColors(
                containerColor = RegainColors.Mint,
                contentColor = RegainColors.Bg
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Close App & Stay Focused", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        if (!isStrict) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onMindfulPause,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Mindful Pass (1 min)", color = RegainColors.TextSecondary)
            }
        }
    }
}
