package com.cadence.focus.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

object CadenceRepository {
    private const val PREFS_NAME = "cadence_prefs"
    private const val KEY_SUBJECTS = "subjects"
    private const val KEY_TASKS = "tasks"
    private const val KEY_EXAMS = "exams"
    private const val KEY_LIMITS = "app_limits"
    private const val KEY_SCHEDULES = "schedules"
    private const val KEY_SHORTS_SHIELD = "shorts_shield"
    private const val KEY_DAILY_GOAL = "daily_goal_minutes"
    private const val KEY_TODAY_FOCUS_MIN = "today_focus_minutes"
    private const val KEY_STREAK_DAYS = "streak_days"
    private const val KEY_PAUSES_SAVED = "pauses_saved"
    private const val KEY_LAST_ACTIVE_DATE = "last_active_date"

    private lateinit var prefs: SharedPreferences
    private val snoozeUntilMap = mutableMapOf<String, Long>()

    val defaultPresets = listOf(
        FocusPreset("Pomodoro", 25, 5, "Classic 25m sprint + 5m reset"),
        FocusPreset("Deep Study", 50, 10, "Sustained problem-solving block"),
        FocusPreset("Exam Sprint", 90, 15, "Full mock-exam stamina session"),
        FocusPreset("Quick Review", 15, 3, "Flashcards & active recall")
    )

    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()

    private val _subjects = MutableStateFlow<List<StudySubject>>(emptyList())
    val subjects: StateFlow<List<StudySubject>> = _subjects.asStateFlow()

    private val _tasks = MutableStateFlow<List<StudyTask>>(emptyList())
    val tasks: StateFlow<List<StudyTask>> = _tasks.asStateFlow()

    private val _exams = MutableStateFlow<List<ExamCountdown>>(emptyList())
    val exams: StateFlow<List<ExamCountdown>> = _exams.asStateFlow()

    private val _appLimits = MutableStateFlow<Map<String, AppLimitRule>>(emptyMap())
    val appLimits: StateFlow<Map<String, AppLimitRule>> = _appLimits.asStateFlow()

    private val _schedules = MutableStateFlow<List<FocusSchedule>>(emptyList())
    val schedules: StateFlow<List<FocusSchedule>> = _schedules.asStateFlow()

    private val _shortsShieldEnabled = MutableStateFlow(true)
    val shortsShieldEnabled: StateFlow<Boolean> = _shortsShieldEnabled.asStateFlow()

    private val _dailyGoalMinutes = MutableStateFlow(120)
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    private val _todayFocusMinutes = MutableStateFlow(0)
    val todayFocusMinutes: StateFlow<Int> = _todayFocusMinutes.asStateFlow()

