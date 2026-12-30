package com.android.calc.helper

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TargetAdapter(
    private val items: List<TargetApp>,
    private val onClick: (TargetApp) -> Unit
) : RecyclerView.Adapter<TargetAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.ivIcon)
        val label: TextView = v.findViewById(R.id.tvLabel)
        val pkg: TextView = v.findViewById(R.id.tvPkg)
        val check: CheckBox = v.findViewById(R.id.cbSelect)
        val preview: ImageView = v.findViewById(R.id.ivPreview)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_target_app, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val app = items[pos]
        h.icon.setImageDrawable(app.icon)
        h.label.text = app.label
        h.pkg.text = app.packageName
        h.check.isChecked = app.selected
        h.itemView.setOnClickListener { onClick(app) }
        h.check.setOnClickListener { onClick(app) }
        if (app.imagePath != null) {
            h.preview.setImageBitmap(BitmapFactory.decodeFile(app.imagePath))
            h.preview.visibility = View.VISIBLE
        } else {
            h.preview.visibility = View.GONE
        }
    }

    override fun getItemCount() = items.size
}
