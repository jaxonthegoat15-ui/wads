package com.peanut.explorer.core.shizuku

import rikka.shizuku.Shizuku

/**
 * `Shizuku.newProcess(...)` is not part of the stable public API surface across every
 * Shizuku API version, so it's isolated here behind reflection. Swap this out for
 * `ShizukuSystemServer` / `IShizukuService.newProcess` directly once the exact
 * Shizuku-API version this project pins against is locked in.
 *
 * TODO(skeleton): replace with the pinned, non-reflective call once we know which
 * Shizuku client release this ships against — the public method signature has moved
 * between 11.x/12.x/13.x.
 */
internal object ShizukuProcessBridge {

    fun newProcess(command: Array<out String>, env: Array<String>?, dir: String?): Process {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        return method.invoke(null, command, env, dir) as Process
    }
}
