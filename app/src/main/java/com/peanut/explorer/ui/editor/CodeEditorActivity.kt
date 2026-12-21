package com.peanut.explorer.ui.editor

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.peanut.explorer.databinding.ActivityCodeEditorBinding
import io.github.rosemoe.sora.langs.java.JavaLanguage
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Peanut Explorer's own built-in code editor, in place of shelling out to whatever text
 * app the user has installed. Opens any text file by path (a decompiled smali/XML file
 * from Apktool-Kit's output, a picked file from Explorer, or any plain file) with syntax
 * highlighting and saves back in place.
 *
 * Backed by Sora Editor (io.github.Rosemoe.sora-editor) rather than a hand-rolled EditText
 * + regex highlighter — real line numbers, real undo/redo, real large-file handling.
 *
 * TODO(skeleton): language selection below only wires up Java highlighting for .java/.kt
 * and falls back to plain text for everything else. Smali syntax specifically has no
 * ready-made TextMate grammar bundled yet — bundling a `smali.tmLanguage.json` grammar
 * asset (several exist on GitHub under permissive licenses) is the natural next step so
 * decompiled Apktool-Kit output gets real highlighting instead of plain monospace text.
 *
 * TODO(skeleton): saving currently only writes to a plain java.io.File path, which works
 * for files already copied into this app's own storage (e.g. via Game Extracter or
 * Apktool-Kit's decompile output) but NOT for editing another app's files directly — that
 * would need to route the write through ShizukuManager's shell bridge instead.
 */
class CodeEditorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCodeEditorBinding
    private var targetFile: File? = null

    companion object {
        private const val EXTRA_FILE_PATH = "extra_file_path"

        fun launch(context: Context, filePath: String) {
            context.startActivity(
                Intent(context, CodeEditorActivity::class.java)
                    .putExtra(EXTRA_FILE_PATH, filePath)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCodeEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_FILE_PATH)
        if (path == null) {
            Toast.makeText(this, "No file path given", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        targetFile = File(path)
        binding.filePathLabel.text = path
        applyLanguageFor(path)
        loadFile()

        binding.saveButton.setOnClickListener { saveFile() }
    }

    private fun applyLanguageFor(path: String) {
        val editor = binding.codeEditor
        editor.setEditorLanguage(
            when (path.substringAfterLast('.', "").lowercase()) {
                "java", "kt" -> JavaLanguage()
                // TODO: "smali" -> a bundled smali TextMate grammar once added to assets/
                // "xml" -> TextMateLanguage.create("xml.tmLanguage.json", ...) once the
                //          XML grammar asset + theme are bundled
                else -> null // plain text, no highlighting, until a grammar exists for it
            }
        )
    }

    private fun loadFile() {
        val file = targetFile ?: return
        lifecycleScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching { file.readText() }.getOrElse { "// Couldn't read file: ${it.message}" }
            }
            binding.codeEditor.setText(content)
        }
    }

    private fun saveFile() {
        val file = targetFile ?: return
        val content = binding.codeEditor.text.toString()
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { file.writeText(content) }.isSuccess
            }
            Toast.makeText(
                this@CodeEditorActivity,
                if (ok) "Saved" else "Save failed — this file may need Shizuku write access",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.codeEditor.release()
    }
}
