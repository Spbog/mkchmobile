package com.mkfunproj.mobilemkch.ui.screens

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Divider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mkfunproj.mobilemkch.data.Repository
import coil.compose.AsyncImage
import com.mkfunproj.mobilemkch.data.SettingsStore
import com.mkfunproj.mobilemkch.data.FavoriteThread
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.mkfunproj.mobilemkch.data.ThreadItem
    
class ThreadsVm(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    private val settings = SettingsStore(app)
    private val favStore = com.mkfunproj.mobilemkch.data.FavoritesStore(app)
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var items by mutableStateOf<List<ThreadItem>>(emptyList())
    var offline by mutableStateOf(false)
    var enablePagination by mutableStateOf(false)
    var pageSize by mutableStateOf(10)
    var compactMode by mutableStateOf(false)
    var showFiles by mutableStateOf(true)
    var favorites by mutableStateOf<List<FavoriteThread>>(emptyList())

    init {
        viewModelScope.launch { settings.data.collect {
            offline = it.offlineMode
            enablePagination = it.enablePagination
            pageSize = it.pageSize
            compactMode = it.compactMode
            showFiles = it.showFiles
        } }
        viewModelScope.launch { favStore.flow.collect { favorites = it } }
    }

    fun isFavorite(board: String, id: Int): Boolean = favorites.any { it.board == board && it.id == id }
    fun addFavorite(id: Int, title: String, board: String, boardDesc: String) {
        val fav = FavoriteThread(id = id, title = title, board = board, boardDescription = boardDesc, addedDate = System.currentTimeMillis())
        viewModelScope.launch { favStore.add(fav) }
    }
    fun removeFavorite(id: Int, board: String) { viewModelScope.launch { favStore.remove(id, board) } }

    suspend fun load(board: String) {
        isLoading = true
        error = null
        runCatching { repo.getThreads(board, offline) }
            .onSuccess { items = it }
            .onFailure { error = it.message }
        isLoading = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadsScreen(
    boardCode: String,
    boardDescription: String,
    onOpenThread: (threadId: Int) -> Unit,
    onCreateThread: (boardCode: String) -> Unit = {},
    onNavigateToThread: (board: String, threadId: Int) -> Unit = { _, _ -> },
    vm: ThreadsVm = viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(boardCode) {
        vm.load(boardCode)
        vm.viewModelScope.launch { com.mkfunproj.mobilemkch.data.SettingsStore(context).update { it.copy(lastBoard = boardCode) } }
    }
    var currentPage by androidx.compose.runtime.remember { mutableStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Scaffold(topBar = { TopAppBar(title = { Text("/$boardCode/ — $boardDescription") }, actions = {
        androidx.compose.material3.TextButton(onClick = {
            currentPage = 0
            scope.launch { vm.load(boardCode) }
        }) { Text("Обновить") }
        androidx.compose.material3.TextButton(onClick = { onCreateThread(boardCode) }) { Text("Создать") }
    }) }) { padding ->
        when {
            vm.isLoading -> CircularProgressIndicator(Modifier.padding(16.dp))
            vm.error != null -> Text(vm.error ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            else -> {
                val list = if (vm.enablePagination) {
                    val totalPages = (vm.items.size + vm.pageSize - 1) / vm.pageSize
                    val page = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                    val start = page * vm.pageSize
                    val end = kotlin.math.min(start + vm.pageSize, vm.items.size)
                    vm.items.subList(start, end)
                } else vm.items
                ThreadList(padding, vm, boardCode, boardDescription, onOpenThread, list, onNavigateToThread)
                if (vm.enablePagination) {
                    val totalPages = (vm.items.size + vm.pageSize - 1) / vm.pageSize
                    if (totalPages > 1) {
                        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(12.dp)) {
                            androidx.compose.material3.TextButton(onClick = { if (currentPage > 0) currentPage -= 1 }, enabled = currentPage > 0) { Text("<-") }
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            Text("Страница ${currentPage + 1} из $totalPages")
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            androidx.compose.material3.TextButton(onClick = { if (currentPage < totalPages - 1) currentPage += 1 }, enabled = currentPage < totalPages - 1) { Text("->") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadList(padding: PaddingValues, vm: ThreadsVm, boardCode: String, boardDescription: String, onOpen: (Int) -> Unit, itemsList: List<ThreadItem>, onNavigateToThread: (String, Int) -> Unit) {
    LazyColumn(
        contentPadding = padding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().padding(12.dp)
    ) {
        if (vm.offline) {
            item { Text("Оффлайн режим. Показаны сохранённые данные", color = MaterialTheme.colorScheme.secondary) }
        }
        items(itemsList) { t ->
            if (vm.compactMode) {
                Row(Modifier.fillMaxWidth().clickable { onOpen(t.id) }) {
                    Text("#${t.id}", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(8.dp))
                    Text(t.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                    val fav = vm.isFavorite(boardCode, t.id)
                    Icon(
                        imageVector = if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (fav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.clickable { if (fav) vm.removeFavorite(t.id, boardCode) else vm.addFavorite(t.id, t.title, boardCode, boardDescription) }
                    )
                }
                Row {
                    Text(t.creation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    if ((t.rating ?: 0) > 0) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(" ${(t.rating ?: 0)}", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(8.dp))
                    }
                    if (t.pinned == true) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(8.dp))
                    }
                    if (vm.showFiles && t.files.isNotEmpty()) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(" ${t.files.size}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().clickable { onOpen(t.id) }) {
                    Text("#${t.id}: ${t.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 2)
                    val fav = vm.isFavorite(boardCode, t.id)
                    Icon(
                        imageVector = if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (fav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.clickable { if (fav) vm.removeFavorite(t.id, boardCode) else vm.addFavorite(t.id, t.title, boardCode, boardDescription) }
                    )
                    if (t.pinned == true) { Spacer(Modifier.width(8.dp)); Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }
                }
                Row {
                    if ((t.rating ?: 0) > 0) { Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(4.dp)); Text("${t.rating ?: 0}", style = MaterialTheme.typography.labelSmall); Spacer(Modifier.width(12.dp)) }
                    if (vm.showFiles && t.files.isNotEmpty()) { Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(4.dp)); Text("${t.files.size}", style = MaterialTheme.typography.labelSmall) }
                }
                if (t.text.isNotEmpty()) {
                    FormattedBoardText(
                        text = t.text,
                        onReplyClick = {},
                        onThreadClick = { b, thread -> onNavigateToThread(b, thread.toIntOrNull() ?: 0) }
                    )
                }
            }
            Divider(Modifier.padding(top = 8.dp))
        }
    }
}


