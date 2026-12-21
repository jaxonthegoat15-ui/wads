package com.peanut.explorer.core.apktool

import android.content.Context
import com.peanut.explorer.core.shizuku.ShizukuManager
import java.io.File

sealed class ApktoolStep {
    data class Decompile(val apkPath: String, val outDir: String) : ApktoolStep()
    data class Compile(val projectDir: String, val outApk: String) : ApktoolStep()
    data class ZipAlign(val inApk: String, val outApk: String) : ApktoolStep()
    data class Sign(val apkPath: String, val keystorePath: String, val keystorePass: String, val keyAlias: String) : ApktoolStep()
    data class Verify(val apkPath: String) : ApktoolStep()
}

data class ApktoolResult(val success: Boolean, val log: String)

/**
 * 1:1-with-apktool pipeline: decompile -> edit -> compile -> zipalign -> sign -> verify.
 *
 * Design: rather than reimplementing apktool/aapt2/apksigner's parsing logic, this ships
 * the real jars/binaries (apktool.jar, aapt2, build-tools' zipalign + apksigner, a debug
 * keystore) as app assets, extracts them to [Context.getFilesDir] on first run, and invokes
 * them exactly as the apktool-kit desktop app does — but through Shizuku's shell-UID
 * process instead of a desktop JVM, since that's what lets this run unrooted on-device.
 *
 * Each binary needed:
 *  - apktool.jar       -> run via `app_process` / embedded JVM shim calling its Main class
 *  - aapt2              -> Android build-tools, matched to compileSdk
 *  - zipalign           -> Android build-tools
 *  - apksigner.jar      -> Android build-tools
 *  - debug.keystore     -> generated on first run with keytool if the user has no keystore
 *
 * TODO(skeleton): apktool.jar needs a JVM to run, and Android devices don't ship one.
 * Options to resolve, not yet decided:
 *   (a) bundle a minimal JVM (e.g. via a project like "Dalvik-less JVM" / GraalVM native-image
 *       ahead-of-time compiled per ABI) — heavy but fully self-contained;
 *   (b) port the decompile/compile steps to pure-Kotlin equivalents of aapt2+smali/baksmali
 *       (smali/baksmali *do* run fine on the JVM-less Android runtime since they're plain
 *       Java/Kotlin bytecode, so this is the more realistic path for decompile/compile);
 *   (c) shell out to a Termux/proot environment if present, as a fallback.
 *  Recommendation for the next build pass: (b), using smali/baksmali + a Kotlin AXML/ARSC
 *  reader for resources.arsc + AndroidManifest.xml, and aapt2 only for final repackaging
 *  (aapt2 itself is already a native ELF binary with Android-ABI builds available, so it
 *  runs fine standalone — unlike apktool.jar it needs no JVM).
 */
class ApktoolKit(private val context: Context) {

    private val toolsDir: File by lazy { File(context.filesDir, "apktool-kit").apply { mkdirs() } }

    fun ensureToolsExtracted(): ApktoolResult {
        // TODO: copy aapt2 / zipalign / apksigner.jar / smali+baksmali jars out of assets/tools/<abi>/
        // into toolsDir, chmod +x the native binaries. Stubbed until the asset payload is added.
        return ApktoolResult(success = false, log = "Tool payload not yet bundled in assets/tools/")
    }

    fun run(step: ApktoolStep): ApktoolResult {
        if (!ShizukuManager.isReady()) {
            return ApktoolResult(false, "Shizuku permission not granted — grant it from the home screen first.")
        }
        return when (step) {
            is ApktoolStep.Decompile -> decompile(step)
            is ApktoolStep.Compile -> compile(step)
            is ApktoolStep.ZipAlign -> zipAlign(step)
            is ApktoolStep.Sign -> sign(step)
            is ApktoolStep.Verify -> verify(step)
        }
    }

    private fun decompile(step: ApktoolStep.Decompile): ApktoolResult {
        // Real apktool: `java -jar apktool.jar d <apk> -o <outDir>`
        // Planned on-device path (see class doc, option b): baksmali for classes*.dex,
        // a Kotlin ARSC reader for resources.arsc -> res/values/*.xml, and AXML decode
        // for AndroidManifest.xml. All three are independent sub-tasks, each stubbed below.
        return ApktoolResult(false, "decompile(): dex->smali / arsc->res / axml->xml pipeline not yet implemented")
    }

    private fun compile(step: ApktoolStep.Compile): ApktoolResult {
        // Real apktool: `java -jar apktool.jar b <projectDir> -o <outApk>`
        // Planned: smali assembler -> classes.dex, aapt2 (native binary, no JVM needed) to
        // repackage res/ + AndroidManifest.xml back into a base APK shell.
        return ApktoolResult(false, "compile(): smali assembler + aapt2 repackage not yet implemented")
    }

    private fun zipAlign(step: ApktoolStep.ZipAlign): ApktoolResult {
        // zipalign is a small, well-documented alignment pass over the zip's local headers;
        // this one is realistic to reimplement directly in Kotlin without any native binary,
        // unlike aapt2/apktool. Candidate for first real implementation.
        return ApktoolResult(false, "zipAlign(): 4-byte boundary realignment not yet implemented")
    }

    private fun sign(step: ApktoolStep.Sign): ApktoolResult {
        // Real apksigner: `apksigner sign --ks <keystore> --ks-pass pass:<pass> -a... <apk>`
        // On-device equivalent: java.security.KeyStore + java.util.jar APIs can produce a
        // v1 (JAR) signature with zero native deps; v2/v3 (APK Signing Block) needs a small
        // from-scratch implementation of Google's APK Signature Scheme v2 — doable, not done.
        return ApktoolResult(false, "sign(): v1 JAR signing via java.security.KeyStore not yet wired up")
    }

    private fun verify(step: ApktoolStep.Verify): ApktoolResult {
        // Mirrors `apksigner verify --verbose <apk>` — confirms signing block integrity and
        // reports which scheme(s) (v1/v2/v3/v4) are present.
        return ApktoolResult(false, "verify(): signature block inspection not yet implemented")
    }
}
