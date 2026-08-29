package com.example.edgeassistant

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import java.text.SimpleDateFormat
import java.util.Locale
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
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
    var historyExpanded by remember { mutableStateOf(false) }
    var categoriesExpanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showDeleteEventDialog by remember { mutableStateOf(false) }
    var isDiaryMode by remember { mutableStateOf(false) }
    var currentDiaryDay by remember { mutableStateOf(SimpleDateFormat("d", Locale.getDefault()).format(java.util.Date())) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val audioRecorder = remember { SimpleAudioRecorder() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.entries.all { it.value }
        if (granted) {
            NotificationHelper.createNotificationChannel(context)
        }
    }

    fun checkCalendarPermissions(): Boolean {
        val permissions = mutableListOf(
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (!allGranted) {
            calendarPermissionLauncher.launch(permissions.toTypedArray())
        }
        return allGranted
    }

    fun sendMessage(prompt: String, images: List<ByteArray>, audioBytes: ByteArray?) {
        if (prompt.isBlank() || !modelReady) return
        activeChoices = emptyList()

        if (prompt.contains("Yeni bir etkinlik eklemek istiyorum", ignoreCase = true)) {
            if (checkCalendarPermissions()) {
                showAddEventDialog = true
                input = ""
                return
            }
        }

        if (prompt.contains("Takvimimden bir etkinlik silmek istiyorum", ignoreCase = true)) {
            if (checkCalendarPermissions()) {
                showDeleteEventDialog = true
                input = ""
                return
            }
        }

        if (prompt.contains("Bugünkü takvim etkinliklerimi listele", ignoreCase = true)) {
            if (checkCalendarPermissions()) {
                val startOfDay = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                }.timeInMillis
                val endOfDay = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                }.timeInMillis
                
                val events = CalendarManager.getEvents(context, startOfDay, endOfDay)
                val text = if (events.isEmpty()) {
                    "Bugün için herhangi bir etkinlik bulunamadı."
                } else {
                    "📅 Bugünkü Programın:\n\n" + events.joinToString("\n\n") { e ->
                        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(e.startTime))
                        "• $time: ${e.title}${if (e.description.isNullOrBlank()) "" else " (${e.description})"}"
                    }
                }
                messages = messages + ChatMessage(prompt, true) + ChatMessage(text, false)
                input = ""
                return
            }
        }

        val imageCount = images.size
        val isFirstUserMessage = messages.none { it.isUser }
        if (isFirstUserMessage && !isDiaryMode) {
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
        scope.launch {
            val fullConversation = ConversationHistoryStore.getById(context, saved.id) ?: return@launch
            messages = fullConversation.messages
            conversationId = fullConversation.id
            conversationTitle = fullConversation.title
            activeChoices = emptyList()
            val isDiary = fullConversation.title.startsWith("📔")
            isDiaryMode = isDiary
            if (isDiary) {
                currentDiaryDay = fullConversation.title.substringAfter("- ").substringBefore(" ")
            }
            val diaryPrompt = if (isDiary) DIARY_SYSTEM_INSTRUCTION else null
            onNewConversation(diaryPrompt)
            loading = true
            
            val recentMessages = fullConversation.messages.takeLast(10)
            val transcript = recentMessages.joinToString("\n") { m ->
                (if (m.isUser) "Kullanıcı: " else "Asistan: ") + m.text
            }
            val contextPrompt = "Az önce şu konuşmayı yapmıştık (özet bağlam):\n\n$transcript\n\n" +
                    "Bu konuşmanın bağlamını anladığını kısaca belirt."
            onSend(contextPrompt, emptyList(), null) { }
            loading = false
        }
    }

    fun openDiaryForDate(dateKey: String, displayDate: String) {
        isDiaryMode = true
        currentDiaryDay = displayDate.substringBefore(" ")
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
        if (category.title == "Ajanda") {
            checkCalendarPermissions()
        }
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
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            NotificationHelper.createNotificationChannel(context)
        }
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

    if (showAddEventDialog) {
        AddEventDialog(
            onDismiss = { showAddEventDialog = false },
            onAdd = { title, desc, dateMillis, startHour, startMin, durationMin ->
                if (checkCalendarPermissions()) {
                    val cal = java.util.Calendar.getInstance().apply {
                        timeInMillis = dateMillis
                        set(java.util.Calendar.HOUR_OF_DAY, startHour)
                        set(java.util.Calendar.MINUTE, startMin)
                    }
                    val startTime = cal.timeInMillis
                    val endTime = startTime + (durationMin * 60 * 1000)
                    val eventId = CalendarManager.addEvent(context, title, desc, startTime, endTime)
                    
                    if (eventId != null) {
                        NotificationHelper.scheduleNotification(context, "Etkinlik Hatırlatıcısı", title, startTime - 15 * 60 * 1000, eventId)
                        NotificationHelper.scheduleNotification(context, "Etkinlik Başladı", title, startTime, eventId + 100000)
                        
                        messages = messages + ChatMessage("Yeni etkinlik eklendi: $title", false)
                        scope.launch {
                            ConversationHistoryStore.saveOrUpdate(context, conversationId, conversationTitle, messages)
                        }
                    }
                }
                showAddEventDialog = false
            }
        )
    }

    if (showDeleteEventDialog) {
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
        }.timeInMillis
        val weekLater = today + 7 * 24 * 60 * 60 * 1000L
        val events = remember { CalendarManager.getEvents(context, today, weekLater) }
        
        AlertDialog(
            onDismissRequest = { showDeleteEventDialog = false },
            title = { Text("Etkinlik Sil (Gelecek 7 Gün)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (events.isEmpty()) {
                        Text("Silinecek etkinlik bulunamadı.")
                    } else {
                        events.forEach { event ->
                            val time = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(java.util.Date(event.startTime))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$time: ${event.title}", modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    CalendarManager.deleteEvent(context, event.id)
                                    messages = messages + ChatMessage("Etkinlik silindi: ${event.title}", false)
                                    showDeleteEventDialog = false
                                }) { Text("Sil", color = Color.Red) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDeleteEventDialog = false }) { Text("Kapat") }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.78f)) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = drawerSearchQuery,
                        onValueChange = { drawerSearchQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        placeholder = { Text("Ara") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Ara",
                                tint = MaterialTheme.colorScheme.outline
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    DrawerRow(
                        label = "Yeni Sohbet",
                        icon = Icons.Rounded.Add,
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
                        label = "Ayarlar",
                        icon = Icons.Rounded.Settings,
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
                        label = "Tanıtım",
                        icon = Icons.Rounded.Info,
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

                    val history by ConversationHistoryStore.getAllFlow(context).collectAsState(initial = emptyList())
                    val filteredHistory = if (drawerSearchQuery.isBlank()) history else history.filter {
                        it.title.contains(drawerSearchQuery, ignoreCase = true)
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
                        Text("Sohbet Geçmişi", style = MaterialTheme.typography.titleSmall)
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
                                            icon = Icons.Rounded.Description,
                                            selected = saved.id == conversationId,
                                            onClick = {
                                                openHistoryItem(saved)
                                                scope.launch { drawerState.close() }
                                            }
                                        )
                                    }
                                    TextButton(onClick = {
                                        scope.launch {
                                            ConversationHistoryStore.delete(context, saved.id)
                                            historyRefreshTrigger += 1
                                        }
                                    }) { Text("✕") }
                                }
                            }
                            if (history.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            ConversationHistoryStore.clearAll(context)
                                            historyRefreshTrigger += 1
                                        }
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
                        Text("Kategoriler", style = MaterialTheme.typography.titleSmall)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Menü",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (isDiaryMode) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(32.dp)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .clip(CircleShape)
                                .clickable { showDatePicker = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentDiaryDay,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text("Assista", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    enabled = modelReady && !loading,
                    onClick = { startNewGeneralChat() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Yeni Sohbet",
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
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

                if (isRecording) {
                    Text("🔴 Kayıt yapılıyor... ${recordingSeconds} sn", modifier = Modifier.padding(horizontal = 16.dp))
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                IconButton(
                                    enabled = modelReady && !loading,
                                    onClick = { showAttachMenu = true },
                                    modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Ekle",
                                        modifier = Modifier.size(24.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = showAttachMenu,
                                    onDismissRequest = { showAttachMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Fotoğraf Ekle") },
                                        onClick = {
                                            showAttachMenu = false
                                            imagePickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Fotoğraf Çek") },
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
                                        text = { Text("Belge Ekle") },
                                        onClick = {
                                            showAttachMenu = false
                                            pdfPickerLauncher.launch("application/pdf")
                                        }
                                    )
                                }
                            }
                            
                            TextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                enabled = modelReady && !loading,
                                placeholder = { Text("Sorunu yaz...", color = MaterialTheme.colorScheme.outline) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    disabledIndicatorColor = Color.Transparent
                                ),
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
                                ),
                                maxLines = 4
                            )

                            IconButton(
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
                                },
                                modifier = Modifier.size(42.dp)
                            ) {
                                if (isRecording) {
                                    Text("⏹", fontSize = 24.sp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Mikrofon",
                                        modifier = Modifier.size(24.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                enabled = modelReady && !loading && (input.isNotBlank() || selectedImageBytes != null || selectedPdfPages.isNotEmpty()),
                                onClick = {
                                    val images = listOfNotNull(selectedImageBytes) + selectedPdfPages
                                    val finalPrompt = if (input.isBlank() && images.isNotEmpty()) {
                                        "Bu paylaştığım içeriği incele. Ne tür bir belge/görsel olduğunu söyle ve bununla ilgili sana nasıl yardımcı olabileceğimi (özetleme, analiz, soru cevaplama gibi) kısaca öner."
                                    } else {
                                        input
                                    }
                                    sendMessage(finalPrompt, images, recordedAudioBytes)
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (input.isNotBlank() || selectedImageBytes != null || selectedPdfPages.isNotEmpty())
                                            MaterialTheme.colorScheme.primary
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant
                                    )
                            ) {
                                if (loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("↑", color = if (input.isNotBlank() || selectedImageBytes != null || selectedPdfPages.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        if (selectedImageUri != null || selectedPdfPages.isNotEmpty() || recordedAudioBytes != null) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                selectedImageUri?.let {
                                    val bytes = selectedImageBytes
                                    if (bytes != null) {
                                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Seçilen fotoğraf",
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                }
                                if (selectedPdfPages.isNotEmpty()) {
                                    Text("📄 PDF (${selectedPdfPages.size})", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                recordedAudioBytes?.let {
                                    Text("🎤 Ses", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                TextButton(onClick = {
                                    selectedImageUri = null
                                    selectedImageBytes = null
                                    selectedPdfPages = emptyList()
                                    recordedAudioBytes = null
                                }) { Text("Kaldır", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerRow(label: String, subtitle: String? = null, icon: ImageVector? = null, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEventDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Long, Int, Int, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var hour by remember { mutableStateOf(12) }
    var minute by remember { mutableStateOf(0) }
    var duration by remember { mutableStateOf(60) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dateMillis = it }
                    showDatePicker = false
                }) { Text("Tamam") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Etkinlik Ekle") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Detay (Opsiyonel)") }, modifier = Modifier.fillMaxWidth())
                
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Tarih: ${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(java.util.Date(dateMillis))}")
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { showDatePicker = true }) { Text("Değiştir") }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Saat: ")
                    OutlinedTextField(
                        value = hour.toString(),
                        onValueChange = { hour = it.toIntOrNull() ?: 0 },
                        modifier = Modifier.width(70.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                    Text(" : ", modifier = Modifier.padding(horizontal = 4.dp))
                    OutlinedTextField(
                        value = minute.toString(),
                        onValueChange = { minute = it.toIntOrNull() ?: 0 },
                        modifier = Modifier.width(70.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                }

                OutlinedTextField(
                    value = duration.toString(),
                    onValueChange = { duration = it.toIntOrNull() ?: 0 },
                    label = { Text("Süre (Dakika)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onAdd(title, desc, dateMillis, hour, minute, duration) }
            ) { Text("Ekle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}