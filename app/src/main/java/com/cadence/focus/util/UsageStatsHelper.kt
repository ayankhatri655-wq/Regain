package com.cadence.focus.util

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import com.cadence.focus.data.AppUsageInfo
import com.cadence.focus.data.DailyDayBar
import com.cadence.focus.data.PermissionStatus
import com.cadence.focus.service.FocusGuardAccessibilityService
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

object UsageStatsHelper {

    private val distractingPackages = setOf(
        "com.google.android.youtube",
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.facebook.katana",
        "com.netflix.mediaclient"
    )

    fun getPermissionStatus(context: Context): PermissionStatus {
        return PermissionStatus(
            usageStatsGranted = hasUsageStatsPermission(context),
            overlayGranted = Settings.canDrawOverlays(context),
            accessibilityEnabled = isAccessibilityServiceEnabled(context)
        )
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = "${context.packageName}/${FocusGuardAccessibilityService::class.java.name}"
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun getTodayAppUsage(context: Context): List<AppUsageInfo> {
        if (!hasUsageStatsPermission(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val pm = context.packageManager

        val startOfDay = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val now = System.currentTimeMillis()

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
            ?: return emptyList()

        val aggregated = mutableMapOf<String, Long>()
        for (item in stats) {
            if (item.packageName == context.packageName) continue
            if (item.totalTimeInForeground <= 0L) continue
            aggregated[item.packageName] = (aggregated[item.packageName] ?: 0L) + item.totalTimeInForeground
        }

        return aggregated.entries
            .mapNotNull { (pkg, millis) ->
                val minutes = (millis / 60_000L).toInt()
                if (minutes <= 0) return@mapNotNull null
                val appName = resolveAppName(pm, pkg) ?: return@mapNotNull null
                AppUsageInfo(
                    packageName = pkg,
                    appName = appName,
                    usageMinutesToday = minutes,
                    isDistractingDefault = pkg in distractingPackages
                )
            }
            .sortedByDescending { it.usageMinutesToday }
    }

    fun getTodayUsageForPackage(context: Context, packageName: String): Int {
        return getTodayAppUsage(context).firstOrNull { it.packageName == packageName }?.usageMinutesToday ?: 0
    }

    fun get7DayScreenTime(context: Context, todayFocusMinutes: Int): List<DailyDayBar> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        val hasPerm = hasUsageStatsPermission(context)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()

        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2)
            val screenMin = if (hasPerm && usm != null) {
                val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                val totalMs = stats?.filter { it.packageName != context.packageName }
                    ?.sumOf { it.totalTimeInForeground } ?: 0L
                (totalMs / 60_000L).toInt().coerceAtLeast(0)
            } else {
                0
            }
            val focusMin = if (offset == 0) todayFocusMinutes else 0
            DailyDayBar(label = label, screenMinutes = screenMin, focusMinutes = focusMin)
        }
    }

    fun getInstalledLaunchableApps(context: Context): List<AppUsageInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val usageMap = getTodayAppUsage(context).associateBy { it.packageName }
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString() ?: pkg
                val mins = usageMap[pkg]?.usageMinutesToday ?: 0
                AppUsageInfo(
                    packageName = pkg,
                    appName = label,
                    usageMinutesToday = mins,
                    isDistractingDefault = pkg in distractingPackages
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<AppUsageInfo> { it.isDistractingDefault }
                    .thenByDescending { it.usageMinutesToday }
                    .thenBy { it.appName.lowercase() }
            )
    }

    private fun resolveAppName(pm: PackageManager, packageName: String): String? {
        return try {
            val ai = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun formatMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatSeconds(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }
}
