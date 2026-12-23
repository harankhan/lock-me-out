package com.lockmeout.app.ui
import com.lockmeout.app.R

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.lockmeout.app.data.Lockout
import com.lockmeout.app.databinding.LayoutLockoutCardBinding
import com.lockmeout.app.utils.LockoutEngine

class LockoutAdapter(
    private val items: List<Lockout>,
    private val onClick: (Lockout) -> Unit
) : RecyclerView.Adapter<LockoutAdapter.VH>() {

    class VH(val b: LayoutLockoutCardBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = LayoutLockoutCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val l = items[position]
        holder.b.textViewLockoutName.text = l.name.ifEmpty { "Lockout" }
        holder.b.textViewSimpleTimeRange.text = LockoutEngine.formatTimeRange(l)
        val remaining = LockoutEngine.timeRemainingMs(l)
        holder.b.textViewTimeRemaining.text = if (l.repeat || l.type == Lockout.TYPE_USAGE)
            "${LockoutEngine.formatDuration(remaining)} remaining" else "Active"
        holder.b.imageViewLockoutMode.setImageResource(
            when (l.mode) {
                Lockout.MODE_ALLOW -> com.lockmeout.app.R.drawable.ic_check_circle_outline_16dp
                Lockout.MODE_LOCKSCREEN -> com.lockmeout.app.R.drawable.ic_lockscreen_16dp
                else -> com.lockmeout.app.R.drawable.ic_block_16dp
            }
        )
        holder.b.cardViewLockout.setOnClickListener { onClick(l) }
    }
}
