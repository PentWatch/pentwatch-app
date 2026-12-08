package com.example.pentwatch.presentation.nmap

import com.example.pentwatch.core.process.ProcessEvent
import com.example.pentwatch.core.process.ShellExecutor
import kotlinx.coroutines.flow.Flow

class NmapEngine(
    private val shellExecutor: ShellExecutor = ShellExecutor(),
) {
    fun runScan(
        options: NmapOptions,
        binaryPath: String,
        outputBasePath: String? = null,
        dataDir: String? = null,
        useRoot: Boolean = true,
    ): Flow<ProcessEvent> {
        val command = buildList {
            add(binaryPath)
            if (dataDir != null) {
                add("--datadir")
                add(dataDir)
            }
            addAll(options.toCommandArgs(outputBasePath))
        }
        return shellExecutor.run(command, useRoot = useRoot)
    }
}
