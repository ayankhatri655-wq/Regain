package com.regain.personal.data

import android.content.ContentValues
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RegainRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dbHelper = RegainDbHelper(appContext)
    private val prefs = appContext.getSharedPreferences("regain_prefs", Context.MODE_PRIVATE)
    val aiCoach = AiCoachHelper(appContext)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun getPrefs(): RegainPrefs {
        return RegainPrefs(
            dailyScreenTimeGoalMinutes = prefs.getInt("daily_goal_min", 180),
            productiveModeActive = prefs.getBoolean("productive_mode", false),
            floatingBubbleEnabled = prefs.getBoolean("floating_bubble", false),
            strictModeActive = prefs.getBoolean("strict_mode", false),
            blockYoutubeShorts = prefs.getBoolean("block_yt_shorts", true),
            blockInstagramReels = prefs.getBoolean("block_ig_reels", true),
            blockFacebookReels = prefs.getBoolean("block_fb_reels", true),
            blockSnapchatSpotlight = prefs.getBoolean("block_snap_spotlight", true),
            shortsBlockedCount = prefs.getInt("shorts_blocked_count", 0),
            bedtimeEnabled = prefs.getBoolean("bedtime_enabled", false),
            bedtimeStartHour = prefs.getInt("bedtime_start_hr", 23),
            bedtimeStartMinute = prefs.getInt("bedtime_start_min", 0),
            bedtimeEndHour = prefs.getInt("bedtime_end_hr", 7),
            bedtimeEndMinute = prefs.getInt("bedtime_end_min", 0),
            currentStreakDays = calculateStreak()
        )
    }

    fun updatePrefs(transform: (RegainPrefs) -> RegainPrefs) {
        val next = transform(getPrefs())
        prefs.edit()
            .putInt("daily_goal_min", next.dailyScreenTimeGoalMinutes)
            .putBoolean("productive_mode", next.productiveModeActive)
            .putBoolean("floating_bubble", next.floatingBubbleEnabled)
            .putBoolean("strict_mode", next.strictModeActive)
            .putBoolean("block_yt_shorts", next.blockYoutubeShorts)
            .putBoolean("block_ig_reels", next.blockInstagramReels)
            .putBoolean("block_fb_reels", next.blockFacebookReels)
            .putBoolean("block_snap_spotlight", next.blockSnapchatSpotlight)
            .putInt("shorts_blocked_count", next.shortsBlockedCount)
            .putBoolean("bedtime_enabled", next.bedtimeEnabled)
            .putInt("bedtime_start_hr", next.bedtimeStartHour)
            .putInt("bedtime_start_min", next.bedtimeStartMinute)
            .putInt("bedtime_end_hr", next.bedtimeEndHour)
            .putInt("bedtime_end_min", next.bedtimeEndMinute)
            .apply()
    }

    fun incrementShortsBlocked() {
        val count = prefs.getInt("shorts_blocked_count", 0) + 1
        prefs.edit().putInt("shorts_blocked_count", count).apply()
    }

    fun getAllAppLimits(): Map<String, AppLimitRule> {
        val map = mutableMapOf<String, AppLimitRule>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT package_name, app_name, daily_limit_minutes, is_always_blocked, is_productive_allowed FROM app_limit",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val rule = AppLimitRule(
                    packageName = c.getString(0),
                    appName = c.getString(1),
                    dailyLimitMinutes = c.getInt(2),
                    isAlwaysBlocked = c.getInt(3) == 1,
                    isProductiveAllowed = c.getInt(4) == 1
                )
                map[rule.packageName] = rule
            }
        }
        return map
    }

    fun saveAppLimit(rule: AppLimitRule) {
        val cv = ContentValues().apply {
            put("package_name", rule.packageName)
            put("app_name", rule.appName)
            put("daily_limit_minutes", rule.dailyLimitMinutes)
            put("is_always_blocked", if (rule.isAlwaysBlocked) 1 else 0)
            put("is_productive_allowed", if (rule.isProductiveAllowed) 1 else 0)
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            "app_limit",
            null,
            cv,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getSchedules(): List<FocusSchedule> {
        val list = mutableListOf<FocusSchedule>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, name, start_hour, start_minute, end_hour, end_minute, days_mask, enabled, is_strict FROM focus_schedule ORDER BY id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    FocusSchedule(
                        id = c.getLong(0),
                        name = c.getString(1),
                        startHour = c.getInt(2),
                        startMinute = c.getInt(3),
                        endHour = c.getInt(4),
                        endMinute = c.getInt(5),
                        daysMask = c.getInt(6),
                        enabled = c.getInt(7) == 1,
                        isStrict = c.getInt(8) == 1
                    )
                )
            }
        }
        return list
    }

    fun addSchedule(schedule: FocusSchedule) {
        val cv = ContentValues().apply {
            put("name", schedule.name)
            put("start_hour", schedule.startHour)
            put("start_minute", schedule.startMinute)
            put("end_hour", schedule.endHour)
            put("end_minute", schedule.endMinute)
            put("days_mask", schedule.daysMask)
            put("enabled", if (schedule.enabled) 1 else 0)
            put("is_strict", if (schedule.isStrict) 1 else 0)
        }
        dbHelper.writableDatabase.insert("focus_schedule", null, cv)
    }

    fun toggleSchedule(id: Long, enabled: Boolean) {
        val cv = ContentValues().apply { put("enabled", if (enabled) 1 else 0) }
        dbHelper.writableDatabase.update("focus_schedule", cv, "id = ?", arrayOf(id.toString()))
    }

    fun deleteSchedule(id: Long) {
        dbHelper.writableDatabase.delete("focus_schedule", "id = ?", arrayOf(id.toString()))
    }

    fun isAnyScheduleOrBedtimeActiveNow(): Boolean {
        val p = getPrefs()
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val dayBit = 1 shl (cal.get(Calendar.DAY_OF_WEEK) - 1)

        if (p.bedtimeEnabled) {
            val start = p.bedtimeStartHour * 60 + p.bedtimeStartMinute
            val end = p.bedtimeEndHour * 60 + p.bedtimeEndMinute
            if (isTimeInWindow(nowMinutes, start, end)) return true
        }

        for (s in getSchedules()) {
            if (!s.enabled) continue
            if ((s.daysMask and dayBit) == 0) continue
            val start = s.startHour * 60 + s.startMinute
            val end = s.endHour * 60 + s.endMinute
            if (isTimeInWindow(nowMinutes, start, end)) return true
        }
        return false
    }

    private fun isTimeInWindow(now: Int, start: Int, end: Int): Boolean {
        return if (start <= end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    fun getStudySubjects(): List<StudySubject> {
        val list = mutableListOf<StudySubject>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, subject_name, target_minutes, color_hex FROM daily_study_goal ORDER BY id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(StudySubject(c.getLong(0), c.getString(1), c.getInt(2), c.getLong(3)))
            }
        }
        return list
    }

    fun addStudySubject(name: String, targetMinutes: Int, colorHex: Long) {
        val cv = ContentValues().apply {
            put("subject_name", name)
            put("target_minutes", targetMinutes)
            put("color_hex", colorHex)
        }
        dbHelper.writableDatabase.insert("daily_study_goal", null, cv)
    }

    fun deleteStudySubject(id: Long) {
        dbHelper.writableDatabase.delete("daily_study_goal", "id = ?", arrayOf(id.toString()))
    }

    fun logStudyMinutes(minutes: Int, countSession: Boolean = true) {
        val today = dateFormat.format(Date())
        val existing = getStudyStamp(today)
        val newMinutes = (existing?.minutesStudied ?: 0) + minutes
        val newSessions = (existing?.sessionsCount ?: 0) + if (countSession) 1 else 0
        val cv = ContentValues().apply {
            put("date_str", today)
            put("minutes_studied", newMinutes)
            put("sessions_count", newSessions)
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            "study_stamp",
            null,
            cv,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getStudyStamp(dateStr: String): StudyStamp? {
        dbHelper.readableDatabase.rawQuery(
            "SELECT date_str, minutes_studied, sessions_count FROM study_stamp WHERE date_str = ?",
            arrayOf(dateStr)
        ).use { c ->
            return if (c.moveToFirst()) {
                StudyStamp(c.getString(0), c.getInt(1), c.getInt(2))
            } else null
        }
    }

    fun getLast28DaysStudyStamps(): List<StudyStamp> {
        val result = mutableListOf<StudyStamp>()
        val allMap = mutableMapOf<String, StudyStamp>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT date_str, minutes_studied, sessions_count FROM study_stamp",
            null
        ).use { c ->
            while (c.moveToNext()) {
                allMap[c.getString(0)] = StudyStamp(c.getString(0), c.getInt(1), c.getInt(2))
            }
        }
        val cal = Calendar.getInstance()
        for (offset in 27 downTo 0) {
            val day = Calendar.getInstance().apply {
                timeInMillis = cal.timeInMillis
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dateFormat.format(day.time)
            result.add(allMap[key] ?: StudyStamp(key, 0, 0))
        }
        return result
    }

    fun getTodayStudyMinutes(): Int {
        return getStudyStamp(dateFormat.format(Date()))?.minutesStudied ?: 0
    }

    private fun calculateStreak(): Int {
        var streak = 0
        val cal = Calendar.getInstance()
        for (offset in 0..365) {
            val day = Calendar.getInstance().apply {
                timeInMillis = cal.timeInMillis
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val stamp = getStudyStamp(dateFormat.format(day.time))
            if (stamp != null && stamp.minutesStudied > 0) {
                streak++
            } else if (offset > 0) {
                break
            }
        }
        return streak
    }

    fun shouldBlockPackage(packageName: String, todayMinutes: Int, focusTimerActive: Boolean): String? {
        if (packageName == appContext.packageName) return null
        val rule = getAllAppLimits()[packageName]
        val p = getPrefs()

        if (rule?.isAlwaysBlocked == true) {
            return "Always blocked by you"
        }
        if (rule != null && rule.dailyLimitMinutes > 0 && todayMinutes >= rule.dailyLimitMinutes) {
            return "Daily limit (${rule.dailyLimitMinutes}m) reached"
        }
        if (p.productiveModeActive && rule?.isProductiveAllowed != true) {
            return "Productive Mode is ON"
        }
        if (focusTimerActive && rule?.isProductiveAllowed != true) {
            return "Focus session in progress"
        }
        if (isAnyScheduleOrBedtimeActiveNow() && rule?.isProductiveAllowed != true) {
            return "Focus schedule / Bedtime active"
        }
        return null
    }
}
