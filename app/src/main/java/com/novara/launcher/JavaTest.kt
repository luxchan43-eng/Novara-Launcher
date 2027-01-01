package com.novara.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// Menjalankan "java -version" lalu menampilkan hasilnya di layar
suspend fun testJava(context: Context) {
    val hasil = withContext(Dispatchers.IO) {
        try {
            val jreDir = File(context.filesDir, "jre")
            val lib = File(jreDir, "lib").absolutePath
            val builder = ProcessBuilder(File(jreDir, "bin/java").absolutePath, "-version")
            builder.redirectErrorStream(true)
            builder.environment()["JAVA_HOME"] = jreDir.absolutePath
            builder.environment()["LD_LIBRARY_PATH"] = "$lib/server:$lib"
            val proses = builder.start()
            val output = proses.inputStream.bufferedReader().readText()
            val kode = proses.waitFor()
            if (kode == 0) "BERHASIL ✅\n\n$output" else "GAGAL ❌ (kode $kode)\n\n$output"
        } catch (e: Exception) {
            "GAGAL ❌\n\n${e.message}"
        }
    }
    withContext(Dispatchers.Main) {
        val activity = context as? Activity
        if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
            AlertDialog.Builder(activity)
                .setTitle("Tes Java")
                .setMessage(hasil)
                .setPositiveButton("OK", null)
                .show()
        }
    }
}
