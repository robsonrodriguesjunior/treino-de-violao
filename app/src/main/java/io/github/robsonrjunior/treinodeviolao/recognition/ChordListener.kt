package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.AttackSensitivity
import io.github.robsonrjunior.treinodeviolao.audio.AudioProcessor
import io.github.robsonrjunior.treinodeviolao.audio.NoteAnalyzer
import io.github.robsonrjunior.treinodeviolao.audio.NoteStrengths
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.audio.StrumEvent

sealed interface ListenerEvent {
    class Heard(val strengths: NoteStrengths) : ListenerEvent
    data object TooQuiet : ListenerEvent
    data object Unclear : ListenerEvent
}

class ChordListener(sampleRate: Int) : AudioProcessor<ListenerEvent> {
    private val detector = StrumDetector(AttackSensitivity.WHOLE_CHORD)
    private val analyzer = NoteAnalyzer(sampleRate)

    override val level: Float get() = detector.level
    override val isNoisy: Boolean get() = detector.isNoisy

    override fun process(block: FloatArray): ListenerEvent? = when (val event = detector.process(block)) {
        null -> null
        StrumEvent.TooQuiet -> ListenerEvent.TooQuiet
        is StrumEvent.Captured -> {
            val strengths = analyzer.analyze(event.samples)
            if (strengths.tonalFit < MIN_TONAL_FIT) ListenerEvent.Unclear else ListenerEvent.Heard(strengths)
        }
    }

    private companion object {
        const val MIN_TONAL_FIT = 0.52f
    }
}
