package com.mkfunproj.mobilemkch.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.favDataStore by preferencesDataStore(name = "favorites")

class FavoritesStore(private val context: Context) {
    private object Keys { val list = stringPreferencesKey("list") }

    val flow: Flow<List<FavoriteThread>> = context.favDataStore.data.map { prefs ->
        val raw = prefs[Keys.list] ?: "[]"
        runCatching { Json.decodeFromString<List<FavoriteThread>>(raw) }.getOrElse { emptyList() }
    }

    suspend fun add(item: FavoriteThread) {
        context.favDataStore.edit { prefs ->
            val current = prefs[Keys.list]?.let { runCatching { Json.decodeFromString<List<FavoriteThread>>(it) }.getOrNull() } ?: emptyList()
            if (current.any { it.id == item.id && it.board == item.board }) return@edit
            val next = current + item
            prefs[Keys.list] = Json.encodeToString(next)
        }
    }

    suspend fun remove(threadId: Int, board: String) {
        context.favDataStore.edit { prefs ->
            val current = prefs[Keys.list]?.let { runCatching { Json.decodeFromString<List<FavoriteThread>>(it) }.getOrNull() } ?: emptyList()
            val next = current.filterNot { it.id == threadId && it.board == board }
            prefs[Keys.list] = Json.encodeToString(next)
        }
    }

    suspend fun clear() { context.favDataStore.edit { it.remove(Keys.list) } }
}


