package com.peanut.explorer.core.unity

import com.peanut.explorer.core.unity.models.UnityObjectEntry
import com.peanut.explorer.core.unity.models.UnitySerializedFile
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reads Unity's serialized-file format (the binary format behind level0, globalgamemanagers,
 * sharedassets*.assets, resources.assets, and AssetBundle entries once unpacked).
 *
 * This mirrors what UABEA/AssetsTools.NET do on desktop. The header format below (format
 * versions 9 through 22+, covering Unity 5 through 2023.x) is parsed for real; per-object
 * field deserialization against the embedded TypeTree is NOT implemented yet — that needs
 * the full TypeTree-node table + a generic reader keyed off each Unity version's type
 * database, which is the single biggest remaining chunk of this project.
 *
 * TODO(uabea-parity):
 *   1. Parse the embedded TypeTreeNode list per-type (format >= 13 stores it inline).
 *   2. Generic field reader driven by TypeTreeNode (int/float/string/array/ByteSize-aligned).
 *   3. ClassID -> readable name table (port Unity's ClassIDType enum).
 *   4. Dependency ("externals") list parsing for cross-file PathID references.
 *   5. Container path table (from AssetBundle object) to map PathID -> original asset path.
 */
class UnityAssetReader(private val filePath: String) {

    fun readHeader(): UnitySerializedFile {
        RandomAccessFile(filePath, "r").use { raf ->
            // --- Fixed header, big-endian regardless of the file's own data endianness ---
            val metadataSize0 = raf.readInt()
            val fileSize0 = raf.readInt()
            val formatVersion = raf.readInt()
            val dataOffset0 = raf.readInt()

            var metadataSize = metadataSize0.toLong()
            var fileSize = fileSize0.toLong()
            var dataOffset = dataOffset0.toLong()
            var bigEndianData = false

            if (formatVersion >= 9) {
                bigEndianData = raf.readByte().toInt() != 0
                raf.skipBytes(3) // reserved
            }
            if (formatVersion >= 22) {
                // Large-file header: 64-bit sizes/offsets follow instead of the 32-bit ones above.
                metadataSize = raf.readLong().let { if (it != 0L) it else metadataSize }
                fileSize = raf.readLong()
                dataOffset = raf.readLong()
                raf.readLong() // unknown/reserved
            }

            // --- Metadata block (version string lives right at its start) ---
            raf.seek(if (formatVersion >= 22) 48 else 20)
            val order = if (bigEndianData) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN

            if (formatVersion >= 7) {
                val unityVersion = raf.readNullTerminatedAscii()
                val targetPlatform = raf.readIntInOrder(order)

                return UnitySerializedFile(
                    fileName = filePath.substringAfterLast('/'),
                    unityVersion = unityVersion,
                    targetPlatform = targetPlatform,
                    endianness = bigEndianData,
                    objects = emptyList() // populated once the TODOs above land
                )
            }

            // formatVersion < 7 (Unity <= 3.4): no embedded version string in this slot.
            return UnitySerializedFile(
                fileName = filePath.substringAfterLast('/'),
                unityVersion = "unknown (format v$formatVersion, pre-5.x)",
                targetPlatform = -1,
                endianness = bigEndianData,
                objects = emptyList()
            )
        }
    }

    /** Placeholder for the real object-table walk described in the TODOs above. */
    fun readObjectTable(): List<UnityObjectEntry> {
        throw NotImplementedError(
            "Object table parsing needs the TypeTree reader (see TODOs in readHeader doc comment)"
        )
    }

    private fun RandomAccessFile.readNullTerminatedAscii(): String {
        val sb = StringBuilder()
        while (true) {
            val b = readByte()
            if (b.toInt() == 0) break
            sb.append(b.toInt().toChar())
        }
        return sb.toString()
    }

    private fun RandomAccessFile.readIntInOrder(order: ByteOrder): Int {
        val bytes = ByteArray(4)
        readFully(bytes)
        return ByteBuffer.wrap(bytes).order(order).int
    }
}
