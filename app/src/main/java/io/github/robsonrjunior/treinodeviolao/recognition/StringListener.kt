package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.AttackSensitivity
import io.github.robsonrjunior.treinodeviolao.audio.AudioProcessor
import io.github.robsonrjunior.treinodeviolao.audio.NoteAnalyzer
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.audio.StrumEvent

sealed interface StringEvent {
    data class Plucked(val midiNote: Int) : StringEvent
    data object TooQuiet : StringEvent
    data object Unclear : StringEvent
}

class StringListener(sampleRate: Int) : AudioProcessor<StringEvent> {
    private val detector = StrumDetector(AttackSensitivity.SINGLE_STRING)
    private val analyzer = NoteAnalyzer(sampleRate)

    override val level: Float get() = detector.level
    override val isNoisy: Boolean get() = detector.isNoisy

    override fun process(block: FloatArray): StringEvent? = when (val event = detector.process(block)) {
        null -> null
        StrumEvent.TooQuiet -> StringEvent.TooQuiet
        is StrumEvent.Captured -> {
            val note = analyzer.findPluckedNote(event.samples, event.samplesBefore)
            if (note.tonalFit < MIN_TONAL_FIT) StringEvent.Unclear else StringEvent.Plucked(note.midiNote)
        }
    }

    private companion object {
        const val MIN_TONAL_FIT = 0.3f
    }
}
