package com.leborss.app.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.leborss.app.R

/** Programme un rappel « ça va commencer » via AlarmManager + notification. */
object Reminders {
    const val CHANNEL_ID = "epg_reminders"

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Rappels guide TV", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Alerte avant le début d'un programme" }
            )
        }
    }

    /** Programme un rappel 2 min avant le début (ou tout de suite si c'est imminent). */
    fun schedule(ctx: Context, startAt: Long, channelName: String, programme: String, streamUrl: String): Boolean {
        ensureChannel(ctx)
        val fireAt = (startAt - 120_000L).coerceAtLeast(System.currentTimeMillis() + 2_000L)
        val id = (channelName + programme + startAt).hashCode()
        val intent = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("title", programme)
            putExtra("channel", channelName)
            putExtra("url", streamUrl)
            putExtra("id", id)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pi = PendingIntent.getBroadcast(ctx, id, intent, flags)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fireAt, pi); true }
            .getOrDefault(false)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.ensureChannel(context)
        val title = intent.getStringExtra("title") ?: "Programme"
        val channel = intent.getStringExtra("channel") ?: ""
        val id = intent.getIntExtra("id", 1)
        val notif = NotificationCompat.Builder(context, Reminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fg_bleu)
            .setContentTitle("Ça commence : $title")
            .setContentText(if (channel.isNotBlank()) "Sur $channel" else "Guide TV")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, notif)
        }
    }
}
