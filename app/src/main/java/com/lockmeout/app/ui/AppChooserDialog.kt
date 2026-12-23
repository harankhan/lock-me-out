package com.lockmeout.app.ui
import com.lockmeout.app.R

import android.app.Dialog
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.os.Bundle
import com.lockmeout.app.databinding.DialogChooseAppsBinding
import com.lockmeout.app.databinding.ListviewItemChooseAppBinding
import com.lockmeout.app.utils.AppInfo
import com.lockmeout.app.utils.PackageUtils

class AppChooserDialog(
    context: Context,
    private val preselected: Set<String>,
    private val onResult: (Set<String>) -> Unit
) : Dialog(context) {

    private lateinit var binding: DialogChooseAppsBinding
    private var allApps = listOf<AppInfo>()
    private val selected = preselected.toMutableSet()
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogChooseAppsBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        allApps = PackageUtils.getInstalledApps(context)
        adapter = AppAdapter(allApps, selected) { notifyCount() }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter

        binding.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, s1: Int, s2: Int, s3: Int) {}
            override fun onTextChanged(s: CharSequence?, s1: Int, s2: Int, s3: Int) { filter(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.checkBoxSelectAll.setOnCheckedChangeListener { _, checked ->
            val list = adapter.visible
            if (checked) list.forEach { selected.add(it.packageName) } else list.forEach { selected.remove(it.packageName) }
            adapter.notifyDataSetChanged()
            notifyCount()
        }

        binding.textViewButtonNegative.setOnClickListener { dismiss() }
        binding.textViewButtonPositive.setOnClickListener {
            onResult(selected.toSet())
            dismiss()
        }
    }

    private fun filter(q: String) {
        adapter.filter(q)
    }

    private fun notifyCount() {
        binding.textViewButtonPositive.text = "${context.getString(com.lockmeout.app.R.string.button_positive)} (${selected.size})"
    }

    private class AppAdapter(
        private val all: List<AppInfo>,
        private val selected: MutableSet<String>,
        private val onChange: () -> Unit
    ) : RecyclerView.Adapter<AppAdapter.VH>() {

        var visible = all
            private set

        fun filter(q: String) {
            visible = if (q.isBlank()) all else all.filter {
                it.label.contains(q, true) || it.packageName.contains(q, true)
            }
            notifyDataSetChanged()
        }

        class VH(val b: ListviewItemChooseAppBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ListviewItemChooseAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun getItemCount() = visible.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = visible[position]
            holder.b.textViewAppName.text = app.label
            holder.b.textViewAppPackage.text = app.packageName
            holder.b.imageViewIcon.setImageDrawable(app.icon)
            holder.b.checkBoxAppListItem.isChecked = selected.contains(app.packageName)
            holder.b.root.setOnClickListener {
                if (selected.contains(app.packageName)) selected.remove(app.packageName) else selected.add(app.packageName)
                holder.b.checkBoxAppListItem.isChecked = selected.contains(app.packageName)
                onChange()
            }
        }
    }
}
