package com.regain.personal.data

data class AppLimitRule(
    val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int, // 0 = no limit
    val isAlwaysBlocked: Boolean,
    val isProductiveAllowed: Boolean
)

data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val minutesToday: Int,
    val limitMinutes: Int = 0,
    val isAlwaysBlocked: Boolean = false,
    val isProductiveAllowed: Boolean = false
)

data class FocusSchedule(
    val id: Long = 0,
    val name: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int = 127, // all 7 days bitmask
    val enabled: Boolean = true,
    val isStrict: Boolean = false
)

data class StudySubject(
    val id: Long = 0,
    val name: String,
    val targetMinutes: Int,
    val colorHex: Long
)

data class StudyStamp(
    val dateStr: String, // yyyy-MM-dd
    val minutesStudied: Int,
    val sessionsCount: Int
)

data class DailyUsagePoint(
    val dayLabel: String,
    val minutes: Int
)

data class RegainPrefs(
    val dailyScreenTimeGoalMinutes: Int = 180,
    val productiveModeActive: Boolean = false,
    val floatingBubbleEnabled: Boolean = false,
    val strictModeActive: Boolean = false,
    val blockYoutubeShorts: Boolean = true,
    val blockInstagramReels: Boolean = true,
    val blockFacebookReels: Boolean = true,
    val blockSnapchatSpotlight: Boolean = true,
    val shortsBlockedCount: Int = 0,
    val bedtimeEnabled: Boolean = false,
    val bedtimeStartHour: Int = 23,
    val bedtimeStartMinute: Int = 0,
    val bedtimeEndHour: Int = 7,
    val bedtimeEndMinute: Int = 0,
    val currentStreakDays: Int = 0
)

data class FocusTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isBreak: Boolean = false,
    val isStrict: Boolean = false,
    val label: String = "Deep Focus",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60
)
