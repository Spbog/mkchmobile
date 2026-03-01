package com.mkfunproj.mobilemkch.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewModelScope
import com.mkfunproj.mobilemkch.data.Board
import com.mkfunproj.mobilemkch.data.Repository
import com.mkfunproj.mobilemkch.data.SubscriptionsStore
import kotlinx.coroutines.launch
import com.mkfunproj.mobilemkch.util.NotificationHelper
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.mkfunproj.mobilemkch.workers.ThreadsCheckWorker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mkfunproj.mobilemkch.data.SettingsData
import com.mkfunproj.mobilemkch.data.SettingsStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class SettingsVm(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val subs = SubscriptionsStore(app)
    private val repo = Repository(app)
    val flow = store.data
    val subsFlow = subs.flow
    var boards by mutableStateOf<List<Board>>(emptyList())
    fun update(transform: (SettingsData) -> SettingsData) {
        viewModelScope.launch { store.update(transform) }
    }
    fun toggleSub(board: String, enabled: Boolean) { viewModelScope.launch { if (enabled) subs.add(board) else subs.remove(board) } }
    fun loadBoards() { viewModelScope.launch { boards = runCatching { repo.getBoards(offline = false) }.getOrElse { emptyList() } } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: SettingsVm = viewModel()) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val settings by vm.flow.collectAsState(initial = SettingsData())
    val subs by vm.subsFlow.collectAsState(initial = emptySet())
    LaunchedEffect(Unit) { vm.loadBoards() }
    Scaffold(topBar = { TopAppBar(title = { Text("Настройки") }) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Показывать файлы", modifier = Modifier.weight(1f))
                Checkbox(checked = settings.showFiles, onCheckedChange = { vm.update { it.copy(showFiles = it.showFiles.not()) } })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Компактный режим", modifier = Modifier.weight(1f))
                Checkbox(checked = settings.compactMode, onCheckedChange = { vm.update { it.copy(compactMode = it.compactMode.not()) } })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Разстраничивание", modifier = Modifier.weight(1f))
                Checkbox(checked = settings.enablePagination, onCheckedChange = { vm.update { it.copy(enablePagination = it.enablePagination.not()) } })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Тема", modifier = Modifier.weight(1f))
                val themeLabel = when(settings.theme) {
                    "oled" -> "OLED"
                    "dark" -> "Тёмная"
                    "white" -> "Белая"
                    else -> "Системная"
                }
                Button(onClick = {
                    val next = when(settings.theme){
                        "oled" -> "dark"
                        "dark" -> "white"
                        "white" -> "oled"
                        else -> "Системная"
                    }
                    vm.update { it.copy(theme = next) }
                }) { Text(themeLabel) }
            }
            OutlinedTextField(
                value = settings.passcode,
                onValueChange = { v -> vm.update { it.copy(passcode = v) } },
                label = { Text("Passcode для постинга") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = settings.key,
                onValueChange = { v -> vm.update { it.copy(key = v) } },
                label = { Text("Ключ аутентификации") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Уведомления (beta)", modifier = Modifier.weight(1f))
                Checkbox(checked = settings.notificationsEnabled, onCheckedChange = { vm.update { it.copy(notificationsEnabled = it.notificationsEnabled.not()) } })
            }
            if (settings.notificationsEnabled) {
                Text("Подписки на доски")
                if (vm.boards.isEmpty()) {
                    Text("Загрузка...")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        vm.boards.forEach { b ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("/${b.code}/ ${b.description}", modifier = Modifier.weight(1f))
                                val on = subs.contains(b.code)
                                Checkbox(checked = on, onCheckedChange = { vm.toggleSub(b.code, !on) })
                            }
                        }
                    }
                }
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { NotificationHelper.notifyTest(ctx) }) { Text("Тест-уведомление") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        val req = OneTimeWorkRequestBuilder<ThreadsCheckWorker>().build()
                        WorkManager.getInstance(ctx).enqueueUniqueWork("mkch_threads_check_now", ExistingWorkPolicy.REPLACE, req)
                    }) { Text("Проверить сейчас") }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Интервал проверки", modifier = Modifier.weight(1f))
                    val options = listOf(300 to "5 мин", 900 to "15 мин", 1800 to "30 мин", 3600 to "1 час")
                    androidx.compose.material3.TextButton(onClick = {
                        val idx = options.indexOfFirst { it.first == settings.notificationInterval }.let { if (it == -1) 1 else it }
                        val next = options[(idx + 1) % options.size].first
                        vm.update { it.copy(notificationInterval = next) }
                        val req = OneTimeWorkRequestBuilder<ThreadsCheckWorker>().build()
                        WorkManager.getInstance(ctx).enqueueUniqueWork("mkch_threads_check_now", ExistingWorkPolicy.REPLACE, req)
                    }) { Text(options.find { it.first == settings.notificationInterval }?.second ?: "15 мин") }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Принудительно оффлайн", modifier = Modifier.weight(1f))
                Checkbox(checked = settings.offlineMode, onCheckedChange = { vm.update { it.copy(offlineMode = it.offlineMode.not()) } })
            }
            val ctx = androidx.compose.ui.platform.LocalContext.current
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    scope.launch { com.mkfunproj.mobilemkch.data.Cache(ctx).clearAll() }
                }) { Text("Очистить кэш API") }
                Spacer(Modifier.weight(1f))
                Button(onClick = { /* Coil кэш чистить можно при необходимости */ }) { Text("Очистить кэш изображ.") }
            }
        }
    }
}


