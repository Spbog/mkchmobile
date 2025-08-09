package com.mkfunproj.mobilemkch.ui.screens

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mkfunproj.mobilemkch.data.Board
import com.mkfunproj.mobilemkch.data.Repository
import com.mkfunproj.mobilemkch.data.SettingsStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class BoardsVm(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    private val settings = SettingsStore(app)
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var boards by mutableStateOf<List<Board>>(emptyList())
    var offline by mutableStateOf(false)

    init {
        viewModelScope.launch { settings.data.collect { offline = it.offlineMode } }
    }

    suspend fun load() {
        isLoading = true
        error = null
        runCatching { repo.getBoards(offline) }
            .onSuccess { boards = it }
            .onFailure { error = it.message }
        isLoading = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardsScreen(
    onOpenThreads: (boardCode: String, boardDesc: String) -> Unit,
    vm: BoardsVm = viewModel()
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.load() }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Доски mkch") }, actions = {
            TextButton(onClick = { scope.launch { vm.load() } }) { Text("Обновить") }
        })
    }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (vm.offline) {
                Text("Оффлайн режим. Показаны сохранённые данные", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(12.dp))
            }
            when {
                vm.isLoading -> CircularProgressIndicator(Modifier.padding(16.dp))
                vm.error != null -> Column(Modifier.padding(16.dp)) {
                    Text(vm.error ?: "", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { scope.launch { vm.load() } }) { Text("Повторить") }
                }
                else -> BoardsList(PaddingValues(12.dp), vm.boards) { onOpenThreads(it.code, it.description) }
            }
        }
    }
}

@Composable
private fun BoardsList(padding: PaddingValues, itemsList: List<Board>, onClick: (Board) -> Unit) {
    LazyColumn(
        contentPadding = padding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().padding(12.dp)
    ) {
        items(itemsList) { board ->
            val desc = if (board.description.isEmpty()) "Без описания" else board.description
            Card(colors = CardDefaults.cardColors(), modifier = Modifier.fillMaxWidth().clickable { onClick(board) }) {
                Column(Modifier.padding(12.dp)) {
                    Text(text = "/${board.code}/", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(2.dp))
                    Text(text = desc, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
            }
        }
    }
}


