package io.github.robsonrjunior.treinodeviolao.ui.microphonetest

import android.Manifest
import android.app.Application
import androidx.annotation.RequiresPermission
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.recognition.ChordEvaluator
import io.github.robsonrjunior.treinodeviolao.recognition.ChordListener
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.recognition.ListenerEvent
import io.github.robsonrjunior.treinodeviolao.recognition.MicrophoneTest
import io.github.robsonrjunior.treinodeviolao.ui.ListeningSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class LastAttempt { ACCEPTED, REJECTED, NOT_COUNTED }

data class MicrophoneTestUiState(
    val test: MicrophoneTest = MicrophoneTest(ChordLibrary.starterChords),
    val lastAttempt: LastAttempt? = null
)

class MicrophoneTestViewModel(application: Application) : AndroidViewModel(application) {
    private val evaluator = ChordEvaluator(ChordLibrary.chords)
    private val mutableState = MutableStateFlow(MicrophoneTestUiState())
    private val session = ListeningSession(Microphone(application), viewModelScope)

    val state: StateFlow<MicrophoneTestUiState> = mutableState.asStateFlow()
    val listeningState = session.state

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startListening() = session.start(::ChordListener, ::handleEvent)

    fun stopListening() = session.stop()

    fun undo() {
        mutableState.update { MicrophoneTestUiState(it.test.undo()) }
    }

    fun restart() {
        mutableState.update { MicrophoneTestUiState(it.test.restart()) }
    }

    private fun handleEvent(event: ListenerEvent) {
        mutableState.update { current ->
            val target = current.test.target ?: return@update current
            if (event !is ListenerEvent.Heard) {
                return@update current.copy(lastAttempt = LastAttempt.NOT_COUNTED)
            }
            val isAccepted = evaluator.evaluate(target, event.strengths) == ChordResult.Correct
            MicrophoneTestUiState(
                test = current.test.record(isAccepted),
                lastAttempt = if (isAccepted) LastAttempt.ACCEPTED else LastAttempt.REJECTED
            )
        }
    }
}
