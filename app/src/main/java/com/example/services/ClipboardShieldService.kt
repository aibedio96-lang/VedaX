package com.example.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ClipboardShieldService : Service() {

    companion object {
        const val CHANNEL_ID = "vedax_clipboard_shield"
        const val NOTIFICATION_ID = 4042
        const val ACTION_START_COUNTDOWN = "com.example.action.START_CLIPBOARD_COUNTDOWN"
        const val ACTION_STOP_COUNTDOWN = "com.example.action.STOP_CLIPBOARD_COUNTDOWN"
        const val EXTRA_SECONDS = "extra_seconds"
        const val EXTRA_CATEGORY = "extra_category"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_COUNTDOWN -> {
                timerJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> {
                val seconds = intent?.getIntExtra(EXTRA_SECONDS, 30) ?: 30
                val category = intent?.getStringExtra(EXTRA_CATEGORY) ?: "Sensitive Data"
                startForegroundWithCountdown(seconds, category)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithCountdown(seconds: Int, category: String) {
        val initialNotification = buildNotification(seconds, category)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var remaining = seconds
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            while (remaining > 0) {
                delay(1000L)
                remaining--
                nm.notify(NOTIFICATION_ID, buildNotification(remaining, category))
            }
            ClipboardShieldController.wipeClipboardNow(applicationContext, fromAutoTimer = true)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun buildNotification(remainingSec: Int, category: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val wipeNowIntent = PendingIntent.getBroadcast(
            this,
            2,
            Intent(this, ClipboardWipeReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vedax_shield_tile)
            .setContentTitle("VedaX Clipboard Shield • ${remainingSec}s")
            .setContentText("Auto-wiping $category to block background snooping")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, "Wipe Now", wipeNowIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.clipboard_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.clipboard_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
