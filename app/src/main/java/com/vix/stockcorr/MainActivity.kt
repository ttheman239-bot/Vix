package com.vix.stockcorr

import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.vix.stockcorr.data.MarketDataClient
import com.vix.stockcorr.data.Symbols
import com.vix.stockcorr.databinding.ActivityMainBinding
import com.vix.stockcorr.ui.CorrelationAdapter
import com.vix.stockcorr.ui.CorrelationViewModel
import com.vix.stockcorr.ui.ScatterPlotView
import com.vix.stockcorr.ui.StockCorrelation
import com.vix.stockcorr.ui.UiState
import com.vix.stockcorr.util.Correlation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: CorrelationViewModel by viewModels()
    private val market = MarketDataClient()
    private lateinit var adapter: CorrelationAdapter
    private var lastReady: UiState.Ready? = null

    private val colorPositive = Color.parseColor("#3FB950")
    private val colorNegative = Color.parseColor("#F85149")
    private val colorAccent = Color.parseColor("#58A6FF")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = CorrelationAdapter(emptyList()) { item -> onItemClicked(item) }
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter

        binding.periodGroup.check(R.id.p90)
        binding.periodGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val days = when (checkedId) {
                R.id.p30 -> 30
                R.id.p180 -> 180
                else -> 90
            }
            vm.setPeriod(days)
        }

        binding.btnRefresh.setOnClickListener { vm.load() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect(::render)
            }
        }

        vm.setPeriod(90)
    }

    private fun onItemClicked(item: StockCorrelation) {
        if (adapter.selected() == null) {
            renderScatterOverview(lastReady?.items.orEmpty())
        } else {
            renderScatterFor(item)
        }
    }

    private fun render(state: UiState) {
        when (state) {
            is UiState.Idle -> binding.statusText.text = ""
            is UiState.Loading -> binding.statusText.text =
                "กำลังดึงข้อมูล ${state.progress}/${state.total}…"
            is UiState.Error -> {
                binding.statusText.text = "ผิดพลาด: ${state.message}"
                binding.scatterChart.clearData()
            }
            is UiState.Ready -> {
                lastReady = state
                adapter.submit(state.items)
                val base = "หุ้น ${state.items.size} ตัว · ช่วง ${state.period} วัน · เรียงตาม |corr|"
                binding.statusText.text = if (state.failed.isEmpty()) base
                else "$base · ดึงไม่ได้: ${state.failed.joinToString(",")}"
                renderScatterOverview(state.items)
            }
        }
    }

    private fun renderScatterOverview(items: List<StockCorrelation>) {
        if (items.isEmpty()) {
            binding.scatterChart.clearData()
            return
        }
        val pts = items.map { item ->
            ScatterPlotView.Point(
                x = item.beta.toFloat(),
                y = item.correlation.toFloat(),
                color = if (item.correlation >= 0) colorPositive else colorNegative,
                label = item.symbol
            )
        }
        binding.scatterChart.setData(
            pts = pts,
            xRange = -0.5f to 2.5f,
            yRange = -1f to 1f,
            title = "ภาพรวม: หุ้นทุกตัวบนแกน β × correlation",
            xLabel = "β (slope vs SPX)",
            yLabel = "correlation"
        )
    }

    private fun renderScatterFor(item: StockCorrelation) {
        val period = lastReady?.period ?: 90
        val range = when {
            period <= 30 -> "3mo"
            period <= 90 -> "6mo"
            else -> "1y"
        }
        lifecycleScope.launch {
            binding.statusText.text = "กำลังโหลด scatter ของ ${item.symbol}…"
            val (xs, ys) = withContext(Dispatchers.IO) {
                runCatching {
                    val idx = market.fetchDaily(Symbols.INDEX_TICKER, range).takeLast(period + 1)
                    val sto = market.fetchDaily(item.symbol, range).takeLast(period + 1)
                    val xr = Correlation.logReturns(idx)
                    val yr = Correlation.logReturns(sto)
                    Correlation.alignedReturns(xr, yr)
                }.getOrElse { DoubleArray(0) to DoubleArray(0) }
            }
            if (xs.isEmpty()) {
                binding.statusText.text = "ไม่พบข้อมูลสำหรับ ${item.symbol}"
                return@launch
            }
            var maxAbs = 0.0
            val pts = ArrayList<ScatterPlotView.Point>(xs.size)
            for (i in xs.indices) {
                pts.add(ScatterPlotView.Point(xs[i].toFloat(), ys[i].toFloat(), colorAccent))
                val a = maxOf(abs(xs[i]), abs(ys[i]))
                if (a > maxAbs) maxAbs = a
            }
            val pad = (maxAbs * 1.1f).toFloat().coerceAtLeast(0.01f)
            binding.scatterChart.setData(
                pts = pts,
                xRange = -pad to pad,
                yRange = -pad to pad,
                title = "${item.symbol} vs ^GSPC · r=${"%.3f".format(item.correlation)}  β=${"%.2f".format(item.beta)}  n=${item.sampleSize}",
                xLabel = "log return ^GSPC",
                yLabel = "log return ${item.symbol}"
            )
            binding.statusText.text =
                "เลือก ${item.symbol} · แตะตัวเดิมอีกครั้งเพื่อกลับมุมมองรวม"
        }
    }
}
