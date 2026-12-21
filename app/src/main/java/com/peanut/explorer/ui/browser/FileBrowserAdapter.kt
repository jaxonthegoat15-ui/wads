package com.peanut.explorer.ui.browser

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.peanut.explorer.databinding.ItemFileBrowserEntryBinding

class FileBrowserAdapter(
    private val onClick: (FileEntry) -> Unit
) : RecyclerView.Adapter<FileBrowserAdapter.ViewHolder>() {

    private val items = mutableListOf<FileEntry>()

    fun submit(newItems: List<FileEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFileBrowserEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemFileBrowserEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: FileEntry) {
            binding.entryIcon.text = if (entry.isDirectory) "[dir]" else "[.]"
            binding.entryName.text = entry.name
            binding.entrySize.text = entry.sizeLabel
            binding.root.setOnClickListener { onClick(entry) }
        }
    }
}
