package com.example.pentwatch.core.process

import android.content.res.AssetManager
import java.io.File

/**
 * Recursively copies a directory tree from app assets (assets/<assetPath>/...)
 * onto the filesystem. AssetManager has no real notion of directories: a path
 * is treated as a directory whenever assets.list() returns child entries for
 * it, and as a leaf file otherwise.
 *
 * Used to stage nmap's runtime data directory (nmap-services, nmap-os-db,
 * NSE scripts, nselib, ...) alongside the binary, since those aren't bundled
 * inside the executable itself.
 */
object AssetDirCopier {

    fun copyRecursively(assetManager: AssetManager, assetPath: String, destTarget: File) {
        val children = assetManager.list(assetPath) ?: emptyArray()

        if (children.isEmpty()) {
            // Leaf file.
            destTarget.parentFile?.mkdirs()
            assetManager.open(assetPath).use { input ->
                destTarget.outputStream().use { output -> input.copyTo(output) }
            }
            return
        }

        destTarget.mkdirs()
        for (child in children) {
            copyRecursively(assetManager, "$assetPath/$child", File(destTarget, child))
        }
    }
}
