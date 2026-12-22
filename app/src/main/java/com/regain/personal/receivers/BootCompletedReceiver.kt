package com.regain.personal.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.regain.personal.data.RegainRepository
import com.regain.personal.data.UsageStatsHelper
import com.regain.personal.services.MyMonitorService
import com.regain.personal.services.PMFloatingBubbleService

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            if (UsageStatsHelper.hasUsageStatsPermission(context)) {
                MyMonitorService.start(context)
            }
            val prefs = RegainRepository(context).getPrefs()
            if (prefs.floatingBubbleEnabled) {
                PMFloatingBubbleService.start(context)
            }
        }
    }
}
