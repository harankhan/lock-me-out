package com.lockmeout.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lockmeout.app.services.MonitorService

class TimeChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MonitorService.ensureRunning(context)
    }
}
