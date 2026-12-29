package com.novara.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NovaraApp()
        }
    }
}

// Nama route buat navigasi
object Screens {
    const val HOME = "home"
    const val VERSION_SELECT = "version_select"
}

@Composable
fun NovaraApp() {
    val navController = rememberNavController()
    
    NavHost(navController = navController, startDestination = Screens.HOME) {
        composable(Screens.HOME) {
            HomeScreen(onPlayClick = { 
                // Pindah ke layar pilih versi pas tombol diklik
                navController.navigate(Screens.VERSION_SELECT) 
            })
        }
        composable(Screens.VERSION_SELECT) {
            VersionScreen(onBackClick = { 
                // Balik ke home
                navController.popBackStack() 
            })
        }
    }
}

@Composable
fun HomeScreen(onPlayClick: () -> Unit) {
    val background = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "✦ NOVARA",
                color = purple,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Minecraft Java Launcher",
                color = Color.LightGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = onPlayClick, // <-- Panggil fungsi navigasi di sini
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = purple),
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(
                    text = "PLAY MINECRAFT",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "NOVARA LAUNCHER • v1.0",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun VersionScreen(onBackClick: () -> Unit) {
    val background = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    
    // Data class buat nyimpen info versi
    data class McVersion(val name: String, var status: String)

    // State buat nyimpen list versi & statusnya
    val versions = remember { 
        mutableStateListOf(
            McVersion("1.20.4", "Ready to install"),
            McVersion("1.20.1", "Ready to install"),
            McVersion("1.19.4", "Ready to install"),
            McVersion("1.18.2", "Ready to install"),
            McVersion("1.16.5", "Ready to install")
        ) 
    }

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "← Back",
                    color = Color.LightGray,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { onBackClick() }
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Select Version",
                    color = purple,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(versions) { version ->
                    // Tentukan warna & teks berdasarkan status
                    val cardColor = when(version.status) {
                        "Installed" -> Color(0xFF2E7D32) // Hijau kalau udah install
                        "Downloading..." -> Color(0xFF1565C0) // Biru kalau lagi download
                        else -> Color(0xFF1A152E) // Ungu gelap default
                    }
                    
                    val statusText = when(version.status) {
                        "Installed" -> "✅ Installed"
                        "Downloading..." -> "⏳ Downloading..."
                        else -> "Java Edition • Ready to install"
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                // LOGIKA KLIK DI SINI
                                if (version.status == "Ready to install") {
                                    // Ubah status jadi downloading (simulasi)
                                    version.status = "Downloading..."
                                    
                                    // Nanti di sini kita taruh logic download beneran
                                    // Contoh simulasi selesai download setelah 2 detik:
                                    GlobalScope.launch(Dispatchers.Main) {
                                        delay(2000)
                                        version.status = "Installed"
                                    }
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "⛏️", fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Minecraft ${version.name}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = statusText,
                                    color = Color.LightGray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
