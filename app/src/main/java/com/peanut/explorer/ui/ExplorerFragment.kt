package com.peanut.explorer.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.peanut.explorer.core.unity.UnityAssetReader
import com.peanut.explorer.databinding.FragmentExplorerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * "Explorer" tab: open a level0/globalgamemanagers/sharedassets*.assets file (from the Game
 * Extracter tab's output, or picked manually) and show what UnityAssetReader.readHeader() can currently extract:
 * Unity editor version, target platform, endianness. The object-table browser (asset list,
 * export/import — the actual UABEA-equivalent browsing UI) is blocked on the TypeTree
 * reader TODO in UnityAssetReader and is left as an empty RecyclerView for now.
 */
class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { loadAssetFile(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExplorerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.pickFileButton.setOnClickListener {
            filePicker.launch(arrayOf("*/*"))
        }
    }

    private fun loadAssetFile(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            val cachedPath = withContext(Dispatchers.IO) { copyUriToCache(uri) }
            if (cachedPath == null) {
                binding.headerInfo.text = "Couldn't read that file."
                return@launch
            }
            val header = withContext(Dispatchers.IO) {
                runCatching { UnityAssetReader(cachedPath).readHeader() }.getOrNull()
            }
            binding.headerInfo.text = header?.let {
                """
                File: ${it.fileName}
                Unity version: ${it.unityVersion}
                Target platform code: ${it.targetPlatform}
                Big-endian data: ${it.endianness}

                (Object/asset table browsing not yet implemented — see
                UnityAssetReader TODOs: needs the embedded TypeTree reader.)
                """.trimIndent()
            } ?: "Couldn't parse this as a Unity serialized file."
        }
    }

    private fun copyUriToCache(uri: Uri): String? {
        val input = requireContext().contentResolver.openInputStream(uri) ?: return null
        val out = File(requireContext().cacheDir, "picked_asset.tmp")
        input.use { ins -> out.outputStream().use { ins.copyTo(it) } }
        return out.absolutePath
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
