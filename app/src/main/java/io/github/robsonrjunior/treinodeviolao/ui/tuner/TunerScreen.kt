package io.github.robsonrjunior.treinodeviolao.ui.tuner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.TuningReading
import io.github.robsonrjunior.treinodeviolao.music.TuningSession
import io.github.robsonrjunior.treinodeviolao.music.TuningStatus
import io.github.robsonrjunior.treinodeviolao.ui.ListeningState
import io.github.robsonrjunior.treinodeviolao.ui.components.ListeningPanel
import io.github.robsonrjunior.treinodeviolao.ui.components.noteName
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private const val RINGING_LEVEL = 0.002f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(
    session: TuningSession,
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TunerDial(
                reading = session.reading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            )
            Reading(session)
            GuitarHeadstock(
                session = session,
                isStringRinging = listeningState.isListening &&
                    session.reading != null &&
                    listeningState.level > RINGING_LEVEL,
                onStringSelected = onStringSelected
            )
            FilterChip(
                selected = session.selectedString == null,
                onClick = { onStringSelected(null) },
                label = { Text(stringResource(R.string.tuner_automatic)) }
            )
            ListeningPanel(listeningState, onStartListening, onStopListening)
        }
    }
}

@Composable
private fun Reading(session: TuningSession) {
    val reading = session.reading
    val activeString = session.activeString
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = activeString
                ?.let { noteName(PitchClass.fromMidi(GuitarTuning.openMidiNote(it))) }
                ?: "–",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = statusColor(reading?.status)
        )
        Text(
            text = reading?.let { statusText(it.status) } ?: stringResource(R.string.tuner_waiting),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = reading?.let { differenceText(it) } ?: stringResource(R.string.tuner_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun statusColor(status: TuningStatus?): Color = when (status) {
    null -> MaterialTheme.colorScheme.onSurface
    TuningStatus.IN_TUNE -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
}

@Composable
private fun statusText(status: TuningStatus): String = stringResource(
    when (status) {
        TuningStatus.TOO_LOW -> R.string.tuner_too_low
        TuningStatus.IN_TUNE -> R.string.tuner_in_tune
        TuningStatus.TOO_HIGH -> R.string.tuner_too_high
    }
)

@Composable
private fun differenceText(reading: TuningReading): String {
    val cents = abs(reading.cents.roundToInt())
    return when (reading.status) {
        TuningStatus.TOO_LOW -> stringResource(R.string.tuner_cents_below, cents)
        TuningStatus.IN_TUNE -> stringResource(R.string.tuner_string_number, reading.stringNumber)
        TuningStatus.TOO_HIGH -> stringResource(R.string.tuner_cents_above, cents)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun TunerScreenPreview() {
    TreinoDeViolaoTheme {
        TunerScreen(
            session = TuningSession(
                reading = TuningReading(stringNumber = 5, cents = -18f),
                tunedStrings = setOf(6)
            ),
            listeningState = ListeningState(isListening = true, level = 0.05f),
            onStringSelected = {},
            onStartListening = {},
            onStopListening = {},
            onBack = {}
        )
    }
}
