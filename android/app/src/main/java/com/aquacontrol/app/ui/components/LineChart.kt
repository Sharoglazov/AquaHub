package com.aquacontrol.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Minimal line chart on a Canvas: an optional threshold band, a filled area and
 * the value line. Kept dependency-free so the app stays light; good enough for
 * the dashboard's per-metric history.
 */
@Composable
fun LineChart(
    values: List<Double>,
    positions: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    minThreshold: Double? = null,
    maxThreshold: Double? = null,
    height: androidx.compose.ui.unit.Dp = 140.dp,
) {
    if (values.size < 2) {
        Box(
            modifier
                .fillMaxWidth()
                .height(height)
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Недостаточно данных для графика",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val fillColor = lineColor.copy(alpha = 0.15f)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        val dataMin = values.min()
        val dataMax = values.max()
        // Include thresholds in the visible range so the band is meaningful.
        var lo = minOf(dataMin, minThreshold ?: dataMin, maxThreshold ?: dataMin)
        var hi = maxOf(dataMax, maxThreshold ?: dataMax, minThreshold ?: dataMax)
        if (hi - lo < 1e-6) { hi = lo + 1.0; lo -= 1.0 }
        val pad = (hi - lo) * 0.1
        lo -= pad; hi += pad
        val span = (hi - lo).toFloat()

        fun y(v: Double) = size.height - ((v - lo).toFloat() / span) * size.height
        fun x(i: Int) = size.width * positions[i].coerceIn(0f, 1f)

        // horizontal grid lines
        for (g in 0..4) {
            val gy = size.height * g / 4
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }

        // threshold band
        if (minThreshold != null && maxThreshold != null) {
            val top = y(maxThreshold)
            val bottom = y(minThreshold)
            drawRect(bandColor, topLeft = Offset(0f, top),
                size = androidx.compose.ui.geometry.Size(size.width, (bottom - top)))
        }

        // filled area under the line
        val area = Path().apply {
            moveTo(x(0), size.height)
            lineTo(x(0), y(values[0]))
            values.forEachIndexed { i, v -> lineTo(x(i), y(v)) }
            lineTo(x(values.size - 1), size.height)
            close()
        }
        drawPath(area, fillColor)

        // value line
        val line = Path().apply {
            moveTo(x(0), y(values[0]))
            values.forEachIndexed { i, v -> lineTo(x(i), y(v)) }
        }
        drawPath(line, lineColor, style = Stroke(width = 3f))
    }
}
