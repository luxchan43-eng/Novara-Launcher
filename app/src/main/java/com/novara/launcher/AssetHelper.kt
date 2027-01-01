package com.novara.launcher

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

suspend fun installAssets(context: Context, vj: JSONObject, version: McVersion): Boolean = withContext(Dispatchers.IO) {
    try {
        val info = vj.getJSONObject("assetIndex")
        val id = info.getString("id")
        val assetsDir = File(context.filesDir, "assets")
        val indexFile = File(assetsDir, "indexes/$id.json")
        indexFile.parentFile?.mkdirs()
        if (!downloadOne(info.getString("url"), indexFile)) return@withContext false

        val objects = JSONObject(indexFile.readText()).getJSONObject("objects")
        val list = objects.keys().asSequence()
            .map { objects.getJSONObject(it) }
            .map { it.getString("hash") to it.getLong("size") }
            .toList().distinct()

        var done = 0
        for (group in list.chunked(8)) {
            val results = coroutineScope {
                group.map { (hash, size) ->
                    async {
                        val path = "${hash.take(2)}/$hash"
                        val f = File(assetsDir, "objects/$path")
                        if (f.length() == size) true
                        else {
                            f.parentFile?.mkdirs()
                            downloadOne("https://resources.download.minecraft.net/$path", f) && f.length() == size
                        }
                    }
                }.awaitAll()
            }
            if (results.any { !it }) return@withContext false
            done += group.size
            withContext(Dispatchers.Main) {
                version.status = "Downloading assets $done/${list.size}"
                version.progress = done * 100 / list.size
            }
        }
        context.getPrefs().edit().putString("assetIndex_${version.name}", id).apply()
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
