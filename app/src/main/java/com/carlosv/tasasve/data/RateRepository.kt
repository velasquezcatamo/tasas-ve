package com.carlosv.tasasve.data

import android.content.Context
import com.carlosv.tasasve.model.ExchangeRatesSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed class FetchResult {
    data class Success(val snapshot: ExchangeRatesSnapshot) : FetchResult()
    data class Error(
        val message: String,
        val cachedSnapshot: ExchangeRatesSnapshot?
    ) : FetchResult()
}

class RateRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCachedSnapshot(): ExchangeRatesSnapshot? {
        val raw = prefs.getString(KEY_LAST_SNAPSHOT, null) ?: return null
        return ExchangeRateParser.fromCacheJson(raw)
    }

    suspend fun fetchLatestRates(): FetchResult = withContext(Dispatchers.IO) {
        try {
            val snapshot = fetchFromDolarApi()
            saveSnapshot(snapshot)
            FetchResult.Success(snapshot)
        } catch (primaryError: Exception) {
            try {
                val fallback = fetchFromOpenErApi()
                saveSnapshot(fallback)
                FetchResult.Success(fallback)
            } catch (_: Exception) {
                val cached = loadCachedSnapshot()
                val friendlyError = when {
                    primaryError.message?.contains("Unable to resolve host", ignoreCase = true) == true ->
                        "Sin conexión a internet."
                    else ->
                        "No se pudieron actualizar las tasas."
                }
                FetchResult.Error(
                    message = friendlyError,
                    cachedSnapshot = cached
                )
            }
        }
    }

    private suspend fun fetchFromDolarApi(): ExchangeRatesSnapshot = coroutineScope {
        val dolaresDeferred = async { httpGet(URL_DOLAR_API_DOLARES) }
        val eurosDeferred = async { httpGet(URL_DOLAR_API_EUROS) }
        val dolaresJson = dolaresDeferred.await()
        val eurosJson = eurosDeferred.await()
        ExchangeRateParser.parseDolarApiSnapshots(
            dolaresJson = dolaresJson,
            eurosJson = eurosJson
        )
    }

    private suspend fun fetchFromOpenErApi(): ExchangeRatesSnapshot = coroutineScope {
        val usdDeferred = async { httpGet(URL_OPEN_ER_USD) }
        val eurDeferred = async { httpGet(URL_OPEN_ER_EUR) }
        ExchangeRateParser.parseOpenErApiFallback(
            usdJson = usdDeferred.await(),
            eurJson = eurDeferred.await()
        )
    }

    private fun saveSnapshot(snapshot: ExchangeRatesSnapshot) {
        prefs.edit()
            .putString(KEY_LAST_SNAPSHOT, ExchangeRateParser.toCacheJson(snapshot))
            .apply()
    }

    private fun httpGet(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "TasasVE-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                return reader.readText()
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val PREFS_NAME = "tasas_ve_prefs"
        const val KEY_LAST_SNAPSHOT = "last_snapshot_json"
        const val TIMEOUT_MS = 10_000
        const val URL_DOLAR_API_DOLARES = "https://ve.dolarapi.com/v1/dolares/oficial/ultimo"
        const val URL_DOLAR_API_EUROS = "https://ve.dolarapi.com/v1/euros/oficial/ultimo"
        const val URL_OPEN_ER_USD = "https://open.er-api.com/v6/latest/USD"
        const val URL_OPEN_USDT = "https://ve.dolarapi.com/v1/dolares/paralelo
    }
}
