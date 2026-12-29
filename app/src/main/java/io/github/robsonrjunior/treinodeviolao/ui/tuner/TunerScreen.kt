package io.github.robsonrjunior.treinodeviolao.ui.tuner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.TuningReading
import io.github.robsonrjunior.treinodeviolao.music.TuningStatus
import io.github.robsonrjunior.treinodeviolao.ui.ListeningState
import io.github.robsonrjunior.treinodeviolao.ui.components.ListeningPanel
import io.github.robsonrjunior.treinodeviolao.ui.components.noteName
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private const val METER_RANGE_CENTS = 50f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(
    state: TunerUiState,
    listeningState: ListeningState,
    onStringSelected: (Int?) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tuner_title)) },
                actions = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            StringSelector(state.selectedString, onStringSelected)
            Reading(state.reading)
            ListeningPanel(
                state = listeningState,
                onStart = onStartListening,
                onStop = onStopListening,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun StringSelector(selected: Int?, onSelected: (Int?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelected(null) },
                label = { Text(stringResource(R.string.tuner_automatic)) }
            )
        }
        items((GuitarTuning.STRING_COUNT downTo 1).toList()) { stringNumber ->
            FilterChip(
                selected = selected == stringNumber,
                onClick = { onSelected(stringNumber) },
                label = { Text(stringLabel(stringNumber)) }
            )
        }
    }
}

@Composable
private fun Reading(reading: TuningReading?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = reading?.let { stringLabel(it.stringNumber) } ?: stringResource(R.string.tuner_waiting),
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        TuningMeter(reading)
        Text(
            text = reading?.let { statusText(it) } ?: stringResource(R.string.tuner_hint),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        if (reading != null && reading.status != TuningStatus.IN_TUNE) {
            Text(
                text = stringResource(R.string.tuner_cents, abs(reading.cents.roundToInt())),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TuningMeter(reading: TuningReading?) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val centerColor = MaterialTheme.colorScheme.primary
    val needleColor = if (reading?.status == TuningStatus.IN_TUNE) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        val middle = size.height / 2
        val inset = 12.dp.toPx()
        val halfWidth = size.width / 2 - inset
        drawLine(
            color = trackColor,
            start = Offset(inset, middle),
            end = Offset(size.width - inset, middle),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = centerColor,
            start = Offset(size.width / 2, middle - 24.dp.toPx()),
            end = Offset(size.width / 2, middle + 24.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        if (reading != null) {
            val fraction = (reading.cents / METER_RANGE_CENTS).coerceIn(-1f, 1f)
            drawCircle(
                color = needleColor,
                radius = 12.dp.toPx(),
                center = Offset(size.width / 2 + halfWidth * fraction, middle)
            )
        }
    }
}

@Composable
private fun stringLabel(stringNumber: Int): String {
    val note = noteName(PitchClass.fromMidi(GuitarTuning.openMidiNote(stringNumber)))
    return stringResource(R.string.tuner_string, stringNumber, note)
}

@Composable
private fun statusText(reading: TuningReading): String = stringResource(
    when (reading.status) {
        TuningStatus.TOO_LOW -> R.string.tuner_too_low
        TuningStatus.IN_TUNE -> R.string.tuner_in_tune
        TuningStatus.TOO_HIGH -> R.string.tuner_too_high
    }
)

@Preview(showBackground = true)
@Composable
private fun TunerScreenPreview() {
    TreinoDeViolaoTheme {
        TunerScreen(
            state = TunerUiState(reading = TuningReading(stringNumber = 5, cents = -18f)),
            listeningState = ListeningState(isListening = true, level = 0.05f),
            onStringSelected = {},
            onStartListening = {},
            onStopListening = {},
            onBack = {}
        )
    }
}
