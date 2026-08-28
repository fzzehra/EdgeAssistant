package com.example.edgeassistant

import android.content.Context

object DiaryStore {
    private const val PREFS = "edge_assistant_diary"

    fun getConversationIdForDate(context: Context, dateKey: String): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(dateKey, null)
    }

    fun setConversationIdForDate(context: Context, dateKey: String, conversationId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(dateKey, conversationId).apply()
    }
}