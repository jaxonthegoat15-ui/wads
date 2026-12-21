package com.peanut.explorer.ui

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object ShizukuNotRunningDialog {
    fun show(context: Context) {
        MaterialAlertDialogBuilder(context)
            .setTitle("Shizuku isn't running")
            .setMessage(
                "This app needs the Shizuku service for signing, decompiling and reading " +
                    "other apps' files without root.\n\n" +
                    "Install Shizuku from GitHub/Play Store, start it via wireless ADB " +
                    "pairing (works great on standalone Quest headsets, no PC needed after " +
                    "first pairing), then come back here and tap this banner again."
            )
            .setPositiveButton("OK", null)
            .show()
    }
}
