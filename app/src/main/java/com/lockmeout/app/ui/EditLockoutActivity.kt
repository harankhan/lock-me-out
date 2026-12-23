package com.lockmeout.app.ui
import com.lockmeout.app.R

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.lockmeout.app.data.Lockout
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.databinding.ActivityEditLockoutBinding
import com.lockmeout.app.services.MonitorService
import com.lockmeout.app.utils.LockoutEngine
import java.util.Calendar

class EditLockoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditLockoutBinding
    private var lockout: Lockout? = null
    private var isNew = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditLockoutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbarEditLockoutActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.title_edit_lockout)

        val id = intent.getStringExtra("id")
        val type = intent.getIntExtra("type", Lockout.TYPE_REGULAR)
        lockout = if (id != null) LockoutStore.get(this, id) else null
        if (lockout == null) {
            lockout = Lockout(type = type)
            isNew = true
        } else isNew = false

        val l = lockout!!
        supportActionBar?.title = if (isNew) getString(R.string.title_new_lockout) else l.name.ifEmpty { getString(R.string.title_edit_lockout) }

        binding.editTextLockoutName.setText(l.name)

        // usage rule card only for usage-based
        binding.cardViewUsageRule.visibility = if (l.type == Lockout.TYPE_USAGE) View.VISIBLE else View.GONE
        if (l.type == Lockout.TYPE_USAGE) {
            when (l.usageRuleType) {
                Lockout.USAGE_SCREEN_APP -> binding.radioButtonUsageRuleScreenOnTimeApp.isChecked = true
                Lockout.USAGE_SCREEN_TOTAL -> binding.radioButtonUsageRuleScreenOnTimeTotal.isChecked = true
                Lockout.USAGE_LAUNCHES -> binding.radioButtonUsageRuleAppLaunches.isChecked = true
                Lockout.USAGE_UNLOCKS -> binding.radioButtonUsageRuleUnlocks.isChecked = true
            }
            binding.textViewUsageRuleLockDuration.text = getString(R.string.textView_usage_rule_lock_duration,
                LockoutEngine.formatDuration(l.lockDurationMin * 60000L))
        }

        // schedule
        if (l.repeat) binding.radioButtonRepeat.isChecked = true else binding.radioButtonOneTime.isChecked = true
        setDayToggles(l.days)
        binding.textViewFromTime.text = LockoutEngine.formatMin(l.startMin)
        binding.textViewToTime.text = LockoutEngine.formatMin(l.endMin)
        binding.buttonLockForCustom.text = getString(R.string.button_lock_for_custom, LockoutEngine.formatMin(l.endMin))

        binding.radioButtonRepeat.setOnCheckedChangeListener { _, c -> onRepeatChanged(c) }
        binding.radioButtonOneTime.setOnCheckedChangeListener { _, c -> if (c) onRepeatChanged(false) }

        binding.cardViewFromTime.setOnClickListener { pickTime(l.startMin) { l.startMin = it; binding.textViewFromTime.text = LockoutEngine.formatMin(it) } }
        binding.cardViewToTime.setOnClickListener { pickTime(l.endMin) { l.endMin = it; binding.textViewToTime.text = LockoutEngine.formatMin(it) } }
        binding.cardViewLockForCustom.setOnClickListener { showMinutesPicker("Lock for (minutes)", 60) { mins -> setCustomLock(mins) } }

        // lockout mode
        when (l.mode) {
            Lockout.MODE_ALLOW -> binding.radioButtonLockoutModeAllowApps.isChecked = true
            Lockout.MODE_LOCKSCREEN -> binding.radioButtonLockoutModeLockscreen.isChecked = true
            else -> binding.radioButtonLockoutModeBlockApps.isChecked = true
        }
        binding.buttonChooseApps.setOnClickListener { openApps() }

        // website
        if (l.websiteMode == Lockout.WEBSITE_ALLOW) binding.radioButtonAllowWebsites.isChecked = true else binding.radioButtonBlockWebsites.isChecked = true
        binding.buttonChooseUrls.setOnClickListener { openUrls() }

        // options
        binding.checkBoxBreaks.isChecked = l.breaks
        binding.radioGroupLockoutOptionsBreaks.visibility = if (l.breaks) View.VISIBLE else View.GONE
        when (l.breakType) {
            Lockout.BREAK_AUTO -> binding.radioButtonAutomaticBreaks.isChecked = true
            Lockout.BREAK_AUTO_CLOCK -> binding.radioButtonAutomaticBreaksClock.isChecked = true
            else -> binding.radioButtonManualBreaks.isChecked = true
        }
        binding.checkBoxBreaks.setOnCheckedChangeListener { _, c -> binding.radioGroupLockoutOptionsBreaks.visibility = if (c) View.VISIBLE else View.GONE }
        binding.checkBoxAllowPaidExits.isChecked = l.paidExit

        binding.checkBoxLocationSpecific.isChecked = l.locationSpecific
        binding.radioGroupLockoutOptionsLocation.visibility = if (l.locationSpecific) View.VISIBLE else View.GONE
        binding.buttonChooseLocations.visibility = if (l.locationSpecific) View.VISIBLE else View.GONE
        if (l.locationMode == Lockout.LOC_ALLOW) binding.radioButtonAllowedLocations.isChecked = true else binding.radioButtonBlockedLocations.isChecked = true
        binding.checkBoxLocationSpecific.setOnCheckedChangeListener { _, c ->
            binding.radioGroupLockoutOptionsLocation.visibility = if (c) View.VISIBLE else View.GONE
            binding.buttonChooseLocations.visibility = if (c) View.VISIBLE else View.GONE
        }
        binding.buttonChooseLocations.setOnClickListener { openLocations() }

        binding.checkBoxHideNotifications.isChecked = l.hideNotifications
        binding.checkBoxStopBackgroundPlayback.isChecked = l.pauseAudio
        binding.checkBoxSetDnd.isChecked = l.dnd
        binding.checkBoxSetSilentRinger.isChecked = l.silentRinger
        binding.checkBoxBlockDnsSettings.isChecked = l.blockDns

        updateStatus()
    }

    private fun setDayToggles(days: BooleanArray) {
        val ids = listOf(binding.dayPicker.day0, binding.dayPicker.day1, binding.dayPicker.day2,
            binding.dayPicker.day3, binding.dayPicker.day4, binding.dayPicker.day5, binding.dayPicker.day6)
        days.forEachIndexed { i, on -> ids[i].isChecked = on }
    }

    private fun readDayToggles(): BooleanArray {
        val ids = listOf(binding.dayPicker.day0, binding.dayPicker.day1, binding.dayPicker.day2,
            binding.dayPicker.day3, binding.dayPicker.day4, binding.dayPicker.day5, binding.dayPicker.day6)
        return BooleanArray(7) { ids[it].isChecked }
    }

    private fun onRepeatChanged(repeat: Boolean) {
        val l = lockout!!
        l.repeat = repeat
        binding.dayPicker.root.visibility = if (repeat) View.VISIBLE else View.GONE
        binding.cardViewFromTime.visibility = if (repeat) View.VISIBLE else View.VISIBLE
        binding.cardViewToTime.visibility = if (repeat) View.VISIBLE else View.VISIBLE
        binding.cardViewLockForCustom.visibility = if (repeat) View.GONE else View.VISIBLE
    }

    private fun setCustomLock(mins: Int) {
        val now = Calendar.getInstance()
        val l = lockout!!
        l.repeat = false
        l.oneStart = now.timeInMillis
        l.oneEnd = now.timeInMillis + mins * 60000L
        binding.radioButtonOneTime.isChecked = true
        binding.dayPicker.root.visibility = View.GONE
        binding.cardViewLockForCustom.visibility = View.VISIBLE
        binding.buttonLockForCustom.text = getString(R.string.button_lock_for_custom,
            LockoutEngine.formatMin(((now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)) + mins) % 1440))
        updateStatus()
    }

    private fun pickTime(initial: Int, onSet: (Int) -> Unit) {
        val h = initial / 60; val m = initial % 60
        TimePickerDialog(this, { _, hh, mm -> onSet(hh * 60 + mm) }, h, m, false).show()
    }

    private fun openApps() {
        AppChooserDialog(this, lockout!!.apps) { sel -> lockout!!.apps = sel.toMutableSet() }.show()
    }
    private fun openUrls() {
        UrlChooserDialog(this, lockout!!.urls) { sel -> lockout!!.urls = sel.toMutableSet() }.show()
    }
    private fun openLocations() {
        LocationChooserDialog(this, lockout!!.locations) { sel -> lockout!!.locations = sel.toMutableList() }.show()
    }

    private fun showMinutesPicker(title: String, def: Int, onPick: (Int) -> Unit) {
        val d = android.app.Dialog(this)
        val v = layoutInflater.inflate(com.lockmeout.app.R.layout.dialog_number_picker, null)
        d.setContentView(v)
        val picker = v.findViewById<android.widget.NumberPicker>(com.lockmeout.app.R.id.numberPicker)
        picker.minValue = 1; picker.maxValue = 600; picker.value = def
        v.findViewById<android.view.View>(com.lockmeout.app.R.id.textView_title).apply { (this as android.widget.TextView).text = title }
        v.findViewById<android.view.View>(com.lockmeout.app.R.id.textView_button_positive).setOnClickListener { onPick(picker.value); d.dismiss() }
        v.findViewById<android.view.View>(com.lockmeout.app.R.id.textView_button_negative).setOnClickListener { d.dismiss() }
        d.show()
    }

    private fun updateStatus() {
        val l = lockout!!
        binding.textViewDescriptionStatus.text = if (LockoutEngine.isActiveNow(this, l))
            getString(R.string.textView_status_lockout_active) else getString(R.string.textView_status_lockout_scheduled)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(com.lockmeout.app.R.menu.menu_edit_lockout, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true }
            com.lockmeout.app.R.id.action_save -> { save(); true }
            com.lockmeout.app.R.id.action_delete -> { delete(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun save() {
        val l = lockout!!
        l.name = binding.editTextLockoutName.text?.toString()?.trim() ?: "Lockout"
        if (l.name.isEmpty()) l.name = "Lockout"
        l.days = readDayToggles()
        l.mode = when {
            binding.radioButtonLockoutModeAllowApps.isChecked -> Lockout.MODE_ALLOW
            binding.radioButtonLockoutModeLockscreen.isChecked -> Lockout.MODE_LOCKSCREEN
            else -> Lockout.MODE_BLOCK
        }
        if (l.type == Lockout.TYPE_USAGE) {
            l.usageRuleType = when {
                binding.radioButtonUsageRuleScreenOnTimeApp.isChecked -> Lockout.USAGE_SCREEN_APP
                binding.radioButtonUsageRuleScreenOnTimeTotal.isChecked -> Lockout.USAGE_SCREEN_TOTAL
                binding.radioButtonUsageRuleAppLaunches.isChecked -> Lockout.USAGE_LAUNCHES
                binding.radioButtonUsageRuleUnlocks.isChecked -> Lockout.USAGE_UNLOCKS
                else -> Lockout.USAGE_NONE
            }
        }
        l.websiteMode = if (binding.radioButtonAllowWebsites.isChecked) Lockout.WEBSITE_ALLOW else Lockout.WEBSITE_BLOCK
        l.breaks = binding.checkBoxBreaks.isChecked
        l.breakType = when {
            binding.radioButtonAutomaticBreaks.isChecked -> Lockout.BREAK_AUTO
            binding.radioButtonAutomaticBreaksClock.isChecked -> Lockout.BREAK_AUTO_CLOCK
            else -> Lockout.BREAK_MANUAL
        }
        l.paidExit = binding.checkBoxAllowPaidExits.isChecked
        l.locationSpecific = binding.checkBoxLocationSpecific.isChecked
        l.locationMode = if (binding.radioButtonAllowedLocations.isChecked) Lockout.LOC_ALLOW else Lockout.LOC_BLOCK
        l.hideNotifications = binding.checkBoxHideNotifications.isChecked
        l.pauseAudio = binding.checkBoxStopBackgroundPlayback.isChecked
        l.dnd = binding.checkBoxSetDnd.isChecked
        l.silentRinger = binding.checkBoxSetSilentRinger.isChecked
        l.blockDns = binding.checkBoxBlockDnsSettings.isChecked

        if ((l.mode == Lockout.MODE_BLOCK || l.mode == Lockout.MODE_ALLOW) && l.apps.isEmpty()) {
            Toast.makeText(this, R.string.toast_select_apps_first, Toast.LENGTH_SHORT).show()
            return
        }

        LockoutStore.upsert(this, l)
        MonitorService.ensureRunning(this)
        Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun delete() {
        lockout?.id?.let { LockoutStore.delete(this, it) }
        Toast.makeText(this, R.string.toast_deleted, Toast.LENGTH_SHORT).show()
        finish()
    }
}
