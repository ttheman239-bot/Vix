package com.vix.stockcorr

import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.ScatterData
import com.github.mikephil.charting.data.ScatterDataSet
import com.github.mikephil.charting.interfaces.datasets.IScatterDataSet
import com.vix.stockcorr.data.MarketDataClient
import com.vix.stockcorr.data.Symbols
import com.vix.stockcorr.databinding.ActivityMainBinding
import com.vix.stockcorr.ui.CorrelationAdapter
import com.vix.stockcorr.ui.CorrelationViewModel
import com.vix.stockcorr.ui.StockCorrelation
import com.vix.stockcorr.ui.UiState
import com.vix.stockcorr.util.Correlation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: CorrelationViewModel by viewModels()
    private val market = MarketDataClient()
    private lateinit var adapter: CorrelationAdapter
    private var lastReady: UiState.Ready? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = CorrelationAdapter(emptyList()) { item -> onItemClicked(item) }
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter

        setupChart()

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

    private fun setupChart() {
        binding.scatterChart.apply {
            description.isEnabled = false
            setNoDataText("ยังไม่มีข้อมูล")
            setNoDataTextColor(Color.parseColor("#8B949E"))
            setBackgroundColor(Color.TRANSPARENT)
            setDrawGridBackground(false)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.textColor = Color.parseColor("#8B949E")
            xAxis.gridColor = Color.parseColor("#30363D")
            axisLeft.textColor = Color.parseColor("#8B949E")
            axisLeft.gridColor = Color.parseColor("#30363D")
            axisRight.isEnabled = false
            legend.textColor = Color.parseColor("#E6EDF3")
            legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
        }
    }

    private fun render(state: UiState) {
        when (state) {
            is UiState.Idle -> binding.statusText.text = ""
            is UiState.Loading -> binding.statusText.text =
                "กำลังดึงข้อมูล ${state.progress}/${state.total}…"
            is UiState.Error -> binding.statusText.text = "ผิดพลาด: ${state.message}"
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
            binding.scatterChart.clear()
            binding.scatterChart.invalidate()
            return
        }
        val pos = ArrayList<Entry>()
        val neg = ArrayList<Entry>()
        for (item in items) {
            val e = Entry(item.beta.toFloat(), item.correlation.toFloat(), item.symbol)
            if (item.correlation >= 0) pos.add(e) else neg.add(e)
        }
        val sets: MutableList<IScatterDataSet> = mutableListOf()
        if (pos.isNotEmpty()) sets.add(ScatterDataSet(pos, "Corr ≥ 0").apply {
            color = Color.parseColor("#3FB950")
            scatterShapeSize = 18f
            setDrawValues(false)
        })
        if (neg.isNotEmpty()) sets.add(ScatterDataSet(neg, "Corr < 0").apply {
            color = Color.parseColor("#F85149")
            scatterShapeSize = 18f
            setDrawValues(false)
        })
        binding.scatterChart.data = ScatterData(sets)
        binding.scatterChart.xAxis.apply {
            axisMinimum = -0.5f
            axisMaximum = 2.5f
        }
        binding.scatterChart.axisLeft.apply {
            axisMinimum = -1f
            axisMaximum = 1f
        }
        binding.scatterChart.description.text = "X: β (slope vs SPX), Y: correlation"
        binding.scatterChart.description.textColor = Color.parseColor("#8B949E")
        binding.scatterChart.description.isEnabled = true
        binding.scatterChart.invalidate()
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
            val entries = ArrayList<Entry>(xs.size)
            var maxAbs = 0.0
            for (i in xs.indices) {
                entries.add(Entry(xs[i].toFloat(), ys[i].toFloat()))
                val a = maxOf(kotlin.math.abs(xs[i]), kotlin.math.abs(ys[i]))
                if (a > maxAbs) maxAbs = a
            }
            val ds = ScatterDataSet(entries, "${item.symbol} vs ^SPX (log returns)").apply {
                color = Color.parseColor("#58A6FF")
                scatterShapeSize = 14f
                setDrawValues(false)
            }
            binding.scatterChart.data = ScatterData(ds)
            val pad = (maxAbs * 1.1f).toFloat().coerceAtLeast(0.01f)
            binding.scatterChart.xAxis.apply {
                axisMinimum = -pad
                axisMaximum = pad
            }
            binding.scatterChart.axisLeft.apply {
                axisMinimum = -pad
                axisMaximum = pad
            }
            binding.scatterChart.description.text =
                "${item.symbol}: r=${"%.3f".format(item.correlation)}  β=${"%.2f".format(item.beta)}  n=${item.sampleSize}"
            binding.scatterChart.description.isEnabled = true
            binding.scatterChart.description.textColor = Color.parseColor("#8B949E")
            binding.scatterChart.invalidate()
            binding.statusText.text =
                "เลือก ${item.symbol} · แตะตัวเดิมอีกครั้งเพื่อกลับมุมมองรวม"
        }
    }
}
