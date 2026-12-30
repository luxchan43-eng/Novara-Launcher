package com.novara.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) { super.onCreate(s); setContent { NovaraApp() } }
}

object Screens {
    const val SPLASH = "splash"
    const val LOBBY = "lobby"
    const val HOME = "home"
    const val VERSION_SELECT = "version_select"
    const val LAUNCHING = "launching/{versionName}"
    const val SETTINGS = "settings"
    const val MODS = "mods"
    const val PROFILES = "profiles"
}

@Composable
fun NovaraApp() {
    val nc = rememberNavController()
    NavHost(navController = nc, startDestination = Screens.SPLASH) {
        composable(Screens.SPLASH) { 
            SplashScreen(onFinish = { 
                nc.navigate(Screens.LOBBY) { popUpTo(Screens.SPLASH) { inclusive = true } } 
            }) 
        }
        composable(Screens.LOBBY) { 
            LobbyScreen(
                onPlayClick = { nc.navigate(Screens.VERSION_SELECT) },
                onServersClick = { /* TODO */ },
                onModsClick = { nc.navigate(Screens.MODS) },
                onSettingsClick = { nc.navigate(Screens.SETTINGS) }
            ) 
        }
        composable(Screens.HOME) { 
            HomeScreen(
                onPlayClick = { nc.navigate(Screens.VERSION_SELECT) }, 
                onSettingsClick = { nc.navigate(Screens.SETTINGS) }, 
                onModsClick = { nc.navigate(Screens.MODS) },
                onProfilesClick = { nc.navigate(Screens.PROFILES) }
            ) 
        }
        composable(Screens.VERSION_SELECT) { VersionScreen(onBackClick = { nc.popBackStack() }, navController = nc) }
        composable(route = Screens.LAUNCHING, arguments = listOf(navArgument("versionName") { type = NavType.StringType })) { 
            LaunchingScreen(versionName = it.arguments?.getString("versionName") ?: "Unknown", onBackClick = { nc.popBackStack() }) 
        }
        composable(Screens.SETTINGS) { SettingsScreen(onBackClick = { nc.popBackStack() }) }
        composable(Screens.MODS) { ModsScreen(onBackClick = { nc.popBackStack() }) }
        composable(Screens.PROFILES) { ProfilesScreen(onBackClick = { nc.popBackStack() }) }
    }
}

@Composable
fun HomeScreen(onPlayClick: () -> Unit, onSettingsClick: () -> Unit, onModsClick: () -> Unit, onProfilesClick: () -> Unit) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF)
    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        Text(text = "🧩", fontSize = 26.sp, modifier = Modifier.align(Alignment.TopStart).padding(16.dp).clickable { onModsClick() })
        Text(text = "📁", fontSize = 26.sp, modifier = Modifier.align(Alignment.TopStart).padding(start = 50.dp, top = 16.dp).clickable { onProfilesClick() })
        
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(text = "✦ NOVARA", color = purple, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Minecraft Java Launcher", color = Color.LightGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(40.dp))
            Button(onClick = onPlayClick, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = purple), modifier = Modifier.fillMaxWidth(0.8f)) { 
                Text(text = "PLAY MINECRAFT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) 
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(text = "NOVARA LAUNCHER • v1.3", color = Color.Gray, fontSize = 11.sp)
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) { 
            Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = Color.LightGray, modifier = Modifier.size(28.dp)) 
        }
    }
}

