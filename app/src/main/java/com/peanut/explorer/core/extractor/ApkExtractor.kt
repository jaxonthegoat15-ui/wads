package com.peanut.explorer.core.extractor

import android.content.Context
import android.content.pm.ApplicationInfo
import java.io.File

data class ExtractResult(val success: Boolean, val outputDir: String?, val filesCopied: List<String>, val error: String? = null)

/**
 * Pulls an installed app's APK(s) out to regular accessible storage so they can be fed
 * into the Explorer tab or the Apktool-Kit tab, or just backed up / shared.
 *
 * This is the "APK extracter" piece: it does NOT need Shizuku. A package's own APK files
 * under /data/app/.../base.apk (+ split_*.apk for split installs) are world-readable by
 * design on Android — any app holding QUERY_ALL_PACKAGES can open them via a plain
 * ApplicationInfo.sourceDir / splitSourceDirs File path, which is exactly what this does.
 *
 * OBB expansion files (/sdcard/Android/obb/<pkg>/) and private app data (/data/data/<pkg>/)
 * are a separate, Shizuku-gated concern — not handled here. See TODO below.
 */
object ApkExtractor {

    fun extract(context: Context, appInfo: ApplicationInfo, destRootDirName: String = "PeanutExplorer/extracted"): ExtractResult {
        val destDir = File(context.getExternalFilesDir(null), "$destRootDirName/${appInfo.packageName}")
        if (!destDir.exists() && !destDir.mkdirs()) {
            return ExtractResult(false, null, emptyList(), "Couldn't create output directory: ${destDir.path}")
        }

        val sourceFiles = buildList {
            appInfo.sourceDir?.let { add(File(it)) }
            appInfo.splitSourceDirs?.forEach { add(File(it)) }
        }

        if (sourceFiles.isEmpty()) {
            return ExtractResult(false, null, emptyList(), "No source APK found for ${appInfo.packageName}")
        }

        val copied = mutableListOf<String>()
        for (src in sourceFiles) {
            runCatching {
                val dest = File(destDir, src.name)
                src.copyTo(dest, overwrite = true)
                copied.add(dest.absolutePath)
            }.onFailure {
                return ExtractResult(false, destDir.absolutePath, copied, "Failed copying ${src.name}: ${it.message}")
            }
        }

        return ExtractResult(true, destDir.absolutePath, copied)

        // TODO(obb/private-data): OBB files under /sdcard/Android/obb/<pkg>/ are readable
        // the same way as the APK on most devices (public external storage) — add a second
        // pass here once there's a confirmed need. Anything under /data/data/<pkg>/ needs
        // the Shizuku shell bridge instead (see core/shizuku/ShizukuManager) since that's
        // private-app-storage, not world-readable.
    }
}
