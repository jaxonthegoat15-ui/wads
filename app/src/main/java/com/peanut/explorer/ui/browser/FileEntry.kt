package com.peanut.explorer.ui.browser

import java.io.File

data class FileEntry(val file: File, val isDirectory: Boolean) {
    val name: String get() = file.name
    val sizeLabel: String
        get() = if (isDirectory) "folder" else formatBytes(file.length())

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "${bytes / (1024 * 1024)} MB"
    }
}
