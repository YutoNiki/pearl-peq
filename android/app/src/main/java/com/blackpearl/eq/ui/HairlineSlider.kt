package com.blackpearl.eq.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Precision 2dp hairline horizontal slider with a glowing circular indicator dot.
 * Matches the Top screen playback seek bar across EQ parameter sheets and DAC balance.
 */
@Composable
fun HairlineSlider(
    value: Float, // 0f..1f
    enabled: Boolean = true,
    bidirectional: Boolean = false,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val trackCol = MaterialTheme.colorScheme.outline
    val activeCol = MaterialTheme.colorScheme.primary
    val thumbCol = MaterialTheme.colorScheme.onPrimaryContainer
    val bgCol = MaterialTheme.colorScheme.background

    Canvas(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.35f)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onValueChange((offset.x / size.width).coerceIn(0f, 1f))
                    onValueChangeFinished()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { onValueChangeFinished() },
                    onDragCancel = { onValueChangeFinished() }
                ) { change, _ ->
                    change.consume()
                    onValueChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val pad = 6.dp.toPx()
        val usableW = (size.width - pad * 2).coerceAtLeast(1f)
        val midY = size.height / 2f
        val stroke = 2.dp.toPx()

        // Base hairline track
        drawLine(
            color = trackCol,
            start = Offset(pad, midY),
            end = Offset(pad + usableW, midY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        val x = pad + value.coerceIn(0f, 1f) * usableW
        if (bidirectional) {
            val cx = pad + usableW / 2f
            // Subtle center detent tick
            drawLine(
                color = trackCol,
                start = Offset(cx, midY - 4.dp.toPx()),
                end = Offset(cx, midY + 4.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = activeCol,
                start = Offset(cx, midY),
                end = Offset(x, midY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        } else if (x > pad) {
            drawLine(
                color = activeCol,
                start = Offset(pad, midY),
                end = Offset(x, midY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        if (enabled) {
            drawCircle(bgCol, radius = 7.dp.toPx(), center = Offset(x, midY))
            drawCircle(thumbCol, radius = 4.5.dp.toPx(), center = Offset(x, midY))
        }
    }
}
