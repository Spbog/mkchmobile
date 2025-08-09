package com.mkfunproj.mobilemkch.ui.screens

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mkfunproj.mobilemkch.data.ApiClient
import com.mkfunproj.mobilemkch.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.mkfunproj.mobilemkch.util.ImageUtil

class CreateThreadVm(app: Application) : AndroidViewModel(app) {
    private val api = ApiClient(app)
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    fun create(context: Context, board: String, title: String, text: String, uris: List<Uri>, onDone: () -> Unit) {
        isLoading = true
        error = null
        viewModelScope.launch {
            val settings = SettingsStore(getApplication()).data.first()
            val files = withContext(Dispatchers.IO) { uris.mapNotNull { uri -> ImageUtil.downscaleJpeg(context, uri) } }
            try {
                api.createThread(board, title, text, files, passcode = settings.passcode, authKey = settings.key)
                onDone()
            } catch (t: Throwable) {
                error = t.message
            }
            isLoading = false
            withContext(Dispatchers.IO) { files.forEach { it.delete() } }
        }
    }
    private fun copyUriToTemp(context: Context, uri: Uri): File? = ImageUtil.downscaleJpeg(context, uri)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateThreadScreen(boardCode: String, onDone: () -> Unit = {}, vm: CreateThreadVm = viewModel()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { result ->
        picked = result.take(4)
    }
    Scaffold(topBar = { TopAppBar(title = { Text("/$boardCode/ Новый тред") }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Заголовок") }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Текст") },
                modifier = Modifier.fillMaxWidth().weight(1f),
                minLines = 6,
                maxLines = 12
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { launcher.launch("image/*") }) { Text("Фото") }
            }
            if (picked.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    items(picked) { uri -> AsyncImage(model = uri, contentDescription = null, modifier = Modifier.size(64.dp)) }
                }
            }
            if (vm.error != null) Text(vm.error ?: "")
            Button(onClick = { vm.create(context, boardCode, title, text, picked, onDone) }, enabled = title.isNotEmpty() && text.isNotEmpty() && !vm.isLoading, modifier = Modifier.padding(top = 8.dp)) { Text(if (vm.isLoading) "Отправка..." else "Создать") }
        }
    }
}


