package com.regain.personal.services

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.regain.personal.data.RegainRepository

class MyMonitorInAppBlockService : AccessibilityService() {

    private lateinit var repo: RegainRepository
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastExitTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = RegainRepository(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val root = rootInActiveWindow ?: return
        val prefs = repo.getPrefs()

        val shouldExit = when (pkg) {
            "com.google.android.youtube" ->
                prefs.blockYoutubeShorts && isYoutubeShortsVisible(root)
            "com.instagram.android" ->
                prefs.blockInstagramReels && isInstagramReelsVisible(root)
            "com.facebook.katana" ->
                prefs.blockFacebookReels && isFacebookReelsVisible(root)
            "com.snapchat.android" ->
                prefs.blockSnapchatSpotlight && isSnapchatSpotlightVisible(root)
            else -> false
        }

        if (shouldExit) {
            val now = System.currentTimeMillis()
            if (now - lastExitTime > 1200L) {
                lastExitTime = now
                repo.incrementShortsBlocked()
                performGlobalAction(GLOBAL_ACTION_BACK)
                mainHandler.post {
                    Toast.makeText(
                        applicationContext,
                        "Regain blocked short-form video",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun isYoutubeShortsVisible(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_recycler"
        )
        return ids.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }
    }

    private fun isInstagramReelsVisible(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container"
        )
        return ids.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }
    }

    private fun isFacebookReelsVisible(root: AccessibilityNodeInfo): Boolean {
        val nodes = root.findAccessibilityNodeInfosByText("Reels")
        return nodes.any { it.isSelected }
    }

    private fun isSnapchatSpotlightVisible(root: AccessibilityNodeInfo): Boolean {
        val nodes = root.findAccessibilityNodeInfosByText("Spotlight")
        return nodes.any { it.isSelected }
    }

    override fun onInterrupt() = Unit
}
