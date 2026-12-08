package com.example.pentwatch.presentation.nmap

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.pentwatch.core.ui.TerminalCommandPreview
import com.example.pentwatch.core.ui.TerminalOutput
import com.example.pentwatch.core.ui.TerminalTextField

@Composable
fun NmapScreen(
    viewModel: NmapViewModel = viewModel(),
) {
    val options by viewModel.options.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val exportServerState by viewModel.exportServerState.collectAsState()
    val useRoot by viewModel.useRoot.collectAsState()  // ← A: Nuevo state
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val keyboardController = LocalSoftwareKeyboardController.current

    var showPortDialog by remember { mutableStateOf(false) }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {

            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Nmap Scan")
                }
            }

            // --- Target: single IP or CIDR network, terminal-styled input ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Target (IP or CIDR)")
                }
            }
            item {
                TerminalTextField(
                    value = options.target,
                    onValueChange = viewModel::setTarget,
                    placeholder = "192.168.1.1",
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                )
            }
            if (options.target.isNotBlank() && !options.isTargetValid()) {
                item {
                    Text(text = "Invalid IP or CIDR (e.g. 192.168.1.1 or 192.168.1.0/24)")
                }
            }

            // ← A: Toggle de root (después de validación de IP, antes de "Scan Type")
            item {
                CheckboxButton(
                    checked = useRoot,
                    onCheckedChange = viewModel::setUseRoot,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) {
                    Text("Use root (su)")
                }
            }

            // --- Scan type checkboxes ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Scan Type")
                }
            }
            item {
                CheckboxButton(
                    checked = options.osScriptTraceroute,
                    onCheckedChange = viewModel::toggleOsScriptTraceroute,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("OS detect, scripts, traceroute (-A)") }
            }
            item {
                CheckboxButton(
                    checked = options.pingScan,
                    onCheckedChange = viewModel::togglePingScan,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Ping Scan (-sn)") }
            }
            item {
                CheckboxButton(
                    checked = options.serviceVersionDetection,
                    onCheckedChange = viewModel::toggleServiceVersionDetection,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Service/Version Detection (-sV)") }
            }
            item {
                CheckboxButton(
                    checked = options.osDetection,
                    onCheckedChange = viewModel::toggleOsDetection,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("OS Detection (-O)") }
            }
            item {
                CheckboxButton(
                    checked = options.enableIpv6,
                    onCheckedChange = viewModel::toggleIpv6,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Enable IPv6 (-6)") }
            }

            // --- Additional options ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Additional Options")
                }
            }
            item {
                CheckboxButton(
                    checked = options.noPing,
                    onCheckedChange = viewModel::toggleNoPing,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Skip host discovery (-Pn)") }
            }
            item {
                CheckboxButton(
                    checked = options.synScan,
                    onCheckedChange = viewModel::toggleSynScan,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("SYN scan (-sS, needs root)") }
            }
            item {
                CheckboxButton(
                    checked = options.udpScan,
                    onCheckedChange = viewModel::toggleUdpScan,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("UDP scan (-sU, needs root)") }
            }
            item {
                CheckboxButton(
                    checked = options.noDnsResolution,
                    onCheckedChange = viewModel::toggleNoDnsResolution,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("No DNS resolution (-n)") }
            }
            item {
                CheckboxButton(
                    checked = options.onlyOpenPorts,
                    onCheckedChange = viewModel::toggleOnlyOpenPorts,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Only show open ports (--open)") }
            }
            item {
                CheckboxButton(
                    checked = options.verbose,
                    onCheckedChange = viewModel::toggleVerbose,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Verbose (-v)") }
            }

            // --- NSE Scripts ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Scripts (NSE)")
                }
            }
            item {
                CheckboxButton(
                    checked = options.vulnScript,
                    onCheckedChange = viewModel::toggleVulnScript,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Vulnerability scan (--script vuln)") }
            }
            item {
                CheckboxButton(
                    checked = options.defaultScripts,
                    onCheckedChange = viewModel::toggleDefaultScripts,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text("Default scripts (-sC)") }
            }
            item {
                BasicTextField(
                    value = options.customNseScripts,
                    onValueChange = viewModel::setCustomNseScripts,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                )
            }

            // --- Ports: opens a dialog ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Ports")
                }
            }
            item {
                Button(
                    onClick = { showPortDialog = true },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) {
                    Text(options.portSummary())
                }
            }

            // --- Timing template ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Timing Template")
                }
            }
            items(TimingTemplate.entries.size) { index ->
                val template = TimingTemplate.entries[index]
                RadioButton(
                    selected = options.timingTemplate == template,
                    onSelect = { viewModel.setTimingTemplate(template) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text(template.label) }
            }

            // --- Export formats ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Export")
                }
            }
            items(ExportFormat.entries.size) { index ->
                val format = ExportFormat.entries[index]
                CheckboxButton(
                    checked = format in options.exportFormats,
                    onCheckedChange = { checked -> viewModel.toggleExportFormat(format, checked) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) { Text(format.label) }
            }
            item {
                Button(
                    onClick = { viewModel.toggleExportServer() },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) {
                    Text(
                        when (exportServerState) {
                            is ExportServerState.Running -> "Stop Web Server"
                            is ExportServerState.Failed -> "Error"  // ← B: Nuevo caso
                            ExportServerState.Stopped -> "Share via Web"
                        },
                    )
                }
            }
            // ← B: Mostrar error del servidor o URL con when
            when (val state = exportServerState) {
                is ExportServerState.Running -> item { TerminalCommandPreview(command = state.url) }
                is ExportServerState.Failed -> item { Text(text = "Server error: ${state.error}") }
                ExportServerState.Stopped -> {}
            }

            // --- Live command preview ---
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = "Command")
                }
            }
            item {
                TerminalCommandPreview(command = viewModel.buildCommandPreview())
            }

            // --- Run + output console ---
            item {
                Button(
                    onClick = { viewModel.startScan() },
                    enabled = options.isTargetValid(),
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                ) {
                    Text(
                        when (scanState) {
                            is ScanState.Provisioning -> "Preparing…"
                            is ScanState.Running -> "Scanning…"
                            else -> "Start Scan"
                        },
                    )
                }
            }
            item {
                val outputLines = when (val state = scanState) {
                    is ScanState.Provisioning -> listOf(state.message)
                    is ScanState.Running -> state.output
                    is ScanState.Finished -> state.output + "[exit code ${state.exitCode}]"
                    is ScanState.Failed -> state.output + "[error] ${state.error}"
                    ScanState.Idle -> emptyList()
                }
                TerminalOutput(
                    lines = outputLines,
                    modifier = Modifier.transformedHeight(this, transformationSpec),
                )
            }
        }
    }

    PortSelectionDialog(
        visible = showPortDialog,
        currentMode = options.portMode,
        currentCustomPorts = options.customPorts,
        onDismiss = { showPortDialog = false },
        onConfirm = { mode, custom ->
            viewModel.setPortMode(mode)
            viewModel.setCustomPorts(custom)
            showPortDialog = false
        },
    )
}
