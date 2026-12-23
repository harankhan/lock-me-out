package com.lockmeout.app.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.lockmeout.app.data.LockoutStore
import com.lockmeout.app.databinding.ActivityPaidExitBinding
import com.lockmeout.app.utils.LockoutEngine

class PaidExitActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPaidExitBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaidExitBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonConfirm.setOnClickListener {
            val ids = intent.getStringArrayExtra("ids") ?: emptyArray()
            val now = System.currentTimeMillis()
            for (id in ids) {
                val l = LockoutStore.get(this, id) ?: continue
                val end = now + LockoutEngine.timeRemainingMs(l)
                LockoutStore.setSuspendUntil(this, id, end)
            }
            LockoutStore.setGlobalSuspendUntil(this, maxOf(LockoutStore.globalSuspendUntil(this), now + 60_000L))
            Toast.makeText(this, "Lockout ended early", Toast.LENGTH_SHORT).show()
            finish()
        }
        binding.buttonCancel.setOnClickListener { finish() }
    }
}
