package com.peanut.explorer.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.peanut.explorer.core.scanner.InstalledGameScanner
import com.peanut.explorer.core.unity.UnityAssetReader
import com.peanut.explorer.core.unity.models.ScannedGameEntry
import com.peanut.explorer.databinding.FragmentVersionSnatcherBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/**
 * Tab: "Version Snatcher" — the original idea, kept narrow on purpose: scan installed
 * games, tap one, see what Unity editor version built it. That's it.
 *
 * Earlier drafts of this tool talked about also grabbing matching .so/.dll "compatibility"
 * files for modding. That's dropped here deliberately — this tab only ever reports the
 * Unity version string pulled from the game's own globalgamemanagers/level0 file; it does
 * not extract, bundle, or match any .so/.dll payloads. (For raw file pulls, use the
 * "Game Extracter" tab; for browsing an asset file's contents, use "Explorer".)
 */
class VersionSnatcherFragment : Fragment() {

    private var _binding: FragmentVersionSnatcherBinding? = null
    private val binding get() = _binding!!
    private val adapter = ScannedGameAdapter { entry -> onGameSelected(entry) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVersionSnatcherBinding.inflate(inflater, container, false)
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
        binding.versionResult.visibility = View.GONE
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
        binding.versionResult.visibility = View.VISIBLE
        binding.versionResult.text = "Reading Unity version from ${entry.displayName}..."
        viewLifecycleOwner.lifecycleScope.launch {
            val version = withContext(Dispatchers.IO) { readUnityVersion(entry) }
            binding.versionResult.text = version?.let {
                "${entry.displayName}\nUnity editor version: $it"
            } ?: "Couldn't determine the Unity version for ${entry.displayName} " +
                "(no globalgamemanagers/level0 found, or header didn't parse)."
        }
    }

    /** Extracts globalgamemanagers (or level0 as a fallback) from the APK zip and reads its header. */
    private fun readUnityVersion(entry: ScannedGameEntry): String? {
        val candidate = entry.assetFiles.firstOrNull { it.endsWith("globalgamemanagers") }
            ?: entry.assetFiles.firstOrNull { it.endsWith("level0") }
            ?: return null

        val cacheFile = File(requireContext().cacheDir, "version_snatcher_tmp.bin")
        ZipFile(entry.apkPath).use { zip ->
            val zipEntry = zip.getEntry(candidate) ?: return null
            zip.getInputStream(zipEntry).use { ins ->
                cacheFile.outputStream().use { out -> ins.copyTo(out) }
            }
        }

        return runCatching { UnityAssetReader(cacheFile.absolutePath).readHeader().unityVersion }.getOrNull()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
