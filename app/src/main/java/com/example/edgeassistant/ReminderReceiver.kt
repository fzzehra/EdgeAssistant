package com.example.edgeassistant

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Assista Hatırlatıcı"
        val message = intent.getStringExtra("message") ?: "Bir etkinliğin vakti geldi."
        
        NotificationHelper.showNotification(context, title, message)
    }
}