package com.example.edgeassistant

import android.content.Context

data class SavedConversation(
    val id: String,
    val title: String,
    val timestamp: Long,
    val messages: List<ChatMessage>
)

private const val US = "\u001F"
private const val RS = "\u001E"
private const val GS = "\u001D"
private const val FS = "\u001C"

object ConversationHistoryStore {
    private const val PREFS_NAME = "edge_assistant_history"
    private const val KEY_CONVERSATIONS = "conversations"

    fun getAll(context: Context): List<SavedConversation> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONVERSATIONS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(FS).mapNotNull { decodeConversation(it) }.sortedByDescending { it.timestamp }
    }

    fun saveOrUpdate(context: Context, id: String, title: String, messages: List<ChatMessage>) {
        if (messages.size < 2) return
        val current = getAll(context).filter { it.id != id }.toMutableList()
        current.add(SavedConversation(id, title, System.currentTimeMillis(), messages))
        persist(context, current)
    }

    fun delete(context: Context, id: String) {
        val current = getAll(context).filter { it.id != id }
        persist(context, current)
    }

    fun clearAll(context: Context) {
        persist(context, emptyList())
    }

    private fun persist(context: Context, conversations: List<SavedConversation>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encoded = conversations.joinToString(FS) { encodeConversation(it) }
        prefs.edit().putString(KEY_CONVERSATIONS, encoded).apply()
    }

    private fun encodeConversation(c: SavedConversation): String {
        val messagesEncoded = c.messages.joinToString(RS) { m ->
            listOf(
                m.text.replace(US, " ").replace(RS, " "),
                m.isUser.toString(),
                (m.durationMs ?: -1L).toString(),
                m.isError.toString(),
                m.attachedImageCount.toString()
            ).joinToString(US)
        }
        return listOf(c.id, c.title, c.timestamp.toString(), messagesEncoded).joinToString(GS)
    }

    private fun decodeConversation(raw: String): SavedConversation? {
        val parts = raw.split(GS)
        if (parts.size < 4) return null
        val id = parts[0]
        val title = parts[1]
        val timestamp = parts[2].toLongOrNull() ?: return null
        val messages = parts[3].split(RS).mapNotNull { msgRaw ->
            val f = msgRaw.split(US)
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