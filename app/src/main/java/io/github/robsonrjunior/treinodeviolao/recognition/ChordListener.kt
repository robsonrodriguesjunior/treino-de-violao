package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.NoteAnalyzer
import io.github.robsonrjunior.treinodeviolao.audio.NoteStrengths
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.audio.StrumEvent

sealed interface ListenerEvent {
    class Heard(val strengths: NoteStrengths) : ListenerEvent
    data object TooQuiet : ListenerEvent
    data object Unclear : ListenerEvent
}

class ChordListener(sampleRate: Int) {
    private val detector = StrumDetector()
    private val analyzer = NoteAnalyzer(sampleRate)

    val level: Float get() = detector.level
    val isNoisy: Boolean get() = detector.isNoisy

    fun process(block: FloatArray): ListenerEvent? = when (val event = detector.process(block)) {
        null -> null
        StrumEvent.TooQuiet -> ListenerEvent.TooQuiet
        is StrumEvent.Captured -> {
            val strengths = analyzer.analyze(event.samples)
            if (strengths.tonalFit < MIN_TONAL_FIT) ListenerEvent.Unclear else ListenerEvent.Heard(strengths)
        }
    }

    companion object {
        const val BLOCK_SIZE = StrumDetector.BLOCK_SIZE
        private const val MIN_TONAL_FIT = 0.52f
    }
}
