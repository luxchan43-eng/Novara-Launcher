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
import androidx.compose.runtime.Composable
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
    
    // Daftar versi dummy buat contoh
    val versions = listOf("1.20.4", "1.20.1", "1.19.4", "1.18.2", "1.16.5")

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(24.dp)
        ) {
            // Header & Tombol Back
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

            // List Versi
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(versions) { version ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                // Nanti di sini logika install versi ini
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A152E))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⛏️",
                                fontSize = 24.sp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Minecraft $version",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "Java Edition • Ready to install",
                                    color = Color.Gray,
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
