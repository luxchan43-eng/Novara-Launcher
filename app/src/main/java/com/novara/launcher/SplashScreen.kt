package com.novara.launcher

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinish: () -> Unit) {
    val purple = Color(0xFF9B6DFF)
    var alpha by remember { mutableFloatStateOf(0f) }
    val animatedAlpha by animateFloatAsState(alpha, animationSpec = tween(1500), label = "fade")
    
    LaunchedEffect(Unit) {
        alpha = 1f
        delay(2000) // Tampil 2 detik
        onFinish()
    }
    
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF100D1C)), contentAlignment = Alignment.Center) {
        Text(text = "✦ NOVARA", color = purple.copy(alpha = animatedAlpha), fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
    }
}
