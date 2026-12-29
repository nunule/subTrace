package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.data.model.Subscription
import com.example.util.LocalizationManager
import com.example.util.NotificationHelper
import java.util.concurrent.TimeUnit

class SubscriptionReminderReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_SUB_ID = "extra_sub_id"
        const val EXTRA_SUB_NAME = "extra_sub_name"
        const val EXTRA_SUB_AMOUNT = "extra_sub_amount"
        const val EXTRA_SUB_CURRENCY = "extra_sub_currency"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"
        const val EXTRA_NEXT_BILLING_DATE = "extra_next_billing_date"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val lang = LocalizationManager.getSavedLanguage(context)
        val res = LocalizationManager.createLocalizedResources(context, lang)
        val subId = intent.getLongExtra(EXTRA_SUB_ID, 0L)
        val name = intent.getStringExtra(EXTRA_SUB_NAME) ?: res.getString(R.string.notif_default_name)
        val amount = intent.getDoubleExtra(EXTRA_SUB_AMOUNT, 0.0)
        val currency = intent.getStringExtra(EXTRA_SUB_CURRENCY) ?: "CNY"
        val fallbackDaysBefore = intent.getIntExtra(EXTRA_DAYS_BEFORE, 3)
        val nextBillingDate = intent.getLongExtra(EXTRA_NEXT_BILLING_DATE, -1L)

        val actualDaysLeft = if (nextBillingDate > 0L) {
            val nowUtc = Subscription.localMillisToUtcMidnight(System.currentTimeMillis())
            val targetUtc = Subscription.localMillisToUtcMidnight(nextBillingDate)
            TimeUnit.MILLISECONDS.toDays(targetUtc - nowUtc).toInt()
        } else {
            fallbackDaysBefore
        }

        val (title, content) = NotificationHelper.buildReminderContent(
            res = res,
            name = name,
            amount = amount,
            currency = currency,
            daysLeft = actualDaysLeft
        )

        NotificationHelper.showNotification(
            context = context,
            notificationId = NotificationHelper.notificationIdFor(subId, 1000),
            title = title,
            content = content
        )
    }
}
