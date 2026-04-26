package com.vix.stockcorr.data

object Symbols {
    /** Internal canonical symbol for the index. */
    const val INDEX_TICKER = "^SPX"
    const val INDEX_LABEL = "S&P 500"

    val TOP_SP500: List<Pair<String, String>> = listOf(
        "AAPL" to "Apple",
        "MSFT" to "Microsoft",
        "NVDA" to "NVIDIA",
        "AMZN" to "Amazon",
        "GOOGL" to "Alphabet A",
        "META" to "Meta Platforms",
        "TSLA" to "Tesla",
        "BRK-B" to "Berkshire Hathaway B",
        "AVGO" to "Broadcom",
        "JPM" to "JPMorgan Chase",
        "LLY" to "Eli Lilly",
        "V" to "Visa",
        "UNH" to "UnitedHealth",
        "XOM" to "Exxon Mobil",
        "MA" to "Mastercard",
        "JNJ" to "Johnson & Johnson",
        "PG" to "Procter & Gamble",
        "COST" to "Costco",
        "HD" to "Home Depot",
        "ABBV" to "AbbVie",
        "NFLX" to "Netflix",
        "BAC" to "Bank of America",
        "KO" to "Coca-Cola",
        "PEP" to "PepsiCo",
        "AMD" to "AMD",
        "MRK" to "Merck",
        "CVX" to "Chevron",
        "ADBE" to "Adobe",
        "CRM" to "Salesforce",
        "WMT" to "Walmart"
    )

    /** Convert canonical symbol → Yahoo Finance ticker. */
    fun yahooTicker(symbol: String): String = when (symbol) {
        "^SPX" -> "^GSPC"
        else -> symbol
    }
}
