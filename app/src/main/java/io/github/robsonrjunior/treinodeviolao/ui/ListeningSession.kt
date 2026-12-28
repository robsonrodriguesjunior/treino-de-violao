package io.github.robsonrjunior.treinodeviolao.ui

import android.Manifest
import androidx.annotation.RequiresPermission
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.recognition.ChordListener
import io.github.robsonrjunior.treinodeviolao.recognition.ListenerEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ListeningState(
    val isListening: Boolean = false,
    val level: Float = 0f,
    val isNoisy: Boolean = false,
    val hasFailed: Boolean = false
)

class ListeningSession(
    private val microphone: Microphone,
    private val scope: CoroutineScope,
    private val onEvent: (ListenerEvent) -> Unit
) {
    private val mutableState = MutableStateFlow(ListeningState())
    private var job: Job? = null

    val state: StateFlow<ListeningState> = mutableState.asStateFlow()

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun start() {
        if (job?.isActive == true) return
        mutableState.value = ListeningState(isListening = true)
        val blocks = microphone.blocks(ChordListener.BLOCK_SIZE)
        job = scope.launch(Dispatchers.Default) {
            val listener = ChordListener(Microphone.SAMPLE_RATE)
            blocks
                .catch { mutableState.value = ListeningState(hasFailed = true) }
                .collect { block ->
                    val event = listener.process(block)
                    mutableState.value = ListeningState(
                        isListening = true,
                        level = listener.level,
                        isNoisy = listener.isNoisy
                    )
                    event?.let(onEvent)
                }
        }
    }

    fun stop() {
        val runningJob = job ?: return
        job = null
        scope.launch {
            runningJob.cancel()
            runningJob.join()
            if (job == null) mutableState.value = ListeningState()
        }
    }
}
