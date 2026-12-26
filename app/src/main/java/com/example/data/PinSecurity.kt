package com.example.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurity {
    private const val SALT_PREFIX = "wn_pin_v1:"

    fun normalizePin(raw: String): String =
        raw.filter { it.isDigit() }.take(6)

    fun isValidPin(raw: String): Boolean {
        val pin = normalizePin(raw)
        return pin.length in 4..6
    }

    fun hashPin(pin: String, salt: String = generateSalt()): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$SALT_PREFIX$salt:${normalizePin(pin)}".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "$salt$$hex"
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        val parts = storedHash.split("$", limit = 2)
        if (parts.size != 2) return false
        val salt = parts[0]
        val computed = hashPin(rawPin, salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object WatchNightReminderScheduler {
    const val CHANNEL_ID = "watchnest_movie_night"
    const val EXTRA_EVENT_ID = "event_id"
    const val EXTRA_TITLE = "event_title"
    const val EXTRA_CODE = "event_code"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Film Gecesi Hatırlatıcıları",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Planlanan WatchNest izleme odaları başlamadan önce bildirim gönderir."
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Schedules an inexact reminder (Creator Program safe; no SCHEDULE_EXACT_ALARM).
     */
    fun scheduleReminder(context: Context, event: ScheduledEvent): Boolean {
        ensureChannel(context)
        val triggerMs = (event.scheduledAtMs - 5 * 60_000L)
            .coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(context, WatchNightReminderReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, event.id)
            putExtra(EXTRA_TITLE, event.title)
            putExtra(EXTRA_CODE, event.inviteCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            event.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return runCatching {
            am.set(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            true
        }.getOrDefault(false)
    }
}
