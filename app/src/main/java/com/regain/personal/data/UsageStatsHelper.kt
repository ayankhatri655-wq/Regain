package com.regain.personal.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object UsageStatsHelper {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getForegroundPackage(context: Context): String? {
        if (!hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val start = end - 60_000L
        val events = usm.queryEvents(start, end)
        val event = UsageEvents.Event()
        var lastPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                lastPkg = event.packageName
            }
        }
        return lastPkg
    }

    fun getTodayUsageByPackage(context: Context): Map<String, Int> {
        if (!hasUsageStatsPermission(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        val result = mutableMapOf<String, Long>()
        for (item in stats) {
            if (item.totalTimeInForeground > 0) {
                result[item.packageName] = (result[item.packageName] ?: 0L) + item.totalTimeInForeground
            }
        }
        return result.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
    }

    fun getTodayUnlockCount(context: Context): Int {
        if (!hasUsageStatsPermission(context)) return 0
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val events = usm.queryEvents(cal.timeInMillis, System.currentTimeMillis())
        val event = UsageEvents.Event()
        var unlocks = 0
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) {
                unlocks++
            }
        }
        return unlocks
    }

    fun getLast7DaysScreenTime(context: Context): List<DailyUsagePoint> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val hasPerm = hasUsageStatsPermission(context)
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val points = mutableListOf<DailyUsagePoint>()

        for (offset in 6 downTo 0) {
            val calStart = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val calEnd = Calendar.getInstance().apply {
                timeInMillis = calStart.timeInMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val label = dayFmt.format(calStart.time)
            if (!hasPerm) {
                points.add(DailyUsagePoint(label, 0))
                continue
            }
            val end = minOf(calEnd.timeInMillis, System.currentTimeMillis())
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calStart.timeInMillis, end)
            val totalMs = stats.sumOf { it.totalTimeInForeground }
            points.add(DailyUsagePoint(label, (totalMs / 60_000L).toInt()))
        }
        return points
    }

    fun getLaunchableApps(context: Context): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString() ?: pkg
                pkg to label
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase(Locale.getDefault()) }
    }
}
