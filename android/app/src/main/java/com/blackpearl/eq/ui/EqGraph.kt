package com.blackpearl.eq.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackpearl.eq.dsp.BiquadCalculator
import com.blackpearl.eq.dsp.EqBand
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

fun formatFreqShort(freqHz: Int): String =
    if (freqHz >= 1000) {
        val k = freqHz / 1000.0
        if (freqHz % 1000 == 0) "${freqHz / 1000}k" else "${"%.1f".format(k)}k"
    } else {
        freqHz.toString()
    }

fun formatGainShort(gainDb: Float): String {
    val rounded = if (abs(gainDb) < 0.05f) 0f else gainDb
    return if (rounded > 0f) "+%.1f".format(rounded) else "%.1f".format(rounded)
}

@Composable
fun EqResponseGraph(
    bands: List<EqBand>,
    selectedBand: Int,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val zeroColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    val labelTextSizePx = with(density) { 9.5.sp.toPx() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val topPad = 10.dp.toPx()
        val bottomPad = 18.dp.toPx()
        val graphH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val graphW = size.width

        fun freqToX(f: Double): Float = (log10(f / 20.0) / 3.0 * graphW).toFloat()
        fun dbToY(db: Double): Float =
            topPad + ((15.0 - db.coerceIn(-15.0, 15.0)) / 30.0 * graphH).toFloat()

        val textPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = labelColor.toArgb()
            textSize = labelTextSizePx
        }

        // Vertical log grid lines
        val freqTicks = listOf(20, 50, 100, 200, 500, 1000, 2000, 5000, 10000, 20000)
        textPaint.textAlign = android.graphics.Paint.Align.CENTER
        for (f in freqTicks) {
            val x = freqToX(f.toDouble())
            drawLine(gridColor, Offset(x, topPad), Offset(x, topPad + graphH), strokeWidth = 1.dp.toPx())
            if (f in 50..10000) {
                drawContext.canvas.nativeCanvas.drawText(
                    formatFreqShort(f),
                    x,
                    size.height - 3.dp.toPx(),
                    textPaint
                )
            }
        }

        // Horizontal dB grid lines
        textPaint.textAlign = android.graphics.Paint.Align.LEFT
        for (db in listOf(-12, -6, 6, 12)) {
            val y = dbToY(db.toDouble())
            drawLine(gridColor, Offset(0f, y), Offset(graphW, y), strokeWidth = 1.dp.toPx())
            val txt = if (db > 0) "+$db" else "$db"
            drawContext.canvas.nativeCanvas.drawText(txt, 3.dp.toPx(), y - 3.dp.toPx(), textPaint)
        }
        val zeroY = dbToY(0.0)
        drawLine(zeroColor, Offset(0f, zeroY), Offset(graphW, zeroY), strokeWidth = 1.dp.toPx())

        // Frequency response curve
        val steps = 160
        val curvePath = Path()
        val areaPath = Path()
        for (i in 0..steps) {
            val ratio = i.toDouble() / steps
            val f = 20.0 * 1000.0.pow(ratio)
            val x = (ratio * graphW).toFloat()
            val y = dbToY(BiquadCalculator.totalMagnitudeDb(bands, f))
            if (i == 0) {
                curvePath.moveTo(x, y)
                areaPath.moveTo(x, zeroY)
                areaPath.lineTo(x, y)
            } else {
                curvePath.lineTo(x, y)
                areaPath.lineTo(x, y)
            }
        }
        areaPath.lineTo(graphW, zeroY)
        areaPath.close()

        drawPath(
            areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                startY = topPad,
                endY = topPad + graphH
            )
        )
        drawPath(
            curvePath,
            color = accent,
            style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Band markers
        bands.forEachIndexed { idx, band ->
            val x = freqToX(band.freqHz.toDouble())
            val db = if (band.type.hasGain) band.gainDb.toDouble()
            else BiquadCalculator.totalMagnitudeDb(bands, band.freqHz.toDouble())
            val y = dbToY(db)
            val isSelected = idx == selectedBand
            val radius = if (isSelected) 5.dp.toPx() else 3.2.dp.toPx()
            drawCircle(
                color = if (isSelected) accent else surface,
                radius = radius,
                center = Offset(x, y)
            )
            drawCircle(
                color = if (isSelected) onAccent else accent,
                radius = radius,
                center = Offset(x, y),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }
}

@Composable
fun MiniEqCurve(
    bands: List<EqBand>,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val zeroColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        drawLine(zeroColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
        val steps = 56
        val path = Path()
        for (i in 0..steps) {
            val r = i.toDouble() / steps
            val f = 20.0 * 1000.0.pow(r)
            val db = BiquadCalculator.totalMagnitudeDb(bands, f).coerceIn(-12.0, 12.0)
            val x = (r * size.width).toFloat()
            val y = midY - (db / 12.0 * (size.height * 0.44)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            color = accent,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun FilterImpulseWave(
    kind: String,
    scale: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val axisColor = color.copy(alpha = 0.25f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val mid = h / 2f
        drawLine(axisColor, Offset(0f, mid), Offset(w, mid), strokeWidth = 1.dp.toPx())

        val path = Path()
        val samples = 64
        for (i in 0..samples) {
            val xNorm = i.toFloat() / samples * 64f
            val yNorm: Double = when (kind) {
                "nos" -> {
                    val t = (xNorm - 30.0) / 7.0
                    val t2 = (xNorm - 44.0) / 5.0
                    exp(-t * t) * 0.9 - 0.08 * exp(-t2 * t2)
                }
                "lin" -> {
                    val t = (xNorm - 32.0) / (2.2 * scale)
                    val sinc = if (abs(t) < 1e-6) 1.0 else sin(PI * t) / (PI * t)
                    sinc * exp(-abs(xNorm - 32.0) / (9.0 * scale))
                }
                else -> {
                    if (xNorm < 12f) {
                        val t = (xNorm - 12.0) / 3.0
                        exp(-(t * t))
                    } else {
                        val t = (xNorm - 12.0) / (2.2 * scale)
                        val sinc = if (abs(t) < 1e-6) 1.0 else sin(PI * t) / (PI * t)
                        sinc * exp(-(xNorm - 12.0) / (10.0 * scale))
                    }
                }
            }
            val px = i.toFloat() / samples * w
            val py = (mid - yNorm * (h * 0.42)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(
            path,
            color = color,
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
