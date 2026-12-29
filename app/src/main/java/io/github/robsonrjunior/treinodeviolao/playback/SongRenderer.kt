package io.github.robsonrjunior.treinodeviolao.playback

import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongPosition
import io.github.robsonrjunior.treinodeviolao.song.Stroke
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

data class PlaybackSettings(
    val speed: Float = 1f,
    val repeatedPhrase: Int? = null,
    val isGuitarOn: Boolean = true,
    val isClickOn: Boolean = true
)

class ScheduledSlot(val frame: Long, val position: SongPosition)

class SongRenderer(
    private val song: Song,
    private val sampleRate: Int,
    private val chordSounds: ChordSounds,
    private val startBar: Int = 0,
    private val currentSettings: () -> PlaybackSettings
) : SoundSource {
    private class Voice(val samples: FloatArray, val startFrame: Long) {
        var stopFrame = startFrame + samples.size
            private set

        fun stopAt(frame: Long) {
            stopFrame = min(stopFrame, frame)
        }
    }

    private val fadeFrames = sampleRate / 50
    private val mutableSchedule = mutableListOf<ScheduledSlot>()
    private var playedSlotIndex = 0
    private val voices = mutableListOf<Voice>()
    private val firstClick = metronomeClick(sampleRate, isFirstBeat = true)
    private val otherClick = metronomeClick(sampleRate, isFirstBeat = false)
    private var guitarVoice: Voice? = null
    private var renderedFrames = 0L
    private var nextSlotFrame = 0.0
    private var nextPosition: SongPosition? = SongPosition(SongPosition.COUNT_IN_BAR, 0)

    val schedule: List<ScheduledSlot> get() = mutableSchedule

    override var endFrame: Long? = null
        private set

    override fun render(block: FloatArray) {
        block.fill(0f)
        val blockEnd = renderedFrames + block.size
        while (endFrame == null && nextSlotFrame.roundToLong() < blockEnd) startNextSlot()
        voices.forEach { mix(it, block) }
        voices.removeAll { it.stopFrame + fadeFrames <= blockEnd }
        renderedFrames = blockEnd
    }

    fun positionAt(frame: Long): SongPosition? {
        while ((mutableSchedule.getOrNull(playedSlotIndex + 1)?.frame ?: Long.MAX_VALUE) <= frame) {
            playedSlotIndex++
        }
        return mutableSchedule.getOrNull(playedSlotIndex)?.takeIf { it.frame <= frame }?.position
    }

    private fun startNextSlot() {
        val frame = nextSlotFrame.roundToLong()
        val position = nextPosition
        if (position == null) {
            endFrame = frame
            guitarVoice?.stopAt(frame)
            return
        }
        val settings = currentSettings()
        mutableSchedule += ScheduledSlot(frame, position)
        startClick(position, frame, settings)
        startStroke(position, frame, settings)
        nextPosition = positionAfter(position, settings)
        val slotsPerMinute = song.beatsPerMinute * song.pattern.slotsPerBeat * settings.speed
        nextSlotFrame += SECONDS_PER_MINUTE * sampleRate / slotsPerMinute
    }

    private fun startClick(position: SongPosition, frame: Long, settings: PlaybackSettings) {
        val isBeat = position.slot % song.pattern.slotsPerBeat == 0
        if (!isBeat || !(settings.isClickOn || position.isCountIn && settings.isGuitarOn)) return
        voices += Voice(if (position.slot == 0) firstClick else otherClick, frame)
    }

    private fun startStroke(position: SongPosition, frame: Long, settings: PlaybackSettings) {
        if (position.isCountIn) return
        if (!settings.isGuitarOn) {
            guitarVoice?.stopAt(frame)
            return
        }
        val direction = when (song.pattern.strokes[position.slot]) {
            Stroke.DOWN -> StrumDirection.DOWN
            Stroke.UP -> StrumDirection.UP
            Stroke.REST -> return
        }
        guitarVoice?.stopAt(frame)
        val chord = song.chordAt(position.barIndex, position.slot)
        guitarVoice = Voice(chordSounds.strum(chord, direction), frame).also { voices += it }
    }

    private fun positionAfter(position: SongPosition, settings: PlaybackSettings): SongPosition? {
        if (position.slot + 1 < song.pattern.slotsPerBar) return position.copy(slot = position.slot + 1)
        val phraseBars = settings.repeatedPhrase?.let(song::barsOfPhrase)
        val nextBar = if (position.isCountIn) startBar else position.barIndex + 1
        return when {
            phraseBars != null && nextBar !in phraseBars ->
                SongPosition(phraseBars.first, 0)
            nextBar in song.bars.indices -> SongPosition(nextBar, 0)
            else -> null
        }
    }

    private fun mix(voice: Voice, block: FloatArray) {
        val firstFrame = max(voice.startFrame, renderedFrames)
        val lastFrame = min(voice.startFrame + voice.samples.size, renderedFrames + block.size)
        for (frame in firstFrame until lastFrame) {
            val fade = 1f - (frame - voice.stopFrame).toFloat() / fadeFrames
            if (fade <= 0f) break
            val sample = voice.samples[(frame - voice.startFrame).toInt()]
            block[(frame - renderedFrames).toInt()] += sample * min(1f, fade)
        }
    }

    private companion object {
        const val SECONDS_PER_MINUTE = 60.0
    }
}
