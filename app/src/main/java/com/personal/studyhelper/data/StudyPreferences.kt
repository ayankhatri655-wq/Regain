package com.personal.studyhelper.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class AppLimitConfig(
    val packageName: String,
    val dailyLimitMinutes: Int = 30,
    val alwaysBlocked: Boolean = false,
    val allowInProductiveMode: Boolean = false
)

data class StudyGoalItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val targetMinutesPerDay: Int = 60,
    val completedMinutesToday: Int = 0
)

class StudyPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("study_helper_prefs", Context.MODE_PRIVATE)

    // --- Daily Goals ---
    var dailyScreenGoalMinutes: Int
        get() = prefs.getInt(KEY_SCREEN_GOAL_MINUTES, 180)
        set(value) = prefs.edit().putInt(KEY_SCREEN_GOAL_MINUTES, value.coerceIn(30, 720)).apply()

    var dailyStudyGoalMinutes: Int
        get() = prefs.getInt(KEY_STUDY_GOAL_MINUTES, 120)
        set(value) = prefs.edit().putInt(KEY_STUDY_GOAL_MINUTES, value.coerceIn(15, 720)).apply()

    // --- Shorts / Reels / Spotlight Blocker ---
    var blockYouTubeShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_YT_SHORTS, value).apply()

    var blockInstagramReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_REELS, value).apply()

    var blockFacebookReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_FB_REELS, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_FB_REELS, value).apply()

    var blockSnapchatSpotlight: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_SNAP_SPOTLIGHT, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_SNAP_SPOTLIGHT, value).apply()

    // --- Productive Mode & Floating Bubble ---
    var isProductiveMode: Boolean
        get() = prefs.getBoolean(KEY_PRODUCTIVE_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_PRODUCTIVE_MODE, value).apply()

    var floatingBubbleEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLOATING_BUBBLE, false)
        set(value) = prefs.edit().putBoolean(KEY_FLOATING_BUBBLE, value).apply()

    // --- Focus Timer State ---
    var isFocusActive: Boolean
        get() = prefs.getBoolean(KEY_FOCUS_ACTIVE, false)
        set(value) = prefs.edit().putBoolean(KEY_FOCUS_ACTIVE, value).apply()

    var strictFocusBlocking: Boolean
        get() = prefs.getBoolean(KEY_STRICT_FOCUS, true)
        set(value) = prefs.edit().putBoolean(KEY_STRICT_FOCUS, value).apply()

    var completedFocusSessions: Int
        get() = prefs.getInt(KEY_FOCUS_SESSIONS, 0)
        set(value) = prefs.edit().putInt(KEY_FOCUS_SESSIONS, value).apply()

    var totalFocusMinutes: Int
        get() = prefs.getInt(KEY_FOCUS_TOTAL_MINUTES, 0)
        set(value) = prefs.edit().putInt(KEY_FOCUS_TOTAL_MINUTES, value).apply()

    // --- Study Calendar & Streak ---
    var currentStreakDays: Int
        get() = prefs.getInt(KEY_STREAK_DAYS, 0)
        set(value) = prefs.edit().putInt(KEY_STREAK_DAYS, value).apply()

    fun getTodayStudyMinutes(): Int {
        val today = LocalDate.now().toString()
        return getStudyCalendar()[today] ?: 0
    }

    fun getStudyCalendar(): Map<String, Int> {
        val raw = prefs.getString(KEY_STUDY_CALENDAR, "{}") ?: "{}"
        val result = mutableMapOf<String, Int>()
        runCatching {
            val json = JSONObject(raw)
            val keys = json.keys()
            while (keys.hasNext()) {
                val date = keys.next()
                result[date] = json.optInt(date, 0)
            }
        }
        return result
    }

    fun logStudyMinutes(minutes: Int, goalId: String? = null) {
        if (minutes <= 0) return
        val today = LocalDate.now().toString()
        val calendar = getStudyCalendar().toMutableMap()
        val updatedToday = (calendar[today] ?: 0) + minutes
        calendar[today] = updatedToday

        val json = JSONObject()
        calendar.forEach { (date, mins) -> json.put(date, mins) }
        prefs.edit().putString(KEY_STUDY_CALENDAR, json.toString()).apply()

        if (goalId != null) {
            val goals = getStudyGoals().map { goal ->
                if (goal.id == goalId) {
                    goal.copy(completedMinutesToday = goal.completedMinutesToday + minutes)
                } else {
                    goal
                }
            }
            saveStudyGoals(goals)
        }

        updateStudyStreak(updatedToday)
    }

    private fun updateStudyStreak(todayStudyMinutes: Int) {
        val today = LocalDate.now().toString()
        val lastDate = prefs.getString(KEY_LAST_STREAK_DATE, null)
        if (lastDate == today) return

        val yesterday = LocalDate.now().minusDays(1).toString()
        if (todayStudyMinutes >= dailyStudyGoalMinutes || todayStudyMinutes >= 15) {
            val nextStreak = if (lastDate == yesterday) currentStreakDays + 1 else 1
            prefs.edit()
                .putInt(KEY_STREAK_DAYS, nextStreak)
                .putString(KEY_LAST_STREAK_DATE, today)
                .apply()
        }
    }

    // --- Study Goals / Subjects ---
    fun getStudyGoals(): List<StudyGoalItem> {
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_GOALS_DATE, today)
        val shouldResetDaily = savedDate != today

        val raw = prefs.getString(KEY_STUDY_GOALS, "[]") ?: "[]"
        val list = mutableListOf<StudyGoalItem>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    StudyGoalItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        targetMinutesPerDay = obj.optInt("target", 60),
                        completedMinutesToday = if (shouldResetDaily) 0 else obj.optInt("completed", 0)
                    )
                )
            }
        }
        if (shouldResetDaily) {
            prefs.edit().putString(KEY_GOALS_DATE, today).apply()
            saveStudyGoals(list)
        }
        return list
    }

    fun addStudyGoal(title: String, targetMinutesPerDay: Int) {
        val list = getStudyGoals().toMutableList()
        list.add(StudyGoalItem(title = title.trim(), targetMinutesPerDay = targetMinutesPerDay))
        saveStudyGoals(list)
    }

    fun removeStudyGoal(id: String) {
        val list = getStudyGoals().filterNot { it.id == id }
        saveStudyGoals(list)
    }

    private fun saveStudyGoals(goals: List<StudyGoalItem>) {
        val arr = JSONArray()
        goals.forEach { goal ->
            arr.put(
                JSONObject().apply {
                    put("id", goal.id)
                    put("title", goal.title)
                    put("target", goal.targetMinutesPerDay)
                    put("completed", goal.completedMinutesToday)
                }
            )
        }
        prefs.edit()
            .putString(KEY_STUDY_GOALS, arr.toString())
            .putString(KEY_GOALS_DATE, LocalDate.now().toString())
            .apply()
    }

    // --- App Limits & Blocklist ---
    fun getAppLimits(): Map<String, AppLimitConfig> {
        val raw = prefs.getString(KEY_APP_LIMITS, "{}") ?: "{}"
        val result = mutableMapOf<String, AppLimitConfig>()
        runCatching {
            val json = JSONObject(raw)
            val keys = json.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val obj = json.getJSONObject(pkg)
                result[pkg] = AppLimitConfig(
                    packageName = pkg,
                    dailyLimitMinutes = obj.optInt("limit", 30),
                    alwaysBlocked = obj.optBoolean("alwaysBlocked", false),
                    allowInProductiveMode = obj.optBoolean("allowProductive", false)
                )
            }
        }
        return result
    }

    fun setAppLimit(config: AppLimitConfig) {
        val current = getAppLimits().toMutableMap()
        current[config.packageName] = config
        saveAppLimits(current)
    }

    fun removeAppLimit(packageName: String) {
        val current = getAppLimits().toMutableMap()
        current.remove(packageName)
        saveAppLimits(current)
    }

    private fun saveAppLimits(map: Map<String, AppLimitConfig>) {
        val json = JSONObject()
        map.forEach { (pkg, cfg) ->
            val obj = JSONObject().apply {
                put("limit", cfg.dailyLimitMinutes)
                put("alwaysBlocked", cfg.alwaysBlocked)
                put("allowProductive", cfg.allowInProductiveMode)
            }
            json.put(pkg, obj)
        }
        prefs.edit().putString(KEY_APP_LIMITS, json.toString()).apply()
    }

    // --- Temporary 5-minute Emergency Unlock ---
    fun grantTemporaryUnlock(packageName: String, durationMinutes: Int = 5) {
        val expiry = System.currentTimeMillis() + durationMinutes * 60_000L
        prefs.edit().putLong(KEY_TEMP_UNLOCK_PREFIX + packageName, expiry).apply()
    }

    fun isTemporarilyUnlocked(packageName: String): Boolean {
        val expiry = prefs.getLong(KEY_TEMP_UNLOCK_PREFIX + packageName, 0L)
        return System.currentTimeMillis() < expiry
    }

    companion object {
        private const val KEY_SCREEN_GOAL_MINUTES = "screen_goal_minutes"
        private const val KEY_STUDY_GOAL_MINUTES = "study_goal_minutes"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_FB_REELS = "block_fb_reels"
        private const val KEY_BLOCK_SNAP_SPOTLIGHT = "block_snap_spotlight"
        private const val KEY_PRODUCTIVE_MODE = "productive_mode"
        private const val KEY_FLOATING_BUBBLE = "floating_bubble"
        private const val KEY_FOCUS_ACTIVE = "focus_active"
        private const val KEY_STRICT_FOCUS = "strict_focus"
        private const val KEY_FOCUS_SESSIONS = "focus_sessions"
        private const val KEY_FOCUS_TOTAL_MINUTES = "focus_total_minutes"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_LAST_STREAK_DATE = "last_streak_date"
        private const val KEY_STUDY_CALENDAR = "study_calendar_json"
        private const val KEY_STUDY_GOALS = "study_goals_json"
        private const val KEY_GOALS_DATE = "study_goals_date"
        private const val KEY_APP_LIMITS = "app_limits_json"
        private const val KEY_TEMP_UNLOCK_PREFIX = "temp_unlock_"
    }
}
