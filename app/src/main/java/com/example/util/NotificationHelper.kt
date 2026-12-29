package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.CurrencyManager
import com.example.data.model.Subscription
import com.example.receiver.SubscriptionReminderReceiver
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_ID = "subscription_renewal_channel"

    fun createNotificationChannel(context: Context, language: AppLanguage? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lang = language ?: LocalizationManager.getSavedLanguage(context)
            val res = LocalizationManager.createLocalizedResources(context, lang)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(
                CHANNEL_ID,
                res.getString(R.string.notif_channel_name),
                importance
            ).apply {
                description = res.getString(R.string.notif_channel_desc)
                enableVibration(true)
                enableLights(true)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun buildReminderContent(
        context: Context,
        name: String,
        amount: Double,
        currency: String,
        daysLeft: Int,
        language: AppLanguage? = null
    ): Pair<String, String> {
        val lang = language ?: LocalizationManager.getSavedLanguage(context)
        val res = LocalizationManager.createLocalizedResources(context, lang)
        return buildReminderContent(res, name, amount, currency, daysLeft)
    }

    fun buildReminderContent(
        res: LocalizedResources,
        name: String,
        amount: Double,
        currency: String,
        daysLeft: Int
    ): Pair<String, String> {
        val formattedAmount = CurrencyManager.formatAmount(amount, currency)
        val title = when {
            daysLeft < 0 -> res.getString(R.string.notif_title_overdue, name)
            daysLeft == 0 -> res.getString(R.string.notif_title_today, name)
            else -> res.getString(R.string.notif_title_upcoming, name)
        }
        val content = when {
            daysLeft < 0 -> res.getString(R.string.notif_body_overdue, name, -daysLeft, formattedAmount)
            daysLeft == 0 -> res.getString(R.string.notif_body_today, name, formattedAmount)
            daysLeft == 1 -> res.getString(R.string.notif_body_tomorrow, name, formattedAmount)
            else -> res.getString(R.string.notif_body_days, name, daysLeft, formattedAmount)
        }
        return title to content
    }

    fun notificationIdFor(subId: Long, baseOffset: Int = 1000): Int {
        return baseOffset + ((subId and 0x7FFFFFFFL) % 10000L).toInt()
    }

    private fun requestCodeFor(subId: Long): Int {
        return (subId and 0x7FFFFFFFL).toInt()
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        content: String
    ): Boolean {
        if (!hasNotificationPermission(context)) {
            return false
        }

        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * 计算下次应该触发提醒的时间戳；若已过扣费日则返回 null。
     */
    fun calculateReminderTriggerTime(
        nextBillingDate: Long,
        reminderDaysBefore: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val billingEndOfDay = Calendar.getInstance().apply {
            timeInMillis = nextBillingDate
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        if (billingEndOfDay < nowMillis) {
            return null
        }

        val reminderCalendar = Calendar.getInstance().apply {
            timeInMillis = nextBillingDate
            add(Calendar.DAY_OF_YEAR, -reminderDaysBefore)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var triggerTime = reminderCalendar.timeInMillis
        if (triggerTime <= nowMillis) {
            val nextMorning = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }.timeInMillis

            triggerTime = if (nextMorning <= billingEndOfDay) {
                nextMorning
            } else {
                return null
            }
        }
        return triggerTime
    }

    fun scheduleReminder(context: Context, subscription: Subscription) {
        if (!subscription.enableReminder || !subscription.isActive || subscription.id <= 0L) {
            cancelReminder(context, subscription.id)
            return
        }

        val triggerTime = calculateReminderTriggerTime(
            nextBillingDate = subscription.nextBillingDate,
            reminderDaysBefore = subscription.reminderDaysBefore
        ) ?: run {
            cancelReminder(context, subscription.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, SubscriptionReminderReceiver::class.java).apply {
            putExtra(SubscriptionReminderReceiver.EXTRA_SUB_ID, subscription.id)
            putExtra(SubscriptionReminderReceiver.EXTRA_SUB_NAME, subscription.name)
            putExtra(SubscriptionReminderReceiver.EXTRA_SUB_AMOUNT, subscription.amount)
            putExtra(SubscriptionReminderReceiver.EXTRA_SUB_CURRENCY, subscription.currency)
            putExtra(SubscriptionReminderReceiver.EXTRA_DAYS_BEFORE, subscription.reminderDaysBefore)
            putExtra(SubscriptionReminderReceiver.EXTRA_NEXT_BILLING_DATE, subscription.nextBillingDate)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(subscription.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context, subId: Long) {
        if (subId <= 0L) return
        val intent = Intent(context, SubscriptionReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(subId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
