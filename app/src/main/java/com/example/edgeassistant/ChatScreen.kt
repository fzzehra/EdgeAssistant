package com.example.edgeassistant

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onModelInit: suspend () -> Unit,
    onSend: suspend (String, ByteArray?, ByteArray?, (String) -> Unit) -> Unit,
    onNewConversation: () -> Unit
) {
    val context = LocalContext.current
    var modelReady by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf(ChatMessage("Model yükleniyor, lütfen bekle...", false))) }
    var loading by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedImageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var recordedAudioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var recordingStartTime by remember { mutableStateOf(0L) }
    var recordingSeconds by remember { mutableStateOf(0) }
    var activeChoices by remember { mutableStateOf<List<CategoryChoice>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val audioRecorder = remember { SimpleAudioRecorder() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    fun sendMessage(prompt: String, imageBytes: ByteArray?, audioBytes: ByteArray?) {
        if (prompt.isBlank() || !modelReady || loading) return
        activeChoices = emptyList()
        input = ""
        selectedImageUri = null
        selectedImageBytes = null
        recordedAudioBytes = null
        loading = true
        messages = messages + ChatMessage(prompt, true) + ChatMessage("", false)
        val assistantIndex = messages.size - 1
        val startTime = System.currentTimeMillis()
        val builder = StringBuilder()
        scope.launch {
            withContext(Dispatchers.IO) {
                onSend(prompt, imageBytes, audioBytes) { chunk -> builder.append(chunk) }
            }
            val elapsed = System.currentTimeMillis() - startTime
            val finalText = builder.toString()
            val isError = finalText.startsWith("Bir hata oluştu")
            val updated = messages.toMutableList()
            if (assistantIndex < updated.size) {
                updated[assistantIndex] = ChatMessage(finalText, false, elapsed, isError)
                messages = updated
            }
            loading = false
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            context.contentResolver.openInputStream(uri)?.use { stream ->
                selectedImageBytes = stream.readBytes()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && cameraImageUri != null) {
            selectedImageUri = cameraImageUri
            context.contentResolver.openInputStream(cameraImageUri!!)?.use { stream ->
                selectedImageBytes = stream.readBytes()
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            val file = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraImageUri = uri
            cameraLauncher.launch(uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            audioRecorder.start()
            isRecording = true
            recordingStartTime = System.currentTimeMillis()
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { onModelInit() }
        modelReady = true
        messages = listOf(ChatMessage(WELCOME_MESSAGE, false))
    }

    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            recordingSeconds = ((System.currentTimeMillis() - recordingStartTime) / 1000).toInt()
            kotlinx.coroutines.delay(200)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.72f)) {
                Text(
                    "🔒 Kategoriler",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
                HorizontalDivider()
                LazyColumn {
                    items(categories) { category ->
                        NavigationDrawerItem(
                            label = { Text("${category.emoji}  ${category.title}") },
                            selected = false,
                            onClick = {
                                onNewConversation()
                                messages = listOf(
                                    ChatMessage("${category.emoji} ${category.title}\n\n${category.greeting}", false)
                                )
                                activeChoices = category.choices
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Text("☰", fontSize = 22.sp)
                    }
                    Text("EdgeAssistant", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(
                    enabled = modelReady && !loading,
                    onClick = {
                        onNewConversation()
                        activeChoices = emptyList()
                        messages = listOf(ChatMessage(WELCOME_MESSAGE, false))
                    }
                ) {
                    Text("🔄")
                }
            }

            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        ChatBubble(msg, onRetry = {
                            val index = messages.indexOf(msg)
                            val previousUserMessage = messages.take(index).lastOrNull { it.isUser }
                            if (previousUserMessage != null) {
                                sendMessage(previousUserMessage.text, null, null)
                            }
                        })
                    }
                    if (loading) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Düşünüyor...")
                            }
                        }
                    }
                }

                if (activeChoices.isNotEmpty() && !loading) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        activeChoices.forEach { choice ->
                            OutlinedButton(
                                onClick = { sendMessage(choice.message, selectedImageBytes, recordedAudioBytes) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            ) {
                                Text(choice.label)
                            }
                        }
                        TextButton(
                            onClick = { activeChoices = emptyList() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("💬 Başka bir şey")
                        }
                    }
                }

                selectedImageUri?.let {
                    val bytes = selectedImageBytes
                    if (bytes != null) {
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Seçilen fotoğraf",
                                modifier = Modifier.size(80.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = {
                                selectedImageUri = null
                                selectedImageBytes = null
                            }) { Text("Kaldır") }
                        }
                    }
                }

                recordedAudioBytes?.let { bytes ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎤 Ses kaydedildi (${bytes.size / 32000} sn civarı)")
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { recordedAudioBytes = null }) { Text("Kaldır") }
                    }
                }

                if (isRecording) {
                    Text("🔴 Kayıt yapılıyor... ${recordingSeconds} sn")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        TextButton(
                            enabled = modelReady && !loading,
                            onClick = { showAttachMenu = true }
                        ) { Text("➕") }
                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("🖼️ Fotoğraf Ekle") },
                                onClick = {
                                    showAttachMenu = false
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📷 Fotoğraf Çek") },
                                onClick = {
                                    showAttachMenu = false
                                    val permission = Manifest.permission.CAMERA
                                    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                                        val file = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        cameraImageUri = uri
                                        cameraLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(permission)
                                    }
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        enabled = modelReady && !loading,
                        placeholder = { Text("Sorunu yaz...") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = { sendMessage(input, selectedImageBytes, recordedAudioBytes) }
                        )
                    )
                    TextButton(
                        enabled = modelReady && !loading,
                        onClick = {
                            if (isRecording) {
                                recordedAudioBytes = audioRecorder.stopAndGetWav()
                                isRecording = false
                            } else {
                                val permission = Manifest.permission.RECORD_AUDIO
                                if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                                    audioRecorder.start()
                                    isRecording = true
                                    recordingStartTime = System.currentTimeMillis()
                                } else {
                                    micPermissionLauncher.launch(permission)
                                }
                            }
                        }
                    ) { Text(if (isRecording) "⏹️" else "🎤") }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        enabled = modelReady && !loading && input.isNotBlank(),
                        onClick = { sendMessage(input, selectedImageBytes, recordedAudioBytes) }
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("↑", color = Color.Black, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}