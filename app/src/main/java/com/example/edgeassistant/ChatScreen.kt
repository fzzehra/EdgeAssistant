package com.example.edgeassistant

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import java.text.SimpleDateFormat
import java.util.Locale
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.util.UUID

val accentPalette = listOf(
    0xFF6650A4, 0xFF1976D2, 0xFF00897B, 0xFF43A047,
    0xFFFB8C00, 0xFFE53935, 0xFFD81B60, 0xFF3949AB
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    username: String,
    darkMode: String,
    onDarkModeChange: (String) -> Unit,
    accentColorValue: Long,
    onAccentColorChange: (Long) -> Unit,
    onUsernameChange: (String) -> Unit,
    onShowIntro: () -> Unit,
    onModelInit: suspend () -> Unit,
    onSend: suspend (String, List<ByteArray>, ByteArray?, (String) -> Unit) -> Unit,
    onNewConversation: (String?) -> Unit) {
    val context = LocalContext.current
    var modelReady by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf(ChatMessage("Model yükleniyor, lütfen bekle...", false))) }
    var loading by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedImageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPdfPages by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var isRecording by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var recordedAudioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var recordingStartTime by remember { mutableStateOf(0L) }
    var recordingSeconds by remember { mutableStateOf(0) }
    var activeChoices by remember { mutableStateOf<List<CategoryChoice>>(emptyList()) }
    var requestId by remember { mutableStateOf(0) }
    var conversationId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var conversationTitle by remember { mutableStateOf("Genel Sohbet") }
    var historyRefreshTrigger by remember { mutableStateOf(0) }
    var drawerSearchQuery by remember { mutableStateOf("") }
    var historyExpanded by remember { mutableStateOf(true) }
    var categoriesExpanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isDiaryMode by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val audioRecorder = remember { SimpleAudioRecorder() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    fun sendMessage(prompt: String, images: List<ByteArray>, audioBytes: ByteArray?) {
        if (prompt.isBlank() || !modelReady) return
        activeChoices = emptyList()
        val imageCount = images.size
        val isFirstUserMessage = messages.none { it.isUser }
        if (isFirstUserMessage) {
            conversationTitle = prompt.trim().take(40)
        }
        input = ""
        selectedImageUri = null
        selectedImageBytes = null
        selectedPdfPages = emptyList()
        recordedAudioBytes = null
        loading = true
        requestId += 1
        val myRequestId = requestId
        messages = messages + ChatMessage(prompt, true, attachedImageCount = imageCount) + ChatMessage("", false)
        val assistantIndex = messages.size - 1
        val startTime = System.currentTimeMillis()
        val builder = StringBuilder()
        scope.launch {
            withContext(Dispatchers.IO) {
                onSend(prompt, images, audioBytes) { chunk -> builder.append(chunk) }
            }
            if (myRequestId != requestId) return@launch
            val elapsed = System.currentTimeMillis() - startTime
            val finalText = builder.toString()
            val isError = finalText.startsWith("Bir hata oluştu")
            val updated = messages.toMutableList()
            if (assistantIndex < updated.size) {
                updated[assistantIndex] = ChatMessage(finalText, false, elapsed, isError)
                messages = updated
            }
            loading = false
            ConversationHistoryStore.saveOrUpdate(context, conversationId, conversationTitle, messages)
            historyRefreshTrigger += 1
        }
    }

    fun startNewGeneralChat() {
        isDiaryMode = false
        onNewConversation(null)
        activeChoices = emptyList()
        conversationId = UUID.randomUUID().toString()
        conversationTitle = "Genel Sohbet"
        messages = emptyList()
    }

    fun openHistoryItem(saved: SavedConversation) {
        messages = saved.messages
        conversationId = saved.id
        conversationTitle = saved.title
        activeChoices = emptyList()
        val isDiary = saved.title.startsWith("📔")
        isDiaryMode = isDiary
        val diaryPrompt = if (isDiary) DIARY_SYSTEM_INSTRUCTION else null
        onNewConversation(diaryPrompt)
        loading = true
        scope.launch {
            val transcript = saved.messages.joinToString("\n") { m ->
                (if (m.isUser) "Kullanıcı: " else "Asistan: ") + m.text
            }
            val contextPrompt = "Az önce şu konuşmayı yapmıştık, bunu bağlam olarak hatırla:\n\n$transcript\n\n" +
                    "Bu konuşmanın bağlamını anladığını kısaca (tek cümle) belirt."
            onSend(contextPrompt, emptyList(), null) { }
            loading = false
        }
    }

    fun openDiaryForDate(dateKey: String, displayDate: String) {
        isDiaryMode = true
        val existingId = DiaryStore.getConversationIdForDate(context, dateKey)
        val existing = existingId?.let { id -> ConversationHistoryStore.getAll(context).find { it.id == id } }
        if (existing != null) {
            openHistoryItem(existing)
        } else {
            onNewConversation(DIARY_SYSTEM_INSTRUCTION)
            val newId = UUID.randomUUID().toString()
            conversationId = newId
            conversationTitle = "📔 Günlük - $displayDate"
            messages = listOf(ChatMessage("📔 Günlük - $displayDate\n\nBugün günlüğüne ne yazmak istersin?", false))
            activeChoices = categories.first { it.title == "Günlük" }.choices
            DiaryStore.setConversationIdForDate(context, dateKey, newId)
        }
    }

    fun openCategory(category: Category) {
        if (category.title == "Günlük") {
            val today = java.util.Date()
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(today)
            val displayDate = SimpleDateFormat("d MMMM yyyy", Locale("tr")).format(today)
            openDiaryForDate(dateKey, displayDate)
            return
        }
        isDiaryMode = false
        onNewConversation(null)
        conversationId = UUID.randomUUID().toString()
        conversationTitle = category.title
        messages = listOf(ChatMessage("${category.emoji} ${category.title}\n\n${category.greeting}", false))
        activeChoices = category.choices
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

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfPages = renderPdfPagesToImageBytes(context, uri)
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { onModelInit() }
        modelReady = true
        messages = emptyList()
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

    if (showSettings) {
        SettingsDialog(
            username = username,
            darkMode = darkMode,
            accentColorValue = accentColorValue,
            onUsernameChange = onUsernameChange,
            onDarkModeChange = onDarkModeChange,
            onAccentColorChange = onAccentColorChange,
            onDismiss = { showSettings = false }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date(millis))
                        val displayDate = SimpleDateFormat("d MMMM yyyy", Locale("tr")).format(java.util.Date(millis))
                        openDiaryForDate(dateKey, displayDate)
                    }
                    showDatePicker = false
                }) { Text("Seç") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("İptal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.78f)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = drawerSearchQuery,
                        onValueChange = { drawerSearchQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        placeholder = { Text("🔍 Ara") },
                        singleLine = true
                    )

                    DrawerRow(
                        label = "➕  Yeni Sohbet",
                        selected = false,
                        onClick = {
                            startNewGeneralChat()
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )

                    DrawerRow(
                        label = "⚙️  Ayarlar",
                        selected = false,
                        onClick = {
                            showSettings = true
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )

                    DrawerRow(
                        label = "📖  Tanıtım",
                        selected = false,
                        onClick = {
                            onShowIntro()
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )

                    val history = remember(historyRefreshTrigger) { ConversationHistoryStore.getAll(context) }
                    val filteredHistory = if (drawerSearchQuery.isBlank()) history else history.filter {
                        it.title.contains(drawerSearchQuery, ignoreCase = true) ||
                                it.messages.any { m -> m.text.contains(drawerSearchQuery, ignoreCase = true) }
                    }
                    val filteredCategories = if (drawerSearchQuery.isBlank()) categories else categories.filter {
                        it.title.contains(drawerSearchQuery, ignoreCase = true)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { historyExpanded = !historyExpanded }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🕘 Sohbet Geçmişi", style = MaterialTheme.typography.titleSmall)
                        Text(if (historyExpanded) "▲" else "▼", style = MaterialTheme.typography.labelSmall)
                    }

                    if (historyExpanded) {
                        if (filteredHistory.isEmpty()) {
                            Text(
                                "Kayıtlı sohbet yok.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        } else {
                            filteredHistory.forEach { saved ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        DrawerRow(
                                            label = saved.title,
                                            subtitle = saved.messages.firstOrNull { it.isUser }?.text?.take(40),
                                            selected = saved.id == conversationId,
                                            onClick = {
                                                openHistoryItem(saved)
                                                scope.launch { drawerState.close() }
                                            }
                                        )
                                    }
                                    TextButton(onClick = {
                                        ConversationHistoryStore.delete(context, saved.id)
                                        historyRefreshTrigger += 1
                                    }) { Text("✕") }
                                }
                            }
                            if (history.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        ConversationHistoryStore.clearAll(context)
                                        historyRefreshTrigger += 1
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) { Text("🗑️ Tüm Geçmişi Sil") }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoriesExpanded = !categoriesExpanded }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔒 Kategoriler", style = MaterialTheme.typography.titleSmall)
                        Text(if (categoriesExpanded) "▲" else "▼", style = MaterialTheme.typography.labelSmall)
                    }

                    if (categoriesExpanded) {
                        filteredCategories.forEach { category ->
                            DrawerRow(
                                label = "${category.emoji}  ${category.title}",
                                selected = category.title == conversationTitle,
                                onClick = {
                                    openCategory(category)
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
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
                    if (isDiaryMode) {
                        IconButton(onClick = { showDatePicker = true }) {
                            Text("📅", fontSize = 20.sp)
                        }
                    }
                    Text("EdgeAssistant", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(
                    enabled = modelReady && !loading,
                    onClick = { startNewGeneralChat() }
                ) {
                    Text("🔄")
                }
            }

            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    if (messages.isEmpty() && !loading) {
                        Text(
                            "Merhaba, $username",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages) { msg ->
                            ChatBubble(
                                msg,
                                onRetry = {
                                    val index = messages.indexOf(msg)
                                    val previousUserMessage = messages.take(index).lastOrNull { it.isUser }
                                    if (previousUserMessage != null) {
                                        sendMessage(previousUserMessage.text, emptyList(), null)
                                    }
                                },
                                onEdit = {
                                    val index = messages.indexOf(msg)
                                    if (index >= 0) {
                                        input = msg.text
                                        messages = messages.take(index)
                                        requestId += 1
                                        loading = false
                                    }
                                }
                            )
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
                }

                if (activeChoices.isNotEmpty() && !loading) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        activeChoices.forEach { choice ->
                            OutlinedButton(
                                onClick = {
                                    if (choice.fillOnly) {
                                        input = choice.message
                                        activeChoices = emptyList()
                                    } else {
                                        val images = listOfNotNull(selectedImageBytes) + selectedPdfPages
                                        sendMessage(choice.message, images, recordedAudioBytes)
                                    }
                                },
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

                if (selectedPdfPages.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📄 PDF eklendi (${selectedPdfPages.size} sayfa)")
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { selectedPdfPages = emptyList() }) { Text("Kaldır") }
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
                            DropdownMenuItem(
                                text = { Text("📄 PDF Ekle") },
                                onClick = {
                                    showAttachMenu = false
                                    pdfPickerLauncher.launch("application/pdf")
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
                            onSend = {
                                val images = listOfNotNull(selectedImageBytes) + selectedPdfPages
                                val finalPrompt = if (input.isBlank() && images.isNotEmpty()) {
                                    "Bu paylaştığım içeriği incele. Ne tür bir belge/görsel olduğunu söyle ve bununla ilgili sana nasıl yardımcı olabileceğimi (özetleme, analiz, soru cevaplama gibi) kısaca öner."
                                } else {
                                    input
                                }
                                sendMessage(finalPrompt, images, recordedAudioBytes)
                            }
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
                        enabled = modelReady && !loading && (input.isNotBlank() || selectedImageBytes != null || selectedPdfPages.isNotEmpty()),
                        onClick = {
                            val images = listOfNotNull(selectedImageBytes) + selectedPdfPages
                            val finalPrompt = if (input.isBlank() && images.isNotEmpty()) {
                                "Bu paylaştığım içeriği incele. Ne tür bir belge/görsel olduğunu söyle ve bununla ilgili sana nasıl yardımcı olabileceğimi (özetleme, analiz, soru cevaplama gibi) kısaca öner."
                            } else {
                                input
                            }
                            sendMessage(finalPrompt, images, recordedAudioBytes)
                        }
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("↑", color = MaterialTheme.colorScheme.onPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerRow(label: String, subtitle: String? = null, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun SettingsDialog(
    username: String,
    darkMode: String,
    accentColorValue: Long,
    onUsernameChange: (String) -> Unit,
    onDarkModeChange: (String) -> Unit,
    onAccentColorChange: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var editedName by remember { mutableStateOf(username) }
    var showColorPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⚙️ Ayarlar") },
        text = {
            Column {
                Text("Kullanıcı adı", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = editedName,
                    onValueChange = {
                        editedName = it
                        onUsernameChange(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text("Tema", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.padding(top = 4.dp)) {
                    listOf("light" to "☀️ Açık", "dark" to "🌙 Koyu", "system" to "📱 Sistem").forEach { (mode, label) ->
                        FilterChip(
                            selected = darkMode == mode,
                            onClick = { onDarkModeChange(mode) },
                            label = { Text(label) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showColorPicker = !showColorPicker },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sohbet Teması", style = MaterialTheme.typography.labelMedium)
                    Text(if (showColorPicker) "▲" else "▼")
                }

                if (showColorPicker) {
                    Row(modifier = Modifier.padding(top = 8.dp)) {
                        accentPalette.forEach { colorLong ->
                            val color = Color(colorLong)
                            Box(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable { onAccentColorChange(colorLong) }
                            ) {
                                if (colorLong == accentColorValue) {
                                    Text(
                                        "✓",
                                        color = Color.White,
                                        modifier = Modifier.fillMaxSize().padding(top = 6.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}