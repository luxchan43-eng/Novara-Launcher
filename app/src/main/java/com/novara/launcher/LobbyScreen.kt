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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

    var cari by remember { mutableStateOf<String?>(null) }
    cari?.let { jenis ->
        androidx.activity.compose.BackHandler { cari = null }
        ModrinthScreen(onBackClick = { cari = null }, type = jenis)
        return
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF03020F), Color(0xFF151060), Color(0xFF060420)))
        )
    ) {
        LangitBintang()

        Row(
            Modifier.align(Alignment.TopStart).fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("✦", color = BiruMuda, fontSize = 30.sp)
            Spacer(Modifier.width(12.dp))
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Pil("Main", aktif = true) {}
                Pil("Mod", onClick = onModsClick)
                Pil("Resource Pack") { cari = "resourcepack" }
                Pil("Shader") { cari = "shader" }
                Pil("Terpasang", onClick = onModsClick)
                Pil("Pengaturan", onClick = onSettingsClick)
            }
        }

        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("NOVARA", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
            Text("L A U N C H E R", color = BiruMuda, fontSize = 13.sp)
        }

        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Biru),
                modifier = Modifier.width(200.dp).height(52.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("MAIN", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (terpasang != null) "Minecraft $terpasang • Sudah diunduh" else "Belum ada versi terpasang",
                color = BiruMuda,
                fontSize = 12.sp
            )
        }

        Box(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Pil(username) { showAcc = true }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pil("Kontrol", onClick = onServersClick)
            Pil("Tentang") { showAbout = true }
        }
    }

    if (showAbout) {
        val hasilJava = remember {
            java.io.File(context.filesDir, "jre").walkTopDown()
                .firstOrNull { it.name == "libjli.so" }
                ?.let { NativeLib.cekJava(it.absolutePath) }
                ?: "Java belum diunduh"
        }
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("Novara Launcher") },
                        text = { Text("Launcher Minecraft Java untuk Android.\nLisensi GPL-3.0.\nJava dari proyek Fold Craft Launcher (FCL).\n${NativeLib.halo()}\n$hasilJava") },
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
private fun Pil(label: String, aktif: Boolean = false, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(50)
    Box(
        Modifier.clip(bentuk).background(if (aktif) Biru else Kaca)
            .border(1.dp, Tepi, bentuk).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, maxLines = 1)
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
