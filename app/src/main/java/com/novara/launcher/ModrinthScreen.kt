package com.novara.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ModHit(val id: String, val title: String, val description: String, val downloads: Long)

private fun enc(text: String) = URLEncoder.encode(text, "UTF-8")

private fun modrinthGet(url: String): String {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 10000
    c.readTimeout = 15000
    c.setRequestProperty("User-Agent", "luxchan43-eng/Novara-Launcher")
    return c.inputStream.bufferedReader().use { it.readText() }
}

private fun searchMods(query: String, gameVersion: String, type: String): List<ModHit> {
    val fabric = if (type == "mod") """["categories:fabric"],""" else ""
    val facets = """[["project_type:$type"],$fabric["versions:$gameVersion"]]"""
    val url = "https://api.modrinth.com/v2/search?limit=20&query=${enc(query)}&facets=${enc(facets)}"
    val hits = JSONObject(modrinthGet(url)).getJSONArray("hits")
    return (0 until hits.length()).map {
        val o = hits.getJSONObject(it)
        ModHit(o.getString("project_id"), o.getString("title"), o.optString("description"), o.optLong("downloads"))
    }
}

private suspend fun downloadMod(context: Context, projectId: String, gameVersion: String, type: String): Boolean = withContext(Dispatchers.IO) {
    try {
        val loader = when (type) {
            "resourcepack" -> "minecraft"
            "shader" -> "iris"
            else -> "fabric"
        }
        val folder = when (type) {
            "resourcepack" -> "resourcepacks"
            "shader" -> "shaderpacks"
            else -> "mods"
        }
        val url = "https://api.modrinth.com/v2/project/$projectId/version" +
            "?loaders=${enc("[\"$loader\"]")}&game_versions=${enc("[\"$gameVersion\"]")}"
        val files = JSONArray(modrinthGet(url)).getJSONObject(0).getJSONArray("files")
        var file = files.getJSONObject(0)
        for (i in 0 until files.length()) {
            if (files.getJSONObject(i).optBoolean("primary")) file = files.getJSONObject(i)
        }
        val name = File(file.getString("filename")).name
        val modsDir = File(context.filesDir, folder).apply { mkdirs() }
        val temp = File(modsDir, "$name.part")
        downloadOne(file.getString("url"), temp) && temp.renameTo(File(modsDir, name))
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

@Composable
fun ModrinthScreen(onBackClick: () -> Unit, type: String = "mod") {
    val context = LocalContext.current
    val blue = Color(0xFF2F5BFF)
    val gameVersion = remember {
        context.getPrefs().all
            .filter { it.key.startsWith("installed_") && it.value == true }
            .keys.map { it.removePrefix("installed_") }
            .maxOrNull() ?: "1.21.1"
    }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf(listOf<ModHit>()) }
    var message by remember { mutableStateOf("Memuat...") }
    val status = remember { mutableStateMapOf<String, String>() }

    fun search() {
        scope.launch {
            message = "Memuat..."
            hits = emptyList()
            try {
                hits = withContext(Dispatchers.IO) { searchMods(query, gameVersion, type) }
                message = if (hits.isEmpty()) "Tidak ada hasil" else ""
            } catch (e: Exception) {
                message = "Gagal mencari. Cek internet."
            }
        }
    }
    LaunchedEffect(Unit) { search() }

    Column(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07061A), Color(0xFF151060)))).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Kembali", tint = Color.White) }
            val judul = when (type) {
                "resourcepack" -> "Resource Pack"
                "shader" -> "Shader"
                else -> "Cari Mod (Fabric)"
            }
            Text("$judul $gameVersion", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Cari nama...") },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { search() }, colors = ButtonDefaults.buttonColors(containerColor = blue)) { Text("Cari", color = Color.White) }
        }
        Spacer(Modifier.height(10.dp))
        if (message.isNotEmpty()) Text(message, color = Color.Gray)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(hits, key = { it.id }) { mod ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF17134A))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mod.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(mod.description, color = Color.LightGray, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${mod.downloads} unduhan", color = Color(0xFF8EA2FF), fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        val state = status[mod.id]
                        Button(
                            enabled = state == null || state == "Gagal",
                            onClick = {
                                status[mod.id] = "Mengunduh..."
                                scope.launch {
                                    status[mod.id] = if (downloadMod(context, mod.id, gameVersion, type)) "Terpasang" else "Gagal"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = blue, disabledContainerColor = Color(0xFF3A3F75), disabledContentColor = Color.White)
                        ) { Text(state ?: "Unduh") }
                    }
                }
            }
        }
    }
}
