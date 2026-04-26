package com.vix.stockcorr.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.vix.stockcorr.R
import kotlin.math.abs
import kotlin.math.roundToInt

class CorrelationAdapter(
    private var items: List<StockCorrelation> = emptyList(),
    private val onClick: (StockCorrelation) -> Unit = {}
) : RecyclerView.Adapter<CorrelationAdapter.VH>() {

    private var selectedSymbol: String? = null

    fun submit(list: List<StockCorrelation>) {
        items = list
        notifyDataSetChanged()
    }

    fun selected(): String? = selectedSymbol

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_correlation, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    override fun getItemCount() = items.size

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val symbol: TextView = itemView.findViewById(R.id.symbol)
        private val beta: TextView = itemView.findViewById(R.id.beta)
        private val corr: TextView = itemView.findViewById(R.id.correlation)
        private val bar: ProgressBar = itemView.findViewById(R.id.bar)

        fun bind(item: StockCorrelation) {
            symbol.text = "${item.symbol} · ${item.name}"
            beta.text = "β=${"%.2f".format(item.beta)}  n=${item.sampleSize}"
            corr.text = "%.3f".format(item.correlation)
            corr.setTextColor(if (item.correlation >= 0) Color.parseColor("#3FB950") else Color.parseColor("#F85149"))
            bar.progress = (abs(item.correlation) * 100).roundToInt().coerceIn(0, 100)
            itemView.alpha = if (selectedSymbol == null || selectedSymbol == item.symbol) 1f else 0.55f
            itemView.setOnClickListener {
                selectedSymbol = if (selectedSymbol == item.symbol) null else item.symbol
                onClick(item)
                notifyDataSetChanged()
            }
        }
    }
}
