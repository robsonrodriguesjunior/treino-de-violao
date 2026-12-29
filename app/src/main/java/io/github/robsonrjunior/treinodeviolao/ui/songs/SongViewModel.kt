package io.github.robsonrjunior.treinodeviolao.ui.songs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robsonrjunior.treinodeviolao.playback.ChordSounds
import io.github.robsonrjunior.treinodeviolao.playback.PlaybackSettings
import io.github.robsonrjunior.treinodeviolao.playback.SongRenderer
import io.github.robsonrjunior.treinodeviolao.playback.Speaker
import io.github.robsonrjunior.treinodeviolao.song.ChordChange
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongParser
import io.github.robsonrjunior.treinodeviolao.song.SongPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SongPlaybackState(
    val song: Song,
    val settings: PlaybackSettings = PlaybackSettings(),
    val isPlaying: Boolean = false,
    val position: SongPosition? = null,
    val startBar: Int = 0
) {
    val currentBar: Int = position?.takeUnless { it.isCountIn }?.barIndex ?: startBar
    val playedBars: IntRange = settings.repeatedPhrase?.let(song::barsOfPhrase) ?: song.bars.indices
    val nextChange: ChordChange? = position?.let {
        song.nextChange(it, playedBars, startBar, isRepeating = settings.repeatedPhrase != null)
    }
}

data class SongUiState(
    val songs: List<Song> = emptyList(),
    val playback: SongPlaybackState? = null
)

class SongViewModel(application: Application) : AndroidViewModel(application) {
    private val chordSounds = ChordSounds(Speaker.SAMPLE_RATE)
    private val speaker = Speaker()
    private val mutableState = MutableStateFlow(SongUiState())
    private var playbackJob: Job? = null

    val state: StateFlow<SongUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val songs = withContext(Dispatchers.IO) { loadSongs() }
            mutableState.update { it.copy(songs = songs) }
        }
    }

    fun openSong(song: Song) {
        pause()
        mutableState.update { it.copy(playback = SongPlaybackState(song)) }
    }

    fun closeSong() {
        pause()
        mutableState.update { it.copy(playback = null) }
    }

    fun play() {
        val playback = mutableState.value.playback ?: return
        playbackJob?.cancel()
        updatePlayback { it.copy(isPlaying = true, position = null) }
        val renderer = SongRenderer(
            song = playback.song,
            sampleRate = Speaker.SAMPLE_RATE,
            chordSounds = chordSounds,
            startBar = playback.startBar,
            currentSettings = { mutableState.value.playback?.settings ?: playback.settings }
        )
        playbackJob = viewModelScope.launch {
            speaker.play(renderer) { frame -> showPosition(renderer.positionAt(frame)) }
            updatePlayback { it.copy(isPlaying = false, position = null, startBar = it.playedBars.first) }
        }
    }

    fun pause() {
        playbackJob?.cancel()
        playbackJob = null
        updatePlayback { it.copy(isPlaying = false, position = null, startBar = it.currentBar) }
    }

    fun returnToStart() {
        pause()
        updatePlayback { it.copy(startBar = it.playedBars.first) }
    }

    fun changeSpeed(speed: Float) = updateSettings { it.copy(speed = speed) }

    fun changeGuitar(isOn: Boolean) = updateSettings { it.copy(isGuitarOn = isOn) }

    fun changeClick(isOn: Boolean) = updateSettings { it.copy(isClickOn = isOn) }

    fun repeatPhrase(phraseIndex: Int?) {
        updateSettings { it.copy(repeatedPhrase = phraseIndex) }
        updatePlayback {
            if (it.isPlaying || it.startBar in it.playedBars) it else it.copy(startBar = it.playedBars.first)
        }
    }

    private fun showPosition(position: SongPosition?) {
        updatePlayback {
            if (!it.isPlaying || position == null || it.position == position) it else it.copy(position = position)
        }
    }

    private fun updateSettings(change: (PlaybackSettings) -> PlaybackSettings) {
        updatePlayback { it.copy(settings = change(it.settings)) }
    }

    private fun updatePlayback(change: (SongPlaybackState) -> SongPlaybackState) {
        mutableState.update { state -> state.copy(playback = state.playback?.let(change)) }
    }

    private fun loadSongs(): List<Song> {
        val assets = getApplication<Application>().assets
        return assets.list(SONGS_DIRECTORY).orEmpty().sorted().map { fileName ->
            val text = assets.open("$SONGS_DIRECTORY/$fileName").bufferedReader().use { it.readText() }
            SongParser.parse(text)
        }
    }

    private companion object {
        const val SONGS_DIRECTORY = "songs"
    }
}
