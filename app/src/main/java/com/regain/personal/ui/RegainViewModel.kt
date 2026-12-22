package com.regain.personal.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.regain.personal.data.AppLimitRule
import com.regain.personal.data.AppUsageInfo
import com.regain.personal.data.DailyUsagePoint
import com.regain.personal.data.FocusSchedule
import com.regain.personal.data.RegainPrefs
import com.regain.personal.data.RegainRepository
import com.regain.personal.data.StudyStamp
import com.regain.personal.data.StudySubject
import com.regain.personal.data.UsageStatsHelper
import com.regain.personal.services.FocusTimerService
import com.regain.personal.services.MyMonitorInAppBlockService
import com.regain.personal.services.MyMonitorService
import com.regain.personal.services.PMFloatingBubbleService
import com.regain.personal.widget.RegainStreakWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RegainUiState(
    val prefs: RegainPrefs = RegainPrefs(),
    val coachQuote: String = "",
    val totalMinutesToday: Int = 0,
    val unlocksToday: Int = 0,
    val todayStudyMinutes: Int = 0,
    val apps: List<AppUsageInfo> = emptyList(),
    val schedules: List<FocusSchedule> = emptyList(),
    val subjects: List<StudySubject> = emptyList(),
    val studyStamps28d: List<StudyStamp> = emptyList(),
    val weeklyScreenTime: List<DailyUsagePoint> = emptyList(),
    val hasUsagePermission: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasAccessibilityPermission: Boolean = false,
    val isLoading: Boolean = true
)

class RegainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = RegainRepository(application)
    private val _ui = MutableStateFlow(RegainUiState())
    val ui = _ui.asStateFlow()
    val timerState = FocusTimerService.state

    init {
        refresh()
    }

    fun refresh() {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = repo.getPrefs()
            val hasUsage = UsageStatsHelper.hasUsageStatsPermission(ctx)
            val hasOverlay = Settings.canDrawOverlays(ctx)
            val hasAcc = isAccessibilityEnabled(ctx)

            val usageMap = if (hasUsage) UsageStatsHelper.getTodayUsageByPackage(ctx) else emptyMap()
            val rules = repo.getAllAppLimits()
            val launchables = UsageStatsHelper.getLaunchableApps(ctx)

            val mergedApps = launchables.map { (pkg, label) ->
                val rule = rules[pkg]
                AppUsageInfo(
                    packageName = pkg,
                    appName = label,
                    minutesToday = usageMap[pkg] ?: 0,
                    limitMinutes = rule?.dailyLimitMinutes ?: 0,
                    isAlwaysBlocked = rule?.isAlwaysBlocked ?: false,
                    isProductiveAllowed = rule?.isProductiveAllowed ?: false
                )
            }.sortedWith(
                compareByDescending<AppUsageInfo> { it.isAlwaysBlocked || it.limitMinutes > 0 }
                    .thenByDescending { it.minutesToday }
                    .thenBy { it.appName.lowercase() }
            )

            val totalMin = usageMap.values.sum()
            val unlocks = if (hasUsage) UsageStatsHelper.getTodayUnlockCount(ctx) else 0
            val quote = repo.aiCoach.getRandomCoachMessage("encouragement")

            _ui.value = RegainUiState(
                prefs = prefs,
                coachQuote = quote,
                totalMinutesToday = totalMin,
                unlocksToday = unlocks,
                todayStudyMinutes = repo.getTodayStudyMinutes(),
                apps = mergedApps,
                schedules = repo.getSchedules(),
                subjects = repo.getStudySubjects(),
                studyStamps28d = repo.getLast28DaysStudyStamps(),
                weeklyScreenTime = UsageStatsHelper.getLast7DaysScreenTime(ctx),
                hasUsagePermission = hasUsage,
                hasOverlayPermission = hasOverlay,
                hasAccessibilityPermission = hasAcc,
                isLoading = false
            )

            if (hasUsage) {
                MyMonitorService.start(ctx)
            }
            RegainStreakWidgetProvider.updateAll(ctx)
        }
    }

    fun newCoachQuote() {
        viewModelScope.launch(Dispatchers.IO) {
            val quote = repo.aiCoach.getRandomCoachMessage()
            _ui.value = _ui.value.copy(coachQuote = quote)
        }
    }

    fun toggleProductiveMode() {
        repo.updatePrefs { it.copy(productiveModeActive = !it.productiveModeActive) }
        refresh()
    }

    fun toggleFloatingBubble() {
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) return
        var next = false
        repo.updatePrefs {
            next = !it.floatingBubbleEnabled
            it.copy(floatingBubbleEnabled = next)
        }
        if (next) PMFloatingBubbleService.start(ctx) else PMFloatingBubbleService.stop(ctx)
        refresh()
    }

    fun toggleStrictMode() {
        repo.updatePrefs { it.copy(strictModeActive = !it.strictModeActive) }
        refresh()
    }

    fun setDailyGoal(minutes: Int) {
        repo.updatePrefs { it.copy(dailyScreenTimeGoalMinutes = minutes.coerceIn(30, 720)) }
        refresh()
    }

    fun updateShortsGuard(yt: Boolean, ig: Boolean, fb: Boolean, snap: Boolean) {
        repo.updatePrefs {
            it.copy(
                blockYoutubeShorts = yt,
                blockInstagramReels = ig,
                blockFacebookReels = fb,
                blockSnapchatSpotlight = snap
            )
        }
        refresh()
    }

    fun saveAppRule(rule: AppLimitRule) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveAppLimit(rule)
            refresh()
        }
    }

    fun addSchedule(name: String, startH: Int, startM: Int, endH: Int, endM: Int, strict: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.addSchedule(
                FocusSchedule(
                    name = name.ifBlank { "Focus Block" },
                    startHour = startH,
                    startMinute = startM,
                    endHour = endH,
                    endMinute = endM,
                    enabled = true,
                    isStrict = strict
                )
            )
            refresh()
        }
    }

    fun toggleSchedule(id: Long, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.toggleSchedule(id, enabled)
            refresh()
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteSchedule(id)
            refresh()
        }
    }

    fun updateBedtime(enabled: Boolean, startH: Int, startM: Int, endH: Int, endM: Int) {
        repo.updatePrefs {
            it.copy(
                bedtimeEnabled = enabled,
                bedtimeStartHour = startH,
                bedtimeStartMinute = startM,
                bedtimeEndHour = endH,
                bedtimeEndMinute = endM
            )
        }
        refresh()
    }

    fun startFocusTimer(minutes: Int, label: String, isBreak: Boolean, isStrict: Boolean) {
        FocusTimerService.start(getApplication(), minutes, label, isBreak, isStrict)
    }

    fun togglePauseTimer() {
        FocusTimerService.togglePause(getApplication())
    }

    fun stopTimer() {
        FocusTimerService.stop(getApplication())
    }

    fun addStudySubject(name: String, targetMinutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val palette = listOf(0xFFCAEDC2, 0xFF80D8FF, 0xFFFFD54F, 0xFFFF8A80)
            val color = palette[_ui.value.subjects.size % palette.size]
            repo.addStudySubject(name.ifBlank { "Study" }, targetMinutes.coerceIn(5, 480), color)
            refresh()
        }
    }

    fun deleteStudySubject(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteStudySubject(id)
            refresh()
        }
    }

    fun logQuickStudy(minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.logStudyMinutes(minutes, countSession = true)
            refresh()
        }
    }

    private fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, MyMonitorInAppBlockService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val comp = ComponentName.unflattenFromString(splitter.next())
            if (comp == expected) return true
        }
        return false
    }
}
