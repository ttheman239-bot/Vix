package com.vix.stockcorr.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class DailyBar(val date: String, val close: Double)

class StooqClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun fetchDaily(symbol: String): List<DailyBar> {
        val ticker = Symbols.stooqTicker(symbol)
        val url = "https://stooq.com/q/d/l/?s=$ticker&i=d"
        val req = Request.Builder().url(url).header("User-Agent", "VixStockCorr/1.0").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            return parseCsv(body)
        }
    }

    private fun parseCsv(csv: String): List<DailyBar> {
        if (csv.isBlank() || csv.startsWith("No data")) return emptyList()
        val lines = csv.lineSequence().toList()
        if (lines.size < 2) return emptyList()
        val header = lines.first().split(',')
        val dateIdx = header.indexOfFirst { it.equals("Date", true) }
        val closeIdx = header.indexOfFirst { it.equals("Close", true) }
        if (dateIdx < 0 || closeIdx < 0) return emptyList()
        val out = ArrayList<DailyBar>(lines.size)
        for (i in 1 until lines.size) {
            val line = lines[i]
            if (line.isBlank()) continue
            val cols = line.split(',')
            if (cols.size <= maxOf(dateIdx, closeIdx)) continue
            val date = cols[dateIdx]
            val close = cols[closeIdx].toDoubleOrNull() ?: continue
            out.add(DailyBar(date, close))
        }
        return out
    }
}
