package com.peanut.explorer

import android.app.Application
import com.peanut.explorer.core.shizuku.ShizukuManager

class PeanutExplorerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Registers Shizuku binder-received / permission-result listeners for the
        // whole process lifetime, so any screen can check ShizukuManager.isReady().
        ShizukuManager.init(this)
    }
}
