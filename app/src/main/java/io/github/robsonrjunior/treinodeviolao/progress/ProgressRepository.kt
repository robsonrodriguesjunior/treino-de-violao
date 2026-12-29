package io.github.robsonrjunior.treinodeviolao.progress

import android.content.Context
import androidx.core.content.edit
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.song.Song
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProgressState(
    private val chords: Map<String, ChordProgress> = emptyMap(),
    private val bestResults: Map<String, Int> = emptyMap()
) {
    fun of(chord: Chord): ChordProgress = chords[chord.symbol] ?: ChordProgress()

    fun bestResultOf(song: Song): Int? = bestResults[song.title]

    fun with(chord: Chord, progress: ChordProgress): ProgressState =
        copy(chords = chords + (chord.symbol to progress))

    fun with(song: Song, bestResult: Int): ProgressState =
        copy(bestResults = bestResults + (song.title to bestResult))
}

class ProgressRepository(context: Context) {
    private val preferences = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    private val mutableState = MutableStateFlow(load())

    val state: StateFlow<ProgressState> = mutableState.asStateFlow()

    @Synchronized
    fun recordChord(chord: Chord, isCorrect: Boolean) {
        val progress = mutableState.value.of(chord).record(isCorrect, today())
        mutableState.value = mutableState.value.with(chord, progress)
        preferences.edit { putString(CHORD_PREFIX + chord.symbol, progress.serialize()) }
    }

    @Synchronized
    fun recordSong(song: Song, percent: Int): Boolean {
        val previousBest = mutableState.value.bestResultOf(song)
        if (previousBest != null && percent <= previousBest) return false
        mutableState.value = mutableState.value.with(song, percent)
        preferences.edit { putInt(SONG_PREFIX + song.title, percent) }
        return true
    }

    private fun load(): ProgressState {
        val entries = preferences.all
        return ProgressState(
            chords = entries.filterKeys { it.startsWith(CHORD_PREFIX) }
                .map { (key, value) ->
                    key.removePrefix(CHORD_PREFIX) to ChordProgress.deserialize(value.toString())
                }
                .toMap(),
            bestResults = entries.filterKeys { it.startsWith(SONG_PREFIX) }
                .mapNotNull { (key, value) -> (value as? Int)?.let { key.removePrefix(SONG_PREFIX) to it } }
                .toMap()
        )
    }

    companion object {
        private const val CHORD_PREFIX = "chord:"
        private const val SONG_PREFIX = "song:"

        fun today(): Long = LocalDate.now().toEpochDay()
    }
}
