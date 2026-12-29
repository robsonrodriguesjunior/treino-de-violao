package io.github.robsonrjunior.treinodeviolao.ui.tuner

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.music.TuningReading
import io.github.robsonrjunior.treinodeviolao.music.TuningStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val DIAL_RANGE_CENTS = 50
private const val DEGREES_PER_CENT = 1.2f
private const val CENTS_PER_TICK = 5
private const val CENTS_PER_LONG_TICK = 25
private const val STRAIGHT_UP_DEGREES = -90f

@Composable
fun TunerDial(reading: TuningReading?, modifier: Modifier = Modifier) {
    val cents = reading?.cents?.coerceIn(-DIAL_RANGE_CENTS.toFloat(), DIAL_RANGE_CENTS.toFloat())
    val needleCents by animateFloatAsState(
        targetValue = cents ?: -DIAL_RANGE_CENTS.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "needle"
    )
    val colors = MaterialTheme.colorScheme
    val needleColor = when (reading?.status) {
        null -> colors.outlineVariant
        TuningStatus.IN_TUNE -> colors.primary
        else -> colors.tertiary
    }
    Canvas(modifier = modifier) {
        val dial = DialGeometry(size, margin = 12.dp.toPx())
        drawScale(dial, colors.outlineVariant, colors.primary, colors.onSurfaceVariant)
        drawNeedle(dial, needleCents, needleColor)
    }
}

private class DialGeometry(size: Size, margin: Float) {
    val center = Offset(size.width / 2, size.height - margin)
    val radius = min(size.height - 2 * margin, size.width / 2 / sin(60 * PI.toFloat() / 180) - margin)

    fun pointAt(cents: Float, distance: Float): Offset {
        val angle = cents * DEGREES_PER_CENT * PI.toFloat() / 180
        return Offset(center.x + distance * sin(angle), center.y - distance * cos(angle))
    }
}

private fun DrawScope.drawScale(
    dial: DialGeometry,
    trackColor: Color,
    inTuneColor: Color,
    tickColor: Color
) {
    drawCentsArc(dial, DIAL_RANGE_CENTS.toFloat(), trackColor)
    drawCentsArc(dial, TuningReading.TOLERANCE_CENTS, inTuneColor)
    for (cents in -DIAL_RANGE_CENTS..DIAL_RANGE_CENTS step CENTS_PER_TICK) {
        val isLong = cents % CENTS_PER_LONG_TICK == 0
        val length = if (isLong) 18.dp.toPx() else 10.dp.toPx()
        val outer = dial.radius - 12.dp.toPx()
        drawLine(
            color = if (cents == 0) inTuneColor else tickColor,
            start = dial.pointAt(cents.toFloat(), outer),
            end = dial.pointAt(cents.toFloat(), outer - length),
            strokeWidth = if (isLong) 3.dp.toPx() else 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCentsArc(dial: DialGeometry, cents: Float, color: Color) {
    val sweep = 2 * cents * DEGREES_PER_CENT
    drawArc(
        color = color,
        startAngle = STRAIGHT_UP_DEGREES - sweep / 2,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(dial.center.x - dial.radius, dial.center.y - dial.radius),
        size = Size(2 * dial.radius, 2 * dial.radius),
        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawNeedle(dial: DialGeometry, cents: Float, color: Color) {
    drawLine(
        color = color,
        start = dial.center,
        end = dial.pointAt(cents, dial.radius - 22.dp.toPx()),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(color = color, radius = 9.dp.toPx(), center = dial.center)
}
