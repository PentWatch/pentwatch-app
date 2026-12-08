package com.example.pentwatch.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

private val TerminalGreen = Color(0xFF4CAF50)
private val TerminalGreenDim = Color(0xFF2E7D32)

/**
 * Dark, monospace, auto-scrolling output pane — shared by every module that
 * shells out to a CLI tool (nmap, searchsploit, ...). Scrolls internally so
 * long tool output never makes the surrounding screen scroll endlessly.
 */
@Composable
fun TerminalOutput(
    lines: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 140.dp,
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(lines.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Color.Black, RoundedCornerShape(6.dp))
            .padding(6.dp)
            .verticalScroll(scrollState),
    ) {
        Column {
            if (lines.isEmpty()) {
                Text(text = "…", color = TerminalGreen, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
            lines.forEach { line ->
                Text(text = line, color = TerminalGreen, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
        }
    }
}

/** Single-line "$ command" preview styled like a shell prompt. */
@Composable
fun TerminalCommandPreview(
    command: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black, RoundedCornerShape(6.dp))
            .padding(6.dp),
    ) {
        Text(text = "$ $command", color = TerminalGreen, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
    }
}

/**
 * Single-line, terminal-styled text input: black background, green monospace
 * text, "> " prompt, dim placeholder. Pressing Enter (Done) hides the
 * keyboard instead of inserting a newline. Shared by every module that needs
 * a "type a value" field styled like a shell prompt (target IP, custom
 * ports, custom NSE scripts, ...).
 */
@Composable
fun TerminalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onDone: () -> Unit = {},
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black, RoundedCornerShape(6.dp))
            .padding(8.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = TerminalGreen,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
            ),
            cursorBrush = SolidColor(TerminalGreen),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    keyboardController?.hide()
                    onDone()
                },
            ),
            decorationBox = { innerTextField ->
                Row {
                    Text(text = "> ", color = TerminalGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = TerminalGreenDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            )
                        }
                        innerTextField()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Re-exported so screens can style placeholder text the same green/dim tone. */
val terminalGreenDim = TerminalGreenDim