    private val _streakDays = MutableStateFlow(1)
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _pausesSaved = MutableStateFlow(0)
    val pausesSaved: StateFlow<Int> = _pausesSaved.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        rolloverDayIfNeeded()
        loadAll()
    }

    private fun rolloverDayIfNeeded() {
        val today = LocalDate.now().toString()
        val last = prefs.getString(KEY_LAST_ACTIVE_DATE, null)
        if (last != today) {
            if (last != null) {
                val yesterdayFocus = prefs.getInt(KEY_TODAY_FOCUS_MIN, 0)
                val currentStreak = prefs.getInt(KEY_STREAK_DAYS, 1)
                prefs.edit()
                    .putInt(KEY_STREAK_DAYS, if (yesterdayFocus > 0) currentStreak + 1 else 1)
                    .putInt(KEY_TODAY_FOCUS_MIN, 0)
                    .putString(KEY_LAST_ACTIVE_DATE, today)
                    .apply()
            } else {
                prefs.edit().putString(KEY_LAST_ACTIVE_DATE, today).apply()
            }
        }
    }

    private fun loadAll() {
        _shortsShieldEnabled.value = prefs.getBoolean(KEY_SHORTS_SHIELD, true)
        _dailyGoalMinutes.value = prefs.getInt(KEY_DAILY_GOAL, 120)
        _todayFocusMinutes.value = prefs.getInt(KEY_TODAY_FOCUS_MIN, 0)
        _streakDays.value = prefs.getInt(KEY_STREAK_DAYS, 1)
        _pausesSaved.value = prefs.getInt(KEY_PAUSES_SAVED, 0)

        _subjects.value = loadSubjects()
        _tasks.value = loadTasks()
        _exams.value = loadExams()
        _appLimits.value = loadLimits()
        _schedules.value = loadSchedules()
    }

    fun updateTimerState(transform: (FocusTimerState) -> FocusTimerState) {
        _timerState.value = transform(_timerState.value)
    }

    fun recordCompletedFocusMinutes(minutes: Int, subjectId: String) {
        if (minutes <= 0) return
        val newToday = _todayFocusMinutes.value + minutes
        _todayFocusMinutes.value = newToday
        prefs.edit().putInt(KEY_TODAY_FOCUS_MIN, newToday).apply()

        val updatedSubjects = _subjects.value.map {
            if (it.id == subjectId) it.copy(totalMinutes = it.totalMinutes + minutes) else it
        }
        _subjects.value = updatedSubjects
        saveSubjects(updatedSubjects)
    }

    fun setDailyGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 600)
        _dailyGoalMinutes.value = clamped
        prefs.edit().putInt(KEY_DAILY_GOAL, clamped).apply()
    }

    fun setShortsShield(enabled: Boolean) {
        _shortsShieldEnabled.value = enabled
        prefs.edit().putBoolean(KEY_SHORTS_SHIELD, enabled).apply()
    }

    fun incrementPausesSaved() {
        val next = _pausesSaved.value + 1
        _pausesSaved.value = next
        prefs.edit().putInt(KEY_PAUSES_SAVED, next).apply()
    }

    fun snoozePackage(packageName: String, minutes: Int = 5) {
        snoozeUntilMap[packageName] = System.currentTimeMillis() + minutes * 60_000L
    }

    fun isPackageSnoozed(packageName: String): Boolean {
        val until = snoozeUntilMap[packageName] ?: return false
        return System.currentTimeMillis() < until
    }

    fun isAnyScheduleBlockingNow(): FocusSchedule? {
        val now = LocalTime.now()
        val nowMins = now.hour * 60 + now.minute
        return _schedules.value.firstOrNull { schedule ->
            if (!schedule.enabled) return@firstOrNull false
            val start = schedule.startHour * 60 + schedule.startMinute
            val end = schedule.endHour * 60 + schedule.endMinute
            if (start <= end) {
                nowMins in start..end
            } else {
                nowMins >= start || nowMins <= end
            }
        }
    }

    fun addSubject(name: String, colorHex: Long = 0xFF2DD4BF) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val next = _subjects.value + StudySubject(UUID.randomUUID().toString(), clean, colorHex, 0)
        _subjects.value = next
        saveSubjects(next)
    }

    fun addTask(title: String, subjectId: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val next = listOf(StudyTask(UUID.randomUUID().toString(), clean, subjectId, false)) + _tasks.value
        _tasks.value = next
        saveTasks(next)
    }

    fun toggleTask(taskId: String) {
        val next = _tasks.value.map { if (it.id == taskId) it.copy(completed = !it.completed) else it }
        _tasks.value = next
        saveTasks(next)
    }

    fun deleteTask(taskId: String) {
        val next = _tasks.value.filterNot { it.id == taskId }
        _tasks.value = next
        saveTasks(next)
    }

    fun addExam(title: String, subjectName: String, daysRemaining: Int) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val next = _exams.value + ExamCountdown(
            id = UUID.randomUUID().toString(),
            title = clean,
            subjectName = subjectName.ifBlank { "General" },
            daysRemaining = daysRemaining.coerceIn(0, 365)
        )
        _exams.value = next
        saveExams(next)
    }

    fun deleteExam(id: String) {
        val next = _exams.value.filterNot { it.id == id }
        _exams.value = next
        saveExams(next)
    }

    fun upsertAppLimit(rule: AppLimitRule) {
        val map = _appLimits.value.toMutableMap()
        if (rule.dailyLimitMinutes <= 0 && !rule.alwaysBlocked && !rule.blockDuringFocus) {
            map.remove(rule.packageName)
        } else {
            map[rule.packageName] = rule
        }
        _appLimits.value = map
        saveLimits(map.values.toList())
    }

    fun toggleSchedule(scheduleId: String) {
        val next = _schedules.value.map {
            if (it.id == scheduleId) it.copy(enabled = !it.enabled) else it
        }
        _schedules.value = next
        saveSchedules(next)
    }

    fun addSchedule(name: String, startHour: Int, startMinute: Int, endHour: Int, endMinute: Int, subtitle: String) {
        val next = _schedules.value + FocusSchedule(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "Study Block" },
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            enabled = true,
            subtitle = subtitle
        )
        _schedules.value = next
        saveSchedules(next)
    }

    private fun loadSubjects(): List<StudySubject> {
        val raw = prefs.getString(KEY_SUBJECTS, null)
        if (raw == null) {
            val defaults = listOf(
                StudySubject("cs", "Computer Science", 0xFF2DD4BF, 0),
                StudySubject("math", "Mathematics", 0xFF60A5FA, 0),
                StudySubject("bio", "Science & Biology", 0xFFA78BFA, 0),
                StudySubject("read", "Reading & Notes", 0xFFF59E0B, 0)
            )
            saveSubjects(defaults)
            return defaults
        }
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            StudySubject(
                id = o.getString("id"),
                name = o.getString("name"),
                colorHex = o.getLong("colorHex"),
                totalMinutes = o.optInt("totalMinutes", 0)
            )
        }
    }

    private fun saveSubjects(list: List<StudySubject>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("colorHex", it.colorHex)
                put("totalMinutes", it.totalMinutes)
            })
        }
        prefs.edit().putString(KEY_SUBJECTS, arr.toString()).apply()
    }

    private fun loadTasks(): List<StudyTask> {
        val raw = prefs.getString(KEY_TASKS, null) ?: return listOf(
            StudyTask("t1", "Review lecture notes & summarize key concepts", "cs", false),
            StudyTask("t2", "Complete 10 practice problems without phone", "math", false)
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            StudyTask(
                id = o.getString("id"),
                title = o.getString("title"),
                subjectId = o.getString("subjectId"),
                completed = o.optBoolean("completed", false)
            )
        }
    }

    private fun saveTasks(list: List<StudyTask>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("subjectId", it.subjectId)
                put("completed", it.completed)
            })
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply()
    }

    private fun loadExams(): List<ExamCountdown> {
        val raw = prefs.getString(KEY_EXAMS, null) ?: return listOf(
            ExamCountdown("e1", "Midterm Exam", "Computer Science", 14)
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ExamCountdown(
                id = o.getString("id"),
                title = o.getString("title"),
                subjectName = o.getString("subjectName"),
                daysRemaining = o.getInt("daysRemaining")
            )
        }
    }

    private fun saveExams(list: List<ExamCountdown>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("subjectName", it.subjectName)
                put("daysRemaining", it.daysRemaining)
            })
        }
        prefs.edit().putString(KEY_EXAMS, arr.toString()).apply()
    }

    private fun loadLimits(): Map<String, AppLimitRule> {
        val raw = prefs.getString(KEY_LIMITS, null) ?: return emptyMap()
        val arr = JSONArray(raw)
        val map = mutableMapOf<String, AppLimitRule>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val rule = AppLimitRule(
                packageName = o.getString("packageName"),
                appName = o.getString("appName"),
                dailyLimitMinutes = o.getInt("dailyLimitMinutes"),
                blockDuringFocus = o.optBoolean("blockDuringFocus", true),
                alwaysBlocked = o.optBoolean("alwaysBlocked", false)
            )
            map[rule.packageName] = rule
        }
        return map
    }

    private fun saveLimits(list: List<AppLimitRule>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("packageName", it.packageName)
                put("appName", it.appName)
                put("dailyLimitMinutes", it.dailyLimitMinutes)
                put("blockDuringFocus", it.blockDuringFocus)
                put("alwaysBlocked", it.alwaysBlocked)
            })
        }
        prefs.edit().putString(KEY_LIMITS, arr.toString()).apply()
    }

    private fun loadSchedules(): List<FocusSchedule> {
        val raw = prefs.getString(KEY_SCHEDULES, null)
        if (raw == null) {
            val defaults = listOf(
                FocusSchedule("s1", "Morning Study Block", 8, 0, 11, 30, false, "Pauses social apps during morning classes"),
                FocusSchedule("s2", "Evening Deep Work", 18, 0, 21, 0, false, "Distraction-free homework & revision hours"),
                FocusSchedule("s3", "Bedtime Wind-Down", 22, 30, 6, 30, false, "Protects sleep quality before exams")
            )
            saveSchedules(defaults)
            return defaults
        }
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            FocusSchedule(
                id = o.getString("id"),
                name = o.getString("name"),
                startHour = o.getInt("startHour"),
                startMinute = o.getInt("startMinute"),
                endHour = o.getInt("endHour"),
                endMinute = o.getInt("endMinute"),
                enabled = o.getBoolean("enabled"),
                subtitle = o.optString("subtitle", "")
            )
        }
    }

    private fun saveSchedules(list: List<FocusSchedule>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("startHour", it.startHour)
                put("startMinute", it.startMinute)
                put("endHour", it.endHour)
                put("endMinute", it.endMinute)
                put("enabled", it.enabled)
                put("subtitle", it.subtitle)
            })
        }
        prefs.edit().putString(KEY_SCHEDULES, arr.toString()).apply()
    }
}
