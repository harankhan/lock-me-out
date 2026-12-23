package com.lockmeout.app.ui
import com.lockmeout.app.R

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lockmeout.app.data.Lockout
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.databinding.OverlayLockedOutBinding
import com.lockmeout.app.services.DetectionAccessibilityService
import com.lockmeout.app.utils.LockoutEngine
import com.lockmeout.app.utils.PackageUtils

class LockOverlayActivity : AppCompatActivity() {

    private lateinit var binding: OverlayLockedOutBinding
    private var blockedPkg: String? = null
    private var blockers = listOf<Lockout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = OverlayLockedOutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        blockedPkg = intent.getStringExtra("package")
        blockers = if (blockedPkg != null) LockoutEngine.activeBlockers(this, blockedPkg!!) else emptyList()

        // Header
        binding.imageViewSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        binding.imageViewClose.setOnClickListener {
            if (blockers.none { it.mode == Lockout.MODE_LOCKSCREEN }) finish()
        }

        // Blocked app info
        val label = blockedPkg?.let { PackageUtils.getAppLabel(this, it) } ?: "This app"
        val icon = blockedPkg?.let { PackageUtils.getAppIcon(this, it) }
        binding.imageViewBlockedAppIcon.setImageDrawable(icon)
        binding.textViewDialogMessage.text = getString(R.string.dialog_message_locked_out, label)

        // Active lockouts list
        binding.recyclerViewActiveLockouts.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewActiveLockouts.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            inner class VH(val t: TextView) : RecyclerView.ViewHolder(t)
            override fun onCreateViewHolder(p: ViewGroup, vt: Int): RecyclerView.ViewHolder {
                val t = TextView(this@LockOverlayActivity).apply {
                    setPadding(8, 6, 8, 6); textSize = 15f
                    setTextColor(getColor(com.lockmeout.app.R.color.matte_text_strong))
                }
                return VH(t)
            }
            override fun getItemCount() = blockers.size
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) {
                (h as VH).t.text = "• ${blockers[i].name.ifEmpty { "Lockout" }}"
            }
        }

        // Emergency
        if (LockoutStore.emergencyEnabled(this)) {
            binding.cardViewEmergencyAllowance.visibility = android.view.View.VISIBLE
            val dur = LockoutStore.emergencyDurationMin(this)
            val wait = LockoutStore.emergencyWaitMin(this)
            binding.textViewEmergencyAllowanceMessage.text =
                getString(R.string.emergency_allowance_message, "${dur}m", "${wait}m")
            binding.buttonEmergencyAllowance.setOnClickListener {
                val until = System.currentTimeMillis() + dur * 60000L
                LockoutStore.setGlobalSuspendUntil(this, until)
                LockoutStore.setLastEmergencyMs(this, System.currentTimeMillis())
                finish()
            }
        } else {
            binding.cardViewEmergencyAllowance.visibility = android.view.View.GONE
        }

        // Paid exit
        val paid = blockers.firstOrNull { it.paidExit }
        if (paid != null) {
            binding.cardViewPaidExit.visibility = android.view.View.VISIBLE
            binding.buttonPaidExit.setOnClickListener {
                startActivity(Intent(this, PaidExitActivity::class.java).putExtra("ids", blockers.filter { it.paidExit }.map { it.id }.toTypedArray()))
                finish()
            }
        } else binding.cardViewPaidExit.visibility = android.view.View.GONE

        // Manual break
        val breakL = blockers.firstOrNull { it.breaks }
        if (breakL != null) {
            binding.cardViewManualBreak.visibility = android.view.View.VISIBLE
            binding.buttonManualBreak.text = getString(R.string.button_start_manual_break, "${breakL.breakMin}m")
            binding.buttonManualBreak.setOnClickListener {
                LockoutStore.setSuspendUntil(this, breakL.id, System.currentTimeMillis() + breakL.breakMin * 60000L)
                finish()
            }
        } else binding.cardViewManualBreak.visibility = android.view.View.GONE
    }

    override fun onBackPressed() {
        // Do not allow escaping the lock screen; for block mode just keep showing.
        if (blockers.any { it.mode == Lockout.MODE_LOCKSCREEN }) {
            moveTaskToBack(true)
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        DetectionAccessibilityService.overlayShown = false
        super.onDestroy()
    }
}
