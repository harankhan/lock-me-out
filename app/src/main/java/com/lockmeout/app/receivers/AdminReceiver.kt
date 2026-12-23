package com.lockmeout.app.receivers

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class AdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context?, intent: Intent?) {
        context?.let { Toast.makeText(it, "Device administrator enabled", Toast.LENGTH_SHORT).show() }
    }
    override fun onDisabled(context: Context?, intent: Intent?) {
        context?.let { Toast.makeText(it, "Device administrator disabled", Toast.LENGTH_SHORT).show() }
    }
}
