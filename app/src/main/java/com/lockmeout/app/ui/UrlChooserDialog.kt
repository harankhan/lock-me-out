package com.lockmeout.app.ui
import android.os.Bundle
import com.lockmeout.app.R

import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lockmeout.app.databinding.DialogChooseUrlsBinding

class UrlChooserDialog(
    context: Context,
    preselected: Set<String>,
    private val onResult: (Set<String>) -> Unit
) : Dialog(context) {

    private lateinit var binding: DialogChooseUrlsBinding
    private val urls = preselected.toMutableList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogChooseUrlsBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        binding.recyclerViewUrls.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewUrls.adapter = Adapter()

        binding.buttonAddUrl.setOnClickListener {
            val v = binding.editTextUrl.text?.toString()?.trim()?.lowercase() ?: ""
            if (v.isNotEmpty() && !urls.contains(v)) {
                urls.add(v); binding.editTextUrl.text?.clear(); binding.recyclerViewUrls.adapter?.notifyItemInserted(urls.size - 1)
            }
        }
        binding.textViewButtonNegative.setOnClickListener { dismiss() }
        binding.textViewButtonPositive.setOnClickListener { onResult(urls.toSet()); dismiss() }
    }

    private inner class Adapter : RecyclerView.Adapter<Adapter.VH>() {
        inner class VH(val v: TextView) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(p: ViewGroup, vt: Int): VH {
            val t = TextView(context).apply {
                setPadding(24, 16, 24, 16); textSize = 16f
                setTextColor(context.getColor(com.lockmeout.app.R.color.matte_text))
            }
            return VH(t)
        }
        override fun getItemCount() = urls.size
        override fun onBindViewHolder(h: VH, i: Int) {
            h.v.text = urls[i]
            h.v.setOnClickListener { urls.removeAt(i); notifyDataSetChanged() }
        }
    }
}
