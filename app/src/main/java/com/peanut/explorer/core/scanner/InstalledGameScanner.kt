package com.peanut.explorer.core.scanner

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.peanut.explorer.core.unity.UnityAssetReader
import com.peanut.explorer.core.unity.models.ScannedGameEntry
import java.util.zip.ZipFile

/**
 * Walks every installed package, opens each APK as a zip (no extraction needed for this
 * pass), and flags the ones that look like Unity games: presence of libunity.so / il2cpp
 * or a `assets/bin/Data/` tree. This part doesn't need Shizuku — PackageManager.getInstalledApplications
 * plus opening the APK's own zip (every app can read its own + other apps' public APK files
 * on API 26+ without extra permission beyond QUERY_ALL_PACKAGES) is enough.
 *
 * Reading another app's *private* data dir (/data/data/<pkg>/...) for OBB-delivered assets
 * does need Shizuku — that path is marked TODO below and left for the Shizuku-backed file
 * access module once it exists.
 */
class InstalledGameScanner(private val context: Context) {

    private val unityAssetFilePatterns = listOf(
        "assets/bin/Data/globalgamemanagers",
        "assets/bin/Data/level0",
        "assets/bin/Data/sharedassets0.assets",
        "assets/bin/Data/resources.assets"
    )

    fun scanInstalledGames(): List<ScannedGameEntry> {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        return apps.mapNotNull { appInfo ->
            if (appInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0) return@mapNotNull null
            runCatching { inspectApk(appInfo) }.getOrNull()
        }.filter { it.assetFiles.isNotEmpty() || it.il2cpp } // only surface Unity-looking apps
    }

    private fun inspectApk(appInfo: ApplicationInfo): ScannedGameEntry? {
        val apkPath = appInfo.sourceDir ?: return null
        val pm = context.packageManager
        val label = appInfo.loadLabel(pm).toString()

        var il2cpp = false
        val foundAssetFiles = mutableListOf<String>()

        ZipFile(apkPath).use { zip ->
            for (entry in zip.entries()) {
                val name = entry.name
                if (name.endsWith("libil2cpp.so")) il2cpp = true
                if (unityAssetFilePatterns.any { name == it }) {
                    foundAssetFiles.add(name)
                }
            }
        }

        if (foundAssetFiles.isEmpty() && !il2cpp) return null

        val versionGuess = foundAssetFiles
            .firstOrNull { it.endsWith("globalgamemanagers") }
            ?.let { tryReadUnityVersion(apkPath, it) }

        return ScannedGameEntry(
            packageName = appInfo.packageName,
            displayName = label,
            apkPath = apkPath,
            unityVersionGuess = versionGuess,
            il2cpp = il2cpp,
            assetFiles = foundAssetFiles
        )
    }

    private fun tryReadUnityVersion(apkPath: String, entryName: String): String? {
        // TODO: UnityAssetReader currently takes a plain file path (RandomAccessFile), but
        // globalgamemanagers here lives *inside* the APK zip. Extract it to a cache file
        // first (small, a few hundred KB typically), then hand that path to UnityAssetReader.
        // Left unimplemented in this skeleton pass — see ApktoolFragment TODO list.
        return null
    }
}
