package com.novara.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun ProfilesScreen(onBackClick: () -> Unit) {
    val bg = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    val context = LocalContext.current
    
    // Folder utama profiles
    val profilesDir = File(context.filesDir, "profiles").apply { mkdirs() }
    
    // State refresh buat reload list pas ada perubahan
    var refresh by remember { mutableIntStateOf(0) }
    
    // Baca daftar profile dari folder
    val profiles = remember(refresh) {
        profilesDir.listFiles()?.filter { it.isDirectory }?.map { dir ->
            val versionFile = File(dir, "version.txt")
            val modsDir = File(dir, "mods")
            
            val version = if (versionFile.exists()) versionFile.readText() else "Unknown"
            val modsCount = if (modsDir.exists()) modsDir.listFiles()?.size ?: 0 else 0
            
            Triple(dir.name, version, modsCount)
        }?.sortedBy { it.first } ?: emptyList()
    }

    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp)) {
            // Header
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "← Back", 
                    color = Color.LightGray, 
                    fontSize = 16.sp, 
                    modifier = Modifier.clickable { onBackClick() }
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Modpack Profiles", 
                    color = purple, 
                    fontSize = 20.sp, 
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Tombol Buat Profile Baru
            Button(
                onClick = {
                    val newProfileName = "New Profile ${profiles.size + 1}"
                    val newDir = File(profilesDir, newProfileName).apply { mkdirs() }
                    File(newDir, "version.txt").writeText("1.21.4") // Default versi
                    File(newDir, "mods").mkdirs() // Folder mods kosong
                    refresh++ // Trigger reload
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = purple),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create New Profile", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            // List Profile atau Pesan Kosong
            if (profiles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No profiles yet.\nTap button above to create one!", 
                        color = Color.Gray, 
                        fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(profiles) { (name, version, modsCount) ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { 
                                // TODO: Nanti kita bikin logic buka profile di sini
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A152E))
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(text = "Version: $version • $modsCount mods", color = Color.LightGray, fontSize = 12.sp)
                                }
                                // Tombol Hapus Profile
                                Text(
                                    text = "🗑", 
                                    fontSize = 20.sp, 
                                    modifier = Modifier.clickable {
                                        File(profilesDir, name).deleteRecursively()
                                        refresh++
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
