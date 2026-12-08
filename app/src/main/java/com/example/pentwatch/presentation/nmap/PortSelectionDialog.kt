package com.example.pentwatch.presentation.nmap

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.Text
import com.example.pentwatch.core.ui.TerminalTextField

@Composable
fun PortSelectionDialog(
    visible: Boolean,
    currentMode: PortMode,
    currentCustomPorts: String,
    onDismiss: () -> Unit,
    onConfirm: (PortMode, String) -> Unit,
) {
    var selectedMode by remember(visible) { mutableStateOf(currentMode) }
    var customPorts by remember(visible) { mutableStateOf(currentCustomPorts) }

    Dialog(
        visible = visible,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            Text(text = "Select ports")

            PortMode.entries.forEach { mode ->
                RadioButton(
                    selected = selectedMode == mode,
                    onSelect = { selectedMode = mode },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(mode.label)
                }
            }

            if (selectedMode == PortMode.CUSTOM) {
                TerminalTextField(
                    value = customPorts,
                    onValueChange = { customPorts = it },
                    placeholder = "22,80,443 or 1-1000",
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }

            Button(
                onClick = { onConfirm(selectedMode, customPorts) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
            ) {
                Text("Apply")
            }
        }
    }
}
