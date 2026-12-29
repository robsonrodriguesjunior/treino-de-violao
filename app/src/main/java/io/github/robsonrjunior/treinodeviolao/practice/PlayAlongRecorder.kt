package io.github.robsonrjunior.treinodeviolao.practice

import io.github.robsonrjunior.treinodeviolao.audio.NoteAnalyzer
import io.github.robsonrjunior.treinodeviolao.audio.NoteStrengths
import io.github.robsonrjunior.treinodeviolao.audio.OnsetDetector

class PlayedStroke(val frame: Long, val strengths: NoteStrengths?)

class PlayAlongRecorder(private val sampleRate: Int) {
    private val onsetDetector = OnsetDetector(sampleRate)
    private val analyzer = NoteAnalyzer(sampleRate)
    private val history = FloatArray(NoteAnalyzer.WINDOW_SIZE * HISTORY_WINDOWS)
    private val pendingFrames = ArrayDeque<Long>()
    private val mutableStrokes = mutableListOf<PlayedStroke>()

    var recordedFrames = 0L
        private set

    val strokes: List<PlayedStroke> get() = mutableStrokes + pendingFrames.map { PlayedStroke(it, null) }

    fun process(block: FloatArray) {
        history.copyInto(history, 0, block.size, history.size)
        block.copyInto(history, history.size - block.size)
        recordedFrames += block.size
        pendingFrames += onsetDetector.process(block)
        while (pendingFrames.isNotEmpty() && isAnalyzable(pendingFrames.first())) {
            val frame = pendingFrames.removeFirst()
            mutableStrokes += PlayedStroke(frame, analyze(frame))
        }
    }

    private fun isAnalyzable(onsetFrame: Long): Boolean =
        onsetFrame + SKIPPED_FRAMES + NoteAnalyzer.WINDOW_SIZE <= recordedFrames

    private fun analyze(onsetFrame: Long): NoteStrengths {
        val oldestFrame = recordedFrames - history.size
        val start = (onsetFrame + SKIPPED_FRAMES - oldestFrame).toInt()
        return analyzer.analyze(history.copyOfRange(start, start + NoteAnalyzer.WINDOW_SIZE))
    }

    companion object {
        private const val HISTORY_WINDOWS = 2
        private const val SKIPPED_FRAMES = 2048
    }
}
