package com.novara.launcher

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile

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
suspend fun installFabric(context: Context, versionName: String): String? = withContext(Dispatchers.IO) {
    try {
val list = org.json.JSONArray(fetchText("https://meta.fabricmc.net/v2/versions/loader/$versionName"))
val loader = list.getJSONObject(0).getJSONObject("loader").getString("version")
val jsonStr = fetchText("https://meta.fabricmc.net/v2/versions/loader/$versionName/$loader/profile/json")

        val obj = org.json.JSONObject(jsonStr)
        val mainClass = obj.optString("mainClass", "net.fabricmc.loader.impl.launch.knot.KnotClient")
        val libs = obj.optJSONArray("libraries") ?: return@withContext mainClass
        val libsDir = File(context.filesDir, "libraries")

        for (i in 0 until libs.length()) {
            val lib = libs.getJSONObject(i)
            val name = lib.optString("name", "")
            if (name.isEmpty()) continue
            val parts = name.split(":")
            if (parts.size < 3) continue

            val group = parts[0]
            val artifact = parts[1]
            val ver = parts[2]
            val baseUrl = lib.optString("url", "https://maven.fabricmc.net/").trimEnd('/')
            val path = "${group.replace('.', '/')}/$artifact/$ver/$artifact-$ver.jar"
            val dest = File(libsDir, path)

            if (!dest.exists()) {
                dest.parentFile?.mkdirs()
                val url = "$baseUrl/$path"
                downloadOne(url, dest)
            }
        }
        mainClass
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
