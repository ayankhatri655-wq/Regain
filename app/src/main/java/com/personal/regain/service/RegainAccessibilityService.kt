package com.personal.regain.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.personal.regain.data.RegainPreferences
import com.personal.regain.data.UsageStatsHelper
import com.personal.regain.ui.blocker.BlockOverlayActivity

class RegainAccessibilityService : AccessibilityService() {

    private lateinit var prefs: RegainPreferences
    private var lastBackActionTime = 0L
    private var lastBlockedLaunchTime = 0L
    private var lastBlockedPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = RegainPreferences(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "com.android.settings") {
            return
        }

        if (!::prefs.isInitialized) {
            prefs = RegainPreferences(this)
        }

        // 1. Check Shorts / Reels blocking inside supported apps
        if (handleShortsAndReelsBlocking(pkg)) {
            return
        }

        // 2. Check App Blocking / Daily Limit on window state change
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            handleAppBlocking(pkg)
        }
    }

    private fun handleShortsAndReelsBlocking(pkg: String): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastBackActionTime < 1500L) return false

        val root = rootInActiveWindow ?: return false
        val detectedFeature = when {
            pkg == YOUTUBE_PKG && prefs.blockYouTubeShorts -> {
                if (hasAnyViewId(root, YOUTUBE_SHORTS_IDS)) "YouTube Shorts" else null
            }
            pkg == INSTAGRAM_PKG && prefs.blockInstagramReels -> {
                if (hasAnyViewId(root, INSTAGRAM_REELS_IDS)) "Instagram Reels" else null
            }
            pkg == FACEBOOK_PKG && prefs.blockFacebookReels -> {
                if (hasAnyViewId(root, FACEBOOK_REELS_IDS)) "Facebook Reels" else null
            }
            else -> null
        }

        if (detectedFeature != null) {
            lastBackActionTime = now
            performGlobalAction(GLOBAL_ACTION_BACK)
            Toast.makeText(
                this,
                "Regain: $detectedFeature blocked",
                Toast.LENGTH_SHORT
            ).show()
            return true
        }
        return false
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        for (id in ids) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) {
                return true
            }
        }
        return false
    }

    private fun handleAppBlocking(pkg: String) {
        val limits = prefs.getAppLimits()
        val config = limits[pkg] ?: return

        if (prefs.isTemporarilyUnlocked(pkg)) return

        val reason: String? = when {
            prefs.isFocusActive && prefs.strictFocusBlocking -> "Focus Mode is active"
            config.alwaysBlocked -> "This app is blocked"
            else -> {
                val usageMillis = UsageStatsHelper.getTodayUsageByPackage(this)[pkg] ?: 0L
                val usageMinutes = (usageMillis / 60_000L).toInt()
                if (usageMinutes >= config.dailyLimitMinutes) {
                    "Daily limit (${config.dailyLimitMinutes}m) reached"
                } else {
                    null
                }
            }
        }

        if (reason != null) {
            val now = System.currentTimeMillis()
            if (pkg == lastBlockedPackage && now - lastBlockedLaunchTime < 1500L) return
            lastBlockedPackage = pkg
            lastBlockedLaunchTime = now

            val intent = Intent(this, BlockOverlayActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_HISTORY
                )
                putExtra(BlockOverlayActivity.EXTRA_PACKAGE_NAME, pkg)
                putExtra(BlockOverlayActivity.EXTRA_REASON, reason)
            }
            startActivity(intent)
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    companion object {
        private const val YOUTUBE_PKG = "com.google.android.youtube"
        private const val INSTAGRAM_PKG = "com.instagram.android"
        private const val FACEBOOK_PKG = "com.facebook.katana"

        private val YOUTUBE_SHORTS_IDS = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/shorts_player_container",
            "com.google.android.youtube:id/reel_watch_fragment_root"
        )

        private val INSTAGRAM_REELS_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/reels_viewer_root"
        )

        private val FACEBOOK_REELS_IDS = listOf(
            "com.facebook.katana:id/reels_video_container"
        )
    }
}
