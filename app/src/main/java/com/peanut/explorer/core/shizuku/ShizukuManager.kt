package com.peanut.explorer.core.shizuku

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Single access point for everything that needs elevated-but-not-root privilege:
 * - running `pm`, `cmd package`, `apksigner`, `zipalign` style shell commands
 * - reading other apps' /data/app and /data/data paths for the game scanner
 *
 * All real work happens through Shizuku's provided binder once the user has:
 *   1. Installed + started the Shizuku app (ADB pairing or root starter), and
 *   2. Granted this app permission via requestPermission().
 *
 * Nothing here talks to a rooted su shell — Shizuku is the whole point of
 * avoiding that requirement on a Quest headset.
 */
object ShizukuManager {

    private const val REQUEST_CODE = 9001
    private var initialized = false

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            listeners.forEach { it(granted) }
        }
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        // Shizuku service (re)connected — safe to call isReady()/newProcess() now.
    }

    private val listeners = mutableListOf<(Boolean) -> Unit>()

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
    }

    /** True once Shizuku's service is running AND this app already has permission. */
    fun isReady(): Boolean {
        return try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (t: Throwable) {
            false
        }
    }

    fun isServiceRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (t: Throwable) {
        false
    }

    /** Call from an Activity. Result arrives on [onResult] via the sticky listener above. */
    fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        listeners.add(onResult)
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            onResult(true)
            return
        }
        Shizuku.requestPermission(REQUEST_CODE)
    }

    /**
     * Runs [command] as a Shizuku-elevated process (shell UID, not root) and returns stdout.
     * TODO: for long-running / interactive flows (apktool build, apksigner) switch this to
     * a bound AIDL IRemoteProcess wrapper so output can stream into the UI instead of
     * blocking until exit.
     */
    fun runShellCommand(vararg command: String): String {
        check(isReady()) { "Shizuku not ready — call requestPermission() first" }

        // Shizuku.newProcess is the private-but-reflective API most Shizuku client apps
        // use for this; wrapped here so call sites never touch reflection directly.
        val process = ShizukuProcessBridge.newProcess(command, null, null)
        val output = BufferedReader(InputStreamReader(process.inputStream)).readText()
        process.waitFor()
        return output
    }
}
