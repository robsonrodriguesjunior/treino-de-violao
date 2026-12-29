package io.github.robsonrjunior.treinodeviolao.song

import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary

object SongParser {
    private val chordsBySymbol: Map<String, Chord> = ChordLibrary.chords.associateBy { it.symbol }

    fun parse(text: String): Song {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val (headerLines, phraseLines) = lines.partition { ':' in it }
        val headers = headerLines.associate {
            it.substringBefore(':').trim() to it.substringAfter(':').trim()
        }
        val pattern = StrumPattern.valueOf(headers.getValue("pattern"))
        return Song(
            title = headers.getValue("title"),
            origin = headers.getValue("origin"),
            level = SongLevel.valueOf(headers.getValue("level")),
            beatsPerMinute = headers.getValue("bpm").toInt(),
            pattern = pattern,
            phrases = phraseLines.map { line ->
                line.split(' ').filter { it.isNotEmpty() }.map { parseBar(it, pattern) }
            },
            startsBeforeFirstBar = headers["pickup"].toBoolean()
        ).also { require(it.bars.isNotEmpty()) }
    }

    private fun parseBar(text: String, pattern: StrumPattern): Bar {
        val chords = text.split('-').map(chordsBySymbol::getValue)
        require(pattern.beatsPerBar % chords.size == 0)
        return Bar(chords)
    }
}
