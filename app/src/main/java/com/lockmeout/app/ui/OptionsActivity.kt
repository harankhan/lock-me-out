package com.lockmeout.app.ui
import android.os.Bundle

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lockmeout.app.R
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.databinding.ActivityOptionsBinding
import com.lockmeout.app.receivers.AdminReceiver

class OptionsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOptionsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOptionsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        addRow(getString(R.string.options_device_admin), isDeviceAdmin()) {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this@OptionsActivity, AdminReceiver::class.java))
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Required to lock the screen")
            }
            startActivity(intent)
        }
        addRow(getString(R.string.options_accessibility), isAccessibilityOn()) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        addRow(getString(R.string.options_notification_access), isNotificationListenerOn()) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        addRow(getString(R.string.options_dnd_access), isDndAccess()) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        addRow(getString(R.string.options_usage_access), isUsageAccess()) {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        addRow(getString(R.string.options_overlay), Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        addRow(getString(R.string.options_battery), isIgnoringBattery()) {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }

        // Emergency access toggle (global)
        addRow(getString(R.string.emergency_allowance_title), LockoutStore.emergencyEnabled(this)) { _ ->
            LockoutStore.setEmergencyEnabled(this, !LockoutStore.emergencyEnabled(this))
            recreate()
        }
    }

    private fun addRow(title: String, granted: Boolean, onClick: (Boolean) -> Unit) {
        val ctx = this
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 16)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val t = TextView(ctx).apply {
            text = title; textSize = 16f
            setTextColor(getColor(R.color.matte_text_strong))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val s = TextView(ctx).apply {
            text = if (granted) getString(R.string.options_granted) else getString(R.string.options_not_granted)
            textSize = 14f
            setTextColor(if (granted) getColor(R.color.matte_accent) else getColor(R.color.matte_text_muted))
        }
        val b = TextView(ctx).apply {
            text = getString(R.string.options_open); textSize = 14f
            setPadding(16, 0, 0, 0)
            setTextColor(getColor(R.color.matte_accent))
            setOnClickListener { onClick(granted) }
        }
        row.addView(t); row.addView(s); row.addView(b)
        binding.optionsContainer.addView(row)
    }

    private fun isDeviceAdmin(): Boolean {
        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(ComponentName(this, AdminReceiver::class.java))
    }
    private fun isAccessibilityOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(":").any { it.contains("com.lockmeout.app/com.lockmeout.app.services.DetectionAccessibilityService") }
    }
    private fun isNotificationListenerOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.split(":").any { it.contains("com.lockmeout.app/com.lockmeout.app.services.NotificationHidingService") }
    }
    private fun isDndAccess(): Boolean {
        val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }
    private fun isUsageAccess(): Boolean {
        val appOps = getSystemService(APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow("android:get_usage_stats", android.os.Process.myUid(), packageName)
        } else {
            @Suppress("DEPRECATION") appOps.checkOpNoThrow("android:get_usage_stats", android.os.Process.myUid(), packageName)
        }
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }
    private fun isIgnoringBattery(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
