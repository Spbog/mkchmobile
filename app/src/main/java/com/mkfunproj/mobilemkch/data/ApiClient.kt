package com.mkfunproj.mobilemkch.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class ApiClient(context: Context) {
    private val baseUrl = "https://mkch.pooziqo.xyz"
    private val apiUrl = "$baseUrl/api/"
    private val userAgent = "MobileMkch/1.0-android-alpha"

    private val json = Json { ignoreUnknownKeys = true }
    private val prefs = context.getSharedPreferences("api_prefs", Context.MODE_PRIVATE)

    private val userAgentInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("Accept-Language", java.util.Locale.getDefault().toLanguageTag())
            .header("User-Agent", userAgent)
            .build()
        chain.proceed(request)
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(userAgentInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .cookieJar(PersistentCookieJar(context))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(apiUrl)
        .addConverterFactory(ScalarsConverterFactory.create())
        .client(httpClient)
        .build()

    private fun parseBoards(body: String): List<Board> = json.decodeFromString(body)
    private fun parseThreads(body: String): List<ThreadItem> = json.decodeFromString(body)
    private fun parseThreadDetail(body: String): ThreadDetail = json.decodeFromString(body)
    private fun parseComments(body: String): List<Comment> = json.decodeFromString(body)

    private fun get(url: String): String {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw RuntimeException("HTTP ${'$'}{resp.code}")
            return resp.body?.string() ?: throw RuntimeException("empty body")
        }
    }

    fun getBoards(): List<Board> = parseBoards(get("${apiUrl}boards/"))

    fun getThreads(boardCode: String): List<ThreadItem> = parseThreads(get("${apiUrl}board/$boardCode"))

    fun getThreadDetail(boardCode: String, threadId: Int): ThreadDetail =
        parseThreadDetail(get("${apiUrl}board/$boardCode/thread/$threadId"))

    fun getComments(boardCode: String, threadId: Int): List<Comment> =
        parseComments(get("${apiUrl}board/$boardCode/thread/$threadId/comments"))

    fun getFullThread(boardCode: String, threadId: Int): Pair<ThreadDetail, List<Comment>> {
        val detail = getThreadDetail(boardCode, threadId)
        val comments = getComments(boardCode, threadId)
        return detail to comments
    }

    fun authenticate(authKey: String) {
        if (authKey.isEmpty()) return
        val url = "$baseUrl/key/auth/"
        val formHtml = get(url)
        val csrf = extractCsrf(formHtml)
        val body = "csrfmiddlewaretoken=${'$'}csrf&key=${'$'}authKey"
            .toRequestBody("application/x-www-form-urlencoded".toMediaType())
        val req = Request.Builder().url(url)
            .post(body)
            .header("Referer", url)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("auth failed ${'$'}{resp.code}")
        }
    }

    fun loginWithPasscode(passcode: String) {
        if (passcode.isEmpty()) return
        val url = "$baseUrl/passcode/enter/"
        val formHtml = get(url)
        val csrf = extractCsrf(formHtml)
        val body = "csrfmiddlewaretoken=${'$'}csrf&passcode=${'$'}passcode"
            .toRequestBody("application/x-www-form-urlencoded".toMediaType())
        val req = Request.Builder().url(url)
            .post(body)
            .header("Referer", url)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("passcode failed ${'$'}{resp.code}")
        }
    }

    fun createThread(boardCode: String, title: String, text: String, files: List<File> = emptyList(), passcode: String = "", authKey: String = "") {
        if (authKey.isNotEmpty()) authenticate(authKey)
        if (passcode.isNotEmpty()) loginWithPasscode(passcode)
        val formUrl = "$baseUrl/boards/board/$boardCode/new"
        val csrf = fetchCsrf(formUrl)
        val req = if (files.isEmpty()) {
            val body = "csrfmiddlewaretoken=$csrf&title=$title&text=$text"
                .toRequestBody("application/x-www-form-urlencoded".toMediaType())
            Request.Builder().url(formUrl).post(body)
        } else {
            val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("csrfmiddlewaretoken", csrf)
                .addFormDataPart("title", title)
                .addFormDataPart("text", text)
            files.forEachIndexed { idx, file ->
                val rb: RequestBody = file.asRequestBody("image/jpeg".toMediaType())
                builder.addFormDataPart("files", "photo_${idx + 1}.jpg", rb)
            }
            Request.Builder().url(formUrl).post(builder.build())
        }
            .header("Referer", formUrl)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("createThread failed ${resp.code}")
        }
    }

    fun addComment(boardCode: String, threadId: Int, text: String, files: List<File> = emptyList(), passcode: String = "", authKey: String = "") {
        if (authKey.isNotEmpty()) authenticate(authKey)
        if (passcode.isNotEmpty()) loginWithPasscode(passcode)
        val formUrl = "$baseUrl/boards/board/$boardCode/thread/$threadId/comment"
        val csrf = fetchCsrf(formUrl)
        val req = if (files.isEmpty()) {
            val body = "csrfmiddlewaretoken=$csrf&text=$text"
                .toRequestBody("application/x-www-form-urlencoded".toMediaType())
            Request.Builder().url(formUrl).post(body)
        } else {
            val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("csrfmiddlewaretoken", csrf)
                .addFormDataPart("text", text)
            files.forEachIndexed { idx, file ->
                val rb: RequestBody = file.asRequestBody("image/jpeg".toMediaType())
                builder.addFormDataPart("files", "photo_${idx + 1}.jpg", rb)
            }
            Request.Builder().url(formUrl).post(builder.build())
        }
            .header("Referer", formUrl)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("addComment failed ${resp.code}")
        }
    }

    private fun fetchCsrf(url: String): String {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw RuntimeException("HTTP ${resp.code}")
            val html = resp.body?.string().orEmpty()
            val regex = Regex("name=['\"]csrfmiddlewaretoken['\"]\\s+value=['\"]([^'\"]+)['\"]")
            val match = regex.find(html) ?: throw RuntimeException("csrf not found")
            return match.groupValues[1]
        }
    }

    fun checkNewThreads(boardCode: String): List<ThreadItem> {
        val current = getThreads(boardCode)
        val key = "savedThreads_${'$'}boardCode"
        val savedRaw = prefs.getString(key, null)
        return if (savedRaw != null) {
            val saved = runCatching { json.decodeFromString<List<ThreadItem>>(savedRaw) }.getOrElse { emptyList() }
            val savedIds = saved.map { it.id }.toSet()
            val newOnes = current.filter { it.id !in savedIds }
            prefs.edit().putString(key, json.encodeToString(current)).apply()
            newOnes
        } else {
            prefs.edit().putString(key, json.encodeToString(current)).apply()
            emptyList()
        }
    }

    private fun extractCsrf(html: String): String {
        val regex = Regex("name=['\"]csrfmiddlewaretoken['\"]\\s+value=['\"]([^'\"]+)['\"]")
        val match = regex.find(html) ?: throw RuntimeException("csrf not found")
        return match.groupValues[1]
    }
}


