package com.novara.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Biru = Color(0xFF2F5BFF)
private val BiruMuda = Color(0xFF8FA8FF)
private val Kartu = Color(0xFF17134A)

@Composable
fun NovaraSettingsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.getPrefs()
    var tab by remember { mutableStateOf("Video") }
    var ram by remember { mutableIntStateOf(prefs.getInt("ram_mb", 1024)) }
    var custom by remember { mutableStateOf(prefs.getBoolean("custom_args", false)) }
    var maxFps by remember { mutableIntStateOf(prefs.getInt("max_fps", 60)) }
    var resScale by remember { mutableIntStateOf(prefs.getInt("res_scale", 100)) }
    var renderer by remember { mutableStateOf(prefs.getString("renderer", "Default") ?: "Default") }
    var username by remember { mutableStateOf(prefs.getString("username", "NovaraPlayer") ?: "NovaraPlayer") }
    var saved by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF07061A), Color(0xFF151060))))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Kembali", tint = Color.White) }
            Text("Pengaturan", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Video", "Launcher", "Akun").forEach { name ->
                Pilihan(name, tab == name, Modifier.weight(1f)) { tab = name }
            }
        }

        key(tab) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    "Video" -> {
                        Bagian("Batas FPS: $maxFps") {
                            Slider(
                                value = maxFps.toFloat(),
                                onValueChange = { maxFps = it.toInt(); prefs.edit().putInt("max_fps", maxFps).apply() },
                                valueRange = 30f..120f,
                                steps = 17
                            )
                        }
                        Bagian("Skala resolusi: $resScale%") {
                            Slider(
                                value = resScale.toFloat(),
                                onValueChange = { resScale = it.toInt(); prefs.edit().putInt("res_scale", resScale).apply() },
                                valueRange = 50f..100f,
                                steps = 9
                            )
                        }
                        Bagian("Renderer") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Default", "VirGL", "Zink").forEach { name ->
                                    Pilihan(name, renderer == name, Modifier.weight(1f)) {
                                        renderer = name
                                        prefs.edit().putString("renderer", name).apply()
                                    }
                                }
                            }
                        }
                    }
                    "Launcher" -> {
                        Bagian("RAM: $ram MB") {
                            Slider(
                                value = ram.toFloat(),
                                onValueChange = { ram = it.toInt(); prefs.edit().putInt("ram_mb", ram).apply() },
                                valueRange = 512f..4096f,
                                steps = 6
                            )
                        }
                        Bagian("Argumen Java khusus") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Hanya untuk pengguna ahli", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = custom,
                                    onCheckedChange = { custom = it; prefs.edit().putBoolean("custom_args", it).apply() }
                                )
                            }
                        }
                        Text("Novara Launcher • GPL-3.0", color = Color.Gray, fontSize = 12.sp)
                    }
                    else -> {
                        Bagian("Akun offline") {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it; saved = false },
                                label = { Text("Username") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val clean = username.trim().ifEmpty { "NovaraPlayer" }
                                    username = clean
                                    prefs.edit().putString("username", clean).putString("uuid", offlineUuid(clean)).apply()
                                    saved = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Biru)
                            ) { Text(if (saved) "Tersimpan" else "Simpan", color = Color.White) }
                        }
                        Text("Login Microsoft: segera hadir.", color = BiruMuda, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Pilihan(label: String, aktif: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(if (aktif) Biru else Kartu)
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun Bagian(judul: String, isi: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Kartu).padding(14.dp)) {
        Text(judul, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        isi()
    }
}
