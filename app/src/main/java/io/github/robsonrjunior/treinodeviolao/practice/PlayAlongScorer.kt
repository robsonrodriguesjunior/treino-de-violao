package io.github.robsonrjunior.treinodeviolao.practice

import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.playback.ScheduledSlot
import io.github.robsonrjunior.treinodeviolao.recognition.ChordEvaluator
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.Stroke
import kotlin.math.abs
import kotlin.math.roundToInt

data class PlayAlongResult(
    val correctChords: Int,
    val totalChords: Int,
    val rhythmPercent: Int,
    val chordsToTrain: List<Chord>
) {
    val chordPercent: Int = percentOf(correctChords, totalChords)
    val overallPercent: Int = (chordPercent + rhythmPercent) / 2
}

class PlayAlongScorer(private val song: Song, private val sampleRate: Int) {
    private class ChordSegment(val chord: Chord, val frames: LongRange)

    private val evaluator = ChordEvaluator(ChordLibrary.chords)

    fun score(schedule: List<ScheduledSlot>, endFrame: Long, played: List<PlayedStroke>): PlayAlongResult {
        val slots = schedule.filterNot { it.position.isCountIn }
        val expectedFrames = slots
            .filter { song.pattern.strokes[it.position.slot] != Stroke.REST }
            .map { it.frame }
        val firstFrame = slots.first().frame - framesIn(MATCHING_SECONDS)
        val duringSong = played.filter { it.frame in firstFrame until endFrame + framesIn(MATCHING_SECONDS) }
        val delay = typicalDelay(expectedFrames, duringSong)
        val segments = segmentsOf(slots, endFrame)
        val correctSegments = segments.filter { isPlayedCorrectly(it, duringSong, delay) }
        val missedChords = (segments - correctSegments.toSet()).map { it.chord }
        return PlayAlongResult(
            correctChords = correctSegments.size,
            totalChords = segments.size,
            rhythmPercent = rhythmPercent(expectedFrames, duringSong.map { it.frame - delay }),
            chordsToTrain = missedChords.groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }
                .map { it.key }
        )
    }

    private fun typicalDelay(expectedFrames: List<Long>, played: List<PlayedStroke>): Long {
        val delays = played.mapNotNull { stroke ->
            val closest = expectedFrames.minBy { abs(it - stroke.frame) }
            (stroke.frame - closest).takeIf { abs(it) <= framesIn(MATCHING_SECONDS) }
        }
        return if (delays.size < MIN_STROKES_FOR_DELAY) 0 else delays.sorted()[delays.size / 2]
    }

    private fun segmentsOf(slots: List<ScheduledSlot>, endFrame: Long): List<ChordSegment> {
        val starts = slots.filter { it.position.slot in song.chordSlots(it.position.barIndex) }
        return starts.mapIndexed { index, start ->
            val end = starts.getOrNull(index + 1)?.frame ?: endFrame
            ChordSegment(song.chordAt(start.position.barIndex, start.position.slot), start.frame until end)
        }
    }

    private fun isPlayedCorrectly(segment: ChordSegment, played: List<PlayedStroke>, delay: Long): Boolean {
        val earliest = segment.frames.first - framesIn(TOLERANCE_SECONDS)
        val latest = segment.frames.last - framesIn(TOLERANCE_SECONDS)
        return played.any { stroke ->
            stroke.frame - delay in earliest..latest &&
                stroke.strengths != null &&
                evaluator.evaluate(segment.chord, stroke.strengths) == ChordResult.Correct
        }
    }

    private fun rhythmPercent(expectedFrames: List<Long>, playedFrames: List<Long>): Int {
        val remaining = playedFrames.toMutableList()
        val matched = expectedFrames.count { expected ->
            val closest = remaining.minByOrNull { abs(it - expected) }
            val isInTime = closest != null && abs(closest - expected) <= framesIn(TOLERANCE_SECONDS)
            if (isInTime) remaining.remove(closest)
            isInTime
        }
        return percentOf(2 * matched, expectedFrames.size + playedFrames.size)
    }

    private fun framesIn(seconds: Double): Long = (seconds * sampleRate).toLong()

    private companion object {
        const val TOLERANCE_SECONDS = 0.1
        const val MATCHING_SECONDS = 0.25
        const val MIN_STROKES_FOR_DELAY = 4
    }
}

private fun percentOf(part: Int, total: Int): Int = if (total == 0) 0 else (100f * part / total).roundToInt()
