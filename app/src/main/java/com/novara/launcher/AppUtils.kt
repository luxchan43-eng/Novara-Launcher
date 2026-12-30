package com.novara.launcher

import java.net.HttpURLConnection
import java.net.URL

fun fetchText(url: String): String {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 10000; c.readTimeout = 15000
    return c.inputStream.bufferedReader().use { it.readText() }.also { c.disconnect() }
}
