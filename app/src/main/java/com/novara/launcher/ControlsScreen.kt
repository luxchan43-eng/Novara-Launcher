package com.novara.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun ControlsScreen(onBackClick: () -> Unit) {
    val pressed = remember { mutableStateListOf<String>() }
    var move by remember { mutableStateOf("diam") }
    var atur by remember { mutableStateOf(false) }
    var reset by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    fun press(name: String, down: Boolean) {
        if (down) pressed.add(name) else pressed.remove(name)
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0D0B2A))) {
        Text("← Kembali", color = Color.White, fontSize = 16.sp, modifier = Modifier.align(Alignment.TopStart).clickable { onBackClick() }.padding(16.dp))
        Row(Modifier.align(Alignment.TopCenter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (atur) "✔ Selesai" else "✎ Atur", color = Color.White, fontSize = 16.sp, modifier = Modifier.clickable { atur = !atur; pressed.clear() }.padding(16.dp))
            if (atur) {
                Text("↺ Reset", color = Color(0xFFFF8A8A), fontSize = 16.sp, modifier = Modifier.clickable {
                    val edit = context.getPrefs().edit()
                    listOf("joystick", "tas", "esc", "lompat", "jongkok", "pukul", "pakai").forEach { edit.remove("ctl_${it}_x").remove("ctl_${it}_y") }
                    edit.apply()
                    reset++
                }.padding(16.dp))
            }
        }

        Text(
            if (atur) "Geser tombol ke posisi yang kamu mau" else "Gerak: $move\nTombol: ${pressed.joinToString().ifEmpty { "-" }}",
            color = Color(0xFF8EA2FF),
            modifier = Modifier.align(Alignment.Center)
        )

        Geser("joystick", atur, reset, Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = 32.dp)) { Joystick(Modifier) { x, y ->
            val words = mutableListOf<String>()
            if (y < -0.35f) words.add("maju")
            if (y > 0.35f) words.add("mundur")
            if (x < -0.35f) words.add("kiri")
            if (x > 0.35f) words.add("kanan")
            move = if (words.isEmpty()) "diam" else words.joinToString(" + ")
        } }

        Row(Modifier.align(Alignment.TopEnd).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Geser("tas", atur, reset) { GameButton("TAS", 52) { press("Tas", it) } }
            Geser("esc", atur, reset) { GameButton("ESC", 52) { press("Esc", it) } }
        }

        Geser("lompat", atur, reset, Modifier.align(Alignment.BottomEnd).padding(end = 32.dp, bottom = 32.dp)) { GameButton("LOMPAT", 76) { press("Lompat", it) } }
        Geser("jongkok", atur, reset, Modifier.align(Alignment.BottomEnd).padding(end = 124.dp, bottom = 24.dp)) { GameButton("JONGKOK", 64) { press("Jongkok", it) } }
        Geser("pukul", atur, reset, Modifier.align(Alignment.BottomEnd).padding(end = 120.dp, bottom = 108.dp)) { GameButton("PUKUL", 64) { press("Pukul", it) } }
        Geser("pakai", atur, reset, Modifier.align(Alignment.BottomEnd).padding(end = 36.dp, bottom = 124.dp)) { GameButton("PAKAI", 64) { press("Pakai", it) } }
    }
}

@Composable
private fun Geser(id: String, atur: Boolean, reset: Int, modifier: Modifier = Modifier, isi: @Composable () -> Unit) {
    val prefs = LocalContext.current.getPrefs()
    var posisi by remember(reset) { mutableStateOf(Offset(prefs.getFloat("ctl_${id}_x", 0f), prefs.getFloat("ctl_${id}_y", 0f))) }
    Box(modifier.offset { IntOffset(posisi.x.roundToInt(), posisi.y.roundToInt()) }) {
        isi()
        if (atur) {
            Box(
                Modifier.matchParentSize().background(Color(0x44FFFFFF), CircleShape).pointerInput(reset) {
                    detectDragGestures(
                        onDragEnd = { prefs.edit().putFloat("ctl_${id}_x", posisi.x).putFloat("ctl_${id}_y", posisi.y).apply() }
                    ) { change, jarak ->
                        change.consume()
                        posisi += jarak
                    }
                }
            )
        }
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
