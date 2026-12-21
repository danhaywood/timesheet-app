package com.danhaywood.timesheetapp

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal fun Color.paletteInk() = if (luminance() > 0.179f) Color.Black else Color.White

internal fun Int.rgbHex() = "#" + (this and 0xffffff).toString(16).padStart(6, '0').uppercase()
internal fun String.rgbValue(): Int? = removePrefix("#").takeIf { digits ->
    digits.length == 6 && digits.all { it in "0123456789abcdefABCDEF" }
}?.toInt(16)?.or(0xff000000.toInt())

@Composable
internal fun ProjectColour(project: Project, enabled: Boolean, accept: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Surface(color = project.color, shape = MaterialTheme.shapes.small, modifier = Modifier.size(24.dp)) {}
        Spacer(Modifier.width(12.dp))
        Text("Colour · ${project.argb.rgbHex()}")
    }
    if (!open) return
    val initial = remember { FloatArray(3).also { AndroidColor.colorToHSV(project.argb, it) } }
    var hue by rememberSaveable { mutableFloatStateOf(initial[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(initial[2]) }
    var hex by rememberSaveable { mutableStateOf(project.argb.rgbHex()) }
    val rgb = hex.rgbValue()
    fun updateHex() {
        hex = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)).rgbHex()
    }
    AlertDialog(onDismissRequest = { open = false }, title = { Text("Project colour") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                val preview = Color(rgb ?: project.argb)
                Surface(Modifier.fillMaxWidth(), color = preview, contentColor = preview.paletteInk(),
                    shape = MaterialTheme.shapes.small) {
                    Text(project.name.uppercase().ifBlank { "Project" }, Modifier.padding(12.dp))
                }
                ColourWheel(hue, saturation, brightness) { h, s ->
                    hue = h
                    saturation = s
                    updateHex()
                }
                Text("Brightness · ${(100 * brightness).roundToInt()}%")
                Slider(brightness, { brightness = it; updateHex() },
                    modifier = Modifier.semantics { contentDescription = "Brightness" })
                OutlinedTextField(hex, { input ->
                    hex = input
                    input.rgbValue()?.let { value ->
                        val hsv = FloatArray(3)
                        AndroidColor.colorToHSV(value, hsv)
                        if (hsv[1] > 0f) hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2]
                    }
                }, singleLine = true, keyboardOptions = codeKeyboard, visualTransformation = uppercaseCode,
                    label = { Text("RGB hex") }, isError = rgb == null, modifier = Modifier.testTag("rgb"))
                if (rgb == null) Text("Enter six hex digits, e.g. #4772E8.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = rgb != null, onClick = { accept(checkNotNull(rgb)); open = false }) {
                Text("Use colour")
            }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } })
}

@Composable
private fun ColourWheel(hue: Float, saturation: Float, brightness: Float, select: (Float, Float) -> Unit) {
    val onPick by rememberUpdatedState(select)
    Canvas(Modifier.padding(12.dp).size(208.dp).aspectRatio(1f).testTag("colourWheel")
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val centre = Offset(size.width / 2f, size.height / 2f)
                fun pick(point: Offset) {
                    val delta = point - centre
                    val angle = atan2(delta.y, delta.x) * 180f / PI.toFloat()
                    onPick((angle + 360f) % 360f, (delta.getDistance() / centre.x).coerceAtMost(1f))
                }
                down.consume()
                pick(down.position)
                do {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (change.pressed) pick(change.position)
                } while (change.pressed)
            }
        }) {
        val radius = size.minDimension / 2f
        drawCircle(Brush.sweepGradient((0..6).map { Color.hsv(it * 60f, 1f, 1f) }))
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0f)), radius = radius))
        drawCircle(Color.Black.copy(alpha = 1f - brightness))
        val angle = hue * PI.toFloat() / 180f
        val point = center + Offset(cos(angle), sin(angle)) * (radius * saturation)
        drawCircle(Color.Black, 9.dp.toPx(), point, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 9.dp.toPx(), point, style = Stroke(2.dp.toPx()))
    }
}
