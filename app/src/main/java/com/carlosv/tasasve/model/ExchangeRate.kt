package com.carlosv.tasasve.model

enum class RateType(
    val title: String,
    val chipLabel: String,
    val badge: String,
    val currencyCode: String,
    val symbol: String
) {
    USD_BCV(
        title = "Dólar BCV",
        chipLabel = "BCV $",
        badge = "Oficial",
        currencyCode = "USD",
        symbol = "$"
    ),
    USD_PARALELO(
        title = "Dólar Paralelo",
        chipLabel = "Paralelo $",
        badge = "Mercado",
        currencyCode = "USD",
        symbol = "$"
    ),
    EUR_BCV(
        title = "Euro BCV",
        chipLabel = "Euro €",
        badge = "Oficial",
        currencyCode = "EUR",
        symbol = "€"
    )
}

data class ExchangeRatesSnapshot(
    val usdBcv: Double?,
    val usdParalelo: Double?,
    val eurBcv: Double?,
    val eurParalelo: Double?,
    val bcvUpdatedAt: String?,
    val paraleloUpdatedAt: String?,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false,
    val sourceName: String = "DolarAPI VE"
) {
    fun rateFor(type: RateType): Double? = when (type) {
        RateType.USD_BCV -> usdBcv
        RateType.USD_PARALELO -> usdParalelo
        RateType.EUR_BCV -> eurBcv
    }

    fun hasAnyRate(): Boolean =
        (usdBcv != null && usdBcv > 0.0) ||
            (usdParalelo != null && usdParalelo > 0.0) ||
            (eurBcv != null && eurBcv > 0.0)

    fun spreadPercent(): Double? {
        val bcv = usdBcv ?: return null
        val par = usdParalelo ?: return null
        if (bcv <= 0.0 || par <= 0.0) return null
        return ((par - bcv) / bcv) * 100.0
    }
}