@Composable
fun VersionScreen(onBackClick: () -> Unit, navController: NavHostController) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF)
    val context = LocalContext.current
    val versions = remember { mutableStateListOf(McVersion("1.21.4", "Ready to install"), McVersion("1.21.1", "Ready to install"), McVersion("1.20.4", "Ready to install"), McVersion("1.20.1", "Ready to install"), McVersion("1.19.4", "Ready to install"), McVersion("1.19.2", "Ready to install"), McVersion("1.18.2", "Ready to install"), McVersion("1.16.5", "Ready to install"), McVersion("1.12.2", "Ready to install"), McVersion("1.8.9", "Ready to install"), McVersion("1.7.10", "Ready to install")) }
    LaunchedEffect(Unit) { val p = context.getPrefs(); versions.forEach { v -> if (p.getBoolean("installed_${v.name}", false)) { v.status = "Installed"; v.info = p.getString("info_${v.name}", "") ?: "" } } }
    
    suspend fun realInstall(version: McVersion): Boolean = withContext(Dispatchers.IO) { 
        try { 
            if (!downloadAndExtractJre(context, version)) return@withContext false

            withContext(Dispatchers.Main) { version.status = "Fetching metadata..." }
            val arr = JSONObject(fetchText("https://launchermeta.mojang.com/mc/game/version_manifest.json")).getJSONArray("versions")
            var vUrl = ""
            for (i in 0 until arr.length()) { 
                val o = arr.getJSONObject(i)
                if (o.getString("id") == version.name) { vUrl = o.getString("url"); break } 
            }
            if (vUrl.isEmpty()) return@withContext false
            
            val vj = JSONObject(fetchText(vUrl))
            val co = vj.getJSONObject("downloads").getJSONObject("client")
            val jarMB = String.format("%.1f", co.getLong("size") / 1024.0 / 1024.0)
            val mainClass = vj.optString("mainClass", "?")
            val jar = File(context.filesDir, "minecraft_${version.name}.jar")
            
            if (!jar.exists() && !downloadOne(URL(co.getString("url")), jar)) return@withContext false
            withContext(Dispatchers.Main) { version.status = "JAR 100%"; version.progress = 100 }
            
            val libs = vj.optJSONArray("libraries")
            val list = mutableListOf<Pair<String, String>>()
            if (libs != null) for (i in 0 until libs.length()) { 
                val a = libs.getJSONObject(i).optJSONObject("downloads")?.optJSONObject("artifact") ?: continue
                val pth = a.optString("path", ""); val u = a.optString("url", "")
                if (pth.isNotEmpty() && u.isNotEmpty()) list.add(pth to u) 
            }
            
            val dir = File(context.filesDir, "libraries")
            var done = 0; val tot = list.size
            for ((pth, u) in list) { 
                val f = File(dir, pth)
                if (!f.exists()) { f.parentFile?.mkdirs(); if (!downloadOne(URL(u), f)) return@withContext false }
                done++; val pc = if (tot > 0) done * 100 / tot else 100
                withContext(Dispatchers.Main) { version.status = "Libs $done/$tot ($pc%)"; version.progress = pc } 
            }
            
            val info = "JAR: ${jarMB}MB • Libs: $done/$tot • Main: ${mainClass.substringAfterLast('.')}"
            context.getPrefs().edit().putBoolean("installed_${version.name}", true).putString("info_${version.name}", info).apply()
            withContext(Dispatchers.Main) { version.info = info; version.progress = 100 }
            true 
        } catch (e: Exception) { e.printStackTrace(); false } 
    }

    MaterialTheme { Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp)) { 
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { 
            Text(text = "← Back", color = Color.LightGray, fontSize = 16.sp, modifier = Modifier.clickable { onBackClick() })
            Spacer(modifier = Modifier.weight(1f))
            Text(text = "Select Version", color = purple, fontSize = 20.sp, fontWeight = FontWeight.Bold) 
        }
        Spacer(modifier = Modifier.height(24.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) { 
            itemsIndexed(versions) { _, version -> 
                val busy = version.status.startsWith("JAR") || version.status.startsWith("Libs") || version.status.startsWith("Fetching") || version.status.startsWith("Downloading") || version.status.startsWith("Extracting")
                val cc = when { 
                    version.status.startsWith("Installed") -> Color(0xFF2E7D32)
                    busy -> Color(0xFF1565C0)
                    else -> Color(0xFF1A152E) 
                }
                val st = when { 
                    version.status.startsWith("Installed") -> "✅ Installed"
                    busy -> version.status
                    else -> "Java Edition • Ready to install" 
                }
                Card(modifier = Modifier.fillMaxWidth().clickable { 
                    if (version.status == "Ready to install") { 
                        version.progress = 0
                        GlobalScope.launch(Dispatchers.Main) { version.status = if (realInstall(version)) "Installed" else "Failed ❌" } 
                    } else if (version.status.startsWith("Installed")) navController.navigate("launching/${version.name}") 
                }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = cc)) { 
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { 
                        Text(text = "⛏️", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column { 
                            Text(text = "Minecraft ${version.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(text = st, color = Color.LightGray, fontSize = 12.sp)
                            if (version.status.startsWith("Installed") && version.info.isNotEmpty()) Text(text = version.info, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                            if (busy) LinearProgressIndicator(progress = { version.progress / 100f }, modifier = Modifier.fillMaxWidth().height(4.dp).padding(top = 8.dp), color = Color.White, trackColor = Color.White.copy(alpha = 0.3f)) 
                        } 
                    } 
                } 
            } 
        } 
    } }
}

@Composable
fun LaunchingScreen(versionName: String, onBackClick: () -> Unit) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF)
    var tp by remember { mutableFloatStateOf(0f) }; val ap by animateFloatAsState(tp, tween(3000), label = "p")
    var rot by remember { mutableFloatStateOf(0f) }; val ar by animateFloatAsState(rot, tween(3000), label = "r")
    LaunchedEffect(Unit) { rot = 360f; tp = 1f; delay(3500); onBackClick() }
    MaterialTheme { Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { 
        Text(text = "✦", color = purple, fontSize = 80.sp, modifier = Modifier.rotate(ar))
        Spacer(modifier = Modifier.height(32.dp))
        Text(text = "Launching...", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Minecraft $versionName", color = Color.LightGray, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(40.dp))
        LinearProgressIndicator(progress = { ap }, modifier = Modifier.fillMaxWidth(0.8f).height(8.dp), color = purple, trackColor = Color.Gray.copy(alpha = 0.2f))
        Spacer(modifier = Modifier.height(48.dp))
        OutlinedButton(onClick = onBackClick, shape = RoundedCornerShape(12.dp)) { Text("Cancel Launch", color = Color.LightGray, fontSize = 14.sp) } 
    } }
}

