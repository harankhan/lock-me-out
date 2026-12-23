package com.lockmeout.app.services

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.lockmeout.app.R
import com.lockmeout.app.data.Lockout
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.utils.LockoutEngine
import java.util.Calendar

class MonitorService : Service() {

    private val appliedLockouts = mutableSetOf<String>()
    private var prevRingerMode: Int? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification())
        LockoutStore.setMonitorOn(this, true)
        doWork()
        scheduleNext()
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Monitoring lockout schedules")
            .setSmallIcon(R.drawable.ic_center_piece)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Lock Me Out", NotificationManager.IMPORTANCE_LOW)
            mgr.createNotificationChannel(ch)
        }
    }

    /** Apply / restore options for currently active lockouts. */
    private fun doWork() {
        val now = LockoutEngine.now()
        val active = LockoutStore.loadAll(this).filter { LockoutEngine.isActiveNow(this, it, now) }
        val activeIds = active.map { it.id }.toSet()

        // Apply options for newly-active lockouts
        for (l in active) {
            if (!appliedLockouts.contains(l.id)) {
                applyOptions(l, true)
                appliedLockouts.add(l.id)
            }
        }
        // Restore options for lockouts that just ended
        for (id in appliedLockouts.toList()) {
            if (id !in activeIds) {
                val l = LockoutStore.loadAll(this).firstOrNull { it.id == id }
                if (l != null) applyOptions(l, false)
                appliedLockouts.remove(id)
            }
        }
    }

    private fun applyOptions(l: Lockout, on: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            if (l.dnd) {
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_NONE else NotificationManager.INTERRUPTION_FILTER_ALL)
                }
            }
        } catch (_: Exception) {}
        try {
            if (l.silentRinger) {
                if (on) {
                    if (prevRingerMode == null) prevRingerMode = am.ringerMode
                    am.ringerMode = AudioManager.RINGER_MODE_SILENT
                } else if (prevRingerMode != null) {
                    am.ringerMode = prevRingerMode!!
                    prevRingerMode = null
                }
            }
        } catch (_: Exception) {}
        if (l.hideNotifications) {
            if (on) NotificationHidingService.startIfNeeded(this)
            else NotificationHidingService.stopIfNeeded(this)
        }
        // location / pauseAudio / blockDns handled at trigger time or are best-effort
    }

    private fun scheduleNext() {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent()
        am.cancel(pi)
        val next = LockoutEngine.nextTransition(this) ?: (System.currentTimeMillis() + 15 * 60 * 1000L)
        val trigger = maxOf(next, System.currentTimeMillis() + 1000L)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi)
            }
        } catch (_: Exception) {
            am.set(AlarmManager.RTC_WAKEUP, trigger, pi)
        }
    }

    private fun alarmPendingIntent(): PendingIntent {
        val intent = Intent(this, MonitorService::class.java)
        return PendingIntent.getService(
            this, 1001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    override fun onDestroy() {
        LockoutStore.setMonitorOn(this, false)
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 1337
        private const val CHANNEL_ID = "lmo_monitor"

        fun ensureRunning(context: Context) {
            val intent = Intent(context, MonitorService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            } catch (_: Exception) {}
        }
    }
}
