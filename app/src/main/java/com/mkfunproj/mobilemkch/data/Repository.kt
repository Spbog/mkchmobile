package com.mkfunproj.mobilemkch.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Repository(context: Context) {
    private val api = ApiClient(context)
    private val cache = Cache(context)
    private val json = Json

    suspend fun getBoards(offline: Boolean): List<Board> = withContext(Dispatchers.IO) {
        if (offline) {
            cache.getStale("boards") { json.decodeFromString(it) } ?: emptyList()
        } else {
            val cached = cache.get("boards") { json.decodeFromString<List<Board>>(it) }
            if (cached != null) return@withContext cached
            val boards = api.getBoards()
            cache.set("boards", boards, { json.encodeToString(it) }, ttlSeconds = 600)
            boards
        }
    }

    suspend fun getThreads(board: String, offline: Boolean): List<ThreadItem> = withContext(Dispatchers.IO) {
        if (offline) {
            cache.getStale("threads_$board") { json.decodeFromString(it) } ?: emptyList()
        } else {
            val cached = cache.get("threads_$board") { json.decodeFromString<List<ThreadItem>>(it) }
            if (cached != null) return@withContext cached
            val list = api.getThreads(board)
            cache.set("threads_$board", list, { json.encodeToString(it) }, ttlSeconds = 300)
            list
        }
    }

    suspend fun getThread(board: String, id: Int, offline: Boolean): ThreadDetail? = withContext(Dispatchers.IO) {
        if (offline) {
            cache.getStale("thread_$id") { json.decodeFromString(it) }
        } else {
            cache.get("thread_$id") { json.decodeFromString<ThreadDetail>(it) } ?: api.getThreadDetail(board, id).also {
                cache.set("thread_$id", it, { json.encodeToString(it) }, ttlSeconds = 180)
            }
        }
    }

    suspend fun getComments(board: String, id: Int, offline: Boolean): List<Comment> = withContext(Dispatchers.IO) {
        if (offline) {
            cache.getStale("comments_$id") { json.decodeFromString(it) } ?: emptyList()
        } else {
            val cached = cache.get("comments_$id") { json.decodeFromString<List<Comment>>(it) }
            if (cached != null) return@withContext cached
            val list = api.getComments(board, id)
            cache.set("comments_$id", list, { json.encodeToString(it) }, ttlSeconds = 180)
            list
        }
    }
}


