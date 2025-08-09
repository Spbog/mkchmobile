package com.mkfunproj.mobilemkch.data

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

class PersistentCookieJar(context: Context) : CookieJar {
    private val prefs = context.getSharedPreferences("cookies", Context.MODE_PRIVATE)

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val key = url.host
        val existing = loadForRequest(url).toMutableList()
        existing.removeAll { e -> cookies.any { it.name == e.name && it.domain == e.domain && it.path == e.path } }
        existing.addAll(cookies)
        val serialized = existing.joinToString("\n") { it.toString() }
        prefs.edit().putString(key, serialized).apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val key = url.host
        val stored = prefs.getString(key, null) ?: return emptyList()
        return stored.split('\n').mapNotNull { line -> Cookie.parse(url, line) }
    }
}


