package io.github.robsonrjunior.treinodeviolao.ui.tuner

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.TuningSession
import io.github.robsonrjunior.treinodeviolao.ui.components.noteName
import kotlin.math.PI
import kotlin.math.sin

private val LEFT_STRINGS = listOf(4, 5, 6)
private val RIGHT_STRINGS = listOf(3, 2, 1)
private val PEG_AREA_HEIGHT = 216.dp
private val NECK_HEIGHT = 64.dp
private val HEADSTOCK_WIDTH = 160.dp
private const val VIBRATION_STEPS = 24

@Composable
fun GuitarHeadstock(
    session: TuningSession,
    isStringRinging: Boolean,
    onStringSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(PEG_AREA_HEIGHT + NECK_HEIGHT),
        horizontalArrangement = Arrangement.Center
    ) {
        PegColumn(LEFT_STRINGS, session, onStringSelected)
        HeadstockDrawing(
            activeString = session.activeString,
            isStringRinging = isStringRinging,
            modifier = Modifier
                .width(HEADSTOCK_WIDTH)
                .fillMaxHeight()
        )
        PegColumn(RIGHT_STRINGS, session, onStringSelected)
    }
}

@Composable
private fun PegColumn(
    strings: List<Int>,
    session: TuningSession,
    onStringSelected: (Int?) -> Unit
) {
    Column(modifier = Modifier.height(PEG_AREA_HEIGHT)) {
        strings.forEach { stringNumber ->
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Peg(
                    stringNumber = stringNumber,
                    isActive = stringNumber == session.activeString,
                    isChosen = stringNumber == session.selectedString,
                    isTuned = stringNumber in session.tunedStrings,
                    onClick = {
                        onStringSelected(stringNumber.takeIf { it != session.selectedString })
                    }
                )
            }
        }
    }
}

