package com.novara.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LobbyScreen(onPlayClick: () -> Unit, onServersClick: () -> Unit, onModsClick: () -> Unit, onSettingsClick: () -> Unit) {
    val bg = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    
    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Placeholder Character Art (nanti ganti pake gambar beneran)
        Box(
            modifier = Modifier.align(Alignment.Center).size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🧍", fontSize = 150.sp) // Nanti ganti Image(painterResource(R.drawable.character))
        }
        
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = purple),
                modifier = Modifier.fillMaxWidth(0.8).height(60.dp)
            ) {
                Text("PLAY MINECRAFT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = onServersClick) { Text("Servers", color = Color.White) }
                OutlinedButton(onClick = onModsClick) { Text("Mods", color = Color.White) }
                OutlinedButton(onClick = onSettingsClick) { Text("Settings", color = Color.White) }
            }
        }
    }
}
