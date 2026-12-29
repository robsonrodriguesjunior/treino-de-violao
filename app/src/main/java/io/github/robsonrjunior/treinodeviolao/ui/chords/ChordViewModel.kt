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
import io.github.robsonrjunior.treinodeviolao.playback.ChordSounds
import io.github.robsonrjunior.treinodeviolao.playback.SingleSound
import io.github.robsonrjunior.treinodeviolao.playback.Speaker
import io.github.robsonrjunior.treinodeviolao.playback.StrumDirection
import io.github.robsonrjunior.treinodeviolao.recognition.ChordEvaluator
import io.github.robsonrjunior.treinodeviolao.recognition.ChordListener
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.recognition.ListenerEvent
import io.github.robsonrjunior.treinodeviolao.recognition.StringEvent
import io.github.robsonrjunior.treinodeviolao.recognition.StringListener
import io.github.robsonrjunior.treinodeviolao.recognition.StringPractice
import io.github.robsonrjunior.treinodeviolao.ui.ListeningSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ChordFilter(val matches: (Chord) -> Boolean) {
    ALL({ true }),
    MAJOR({ it.quality == ChordQuality.MAJOR }),
    MINOR({ it.quality == ChordQuality.MINOR }),
    SEVENTH({ it.quality == ChordQuality.SEVENTH }),
    BARRE({ it.barreFret != null })
}

enum class PracticeMode { WHOLE_CHORD, STRING_BY_STRING }

sealed interface ChordFeedback {
    data class Evaluated(val result: ChordResult) : ChordFeedback
    data class StringChecked(val practice: StringPractice) : ChordFeedback
    data object TooQuiet : ChordFeedback
    data object Unclear : ChordFeedback
}

data class ChordUiState(
    val filter: ChordFilter = ChordFilter.ALL,
    val selectedChord: Chord = ChordLibrary.chords.first(),
    val mode: PracticeMode = PracticeMode.WHOLE_CHORD,
    val stringPractice: StringPractice = StringPractice(selectedChord),
    val feedback: ChordFeedback? = null,
    val correctStreak: Int = 0,
    val isPlayingChord: Boolean = false
) {
    val visibleChords: List<Chord> = ChordLibrary.chords.filter(filter.matches)
}

class ChordViewModel(application: Application) : AndroidViewModel(application) {
    private val evaluator = ChordEvaluator(ChordLibrary.chords)
    private val mutableState = MutableStateFlow(ChordUiState())
    private val speaker = Speaker()
    private val chordSounds = ChordSounds(Speaker.SAMPLE_RATE)
    private val session = ListeningSession(Microphone(application), viewModelScope)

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

    fun selectMode(mode: PracticeMode) {
        session.stop()
        mutableState.update { it.copy(mode = mode).withChord(it.selectedChord) }
    }

    fun restartStrings() {
        mutableState.update { it.withChord(it.selectedChord) }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startListening() {
        mutableState.update { it.withChord(it.selectedChord) }
        when (mutableState.value.mode) {
            PracticeMode.WHOLE_CHORD -> session.start(::ChordListener, ::handleChordEvent)
            PracticeMode.STRING_BY_STRING -> session.start(::StringListener, ::handleStringEvent)
        }
    }

    fun stopListening() = session.stop()

    fun playChord() {
        if (mutableState.value.isPlayingChord) return
        val chord = mutableState.value.selectedChord
        mutableState.update { it.copy(isPlayingChord = true) }
        viewModelScope.launch {
            val samples = withContext(Dispatchers.Default) {
                chordSounds.strum(chord, StrumDirection.DOWN)
            }
            speaker.play(SingleSound(samples))
            mutableState.update { it.copy(isPlayingChord = false) }
        }
    }

    private fun ChordUiState.withChord(chord: Chord): ChordUiState = copy(
        selectedChord = chord,
        stringPractice = StringPractice(chord),
        feedback = null,
        correctStreak = 0
    )

    private fun handleChordEvent(event: ListenerEvent) {
        mutableState.update { current ->
            if (current.isPlayingChord) return@update current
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

    private fun handleStringEvent(event: StringEvent) {
        mutableState.update { current ->
            if (current.isPlayingChord) return@update current
            when (event) {
                StringEvent.TooQuiet -> current.copy(feedback = ChordFeedback.TooQuiet)
                StringEvent.Unclear -> current.copy(feedback = ChordFeedback.Unclear)
                is StringEvent.Plucked -> {
                    val practice = current.stringPractice.hear(event.midiNote)
                    current.copy(
                        stringPractice = practice,
                        feedback = ChordFeedback.StringChecked(practice)
                    )
                }
            }
        }
    }
}
