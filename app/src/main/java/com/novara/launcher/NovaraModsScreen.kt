package com.novara.launcher

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun NovaraModsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val blue = Color(0xFF2F5BFF)
    val modsDir = remember { File(context.filesDir, "mods").apply { mkdirs() } }
    var refresh by remember { mutableIntStateOf(0) }
    val mods = remember(refresh) {
        modsDir.listFiles()?.filter { it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled") }?.sortedBy { it.name } ?: emptyList()
    }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            withContext(Dispatchers.IO) { uris.forEach { importMod(context, it, modsDir) } }
            refresh++
        }
    }

    var showSearch by remember { mutableStateOf(false) }
    if (showSearch) {
        androidx.activity.compose.BackHandler { showSearch = false; refresh++ }
        ModrinthScreen(onBackClick = { showSearch = false; refresh++ })
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07061A), Color(0xFF151060)))).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Kembali", tint = Color.White) }
            Text("Mods", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { showSearch = true }) { Text("Cari Mod", color = Color.White) }
            Button(onClick = { picker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = blue)) {
                Icon(Icons.Default.Add, null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("Tambah Mod", color = Color.White)
            }
        }
        Text("${mods.size} mod terpasang", color = Color(0xFF8EA2FF), fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        if (mods.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Belum ada mod", color = Color.Gray) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(mods, key = { it.name }) { file ->
                    val enabled = file.name.endsWith(".jar")
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF17134A))) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name.removeSuffix(".disabled").removeSuffix(".jar"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${file.length() / 1024} KB", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = enabled, onCheckedChange = {
                                val newName = if (enabled) file.name + ".disabled" else file.name.removeSuffix(".disabled")
                                file.renameTo(File(modsDir, newName))
                                refresh++
                            }, colors = SwitchDefaults.colors(checkedTrackColor = blue))
                            IconButton(onClick = { file.delete(); refresh++ }) { Icon(Icons.Default.Delete, "Hapus", tint = Color(0xFFFF6B6B)) }
                        }
                    }
                }
            }
        }
    }
}

private fun importMod(context: Context, uri: Uri, modsDir: File) {
    try {
        var name: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0)
        }
        val fileName = File(name ?: return).name
        if (!fileName.endsWith(".jar")) return
        context.contentResolver.openInputStream(uri)?.use { input ->
            File(modsDir, fileName).outputStream().use { output -> input.copyTo(output) }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
