package com.example.edgeassistant

import android.content.Context
import com.example.edgeassistant.db.AppDatabase
import com.example.edgeassistant.db.ConversationEntity
import com.example.edgeassistant.db.MessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

data class SavedConversation(
    val id: String,
    val title: String,
    val timestamp: Long,
    val messages: List<ChatMessage>
)

object ConversationHistoryStore {
    private const val PREFS_NAME = "edge_assistant_history"
    private const val KEY_CONVERSATIONS = "conversations"
    private const val KEY_MIGRATED = "is_migrated_to_room"

    private fun getDao(context: Context) = AppDatabase.getDatabase(context).conversationDao()

    fun getAllFlow(context: Context): Flow<List<SavedConversation>> {
        checkMigration(context)
        return getDao(context).getAllConversationsFlow().map { entities ->
            entities.map { entity ->
                // Note: This only gets the conversation info, messages are loaded on demand for performance
                SavedConversation(entity.id, entity.title, entity.timestamp, emptyList())
            }
        }
    }

    // Blocking for backward compatibility where needed, but should be avoided
    fun getAll(context: Context): List<SavedConversation> = runBlocking {
        checkMigration(context)
        withContext(Dispatchers.IO) {
            getDao(context).getAllConversations().map { entity ->
                val messages = getDao(context).getMessagesForConversation(entity.id).map { m ->
                    ChatMessage(m.text, m.isUser, m.durationMs, m.isError, m.attachedImageCount)
                }
                SavedConversation(entity.id, entity.title, entity.timestamp, messages)
            }
        }
    }

    suspend fun getById(context: Context, id: String): SavedConversation? = withContext(Dispatchers.IO) {
        val conversations = getDao(context).getAllConversations()
        val entity = conversations.find { it.id == id } ?: return@withContext null
        val messages = getDao(context).getMessagesForConversation(id).map { m ->
            ChatMessage(m.text, m.isUser, m.durationMs, m.isError, m.attachedImageCount)
        }
        SavedConversation(entity.id, entity.title, entity.timestamp, messages)
    }

    suspend fun saveOrUpdate(context: Context, id: String, title: String, messages: List<ChatMessage>) = withContext(Dispatchers.IO) {
        if (messages.size < 2) return@withContext
        val conversation = ConversationEntity(id, title, System.currentTimeMillis())
        val messageEntities = messages.mapIndexed { index, m ->
            MessageEntity(
                conversationId = id,
                text = m.text,
                isUser = m.isUser,
                durationMs = m.durationMs,
                isError = m.isError,
                attachedImageCount = m.attachedImageCount,
                orderIndex = index
            )
        }
        getDao(context).saveConversation(conversation, messageEntities)
    }

    suspend fun delete(context: Context, id: String) = withContext(Dispatchers.IO) {
        getDao(context).deleteConversation(id)
    }

    suspend fun clearAll(context: Context) = withContext(Dispatchers.IO) {
        getDao(context).deleteAllConversations()
    }

    private fun checkMigration(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MIGRATED, false)) return

        val raw = prefs.getString(KEY_CONVERSATIONS, "") ?: ""
        if (raw.isNotBlank()) {
            val oldConversations = raw.split("\u001C").mapNotNull { decodeOldConversation(it) }
            runBlocking {
                oldConversations.forEach { c ->
                    saveOrUpdate(context, c.id, c.title, c.messages)
                }
            }
        }
        prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
    }

    private fun decodeOldConversation(raw: String): SavedConversation? {
        val parts = raw.split("\u001D")
        if (parts.size < 4) return null
        val id = parts[0]
        val title = parts[1]
        val timestamp = parts[2].toLongOrNull() ?: return null
        val messages = parts[3].split("\u001E").mapNotNull { msgRaw ->
            val f = msgRaw.split("\u001F")
            if (f.size < 5) return@mapNotNull null
            ChatMessage(
                text = f[0],
                isUser = f[1].toBoolean(),
                durationMs = f[2].toLongOrNull()?.takeIf { it >= 0 },
                isError = f[3].toBoolean(),
                attachedImageCount = f[4].toIntOrNull() ?: 0
            )
        }
        return SavedConversation(id, title, timestamp, messages)
    }
}