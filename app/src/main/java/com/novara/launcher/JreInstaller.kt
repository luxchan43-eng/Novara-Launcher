package com.novara.launcher

import android.content.Context
import android.system.Os
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.tukaani.xz.XZInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// GANTI dengan link .tar.xz milik Anda (mis. dari GitHub Releases).
// Build PojavLauncher biasanya terdiri dari 2 file: universal + bin-arm64.
private val JRE_URLS = listOf(
    "https://raw.githubusercontent.com/FCL-Team/FoldCraftLauncher/abc34f20bee747b02a29a301f642217a74418698/FCL/src/main/jreAssets/app_runtime/java/jre21/universal.tar.xz",
    "https://raw.githubusercontent.com/FCL-Team/FoldCraftLauncher/abc34f20bee747b02a29a301f642217a74418698/FCL/src/main/jreAssets/app_runtime/java/jre21/bin-arm64.tar.xz"
)

suspend fun installJre(context: Context, version: McVersion): Boolean = withContext(Dispatchers.IO) {
    val jreDir = File(context.filesDir, "jre")
    if (File(jreDir, "bin/java").exists()) return@withContext true

    val tmpDir = File(context.filesDir, "jre_tmp")
    tmpDir.deleteRecursively()
    tmpDir.mkdirs()

    suspend fun status(text: String) = withContext(Dispatchers.Main) { version.status = text }

    try {
        JRE_URLS.forEachIndexed { i, url ->
            val archive = File(context.cacheDir, "jre_$i.tar.xz")
            status("Downloading JRE ${i + 1}/${JRE_URLS.size}...")
            download(url, archive)
            status("Extracting JRE ${i + 1}/${JRE_URLS.size}...")
            extractTarXz(archive, tmpDir)
            archive.delete()
        }

        check(File(tmpDir, "bin/java").exists()) { "bin/java tidak ada di arsip JRE" }
        jreDir.deleteRecursively()
        check(tmpDir.renameTo(jreDir)) { "Gagal memindahkan folder JRE" }
        true
    } catch (e: Exception) {
        Log.e("NovaraJRE", "Install JRE gagal: ${e.message}", e)
        tmpDir.deleteRecursively()
        false
    }
}

private fun download(url: String, dest: File) {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 15000
    c.readTimeout = 30000
    try {
        check(c.responseCode == 200) { "HTTP ${c.responseCode} untuk $url" }
        c.inputStream.use { input -> dest.outputStream().use { input.copyTo(it) } }
    } finally {
        c.disconnect()
    }
}

private fun extractTarXz(archive: File, outDir: File) {
    val root = outDir.canonicalPath + File.separator
    TarArchiveInputStream(XZInputStream(archive.inputStream().buffered())).use { tar ->
        while (true) {
            val entry = tar.nextEntry ?: break
            val out = File(outDir, entry.name)
            if (out.canonicalFile == outDir.canonicalFile) continue
            // Tolak path yang keluar dari folder tujuan
            check(out.canonicalPath.startsWith(root)) { "Path tidak aman: ${entry.name}" }

            if (entry.isDirectory) {
                out.mkdirs()
                continue
            }
            out.parentFile?.mkdirs()
            if (entry.isSymbolicLink) {
                out.delete()
                Os.symlink(entry.linkName, out.absolutePath)
            } else if (entry.isLink) {
                File(outDir, entry.linkName).copyTo(out, overwrite = true)
            } else {
                out.outputStream().use { tar.copyTo(it) }
                if (entry.mode and 73 != 0 || entry.name.contains("bin/")) {
                    out.setExecutable(true)
                }
            }
        }
    }
}
