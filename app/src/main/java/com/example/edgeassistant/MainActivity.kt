package com.example.edgeassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig

class MainActivity : ComponentActivity() {

    private var engine: Engine? = null
    private var conversation: Conversation? = null

    private fun buildConversationConfig() = ConversationConfig(
        systemInstruction = Contents.of(GENERAL_SYSTEM_PROMPT)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ChatScreen(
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
                                conversation = newEngine.createConversation(buildConversationConfig())
                            } catch (e: Exception) {
                                android.util.Log.e("EdgeAssistant", "Model yüklenemedi: ${e.message}")
                            }
                        },
                        onSend = { prompt, imageBytes, audioBytes, onChunk ->
                            try {
                                val parts = mutableListOf<Content>()
                                if (imageBytes != null) parts.add(Content.ImageBytes(imageBytes))
                                if (audioBytes != null) parts.add(Content.AudioBytes(audioBytes))
                                parts.add(Content.Text(prompt))
                                val result = conversation?.sendMessage(Contents.of(*parts.toTypedArray()))?.toString()
                                    ?: "Model henüz hazır değil."
                                onChunk(result)
                            } catch (e: Exception) {
                                onChunk("Bir hata oluştu, lütfen tekrar dene. (${e.message ?: "bilinmeyen hata"})")
                            }
                        },
                        onNewConversation = {
                            conversation?.close()
                            conversation = engine?.createConversation(buildConversationConfig())
                        }
                    )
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