package com.lockmeout.app.ui
import com.lockmeout.app.R

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.lockmeout.app.data.Lockout
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarSettingsActivity)
        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbarSettingsActivity,
            R.string.drawer_settings, R.string.drawer_settings
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        binding.toolbarSettingsActivity.setNavigationOnClickListener {
            if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) binding.drawerLayout.closeDrawer(GravityCompat.START)
            else binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.switchLockRegularly.isChecked = LockoutStore.regularEnabled(this)
        binding.switchUsageLockouts.isChecked = LockoutStore.usageEnabled(this)
        binding.switchLockRegularly.setOnCheckedChangeListener { _, v -> LockoutStore.setRegularEnabled(this, v) }
        binding.switchUsageLockouts.setOnCheckedChangeListener { _, v -> LockoutStore.setUsageEnabled(this, v) }

        binding.imageViewInfoScheduledLockouts.setOnClickListener {
            showInfo(getString(R.string.info_regular_lockouts))
        }
        binding.imageViewInfoUsageBasedLockouts.setOnClickListener {
            showInfo(getString(R.string.info_usage_lockouts))
        }

        binding.fabAddRepeatingLockout.setOnClickListener {
            openEditor(Lockout.TYPE_REGULAR)
        }
        binding.fabAddUsageRule.setOnClickListener {
            openEditor(Lockout.TYPE_USAGE)
        }

        binding.recyclerViewRepeatingLockouts.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewUsageRules.layoutManager = LinearLayoutManager(this)

        binding.navView.setNavigationItemSelectedListener { item ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.nav_usage -> startActivity(Intent(this, UsageStatisticsActivity::class.java))
                R.id.nav_options -> startActivity(Intent(this, OptionsActivity::class.java))
                R.id.nav_about -> MaterialAlertDialogBuilder(this).setTitle(R.string.drawer_about)
                    .setMessage(R.string.about_text).setPositiveButton(R.string.ok, null).show()
                R.id.nav_upgrade -> MaterialAlertDialogBuilder(this).setTitle(R.string.drawer_upgrade)
                    .setMessage(R.string.upgrade_text).setPositiveButton(R.string.ok, null).show()
                else -> Toast.makeText(this, R.string.drawer_settings, Toast.LENGTH_SHORT).show()
            }
            true
        }
    }

    private fun showInfo(msg: String) {
        MaterialAlertDialogBuilder(this).setTitle(R.string.app_name).setMessage(msg)
            .setPositiveButton(R.string.ok, null).show()
    }

    private fun openEditor(type: Int) {
        val intent = Intent(this, EditLockoutActivity::class.java)
        intent.putExtra("type", type)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val all = LockoutStore.loadAll(this)
        val regular = all.filter { it.type == Lockout.TYPE_REGULAR }
        val usage = all.filter { it.type == Lockout.TYPE_USAGE }
        binding.recyclerViewRepeatingLockouts.adapter = LockoutAdapter(regular) { edit(it) }
        binding.recyclerViewUsageRules.adapter = LockoutAdapter(usage) { edit(it) }
        binding.textViewEmptyRegular.visibility = if (regular.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        binding.textViewEmptyUsage.visibility = if (usage.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun edit(l: Lockout) {
        startActivity(Intent(this, EditLockoutActivity::class.java).putExtra("id", l.id))
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) binding.drawerLayout.closeDrawer(GravityCompat.START)
            else binding.drawerLayout.openDrawer(GravityCompat.START)
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
