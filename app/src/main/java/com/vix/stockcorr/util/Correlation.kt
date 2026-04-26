package com.vix.stockcorr.util

import com.vix.stockcorr.data.DailyBar
import kotlin.math.sqrt

object Correlation {

    fun logReturns(bars: List<DailyBar>): List<Pair<String, Double>> {
        if (bars.size < 2) return emptyList()
        val out = ArrayList<Pair<String, Double>>(bars.size - 1)
        for (i in 1 until bars.size) {
            val prev = bars[i - 1].close
            val cur = bars[i].close
            if (prev > 0.0 && cur > 0.0) {
                out.add(bars[i].date to Math.log(cur / prev))
            }
        }
        return out
    }

    fun alignedReturns(
        a: List<Pair<String, Double>>,
        b: List<Pair<String, Double>>
    ): Pair<DoubleArray, DoubleArray> {
        val mb = HashMap<String, Double>(b.size)
        for ((d, v) in b) mb[d] = v
        val xs = ArrayList<Double>(a.size)
        val ys = ArrayList<Double>(a.size)
        for ((d, va) in a) {
            val vb = mb[d] ?: continue
            xs.add(va); ys.add(vb)
        }
        return xs.toDoubleArray() to ys.toDoubleArray()
    }

    fun pearson(x: DoubleArray, y: DoubleArray): Double {
        val n = minOf(x.size, y.size)
        if (n < 2) return Double.NaN
        var sx = 0.0; var sy = 0.0
        for (i in 0 until n) { sx += x[i]; sy += y[i] }
        val mx = sx / n; val my = sy / n
        var num = 0.0; var dx2 = 0.0; var dy2 = 0.0
        for (i in 0 until n) {
            val dx = x[i] - mx
            val dy = y[i] - my
            num += dx * dy
            dx2 += dx * dx
            dy2 += dy * dy
        }
        val den = sqrt(dx2 * dy2)
        return if (den == 0.0) Double.NaN else num / den
    }

    /** OLS slope of y on x — i.e. beta of stock (y) vs market (x). */
    fun beta(x: DoubleArray, y: DoubleArray): Double {
        val n = minOf(x.size, y.size)
        if (n < 2) return Double.NaN
        var sx = 0.0; var sy = 0.0
        for (i in 0 until n) { sx += x[i]; sy += y[i] }
        val mx = sx / n; val my = sy / n
        var cov = 0.0; var varx = 0.0
        for (i in 0 until n) {
            val dx = x[i] - mx
            val dy = y[i] - my
            cov += dx * dy
            varx += dx * dx
        }
        return if (varx == 0.0) Double.NaN else cov / varx
    }
}
