package com.vix.stockcorr.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

data class DailyBar(val date: String, val close: Double)

class FetchException(symbol: String, reason: String) :
    IOException("Fetch failed for $symbol: $reason")

class MarketDataClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Yahoo Finance v8 chart API (no auth, no API key).
     * Returns daily bars (close adjusted for splits via the standard `close` series).
     */
    fun fetchDaily(symbol: String, range: String = "6mo"): List<DailyBar> {
        val ysym = Symbols.yahooTicker(symbol)
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/" +
            java.net.URLEncoder.encode(ysym, "UTF-8") +
            "?interval=1d&range=$range&includePrePost=false&events=div%2Csplits"

        val req = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
            )
            .header("Accept", "application/json,text/plain,*/*")
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw FetchException(symbol, "HTTP ${resp.code}")
            }
            return parseChartJson(symbol, body)
        }
    }

    private fun parseChartJson(symbol: String, json: String): List<DailyBar> {
        if (json.isBlank()) throw FetchException(symbol, "empty body")
        val root = try { JSONObject(json) } catch (t: Throwable) {
            throw FetchException(symbol, "bad JSON")
        }
        val chart = root.optJSONObject("chart") ?: throw FetchException(symbol, "no chart")
        val err = chart.optJSONObject("error")
        if (err != null) {
            val desc = err.optString("description", err.optString("code", "error"))
            throw FetchException(symbol, desc)
        }
        val results = chart.optJSONArray("result") ?: throw FetchException(symbol, "no result")
        if (results.length() == 0) throw FetchException(symbol, "empty result")
        val r0 = results.getJSONObject(0)
        val timestamps = r0.optJSONArray("timestamp") ?: return emptyList()
        val indicators = r0.optJSONObject("indicators") ?: return emptyList()
        val quoteArr = indicators.optJSONArray("quote") ?: return emptyList()
        if (quoteArr.length() == 0) return emptyList()
        val q0 = quoteArr.getJSONObject(0)
        val closes = q0.optJSONArray("close") ?: return emptyList()

        val n = minOf(timestamps.length(), closes.length())
        val out = ArrayList<DailyBar>(n)
        for (i in 0 until n) {
            if (closes.isNull(i)) continue
            val ts = timestamps.getLong(i)
            val close = closes.getDouble(i)
            if (close <= 0.0 || close.isNaN()) continue
            val date = Instant.ofEpochSecond(ts).atZone(ZoneOffset.UTC).toLocalDate().toString()
            out.add(DailyBar(date, close))
        }
        return out
    }
}
