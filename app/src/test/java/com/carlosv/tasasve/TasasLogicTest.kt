package com.carlosv.tasasve

import com.carlosv.tasasve.domain.CurrencyCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class TasasLogicTest {

    @Test
    fun testCurrencyCalculatorConversions() {
        val bcvRate = 939.3233

        // 10 USD -> VES
        val ves = CurrencyCalculator.foreignToVes("10", bcvRate)
        assertEquals(BigDecimal("9393.23"), ves)

        // 9393.23 VES -> USD
        val foreign = CurrencyCalculator.vesToForeign("9393.23", bcvRate)
        assertEquals(BigDecimal("10.00"), foreign)

        // Sanitize input with comma
        val sanitized = CurrencyCalculator.sanitizeDecimalInput("12,50")
        assertEquals("12.50", sanitized)

        // Invalid inputs
        assertNull(CurrencyCalculator.foreignToVes("", bcvRate))
        assertNull(CurrencyCalculator.foreignToVes("abc", bcvRate))
        assertNull(CurrencyCalculator.foreignToVes("10", null))
    }

    @Test
    fun testFormatAmountVe() {
        val formatted = CurrencyCalculator.formatAmountVe(BigDecimal("1250000.50"), 2)
        assertEquals("1.250.000,50", formatted)

        val formattedDouble = CurrencyCalculator.formatAmountVe(939.3233, 2)
        assertEquals("939,32", formattedDouble)
    }
}
