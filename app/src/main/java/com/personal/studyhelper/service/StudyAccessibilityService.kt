package com.personal.studyhelper.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.personal.studyhelper.data.StudyPreferences
import com.personal.studyhelper.data.UsageStatsHelper
import com.personal.studyhelper.ui.blocker.BlockOverlayActivity

class StudyAccessibilityService : AccessibilityService() {

    private lateinit var prefs: StudyPreferences
    private var lastBackActionTime = 0L
    private var lastBlockedLaunchTime = 0L
    private var lastBlockedPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = StudyPreferences(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "com.android.settings") {
            return
        }

        if (!::prefs.isInitialized) {
            prefs = StudyPreferences(this)
        }

        if (handleShortsAndReelsBlocking(pkg)) {
            return
        }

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
            pkg == SNAPCHAT_PKG && prefs.blockSnapchatSpotlight -> {
                if (hasAnyViewId(root, SNAPCHAT_SPOTLIGHT_IDS)) "Snapchat Spotlight" else null
            }
            else -> null
        }

        if (detectedFeature != null) {
            lastBackActionTime = now
            performGlobalAction(GLOBAL_ACTION_BACK)
            Toast.makeText(
                this,
                "Study Helper: $detectedFeature blocked",
                Toast.LENGTH_SHORT
            ).show()
            return true
        }
        return false
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        for (id in ids) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
        }
        return false
    }

    private fun handleAppBlocking(pkg: String) {
        val config = prefs.getAppLimits()[pkg] ?: return
        if (prefs.isTemporarilyUnlocked(pkg)) return

        val reason: String? = when {
            prefs.isFocusActive && prefs.strictFocusBlocking -> "Focus Session is active"
            prefs.isProductiveMode && !config.allowInProductiveMode -> "Productive Mode is active"
            config.alwaysBlocked -> "Blocked by Study Helper"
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

    override fun onInterrupt() = Unit

    companion object {
        private const val YOUTUBE_PKG = "com.google.android.youtube"
        private const val INSTAGRAM_PKG = "com.instagram.android"
        private const val FACEBOOK_PKG = "com.facebook.katana"
        private const val SNAPCHAT_PKG = "com.snapchat.android"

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

        private val SNAPCHAT_SPOTLIGHT_IDS = listOf(
            "com.snapchat.android:id/spotlight_feed_container",
            "com.snapchat.android:id/spotlight_view_pager"
        )
    }
}
