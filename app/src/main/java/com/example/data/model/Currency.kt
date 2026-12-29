package com.example.data.model

import java.util.Locale

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val displayName: String,
    // 相对 CNY (人民币) 的基准汇率 (例如 1 USD = 7.22 CNY)
    val rateToCNY: Double
)

object CurrencyManager {
    val supportedCurrencies = listOf(
        CurrencyInfo("CNY", "¥", "人民币 (CNY)", 1.0),
        CurrencyInfo("USD", "$", "美元 (USD)", 7.22),
        CurrencyInfo("EUR", "€", "欧元 (EUR)", 7.85),
        CurrencyInfo("JPY", "JP¥", "日元 (JPY)", 0.048),
        CurrencyInfo("GBP", "£", "英镑 (GBP)", 9.25),
        CurrencyInfo("HKD", "HK$", "港币 (HKD)", 0.92),
        CurrencyInfo("SGD", "S$", "新加坡元 (SGD)", 5.48),
        CurrencyInfo("CAD", "C$", "加拿大元 (CAD)", 5.25),
        CurrencyInfo("AUD", "A$", "澳大利亚元 (AUD)", 4.70)
    )

    private val currencyByCode: Map<String, CurrencyInfo> =
        supportedCurrencies.associateBy { it.code.uppercase(Locale.ROOT) }

    fun getCurrency(code: String): CurrencyInfo {
        return currencyByCode[code.uppercase(Locale.ROOT)]
            ?: supportedCurrencies.first()
    }

    fun getSymbol(code: String): String {
        return getCurrency(code).symbol
    }

    /**
     * 将任意币种的金额转换到目标基准币种 (Base Currency)
     */
    fun convert(amount: Double, fromCurrencyCode: String, targetBaseCode: String): Double {
        if (!amount.isFinite()) return 0.0
        if (fromCurrencyCode.equals(targetBaseCode, ignoreCase = true)) {
            return amount
        }
        val fromRate = getCurrency(fromCurrencyCode).rateToCNY
        val targetRate = getCurrency(targetBaseCode).rateToCNY

        // 先转换为 CNY
        val amountInCNY = amount * fromRate
        // 再从 CNY 转换为目标币种
        return if (targetRate > 0) amountInCNY / targetRate else amountInCNY
    }

    /**
     * 格式化展示金额 (例如 "¥ 1,280.00" 或 "$ 9.99")
     */
    fun formatAmount(amount: Double, currencyCode: String): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val sym = getSymbol(currencyCode)
        return String.format(Locale.US, "%s %,.2f", sym, safeAmount)
    }
}
