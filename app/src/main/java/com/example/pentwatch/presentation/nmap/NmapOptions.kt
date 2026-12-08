package com.example.pentwatch.presentation.nmap

data class NmapOptions(
    val target: String = "",
    val osScriptTraceroute: Boolean = false, // -A
    val pingScan: Boolean = false,           // -sn
    val serviceVersionDetection: Boolean = false, // -sV
    val osDetection: Boolean = false,        // -O
    val enableIpv6: Boolean = false,         // -6
    val noPing: Boolean = false,             // -Pn
    val synScan: Boolean = false,            // -sS (needs root)
    val udpScan: Boolean = false,            // -sU (needs root)
    val noDnsResolution: Boolean = false,    // -n
    val onlyOpenPorts: Boolean = false,      // --open
    val verbose: Boolean = false,            // -v
    val vulnScript: Boolean = false,         // --script vuln
    val defaultScripts: Boolean = false,     // -sC
    val customNseScripts: String = "",
    val portMode: PortMode = PortMode.DEFAULT,
    val customPorts: String = "",            // used when portMode == CUSTOM
    val timingTemplate: TimingTemplate = TimingTemplate.T3,
    val exportFormats: Set<ExportFormat> = emptySet(),
)

enum class PortMode(val label: String, val flag: String?) {
    DEFAULT("All default ports", null),
    TOP_20("Top 20 ports", "--top-ports 20"),
    FAST("Fast mode (fewer ports)", "-F"),
    CUSTOM("Custom ports", null),
}

enum class TimingTemplate(val label: String, val flag: String) {
    T0("T0 · Paranoid", "-T0"),
    T1("T1 · Sneaky", "-T1"),
    T2("T2 · Polite", "-T2"),
    T3("T3 · Normal", "-T3"),
    T4("T4 · Aggressive", "-T4"),
    T5("T5 · Insane", "-T5"),
}

enum class ExportFormat(val label: String, val flag: String, val extension: String) {
    NORMAL("Normal (-oN)", "-oN", "nmap"),
    XML("XML (-oX)", "-oX", "xml"),
    GREPABLE("Grepable (-oG)", "-oG", "gnmap"),
}

// Single IPv4 address, optionally with /CIDR suffix (e.g. 192.168.1.1 or 192.168.1.0/24).
private val ipOrCidrRegex = Regex(
    "^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}" +
        "(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)(/(3[0-2]|[12]?\\d))?$",
)

fun NmapOptions.isTargetValid(): Boolean =
    target.isNotBlank() && ipOrCidrRegex.matches(target.trim())

fun NmapOptions.portSummary(): String = when (portMode) {
    PortMode.CUSTOM -> if (customPorts.isNotBlank()) "Custom: $customPorts" else "Custom (not set)"
    else -> portMode.label
}

/**
 * @param outputBasePath absolute path without extension for -oN/-oX/-oG files,
 *   e.g. "/storage/emulated/0/Android/data/com.example.pentwatch/files/nmap_exports/scan_1699999999".
 *   Pass null to skip file export entirely.
 */
fun NmapOptions.toCommandArgs(outputBasePath: String? = null): List<String> {
    val args = mutableListOf<String>()
    if (osScriptTraceroute) args += "-A"
    if (pingScan) args += "-sn"
    if (serviceVersionDetection) args += "-sV"
    if (osDetection) args += "-O"
    if (enableIpv6) args += "-6"
    if (noPing) args += "-Pn"
    if (synScan) args += "-sS"
    if (udpScan) args += "-sU"
    if (noDnsResolution) args += "-n"
    if (onlyOpenPorts) args += "--open"
    if (verbose) args += "-v"

    val scriptSelectors = buildList {
        if (defaultScripts) add("default")
        if (vulnScript) add("vuln")
        if (customNseScripts.isNotBlank()) add(customNseScripts.trim())
    }
    if (scriptSelectors.isNotEmpty()) {
        args += "--script"
        args += scriptSelectors.joinToString(",")
    }

    when (portMode) {
        PortMode.CUSTOM -> if (customPorts.isNotBlank()) {
            args += "-p"
            args += customPorts.trim()
        }
        else -> portMode.flag?.let { args += it.split(" ") }
    }

    args += timingTemplate.flag

    if (outputBasePath != null) {
        exportFormats.forEach { format ->
            args += format.flag
            args += "$outputBasePath.${format.extension}"
        }
    }

    if (target.isNotBlank()) args += target
    return args
}
