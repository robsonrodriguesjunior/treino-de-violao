package io.github.robsonrjunior.treinodeviolao.ui.microphonetest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.recognition.MicrophoneTest
import io.github.robsonrjunior.treinodeviolao.recognition.MicrophoneTestPhase
import io.github.robsonrjunior.treinodeviolao.ui.ListeningState
import io.github.robsonrjunior.treinodeviolao.ui.components.ChordDiagram
import io.github.robsonrjunior.treinodeviolao.ui.components.ListeningPanel
import io.github.robsonrjunior.treinodeviolao.ui.components.chordName
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MicrophoneTestScreen(
    state: MicrophoneTestUiState,
    listeningState: ListeningState,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    val isFinished = state.test.phase == MicrophoneTestPhase.FINISHED
    LaunchedEffect(isFinished) {
        if (isFinished) onStopListening()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.microphone_test_title)) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LinearProgressIndicator(
                progress = { state.test.progress },
                modifier = Modifier.fillMaxWidth()
            )
            state.test.target?.let { target ->
                Instructions(state.test, target)
                LastAttemptText(state.lastAttempt)
                ListeningPanel(listeningState, onStartListening, onStopListening)
                if (state.test.hasAttempts) {
                    OutlinedButton(onClick = onUndo, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.undo_attempt))
                    }
                }
            }
            if (state.test.hasAttempts) Results(state.test)
            if (isFinished) {
                Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.restart_test))
                }
            }
        }
    }
}

@Composable
private fun Instructions(test: MicrophoneTest, target: Chord) {
    val isCorrectPhase = test.phase == MicrophoneTestPhase.CORRECT_CHORDS
    Text(
        text = stringResource(
            if (isCorrectPhase) R.string.test_play_chord else R.string.test_play_wrong,
            chordName(target)
        ),
        style = MaterialTheme.typography.headlineSmall
    )
    Text(
        text = stringResource(R.string.test_attempt, test.attemptInPhase, test.attemptsInPhase),
        style = MaterialTheme.typography.bodyLarge
    )
    Text(
        text = stringResource(
            if (isCorrectPhase) R.string.test_correct_hint else R.string.test_wrong_hint
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    ChordDiagram(
        chord = target,
        highlightedStrings = emptySet(),
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    )
}

@Composable
private fun LastAttemptText(lastAttempt: LastAttempt?) {
    val text = when (lastAttempt) {
        null -> return
        LastAttempt.ACCEPTED -> R.string.attempt_accepted
        LastAttempt.REJECTED -> R.string.attempt_rejected
        LastAttempt.NOT_COUNTED -> R.string.attempt_not_counted
    }
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun Results(test: MicrophoneTest) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        if (test.phase == MicrophoneTestPhase.FINISHED) {
            Text(
                text = stringResource(
                    if (test.hasPassed) R.string.test_passed else R.string.test_failed
                ),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Text(
            text = stringResource(R.string.test_results),
            style = MaterialTheme.typography.titleMedium
        )
        test.recognizedPerChord.forEach { (chord, recognized) ->
            ResultRow(chord.symbol, recognized, MicrophoneTest.ATTEMPTS_PER_CHORD)
        }
        ResultRow(
            label = stringResource(R.string.test_total),
            value = test.recognizedTotal,
            total = test.chords.size * MicrophoneTest.ATTEMPTS_PER_CHORD
        )
        ResultRow(
            label = stringResource(R.string.test_wrongly_accepted),
            value = test.wronglyAcceptedTotal,
            total = MicrophoneTest.WRONG_ATTEMPTS
        )
    }
}

@Composable
private fun ResultRow(label: String, value: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Text(stringResource(R.string.test_score, value, total))
    }
}

@Preview(showBackground = true)
@Composable
private fun MicrophoneTestScreenPreview() {
    TreinoDeViolaoTheme {
        MicrophoneTestScreen(
            state = MicrophoneTestUiState(),
            listeningState = ListeningState(),
            onStartListening = {},
            onStopListening = {},
            onUndo = {},
            onRestart = {},
            onBack = {}
        )
    }
}
