package com.mw2.recomp

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Installs optional bundled prebuilt game libraries (assets/game-code/) into
 * filesDir/game-code/ when present. No-op when assets/game-code/ is absent.
 */
object KoreanPatch {
    private const val TAG = "KoreanPatch"

    private fun readManifest(context: Context, assetPath: String): Map<String, Long> {
        val out = LinkedHashMap<String, Long>()
        try {
            context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { raw ->
                    val line = raw.trim()
                    val eq = line.indexOf('=')
                    if (eq > 0) {
                        val name = line.substring(0, eq).trim()
                        val sz = line.substring(eq + 1).trim().toLongOrNull()
                        if (name.isNotEmpty() && sz != null && sz > 0L) {
                            out[name] = sz
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun installBundledGameCode(context: Context) {
        val manifest = readManifest(context, "game-code/manifest.txt")
        if (manifest.isEmpty()) return
        val dir = File(context.filesDir, "game-code")
        if (!dir.isDirectory && !dir.mkdirs()) return

        for ((name, expected) in manifest) {
            val dest = File(dir, name)
            if (dest.isFile && dest.length() == expected) continue
            try {
                context.assets.open("game-code/$name").use { input ->
                    val tmp = File(dir, "$name.tmp")
                    tmp.outputStream().use { out -> input.copyTo(out, 262144) }
                    if (dest.exists()) dest.delete()
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                    Log.i(TAG, "Installed bundled game-code/$name (${dest.length()} bytes)")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to install bundled game-code/$name: ${e.message}")
            }
        }
    }
}
