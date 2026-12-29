package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.IdentityHashMap

class CurrencyAndSortTest {

    @Test
    fun `CurrencyManager getCurrency supports case-insensitive lookup and unknown fallback`() {
        for (currency in CurrencyManager.supportedCurrencies) {
            assertEquals(currency, CurrencyManager.getCurrency(currency.code))
            assertEquals(currency, CurrencyManager.getCurrency(currency.code.lowercase()))
            val mixed = currency.code.first().lowercase() + currency.code.drop(1).uppercase()
            assertEquals(currency, CurrencyManager.getCurrency(mixed))
        }

        // Unknown codes fall back to CNY (first supported currency)
        val fallback = CurrencyManager.supportedCurrencies.first()
        assertEquals(fallback, CurrencyManager.getCurrency("UNKNOWN"))
        assertEquals(fallback, CurrencyManager.getCurrency(""))
        assertEquals(fallback, CurrencyManager.getCurrency("   "))
    }

    @Test
    fun `CurrencyManager convert handles non-finite and cross-currency values`() {
        assertEquals(0.0, CurrencyManager.convert(Double.NaN, "USD", "CNY"), 0.0)
        assertEquals(0.0, CurrencyManager.convert(Double.POSITIVE_INFINITY, "USD", "CNY"), 0.0)
        assertEquals(0.0, CurrencyManager.convert(Double.NEGATIVE_INFINITY, "USD", "CNY"), 0.0)

        assertEquals(42.5, CurrencyManager.convert(42.5, "usd", "USD"), 0.0001)
        assertEquals(72.2, CurrencyManager.convert(10.0, "usd", "cny"), 0.0001)
        assertEquals(
            10.0 * 7.85 / 7.22,
            CurrencyManager.convert(10.0, "eur", "usd"),
            0.0001
        )
    }

    @Test
    fun `BillingCycle fromString supports case-insensitive lookup and unknown fallback`() {
        assertEquals(BillingCycle.WEEKLY, BillingCycle.fromString("WEEKLY"))
        assertEquals(BillingCycle.WEEKLY, BillingCycle.fromString("weekly"))
        assertEquals(BillingCycle.MONTHLY, BillingCycle.fromString("Monthly"))
        assertEquals(BillingCycle.QUARTERLY, BillingCycle.fromString("quarterly"))
        assertEquals(BillingCycle.YEARLY, BillingCycle.fromString("YeArLy"))

        assertEquals(BillingCycle.MONTHLY, BillingCycle.fromString("DAILY"))
        assertEquals(BillingCycle.MONTHLY, BillingCycle.fromString(""))
    }

    @Test
    fun `calculateAnnualCost handles non-finite and negative amounts`() {
        val now = System.currentTimeMillis()
        val base = Subscription(
            name = "Test",
            category = "其他",
            iconKey = "card",
            amount = 0.0,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY.name,
            nextBillingDate = now
        )
        assertEquals(0.0, base.copy(amount = Double.NaN).calculateAnnualCost(), 0.0)
        assertEquals(0.0, base.copy(amount = Double.POSITIVE_INFINITY).calculateAnnualCost(), 0.0)
        assertEquals(0.0, base.copy(amount = Double.NEGATIVE_INFINITY).calculateAnnualCost(), 0.0)
        assertEquals(0.0, base.copy(amount = -10.0).calculateAnnualCost(), 0.0)
        assertEquals(120.0, base.copy(amount = 10.0).calculateAnnualCost(), 0.001)
    }

    @Test
    fun `precomputed annual cost sort matches comparator sort for mixed active inactive and multi-currency items`() {
        val now = 1_767_225_600_000L
        val subs = listOf(
            Subscription(
                id = 0L,
                name = "Unsaved High USD",
                category = "AI效率工具",
                iconKey = "ai",
                amount = 30.0,
                currency = "USD",
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = now,
                isActive = true
            ),
            Subscription(
                id = 0L,
                name = "Unsaved Low CNY",
                category = "云存储",
                iconKey = "cloud",
                amount = 10.0,
                currency = "CNY",
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = now,
                isActive = true
            ),
            Subscription(
                id = 1L,
                name = "Paused Expensive GBP",
                category = "影视流媒体",
                iconKey = "play",
                amount = 100.0,
                currency = "GBP",
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = now,
                isActive = false
            ),
            Subscription(
                id = 2L,
                name = "Active JPY Weekly",
                category = "游戏娱乐",
                iconKey = "game",
                amount = 500.0,
                currency = "JPY",
                billingCycle = BillingCycle.WEEKLY.name,
                nextBillingDate = now,
                isActive = true
            ),
            Subscription(
                id = 3L,
                name = "Paused Cheap EUR",
                category = "音乐音频",
                iconKey = "music",
                amount = 5.0,
                currency = "EUR",
                billingCycle = BillingCycle.YEARLY.name,
                nextBillingDate = now,
                isActive = false
            ),
            Subscription(
                id = 4L,
                name = "Active Non-Finite",
                category = "其他",
                iconKey = "card",
                amount = Double.NaN,
                currency = "USD",
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = now,
                isActive = true
            )
        )

        for (baseCurr in listOf("CNY", "USD", "EUR", "JPY")) {
            val baseline = subs.sortedWith(
                compareByDescending<Subscription> { it.isActive }.thenByDescending {
                    CurrencyManager.convert(it.calculateAnnualCost(), it.currency, baseCurr)
                }
            )

            val activeAnnualCosts = IdentityHashMap<Subscription, Double>()
            subs.filter { it.isActive }.forEach { sub ->
                activeAnnualCosts[sub] = CurrencyManager.convert(sub.calculateAnnualCost(), sub.currency, baseCurr)
            }

            val precomputed = subs
                .map { sub ->
                    val cost = activeAnnualCosts[sub]
                        ?: CurrencyManager.convert(sub.calculateAnnualCost(), sub.currency, baseCurr)
                    sub to cost
                }
                .sortedWith(
                    compareByDescending<Pair<Subscription, Double>> { it.first.isActive }
                        .thenByDescending { it.second }
                )
                .map { it.first }

            assertEquals("Sort order mismatch for baseCurr=$baseCurr", baseline, precomputed)
        }
    }
}
