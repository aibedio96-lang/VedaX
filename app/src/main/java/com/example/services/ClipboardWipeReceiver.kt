package com.example.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ClipboardWipeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ClipboardShieldController.wipeClipboardNow(context.applicationContext)
    }
}
