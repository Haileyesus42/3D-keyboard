package et.fidel.keyboard

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Local-only reminders. They use AlarmManager + NotificationManager instead of
 * expo-notifications because that package pulls Firebase Messaging, install
 * referrer and shortcut-badge permissions into the merged manifest. Keeping
 * this small implementation preserves the "no other permissions / no tracking"
 * rule. Alarms are re-armed when the app starts (see syncAllReminders in JS).
 */
object ReminderScheduler {
    const val CHANNEL_ID = "fidel-reminders"
    const val ACTION_REMIND = "et.fidel.keyboard.ACTION_REMIND"
    const val EXTRA_EVENT_ID = "eventId"
    const val EXTRA_TITLE = "title"
    const val EXTRA_BODY = "body"

    fun schedule(
        context: Context,
        eventId: String,
        title: String,
        body: String,
        triggerAtMillis: Long,
    ) {
        ensureChannel(context)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(EXTRA_EVENT_ID, eventId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(eventId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }

    fun cancel(context: Context, eventId: String) {
        val intent = Intent(context, ReminderReceiver::class.java).apply { action = ACTION_REMIND }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(eventId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pendingIntent)
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showNotification(context: Context, eventId: String, title: String, body: String) {
        ensureChannel(context)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                requestCode(eventId),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fidel)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .apply { if (contentIntent != null) setContentIntent(contentIntent) }
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(requestCode(eventId), notification)
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Fidel reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Birthdays, tazkar memorials and other personal events"
            },
        )
    }

    fun requestCode(eventId: String): Int = eventId.hashCode()
}
