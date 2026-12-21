package com.peanut.explorer.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.peanut.explorer.R
import com.peanut.explorer.core.shizuku.ShizukuManager
import com.peanut.explorer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val tabTitles = listOf("Explorer", "Game Extracter", "Apktool-Kit", "Version Snatcher")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.viewPager.adapter = MainPagerAdapter(this)
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()

        refreshShizukuBanner()
        binding.shizukuBanner.setOnClickListener {
            if (ShizukuManager.isServiceRunning()) {
                ShizukuManager.requestPermission { granted -> refreshShizukuBanner() }
            } else {
                // Shizuku app isn't running — point the user at it instead of silently failing.
                ShizukuNotRunningDialog.show(this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshShizukuBanner()
    }

    private fun refreshShizukuBanner() {
        binding.shizukuBanner.text = when {
            ShizukuManager.isReady() -> getString(R.string.shizuku_ready)
            ShizukuManager.isServiceRunning() -> getString(R.string.shizuku_needs_permission)
            else -> getString(R.string.shizuku_not_running)
        }
    }
}
