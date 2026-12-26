package com.example.data

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class WatchNightReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(WatchNightReminderScheduler.EXTRA_TITLE) ?: "Film Gecesi"
        val code = intent.getStringExtra(WatchNightReminderScheduler.EXTRA_CODE).orEmpty()
        val eventId = intent.getStringExtra(WatchNightReminderScheduler.EXTRA_EVENT_ID) ?: title

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        WatchNightReminderScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (code.isNotBlank()) {
                action = Intent.ACTION_VIEW
                data = Uri.parse("watchnest://room/$code")
            }
        }
        val pi = PendingIntent.getActivity(
            context,
            eventId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (code.isNotBlank()) {
            "Planlanan izleme odası başlamak üzere! Kod: $code"
        } else {
            "Planlanan film gecen başlamak üzere!"
        }

        val notif = NotificationCompat.Builder(context, WatchNightReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("WatchNest: $title")
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(eventId.hashCode(), notif)
        }
    }
}