@Composable
fun SettingsScreen(onBackClick: () -> Unit) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF); val context = LocalContext.current
    var ram by remember { mutableIntStateOf(context.getPrefs().getInt("ram_mb", 1024)) }
    var custom by remember { mutableStateOf(context.getPrefs().getBoolean("custom_args", false)) }
    var maxFps by remember { mutableIntStateOf(context.getPrefs().getInt("max_fps", 60)) }
    var resScale by remember { mutableIntStateOf(context.getPrefs().getInt("res_scale", 100)) }
    var renderer by remember { mutableStateOf(context.getPrefs().getString("renderer", "Default") ?: "Default") }
    LaunchedEffect(ram) { context.getPrefs().edit().putInt("ram_mb", ram).apply() }
    LaunchedEffect(custom) { context.getPrefs().edit().putBoolean("custom_args", custom).apply() }
    LaunchedEffect(maxFps) { context.getPrefs().edit().putInt("max_fps", maxFps).apply() }
    LaunchedEffect(resScale) { context.getPrefs().edit().putInt("res_scale", resScale).apply() }
    LaunchedEffect(renderer) { context.getPrefs().edit().putString("renderer", renderer).apply() }
    val renderers = listOf("Default", "VirGL", "Zink")
    MaterialTheme { Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBackClick) { Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.LightGray) }; Spacer(modifier = Modifier.weight(1f)); Text(text = "Settings", color = purple, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.height(32.dp))
        Text(text = "RAM Allocation", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.height(8.dp)); Text(text = "Current: ${ram}MB", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        Slider(value = ram.toFloat(), onValueChange = { ram = it.toInt() }, valueRange = 512f..4096f, steps = 7, colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple))
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Advanced Graphics", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Max FPS: $maxFps", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        Slider(value = maxFps.toFloat(), onValueChange = { maxFps = it.toInt() }, valueRange = 30f..120f, steps = 17, colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple))
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Resolution Scale: ${resScale}%", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        Slider(value = resScale.toFloat(), onValueChange = { resScale = it.toInt() }, valueRange = 50f..100f, steps = 9, colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple))
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Graphics Renderer", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) { renderers.forEachIndexed { index, label -> SegmentedButton(selected = renderer == label, onClick = { renderer = label }, shape = SegmentedButtonDefaults.itemShape(index = index, count = renderers.size), colors = SegmentedButtonDefaults.colors(activeContainerColor = purple.copy(alpha = 0.3f))) { Text(label, color = if (renderer == label) Color.White else Color.Gray, fontSize = 12.sp) } } }
        Spacer(modifier = Modifier.height(32.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Column(modifier = Modifier.weight(1f)) { Text(text = "Use Custom Java Arguments", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Text(text = "Advanced users only", color = Color.Gray, fontSize = 12.sp) }; Switch(checked = custom, onCheckedChange = { custom = it }, colors = SwitchDefaults.colors(checkedThumbColor = purple, checkedTrackColor = purple.copy(alpha = 0.5f))) }
        Spacer(modifier = Modifier.weight(1f))
        Text(text = "Novara Launcher v1.3\nSettings saved automatically", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    } }
}

