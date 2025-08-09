package com.mkfunproj.mobilemkch.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class SettingsData(
    val theme: String = "dark",
    val lastBoard: String = "",
    val autoRefresh: Boolean = true,
    val showFiles: Boolean = true,
    val compactMode: Boolean = false,
    val pageSize: Int = 10,
    val enablePagination: Boolean = false,
    val enableUnstableFeatures: Boolean = false,
    val passcode: String = "",
    val key: String = "",
    val notificationsEnabled: Boolean = false,
    val notificationInterval: Int = 900,
    val offlineMode: Boolean = false
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val lastBoard = stringPreferencesKey("lastBoard")
        val autoRefresh = booleanPreferencesKey("autoRefresh")
        val showFiles = booleanPreferencesKey("showFiles")
        val compactMode = booleanPreferencesKey("compactMode")
        val pageSize = intPreferencesKey("pageSize")
        val enablePagination = booleanPreferencesKey("enablePagination")
        val enableUnstable = booleanPreferencesKey("enableUnstableFeatures")
        val passcode = stringPreferencesKey("passcode")
        val key = stringPreferencesKey("key")
        val notificationsEnabled = booleanPreferencesKey("notificationsEnabled")
        val notificationInterval = intPreferencesKey("notificationInterval")
        val offlineMode = booleanPreferencesKey("offlineMode")
    }

    val data: Flow<SettingsData> = context.dataStore.data.map { p -> p.toSettings() }

    suspend fun update(transform: (SettingsData) -> SettingsData) {
        context.dataStore.edit { prefs ->
            val current = prefs.toSettings()
            val next = transform(current)
            prefs[Keys.theme] = next.theme
            prefs[Keys.lastBoard] = next.lastBoard
            prefs[Keys.autoRefresh] = next.autoRefresh
            prefs[Keys.showFiles] = next.showFiles
            prefs[Keys.compactMode] = next.compactMode
            prefs[Keys.pageSize] = next.pageSize
            prefs[Keys.enablePagination] = next.enablePagination
            prefs[Keys.enableUnstable] = next.enableUnstableFeatures
            prefs[Keys.passcode] = next.passcode
            prefs[Keys.key] = next.key
            prefs[Keys.notificationsEnabled] = next.notificationsEnabled
            prefs[Keys.notificationInterval] = next.notificationInterval
            prefs[Keys.offlineMode] = next.offlineMode
        }
    }

    private fun Preferences.toSettings(): SettingsData = SettingsData(
        theme = this[Keys.theme] ?: "dark",
        lastBoard = this[Keys.lastBoard] ?: "",
        autoRefresh = this[Keys.autoRefresh] ?: true,
        showFiles = this[Keys.showFiles] ?: true,
        compactMode = this[Keys.compactMode] ?: false,
        pageSize = this[Keys.pageSize] ?: 10,
        enablePagination = this[Keys.enablePagination] ?: false,
        enableUnstableFeatures = this[Keys.enableUnstable] ?: false,
        passcode = this[Keys.passcode] ?: "",
        key = this[Keys.key] ?: "",
        notificationsEnabled = this[Keys.notificationsEnabled] ?: false,
        notificationInterval = this[Keys.notificationInterval] ?: 300,
        offlineMode = this[Keys.offlineMode] ?: false
    )
}


