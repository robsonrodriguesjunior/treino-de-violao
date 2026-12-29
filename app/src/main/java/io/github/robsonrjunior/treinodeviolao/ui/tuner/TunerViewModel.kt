package io.github.robsonrjunior.treinodeviolao.ui.tuner

import android.Manifest
import android.app.Application
import androidx.annotation.RequiresPermission
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.music.TuningSession
import io.github.robsonrjunior.treinodeviolao.recognition.TunerListener
import io.github.robsonrjunior.treinodeviolao.ui.ListeningSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TunerViewModel(application: Application) : AndroidViewModel(application) {
    private val mutableState = MutableStateFlow(TuningSession())
    private val listeningSession = ListeningSession(Microphone(application), viewModelScope)

    val state: StateFlow<TuningSession> = mutableState.asStateFlow()
    val listeningState = listeningSession.state

    fun selectString(stringNumber: Int?) {
        mutableState.update { it.select(stringNumber) }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startListening() = listeningSession.start(::TunerListener) { frequency ->
        mutableState.update { it.hear(frequency) }
    }

    fun stopListening() = listeningSession.stop()
}
