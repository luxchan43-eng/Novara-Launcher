package com.novara.launcher

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

fun Context.getPrefs() = getSharedPreferences("novara_prefs", Context.MODE_PRIVATE)

fun fetchText(url: String): String {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 10000; c.readTimeout = 15000
    return c.inputStream.bufferedReader().use { it.readText() }.also { c.disconnect() }
}
