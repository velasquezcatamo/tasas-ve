package com.carlosv.tasasve.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyCalculator {

    private val veSymbols = DecimalFormatSymbols(Locale("es", "VE")).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    fun sanitizeDecimalInput(raw: String, maxDecimals: Int = 4): String {
        val builder = StringBuilder()
        var hasDecimal = false
        var decimalCount = 0

        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    if (hasDecimal) {
                        if (decimalCount < maxDecimals) {
                            builder.append(ch)
                            decimalCount++
                        }
                    } else {
                        builder.append(ch)
                    }
                }
                (ch == '.' || ch == ',') && !hasDecimal -> {
                    if (builder.isEmpty()) {
                        builder.append('0')
                    }
                    builder.append('.')
                    hasDecimal = true
                }
            }
        }
        return builder.toString()
    }

    fun parseDecimal(input: String): BigDecimal? {
        val normalized = input.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == ".") return null
        return normalized.toBigDecimalOrNull()
    }

    fun foreignToVes(foreignInput: String, rate: Double?): BigDecimal? {
        if (rate == null || rate <= 0.0) return null
        val amount = parseDecimal(foreignInput) ?: return null
        if (amount < BigDecimal.ZERO) return null
        return amount.multiply(BigDecimal.valueOf(rate))
            .setScale(2, RoundingMode.HALF_UP)
    }

    fun vesToForeign(vesInput: String, rate: Double?): BigDecimal? {
        if (rate == null || rate <= 0.0) return null
        val amount = parseDecimal(vesInput) ?: return null
        if (amount < BigDecimal.ZERO) return null
        return amount.divide(BigDecimal.valueOf(rate), 2, RoundingMode.HALF_UP)
    }

    fun toInputString(value: BigDecimal?): String {
        if (value == null) return ""
        val scaled = value.setScale(2, RoundingMode.HALF_UP)
        return scaled.toPlainString()
    }

    fun formatAmountVe(value: Double?, decimals: Int = 2): String {
        if (value == null || value.isNaN() || value <= 0.0) return "—"
        return formatAmountVe(BigDecimal.valueOf(value), decimals)
    }

    fun formatAmountVe(value: BigDecimal?, decimals: Int = 2): String {
        if (value == null) return "—"
        val pattern = if (decimals > 0) "#,##0.${"0".repeat(decimals)}" else "#,##0"
        val formatter = DecimalFormat(pattern, veSymbols).apply {
            roundingMode = RoundingMode.HALF_UP
        }
        return formatter.format(value)
    }

    fun formatPlainCopy(value: BigDecimal?): String {
        if (value == null) return ""
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')
    }
}
