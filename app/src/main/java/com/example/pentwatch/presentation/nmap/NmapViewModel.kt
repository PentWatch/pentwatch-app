package com.example.pentwatch.presentation.nmap

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pentwatch.core.process.BinaryProvisioner
import com.example.pentwatch.core.process.ProcessEvent
import com.example.pentwatch.core.webserver.ExportHttpServer
import com.example.pentwatch.core.webserver.getLocalIpAddress
import fi.iki.elonen.NanoHTTPD
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class ScanState {
    data object Idle : ScanState()
    data class Provisioning(val message: String) : ScanState()
    data class Running(val output: List<String>) : ScanState()
    data class Finished(val output: List<String>, val exitCode: Int) : ScanState()
    data class Failed(val output: List<String>, val error: String) : ScanState()
}

sealed class ExportServerState {
    data object Stopped : ExportServerState()
    data class Running(val url: String) : ExportServerState()
    data class Failed(val error: String) : ExportServerState()
}

class NmapViewModel(application: Application) : AndroidViewModel(application) {

    private val binaryProvisioner = BinaryProvisioner(application)
    private val engine = NmapEngine()
    private var cachedBinaryPath: String? = null
    private var cachedDataDir: String? = null

    private val exportDir: File by lazy {
        (application.getExternalFilesDir("nmap_exports") ?: application.filesDir).apply { mkdirs() }
    }
    private var exportServer: ExportHttpServer? = null

    private val _options = MutableStateFlow(NmapOptions())
    val options: StateFlow<NmapOptions> = _options.asStateFlow()

    // Root is required on every real device we target (app-private storage
    // is noexec, so nmap must run from /data/local/tmp via su). The toggle
    // is only meant to be turned off for the rare case of testing on a
    // non-rooted emulator.
    private val _useRoot = MutableStateFlow(true)
    val useRoot: StateFlow<Boolean> = _useRoot.asStateFlow()

    fun setUseRoot(enabled: Boolean) {
        _useRoot.value = enabled
        cachedBinaryPath = null // path differs between rooted and non-rooted install locations
        cachedDataDir = null
    }

    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _exportServerState = MutableStateFlow<ExportServerState>(ExportServerState.Stopped)
    val exportServerState: StateFlow<ExportServerState> = _exportServerState.asStateFlow()

    fun setTarget(value: String) = _options.update { it.copy(target = value) }
    fun toggleOsScriptTraceroute(checked: Boolean) = _options.update { it.copy(osScriptTraceroute = checked) }
    fun togglePingScan(checked: Boolean) = _options.update { it.copy(pingScan = checked) }
    fun toggleServiceVersionDetection(checked: Boolean) = _options.update { it.copy(serviceVersionDetection = checked) }
    fun toggleOsDetection(checked: Boolean) = _options.update { it.copy(osDetection = checked) }
    fun toggleIpv6(checked: Boolean) = _options.update { it.copy(enableIpv6 = checked) }
    fun toggleNoPing(checked: Boolean) = _options.update { it.copy(noPing = checked) }
    fun toggleSynScan(checked: Boolean) = _options.update { it.copy(synScan = checked) }
    fun toggleUdpScan(checked: Boolean) = _options.update { it.copy(udpScan = checked) }
    fun toggleNoDnsResolution(checked: Boolean) = _options.update { it.copy(noDnsResolution = checked) }
    fun toggleOnlyOpenPorts(checked: Boolean) = _options.update { it.copy(onlyOpenPorts = checked) }
    fun toggleVerbose(checked: Boolean) = _options.update { it.copy(verbose = checked) }
    fun toggleVulnScript(checked: Boolean) = _options.update { it.copy(vulnScript = checked) }
    fun toggleDefaultScripts(checked: Boolean) = _options.update { it.copy(defaultScripts = checked) }
    fun setCustomNseScripts(value: String) = _options.update { it.copy(customNseScripts = value) }
    fun setPortMode(mode: PortMode) = _options.update { it.copy(portMode = mode) }
    fun setCustomPorts(value: String) = _options.update { it.copy(customPorts = value) }
    fun setTimingTemplate(template: TimingTemplate) = _options.update { it.copy(timingTemplate = template) }

    fun toggleExportFormat(format: ExportFormat, enabled: Boolean) {
        _options.update {
            it.copy(exportFormats = if (enabled) it.exportFormats + format else it.exportFormats - format)
        }
    }

    fun buildCommandPreview(): String = "nmap ${options.value.toCommandArgs().joinToString(" ")}"

    fun startScan() {
        if (_scanState.value is ScanState.Running || _scanState.value is ScanState.Provisioning) return

        viewModelScope.launch {
            val binaryPath = cachedBinaryPath ?: run {
                _scanState.value = ScanState.Provisioning("Installing nmap binary…")
                val path = binaryProvisioner.ensureInstalled(assetName = "nmap", useRoot = _useRoot.value)
                cachedBinaryPath = path
                path
            }

            // NSE scripts (default scripts, vuln, or custom) need nmap's
            // data directory (nselib, scripts/*.nse, nmap-services, ...),
            // which isn't bundled inside the binary itself.
            val needsScriptData = options.value.defaultScripts ||
                options.value.vulnScript ||
                options.value.customNseScripts.isNotBlank()

            val dataDir = if (needsScriptData) {
                cachedDataDir ?: run {
                    _scanState.value = ScanState.Provisioning("Installing nmap script data…")
                    val shareRoot = binaryProvisioner.ensureDataDirInstalled(
                        assetDirName = "share",
                        useRoot = _useRoot.value,
                    )
                    val nmapDataDir = "$shareRoot/nmap"
                    cachedDataDir = nmapDataDir
                    nmapDataDir
                }
            } else {
                null
            }

            val outputBasePath = if (options.value.exportFormats.isNotEmpty()) {
                val safeTarget = options.value.target.replace(Regex("[^A-Za-z0-9.]"), "_")
                File(exportDir, "scan_${safeTarget}_${System.currentTimeMillis()}").absolutePath
            } else {
                null
            }

            val output = mutableListOf<String>()
            _scanState.value = ScanState.Running(emptyList())

            engine.runScan(options.value, binaryPath, outputBasePath, dataDir, useRoot = _useRoot.value)
                .catch { e ->
                    _scanState.value = ScanState.Failed(output.toList(), e.message ?: "Unknown error")
                }
                .collect { event ->
                    when (event) {
                        is ProcessEvent.Line -> {
                            output += event.text
                            _scanState.value = ScanState.Running(output.toList())
                        }
                        is ProcessEvent.Finished -> {
                            _scanState.value = ScanState.Finished(output.toList(), event.exitCode)
                        }
                        is ProcessEvent.Failed -> {
                            _scanState.value = ScanState.Failed(output.toList(), event.error.message ?: "Unknown error")
                        }
                    }
                }
        }
    }

    fun toggleExportServer() {
        val current = exportServer
        if (current != null) {
            current.stop()
            exportServer = null
            _exportServerState.value = ExportServerState.Stopped
            return
        }

        val server = ExportHttpServer(exportDir)
        try {
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            exportServer = server
            val ip = getLocalIpAddress()
            _exportServerState.value = ExportServerState.Running(
                if (ip != null) "http://$ip:8080/" else "http://<no-network-ip>:8080/",
            )
        } catch (e: Exception) {
            _exportServerState.value = ExportServerState.Failed(e.message ?: "Unknown error starting server")
        }
    }

    override fun onCleared() {
        exportServer?.stop()
        super.onCleared()
    }
}
