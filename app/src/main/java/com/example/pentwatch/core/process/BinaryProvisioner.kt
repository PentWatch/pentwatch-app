package com.example.pentwatch.core.process

import android.content.Context
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Stages nmap's binary and its runtime data directory (nmap-services,
 * nmap-os-db, NSE scripts, nselib, ...) somewhere they can be used from.
 *
 * useRoot = true (physical rooted device): stages both at
 *   /data/local/tmp/pentwatch via `su`, since app-private storage is noexec
 *   on modern Android.
 *
 * useRoot = false (emulator / no su available): tries to write directly to
 *   the same /data/local/tmp/pentwatch path using plain Java File APIs — no
 *   su needed. If the OS blocks that and the files have already been staged
 *   manually via `adb push`, they're detected and reused as-is.
 */
class BinaryProvisioner(
    private val context: Context,
    private val shellExecutor: ShellExecutor = ShellExecutor(),
) {
    suspend fun ensureInstalled(
        assetName: String,
        installDir: String = "/data/local/tmp/pentwatch",
        useRoot: Boolean = true,
    ): String {
        if (useRoot) {
            return installBinaryWithRoot(assetName, installDir)
        }

        val targetFile = File(installDir, assetName)

        // Already staged manually via adb (or by a previous run)? Reuse it.
        if (targetFile.exists() && targetFile.canExecute()) {
            return targetFile.absolutePath
        }

        return try {
            File(installDir).mkdirs()
            val stagedFile = File(context.cacheDir, assetName)
            context.assets.open(assetName).use { input ->
                stagedFile.outputStream().use { output -> input.copyTo(output) }
            }
            stagedFile.copyTo(targetFile, overwrite = true)
            targetFile.setExecutable(true)
            targetFile.absolutePath
        } catch (e: Exception) {
            throw IllegalStateException(
                "Could not stage nmap without root at $installDir/$assetName (${e.message}). " +
                    "Stage it manually once per emulator session with:\n" +
                    "adb shell mkdir -p $installDir\n" +
                    "adb push <local-nmap-binary> $installDir/$assetName\n" +
                    "adb shell chmod 755 $installDir/$assetName",
                e,
            )
        }
    }

    /**
     * Stages the nmap data directory (assets/share/... in the project) so
     * NSE scripts, nmap-services, nmap-os-db etc. are available at runtime.
     * Returns the path to the staged "share" root — callers pass
     * "<returned path>/nmap" to nmap's --datadir flag.
     */
    suspend fun ensureDataDirInstalled(
        assetDirName: String = "share",
        installDir: String = "/data/local/tmp/pentwatch",
        useRoot: Boolean = true,
    ): String {
        val targetDir = File(installDir, assetDirName)

        if (!useRoot) {
            if (targetDir.exists() && !targetDir.list().isNullOrEmpty()) {
                return targetDir.absolutePath
            }
            return try {
                File(installDir).mkdirs()
                AssetDirCopier.copyRecursively(context.assets, assetDirName, targetDir)
                targetDir.absolutePath
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Could not stage nmap data files without root at ${targetDir.absolutePath} " +
                        "(${e.message}). Stage them manually once per emulator session with:\n" +
                        "adb shell mkdir -p $installDir\n" +
                        "adb push <local-share-folder> $installDir/$assetDirName",
                    e,
                )
            }
        }

        // Rooted device: extract into the app's cache first (plain read/write,
        // no exec bit needed for data files), then move the whole tree into
        // place with a single root shell command.
        val stagedDir = File(context.cacheDir, assetDirName)
        if (!stagedDir.exists()) {
            AssetDirCopier.copyRecursively(context.assets, assetDirName, stagedDir)
        }

        val setupCommand = listOf(
            "sh", "-c",
            "mkdir -p $installDir && rm -rf '$installDir/$assetDirName' && " +
                "cp -r '${stagedDir.absolutePath}' '$installDir/$assetDirName'",
        )
        shellExecutor.run(setupCommand, useRoot = true)
            .first { it is ProcessEvent.Finished || it is ProcessEvent.Failed }

        return targetDir.absolutePath
    }

    private suspend fun installBinaryWithRoot(assetName: String, installDir: String): String {
        val stagedFile = File(context.cacheDir, assetName)
        context.assets.open(assetName).use { input ->
            stagedFile.outputStream().use { output -> input.copyTo(output) }
        }

        val targetPath = "$installDir/$assetName"
        val setupCommand = listOf(
            "sh", "-c",
            "mkdir -p $installDir && cp '${stagedFile.absolutePath}' '$targetPath' && chmod 755 '$targetPath'",
        )
        shellExecutor.run(setupCommand, useRoot = true)
            .first { it is ProcessEvent.Finished || it is ProcessEvent.Failed }

        return targetPath
    }
}
