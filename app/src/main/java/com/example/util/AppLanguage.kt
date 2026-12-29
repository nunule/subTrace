package com.example.util

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.os.LocaleListCompat
import com.example.R
import com.example.data.model.BillingCycle
import com.example.data.model.PresetFeed
import com.example.data.model.PresetFeedCatalog
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.SortOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ZH("zh"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

val LocalAppResources = staticCompositionLocalOf<LocalizedResources> {
    error("LocalAppResources not provided")
}

class LocalizedResources(
    val context: Context,
    val language: AppLanguage,
    val locale: Locale
) {
    fun getString(@StringRes resId: Int): String = context.getString(resId)

    fun getString(@StringRes resId: Int, vararg args: Any): String = context.getString(resId, *args)

    fun isChinese(): Boolean = locale.language.equals("zh", ignoreCase = true)

    fun categoryLabel(categoryKey: String): String = when (categoryKey) {
        "全部" -> getString(R.string.cat_all)
        "AI效率工具" -> getString(R.string.cat_ai)
        "影视流媒体" -> getString(R.string.cat_streaming)
        "音乐音频" -> getString(R.string.cat_music)
        "云存储" -> getString(R.string.cat_cloud)
        "游戏娱乐" -> getString(R.string.cat_gaming)
        "健身运动" -> getString(R.string.cat_fitness)
        "生活日常" -> getString(R.string.cat_utilities)
        "安全隐私" -> getString(R.string.cat_security)
        "其他" -> getString(R.string.cat_other)
        else -> categoryKey
    }

    fun cycleLabel(cycle: BillingCycle): String = when (cycle) {
        BillingCycle.WEEKLY -> getString(R.string.cycle_weekly)
        BillingCycle.MONTHLY -> getString(R.string.cycle_monthly)
        BillingCycle.QUARTERLY -> getString(R.string.cycle_quarterly)
        BillingCycle.YEARLY -> getString(R.string.cycle_yearly)
    }

    fun sortOptionLabel(option: SortOption): String = when (option) {
        SortOption.NEXT_DATE -> getString(R.string.sort_next_date)
        SortOption.ANNUAL_COST -> getString(R.string.sort_annual_cost)
        SortOption.NAME -> getString(R.string.sort_name)
    }

    fun themeModeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> getString(R.string.theme_system)
        ThemeMode.LIGHT -> getString(R.string.theme_light)
        ThemeMode.DARK -> getString(R.string.theme_dark)
    }

    fun colorName(colorHex: String): String = when (colorHex.uppercase(Locale.US)) {
        "#6366F1" -> getString(R.string.color_indigo)
        "#10B981" -> getString(R.string.color_emerald)
        "#3B82F6" -> getString(R.string.color_blue)
        "#EF4444" -> getString(R.string.color_red)
        "#F59E0B" -> getString(R.string.color_amber)
        "#8B5CF6" -> getString(R.string.color_purple)
        "#EC4899" -> getString(R.string.color_pink)
        "#14B8A6" -> getString(R.string.color_teal)
        "#64748B" -> getString(R.string.color_slate)
        else -> getString(R.string.color_custom)
    }

    fun currencyDisplayName(code: String): String = when (code.uppercase(Locale.US)) {
        "CNY" -> getString(R.string.currency_cny)
        "USD" -> getString(R.string.currency_usd)
        "EUR" -> getString(R.string.currency_eur)
        "JPY" -> getString(R.string.currency_jpy)
        "GBP" -> getString(R.string.currency_gbp)
        "HKD" -> getString(R.string.currency_hkd)
        "SGD" -> getString(R.string.currency_sgd)
        "CAD" -> getString(R.string.currency_cad)
        "AUD" -> getString(R.string.currency_aud)
        else -> code
    }

    fun presetDisplayName(presetKeyName: String): String = when (presetKeyName) {
        "健身房年卡" -> getString(R.string.preset_gym)
        "宽带光纤年费" -> getString(R.string.preset_broadband)
        "手机话费套餐" -> getString(R.string.preset_mobile)
        "Bilibili 大会员" -> getString(R.string.preset_bilibili)
        "京东 PLUS 会员" -> getString(R.string.preset_jd_plus)
        "淘宝 88VIP" -> getString(R.string.preset_88vip)
        "微信读书无限卡" -> getString(R.string.preset_weread)
        "得到会员" -> getString(R.string.preset_dedao)
        else -> presetKeyName
    }

    fun feedTitle(feed: PresetFeed): String = when (feed.id) {
        PresetFeedCatalog.FEED_AI -> getString(R.string.feed_ai_title)
        PresetFeedCatalog.FEED_STREAMING -> getString(R.string.feed_streaming_title)
        PresetFeedCatalog.FEED_CLOUD -> getString(R.string.feed_cloud_title)
        PresetFeedCatalog.FEED_GAMING -> getString(R.string.feed_gaming_title)
        PresetFeedCatalog.FEED_DAILY -> getString(R.string.feed_daily_title)
        PresetFeedCatalog.FEED_READING -> getString(R.string.feed_reading_title)
        PresetFeedCatalog.FEED_CUSTOM_LOCAL -> getString(R.string.feed_custom_title)
        else -> feed.customTitle ?: feed.id
    }

    fun feedDescription(feed: PresetFeed): String = when (feed.id) {
        PresetFeedCatalog.FEED_AI -> getString(R.string.feed_ai_desc)
        PresetFeedCatalog.FEED_STREAMING -> getString(R.string.feed_streaming_desc)
        PresetFeedCatalog.FEED_CLOUD -> getString(R.string.feed_cloud_desc)
        PresetFeedCatalog.FEED_GAMING -> getString(R.string.feed_gaming_desc)
        PresetFeedCatalog.FEED_DAILY -> getString(R.string.feed_daily_desc)
        PresetFeedCatalog.FEED_READING -> getString(R.string.feed_reading_desc)
        PresetFeedCatalog.FEED_CUSTOM_LOCAL -> getString(R.string.feed_custom_desc)
        else -> feed.customDescription ?: feed.feedUrl.orEmpty()
    }

    fun iconLabel(iconKey: String): String = when (iconKey.lowercase(Locale.US)) {
        "play" -> getString(R.string.icon_play)
        "music" -> getString(R.string.icon_music)
        "ai" -> getString(R.string.icon_ai)
        "cloud" -> getString(R.string.icon_cloud)
        "code" -> getString(R.string.icon_code)
        "game" -> getString(R.string.icon_game)
        "fitness" -> getString(R.string.icon_fitness)
        "book" -> getString(R.string.icon_book)
        "shield" -> getString(R.string.icon_shield)
        "globe" -> getString(R.string.icon_globe)
        "coffee" -> getString(R.string.icon_coffee)
        else -> getString(R.string.icon_card)
    }

    fun languageLabel(target: AppLanguage): String = when (target) {
        AppLanguage.SYSTEM -> getString(R.string.lang_system)
        AppLanguage.ZH -> getString(R.string.lang_zh)
        AppLanguage.EN -> getString(R.string.lang_en)
    }

    fun reminderDaysLabel(days: Int): String = when (days) {
        0 -> getString(R.string.reminder_same_day)
        1 -> getString(R.string.reminder_1d)
        3 -> getString(R.string.reminder_3d)
        7 -> getString(R.string.reminder_7d)
        else -> getString(R.string.reminder_3d)
    }

    fun formatDate(millis: Long): String {
        val pattern = getString(R.string.date_format_full)
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val pattern = getString(R.string.date_format_short)
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }

    fun formatDateWithWeekday(millis: Long): String {
        val pattern = getString(R.string.date_format_with_weekday)
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }
}

