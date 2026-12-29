package io.github.robsonrjunior.treinodeviolao.ui.songs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.song.Bar
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongLevel
import io.github.robsonrjunior.treinodeviolao.song.SongPosition
import io.github.robsonrjunior.treinodeviolao.song.StrumPattern
import io.github.robsonrjunior.treinodeviolao.song.Stroke
import io.github.robsonrjunior.treinodeviolao.ui.components.ChordDiagram
import io.github.robsonrjunior.treinodeviolao.ui.components.KeepScreenOn
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme
import kotlin.math.min
import kotlin.math.roundToInt

private const val SLOWEST_SPEED = 0.5f
private const val SPEED_STEPS = 4
private const val MAX_VISIBLE_PHRASES = 3
private val BAR_HEIGHT = 56.dp
private val BAR_SPACING = 8.dp

class SongActions(
    val onPlay: () -> Unit,
    val onPause: () -> Unit,
    val onReturnToStart: () -> Unit,
    val onSpeedChanged: (Float) -> Unit,
    val onPhraseSelected: (Int?) -> Unit,
    val onGuitarChanged: (Boolean) -> Unit,
    val onClickChanged: (Boolean) -> Unit,
    val onBack: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongScreen(state: SongPlaybackState, actions: SongActions) {
    val song = state.song
    KeepScreenOn(isEnabled = state.isPlaying)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    TextButton(onClick = actions.onBack) { Text(stringResource(R.string.back)) }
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
            Text(
                text = stringResource(
                    R.string.song_position,
                    song.pattern.beatsPerBar,
                    (song.beatsPerMinute * state.settings.speed).roundToInt(),
                    state.currentBar + 1,
                    song.bars.size
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            if (song.startsBeforeFirstBar) {
                Text(
                    text = stringResource(R.string.starts_before_first_bar),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ChordTimeline(state)
            BeatRow(song.pattern, state.position)
            StrokeRow(song.pattern, state.position)
            ChordPreview(state)
            PlaybackButtons(state, actions)
            PhraseSelector(state, actions.onPhraseSelected)
            SpeedSelector(state.settings.speed, actions.onSpeedChanged)
            SwitchRow(
                text = stringResource(R.string.guitar_sound),
                isChecked = state.settings.isGuitarOn,
                onCheckedChange = actions.onGuitarChanged
            )
            SwitchRow(
                text = stringResource(R.string.metronome_sound),
                isChecked = state.settings.isClickOn,
                onCheckedChange = actions.onClickChanged
            )
        }
    }
}

@Composable
private fun ChordTimeline(state: SongPlaybackState) {
    val song = state.song
    val currentPhrase = song.phrases.indices.first { state.currentBar in song.barsOfPhrase(it) }
    val visibleRows = min(song.phrases.size, MAX_VISIBLE_PHRASES)
    val listState = rememberLazyListState()
    LaunchedEffect(currentPhrase) {
        listState.animateScrollToItem(currentPhrase)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.height(BAR_HEIGHT * visibleRows + BAR_SPACING * (visibleRows - 1)),
        verticalArrangement = Arrangement.spacedBy(BAR_SPACING)
    ) {
        items(song.phrases.indices.toList()) { phraseIndex ->
            PhraseRow(song, phraseIndex, state.currentBar)
        }
    }
}

@Composable
private fun PhraseRow(song: Song, phraseIndex: Int, currentBar: Int) {
    val phrase = song.phrases[phraseIndex]
    val firstBar = song.barsOfPhrase(phraseIndex).first
    val emptyCells = song.phrases.maxOf { it.size } - phrase.size
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BAR_SPACING)
    ) {
        phrase.forEachIndexed { index, bar ->
            BarCell(bar, isCurrent = firstBar + index == currentBar)
        }
        repeat(emptyCells) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun RowScope.BarCell(bar: Bar, isCurrent: Boolean) {
    HighlightCell(
        isHighlighted = isCurrent,
        modifier = Modifier
            .weight(1f)
            .height(BAR_HEIGHT)
    ) {
        Text(
            text = bar.chords.joinToString(" ") { it.symbol },
            style = if (bar.chords.size == 1) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleMedium
            },
            maxLines = 1
        )
    }
}

@Composable
private fun BeatRow(pattern: StrumPattern, position: SongPosition?) {
    val currentBeat = position?.let { it.slot / pattern.slotsPerBeat }
    LabeledRow(stringResource(R.string.beat_label)) {
        for (beat in 0 until pattern.beatsPerBar) {
            HighlightCell(
                isHighlighted = beat == currentBeat,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Text((beat + 1).toString(), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun StrokeRow(pattern: StrumPattern, position: SongPosition?) {
    val currentSlot = position?.takeUnless { it.isCountIn }?.slot
    LabeledRow(stringResource(R.string.strum_label)) {
        pattern.strokes.forEachIndexed { slot, stroke ->
            val description = stringResource(strokeDescription(stroke))
            HighlightCell(
                isHighlighted = slot == currentSlot,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .semantics { contentDescription = description }
            ) {
                Text(strokeSymbol(stroke), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun LabeledRow(label: String, content: @Composable RowScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

@Composable
private fun HighlightCell(
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = if (isHighlighted) colors.primaryContainer else colors.surface,
        contentColor = if (isHighlighted) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) colors.primary else colors.outlineVariant
        )
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun ChordPreview(state: SongPlaybackState) {
    val slot = state.position?.takeUnless { it.isCountIn }?.slot ?: 0
    val chord = state.song.chordAt(state.currentBar, slot)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ChordDiagram(
            chord = chord,
            highlightedStrings = emptySet(),
            modifier = Modifier
                .weight(1f)
                .height(160.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = chord.symbol, style = MaterialTheme.typography.displaySmall)
            Text(
                text = nextChangeText(state),
                style = MaterialTheme.typography.bodyLarge,
                minLines = 2
            )
        }
    }
}

@Composable
private fun nextChangeText(state: SongPlaybackState): String {
    if (state.position == null) return ""
    val change = state.nextChange ?: return stringResource(R.string.no_more_changes)
    val text = if (state.position.isCountIn) R.plurals.starts_in_beats else R.plurals.next_chord_in_beats
    return pluralStringResource(text, change.beatsAway, change.chord.symbol, change.beatsAway)
}

@Composable
private fun PlaybackButtons(state: SongPlaybackState, actions: SongActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = if (state.isPlaying) actions.onPause else actions.onPlay,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(if (state.isPlaying) R.string.pause else R.string.play))
        }
        if (!state.isPlaying && state.startBar != state.playedBars.first) {
            OutlinedButton(onClick = actions.onReturnToStart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.return_to_start))
            }
        }
    }
}

@Composable
private fun PhraseSelector(state: SongPlaybackState, onSelected: (Int?) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.repeat_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = state.settings.repeatedPhrase == null,
                    onClick = { onSelected(null) },
                    label = { Text(stringResource(R.string.repeat_nothing)) }
                )
            }
            items(state.song.phrases.indices.toList()) { phraseIndex ->
                FilterChip(
                    selected = state.settings.repeatedPhrase == phraseIndex,
                    onClick = { onSelected(phraseIndex) },
                    label = { Text(stringResource(R.string.repeat_phrase, phraseIndex + 1)) }
                )
            }
        }
    }
}

@Composable
private fun SpeedSelector(speed: Float, onSpeedChanged: (Float) -> Unit) {
    val text = stringResource(R.string.speed, (speed * 100).roundToInt())
    Column {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = speed,
            onValueChange = onSpeedChanged,
            valueRange = SLOWEST_SPEED..1f,
            steps = SPEED_STEPS,
            modifier = Modifier.semantics { contentDescription = text }
        )
    }
}

@Composable
private fun SwitchRow(text: String, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isChecked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
        Switch(checked = isChecked, onCheckedChange = null)
    }
}

private fun strokeSymbol(stroke: Stroke): String = when (stroke) {
    Stroke.DOWN -> "↓"
    Stroke.UP -> "↑"
    Stroke.REST -> "·"
}

private fun strokeDescription(stroke: Stroke): Int = when (stroke) {
    Stroke.DOWN -> R.string.stroke_down
    Stroke.UP -> R.string.stroke_up
    Stroke.REST -> R.string.stroke_rest
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun SongScreenPreview() {
    val (_, _, g, c, am) = ChordLibrary.starterChords
    TreinoDeViolaoTheme {
        SongScreen(
            state = SongPlaybackState(
                song = Song(
                    title = "Ode à Alegria",
                    origin = "Ludwig van Beethoven, 1824",
                    level = SongLevel.INTERMEDIATE,
                    beatsPerMinute = 80,
                    pattern = StrumPattern.FOUR_FULL,
                    phrases = List(2) { listOf(c, g, am, g).map { Bar(listOf(it)) } }
                ),
                isPlaying = true,
                position = SongPosition(barIndex = 1, slot = 2)
            ),
            actions = SongActions({}, {}, {}, {}, {}, {}, {}, {})
        )
    }
}
