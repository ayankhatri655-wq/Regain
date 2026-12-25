package com.cadence.focus.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.cadence.focus.data.CadenceRepository
import com.cadence.focus.ui.overlay.MindfulPauseActivity
import com.cadence.focus.util.UsageStatsHelper

class FocusGuardAccessibilityService : AccessibilityService() {

    private var lastTriggerTime = 0L
    private var lastTriggeredPackage = ""

    private val shortFormPackages = setOf(
        "com.google.android.youtube",
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android"
    )

    private val ignoredPackages = setOf(
        "com.cadence.focus",
        "com.android.systemui",
        "com.android.settings",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.miui.home"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        CadenceRepository.init(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignoredPackages) return
        if (CadenceRepository.isPackageSnoozed(pkg)) return

        CadenceRepository.init(applicationContext)

        val limits = CadenceRepository.appLimits.value
        val rule = limits[pkg]
        val timerState = CadenceRepository.timerState.value
        val activeSchedule = CadenceRepository.isAnyScheduleBlockingNow()

        var blockReason: String? = null
        var appName = rule?.appName ?: pkg

        if (rule != null) {
            when {
                rule.alwaysBlocked -> {
                    blockReason = "Always Blocked by your Focus Rules"
                }
                timerState.isRunning && !timerState.isBreak && timerState.strictMode && rule.blockDuringFocus -> {
                    blockReason = "Blocked during ${timerState.subjectName} focus session"
                }
                activeSchedule != null && rule.blockDuringFocus -> {
                    blockReason = "Paused by ${activeSchedule.name} schedule"
                }
                rule.dailyLimitMinutes > 0 -> {
                    val used = UsageStatsHelper.getTodayUsageForPackage(applicationContext, pkg)
                    if (used >= rule.dailyLimitMinutes) {
                        blockReason = "Daily limit of ${rule.dailyLimitMinutes}m reached"
                    }
                }
            }
        }

        // Shorts & Reels Shield check
        if (blockReason == null && CadenceRepository.shortsShieldEnabled.value && pkg in shortFormPackages) {
            if (isShortFormFeedVisible(pkg, rootInActiveWindow)) {
                appName = when (pkg) {
                    "com.google.android.youtube" -> "YouTube Shorts"
                    "com.instagram.android" -> "Instagram Reels"
                    "com.snapchat.android" -> "Snapchat Spotlight"
                    else -> "Short-Form Video"
                }
                blockReason = "Shorts & Reels Shield is protecting your attention"
            }
        }

        if (blockReason != null) {
            val now = System.currentTimeMillis()
            if (pkg == lastTriggeredPackage && now - lastTriggerTime < 2500L) return
            lastTriggeredPackage = pkg
            lastTriggerTime = now

            CadenceRepository.incrementPausesSaved()
            val usedToday = UsageStatsHelper.getTodayUsageForPackage(applicationContext, pkg)
            val intent = Intent(this, MindfulPauseActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(MindfulPauseActivity.EXTRA_PACKAGE, pkg)
                putExtra(MindfulPauseActivity.EXTRA_APP_NAME, appName)
                putExtra(MindfulPauseActivity.EXTRA_REASON, blockReason)
                putExtra(MindfulPauseActivity.EXTRA_USAGE_MINUTES, usedToday)
            }
            startActivity(intent)
        }
    }

    private fun isShortFormFeedVisible(pkg: String, root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        if (pkg == "com.zhiliaoapp.musically" || pkg == "com.ss.android.ugc.trill") {
            return true
        }
        val keywords = listOf("reel_viewer", "shorts_player", "reel_recycler", "shorts_video")
        return searchViewIds(root, keywords, 0)
    }

    private fun searchViewIds(node: AccessibilityNodeInfo, keywords: List<String>, depth: Int): Boolean {
        if (depth > 6) return false
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        if (keywords.any { viewId.contains(it) }) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (searchViewIds(child, keywords, depth + 1)) return true
        }
        return false
    }

    override fun onInterrupt() {
        // No-op
    }
}
