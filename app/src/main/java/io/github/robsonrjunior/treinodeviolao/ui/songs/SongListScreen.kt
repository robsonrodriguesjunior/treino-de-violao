package io.github.robsonrjunior.treinodeviolao.ui.songs

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.progress.ChordStage
import io.github.robsonrjunior.treinodeviolao.progress.ProgressState
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongLevel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongListScreen(
    songs: List<Song>,
    progress: ProgressState,
    onSongSelected: (Song) -> Unit,
    onTrainChord: (Chord) -> Unit,
    bottomBar: @Composable () -> Unit
) {
    var selectedLevel by rememberSaveable { mutableStateOf<SongLevel?>(null) }
    val visibleLevels = SongLevel.entries.filter { selectedLevel == null || it == selectedLevel }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.songs_title)) }) },
        bottomBar = bottomBar
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            LevelFilter(selectedLevel, onSelected = { selectedLevel = it })
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                visibleLevels.forEach { level ->
                    item(key = level) { LevelHeader(level) }
                    items(songs.filter { it.level == level }, key = { it.title }) { song ->
                        SongCard(song, progress, onClick = { onSongSelected(song) }, onTrainChord = onTrainChord)
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelFilter(selected: SongLevel?, onSelected: (SongLevel?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(listOf(null) + SongLevel.entries) { level ->
            FilterChip(
                selected = level == selected,
                onClick = { onSelected(level) },
                label = { Text(stringResource(level?.let(::levelName) ?: R.string.level_all)) }
            )
        }
    }
}

@Composable
private fun LevelHeader(level: SongLevel) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = stringResource(levelName(level)),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(levelDescription(level)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SongCard(
    song: Song,
    progress: ProgressState,
    onClick: () -> Unit,
    onTrainChord: (Chord) -> Unit
) {
    val chordsToTrain = song.chords.filter { progress.of(it).stage != ChordStage.MASTERED }
    val bestResult = progress.bestResultOf(song)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = song.title, style = MaterialTheme.typography.titleLarge)
            Text(text = song.origin, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(
                    R.string.song_summary,
                    song.chords.joinToString { it.symbol },
                    song.pattern.beatsPerBar,
                    song.beatsPerMinute
                ),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = pluralStringResource(
                    R.plurals.mastered_chords,
                    song.chords.size,
                    song.chords.size - chordsToTrain.size,
                    song.chords.size
                ),
                style = MaterialTheme.typography.bodySmall
            )
            if (bestResult != null) {
                Text(
                    text = stringResource(R.string.best_result, bestResult),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            chordsToTrain.firstOrNull()?.let { chord ->
                TextButton(onClick = { onTrainChord(chord) }) {
                    Text(stringResource(R.string.train_chord, chord.symbol))
                }
            }
        }
    }
}

@StringRes
private fun levelName(level: SongLevel): Int = when (level) {
    SongLevel.EASY -> R.string.level_easy
    SongLevel.INTERMEDIATE -> R.string.level_intermediate
    SongLevel.ADVANCED -> R.string.level_advanced
}

@StringRes
private fun levelDescription(level: SongLevel): Int = when (level) {
    SongLevel.EASY -> R.string.level_easy_description
    SongLevel.INTERMEDIATE -> R.string.level_intermediate_description
    SongLevel.ADVANCED -> R.string.level_advanced_description
}
