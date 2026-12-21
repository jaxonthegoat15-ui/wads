package com.peanut.explorer.ui

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class MainPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = 4

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> ExplorerFragment()
        1 -> GameExtracterFragment()
        2 -> ApktoolFragment()
        3 -> VersionSnatcherFragment()
        else -> error("Unknown tab position $position")
    }
}
