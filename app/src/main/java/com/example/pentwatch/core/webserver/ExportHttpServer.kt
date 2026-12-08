package com.example.pentwatch.core.webserver

import fi.iki.elonen.NanoHTTPD
import java.io.File

/**
 * Minimal file-browsing HTTP server: lists files in [rootDir] at "/" and
 * serves them individually so a phone or laptop on the same network can
 * pull scan exports without touching the watch's tiny keyboard.
 *
 * Deliberately generic — HID and NFC will point this at their own
 * directories later instead of duplicating server logic.
 */
class ExportHttpServer(
    private val rootDir: File,
    port: Int = 8080,
) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        val requestedPath = session.uri.removePrefix("/")

        if (requestedPath.isEmpty()) {
            val files = rootDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
            val html = buildString {
                append("<html><body><h3>PentWatch exports</h3><ul>")
                files.forEach { file ->
                    append("<li><a href=\"/${file.name}\">${file.name}</a> (${file.length()} bytes)</li>")
                }
                append("</ul></body></html>")
            }
            return newFixedLengthResponse(Response.Status.OK, "text/html", html)
        }

        val target = File(rootDir, requestedPath)
        // Prevent path traversal outside rootDir.
        if (!target.canonicalPath.startsWith(rootDir.canonicalPath) || !target.isFile) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
        }

        return newFixedLengthResponse(
            Response.Status.OK,
            "application/octet-stream",
            target.inputStream(),
            target.length(),
        )
    }
}
