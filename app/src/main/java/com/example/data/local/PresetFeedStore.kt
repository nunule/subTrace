package com.example.data.local

import android.content.Context
import com.example.data.model.BillingCycle
import com.example.data.model.CurrencyManager
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetFeed
import com.example.data.model.PresetFeedCatalog
import com.example.data.model.PresetService
import com.example.util.PublicOnlyDns
import com.example.util.PublicUrlValidator
import com.example.util.ValidatedRedirectInterceptor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class PresetFeedStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    companion object {
        private const val PREFS_NAME = "subtrack_prefs"
        private const val KEY_SUBSCRIBED_IDS = "subscribed_preset_feed_ids"
        private const val KEY_CUSTOM_FEEDS = "custom_preset_feeds_json"
        private const val MAX_FEED_BYTES = 256 * 1024
        private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        internal val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .dns(PublicOnlyDns())
                .followRedirects(true)
                .followSslRedirects(false)
                .addNetworkInterceptor(ValidatedRedirectInterceptor())
                .build()
        }

        fun parseFeedJson(
            rawJson: String,
            feedId: String = "url_${UUID.randomUUID()}",
            feedUrl: String? = null
        ): Result<PresetFeed> = runCatching {
            val obj = JSONObject(rawJson)
            val title = obj.optString("name", "").trim()
            require(title.isNotEmpty()) { "Feed JSON requires a non-empty \"name\" field" }
            val description = obj.optString("description", "").trim().ifEmpty { null }
            val iconKey = obj.optString("iconKey", "card").trim().ifEmpty { "card" }
            val feedIconUrl = sanitizeIconUrl(obj.optString("iconUrl", ""))
            val accentColor = sanitizeHexColor(obj.optString("accentColorHex", "#6366F1"))
            val itemsArray = obj.optJSONArray("items")
                ?: error("Feed JSON requires an \"items\" array")
            require(itemsArray.length() > 0) { "Feed \"items\" array cannot be empty" }

            val parsedItems = mutableListOf<PresetService>()
            for (i in 0 until minOf(itemsArray.length(), 100)) {
                val itemObj = itemsArray.optJSONObject(i) ?: continue
                val name = itemObj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val rawCat = itemObj.optString("category", "其他").trim()
                val category = if (PresetCatalog.categories.contains(rawCat) && rawCat != "全部") rawCat else "其他"
                val itemIcon = itemObj.optString("iconKey", iconKey).trim().ifEmpty { iconKey }
                val amount = itemObj.optDouble("amount", Double.NaN)
                val safeAmount = if (amount.isFinite() && amount > 0.0) amount else 10.0
                val rawCurrency = itemObj.optString("currency", "USD").trim().uppercase()
                val currency = CurrencyManager.getCurrency(rawCurrency).code
                val cycleStr = itemObj.optString("cycle", BillingCycle.MONTHLY.name).trim().uppercase()
                val cycle = runCatching { BillingCycle.valueOf(cycleStr) }.getOrDefault(BillingCycle.MONTHLY)
                val color = sanitizeHexColor(itemObj.optString("colorHex", accentColor))
                val itemIconUrl = sanitizeIconUrl(itemObj.optString("iconUrl", ""))

                parsedItems.add(
                    PresetService(
                        name = name,
                        category = category,
                        iconKey = itemIcon,
                        defaultAmount = safeAmount,
                        defaultCurrency = currency,
                        defaultCycle = cycle,
                        colorHex = color,
                        iconUrl = itemIconUrl
                    )
                )
            }
            require(parsedItems.isNotEmpty()) { "No valid preset items found in feed" }

            PresetFeed(
                id = feedId,
                iconKey = iconKey,
                accentColorHex = accentColor,
                items = parsedItems,
                isBuiltIn = false,
                customTitle = title,
                customDescription = description,
                feedUrl = feedUrl,
                updatedAtMillis = System.currentTimeMillis(),
                iconUrl = feedIconUrl
            )
        }

        fun sanitizeIconUrl(raw: String?): String? {
            return PublicUrlValidator.validatePublicHttpsUrl(
                rawUrl = raw,
                maxLength = PublicUrlValidator.MAX_ICON_URL_LENGTH
            )
        }

        private fun sanitizeHexColor(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            return if (HEX_COLOR_REGEX.matches(trimmed)) trimmed.uppercase() else "#6366F1"
        }

        fun serializeCustomFeeds(feeds: List<PresetFeed>): String {
            val arr = JSONArray()
            feeds.forEach { feed ->
                val obj = JSONObject().apply {
                    put("id", feed.id)
                    put("iconKey", feed.iconKey)
                    put("accentColorHex", feed.accentColorHex)
                    put("customTitle", feed.customTitle ?: "")
                    put("customDescription", feed.customDescription ?: "")
                    put("feedUrl", feed.feedUrl ?: "")
                    put("iconUrl", feed.iconUrl ?: "")
                    put("updatedAtMillis", feed.updatedAtMillis)
                    val itemsArr = JSONArray()
                    feed.items.forEach { item ->
                        itemsArr.put(
                            JSONObject().apply {
                                put("name", item.name)
                                put("category", item.category)
                                put("iconKey", item.iconKey)
                                put("defaultAmount", item.defaultAmount)
                                put("defaultCurrency", item.defaultCurrency)
                                put("defaultCycle", item.defaultCycle.name)
                                put("colorHex", item.colorHex)
                                put("iconUrl", item.iconUrl ?: "")
                            }
                        )
                    }
                    put("items", itemsArr)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun deserializeCustomFeeds(rawJson: String?): List<PresetFeed> {
            if (rawJson.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(rawJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                        val items = buildList {
                            for (j in 0 until itemsArr.length()) {
                                val itemObj = itemsArr.optJSONObject(j) ?: continue
                                val name = itemObj.optString("name").trim()
                                if (name.isEmpty()) continue
                                val rawCat = itemObj.optString("category", "其他")
                                val category = if (PresetCatalog.categories.contains(rawCat) && rawCat != "全部") rawCat else "其他"
                                val cycle = runCatching {
                                    BillingCycle.valueOf(itemObj.optString("defaultCycle", BillingCycle.MONTHLY.name))
                                }.getOrDefault(BillingCycle.MONTHLY)
                                val amount = itemObj.optDouble("defaultAmount", 10.0)
                                add(
                                    PresetService(
                                        name = name,
                                        category = category,
                                        iconKey = itemObj.optString("iconKey", "card"),
                                        defaultAmount = if (amount.isFinite() && amount > 0.0) amount else 10.0,
                                        defaultCurrency = CurrencyManager.getCurrency(itemObj.optString("defaultCurrency", "CNY")).code,
                                        defaultCycle = cycle,
                                        colorHex = sanitizeHexColor(itemObj.optString("colorHex", "#6366F1")),
                                        iconUrl = sanitizeIconUrl(itemObj.optString("iconUrl", ""))
                                    )
                                )
                            }
                        }
                        if (items.isNotEmpty()) {
                            add(
                                PresetFeed(
                                    id = id,
                                    iconKey = obj.optString("iconKey", "card"),
                                    accentColorHex = sanitizeHexColor(obj.optString("accentColorHex", "#6366F1")),
                                    items = items,
                                    isBuiltIn = false,
                                    customTitle = obj.optString("customTitle").ifBlank { null },
                                    customDescription = obj.optString("customDescription").ifBlank { null },
                                    feedUrl = obj.optString("feedUrl").ifBlank { null },
                                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                                    iconUrl = sanitizeIconUrl(obj.optString("iconUrl", ""))
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal suspend fun fetchFeedFromUrlInternal(
            rawUrl: String,
            existingId: String? = null,
            client: OkHttpClient = httpClient,
            validatePublicUrl: Boolean = true,
            ioDispatcher: CoroutineDispatcher = Dispatchers.IO
        ): Result<PresetFeed> =
            withContext(ioDispatcher) {
                runCatching {
                    val normalized = if (validatePublicUrl) {
                        PublicUrlValidator.requirePublicHttpsUrl(rawUrl)
                    } else {
                        rawUrl.trim()
                    }

                    val request = Request.Builder()
                        .url(normalized)
                        .header("Accept", "application/json")
                        .build()

                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            error("HTTP ${response.code}")
                        }
                        val body = response.body ?: error("Empty response")
                        val source = body.source()
                        if (source.request(MAX_FEED_BYTES.toLong() + 1)) {
                            error("Feed file is too large (max 256 KB)")
                        }
                        val bytes = source.readByteArray()
                        val jsonText = bytes.toString(Charsets.UTF_8)
                        val id = existingId ?: "url_${UUID.randomUUID()}"
                        parseFeedJson(jsonText, feedId = id, feedUrl = normalized).getOrThrow()
                    }
                }
            }
    }

    private val prefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val writeMutex = Mutex()
    private val customFeedsWriteGeneration = AtomicLong(0L)
    private var lastPersistedCustomFeedsGeneration = 0L
    private val subscribedIdsWriteGeneration = AtomicLong(0L)
    private var lastPersistedSubscribedIdsGeneration = 0L

    fun loadSubscribedIds(): Set<String> {
        return if (!prefs.contains(KEY_SUBSCRIBED_IDS)) {
            PresetFeedCatalog.defaultSubscribedIds
        } else {
            prefs.getStringSet(KEY_SUBSCRIBED_IDS, emptySet())?.toSet() ?: emptySet()
        }
    }

    fun saveSubscribedIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SUBSCRIBED_IDS, ids.toSet()).apply()
    }

    fun loadCustomFeeds(): List<PresetFeed> {
        return deserializeCustomFeeds(prefs.getString(KEY_CUSTOM_FEEDS, null))
    }

    fun saveCustomFeeds(feeds: List<PresetFeed>) {
        prefs.edit().putString(KEY_CUSTOM_FEEDS, serializeCustomFeeds(feeds)).apply()
    }

    suspend fun loadSubscribedIdsAsync(): Set<String> = withContext(ioDispatcher) {
        loadSubscribedIds()
    }

    suspend fun saveSubscribedIdsAsync(ids: Set<String>) {
        val snapshot = ids.toSet()
        val generation = subscribedIdsWriteGeneration.incrementAndGet()
        withContext(ioDispatcher) {
            writeMutex.withLock {
                if (generation < lastPersistedSubscribedIdsGeneration) return@withLock
                prefs.edit().putStringSet(KEY_SUBSCRIBED_IDS, snapshot).apply()
                lastPersistedSubscribedIdsGeneration = generation
            }
        }
    }

    suspend fun loadCustomFeedsAsync(): List<PresetFeed> = withContext(ioDispatcher) {
        loadCustomFeeds()
    }

    suspend fun loadFeedSnapshotAsync(): Pair<List<PresetFeed>, Set<String>> = withContext(ioDispatcher) {
        loadCustomFeeds() to loadSubscribedIds()
    }

    suspend fun saveCustomFeedsAsync(feeds: List<PresetFeed>) {
        val snapshot = feeds.toList()
        val generation = customFeedsWriteGeneration.incrementAndGet()
        withContext(ioDispatcher) {
            writeMutex.withLock {
                if (generation < lastPersistedCustomFeedsGeneration) return@withLock
                val serialized = serializeCustomFeeds(snapshot)
                prefs.edit().putString(KEY_CUSTOM_FEEDS, serialized).apply()
                lastPersistedCustomFeedsGeneration = generation
            }
        }
    }

    suspend fun fetchFeedFromUrl(rawUrl: String, existingId: String? = null): Result<PresetFeed> =
        fetchFeedFromUrlInternal(
            rawUrl = rawUrl,
            existingId = existingId,
            client = httpClient,
            validatePublicUrl = true,
            ioDispatcher = ioDispatcher
        )
}
