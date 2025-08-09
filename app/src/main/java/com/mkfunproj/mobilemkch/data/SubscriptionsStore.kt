package com.mkfunproj.mobilemkch.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.subsDataStore by preferencesDataStore(name = "subscriptions")

class SubscriptionsStore(private val context: Context) {
    private object Keys { val boards = stringPreferencesKey("boards") }

    val flow: Flow<Set<String>> = context.subsDataStore.data.map { prefs ->
        val raw = prefs[Keys.boards] ?: "[]"
        runCatching { Json.decodeFromString<List<String>>(raw).toSet() }.getOrElse { emptySet() }
    }

    suspend fun add(board: String) {
        context.subsDataStore.edit { prefs ->
            val current = prefs[Keys.boards]?.let { runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull() }?.toMutableSet() ?: mutableSetOf()
            current.add(board)
            prefs[Keys.boards] = Json.encodeToString(current.toList())
        }
    }

    suspend fun remove(board: String) {
        context.subsDataStore.edit { prefs ->
            val current = prefs[Keys.boards]?.let { runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull() }?.toMutableSet() ?: mutableSetOf()
            current.remove(board)
            prefs[Keys.boards] = Json.encodeToString(current.toList())
        }
    }

    suspend fun clear() { context.subsDataStore.edit { it.remove(Keys.boards) } }

    suspend fun getNow(): Set<String> = flow.first()
}


