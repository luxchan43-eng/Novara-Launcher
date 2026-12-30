package com.novara.launcher

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile

fun Context.getPrefs() = getSharedPreferences("novara_prefs", Context.MODE_PRIVATE)

suspend fun downloadOne(url: String, dest: File): Boolean = withContext(Dispatchers.IO) { 
    try { 
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 20000
        c.inputStream.use { i -> dest.outputStream().use { o -> val b = ByteArray(8192); var r: Int; while (i.read(b).also { r = it } != -1) o.write(b, 0, r) } }
        c.disconnect(); true 
    } catch (e: Exception) { e.printStackTrace(); dest.delete(); false } 
}

suspend fun downloadAndExtractJre(context: Context, version: McVersion): Boolean {
    val jreDir = File(context.filesDir, "jre")
    val jreBin = File(jreDir, "bin/java")
    
    if (!jreBin.exists()) {
        withContext(Dispatchers.Main) { version.status = "Downloading JRE..." }
        val jreUrl = "https://github.com/PojavLauncherTeam/JREAndroid/releases/download/v21.0.2/jre-21.0.2-android-arm64.zip"
        val jreZip = File(context.cacheDir, "jre.zip")
        
        if (!downloadOne(jreUrl, jreZip)) {
            withContext(Dispatchers.Main) { version.status = "JRE Download Failed ❌" }
            return false
        }
        
        withContext(Dispatchers.Main) { version.status = "Extracting JRE..." }
        try {
            ZipFile(jreZip).use { zip ->
                zip.entries().asSequence().forEach { entry ->
                    val outFile = File(jreDir, entry.name)
                    if (entry.isDirectory) outFile.mkdirs()
                    else {
                        outFile.parentFile?.mkdirs()
                        zip.getInputStream(entry).use { input -> outFile.outputStream().use { output -> input.copyTo(output) } }
                        outFile.setExecutable(true)
                    }
                }
            }
            jreZip.delete()
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) { version.status = "JRE Extract Failed ❌" }
            return false
        }
        withContext(Dispatchers.Main) { version.status = "JRE Ready ✅" }
    }
    return true
}
