package com.lockmeout.app.services

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.ui.LockOverlayActivity
import com.lockmeout.app.utils.LockoutEngine

class DetectionAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return

        val pkg = (event.packageName ?: rootInActiveWindow?.packageName)?.toString() ?: return
        if (LockoutEngine.isExempt(pkg)) return
        if (overlayShown) return

        val blockers = LockoutEngine.activeBlockers(this, pkg)
        if (blockers.isNotEmpty()) {
            val intent = Intent(this, LockOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                putExtra("package", pkg)
            }
            overlayShown = true
            try { startActivity(intent) } catch (_: Exception) { overlayShown = false }
        }
    }

    override fun onInterrupt() {}

    companion object {
        @Volatile
        var overlayShown = false
    }
}
