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
import com.lockmeout.app.data.Location
import com.lockmeout.app.databinding.DialogChooseLocationsBinding

class LocationChooserDialog(
    context: Context,
    preselected: List<Location>,
    private val onResult: (List<Location>) -> Unit
) : Dialog(context) {

    private lateinit var binding: DialogChooseLocationsBinding
    private val locations = preselected.toMutableList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogChooseLocationsBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        binding.recyclerViewLocations.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewLocations.adapter = Adapter()

        binding.buttonAddLocation.setOnClickListener {
            val name = binding.editTextLocationName.text?.toString()?.trim() ?: ""
            val lat = binding.editTextLocationLat.text?.toString()?.toDoubleOrNull()
            val lng = binding.editTextLocationLng.text?.toString()?.toDoubleOrNull()
            val rad = binding.editTextLocationRadius.text?.toString()?.toIntOrNull() ?: 100
            if (name.isNotEmpty() && lat != null && lng != null) {
                locations.add(Location(name, lat, lng, rad))
                binding.editTextLocationName.text?.clear()
                binding.editTextLocationLat.text?.clear()
                binding.editTextLocationLng.text?.clear()
                binding.editTextLocationRadius.text?.clear()
                binding.recyclerViewLocations.adapter?.notifyItemInserted(locations.size - 1)
            }
        }
        binding.textViewButtonNegative.setOnClickListener { dismiss() }
        binding.textViewButtonPositive.setOnClickListener { onResult(locations.toList()); dismiss() }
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
        override fun getItemCount() = locations.size
        override fun onBindViewHolder(h: VH, i: Int) {
            val loc = locations[i]
            h.v.text = "${loc.name} (${loc.lat}, ${loc.lng}) r=${loc.radius}m"
            h.v.setOnClickListener { locations.removeAt(i); notifyDataSetChanged() }
        }
    }
}
