package com.peanut.explorer.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.peanut.explorer.core.extractor.ApkExtractor
import com.peanut.explorer.core.scanner.InstalledGameScanner
import com.peanut.explorer.core.unity.models.ScannedGameEntry
import com.peanut.explorer.databinding.FragmentGameExtracterBinding
import com.peanut.explorer.ui.browser.FileBrowserActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Tab: "Game Extracter" — scans installed apps, flags Unity/il2cpp games, and pulls the
 * base + split APK(s) of whichever one is tapped out to app-external storage
 * (Android/data/com.peanut.explorer/files/PeanutExplorer/extracted/<package>/). No Shizuku
 * needed - APK source files are world-readable by design, see ApkExtractor's doc comment.
 *
 * After a successful extraction, "Browse extracted files" opens FileBrowserActivity on that
 * output folder — tapping any file there goes straight into the built-in code editor with
 * its contents loaded, no separate file-pick step.
 */
class GameExtracterFragment : Fragment() {

    private var _binding: FragmentGameExtracterBinding? = null
    private val binding get() = _binding!!
    private val adapter = ScannedGameAdapter { entry -> onGameSelected(entry) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGameExtracterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.gameList.layoutManager = LinearLayoutManager(requireContext())
        binding.gameList.adapter = adapter
        binding.scanButton.setOnClickListener { runScan() }
    }

    private fun runScan() {
        binding.progress.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE
        binding.extractStatus.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            val results = withContext(Dispatchers.IO) {
                InstalledGameScanner(requireContext()).scanInstalledGames()
            }
            binding.progress.visibility = View.GONE
            adapter.submit(results)
            binding.emptyState.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun onGameSelected(entry: ScannedGameEntry) {
        binding.extractStatus.visibility = View.VISIBLE
        binding.extractStatus.text = "Extracting ${entry.displayName}..."
        binding.browseButton.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            val appInfo = withContext(Dispatchers.IO) {
                runCatching {
                    requireContext().packageManager.getApplicationInfo(entry.packageName, 0)
                }.getOrNull()
            }
            if (appInfo == null) {
                binding.extractStatus.text = "Couldn't look up ${entry.packageName}."
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                ApkExtractor.extract(requireContext(), appInfo)
            }
            binding.extractStatus.text = if (result.success) {
                "Extracted ${result.filesCopied.size} file(s) to:\n${result.outputDir}"
            } else {
                "Extraction failed: ${result.error}"
            }

            if (result.success && result.outputDir != null) {
                binding.browseButton.visibility = View.VISIBLE
                binding.browseButton.setOnClickListener {
                    FileBrowserActivity.launch(requireContext(), result.outputDir)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
