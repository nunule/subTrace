package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BillingCycle(val label: String, val annualMultiplier: Double, val monthsSpan: Int) {
    WEEKLY("每周", 52.0, 0),
    MONTHLY("每月", 12.0, 1),
    QUARTERLY("每季", 4.0, 3),
    YEARLY("每年", 1.0, 12);

    companion object {
        private val cycleByName: Map<String, BillingCycle> =
            entries.associateBy { it.name.uppercase(Locale.ROOT) }

        fun fromString(value: String): BillingCycle {
            return cycleByName[value.uppercase(Locale.ROOT)] ?: MONTHLY
        }
    }
}

@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: String, // 影视流媒体, 音乐音频, AI效率工具, 云存储, 健身运动, 游戏娱乐, 生活日常, 安全隐私, 其他
    val iconKey: String, // play, music, ai, cloud, code, fitness, game, shield, globe, book, coffee, card
    val amount: Double,
    val currency: String, // CNY, USD, EUR, JPY, GBP, HKD, SGD, CAD, AUD
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val nextBillingDate: Long, // Epoch timestamp in ms (local time)
    val reminderDaysBefore: Int = 3, // 提前几天提醒 (0 = 当天, 1 = 提前1天, 3 = 提前3天, 7 = 提前7天)
    val enableReminder: Boolean = true,
    val colorHex: String = "#6366F1",
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val iconUrl: String? = null
) {
    val cycle: BillingCycle
        get() = BillingCycle.fromString(billingCycle)

    /**
     * 计算该订阅在原币种下的年度支出
     */
    fun calculateAnnualCost(): Double {
        if (!amount.isFinite() || amount < 0) return 0.0
        return amount * cycle.annualMultiplier
    }

    /**
     * 计算该订阅在原币种下的月均支出
     */
    fun calculateMonthlyCost(): Double {
        return calculateAnnualCost() / 12.0
    }

    /**
     * 距离下次扣费的自然日天数（基于 UTC 午夜归一化，避免夏令时 DST 少算 1 天的 bug）
     */
    fun daysUntilBilling(currentMillis: Long = System.currentTimeMillis()): Int {
        val timeZone = TimeZone.getDefault()
        val nowDay = localMillisToUtcDayNumber(currentMillis, timeZone)
        return daysUntilBilling(currentUtcDay = nowDay, timeZone = timeZone)
    }

    /**
     * 批量计算时可复用当前日期序号与时区，避免重复获取 TimeZone 与系统时间
     */
    fun daysUntilBilling(
        currentUtcDay: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val targetDay = localMillisToUtcDayNumber(nextBillingDate, timeZone)
        return (targetDay - currentUtcDay).toInt()
    }

    /**
     * 格式化下次账单日，例如 "2026年10月20日"
     */
    fun formattedBillingDate(): String {
        val sdf = SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA)
        return sdf.format(Date(nextBillingDate))
    }

    /**
     * 短日期格式，例如 "10月20日" 或 "Oct 20"
     */
    fun shortBillingDate(locale: Locale = Locale.CHINA): String {
        val pattern = if (locale.language.equals("zh", ignoreCase = true)) "MM月dd日" else "MMM dd"
        val sdf = SimpleDateFormat(pattern, locale)
        return sdf.format(Date(nextBillingDate))
    }

    /**
     * 计算续订后的下一个周期扣费日期
     */
    fun calculateNextCycleDate(): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nextBillingDate
        }
        when (cycle) {
            BillingCycle.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
            BillingCycle.MONTHLY -> cal.add(Calendar.MONTH, 1)
            BillingCycle.QUARTERLY -> cal.add(Calendar.MONTH, 3)
            BillingCycle.YEARLY -> cal.add(Calendar.YEAR, 1)
        }
        return cal.timeInMillis
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L

        /**
         * 将本地时间戳转换为本地日历对应的 UTC 纪元天数，零 Calendar 分配且自动处理 DST 偏移。
         */
        internal fun localMillisToUtcDayNumber(
            localMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            return Math.floorDiv(localMillis + timeZone.getOffset(localMillis), MILLIS_PER_DAY)
        }

        /**
         * 将本地时间戳对应的年月日转换为 UTC 午夜时间戳（用于 Material3 DatePicker 与无夏令时干扰的天数计算）
         */
        fun localMillisToUtcMidnight(localMillis: Long): Long {
            return localMillisToUtcMidnight(localMillis, TimeZone.getDefault())
        }

        fun localMillisToUtcMidnight(localMillis: Long, timeZone: TimeZone): Long {
            return localMillisToUtcDayNumber(localMillis, timeZone) * MILLIS_PER_DAY
        }

        /**
         * 将 Material3 DatePicker 返回的 UTC 午夜时间戳转换为本地当天午夜时间戳
         */
        fun utcMidnightToLocalMillis(utcMillis: Long): Long {
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
            }
            val localCal = Calendar.getInstance().apply {
                clear()
                set(
                    utcCal.get(Calendar.YEAR),
                    utcCal.get(Calendar.MONTH),
                    utcCal.get(Calendar.DAY_OF_MONTH),
                    0, 0, 0
                )
            }
            return localCal.timeInMillis
        }
    }
}
