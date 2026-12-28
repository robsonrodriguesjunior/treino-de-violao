package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.StringPosition

private const val VISIBLE_FRETS = 4

@Composable
fun ChordDiagram(
    chord: Chord,
    highlightedStrings: Set<Int>,
    modifier: Modifier = Modifier
) {
    val description = chord.positions.map { positionDescription(it) }.joinToString()
    val textMeasurer = rememberTextMeasurer()
    val colors = DiagramColors(
        line = MaterialTheme.colorScheme.outline,
        marker = MaterialTheme.colorScheme.onSurface,
        markerText = MaterialTheme.colorScheme.surface,
        highlight = MaterialTheme.colorScheme.error
    )
    val textStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val grid = DiagramGrid(size)
        drawGrid(grid, colors)
        chord.barreFret?.let { drawBarre(grid, chord, it, colors) }
        chord.positions.forEach { position ->
            val isHighlighted = position.stringNumber in highlightedStrings
            drawPosition(grid, position, isHighlighted, colors, textMeasurer, textStyle)
        }
    }
}

private class DiagramColors(
    val line: Color,
    val marker: Color,
    val markerText: Color,
    val highlight: Color
)

private class DiagramGrid(size: Size) {
    private val headerHeight = size.height * 0.16f
    val fretSpacing = (size.height - headerHeight) / (VISIBLE_FRETS + 0.1f)
    val stringSpacing = minOf(size.width / GuitarTuning.STRING_COUNT, fretSpacing * 1.1f)
    val left = (size.width - stringSpacing * (GuitarTuning.STRING_COUNT - 1)) / 2
    val right = left + stringSpacing * (GuitarTuning.STRING_COUNT - 1)
    val nut = headerHeight
    val bottom = nut + fretSpacing * VISIBLE_FRETS
    val markerRadius = minOf(stringSpacing, fretSpacing) * 0.38f

    fun xOf(stringNumber: Int): Float =
        left + stringSpacing * (GuitarTuning.STRING_COUNT - stringNumber)

    fun centerOf(stringNumber: Int, fret: Int): Offset =
        Offset(xOf(stringNumber), nut + fretSpacing * (fret - 0.5f))

    fun headerOf(stringNumber: Int): Offset = Offset(xOf(stringNumber), headerHeight * 0.45f)
}

private fun DrawScope.drawGrid(grid: DiagramGrid, colors: DiagramColors) {
    for (stringNumber in 1..GuitarTuning.STRING_COUNT) {
        val x = grid.xOf(stringNumber)
        drawLine(colors.line, Offset(x, grid.nut), Offset(x, grid.bottom), 1.5.dp.toPx())
    }
    for (fret in 1..VISIBLE_FRETS) {
        val y = grid.nut + grid.fretSpacing * fret
        drawLine(colors.line, Offset(grid.left, y), Offset(grid.right, y), 1.5.dp.toPx())
    }
    drawLine(
        color = colors.marker,
        start = Offset(grid.left, grid.nut),
        end = Offset(grid.right, grid.nut),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBarre(
    grid: DiagramGrid,
    chord: Chord,
    fret: Int,
    colors: DiagramColors
) {
    val strings = chord.positions.filter { it.finger == 1 && it.fret == fret }.map { it.stringNumber }
    val start = grid.centerOf(strings.max(), fret)
    val end = grid.centerOf(strings.min(), fret)
    val radius = grid.markerRadius
    drawRoundRect(
        color = colors.marker,
        topLeft = Offset(start.x - radius, start.y - radius),
        size = Size(end.x - start.x + 2 * radius, 2 * radius),
        cornerRadius = CornerRadius(radius)
    )
}

private fun DrawScope.drawPosition(
    grid: DiagramGrid,
    position: StringPosition,
    isHighlighted: Boolean,
    colors: DiagramColors,
    textMeasurer: TextMeasurer,
    textStyle: TextStyle
) {
    val fret = position.fret
    val isFretted = fret != null && fret > 0
    val center = if (fret != null && isFretted) {
        grid.centerOf(position.stringNumber, fret)
    } else {
        grid.headerOf(position.stringNumber)
    }
    val label = when {
        fret == null -> "×"
        isFretted -> position.finger?.toString().orEmpty()
        else -> "○"
    }
    val labelColor = if (isFretted) colors.markerText else colors.marker
    if (isFretted) drawCircle(colors.marker, grid.markerRadius, center)
    val layout = textMeasurer.measure(label, textStyle)
    drawText(
        textLayoutResult = layout,
        color = labelColor,
        topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f)
    )
    if (isHighlighted) {
        drawCircle(
            color = colors.highlight,
            radius = grid.markerRadius * if (isFretted) 1.25f else 0.85f,
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}
