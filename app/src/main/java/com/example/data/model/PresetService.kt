package com.example.data.model

data class PresetService(
    val name: String,
    val category: String,
    val iconKey: String,
    val defaultAmount: Double,
    val defaultCurrency: String,
    val defaultCycle: BillingCycle,
    val colorHex: String,
    val iconUrl: String? = null
)

object PresetCatalog {
    val presets = listOf(
        PresetService("ChatGPT Plus", "AI效率工具", "ai", 20.0, "USD", BillingCycle.MONTHLY, "#10A37F"),
        PresetService("Netflix", "影视流媒体", "play", 15.49, "USD", BillingCycle.MONTHLY, "#E50914"),
        PresetService("Spotify", "音乐音频", "music", 10.99, "USD", BillingCycle.MONTHLY, "#1DB954"),
        PresetService("YouTube Premium", "影视流媒体", "play", 13.99, "USD", BillingCycle.MONTHLY, "#EF4444"),
        PresetService("iCloud+ (200GB)", "云存储", "cloud", 21.0, "CNY", BillingCycle.MONTHLY, "#007AFF"),
        PresetService("GitHub Copilot", "AI效率工具", "code", 10.0, "USD", BillingCycle.MONTHLY, "#64748B"),
        PresetService("Apple Music", "音乐音频", "music", 11.0, "CNY", BillingCycle.MONTHLY, "#FA2D48"),
        PresetService("Disney+", "影视流媒体", "play", 7.99, "USD", BillingCycle.MONTHLY, "#3B82F6"),
        PresetService("Nintendo Switch Online", "游戏娱乐", "game", 2500.0, "JPY", BillingCycle.YEARLY, "#E60012"),
        PresetService("PlayStation Plus", "游戏娱乐", "game", 540.0, "HKD", BillingCycle.YEARLY, "#2563EB"),
        PresetService("Notion Plus", "AI效率工具", "book", 10.0, "USD", BillingCycle.MONTHLY, "#64748B"),
        PresetService("健身房年卡", "健身运动", "fitness", 1980.0, "CNY", BillingCycle.YEARLY, "#F59E0B"),
        PresetService("宽带光纤年费", "生活日常", "globe", 720.0, "CNY", BillingCycle.YEARLY, "#3B82F6"),
        PresetService("手机话费套餐", "生活日常", "globe", 59.0, "CNY", BillingCycle.MONTHLY, "#6366F1"),
        PresetService("1Password", "安全隐私", "shield", 35.88, "USD", BillingCycle.YEARLY, "#0A85EA"),
        PresetService("Bilibili 大会员", "影视流媒体", "play", 168.0, "CNY", BillingCycle.YEARLY, "#FB7299")
    )

    val categories = listOf(
        "全部",
        "AI效率工具",
        "影视流媒体",
        "音乐音频",
        "云存储",
        "游戏娱乐",
        "健身运动",
        "生活日常",
        "安全隐私",
        "其他"
    )

    val iconKeyList = listOf(
        "play" to "视频/播放",
        "music" to "音乐/播客",
        "ai" to "AI/智能",
        "cloud" to "云盘/存储",
        "code" to "开发/技术",
        "game" to "游戏/电竞",
        "fitness" to "健身/运动",
        "book" to "阅读/知识",
        "shield" to "安全/密码",
        "globe" to "网络/日常",
        "coffee" to "餐饮/生活",
        "card" to "会员/通用"
    )

    val accentColors = listOf(
        "#6366F1", // Indigo
        "#10B981", // Emerald
        "#3B82F6", // Blue
        "#EF4444", // Red
        "#F59E0B", // Amber
        "#8B5CF6", // Purple
        "#EC4899", // Pink
        "#14B8A6", // Teal
        "#64748B"  // Slate Gray (visible in both light & dark mode)
    )
}
