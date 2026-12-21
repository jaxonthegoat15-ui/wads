package com.peanut.explorer.ui.browser

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.peanut.explorer.databinding.ActivityFileBrowserBinding
import com.peanut.explorer.ui.editor.CodeEditorActivity
import java.io.File

/**
 * Browses a plain on-device directory (an extracted APK's output folder, an Apktool-Kit
 * decompile output once that lands, this app's own cache) and opens any tapped file
 * straight into CodeEditorActivity with its contents already loaded — "edit files and it
 * brings you to the code editor with the code on the file", directly.
 *
 * Deliberately works on a java.io.File root rather than a SAF tree Uri: the two real entry
 * points today are Game Extracter's output dir and (once implemented) Apktool-Kit's
 * decompile output dir, both already plain app-accessible paths — no document-tree
 * permission dance needed for either.
 */
class FileBrowserActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFileBrowserBinding
    private lateinit var rootDir: File
    private lateinit var currentDir: File
    private val adapter = FileBrowserAdapter { entry -> onEntryClicked(entry) }

    companion object {
        private const val EXTRA_ROOT_DIR = "extra_root_dir"

        fun launch(context: Context, rootDirPath: String) {
            context.startActivity(
                Intent(context, FileBrowserActivity::class.java)
                    .putExtra(EXTRA_ROOT_DIR, rootDirPath)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFileBrowserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(EXTRA_ROOT_DIR)
        val dir = path?.let { File(it) }
        if (dir == null || !dir.exists() || !dir.isDirectory) {
            Toast.makeText(this, "That folder doesn't exist (yet): $path", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        rootDir = dir
        currentDir = dir

        binding.fileList.layoutManager = LinearLayoutManager(this)
        binding.fileList.adapter = adapter
        binding.upButton.setOnClickListener { navigateUp() }

        showDirectory(currentDir)
    }

    private fun onEntryClicked(entry: FileEntry) {
        if (entry.isDirectory) {
            currentDir = entry.file
            showDirectory(currentDir)
        } else {
            CodeEditorActivity.launch(this, entry.file.absolutePath)
        }
    }

    private fun navigateUp() {
        val parent = currentDir.parentFile
        if (parent == null || currentDir == rootDir) {
            finish()
            return
        }
        currentDir = parent
        showDirectory(currentDir)
    }

    private fun showDirectory(dir: File) {
        binding.currentPathLabel.text = dir.absolutePath.removePrefix(rootDir.parentFile?.absolutePath ?: "")
        binding.upButton.isEnabled = dir != rootDir

        val entries = (dir.listFiles() ?: emptyArray())
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { FileEntry(it, it.isDirectory) }

        adapter.submit(entries)
        binding.emptyState.visibility = if (entries.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    override fun onBackPressed() {
        if (currentDir != rootDir) {
            navigateUp()
        } else {
            super.onBackPressed()
        }
    }
}
