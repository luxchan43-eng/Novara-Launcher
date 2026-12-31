package com.novara.launcher

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun offlineUuid(name: String): String =
    java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:$name").toByteArray()).toString()

@Composable
fun LobbyScreen(
    onPlayClick: () -> Unit,
    onServersClick: () -> Unit,
    onModsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val bg = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("novara_prefs", android.content.Context.MODE_PRIVATE)

    var username by remember {
        mutableStateOf(prefs.getString("username", "NovaraPlayer") ?: "NovaraPlayer")
    }
    var showAcc by remember { mutableStateOf(false) }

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

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Pojok kiri atas: Local Account
        Text(
            text = "👤 $username",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .clickable { showAcc = true }
        )

        // Placeholder Character Art (ganti pakai Image kalau sudah ada gambarnya)
        Box(
            modifier = Modifier.align(Alignment.Center).size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🧍", fontSize = 150.sp)
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = purple),
                modifier = Modifier.fillMaxWidth(0.8f).height(60.dp)
            ) {
                Text(
                    "PLAY MINECRAFT",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = onServersClick) { Text("Servers", color = Color.White) }
                OutlinedButton(onClick = onModsClick) { Text("Mods", color = Color.White) }
                OutlinedButton(onClick = onSettingsClick) { Text("Settings", color = Color.White) }
            }
        }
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
                    prefs.edit()
                        .putString("username", clean)
                        .putString("uuid", offlineUuid(clean))
                        .apply()
                    showAcc = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAcc = false }) { Text("Batal") }
            }
        )
    }
}
