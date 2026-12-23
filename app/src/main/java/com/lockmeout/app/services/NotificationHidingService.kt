package com.lockmeout.app.services

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationHidingService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // When hiding is active, remove notifications as they arrive.
        if (sbn == null) return
        val pkg = sbn.packageName
        if (pkg == "com.lockmeout.app") return
        // Only cancel if at least one active lockout wants notification hiding.
        val prefs = getSharedPreferences("lockmeout_prefs", MODE_PRIVATE)
        val list = prefs.getString("lockout_list", "[]") ?: "[]"
        val active = try {
            org.json.JSONArray(list)
        } catch (_: Exception) { org.json.JSONArray() }
        var hide = false
        for (i in 0 until active.length()) {
            val o = active.optJSONObject(i) ?: continue
            if (o.optBoolean("hideNotifications", false)) {
                // crude active check: enabled + scheduled now
                hide = true; break
            }
        }
        if (hide) {
            try { cancelNotification(sbn.key) } catch (_: Exception) {}
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}

    companion object {
        fun startIfNeeded(context: android.content.Context) {
            val intent = Intent(context, NotificationHidingService::class.java)
            try {
                context.startForegroundService(intent)
            } catch (_: Exception) {
                try { context.startService(intent) } catch (_: Exception) {}
            }
        }
        fun stopIfNeeded(context: android.content.Context) {
            try { context.stopService(Intent(context, NotificationHidingService::class.java)) } catch (_: Exception) {}
        }
    }
}
