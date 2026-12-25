package com.cadence.focus

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.cadence.focus.data.AppUsageInfo
import com.cadence.focus.data.CadenceRepository
import com.cadence.focus.data.DailyDayBar
import com.cadence.focus.data.PermissionStatus
import com.cadence.focus.service.FocusTimerService
import com.cadence.focus.ui.screens.DashboardScreen
import com.cadence.focus.ui.screens.FocusScreen
import com.cadence.focus.ui.screens.LimitsScreen
import com.cadence.focus.ui.screens.SchedulesScreen
import com.cadence.focus.ui.theme.CadenceBg
import com.cadence.focus.ui.theme.CadenceCard
import com.cadence.focus.ui.theme.CadenceSurface
import com.cadence.focus.ui.theme.CadenceTeal
import com.cadence.focus.ui.theme.CadenceTextPrimary
import com.cadence.focus.ui.theme.CadenceTextSecondary
import com.cadence.focus.ui.theme.CadenceTheme
import com.cadence.focus.util.UsageStatsHelper
import com.bgs.updater.AppUpdateManager
import com.bgs.updater.UpdateConfig

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CadenceRepository.init(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        AppUpdateManager.checkOnFreshLaunch(
            this,
            this,
            UpdateConfig("ayankhatri655-wq", "Regain", "Cadence")
        )

        setContent {
            CadenceTheme {
                CadenceMainShell(
                    onOpenUsageSettings = {
                        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                    onOpenOverlaySettings = {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                        )
                    },
                    onOpenAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onStartFocusService = { mins, preset, subjId, subjName, strict, intention ->
                        FocusTimerService.start(
                            context = this,
                            minutes = mins,
                            presetName = preset,
                            subjectId = subjId,
                            subjectName = subjName,
                            strictMode = strict,
                            intention = intention
                        )
                    },
                    onPauseFocusService = {
                        FocusTimerService.sendAction(this, FocusTimerService.ACTION_PAUSE)
                    },
                    onResumeFocusService = {
                        FocusTimerService.sendAction(this, FocusTimerService.ACTION_RESUME)
                    },
                    onStopFocusService = {
                        FocusTimerService.sendAction(this, FocusTimerService.ACTION_STOP)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadenceMainShell(
    onOpenUsageSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onStartFocusService: (Int, String, String, String, Boolean, String) -> Unit,
    onPauseFocusService: () -> Unit,
    onResumeFocusService: () -> Unit,
    onStopFocusService: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var permissions by remember { mutableStateOf(PermissionStatus()) }
    var todayUsage by remember { mutableStateOf<List<AppUsageInfo>>(emptyList()) }
    var installedApps by remember { mutableStateOf<List<AppUsageInfo>>(emptyList()) }
    var weeklyBars by remember { mutableStateOf<List<DailyDayBar>>(emptyList()) }

    val timerState by CadenceRepository.timerState.collectAsState()
    val subjects by CadenceRepository.subjects.collectAsState()
    val tasks by CadenceRepository.tasks.collectAsState()
    val exams by CadenceRepository.exams.collectAsState()
    val appLimits by CadenceRepository.appLimits.collectAsState()
    val schedules by CadenceRepository.schedules.collectAsState()
    val shortsShield by CadenceRepository.shortsShieldEnabled.collectAsState()
    val dailyGoal by CadenceRepository.dailyGoalMinutes.collectAsState()
    val todayFocus by CadenceRepository.todayFocusMinutes.collectAsState()
    val streakDays by CadenceRepository.streakDays.collectAsState()
    val pausesSaved by CadenceRepository.pausesSaved.collectAsState()

    fun refreshDeviceData() {
        permissions = UsageStatsHelper.getPermissionStatus(context)
        todayUsage = UsageStatsHelper.getTodayAppUsage(context)
        installedApps = UsageStatsHelper.getInstalledLaunchableApps(context)
        weeklyBars = UsageStatsHelper.get7DayScreenTime(context, todayFocus)
    }

    DisposableEffect(lifecycleOwner, todayFocus) {
        refreshDeviceData()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDeviceData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = CadenceBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CadenceBg),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CadenceSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "Cadence Logo",
                                tint = androidx.compose.ui.graphics.Color.Unspecified,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Cadence",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CadenceTextPrimary
                        )
                    }
                },
                actions = {
                    if (timerState.isRunning) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CadenceTeal.copy(alpha = 0.18f),
                            modifier = Modifier.padding(end = 12.dp),
                            onClick = { selectedTab = 1 }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = CadenceTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = UsageStatsHelper.formatSeconds(timerState.remainingSeconds),
                                    color = CadenceTeal,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CadenceSurface) {
                val items = listOf(
                    "Today" to Icons.Rounded.Home,
                    "Focus" to Icons.Rounded.Timer,
                    "Limits" to Icons.Rounded.Shield,
                    "Schedules" to Icons.Rounded.Schedule
                )
                items.forEachIndexed { index, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CadenceTeal,
                            selectedTextColor = CadenceTeal,
                            indicatorColor = CadenceCard,
                            unselectedIconColor = CadenceTextSecondary,
                            unselectedTextColor = CadenceTextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    todayFocusMinutes = todayFocus,
                    dailyGoalMinutes = dailyGoal,
                    streakDays = streakDays,
                    pausesSaved = pausesSaved,
                    permissions = permissions,
                    todayUsage = todayUsage,
                    weeklyBars = weeklyBars,
                    onGrantUsageAccess = onOpenUsageSettings,
                    onGrantOverlay = onOpenOverlaySettings,
                    onGrantAccessibility = onOpenAccessibilitySettings,
                    onQuickStartFocus = { mins, preset ->
                        val firstSubj = subjects.firstOrNull()
                        onStartFocusService(
                            mins,
                            preset,
                            firstSubj?.id ?: "cs",
                            firstSubj?.name ?: "Computer Science",
                            true,
                            ""
                        )
                        selectedTab = 1
                    },
                    onNavigateToLimits = { selectedTab = 2 }
                )

                1 -> FocusScreen(
                    timerState = timerState,
                    subjects = subjects,
                    tasks = tasks,
                    exams = exams,
                    onStartTimer = onStartFocusService,
                    onPauseTimer = onPauseFocusService,
                    onResumeTimer = onResumeFocusService,
                    onStopTimer = onStopFocusService,
                    onAddSubject = { CadenceRepository.addSubject(it) },
                    onAddTask = { title, subjId -> CadenceRepository.addTask(title, subjId) },
                    onToggleTask = { CadenceRepository.toggleTask(it) },
                    onDeleteTask = { CadenceRepository.deleteTask(it) },
                    onAddExam = { title, subj, days -> CadenceRepository.addExam(title, subj, days) },
                    onDeleteExam = { CadenceRepository.deleteExam(it) }
                )

                2 -> LimitsScreen(
                    installedApps = installedApps,
                    appLimits = appLimits,
                    shortsShieldEnabled = shortsShield,
                    accessibilityEnabled = permissions.accessibilityEnabled,
                    onToggleShortsShield = { CadenceRepository.setShortsShield(it) },
                    onSaveLimit = { CadenceRepository.upsertAppLimit(it) },
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings
                )

                3 -> SchedulesScreen(
                    schedules = schedules,
                    subjects = subjects,
                    dailyGoalMinutes = dailyGoal,
                    pausesSaved = pausesSaved,
                    onToggleSchedule = { CadenceRepository.toggleSchedule(it) },
                    onAddSchedule = { name, sH, sM, eH, eM, sub ->
                        CadenceRepository.addSchedule(name, sH, sM, eH, eM, sub)
                    },
                    onUpdateDailyGoal = { CadenceRepository.setDailyGoalMinutes(it) }
                )
            }
        }
    }
}
