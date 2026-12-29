package io.github.robsonrjunior.treinodeviolao.ui.songs

import android.Manifest
import android.app.Application
import androidx.annotation.RequiresPermission
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.playback.ChordSounds
import io.github.robsonrjunior.treinodeviolao.playback.PlaybackSettings
import io.github.robsonrjunior.treinodeviolao.playback.SongRenderer
import io.github.robsonrjunior.treinodeviolao.playback.Speaker
import io.github.robsonrjunior.treinodeviolao.practice.PlayAlongResult
import io.github.robsonrjunior.treinodeviolao.practice.WaitPractice
import io.github.robsonrjunior.treinodeviolao.progressRepository
import io.github.robsonrjunior.treinodeviolao.recognition.ChordEvaluator
import io.github.robsonrjunior.treinodeviolao.recognition.ChordListener
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.recognition.ListenerEvent
import io.github.robsonrjunior.treinodeviolao.song.ChordChange
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongParser
import io.github.robsonrjunior.treinodeviolao.song.SongPosition
import io.github.robsonrjunior.treinodeviolao.ui.ListeningSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SongMode { WATCH, WAIT, PLAY_ALONG }

sealed interface SongFeedback {
    data class Heard(val result: ChordResult) : SongFeedback
    data object TooQuiet : SongFeedback
    data object Unclear : SongFeedback
    data object WaitFinished : SongFeedback
    data object MicrophoneFailed : SongFeedback
    data class Scored(val result: PlayAlongResult, val isFullSpeed: Boolean, val isRecord: Boolean) : SongFeedback
}

data class SongPlaybackState(
    val song: Song,
    val mode: SongMode = SongMode.WATCH,
    val settings: PlaybackSettings = PlaybackSettings(),
    val isPlaying: Boolean = false,
    val position: SongPosition? = null,
    val startBar: Int = 0,
    val feedback: SongFeedback? = null
) {
    val currentBar: Int = position?.takeUnless { it.isCountIn }?.barIndex ?: startBar
    val playedBars: IntRange = settings.repeatedPhrase?.let(song::barsOfPhrase) ?: song.bars.indices
    val isRepeating: Boolean = settings.repeatedPhrase != null
    val nextChange: ChordChange? = position?.let {
        song.nextChange(it, playedBars, startBar, isRepeating)
    }
}

data class SongUiState(
    val songs: List<Song> = emptyList(),
    val playback: SongPlaybackState? = null
)

class SongViewModel(application: Application) : AndroidViewModel(application) {
    private val progressRepository = application.progressRepository
    private val evaluator = ChordEvaluator(ChordLibrary.chords)
    private val chordSounds = ChordSounds(Speaker.SAMPLE_RATE)
    private val speaker = Speaker()
    private val microphone = Microphone(application)
    private val listeningSession = ListeningSession(microphone, viewModelScope)
    private val playAlongSession = PlayAlongSession(microphone, speaker)
    private val mutableState = MutableStateFlow(SongUiState())
    private var playbackJob: Job? = null
    private var waitPractice: WaitPractice? = null

    val state: StateFlow<SongUiState> = mutableState.asStateFlow()
    val listeningState = listeningSession.state
    val progress = progressRepository.state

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

    fun selectMode(mode: SongMode) {
        pause()
        val hasSound = mode != SongMode.PLAY_ALONG
        updatePlayback {
            it.copy(
                mode = mode,
                feedback = null,
                startBar = if (hasSound) it.startBar else 0,
                settings = it.settings.copy(
                    isGuitarOn = hasSound,
                    isClickOn = hasSound,
                    repeatedPhrase = it.settings.repeatedPhrase.takeIf { hasSound }
                )
            )
        }
    }

