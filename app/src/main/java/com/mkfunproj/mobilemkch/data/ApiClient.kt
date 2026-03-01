package com.mkfunproj.mobilemkch.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class ApiClient(private val context: Context) {
    private val baseUrl = "https://mkch.pooziqo.xyz"
    private val apiUrl = "$baseUrl/api/"
    private val userAgent = "MobileMkch/1.0-android-alpha"

    private val json = Json { ignoreUnknownKeys = true }
    private val prefs = context.getSharedPreferences("api_prefs", Context.MODE_PRIVATE)
    private val cache = Cache(context)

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

    private suspend fun get(url: String, skipAuthCheck: Boolean = false): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).get().build()

        var bodyString: String? = null
        var finalUrlPath: String? = null
        var code = 0

        httpClient.newCall(req).execute().use { resp ->
            code = resp.code
            finalUrlPath = resp.request.url.encodedPath
            bodyString = resp.body?.string()
        }

        if (!skipAuthCheck && finalUrlPath?.contains("/key/auth") == true) {
            val settings = SettingsStore(context).data.first()
            if (settings.key.isNotEmpty()) {
                authenticate(settings.key)

                httpClient.newCall(req).execute().use { retryResp ->
                    if (!retryResp.isSuccessful) throw RuntimeException("HTTP ${retryResp.code}")
                    return@withContext retryResp.body?.string() ?: throw RuntimeException("empty body")
                }
            } else {
                throw RuntimeException("Требуется ключ доступа (укажите в настройках)")
            }
        }

        if (code !in 200..299) throw RuntimeException("HTTP $code")
        return@withContext bodyString ?: throw RuntimeException("empty body")
    }

    suspend fun getBoards(): List<Board> = withContext(Dispatchers.IO) {
        parseBoards(get("${apiUrl}boards/"))
    }

    suspend fun getThreads(boardCode: String): List<ThreadItem> = withContext(Dispatchers.IO) {
        parseThreads(get("${apiUrl}board/$boardCode"))
    }

    suspend fun getThreadDetail(boardCode: String, threadId: Int): ThreadDetail = withContext(Dispatchers.IO) {
        parseThreadDetail(get("${apiUrl}board/$boardCode/thread/$threadId"))
    }

    suspend fun getComments(boardCode: String, threadId: Int): List<Comment> = withContext(Dispatchers.IO) {
        parseComments(get("${apiUrl}board/$boardCode/thread/$threadId/comments"))
    }

    suspend fun getFullThread(boardCode: String, threadId: Int): Pair<ThreadDetail, List<Comment>> = withContext(Dispatchers.IO) {
        val detail = getThreadDetail(boardCode, threadId)
        val comments = getComments(boardCode, threadId)
        detail to comments
    }

    suspend fun authenticate(authKey: String) = withContext(Dispatchers.IO) {
        if (authKey.isEmpty()) return@withContext
        val url = "$baseUrl/key/auth/"
        val formHtml = get(url, skipAuthCheck = true)
        val csrf = extractCsrf(formHtml)
        val body = FormBody.Builder()
            .add("csrfmiddlewaretoken", csrf)
            .add("key", authKey)
            .build()
        val req = Request.Builder().url(url)
            .post(body)
            .header("Referer", url)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("Auth failed: ${'$'}{resp.code}")
        }
    }

    suspend fun loginWithPasscode(passcode: String) = withContext(Dispatchers.IO) {
        if (passcode.isEmpty()) return@withContext
        val url = "$baseUrl/passcode/enter/"
        val formHtml = get(url, skipAuthCheck = true)
        val csrf = extractCsrf(formHtml)
        val body = FormBody.Builder()
            .add("csrfmiddlewaretoken", csrf)
            .add("passcode", passcode)
            .build()
        val req = Request.Builder().url(url)
            .post(body)
            .header("Referer", url)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("Passcode failed: ${'$'}{resp.code}")
        }
    }

    suspend fun createThread(boardCode: String, title: String, text: String, files: List<File> = emptyList(), passcode: String = "", authKey: String = "") = withContext(Dispatchers.IO) {
        if (authKey.isNotEmpty()) authenticate(authKey)
        if (passcode.isNotEmpty()) loginWithPasscode(passcode)
        val formUrl = "$baseUrl/boards/board/$boardCode/new"
        val csrf = fetchCsrf(formUrl)
        val req = if (files.isEmpty()) {
            val body = FormBody.Builder()
                .add("csrfmiddlewaretoken", csrf)
                .add("title", title)
                .add("text", text)
                .build()
            Request.Builder().url(formUrl).post(body)
                .header("Referer", formUrl)
                .build()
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
                .header("Referer", formUrl)
                .build()
        }
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("createThread failed ${resp.code}")
            cache.delete("threads_${boardCode}")
        }
    }

    suspend fun addComment(boardCode: String, threadId: Int, text: String, files: List<File> = emptyList(), passcode: String = "", authKey: String = "") = withContext(Dispatchers.IO) {
        if (authKey.isNotEmpty()) authenticate(authKey)
        if (passcode.isNotEmpty()) loginWithPasscode(passcode)
        val formUrl = "$baseUrl/boards/board/$boardCode/thread/$threadId/comment"
        val csrf = fetchCsrf(formUrl)
        val req = if (files.isEmpty()) {
            val body = FormBody.Builder()
                .add("csrfmiddlewaretoken", csrf)
                .add("text", text)
                .build()
            Request.Builder().url(formUrl).post(body)
            .header("Referer", formUrl)
            .build()
        } else {
            val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("csrfmiddlewaretoken", csrf)
                .addFormDataPart("text", text)
            files.forEachIndexed { idx, file ->
                val rb: RequestBody = file.asRequestBody("image/jpeg".toMediaType())
                builder.addFormDataPart("files", "photo_${idx + 1}.jpg", rb)
            }
            Request.Builder().url(formUrl).post(builder.build())
                .header("Referer", formUrl)
                .build()
        }
        httpClient.newCall(req).execute().use { resp ->
            if (!(resp.code == 200 || resp.code == 302)) throw RuntimeException("addComment failed ${resp.code}")
            cache.delete("comments_${threadId}")
        }
    }

    private suspend fun fetchCsrf(url: String): String = withContext(Dispatchers.IO) {
        val html = get(url)
        val regex = Regex("name=['\"]csrfmiddlewaretoken['\"]\\s+value=['\"]([^'\"]+)['\"]")
        val match = regex.find(html) ?: throw RuntimeException("csrf not found")
        return@withContext match.groupValues[1]
    }

    suspend fun checkNewThreads(boardCode: String): List<ThreadItem> = withContext(Dispatchers.IO) {
        val current = getThreads(boardCode)
        val key = "savedThreads_${boardCode}"
        val savedRaw = prefs.getString(key, null)
        return@withContext if (savedRaw != null) {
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


