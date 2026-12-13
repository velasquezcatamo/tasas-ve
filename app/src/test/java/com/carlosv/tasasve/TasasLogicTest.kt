package com.carlosv.tasasve

import com.carlosv.tasasve.data.ExchangeRateParser
import com.carlosv.tasasve.domain.CurrencyCalculator
import com.carlosv.tasasve.model.RateType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TasasLogicTest {

    @Test
    fun testParseDolarApiSnapshots() {
        val dolaresJson = """
            [
              {"moneda":"USD","fuente":"oficial","nombre":"Dólar","promedio":939.3233,"fechaActualizacion":"2026-12-11T00:00:00-04:00"},
              {"moneda":"USD","fuente":"paralelo","nombre":"Paralelo","promedio":1089.9368,"fechaActualizacion":"2026-12-13T15:06:28.642Z"}
            ]
        """.trimIndent()

        val eurosJson = """
            [
              {"moneda":"EUR","fuente":"oficial","nombre":"Euro","promedio":1014.037,"fechaActualizacion":"2026-12-11T00:00:00-04:00"},
              {"moneda":"EUR","fuente":"paralelo","nombre":"Paralelo","promedio":1174.03,"fechaActualizacion":"2026-12-13T15:06:28.656Z"}
            ]
        """.trimIndent()

        val snapshot = ExchangeRateParser.parseDolarApiSnapshots(dolaresJson, eurosJson)

        val usdBcv = snapshot.usdBcv ?: 0.0
        val usdParalelo = snapshot.usdParalelo ?: 0.0
        val eurBcv = snapshot.eurBcv ?: 0.0
        val eurParalelo = snapshot.eurParalelo ?: 0.0

        assertTrue("usdBcv debe ser mayor a 0", usdBcv > 0.0)
        assertTrue("usdParalelo debe ser mayor a 0", usdParalelo > 0.0)
        assertTrue("eurBcv debe ser mayor a 0", eurBcv > 0.0)
        assertTrue("eurParalelo debe ser mayor a 0", eurParalelo > 0.0)

        val spread = snapshot.spreadPercent()
        assertNotNull(spread)
        assertTrue(spread!! > 15.0 && spread < 17.0)

        // Cache roundtrip
        val cacheJson = ExchangeRateParser.toCacheJson(snapshot)
        val fromCache = ExchangeRateParser.fromCacheJson(cacheJson)
        assertNotNull(fromCache)
        assertEquals(snapshot.usdBcv, fromCache?.usdBcv)
        assertEquals(snapshot.eurBcv, fromCache?.eurBcv)
    }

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

    @Test
    fun testDateFormatting() {
        val formattedIso = ExchangeRateParser.formatTimestamp("2026-12-11T00:00:00-04:00")
        assertNotNull(formattedIso)
        assertTrue(formattedIso!!.contains("11/12/2026"))
    }
}
