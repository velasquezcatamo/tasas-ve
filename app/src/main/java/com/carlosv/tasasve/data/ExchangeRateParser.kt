package com.carlosv.tasasve.data

import com.carlosv.tasasve.model.ExchangeRatesSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ExchangeRateParser {

    private data class ParsedSource(
        val oficialRate: Double? = null,
        val oficialUpdatedAt: String? = null,
        val paraleloRate: Double? = null,
        val paraleloUpdatedAt: String? = null
    )

    fun parseDolarApiSnapshots(
        dolaresJson: String,
        eurosJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ExchangeRatesSnapshot {
        val dolares = parseCurrencyArray(dolaresJson)
        val euros = parseCurrencyArray(eurosJson)

        val snapshot = ExchangeRatesSnapshot(
            usdBcv = dolares.oficialRate,
            usdParalelo = dolares.paraleloRate,
            eurBcv = euros.oficialRate,
            eurParalelo = euros.paraleloRate,
            bcvUpdatedAt = dolares.oficialUpdatedAt ?: euros.oficialUpdatedAt,
            paraleloUpdatedAt = dolares.paraleloUpdatedAt ?: euros.paraleloUpdatedAt,
            fetchedAtMillis = nowMillis,
            isFromCache = false,
            sourceName = "DolarAPI VE"
        )

        if (!snapshot.hasAnyRate()) {
            throw IllegalStateException("No se encontraron tasas válidas en la respuesta.")
        }
        return snapshot
    }

    fun parseOpenErApiFallback(
        usdJson: String,
        eurJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ExchangeRatesSnapshot {
        val usdRoot = JSONObject(usdJson)
        val eurRoot = JSONObject(eurJson)

        val usdVes = usdRoot.optJSONObject("rates")?.optDouble("VES")?.takeIf { !it.isNaN() && it > 0.0 }
        val eurVes = eurRoot.optJSONObject("rates")?.optDouble("VES")?.takeIf { !it.isNaN() && it > 0.0 }
        val updatedUtc = usdRoot.optString("time_last_update_utc").takeIf { it.isNotBlank() }

        val snapshot = ExchangeRatesSnapshot(
            usdBcv = usdVes,
            usdParalelo = null,
            eurBcv = eurVes,
            eurParalelo = null,
            bcvUpdatedAt = updatedUtc,
            paraleloUpdatedAt = null,
            fetchedAtMillis = nowMillis,
            isFromCache = false,
            sourceName = "ExchangeRate API"
        )

        if (!snapshot.hasAnyRate()) {
            throw IllegalStateException("Sin tasas disponibles en el servidor de respaldo.")
        }
        return snapshot
    }

    private fun parseCurrencyArray(rawJson: String): ParsedSource {
        val array = JSONArray(rawJson)
        var oficialRate: Double? = null
        var oficialUpdatedAt: String? = null
        var paraleloRate: Double? = null
        var paraleloUpdatedAt: String? = null

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val fuente = item.optString("fuente", "").trim().lowercase(Locale.ROOT)
            val nombre = item.optString("nombre", "").trim().lowercase(Locale.ROOT)
            val rate = extractRate(item) ?: continue
            val updatedAt = item.optString("fechaActualizacion", "").takeIf { it.isNotBlank() }

            when {
                fuente == "oficial" || nombre.contains("oficial") || nombre == "bcv" -> {
                    oficialRate = rate
                    oficialUpdatedAt = updatedAt
                }
                fuente == "paralelo" || nombre.contains("paralelo") -> {
                    paraleloRate = rate
                    paraleloUpdatedAt = updatedAt
                }
            }
        }

        return ParsedSource(
            oficialRate = oficialRate,
            oficialUpdatedAt = oficialUpdatedAt,
            paraleloRate = paraleloRate,
            paraleloUpdatedAt = paraleloUpdatedAt
        )
    }

    private fun extractRate(item: JSONObject): Double? {
        val candidates = listOf("promedio", "venta", "compra")
        for (field in candidates) {
            if (!item.isNull(field)) {
                val value = item.optDouble(field, Double.NaN)
                if (!value.isNaN() && value > 0.0) {
                    return value
                }
            }
        }
        return null
    }

    fun toCacheJson(snapshot: ExchangeRatesSnapshot): String {
        return JSONObject().apply {
            put("usdBcv", snapshot.usdBcv ?: JSONObject.NULL)
            put("usdParalelo", snapshot.usdParalelo ?: JSONObject.NULL)
            put("eurBcv", snapshot.eurBcv ?: JSONObject.NULL)
            put("eurParalelo", snapshot.eurParalelo ?: JSONObject.NULL)
            put("bcvUpdatedAt", snapshot.bcvUpdatedAt ?: JSONObject.NULL)
            put("paraleloUpdatedAt", snapshot.paraleloUpdatedAt ?: JSONObject.NULL)
            put("fetchedAtMillis", snapshot.fetchedAtMillis)
            put("sourceName", snapshot.sourceName)
        }.toString()
    }

    fun fromCacheJson(rawJson: String): ExchangeRatesSnapshot? {
        return try {
            val obj = JSONObject(rawJson)
            val snapshot = ExchangeRatesSnapshot(
                usdBcv = obj.optDoubleOrNull("usdBcv"),
                usdParalelo = obj.optDoubleOrNull("usdParalelo"),
                eurBcv = obj.optDoubleOrNull("eurBcv"),
                eurParalelo = obj.optDoubleOrNull("eurParalelo"),
                bcvUpdatedAt = obj.optStringOrNull("bcvUpdatedAt"),
                paraleloUpdatedAt = obj.optStringOrNull("paraleloUpdatedAt"),
                fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L),
                isFromCache = true,
                sourceName = obj.optString("sourceName", "Caché local")
            )
            if (snapshot.hasAnyRate()) snapshot else null
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return if (!value.isNaN() && value > 0.0) value else null
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    fun formatTimestamp(isoTimestamp: String?): String? {
        if (isoTimestamp.isNullOrBlank()) return null
        val parsed = parseIsoDate(isoTimestamp) ?: return null
        val caracasTz = TimeZone.getTimeZone("America/Caracas")
        val outFormat = SimpleDateFormat("dd/MM/yy · HH:mm", Locale("es", "VE")).apply {
            timeZone = caracasTz
        }
        return outFormat.format(parsed)
    }

    fun formatShortTime(millis: Long): String {
        val caracasTz = TimeZone.getTimeZone("America/Caracas")
        val outFormat = SimpleDateFormat("dd/MM/yy · HH:mm", Locale("es", "VE")).apply {
            timeZone = caracasTz
        }
        return outFormat.format(Date(millis))
    }

    private fun parseIsoDate(raw: String): Date? {
        val cleaned = raw.trim()
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "EEE, dd MMM yyyy HH:mm:ss Z"
        )
        for (pattern in patterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                val date = parser.parse(cleaned)
                if (date != null) return date
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }
}
