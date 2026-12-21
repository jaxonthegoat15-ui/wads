package com.peanut.explorer.core.unity.models

/** One entry inside a Unity serialized file's object table (level0, globalgamemanagers, sharedassets*, resources.assets...). */
data class UnityObjectEntry(
    val pathId: Long,
    val byteStart: Long,
    val byteSize: Long,
    val typeId: Int,
    val classId: Int,          // maps to Unity's ClassID enum (GameObject=1, Transform=4, MonoScript=115, TextAsset=49, AssetBundle=142...)
    val className: String,     // resolved from classId, human-readable
    val isStripped: Boolean = false
)

/** Parsed header + object table of one Unity serialized file. */
data class UnitySerializedFile(
    val fileName: String,
    val unityVersion: String,   // e.g. "2022.3.21f1" — pulled straight from the header
    val targetPlatform: Int,
    val endianness: Boolean,    // true = big-endian
    val objects: List<UnityObjectEntry>
)

/** Summary of one scanned game/app, before the user drills into its asset files. */
data class ScannedGameEntry(
    val packageName: String,
    val displayName: String,
    val apkPath: String,
    val unityVersionGuess: String?,   // best-effort, resolved from globalgamemanagers if present
    val il2cpp: Boolean,              // true if libil2cpp.so is present (vs. Mono scripting backend)
    val assetFiles: List<String>      // relative paths of level*/globalgamemanagers/sharedassets*/resources.assets found
)