@Composable
private fun Peg(
    stringNumber: Int,
    isActive: Boolean,
    isChosen: Boolean,
    isTuned: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val note = noteName(PitchClass.fromMidi(GuitarTuning.openMidiNote(stringNumber)))
    val description = stringResource(
        if (isTuned) R.string.tuner_peg_tuned else R.string.tuner_peg,
        stringNumber,
        note
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = when {
            isActive -> colors.primary
            isTuned -> colors.primaryContainer
            else -> colors.surfaceVariant
        },
        contentColor = when {
            isActive -> colors.onPrimary
            isTuned -> colors.onPrimaryContainer
            else -> colors.onSurfaceVariant
        },
        border = if (isChosen) BorderStroke(3.dp, colors.tertiary) else null,
        modifier = Modifier
            .size(64.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                selected = isChosen
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = note, style = MaterialTheme.typography.titleLarge)
            Text(
                text = if (isTuned) "✓" else stringResource(R.string.tuner_string_number, stringNumber),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun HeadstockDrawing(
    activeString: Int?,
    isStringRinging: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (isStringRinging) vibrationPhase() else 0f
    val colors = MaterialTheme.colorScheme
    val palette = HeadstockColors(
        wood = colors.tertiaryContainer,
        woodEdge = colors.tertiary,
        neck = colors.surfaceVariant,
        nut = colors.onSurface,
        metal = colors.outline,
        activeString = colors.primary
    )
    Canvas(modifier = modifier) {
        val headstock = HeadstockGeometry(size, PEG_AREA_HEIGHT.toPx(), 1.dp.toPx())
        drawWood(headstock, palette)
        for (stringNumber in GuitarTuning.STRING_COUNT downTo 1) {
            val isActive = stringNumber == activeString
            val vibration = if (isActive && isStringRinging) 3.dp.toPx() * sin(phase) else 0f
            drawString(headstock, stringNumber, isActive, vibration, palette)
        }
    }
}

@Composable
private fun vibrationPhase(): Float {
    val transition = rememberInfiniteTransition(label = "vibration")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    return phase
}

private class HeadstockColors(
    val wood: Color,
    val woodEdge: Color,
    val neck: Color,
    val nut: Color,
    val metal: Color,
    val activeString: Color
)

private class HeadstockGeometry(private val size: Size, private val pegAreaHeight: Float, private val dp: Float) {
    private val centerX = size.width / 2
    val nutY = pegAreaHeight + 12 * dp
    val nutHalfWidth = 36 * dp
    val postRadius = 7 * dp

    val outline = Path().apply {
        moveTo(centerX - nutHalfWidth, nutY)
        cubicTo(
            centerX - 38 * dp, nutY - 22 * dp,
            centerX - 58 * dp, nutY - 18 * dp,
            centerX - 58 * dp, nutY - 46 * dp
        )
        lineTo(centerX - 62 * dp, 18 * dp)
        quadraticTo(centerX - 62 * dp, 6 * dp, centerX - 48 * dp, 6 * dp)
        quadraticTo(centerX, -4 * dp, centerX + 48 * dp, 6 * dp)
        quadraticTo(centerX + 62 * dp, 6 * dp, centerX + 62 * dp, 18 * dp)
        lineTo(centerX + 58 * dp, nutY - 46 * dp)
        cubicTo(
            centerX + 58 * dp, nutY - 18 * dp,
            centerX + 38 * dp, nutY - 22 * dp,
            centerX + nutHalfWidth, nutY
        )
        close()
    }

    val neckTopLeft = Offset(centerX - nutHalfWidth, nutY)
    val neckSize = Size(2 * nutHalfWidth, size.height - nutY)

    fun postOf(stringNumber: Int): Offset {
        val isLeft = stringNumber in LEFT_STRINGS
        val row = (if (isLeft) LEFT_STRINGS else RIGHT_STRINGS).indexOf(stringNumber)
        val offset = 34 * dp
        return Offset(
            x = if (isLeft) centerX - offset else centerX + offset,
            y = pegAreaHeight * (2 * row + 1) / 6
        )
    }

    fun shaftEndOf(stringNumber: Int): Offset =
        Offset(if (stringNumber in LEFT_STRINGS) 0f else size.width, postOf(stringNumber).y)

    fun nutPointOf(stringNumber: Int): Offset = Offset(neckXOf(stringNumber), nutY)

    fun neckEndOf(stringNumber: Int): Offset = Offset(neckXOf(stringNumber), size.height)

    private fun neckXOf(stringNumber: Int): Float {
        val spacing = 2 * (nutHalfWidth - 7 * dp) / (GuitarTuning.STRING_COUNT - 1)
        return centerX + nutHalfWidth - 7 * dp - spacing * (stringNumber - 1)
    }
}

private fun DrawScope.drawWood(headstock: HeadstockGeometry, colors: HeadstockColors) {
    for (stringNumber in 1..GuitarTuning.STRING_COUNT) {
        drawLine(
            color = colors.metal,
            start = headstock.postOf(stringNumber),
            end = headstock.shaftEndOf(stringNumber),
            strokeWidth = 6.dp.toPx()
        )
    }
    drawRect(colors.neck, headstock.neckTopLeft, headstock.neckSize)
    drawPath(headstock.outline, colors.wood)
    drawPath(headstock.outline, colors.woodEdge, style = Stroke(width = 2.dp.toPx()))
    val nutHeight = 7.dp.toPx()
    drawRoundRect(
        color = colors.nut,
        topLeft = Offset(headstock.neckTopLeft.x - 2.dp.toPx(), headstock.nutY - nutHeight / 2),
        size = Size(headstock.neckSize.width + 4.dp.toPx(), nutHeight),
        cornerRadius = CornerRadius(nutHeight / 2)
    )
}

private fun DrawScope.drawString(
    headstock: HeadstockGeometry,
    stringNumber: Int,
    isActive: Boolean,
    vibration: Float,
    colors: HeadstockColors
) {
    val color = if (isActive) colors.activeString else colors.metal
    val gauge = (1f + 0.35f * (stringNumber - 1)).dp.toPx()
    val width = if (isActive) gauge + 2.dp.toPx() else gauge
    val post = headstock.postOf(stringNumber)
    val nut = headstock.nutPointOf(stringNumber)
    drawLine(color, post, nut, width, StrokeCap.Round)
    drawVibratingLine(nut, headstock.neckEndOf(stringNumber), vibration, color, width)
    drawCircle(color, headstock.postRadius, post)
    drawCircle(colors.wood, headstock.postRadius * 0.4f, post)
}

private fun DrawScope.drawVibratingLine(
    start: Offset,
    end: Offset,
    vibration: Float,
    color: Color,
    width: Float
) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        for (step in 1..VIBRATION_STEPS) {
            val fraction = step.toFloat() / VIBRATION_STEPS
            val shift = vibration * sin(fraction * PI.toFloat() / 2)
            lineTo(start.x + shift, start.y + (end.y - start.y) * fraction)
        }
    }
    drawPath(path, color, style = Stroke(width = width))
}
