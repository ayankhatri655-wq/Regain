package com.cadence.focus.data

data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val usageMinutesToday: Int,
    val isDistractingDefault: Boolean = false
)

data class AppLimitRule(
    val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int, // 0 means no daily minute cap
    val blockDuringFocus: Boolean = true,
    val alwaysBlocked: Boolean = false
)

data class StudySubject(
    val id: String,
    val name: String,
    val colorHex: Long,
    val totalMinutes: Int = 0
)

data class StudyTask(
    val id: String,
    val title: String,
    val subjectId: String,
    val completed: Boolean = false
)

data class ExamCountdown(
    val id: String,
    val title: String,
    val subjectName: String,
    val daysRemaining: Int
)

data class FocusSchedule(
    val id: String,
    val name: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val enabled: Boolean,
    val subtitle: String
)

data class FocusPreset(
    val name: String,
    val focusMinutes: Int,
    val breakMinutes: Int,
    val description: String
)

data class FocusTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isBreak: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val presetName: String = "Pomodoro",
    val subjectId: String = "cs",
    val subjectName: String = "Computer Science",
    val strictMode: Boolean = true,
    val intention: String = ""
)

data class DailyDayBar(
    val label: String,
    val screenMinutes: Int,
    val focusMinutes: Int
)

data class PermissionStatus(
    val usageStatsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false
)
