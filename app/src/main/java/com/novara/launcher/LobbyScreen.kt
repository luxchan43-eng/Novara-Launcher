package com.novara.launcher

import android.media.MediaPlayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

fun offlineUuid(name: String): String =
    java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:$name").toByteArray()).toString()

private val Biru = Color(0xFF2F5BFF)
private val BiruMuda = Color(0xFF8FA8FF)
private val Kaca = Color(0x80101850)
private val Tepi = Color(0x664F6BFF)

@Composable
fun LobbyScreen(
    onPlayClick: () -> Unit,
    onServersClick: () -> Unit,
    onModsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getPrefs()
    var username by remember { mutableStateOf(prefs.getString("username", "NovaraPlayer") ?: "NovaraPlayer") }
    var showAcc by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val terpasang = remember {
        listOf("1.21.4", "1.21.1", "1.20.4", "1.20.1", "1.19.4", "1.19.2", "1.18.2", "1.16.5", "1.12.2", "1.8.9", "1.7.10")
            .firstOrNull { prefs.getBoolean("installed_$it", false) }
    }

    DisposableEffect(Unit) {
        val mp = MediaPlayer.create(context, R.raw.nuts)
        mp?.isLooping = true
        mp?.start()
        val lifecycleOwner = context as androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> if (mp?.isPlaying == true) mp?.pause()
                androidx.lifecycle.Lifecycle.Event.ON_START -> if (mp != null && !mp.isPlaying) mp?.start()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mp?.stop()
            mp?.release()
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF03020F), Color(0xFF151060), Color(0xFF060420)))
        )
    ) {
        val mendatar = maxWidth > maxHeight
        LangitBintang()

        Row(Modifier.align(Alignment.TopStart).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("✦", color = BiruMuda, fontSize = 36.sp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Novara", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Minecraft Launcher", color = BiruMuda, fontSize = 12.sp)
            }
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            Icon(Icons.Filled.Settings, "Pengaturan", tint = Color.White)
        }

        val kotak = @Composable {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kotak(Icons.Filled.KeyboardArrowDown, "Unduh", onPlayClick)
                Kotak(Icons.Filled.Build, "Mods", onModsClick)
                Kotak(Icons.Filled.Share, "Server", onServersClick)
                Kotak(Icons.Filled.Info, "Tentang") { showAbout = true }
            }
        }
        val mainkan = @Composable {
            Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Kaca)
                        .border(1.dp, Tepi, RoundedCornerShape(18.dp))
                        .clickable(onClick = onPlayClick).padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(if (terpasang != null) "Minecraft $terpasang" else "Pilih versi", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(if (terpasang != null) "Sudah diunduh" else "Belum ada versi terpasang", color = BiruMuda, fontSize = 12.sp)
                }
                Button(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Biru),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Main", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            if (mendatar) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) { kotak(); mainkan() }
            } else {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) { mainkan(); kotak() }
            }
            Row(Modifier.fillMaxWidth().background(Color(0xCC07051C)), horizontalArrangement = Arrangement.SpaceAround) {
                ItemNav(Icons.Filled.Home, "Beranda", aktif = true) {}
                ItemNav(Icons.Filled.Menu, "Versi", onClick = onPlayClick)
                ItemNav(Icons.Filled.Settings, "Pengaturan", onClick = onSettingsClick)
                ItemNav(Icons.Filled.Person, username) { showAcc = true }
            }
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("Novara Launcher") },
            text = { Text("Launcher Minecraft Java untuk Android.\nLisensi GPL-3.0.\nJava dari proyek Fold Craft Launcher (FCL).") },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK") } }
        )
    }

    if (showAcc) {
        AlertDialog(
            onDismissRequest = { showAcc = false },
            title = { Text("Local Account") },
            text = {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username Offline") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = username.trim().ifEmpty { "NovaraPlayer" }
                    username = clean
                    prefs.edit().putString("username", clean).putString("uuid", offlineUuid(clean)).apply()
                    showAcc = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAcc = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun Kotak(ikon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)).background(Kaca)
            .border(1.dp, Tepi, RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(ikon, null, tint = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun ItemNav(ikon: ImageVector, label: String, aktif: Boolean = false, onClick: () -> Unit) {
    val warna = if (aktif) Color(0xFF4D7CFF) else BiruMuda
    Column(
        Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(ikon, null, tint = warna)
        Text(label, color = warna, fontSize = 11.sp, maxLines = 1)
    }
}

private data class Bintang(val x: Float, val y: Float, val r: Float, val fase: Float, val laju: Int)

@Composable
private fun LangitBintang() {
    val bintang = remember {
        val acak = Random(7)
        List(90) {
            Bintang(acak.nextFloat(), acak.nextFloat(), 0.6f + acak.nextFloat() * 1.4f, acak.nextFloat(), 1 + acak.nextInt(4))
        }
    }
    val waktu = rememberInfiniteTransition(label = "bintang").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "waktu"
    )
    Canvas(Modifier.fillMaxSize()) {
        val t = waktu.value
        bintang.forEach { b ->
            val terang = 0.2f + 0.8f * abs(sin((t * b.laju + b.fase) * PI.toFloat()))
            drawCircle(Color.White.copy(alpha = terang.coerceIn(0f, 1f)), b.r.dp.toPx(), Offset(b.x * size.width, b.y * size.height))
        }
        repeat(3) { i ->
            val p = (t * 2 + i / 3f) % 1f
            val kepala = Offset(size.width * (0.45f + i * 0.25f - p * 0.35f), size.height * (p * 0.7f + i * 0.08f))
            val ekor = kepala + Offset(size.width * 0.05f, -size.height * 0.1f)
            val terang = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            drawLine(
                Brush.linearGradient(listOf(Color.Transparent, Color(0xFFBFD4FF).copy(alpha = terang)), start = ekor, end = kepala),
                start = ekor,
                end = kepala,
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
