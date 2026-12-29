package io.github.robsonrjunior.treinodeviolao.ui

import android.Manifest
import androidx.annotation.RequiresPermission
import io.github.robsonrjunior.treinodeviolao.audio.AudioProcessor
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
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
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(ListeningState())
    private var job: Job? = null

    val state: StateFlow<ListeningState> = mutableState.asStateFlow()

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun <Event> start(
        createProcessor: (sampleRate: Int) -> AudioProcessor<Event>,
        onEvent: (Event) -> Unit
    ) {
        val previousJob = job
        val blocks = microphone.blocks(StrumDetector.BLOCK_SIZE)
        job = scope.launch(Dispatchers.Default) {
            previousJob?.cancelAndJoin()
            mutableState.value = ListeningState(isListening = true)
            val processor = createProcessor(Microphone.SAMPLE_RATE)
            blocks
                .catch { mutableState.value = ListeningState(hasFailed = true) }
                .collect { block ->
                    val event = processor.process(block.samples)
                    mutableState.value = ListeningState(
                        isListening = true,
                        level = processor.level,
                        isNoisy = processor.isNoisy
                    )
                    event?.let(onEvent)
                }
        }
    }

    fun stop() {
        val runningJob = job ?: return
        job = null
        scope.launch {
            runningJob.cancelAndJoin()
            if (job == null) mutableState.value = ListeningState()
        }
    }
}
