package com.peanut.explorer.ui

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.peanut.explorer.core.apktool.ApktoolKit
import com.peanut.explorer.core.apktool.ApktoolResult
import com.peanut.explorer.core.apktool.ApktoolStep
import com.peanut.explorer.databinding.FragmentApktoolBinding
import com.peanut.explorer.ui.browser.FileBrowserActivity
import com.peanut.explorer.ui.editor.CodeEditorActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * "Apktool-Kit" tab: one button per apktool stage. Every button currently reports "not yet
 * implemented" from ApktoolKit (see that class's doc comment for the real plan — porting
 * smali/baksmali + a Kotlin ARSC/AXML reader, using aapt2 as a native binary for the final
 * repackage, and a from-scratch v1/v2 APK signer). Wiring is real; the backend isn't.
 *
 * "Open in Code Editor" is a genuinely working shortcut into CodeEditorActivity: it picks
 * any file, copies it into this app's cache, and opens it in the built-in editor so a
 * decompiled smali/XML file can be hand-edited before being fed back into compile().
 */
class ApktoolFragment : Fragment() {

    private var _binding: FragmentApktoolBinding? = null
    private val binding get() = _binding!!
    private lateinit var kit: ApktoolKit

    // TODO: replace with the real "project" dir once the file-picker TODO further down is
    // done. Kept as one field so the decompile button and the browse button always agree
    // on where the project lives.
    private var currentProjectDir: String = "/path/to/out"

    private val editorFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { openInCodeEditor(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentApktoolBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        kit = ApktoolKit(requireContext())

        binding.openEditorButton.setOnClickListener {
            editorFilePicker.launch(arrayOf("*/*"))
        }

        binding.decompileButton.setOnClickListener {
            run(ApktoolStep.Decompile(apkPath = "/path/to/target.apk", outDir = currentProjectDir))
        }
        binding.compileButton.setOnClickListener {
            run(ApktoolStep.Compile(projectDir = currentProjectDir, outApk = "/path/to/rebuilt.apk"))
        }
        binding.browseDecompiledButton.setOnClickListener {
            FileBrowserActivity.launch(requireContext(), currentProjectDir)
        }
        binding.zipalignButton.setOnClickListener {
            run(ApktoolStep.ZipAlign(inApk = "/path/to/rebuilt.apk", outApk = "/path/to/aligned.apk"))
        }
        binding.signButton.setOnClickListener {
            run(
                ApktoolStep.Sign(
                    apkPath = "/path/to/aligned.apk",
                    keystorePath = "/path/to/debug.keystore",
                    keystorePass = "android",
                    keyAlias = "androiddebugkey"
                )
            )
        }
        binding.verifyButton.setOnClickListener {
            run(ApktoolStep.Verify(apkPath = "/path/to/aligned.apk"))
        }

        // TODO: replace the hardcoded /path/to/... placeholders above with a real
        // Storage Access Framework file picker + a "project" concept that remembers
        // which apk/outDir pair is currently being worked on across steps.
    }

    private fun openInCodeEditor(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            val path = withContext(Dispatchers.IO) { copyUriToEditableCache(uri) }
            if (path == null) {
                binding.logOutput.text = "Couldn't open that file for editing."
                return@launch
            }
            CodeEditorActivity.launch(requireContext(), path)
        }
    }

    /** Sora Editor + our save path both need a plain java.io.File, so SAF Uris land in cache first. */
    private fun copyUriToEditableCache(uri: Uri): String? {
        val resolver = requireContext().contentResolver
        val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        } ?: "picked_file.smali"

        val input = resolver.openInputStream(uri) ?: return null
        val out = File(requireContext().cacheDir, name)
        input.use { ins -> out.outputStream().use { ins.copyTo(it) } }
        return out.absolutePath
    }

    private fun run(step: ApktoolStep) {
        binding.logOutput.text = "Running…"
        viewLifecycleOwner.lifecycleScope.launch {
            val result: ApktoolResult = withContext(Dispatchers.IO) { kit.run(step) }
            binding.logOutput.text = result.log
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
