package com.novara.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun ControlsScreen(onBackClick: () -> Unit) {
    val pressed = remember { mutableStateListOf<String>() }
    var move by remember { mutableStateOf("diam") }

    fun press(name: String, down: Boolean) {
        if (down) pressed.add(name) else pressed.remove(name)
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0D0B2A))) {
        Text("← Kembali", color = Color.White, fontSize = 16.sp, modifier = Modifier.align(Alignment.TopStart).clickable { onBackClick() }.padding(16.dp))
        Text(
            "Gerak: $move\nTombol: ${pressed.joinToString().ifEmpty { "-" }}",
            color = Color(0xFF8EA2FF),
            modifier = Modifier.align(Alignment.Center)
        )

        Joystick(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = 32.dp)) { x, y ->
            val words = mutableListOf<String>()
            if (y < -0.35f) words.add("maju")
            if (y > 0.35f) words.add("mundur")
            if (x < -0.35f) words.add("kiri")
            if (x > 0.35f) words.add("kanan")
            move = if (words.isEmpty()) "diam" else words.joinToString(" + ")
        }

        Row(Modifier.align(Alignment.TopEnd).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GameButton("TAS", 52) { press("Tas", it) }
            GameButton("ESC", 52) { press("Esc", it) }
        }

        GameButton("LOMPAT", 76, Modifier.align(Alignment.BottomEnd).padding(end = 32.dp, bottom = 32.dp)) { press("Lompat", it) }
        GameButton("JONGKOK", 64, Modifier.align(Alignment.BottomEnd).padding(end = 124.dp, bottom = 24.dp)) { press("Jongkok", it) }
        GameButton("PUKUL", 64, Modifier.align(Alignment.BottomEnd).padding(end = 120.dp, bottom = 108.dp)) { press("Pukul", it) }
        GameButton("PAKAI", 64, Modifier.align(Alignment.BottomEnd).padding(end = 36.dp, bottom = 124.dp)) { press("Pakai", it) }
    }
}

@Composable
private fun Joystick(modifier: Modifier, onMove: (Float, Float) -> Unit) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .size(150.dp)
            .background(Color(0x442F5BFF), CircleShape)
            .pointerInput(Unit) {
                val radius = size.width / 2f
                awaitEachGesture {
                    val first = awaitFirstDown()
                    var position = first.position
                    while (true) {
                        var delta = position - Offset(radius, radius)
                        val distance = delta.getDistance()
                        if (distance > radius) delta = delta * (radius / distance)
                        knob = delta
                        onMove(delta.x / radius, delta.y / radius)
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break
                        if (!change.pressed) break
                        position = change.position
                        change.consume()
                    }
                    knob = Offset.Zero
                    onMove(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(62.dp)
                .background(Color(0xFF2F5BFF), CircleShape)
        )
    }
}

@Composable
private fun GameButton(label: String, sizeDp: Int, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    var active by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .background(if (active) Color(0xFF2F5BFF) else Color(0x662F5BFF), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    active = true
                    onChange(true)
                    waitForUpOrCancellation()
                    active = false
                    onChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 11.sp)
    }
}
