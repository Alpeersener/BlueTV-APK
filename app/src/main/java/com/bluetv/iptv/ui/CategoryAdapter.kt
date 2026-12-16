package com.bluetv.iptv.ui

import android.app.AlertDialog
import android.graphics.Color
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bluetv.iptv.R
import com.bluetv.iptv.model.CategoryItem
import java.util.Collections

class CategoryAdapter(
    private val items: MutableList<CategoryItem>,
    private val onCategorySelected: (CategoryItem) -> Unit,
    private val onCategoriesUpdated: (List<CategoryItem>) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    private var movingPosition: Int = RecyclerView.NO_POSITION

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(android.R.id.text1)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        view.setBackgroundResource(R.drawable.bg_tv_focus_selector)
        view.applyTvFocusAnimation(1.03f)
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item = items[position]
        val isMoving = position == movingPosition

        holder.tvName.text = when {
            isMoving -> "▲▼ ${item.categoryName} (Taşınıyor)"
            !item.isVisible -> "${item.categoryName} [Gizli]"
            else -> item.categoryName
        }
        holder.tvName.setTextColor(
            when {
                isMoving -> Color.parseColor("#F59E0B")
                !item.isVisible -> Color.parseColor("#64748B")
                else -> Color.parseColor("#F8FAFC")
            }
        )

        holder.itemView.setOnClickListener {
            if (movingPosition != RecyclerView.NO_POSITION) {
                movingPosition = RecyclerView.NO_POSITION
                onCategoriesUpdated(items)
                notifyDataSetChanged()
            } else {
                onCategorySelected(item)
            }
        }

        holder.itemView.setOnLongClickListener {
            showCategoryOptionsDialog(holder.itemView, holder.bindingAdapterPosition)
            true
        }

        holder.itemView.setOnKeyListener { _, keyCode, event ->
            val pos = holder.bindingAdapterPosition
            if (event.action == KeyEvent.ACTION_DOWN && movingPosition == pos && pos != RecyclerView.NO_POSITION) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (pos > 0) {
                            Collections.swap(items, pos, pos - 1)
                            movingPosition = pos - 1
                            notifyItemMoved(pos, pos - 1)
                        }
                        return@setOnKeyListener true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (pos < items.size - 1) {
                            Collections.swap(items, pos, pos + 1)
                            movingPosition = pos + 1
                            notifyItemMoved(pos, pos + 1)
                        }
                        return@setOnKeyListener true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        movingPosition = RecyclerView.NO_POSITION
                        onCategoriesUpdated(items)
                        notifyDataSetChanged()
                        return@setOnKeyListener true
                    }
                }
            }
            false
        }
    }

    private fun showCategoryOptionsDialog(anchor: View, position: Int) {
        if (position == RecyclerView.NO_POSITION) return
        val item = items[position]
        val toggleLabel = if (item.isVisible) "Kategoriyi Gizle" else "Kategoriyi Göster"

        AlertDialog.Builder(anchor.context)
            .setTitle(item.categoryName)
            .setItems(arrayOf("Sırasını Değiştir (Taşı)", toggleLabel)) { _, which ->
                when (which) {
                    0 -> {
                        movingPosition = position
                        notifyItemChanged(position)
                    }
                    1 -> {
                        item.isVisible = !item.isVisible
                        onCategoriesUpdated(items)
                        notifyItemChanged(position)
                    }
                }
            }
            .show()
    }

    override fun getItemCount(): Int = items.size
}
