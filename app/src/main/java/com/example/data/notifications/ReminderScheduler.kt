package com.example.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import java.util.concurrent.TimeUnit

object ReminderChannels {
    const val CHANNEL_REMINDERS = "tasheel_reminders"
    const val CHANNEL_FOCUS = "tasheel_focus"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notif_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_reminders_desc)
            }
            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                context.getString(R.string.notif_channel_focus_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_focus_desc)
            }
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(focusChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
}

class TasheelReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank {
            applicationContext.getString(R.string.app_name)
        }
        val message = inputData.getString(KEY_MESSAGE).orEmpty()
        val channelId = inputData.getString(KEY_CHANNEL) ?: ReminderChannels.CHANNEL_REMINDERS
        val notificationId = inputData.getInt(KEY_NOTIF_ID, title.hashCode())

        ReminderChannels.ensureChannels(applicationContext)
        if (!ReminderChannels.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_notification_tasheel)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(
                if (channelId == ReminderChannels.CHANNEL_REMINDERS) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setAutoCancel(true)
            .build()

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (canNotify) {
            try {
                NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
            } catch (_: SecurityException) {
                // Permission revoked concurrently; ignore cleanly.
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_MESSAGE = "message"
        const val KEY_CHANNEL = "channel"
        const val KEY_NOTIF_ID = "notif_id"
    }
}

class ReminderScheduler(private val context: Context) {
    private val workManager by lazy { WorkManager.getInstance(context.applicationContext) }

    fun scheduleReminder(
        uniqueKey: String,
        title: String,
        message: String,
        triggerAtMs: Long,
        channelId: String = ReminderChannels.CHANNEL_REMINDERS,
    ): Boolean {
        ReminderChannels.ensureChannels(context)
        val delayMs = triggerAtMs - System.currentTimeMillis()
        if (delayMs <= 1000L) return false

        val data = Data.Builder()
            .putString(TasheelReminderWorker.KEY_TITLE, title.take(120))
            .putString(TasheelReminderWorker.KEY_MESSAGE, message.take(240))
            .putString(TasheelReminderWorker.KEY_CHANNEL, channelId)
            .putInt(TasheelReminderWorker.KEY_NOTIF_ID, uniqueKey.hashCode())
            .build()

        val request = OneTimeWorkRequestBuilder<TasheelReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("tasheel_reminder")
            .build()

        // REPLACE prevents duplicate scheduled notifications for the same item
        workManager.enqueueUniqueWork(
            "reminder_$uniqueKey",
            ExistingWorkPolicy.REPLACE,
            request,
        )
        return true
    }

    fun cancelReminder(uniqueKey: String) {
        workManager.cancelUniqueWork("reminder_$uniqueKey")
    }

    fun cancelAll() {
        workManager.cancelAllWorkByTag("tasheel_reminder")
    }
}