@Composable
fun ModsScreen(onBackClick: () -> Unit) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF); val context = LocalContext.current
    val modsDir = File(context.filesDir, "mods").apply { mkdirs() }
    var refresh by remember { mutableIntStateOf(0) }
    val mods = remember(refresh) { modsDir.listFiles()?.filter { it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled") }?.sortedBy { it.name } ?: emptyList() }
    MaterialTheme { Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(text = "← Back", color = Color.LightGray, fontSize = 16.sp, modifier = Modifier.clickable { onBackClick() }); Spacer(modifier = Modifier.weight(1f)); Text(text = "Mods Manager", color = purple, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Drop .jar files into the 'mods' folder via ZArchiver.", color = Color.Gray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(16.dp))
        if (mods.isEmpty()) {
            Text(text = "No mods installed.", color = Color.Gray, fontSize = 14.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                mods.forEach { file ->
                    val enabled = file.name.endsWith(".jar") && !file.name.endsWith(".disabled")
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1A152E))) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = file.nameWithoutExtension.removeSuffix(".disabled"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = "${file.length() / 1024} KB", color = Color.Gray, fontSize = 10.sp)
                            }
                            Switch(checked = enabled, onCheckedChan
                            @Composable
fun SettingsScreen(onBackClick: () -> Unit) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF); val context = LocalContext.current
    var ram by remember { mutableIntStateOf(context.getPrefs().getInt("ram_mb", 1024)) }
    var custom by remember { mutableStateOf(context.getPrefs().getBoolean("custom_args", false)) }
    var maxFps by remember { mutableIntStateOf(context.getPrefs().getInt("max_fps", 60)) }
    var resScale by remember { mutableIntStateOf(context.getPrefs().getInt("res_scale", 100)) }
    var renderer by remember { mutableStateOf(context.getPrefs().getString("renderer", "Default") ?: "Default") }
    LaunchedEffect(ram) { context.getPrefs().edit().putInt("ram_mb", ram).apply() }
    LaunchedEffect(custom) { context.getPrefs().edit().putBoolean("custom_args", custom).apply() }
    LaunchedEffect(maxFps) { context.getPrefs().edit().putInt("max_fps", maxFps).apply() }
    LaunchedEffect(resScale) { context.getPrefs().edit().putInt("res_scale", resScale).apply() }
    LaunchedEffect(renderer) { context.getPrefs().edit().putString("renderer", renderer).apply() }
    val renderers = listOf("Default", "VirGL", "Zink")
    MaterialTheme { Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBackClick) { Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.LightGray) }; Spacer(modifier = Modifier.weight(1f)); Text(text = "Settings", color = purple, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.height(32.dp))
        Text(text = "RAM Allocation", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.height(8.dp)); Text(text = "Current: ${ram}MB", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        Slider(value = ram.toFloat(), onValueChange = { ram = it.toInt() }, valueRange = 512f..4096f, steps = 7, colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple))
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Advanced Graphics", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Max FPS: $maxFps", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        Slider(value = maxFps.toFloat(), onValueChange = { maxFps = it.toInt() }, valueRange = 30f..120f, steps = 17, colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple))
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Resolution Scale: ${resScale}%", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        Slider(value = resScale.toFloat(), onValueChange = { resScale = it.toInt() }, valueRange = 50f..100f, steps = 9, colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple))
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Graphics Renderer", color = Color.LightGray, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) { renderers.forEachIndexed { index, label -> SegmentedButton(selected = renderer == label, onClick = { renderer = label }, shape = SegmentedButtonDefaults.itemShape(index = index, count = renderers.size), colors = SegmentedButtonDefaults.colors(activeContainerColor = purple.copy(alpha = 0.3f))) { Text(label, color = if (renderer == label) Color.White else Color.Gray, fontSize = 12.sp) } } }
        Spacer(modifier = Modifier.height(32.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Column(modifier = Modifier.weight(1f)) { Text(text = "Use Custom Java Arguments", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Text(text = "Advanced users only", color = Color.Gray, fontSize = 12.sp) }; Switch(checked = custom, onCheckedChange = { custom = it }, colors = SwitchDefaults.colors(checkedThumbColor = purple, checkedTrackColor = purple.copy(alpha = 0.5f))) }
        Spacer(modifier = Modifier.weight(1f))
        Text(text = "Novara Launcher v1.3\nSettings saved automatically", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    } }
}

@Composable
fun ModsScreen(onBackClick: () -> Unit) {
    val bg = Color(0xFF100D1C); val purple = Color(0xFF9B6DFF); val context = LocalContext.current
    val modsDir = File(context.filesDir, "mods").apply { mkdirs() }
    var refresh by remember { mutableIntStateOf(0) }
    val mods = remember(refresh) { modsDir.listFiles()?.filter { it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled") }?.sortedBy { it.name } ?: emptyList() }
    MaterialTheme { Column(modifier = Modifier.fillMaxSize().background(bg).padding(24.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(text = "← Back", color = Color.LightGray, fontSize = 16.sp, modifier = Modifier.clickable { onBackClick() }); Spacer(modifier = Modifier.weight(1f)); Text(text = "Mods Manager", color = purple, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Drop .jar files into the 'mods' folder via ZArchiver.", color = Color.Gray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(16.dp))
        if (mods.isEmpty()) {
            Text(text = "No mods installed.", color = Color.Gray, fontSize = 14.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                mods.forEach { file ->
                    val enabled = file.name.endsWith(".jar") && !file.name.endsWith(".disabled")
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1A152E))) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = file.nameWithoutExtension.removeSuffix(".disabled"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = "${file.length() / 1024} KB", color = Color.Gray, fontSize = 10.sp)
                            }
                            Switch(checked = enabled, onCheckedChange = { val newName = if (enabled) file.name + ".disabled" else file.name.removeSuffix(".disabled"); file.renameTo(File(file.parentFile, newName)); refresh++ }, colors = SwitchDefaults.colors(checkedThumbColor = purple, checkedTrackColor = purple.copy(alpha = 0.5f)))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "🗑", fontSize = 18.sp, modifier = Modifier.clickable { file.delete(); refresh++ })
                        }
                    }
                }
            }
        }
    } }
}

data class McVersion(val name: String, var status: String, var progress: Int = 0, var info: String = "")
