package com.mkfunproj.mobilemkch

import android.os.Bundle
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.mkfunproj.mobilemkch.ui.AppRoot
import com.mkfunproj.mobilemkch.ui.theme.MobileMkchTheme
import com.mkfunproj.mobilemkch.workers.ThreadsCheckWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = PeriodicWorkRequestBuilder<ThreadsCheckWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("mkch_threads_check", ExistingPeriodicWorkPolicy.UPDATE, request)
        setContent {
            val settingsStore = com.mkfunproj.mobilemkch.data.SettingsStore(this)
            val settings by settingsStore.data.collectAsState(initial = com.mkfunproj.mobilemkch.data.SettingsData())
            MobileMkchTheme(darkTheme = settings.theme == "dark" || settings.theme == "oled", oled = settings.theme == "oled") {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppRoot()
                }
            }
        }
    }
}


