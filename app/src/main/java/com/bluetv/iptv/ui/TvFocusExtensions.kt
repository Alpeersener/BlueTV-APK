package com.bluetv.iptv.ui

import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bluetv.iptv.R
import com.google.android.material.tabs.TabLayout

fun View.applyTvFocusAnimation(scaleFactor: Float = 1.04f) {
    this.isFocusable = true
    this.isFocusableInTouchMode = false
    this.setOnFocusChangeListener { v, hasFocus ->
        val targetScale = if (hasFocus) scaleFactor else 1.0f
        v.animate()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(140)
            .start()
        v.elevation = if (hasFocus) 12f else 2f
    }
}

fun setupTvSeasonTabs(
    tabLayout: TabLayout,
    seasons: List<Int>,
    rvEpisodes: RecyclerView,
    onSeasonSelected: (Int) -> Unit
) {
    tabLayout.removeAllTabs()
    seasons.forEach { seasonNum ->
        tabLayout.addTab(tabLayout.newTab().setText("$seasonNum. Sezon").setTag(seasonNum))
    }

    val tabStrip = tabLayout.getChildAt(0) as? ViewGroup ?: return
    for (i in 0 until tabStrip.childCount) {
        val tabView = tabStrip.getChildAt(i)
        tabView.isFocusable = true
        tabView.isFocusableInTouchMode = false
        tabView.setBackgroundResource(R.drawable.bg_tv_focus_selector)

        tabView.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                tabLayout.getTabAt(i)?.select()
                onSeasonSelected(seasons[i])
            }
        }

        tabView.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (i < tabStrip.childCount - 1) {
                            tabStrip.getChildAt(i + 1).requestFocus()
                        }
                        return@setOnKeyListener true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (i > 0) {
                            tabStrip.getChildAt(i - 1).requestFocus()
                        }
                        return@setOnKeyListener true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        rvEpisodes.layoutManager?.findViewByPosition(0)?.requestFocus()
                        return@setOnKeyListener true
                    }
                }
            }
            false
        }
    }
}
