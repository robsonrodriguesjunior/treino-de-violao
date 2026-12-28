package io.github.robsonrjunior.treinodeviolao.ui.chords

import android.Manifest
import android.app.Application
import androidx.annotation.RequiresPermission
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.music.ChordQuality
import io.github.robsonrjunior.treinodeviolao.recognition.ChordEvaluator
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.recognition.ListenerEvent
import io.github.robsonrjunior.treinodeviolao.ui.ListeningSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ChordFilter(val matches: (Chord) -> Boolean) {
    ALL({ true }),
    MAJOR({ it.quality == ChordQuality.MAJOR }),
    MINOR({ it.quality == ChordQuality.MINOR }),
    SEVENTH({ it.quality == ChordQuality.SEVENTH }),
    BARRE({ it.barreFret != null })
}

sealed interface ChordFeedback {
    data class Evaluated(val result: ChordResult) : ChordFeedback
    data object TooQuiet : ChordFeedback
    data object Unclear : ChordFeedback
}

data class ChordUiState(
    val filter: ChordFilter = ChordFilter.ALL,
    val selectedChord: Chord = ChordLibrary.chords.first(),
    val feedback: ChordFeedback? = null,
    val correctStreak: Int = 0
) {
    val visibleChords: List<Chord> = ChordLibrary.chords.filter(filter.matches)
}

class ChordViewModel(application: Application) : AndroidViewModel(application) {
    private val evaluator = ChordEvaluator(ChordLibrary.chords)
    private val mutableState = MutableStateFlow(ChordUiState())
    private val session = ListeningSession(Microphone(application), viewModelScope, ::handleEvent)

    val state: StateFlow<ChordUiState> = mutableState.asStateFlow()
    val listeningState = session.state

    fun selectFilter(filter: ChordFilter) {
        mutableState.update { current ->
            val filtered = current.copy(filter = filter)
            if (current.selectedChord in filtered.visibleChords) {
                filtered
            } else {
                filtered.withChord(filtered.visibleChords.first())
            }
        }
    }

    fun selectChord(chord: Chord) {
        mutableState.update { it.withChord(chord) }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startListening() {
        mutableState.update { it.copy(feedback = null) }
        session.start()
    }

    fun stopListening() = session.stop()

    private fun ChordUiState.withChord(chord: Chord): ChordUiState =
        copy(selectedChord = chord, feedback = null, correctStreak = 0)

    private fun handleEvent(event: ListenerEvent) {
        mutableState.update { current ->
            when (event) {
                ListenerEvent.TooQuiet -> current.copy(feedback = ChordFeedback.TooQuiet)
                ListenerEvent.Unclear -> current.copy(feedback = ChordFeedback.Unclear)
                is ListenerEvent.Heard -> {
                    val result = evaluator.evaluate(current.selectedChord, event.strengths)
                    current.copy(
                        feedback = ChordFeedback.Evaluated(result),
                        correctStreak = if (result == ChordResult.Correct) current.correctStreak + 1 else 0
                    )
                }
            }
        }
    }
}
