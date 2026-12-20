package com.personal.regain.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.time.LocalDate

data class AppLimitConfig(
    val packageName: String,
    val dailyLimitMinutes: Int = 30,
    val alwaysBlocked: Boolean = false
)

class RegainPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("regain_personal_prefs", Context.MODE_PRIVATE)

    // --- Daily Screen Time Goal ---
    var dailyGoalMinutes: Int
        get() = prefs.getInt(KEY_DAILY_GOAL_MINUTES, 180)
        set(value) = prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, value.coerceIn(15, 720)).apply()

    // --- Shorts & Reels Blocker ---
    var blockYouTubeShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_YT_SHORTS, value).apply()

    var blockInstagramReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_REELS, value).apply()

    var blockFacebookReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_FB_REELS, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_FB_REELS, value).apply()

    // --- Focus Mode ---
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

    // --- Streak ---
    var currentStreakDays: Int
        get() = prefs.getInt(KEY_STREAK_DAYS, 0)
        set(value) = prefs.edit().putInt(KEY_STREAK_DAYS, value).apply()

    fun updateStreakIfGoalMet(todayUsageMinutes: Int) {
        val today = LocalDate.now().toString()
        val lastDate = prefs.getString(KEY_LAST_STREAK_DATE, null)
        if (lastDate == today) return

        val yesterday = LocalDate.now().minusDays(1).toString()
        if (todayUsageMinutes <= dailyGoalMinutes) {
            val nextStreak = if (lastDate == yesterday) currentStreakDays + 1 else 1
            prefs.edit()
                .putInt(KEY_STREAK_DAYS, nextStreak)
                .putString(KEY_LAST_STREAK_DATE, today)
                .apply()
        }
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
                    alwaysBlocked = obj.optBoolean("alwaysBlocked", false)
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
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_FB_REELS = "block_fb_reels"
        private const val KEY_FOCUS_ACTIVE = "focus_active"
        private const val KEY_STRICT_FOCUS = "strict_focus"
        private const val KEY_FOCUS_SESSIONS = "focus_sessions"
        private const val KEY_FOCUS_TOTAL_MINUTES = "focus_total_minutes"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_LAST_STREAK_DATE = "last_streak_date"
        private const val KEY_APP_LIMITS = "app_limits_json"
        private const val KEY_TEMP_UNLOCK_PREFIX = "temp_unlock_"
    }
}
