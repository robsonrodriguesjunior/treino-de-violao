package io.github.robsonrjunior.treinodeviolao.ui.chords

import androidx.annotation.StringRes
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.progress.ChordStage
import io.github.robsonrjunior.treinodeviolao.progress.ProgressState
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.ui.ListeningState
import io.github.robsonrjunior.treinodeviolao.ui.components.ChordDiagram
import io.github.robsonrjunior.treinodeviolao.ui.components.ListeningPanel
import io.github.robsonrjunior.treinodeviolao.ui.components.chordName
import io.github.robsonrjunior.treinodeviolao.ui.components.chordProgressText
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordScreen(
    state: ChordUiState,
    progress: ProgressState,
    today: Long,
    listeningState: ListeningState,
    onFilterSelected: (ChordFilter) -> Unit,
    onChordSelected: (Chord) -> Unit,
    onModeSelected: (PracticeMode) -> Unit,
    onRestartStrings: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onOpenTuner: () -> Unit,
    onOpenMicrophoneTest: () -> Unit,
    onPlayChord: () -> Unit,
    bottomBar: @Composable () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.chords_title)) },
                actions = {
                    TextButton(onClick = onOpenTuner) {
                        Text(stringResource(R.string.open_tuner))
                    }
                    TextButton(onClick = onOpenMicrophoneTest) {
                        Text(stringResource(R.string.open_microphone_test))
                    }
                }
            )
        },
        bottomBar = bottomBar
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilterRow(state.filter, onFilterSelected)
            ChordRow(state.visibleChords, state.selectedChord, progress, onChordSelected)
            SelectedChord(state, onPlayChord)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModeSelector(state.mode, onModeSelected)
                FeedbackCard(state)
                Text(
                    text = chordProgressText(progress.of(state.selectedChord), today),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (state.stringPractice.finishedStrings.isNotEmpty()) {
                    OutlinedButton(onClick = onRestartStrings, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.restart_strings))
                    }
                }
                ListeningPanel(listeningState, onStartListening, onStopListening)
            }
        }
    }
}

@Composable
private fun FilterRow(selected: ChordFilter, onSelected: (ChordFilter) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ChordFilter.entries) { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelected(filter) },
                label = { Text(stringResource(filterLabel(filter))) }
            )
        }
    }
}

@Composable
private fun ChordRow(
    chords: List<Chord>,
    selected: Chord,
    progress: ProgressState,
    onSelected: (Chord) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(chords, key = { it.symbol }) { chord ->
            FilterChip(
                selected = chord == selected,
                onClick = { onSelected(chord) },
                label = { Text(chordLabel(chord, progress), style = MaterialTheme.typography.titleMedium) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSelector(selected: PracticeMode, onSelected: (PracticeMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        PracticeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, PracticeMode.entries.size)
            ) {
                Text(stringResource(modeLabel(mode)))
            }
        }
    }
}

@Composable
private fun SelectedChord(state: ChordUiState, onPlayChord: () -> Unit) {
    val chord = state.selectedChord
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = chord.symbol, style = MaterialTheme.typography.displaySmall)
        Text(
            text = chordName(chord),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onPlayChord) {
            Text(stringResource(if (state.isPlayingChord) R.string.playing_chord else R.string.play_chord))
        }
        ChordDiagram(
            chord = chord,
            highlightedStrings = stringsToCheck(state),
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(top = 8.dp)
        )
    }
}

private fun chordLabel(chord: Chord, progress: ProgressState): String =
    if (progress.of(chord).stage == ChordStage.MASTERED) "${chord.symbol} ✓" else chord.symbol

private fun stringsToCheck(state: ChordUiState): Set<Int> {
    if (state.mode == PracticeMode.STRING_BY_STRING) {
        return setOfNotNull(state.stringPractice.currentPosition?.stringNumber)
    }
    val result = (state.feedback as? ChordFeedback.Evaluated)?.result
    val positions = when (result) {
        is ChordResult.MissingNote -> result.positionsToCheck
        is ChordResult.ExtraNote -> result.positionsToCheck
        else -> emptyList()
    }
    return positions.map { it.stringNumber }.toSet()
}

@StringRes
private fun filterLabel(filter: ChordFilter): Int = when (filter) {
    ChordFilter.ALL -> R.string.filter_all
    ChordFilter.MAJOR -> R.string.filter_major
    ChordFilter.MINOR -> R.string.filter_minor
    ChordFilter.SEVENTH -> R.string.filter_seventh
    ChordFilter.BARRE -> R.string.filter_barre
}

@StringRes
private fun modeLabel(mode: PracticeMode): Int = when (mode) {
    PracticeMode.WHOLE_CHORD -> R.string.mode_whole_chord
    PracticeMode.STRING_BY_STRING -> R.string.mode_string_by_string
}

@Preview(showBackground = true)
@Composable
private fun ChordScreenPreview() {
    TreinoDeViolaoTheme {
        ChordScreen(
            state = ChordUiState(feedback = ChordFeedback.Evaluated(ChordResult.Correct)),
            progress = ProgressState(),
            today = 0,
            listeningState = ListeningState(isListening = true, level = 0.05f),
            onFilterSelected = {},
            onChordSelected = {},
            onModeSelected = {},
            onRestartStrings = {},
            onStartListening = {},
            onStopListening = {},
            onOpenTuner = {},
            onOpenMicrophoneTest = {},
            onPlayChord = {},
            bottomBar = {}
        )
    }
}
