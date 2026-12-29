package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class SubscriptionDateTest {

    private fun referenceCalendarLocalMillisToUtcMidnight(localMillis: Long, timeZone: TimeZone): Long {
        val localCal = Calendar.getInstance(timeZone).apply { timeInMillis = localMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
        }
        return utcCal.timeInMillis
    }

    private fun referenceCalendarDaysUntilBilling(
        currentMillis: Long,
        nextBillingDate: Long,
        timeZone: TimeZone
    ): Int {
        val nowUtc = referenceCalendarLocalMillisToUtcMidnight(currentMillis, timeZone)
        val targetUtc = referenceCalendarLocalMillisToUtcMidnight(nextBillingDate, timeZone)
        return TimeUnit.MILLISECONDS.toDays(targetUtc - nowUtc).toInt()
    }

    private fun localTimestamp(
        timeZone: TimeZone,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int = 0,
        second: Int = 0
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month, day, hour, minute, second)
        }.timeInMillis
    }

    @Test
    fun `localMillisToUtcMidnight matches calendar reference across timezones and negative timestamps`() {
        val timeZones = listOf(
            "UTC",
            "Asia/Shanghai",
            "America/Los_Angeles",
            "America/New_York",
            "Pacific/Honolulu",
            "Asia/Kolkata",
            "Asia/Kathmandu"
        )
        val originalTz = TimeZone.getDefault()
        try {
            for (tzId in timeZones) {
                val tz = TimeZone.getTimeZone(tzId)
                TimeZone.setDefault(tz)

                val samples = listOf(
                    // Pre-1970 negative timestamps
                    localTimestamp(tz, 1969, Calendar.DECEMBER, 31, 0, 0, 0),
                    localTimestamp(tz, 1969, Calendar.DECEMBER, 31, 23, 59, 59),
                    localTimestamp(tz, 1965, Calendar.MARCH, 15, 12, 30, 0),
                    // Epoch boundary
                    localTimestamp(tz, 1970, Calendar.JANUARY, 1, 0, 0, 0),
                    localTimestamp(tz, 1970, Calendar.JANUARY, 1, 23, 59, 59),
                    // Modern dates (winter and summer)
                    localTimestamp(tz, 2026, Calendar.JANUARY, 15, 0, 1, 0),
                    localTimestamp(tz, 2026, Calendar.JULY, 4, 23, 58, 0),
                    localTimestamp(tz, 2026, Calendar.OCTOBER, 20, 15, 45, 0)
                )

                for (ts in samples) {
                    val expected = referenceCalendarLocalMillisToUtcMidnight(ts, tz)
                    assertEquals(
                        "Mismatch in $tzId for ts=$ts (default tz)",
                        expected,
                        Subscription.localMillisToUtcMidnight(ts)
                    )
                    assertEquals(
                        "Mismatch in $tzId for ts=$ts (explicit tz)",
                        expected,
                        Subscription.localMillisToUtcMidnight(ts, tz)
                    )
                }
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `daysUntilBilling handles DST spring-forward transition accurately`() {
        val originalTz = TimeZone.getDefault()
        try {
            val tz = TimeZone.getTimeZone("America/New_York")
            TimeZone.setDefault(tz)

            // 2026-03-08 is DST spring-forward in America/New_York (02:00 -> 03:00)
            val beforeDst = localTimestamp(tz, 2026, Calendar.MARCH, 7, 23, 30)
            val onDstBeforeJump = localTimestamp(tz, 2026, Calendar.MARCH, 8, 1, 30)
            val onDstAfterJump = localTimestamp(tz, 2026, Calendar.MARCH, 8, 3, 30)
            val afterDst = localTimestamp(tz, 2026, Calendar.MARCH, 9, 0, 30)

            val subOnDst = Subscription(
                name = "SpringSub",
                category = "其他",
                iconKey = "card",
                amount = 10.0,
                currency = "USD",
                nextBillingDate = onDstAfterJump
            )
            assertEquals(1, subOnDst.daysUntilBilling(beforeDst))
            assertEquals(0, subOnDst.daysUntilBilling(onDstBeforeJump))
            assertEquals(0, subOnDst.daysUntilBilling(onDstAfterJump))
            assertEquals(-1, subOnDst.daysUntilBilling(afterDst))

            val subAfterDst = subOnDst.copy(nextBillingDate = afterDst)
            assertEquals(2, subAfterDst.daysUntilBilling(beforeDst))
            assertEquals(
                referenceCalendarDaysUntilBilling(beforeDst, afterDst, tz),
                subAfterDst.daysUntilBilling(beforeDst)
            )
            assertEquals(1, subAfterDst.daysUntilBilling(onDstBeforeJump))
            assertEquals(1, subAfterDst.daysUntilBilling(onDstAfterJump))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `daysUntilBilling handles DST fall-back transition accurately`() {
        val originalTz = TimeZone.getDefault()
        try {
            val tz = TimeZone.getTimeZone("America/New_York")
            TimeZone.setDefault(tz)

            // 2026-11-01 is DST fall-back in America/New_York (02:00 -> 01:00, 25-hour day)
            val dayBefore = localTimestamp(tz, 2026, Calendar.OCTOBER, 31, 23, 30)
            val fallBackEarly = localTimestamp(tz, 2026, Calendar.NOVEMBER, 1, 0, 30)
            val fallBackLate = localTimestamp(tz, 2026, Calendar.NOVEMBER, 1, 23, 30)
            val dayAfter = localTimestamp(tz, 2026, Calendar.NOVEMBER, 2, 0, 30)

            val subOnFallBack = Subscription(
                name = "FallSub",
                category = "其他",
                iconKey = "card",
                amount = 10.0,
                currency = "USD",
                nextBillingDate = fallBackLate
            )
            assertEquals(1, subOnFallBack.daysUntilBilling(dayBefore))
            assertEquals(0, subOnFallBack.daysUntilBilling(fallBackEarly))
            assertEquals(-1, subOnFallBack.daysUntilBilling(dayAfter))

            val subAfterFallBack = subOnFallBack.copy(nextBillingDate = dayAfter)
            assertEquals(2, subAfterFallBack.daysUntilBilling(dayBefore))
            assertEquals(
                referenceCalendarDaysUntilBilling(dayBefore, dayAfter, tz),
                subAfterFallBack.daysUntilBilling(dayBefore)
            )
            assertEquals(1, subAfterFallBack.daysUntilBilling(fallBackEarly))
            assertEquals(1, subAfterFallBack.daysUntilBilling(fallBackLate))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `hoisted daysUntilBilling overload matches default daysUntilBilling`() {
        val tz = TimeZone.getTimeZone("America/Los_Angeles")
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(tz)
            val nowMillis = localTimestamp(tz, 2026, Calendar.DECEMBER, 28, 22, 15)
            val currentUtcDay = Subscription.localMillisToUtcDayNumber(nowMillis, tz)

            for (offsetDays in -10..15) {
                val targetCal = Calendar.getInstance(tz).apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, offsetDays)
                    set(Calendar.HOUR_OF_DAY, 6)
                }
                val sub = Subscription(
                    name = "Sub$offsetDays",
                    category = "其他",
                    iconKey = "card",
                    amount = 12.0,
                    currency = "USD",
                    nextBillingDate = targetCal.timeInMillis
                )
                assertEquals(offsetDays, sub.daysUntilBilling(nowMillis))
                assertEquals(offsetDays, sub.daysUntilBilling(currentUtcDay, tz))
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }
}
