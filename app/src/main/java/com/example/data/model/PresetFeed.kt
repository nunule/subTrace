package com.example.data.model

data class PresetFeed(
    val id: String,
    val iconKey: String,
    val accentColorHex: String,
    val items: List<PresetService>,
    val isBuiltIn: Boolean = true,
    val customTitle: String? = null,
    val customDescription: String? = null,
    val feedUrl: String? = null,
    val updatedAtMillis: Long = 0L,
    val iconUrl: String? = null
)

object PresetFeedCatalog {
    const val FEED_AI = "ai_productivity"
    const val FEED_STREAMING = "streaming_music"
    const val FEED_CLOUD = "cloud_dev"
    const val FEED_GAMING = "gaming"
    const val FEED_DAILY = "daily_fitness"
    const val FEED_READING = "reading_learning"
    const val FEED_CUSTOM_LOCAL = "custom_local"

    val defaultSubscribedIds: Set<String> = setOf(
        FEED_AI,
        FEED_STREAMING,
        FEED_CLOUD
    )

    val builtInFeeds: List<PresetFeed> = listOf(
        PresetFeed(
            id = FEED_AI,
            iconKey = "ai",
            accentColorHex = "#10A37F",
            items = listOf(
                PresetService("ChatGPT Plus", "AI效率工具", "ai", 20.0, "USD", BillingCycle.MONTHLY, "#10A37F"),
                PresetService("Claude Pro", "AI效率工具", "ai", 20.0, "USD", BillingCycle.MONTHLY, "#D97757"),
                PresetService("GitHub Copilot", "AI效率工具", "code", 10.0, "USD", BillingCycle.MONTHLY, "#64748B"),
                PresetService("Notion Plus", "AI效率工具", "book", 10.0, "USD", BillingCycle.MONTHLY, "#475569"),
                PresetService("Cursor Pro", "AI效率工具", "code", 20.0, "USD", BillingCycle.MONTHLY, "#6366F1"),
                PresetService("Midjourney", "AI效率工具", "ai", 10.0, "USD", BillingCycle.MONTHLY, "#8B5CF6")
            )
        ),
        PresetFeed(
            id = FEED_STREAMING,
            iconKey = "play",
            accentColorHex = "#E50914",
            items = listOf(
                PresetService("Netflix", "影视流媒体", "play", 15.49, "USD", BillingCycle.MONTHLY, "#E50914"),
                PresetService("Spotify", "音乐音频", "music", 10.99, "USD", BillingCycle.MONTHLY, "#1DB954"),
                PresetService("YouTube Premium", "影视流媒体", "play", 13.99, "USD", BillingCycle.MONTHLY, "#EF4444"),
                PresetService("Disney+", "影视流媒体", "play", 7.99, "USD", BillingCycle.MONTHLY, "#3B82F6"),
                PresetService("Apple Music", "音乐音频", "music", 11.0, "CNY", BillingCycle.MONTHLY, "#FA2D48"),
                PresetService("Bilibili 大会员", "影视流媒体", "play", 168.0, "CNY", BillingCycle.YEARLY, "#FB7299")
            )
        ),
        PresetFeed(
            id = FEED_CLOUD,
            iconKey = "cloud",
            accentColorHex = "#007AFF",
            items = listOf(
                PresetService("iCloud+ (200GB)", "云存储", "cloud", 21.0, "CNY", BillingCycle.MONTHLY, "#007AFF"),
                PresetService("Google One (2TB)", "云存储", "cloud", 9.99, "USD", BillingCycle.MONTHLY, "#4285F4"),
                PresetService("1Password", "安全隐私", "shield", 35.88, "USD", BillingCycle.YEARLY, "#0A85EA"),
                PresetService("Adobe Creative Cloud", "云存储", "code", 59.99, "USD", BillingCycle.MONTHLY, "#DC2626"),
                PresetService("JetBrains All Products", "AI效率工具", "code", 289.0, "USD", BillingCycle.YEARLY, "#EC4899")
            )
        ),
        PresetFeed(
            id = FEED_GAMING,
            iconKey = "game",
            accentColorHex = "#2563EB",
            items = listOf(
                PresetService("Nintendo Switch Online", "游戏娱乐", "game", 2500.0, "JPY", BillingCycle.YEARLY, "#E60012"),
                PresetService("PlayStation Plus", "游戏娱乐", "game", 540.0, "HKD", BillingCycle.YEARLY, "#2563EB"),
                PresetService("Xbox Game Pass", "游戏娱乐", "game", 11.99, "USD", BillingCycle.MONTHLY, "#107C10"),
                PresetService("EA Play", "游戏娱乐", "game", 5.99, "USD", BillingCycle.MONTHLY, "#6366F1")
            )
        ),
        PresetFeed(
            id = FEED_DAILY,
            iconKey = "fitness",
            accentColorHex = "#F59E0B",
            items = listOf(
                PresetService("健身房年卡", "健身运动", "fitness", 1980.0, "CNY", BillingCycle.YEARLY, "#F59E0B"),
                PresetService("宽带光纤年费", "生活日常", "globe", 720.0, "CNY", BillingCycle.YEARLY, "#3B82F6"),
                PresetService("手机话费套餐", "生活日常", "globe", 59.0, "CNY", BillingCycle.MONTHLY, "#6366F1"),
                PresetService("京东 PLUS 会员", "生活日常", "card", 99.0, "CNY", BillingCycle.YEARLY, "#E1251B"),
                PresetService("淘宝 88VIP", "生活日常", "coffee", 88.0, "CNY", BillingCycle.YEARLY, "#FF5000")
            )
        ),
        PresetFeed(
            id = FEED_READING,
            iconKey = "book",
            accentColorHex = "#8B5CF6",
            items = listOf(
                PresetService("微信读书无限卡", "其他", "book", 228.0, "CNY", BillingCycle.YEARLY, "#07C160"),
                PresetService("得到会员", "其他", "book", 365.0, "CNY", BillingCycle.YEARLY, "#F97316"),
                PresetService("Duolingo Super", "其他", "book", 83.99, "USD", BillingCycle.YEARLY, "#58CC02"),
                PresetService("Kindle Unlimited", "其他", "book", 11.99, "USD", BillingCycle.MONTHLY, "#0EA5E9")
            )
        )
    )
}
