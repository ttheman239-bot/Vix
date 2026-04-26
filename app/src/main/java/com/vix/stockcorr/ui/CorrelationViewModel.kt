package com.vix.stockcorr.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vix.stockcorr.data.MarketDataClient
import com.vix.stockcorr.data.Symbols
import com.vix.stockcorr.util.Correlation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StockCorrelation(
    val symbol: String,
    val name: String,
    val correlation: Double,
    val beta: Double,
    val sampleSize: Int
)

sealed interface UiState {
    data object Idle : UiState
    data class Loading(val progress: Int, val total: Int) : UiState
    data class Ready(
        val period: Int,
        val items: List<StockCorrelation>,
        val failed: List<String>
    ) : UiState
    data class Error(val message: String) : UiState
}

class CorrelationViewModel : ViewModel() {

    private val client = MarketDataClient()

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var period: Int = 90

    fun setPeriod(days: Int) {
        period = days
        load()
    }

    fun load() {
        viewModelScope.launch {
            try {
                val all = Symbols.TOP_SP500
                val total = all.size + 1
                _state.value = UiState.Loading(0, total)

                val range = when {
                    period <= 30 -> "3mo"
                    period <= 90 -> "6mo"
                    else -> "1y"
                }

                val indexBars = withContext(Dispatchers.IO) {
                    client.fetchDaily(Symbols.INDEX_TICKER, range)
                }
                if (indexBars.size < 2) {
                    _state.value = UiState.Error("ดึงข้อมูล S&P 500 (^GSPC) ไม่สำเร็จ")
                    return@launch
                }
                _state.value = UiState.Loading(1, total)

                val indexTrim = indexBars.takeLast(period + 1)
                val indexRet = Correlation.logReturns(indexTrim)

                val results = withContext(Dispatchers.IO) {
                    val deferred = all.map { (sym, name) ->
                        async {
                            runCatching {
                                val bars = client.fetchDaily(sym, range).takeLast(period + 1)
                                val ret = Correlation.logReturns(bars)
                                val (x, y) = Correlation.alignedReturns(indexRet, ret)
                                val corr = Correlation.pearson(x, y)
                                val beta = Correlation.beta(x, y)
                                StockCorrelation(sym, name, corr, beta, x.size)
                            }.getOrElse {
                                StockCorrelation(sym, name, Double.NaN, Double.NaN, 0)
                            }
                        }
                    }
                    deferred.awaitAll()
                }

                val good = results
                    .filter { !it.correlation.isNaN() && it.sampleSize >= 5 }
                    .sortedByDescending { kotlin.math.abs(it.correlation) }
                val failed = results
                    .filter { it.correlation.isNaN() || it.sampleSize < 5 }
                    .map { it.symbol }

                if (good.isEmpty()) {
                    _state.value = UiState.Error("ไม่ได้ข้อมูลหุ้นเลย (network/หรือ Yahoo block)")
                } else {
                    _state.value = UiState.Ready(period, good, failed)
                }
            } catch (t: Throwable) {
                _state.value = UiState.Error(t.message ?: "เกิดข้อผิดพลาด")
            }
        }
    }
}
