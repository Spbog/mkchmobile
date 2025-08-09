package com.mkfunproj.mobilemkch.ui.screens

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mkfunproj.mobilemkch.data.FavoriteThread
import com.mkfunproj.mobilemkch.data.FavoritesStore

class FavoritesVm(app: Application) : AndroidViewModel(app) {
    private val store = FavoritesStore(app)
    var items by mutableStateOf<List<FavoriteThread>>(emptyList())
    suspend fun observe() { store.flow.collect { items = it } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(vm: FavoritesVm = viewModel(), onOpen: (board: String, id: Int) -> Unit = { _, _ -> }) {
    LaunchedEffect(Unit) { vm.observe() }
    Scaffold(topBar = { TopAppBar(title = { Text("Избранное") }) }) { padding ->
        LazyColumn(
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().padding(12.dp)
        ) {
            if (vm.items.isEmpty()) {
                item { Text("Пока пусто") }
            } else {
                items(vm.items) { fav ->
                    Card(colors = CardDefaults.cardColors()) {
                        Column(Modifier.padding(12.dp).clickable { onOpen(fav.board, fav.id) }) {
                            Text(fav.title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, maxLines = 2)
                            Row {
                                Text("/${fav.board}/", color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.weight(1f))
                                Text(java.text.SimpleDateFormat("yyyy-MM-dd").format(java.util.Date(fav.addedDate)))
                            }
                        }
                    }
                }
            }
        }
    }
}


