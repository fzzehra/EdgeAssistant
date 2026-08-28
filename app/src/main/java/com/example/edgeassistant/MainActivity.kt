package com.example.edgeassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.edgeassistant.ui.theme.EdgeAssistantTheme
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import androidx.compose.material3.Checkbox
import androidx.compose.ui.Alignment

class MainActivity : ComponentActivity() {

    private var engine: Engine? = null
    private var conversation: Conversation? = null

    private fun buildConversationConfig(username: String, extraInstruction: String? = null) = ConversationConfig(
        systemInstruction = Contents.of(
            GENERAL_SYSTEM_PROMPT + "\n\nKullanıcının adı: $username. Ona bu isimle hitap et." +
                    (extraInstruction?.let { "\n\n$it" } ?: "")
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var darkMode by remember { mutableStateOf(SettingsStore.getDarkMode(this)) }
            var modelPresent by remember { mutableStateOf(ModelFileChecker.isModelPresent()) }
            var accentColorValue by remember { mutableStateOf(SettingsStore.getAccentColor(this)) }
            var username by remember { mutableStateOf(SettingsStore.getUsername(this)) }
            var hasSeenIntro by remember { mutableStateOf(SettingsStore.hasSeenIntro(this)) }
            var showIntroManually by remember { mutableStateOf(false) }

            val isSystemDark = isSystemInDarkTheme()
            val darkTheme = when (darkMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemDark
            }
            val accentColor = Color(accentColorValue)

            EdgeAssistantTheme(darkTheme = darkTheme, accentColor = accentColor) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when {
                        username == null -> {
                            OnboardingScreen(onDone = { name ->
                                SettingsStore.setUsername(this, name)
                                username = name
                            })
                        }
                        !hasSeenIntro || showIntroManually -> {
                            IntroScreen(onDone = { dontShowAgain ->
                                if (dontShowAgain) {
                                    SettingsStore.setHasSeenIntro(this, true)
                                    hasSeenIntro = true
                                }
                                showIntroManually = false
                            })
                        }
                        !modelPresent -> {
                            ModelDownloadScreen(
                                onOpenDownloadPage = {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm")
                                    )
                                    startActivity(intent)
                                },
                                onCheckAgain = {
                                    modelPresent = ModelFileChecker.isModelPresent()
                                }
                            )
                        }
                        else -> {
                            ChatScreen(
                                username = username ?: "",
                                darkMode = darkMode,
                                onDarkModeChange = {
                                    darkMode = it
                                    SettingsStore.setDarkMode(this, it)
                                },
                                accentColorValue = accentColorValue,
                                onAccentColorChange = {
                                    accentColorValue = it
                                    SettingsStore.setAccentColor(this, it)
                                },
                                onUsernameChange = {
                                    username = it
                                    SettingsStore.setUsername(this, it)
                                },
                                onShowIntro = { showIntroManually = true },
                                onModelInit = {
                                    try {
                                        val engineConfig = EngineConfig(
                                            modelPath = "/data/local/tmp/llm/model.litertlm",
                                            backend = Backend.CPU(),
                                            visionBackend = Backend.CPU(),
                                            audioBackend = Backend.CPU(),
                                            cacheDir = cacheDir.path
                                        )
                                        val newEngine = Engine(engineConfig)
                                        newEngine.initialize()
                                        engine = newEngine
                                        conversation = newEngine.createConversation(buildConversationConfig(username ?: ""))
                                    } catch (e: Exception) {
                                        android.util.Log.e("EdgeAssistant", "Model yüklenemedi: ${e.message}")
                                    }
                                },
                                onSend = { prompt, images, audioBytes, onChunk ->
                                    try {
                                        val parts = mutableListOf<Content>()
                                        images.forEach { parts.add(Content.ImageBytes(it)) }
                                        if (audioBytes != null) parts.add(Content.AudioBytes(audioBytes))
                                        parts.add(Content.Text(prompt))
                                        val result = conversation?.sendMessage(Contents.of(*parts.toTypedArray()))?.toString()
                                            ?: "Model henüz hazır değil."
                                        onChunk(result)
                                    } catch (e: Exception) {
                                        onChunk("Bir hata oluştu, lütfen tekrar dene. (${e.message ?: "bilinmeyen hata"})")
                                    }
                                },
                                onNewConversation = { extra ->
                                    conversation?.close()
                                    conversation = engine?.createConversation(buildConversationConfig(username ?: "", extra))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        conversation?.close()
        engine?.close()
    }
}

@Composable
fun OnboardingScreen(onDone: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Hoş geldin!") },
        text = {
            Column {
                Text("Sana nasıl hitap etmemi istersin?")
                Spacer(modifier = Modifier.padding(4.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Adın") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onDone(name.trim()) }
            ) { Text("Başla") }
        }
    )
}

@Composable
fun IntroScreen(onDone: (Boolean) -> Unit) {
    var dontShowAgain by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("👋 EdgeAssistant'a Hoş Geldin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Tamamen telefonunun içinde çalışırım. Hiçbir verin internete çıkmaz, hiçbir sunucuya gönderilmez.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Sana şu konularda yardımcı olabilirim: mail/mesaj yorumlama, belge özetleme, sağlık raporu açıklama, hukuki evrak sadeleştirme, finansal belge analizi, kişisel notlar ve daha fazlası.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Fotoğraf, ekran görüntüsü, PDF ya da ses kaydı paylaşabilir, ya da direkt sorunu yazabilirsin.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = dontShowAgain, onCheckedChange = { dontShowAgain = it })
            Text("Bir daha gösterme")
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onDone(dontShowAgain) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Tamam, Başlayalım") }
    }
}

@Composable
fun ModelDownloadScreen(onOpenDownloadPage: () -> Unit, onCheckAgain: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("📥 Model Gerekli", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "EdgeAssistant'ı kullanmak için Gemma 4 E2B modelini bir kere indirmen gerekiyor. " +
                    "Bu, yaklaşık 2.6 GB'lık bir dosya, tek seferlik indiriliyor.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onOpenDownloadPage,
            modifier = Modifier.fillMaxWidth()
        ) { Text("🔗 Modeli İndirme Sayfasını Aç") }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "İndirdikten sonra dosyayı bilgisayar üzerinden telefona aktarman gerekiyor " +
                    "(adb push ile /data/local/tmp/llm/model.litertlm konumuna). Aktardıktan sonra aşağıdaki butona bas.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onCheckAgain,
            modifier = Modifier.fillMaxWidth()
        ) { Text("🔄 Tekrar Kontrol Et") }
    }
}