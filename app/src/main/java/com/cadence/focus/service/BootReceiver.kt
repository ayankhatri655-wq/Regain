package com.cadence.focus.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cadence.focus.data.CadenceRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            CadenceRepository.init(context.applicationContext)
        }
    }
}
