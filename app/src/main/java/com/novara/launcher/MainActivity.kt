package com.novara.launcher

import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

fun Context.getPrefs() = getSharedPreferences("novara_prefs", Context.MODE_PRIVATE)

// Helper: download teks dengan timeout biar gak hang selamanya
fun fetchText(url: String): String {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 10000
    conn.readTimeout = 15000
    return conn.inputStream.bufferedReader().use { it.readText() }.also { conn.disconnect() }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaraApp() }
    }
}

object Screens {
    const val HOME = "home"
    const val VERSION_SELECT = "version_select"
    const val LAUNCHING = "launching/{versionName}"
    const val SETTINGS = "settings"
}

@Composable
fun NovaraApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screens.HOME) {
        composable(Screens.HOME) {
            HomeScreen(
                onPlayClick = { navController.navigate(Screens.VERSION_SELECT) },
                onSettingsClick = { navController.navigate(Screens.SETTINGS) }
            )
        }
        composable(Screens.VERSION_SELECT) {
            VersionScreen(
                onBackClick = { navController.popBackStack() },
                navController = navController
            )
        }
        composable(
            route = Screens.LAUNCHING,
            arguments = listOf(navArgument("versionName") { type = NavType.StringType })
        ) { backStackEntry ->
            val versionName = backStackEntry.arguments?.getString("versionName") ?: "Unknown"
            LaunchingScreen(
                versionName = versionName,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screens.SETTINGS) {
            SettingsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}

@Composable
fun HomeScreen(onPlayClick: () -> Unit, onSettingsClick: () -> Unit) {
    val background = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    Box(modifier = Modifier.fillMaxSize().background(background)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "✦ NOVARA", color = purple, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Minecraft Java Launcher", color = Color.LightGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(40.dp))
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = purple),
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "PLAY MINECRAFT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(text = "NOVARA LAUNCHER • v1.0", color = Color.Gray, fontSize = 11.sp)
        }
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = Color.LightGray,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun VersionScreen(onBackClick: () -> Unit, navController: NavHostController) {
    val background = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    val context = LocalContext.current

    val versions = remember {
        mutableStateListOf(
            McVersion("1.21.4", "Ready to install"),
            McVersion("1.21.1", "Ready to install"),
            McVersion("1.20.4", "Ready to install"),
            McVersion("1.20.1", "Ready to install"),
            McVersion("1.19.4", "Ready to install"),
            McVersion("1.19.2", "Ready to install"),
            McVersion("1.18.2", "Ready to install"),
            McVersion("1.16.5", "Ready to install"),
            McVersion("1.12.2", "Ready to install"),
            McVersion("1.8.9", "Ready to install"),
            McVersion("1.7.10", "Ready to install")
        )
    }

    LaunchedEffect(Unit) {
        val prefs = context.getPrefs()
        versions.forEach { version ->
            if (prefs.getBoolean("installed_${version.name}", false)) {
                version.status = "Installed"
                version.info = prefs.getString("info_${version.name}", "") ?: ""
            }
        }
    }

    // Download 1 file dengan progress
    suspend fun downloadOne(url: String, destFile: File, onProgress: (Int) -> Unit): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                val totalSize = conn.contentLengthLong
                var downloadedSize = 0L
                conn.inputStream.use { input ->
                    destFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            downloadedSize += bytesRead
                            val percent = if (totalSize > 0) ((downloadedSize * 100) / totalSize).toInt() else 0
                            onProgress(percent)
                        }
                    }
                }
                conn.disconnect()
                true
            } catch (e: Exception) {
                e.printStackTrace()
                destFile.delete() // hapus file setengah jadi biar gak korup
                false
            }
        }
    }

    // LOGIKA INSTALL LENGKAP: metadata -> JAR -> LIBRARIES
    suspend fun realInstall(version: McVersion): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                // 1. Metadata
                withContext(Dispatchers.Main) { version.status = "Fetching metadata..." }
                val manifestJson = JSONObject(fetchText("https://launchermeta.mojang.com/mc/game/version_manifest.json"))
                val versionsArray: JSONArray = manifestJson.getJSONArray("versions")
                var versionUrl = ""
                for (i in 0 until versionsArray.length()) {
                    val obj = versionsArray.getJSONObject(i)
                    if (obj.getString("id") == version.name) { versionUrl = obj.getString("url"); break }
                }
                if (versionUrl.isEmpty()) return@withContext false

                val versionJson = JSONObject(fetchText(versionUrl))
                val clientObj = versionJson.getJSONObject("downloads").getJSONObject("client")
                val jarUrl = clientObj.getString("url")
                val jarSizeBytes = clientObj.getLong("size")
                val mainClass = versionJson.optString("mainClass", "?")

                // 2. Download JAR client
                val destJar = File(context.filesDir, "minecraft_${version.name}.jar")
                if (!destJar.exists()) {
                    val ok = downloadOne(jarUrl, destJar) { percent ->
                        // progress JAR diabaikan di UI, langsung ke status
                    }
                    if (!ok) return@withContext false
                }
                withContext(Dispatchers.Main) {
                    version.status = "JAR 100%"
                    version.progress = 100
                }

                // 3. Kumpulin daftar library yang valid
                val libsArray = versionJson.optJSONArray("libraries")
                val libEntries = mutableListOf<Pair<String, String>>() // path -> url
                if (libsArray != null) {
                    for (i in 0 until libsArray.length()) {
                        val lib = libsArray.getJSONObject(i)
                        val artifact = lib.optJSONObject("downloads")?.optJSONObject("artifact") ?: continue
                        val path = artifact.optString("path", "")
                        val url = artifact.optString("url", "")
                        if (path.isNotEmpty() && url.isNotEmpty()) libEntries.add(path to url)
                    }
                }

                // 4. Download libraries satu-satu
                val libsDir = File(context.filesDir, "libraries")
                val total = libEntries.size
                var downloaded = 0
                for ((path, url) in libEntries) {
                    val outFile = File(libsDir, path)
                    if (!outFile.exists()) {
                        outFile.parentFile?.mkdirs()
                        val ok = downloadOne(url, outFile) { }
                        if (!ok) return@withContext false
                    }
                    downloaded++
                    val percent = if (total > 0) (downloaded * 100) / total else 100
                    withContext(Dispatchers.Main) {
                        version.status = "Libs $downloaded/$total ($percent%)"
                        version.progress = percent
                    }
                }

                // 5. Simpen hasil
                val jarMB = String.format("%.1f", jarSizeBytes / 1024.0 / 1024.0)
                val infoText = "JAR: ${jarMB}MB • Libs: $downloaded/$total • Main: ${mainClass.substringAfterLast('.')}"
                context.getPrefs().edit()
                    .putBoolean("installed_${version.name}", true)
                    .putString("info_${version.name}", infoText)
                    .apply()
                withContext(Dispatchers.Main) {
                    version.info = infoText
                    version.progress = 100
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().background(background).padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(text = "← Back", color = Color.LightGray, fontSize = 16.sp, modifier = Modifier.clickable { onBackClick() })
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "Select Version", color = purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(versions) { index, version ->
                    val isBusy = version.status.startsWith("JAR") ||
                                 version.status.startsWith("Libs") ||
                                 version.status.startsWith("Fetching")
                    val cardColor = when {
                        version.status.startsWith("Installed") -> Color(0xFF2E7D32)
                        isBusy -> Color(0xFF1565C0)
                        else -> Color(0xFF1A152E)
                    }
                    val statusText = when {
                        version.status.startsWith("Installed") -> "✅ Installed"
                        isBusy -> version.status
                        else -> "Java Edition • Ready to install"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (version.status == "Ready to install") {
                                version.progress = 0
                                GlobalScope.launch(Dispatchers.Main) {
                                    val success = realInstall(version)
                                    version.status = if (success) "Installed" else "Failed ❌"
                                }
                            } else if (version.status.startsWith("Installed")) {
                                navController.navigate("launching/${version.name}")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "⛏️", fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(text = "Minecraft ${version.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(text = statusText, color = Color.LightGray, fontSize = 12.sp)
                                if (version.status.startsWith("Installed") && version.info.isNotEmpty()) {
                                    Text(text = version.info, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                }
                                if (version.status.startsWith("JAR") || version.status.startsWith("Libs")) {
                                    LinearProgressIndicator(
                                        progress = { version.progress / 100f },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).padding(top = 8.dp),
                                        color = Color.White,
                                        trackColor = Color.White.copy(alpha = 0.3f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LaunchingScreen(versionName: String, onBackClick: () -> Unit) {
    val background = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    var targetProgress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(targetValue = targetProgress, animationSpec = tween(3000), label = "p")
    var rotation by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(targetValue = rotation, animationSpec = tween(3000), label = "r")
    LaunchedEffect(Unit) { rotation = 360f; targetProgress = 1f; delay(3500); onBackClick() }
    MaterialTheme {
        Column(
            modifier = Modifier.fillMaxSize().background(background).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "✦", color = purple, fontSize = 80.sp, modifier = Modifier.rotate(animatedRotation))
            Spacer(modifier = Modifier.height(32.dp))
            Text(text = "Launching...", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Minecraft $versionName", color = Color.LightGray, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(40.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth(0.8f).height(8.dp),
                color = purple,
                trackColor = Color.Gray.copy(alpha = 0.2f)
            )
            Spacer(modifier = Modifier.height(48.dp))
            OutlinedButton(onClick = onBackClick, shape = RoundedCornerShape(12.dp)) {
                Text("Cancel Launch", color = Color.LightGray, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun SettingsScreen(onBackClick: () -> Unit) {
    val background = Color(0xFF100D1C)
    val purple = Color(0xFF9B6DFF)
    val context = LocalContext.current
    var ramAllocation by remember { mutableIntStateOf(context.getPrefs().getInt("ram_mb", 1024)) }
    var useCustomArgs by remember { mutableStateOf(context.getPrefs().getBoolean("custom_args", false)) }
    LaunchedEffect(ramAllocation) { context.getPrefs().edit().putInt("ram_mb", ramAllocation).apply() }
    LaunchedEffect(useCustomArgs) { context.getPrefs().edit().putBoolean("custom_args", useCustomArgs).apply() }
    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().background(background).padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClick) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.LightGray)
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "Settings", color = purple, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(text = "RAM Allocation", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Current: ${ramAllocation}MB", color = Color.LightGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = ramAllocation.toFloat(),
                onValueChange = { ramAllocation = it.toInt() },
                valueRange = 512f..4096f,
                steps = 7,
                colors = SliderDefaults.colors(thumbColor = purple, activeTrackColor = purple)
            )
            Spacer(modifier = Modifier.height(32.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Use Custom Java Arguments", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Advanced users only", color = Color.Gray, fontSize = 12.sp)
                }
                Switch(
                    checked = useCustomArgs,
                    onCheckedChange = { useCustomArgs = it },
                    colors = Switc
