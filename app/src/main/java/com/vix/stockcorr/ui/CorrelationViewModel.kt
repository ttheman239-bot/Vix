package com.vix.stockcorr.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vix.stockcorr.data.DailyBar
import com.vix.stockcorr.data.StooqClient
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
    data class Ready(val period: Int, val items: List<StockCorrelation>) : UiState
    data class Error(val message: String) : UiState
}

class CorrelationViewModel : ViewModel() {

    private val client = StooqClient()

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

                val indexBars = withContext(Dispatchers.IO) { client.fetchDaily(Symbols.INDEX_TICKER) }
                if (indexBars.isEmpty()) {
                    _state.value = UiState.Error("ดึงข้อมูล S&P 500 ไม่สำเร็จ")
                    return@launch
                }
                _state.value = UiState.Loading(1, total)

                val indexTrim = indexBars.takeLast(period + 1)
                val indexRet = Correlation.logReturns(indexTrim)

                val results = withContext(Dispatchers.IO) {
                    val deferred = all.map { (sym, name) ->
                        async {
                            val bars = client.fetchDaily(sym)
                            val trimmed = bars.takeLast(period + 1)
                            val ret = Correlation.logReturns(trimmed)
                            val (x, y) = Correlation.alignedReturns(indexRet, ret)
                            val corr = Correlation.pearson(x, y)
                            val beta = Correlation.beta(x, y)
                            StockCorrelation(sym, name, corr, beta, x.size)
                        }
                    }
                    deferred.awaitAll()
                }

                val sorted = results
                    .filter { !it.correlation.isNaN() }
                    .sortedByDescending { kotlin.math.abs(it.correlation) }

                _state.value = UiState.Ready(period, sorted)
            } catch (t: Throwable) {
                _state.value = UiState.Error(t.message ?: "เกิดข้อผิดพลาด")
            }
        }
    }
}