object LocalizationManager {
    private const val PREFS_NAME = "subtrack_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    fun resolveLocale(language: AppLanguage, systemLocale: Locale = Locale.getDefault()): Locale {
        return when (language) {
            AppLanguage.ZH -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.EN -> Locale.ENGLISH
            AppLanguage.SYSTEM -> {
                if (systemLocale.language.equals("zh", ignoreCase = true)) {
                    Locale.SIMPLIFIED_CHINESE
                } else {
                    Locale.ENGLISH
                }
            }
        }
    }

    fun getSavedLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromCode(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.code))
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APP_LANGUAGE, language.code).apply()
    }

    fun applyApplicationLocale(language: AppLanguage) {
        val locales = when (language) {
            AppLanguage.ZH -> LocaleListCompat.forLanguageTags("zh-CN")
            AppLanguage.EN -> LocaleListCompat.forLanguageTags("en")
            AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
        }
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    fun syncLanguageWithSystem(context: Context): AppLanguage {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val saved = getSavedLanguage(context)
        return if (!appLocales.isEmpty) {
            val tag = appLocales[0]?.language.orEmpty()
            val resolved = when {
                tag.equals("zh", ignoreCase = true) -> AppLanguage.ZH
                tag.equals("en", ignoreCase = true) -> AppLanguage.EN
                else -> saved
            }
            if (resolved != saved) {
                saveLanguage(context, resolved)
            }
            resolved
        } else {
            if (saved != AppLanguage.SYSTEM) {
                applyApplicationLocale(saved)
            }
            saved
        }
    }

    fun createLocalizedResources(baseContext: Context, language: AppLanguage): LocalizedResources {
        val locale = resolveLocale(language, baseContext.resources.configuration.locales[0])
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
        val localizedContext = baseContext.createConfigurationContext(config)
        return LocalizedResources(localizedContext, language, locale)
    }
}

@Composable
@ReadOnlyComposable
fun appStrings(): LocalizedResources = LocalAppResources.current
