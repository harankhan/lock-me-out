package com.lockmeout.app.ui

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lockmeout.app.R
import com.lockmeout.app.databinding.ActivityUsageStatisticsBinding
import com.lockmeout.app.utils.LockoutEngine
import com.lockmeout.app.utils.PackageUtils
import java.util.Calendar

class UsageStatisticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUsageStatisticsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUsageStatisticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = System.currentTimeMillis()

        val usm = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .filter { it.totalTimeInForeground > 0 }
            .sortedByDescending { it.totalTimeInForeground }
            .take(50)

        binding.recyclerViewUsage.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewUsage.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            inner class VH(val t: TextView) : RecyclerView.ViewHolder(t)
            override fun onCreateViewHolder(p: ViewGroup, vt: Int): RecyclerView.ViewHolder {
                val t = TextView(this@UsageStatisticsActivity).apply {
                    setPadding(16, 12, 16, 12); textSize = 16f
                    setTextColor(getColor(R.color.matte_text_strong))
                }
                return VH(t)
            }
            override fun getItemCount() = stats.size
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) {
                val s: UsageStats = stats[i]
                val label = PackageUtils.getAppLabel(this@UsageStatisticsActivity, s.packageName)
                (h as VH).t.text = "$label — ${LockoutEngine.formatDuration(s.totalTimeInForeground)}"
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