    fun watch() {
        val playback = startPlaying() ?: return
        val renderer = createRenderer(playback)
        playbackJob = viewModelScope.launch {
            speaker.play(renderer) { frame -> showPosition(renderer.positionAt(frame)) }
            finishPlaying(feedback = null)
        }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun waitForChords() {
        val playback = startPlaying() ?: return
        val practice = WaitPractice.start(
            playback.song,
            playback.playedBars,
            playback.isRepeating,
            playback.startBar
        )
        waitPractice = practice
        updatePlayback { it.copy(position = practice.position) }
        listeningSession.start(::ChordListener) { event ->
            viewModelScope.launch { handleWaitEvent(event) }
        }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun playAlong() {
        val playback = startPlaying() ?: return
        val renderer = createRenderer(playback)
        playbackJob = viewModelScope.launch {
            val result = playAlongSession.run(playback.song, renderer) { frame ->
                showPosition(renderer.positionAt(frame))
            }
            finishPlaying(result?.let { scored(playback, it) } ?: SongFeedback.MicrophoneFailed)
        }
    }

    fun skipChord() {
        waitPractice?.let { showWaitPractice(it.advance(), feedback = null) }
    }

    fun pause() {
        playbackJob?.cancel()
        playbackJob = null
        waitPractice = null
        listeningSession.stop()
        updatePlayback {
            if (!it.isPlaying) {
                it
            } else {
                val resumeBar = if (it.mode == SongMode.PLAY_ALONG) 0 else it.currentBar
                it.copy(isPlaying = false, position = null, startBar = resumeBar, feedback = null)
            }
        }
    }

    fun returnToStart() {
        pause()
        updatePlayback { it.copy(startBar = it.playedBars.first) }
    }

    fun changeSpeed(speed: Float) = updateSettings { it.copy(speed = speed) }

    fun changeGuitar(isOn: Boolean) = updateSettings { it.copy(isGuitarOn = isOn) }

    fun changeClick(isOn: Boolean) = updateSettings { it.copy(isClickOn = isOn) }

    fun repeatPhrase(phraseIndex: Int?) {
        if (mutableState.value.playback?.mode == SongMode.WAIT) pause()
        updateSettings { it.copy(repeatedPhrase = phraseIndex) }
        updatePlayback {
            if (it.isPlaying || it.startBar in it.playedBars) it else it.copy(startBar = it.playedBars.first)
        }
    }

    private fun startPlaying(): SongPlaybackState? {
        val playback = mutableState.value.playback ?: return null
        playbackJob?.cancel()
        updatePlayback { it.copy(isPlaying = true, position = null, feedback = null) }
        return playback
    }

    private fun finishPlaying(feedback: SongFeedback?) {
        updatePlayback {
            it.copy(isPlaying = false, position = null, startBar = it.playedBars.first, feedback = feedback)
        }
    }

    private fun createRenderer(playback: SongPlaybackState) = SongRenderer(
        song = playback.song,
        sampleRate = Speaker.SAMPLE_RATE,
        chordSounds = chordSounds,
        startBar = playback.startBar,
        currentSettings = { mutableState.value.playback?.settings ?: playback.settings }
    )

    private fun scored(playback: SongPlaybackState, result: PlayAlongResult): SongFeedback {
        val isFullSpeed = playback.settings.speed == 1f
        val isRecord = isFullSpeed && result.overallPercent > 0 &&
            progressRepository.recordSong(playback.song, result.overallPercent)
        return SongFeedback.Scored(result, isFullSpeed, isRecord)
    }

    private fun handleWaitEvent(event: ListenerEvent) {
        val practice = waitPractice ?: return
        val target = practice.chord ?: return
        when (event) {
            ListenerEvent.TooQuiet -> updatePlayback { it.copy(feedback = SongFeedback.TooQuiet) }
            ListenerEvent.Unclear -> updatePlayback { it.copy(feedback = SongFeedback.Unclear) }
            is ListenerEvent.Heard -> {
                val result = evaluator.evaluate(target, event.strengths)
                val nextPractice = if (result == ChordResult.Correct) practice.advance() else practice
                showWaitPractice(nextPractice, SongFeedback.Heard(result))
            }
        }
    }

    private fun showWaitPractice(practice: WaitPractice, feedback: SongFeedback?) {
        if (practice.position == null) {
            waitPractice = null
            listeningSession.stop()
            finishPlaying(SongFeedback.WaitFinished)
        } else {
            waitPractice = practice
            updatePlayback { it.copy(position = practice.position, feedback = feedback) }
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
