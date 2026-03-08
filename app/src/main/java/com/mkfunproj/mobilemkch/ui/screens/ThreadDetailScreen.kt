package com.mkfunproj.mobilemkch.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.mkfunproj.mobilemkch.data.Comment
import com.mkfunproj.mobilemkch.data.Repository
import com.mkfunproj.mobilemkch.data.ThreadDetail
import coil.compose.AsyncImage
import com.mkfunproj.mobilemkch.data.SettingsStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class ThreadDetailVm(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    private val settings = SettingsStore(app)
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var detail by mutableStateOf<ThreadDetail?>(null)
    var comments by mutableStateOf<List<Comment>>(emptyList())
    var offline by mutableStateOf(false)

    init { viewModelScope.launch { settings.data.collect { offline = it.offlineMode } } }

    suspend fun load(board: String, id: Int) {
        isLoading = true
        error = null
        runCatching {
            val d = repo.getThread(board, id, offline)
            val c = repo.getComments(board, id, offline)
            d to c
        }.onSuccess { (d, c) ->
            detail = d
            comments = c
        }.onFailure { error = it.message }
        isLoading = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadDetailScreen(
    boardCode: String,
    threadId: Int,
    vm: ThreadDetailVm = viewModel(),
    onAddComment: () -> Unit = {},
    onNavigateToThread: (board: String, thread: Int) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(threadId) { vm.load(boardCode, threadId) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, boardCode, threadId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { vm.load(boardCode, threadId) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Scaffold(
        topBar = { TopAppBar(title = { Text("#$threadId") }, actions = { androidx.compose.material3.TextButton(onClick = { scope.launch { vm.load(boardCode, threadId) } }) { Text("Обновить") } }) },
        floatingActionButton = { FloatingActionButton(onClick = onAddComment) { Icon(Icons.Default.Add, contentDescription = "Add") } }
    ) { padding ->
        when {
            vm.isLoading -> CircularProgressIndicator(Modifier.padding(16.dp))
            vm.error != null -> Text(vm.error ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            else -> Content(padding, vm.detail, vm.comments, onNavigateToThread)
        }
    }
}

@Composable
private fun Content(
    padding: PaddingValues,
    detail: ThreadDetail?,
    comments: List<Comment>,
    onNavigateToThread: (String, Int) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding(),
            start = 12.dp,
            end = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (detail != null) {
            item {
                Card(colors = CardDefaults.cardColors()) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(12.dp)) {
                        Text(detail.title, style = MaterialTheme.typography.titleLarge)
                        Text("/${detail.board}/", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (detail.files.isNotEmpty()) { detail.files.forEach { f -> AsyncImage(model = "https://mkch.pooziqo.xyz$f", contentDescription = null) } }

                        if (detail.text.isNotEmpty()) {
                            FormattedBoardText(
                                text = detail.text,
                                onReplyClick = { commentIdStr ->
                                    val id = commentIdStr.toIntOrNull() ?: return@FormattedBoardText
                                    val index = comments.indexOfFirst { it.id == id }
                                    if (index != -1) {
                                        scope.launch {
                                            listState.animateScrollToItem(index + 3)
                                        }
                                    }
                                },
                                onThreadClick = { b, t -> onNavigateToThread(b, t.toIntOrNull() ?: 0) }
                            )
                        }
                    }
                }
            }
            item { androidx.compose.material3.Divider() }
            item { Text("Комментарии (${comments.size})", style = MaterialTheme.typography.titleMedium) }
        }

        items(comments) { c ->
            Card(colors = CardDefaults.cardColors()) {
                androidx.compose.foundation.layout.Column(Modifier.padding(12.dp)) {
                    androidx.compose.foundation.layout.Row {
                        Text("ID: ${c.id}, ${c.author_code ?: "аноним"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        Text(c.creation.take(10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (c.files.isNotEmpty()) { c.files.forEach { f -> AsyncImage(model = "https://mkch.pooziqo.xyz$f", contentDescription = null) } }

                    if (c.text.isNotEmpty()) {
                        FormattedBoardText(
                            text = c.text,
                            onReplyClick = { commentIdStr ->
                                val id = commentIdStr.toIntOrNull() ?: return@FormattedBoardText
                                val index = comments.indexOfFirst { it.id == id }
                                if (index != -1) {
                                    scope.launch {
                                        listState.animateScrollToItem(index + 3)
                                    }
                                }
                            },
                            onThreadClick = { b, t -> onNavigateToThread(b, t.toIntOrNull() ?: 0) }
                        )
                    }
                }
            }
        }
    }
}


