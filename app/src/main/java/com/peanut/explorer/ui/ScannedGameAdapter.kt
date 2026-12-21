package com.peanut.explorer.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.peanut.explorer.core.unity.models.ScannedGameEntry
import com.peanut.explorer.databinding.ItemScannedGameBinding

class ScannedGameAdapter(
    private val onClick: (ScannedGameEntry) -> Unit
) : RecyclerView.Adapter<ScannedGameAdapter.ViewHolder>() {

    private val items = mutableListOf<ScannedGameEntry>()

    fun submit(newItems: List<ScannedGameEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged() // TODO: swap for DiffUtil once list edits get frequent
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScannedGameBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemScannedGameBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: ScannedGameEntry) {
            binding.gameName.text = entry.displayName
            binding.packageName.text = entry.packageName
            binding.gameMeta.text = buildString {
                append(if (entry.il2cpp) "IL2CPP" else "Mono")
                entry.unityVersionGuess?.let { append(" · Unity $it") }
                append(" · ${entry.assetFiles.size} asset file(s)")
            }
            binding.root.setOnClickListener { onClick(entry) }
        }
    }
}
