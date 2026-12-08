package com.example.pentwatch.core.process

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedReader
import java.io.InputStreamReader

/** One event coming out of a running external process. */
sealed class ProcessEvent {
    data class Line(val text: String) : ProcessEvent()
    data class Finished(val exitCode: Int) : ProcessEvent()
    data class Failed(val error: Throwable) : ProcessEvent()
}

/**
 * Thin wrapper around ProcessBuilder that runs an external binary and streams
 * its combined stdout/stderr output line by line as a cold Flow.
 *
 * Intentionally generic: it knows nothing about nmap, searchsploit, etc.
 * Each feature module builds its own command list and hands it here.
 */
class ShellExecutor {

    /**
     * @param command full command, e.g. listOf("/data/local/tmp/nmap", "-sV", "192.168.1.1")
     * @param useRoot if true, wraps the command with `su -c "..."` for elevated
     *   privileges (needed for scan types like -sS, -O).
     */
    fun run(command: List<String>, useRoot: Boolean = false): Flow<ProcessEvent> = callbackFlow {
        val finalCommand = if (useRoot) {
            listOf("su", "-c", command.joinToString(" ") { escapeShellArg(it) })
        } else {
            command
        }

        val process = try {
            ProcessBuilder(finalCommand)
                .redirectErrorStream(true)
                .start()
        } catch (e: Exception) {
            trySend(ProcessEvent.Failed(e))
            close()
            return@callbackFlow
        }

        val reader = BufferedReader(InputStreamReader(process.inputStream))
        try {
            var line: String?
            while (true) {
                line = reader.readLine() ?: break
                trySend(ProcessEvent.Line(line))
            }
            val exitCode = process.waitFor()
            trySend(ProcessEvent.Finished(exitCode))
        } catch (e: Exception) {
            trySend(ProcessEvent.Failed(e))
        } finally {
            reader.close()
        }

        awaitClose { process.destroy() }
    }.flowOn(Dispatchers.IO)

    private fun escapeShellArg(arg: String): String =
        "'" + arg.replace("'", "'\\''") + "'"
}
