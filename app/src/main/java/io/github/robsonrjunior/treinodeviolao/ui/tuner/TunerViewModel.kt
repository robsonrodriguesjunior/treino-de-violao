package io.github.robsonrjunior.treinodeviolao.ui.tuner

import android.Manifest
import android.app.Application
import androidx.annotation.RequiresPermission
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.music.TuningReading
import io.github.robsonrjunior.treinodeviolao.recognition.TunerListener
import io.github.robsonrjunior.treinodeviolao.ui.ListeningSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TunerUiState(
    val selectedString: Int? = null,
    val reading: TuningReading? = null
)

class TunerViewModel(application: Application) : AndroidViewModel(application) {
    private val mutableState = MutableStateFlow(TunerUiState())
    private val session = ListeningSession(Microphone(application), viewModelScope)

    val state: StateFlow<TunerUiState> = mutableState.asStateFlow()
    val listeningState = session.state

    fun selectString(stringNumber: Int?) {
        mutableState.value = TunerUiState(selectedString = stringNumber)
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startListening() = session.start(::TunerListener, ::handleFrequency)

    fun stopListening() = session.stop()

    private fun handleFrequency(frequency: Float) {
        mutableState.update { current ->
            val reading = current.selectedString
                ?.let { TuningReading.forString(it, frequency) }
                ?: TuningReading.closest(frequency)
            current.copy(reading = reading)
        }
    }
}
