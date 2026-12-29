package io.github.robsonrjunior.treinodeviolao

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.progress.ProgressRepository
import io.github.robsonrjunior.treinodeviolao.ui.chords.ChordScreen
import io.github.robsonrjunior.treinodeviolao.ui.chords.ChordViewModel
import io.github.robsonrjunior.treinodeviolao.ui.components.AppNavigationBar
import io.github.robsonrjunior.treinodeviolao.ui.components.AppSection
import io.github.robsonrjunior.treinodeviolao.ui.microphonetest.MicrophoneTestScreen
import io.github.robsonrjunior.treinodeviolao.ui.microphonetest.MicrophoneTestViewModel
import io.github.robsonrjunior.treinodeviolao.ui.songs.SongActions
import io.github.robsonrjunior.treinodeviolao.ui.songs.SongListScreen
import io.github.robsonrjunior.treinodeviolao.ui.songs.SongScreen
import io.github.robsonrjunior.treinodeviolao.ui.songs.SongViewModel
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme
import io.github.robsonrjunior.treinodeviolao.ui.tuner.TunerScreen
import io.github.robsonrjunior.treinodeviolao.ui.tuner.TunerViewModel

private enum class Destination { CHORDS, TUNER, MICROPHONE_TEST, SONGS }

class MainActivity : ComponentActivity() {
    private val chordViewModel: ChordViewModel by viewModels()
    private val songViewModel: SongViewModel by viewModels()
    private val tunerViewModel: TunerViewModel by viewModels()
    private val microphoneTestViewModel: MicrophoneTestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TreinoDeViolaoTheme {
                AppContent(chordViewModel, songViewModel, tunerViewModel, microphoneTestViewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        chordViewModel.stopListening()
        songViewModel.pause()
        tunerViewModel.stopListening()
        microphoneTestViewModel.stopListening()
    }
}

@Composable
private fun AppContent(
    chordViewModel: ChordViewModel,
    songViewModel: SongViewModel,
    tunerViewModel: TunerViewModel,
    microphoneTestViewModel: MicrophoneTestViewModel
) {
    var destination by rememberSaveable { mutableStateOf(Destination.CHORDS) }
    when (destination) {
        Destination.CHORDS -> ChordDestination(
            viewModel = chordViewModel,
            onOpenTuner = {
                chordViewModel.stopListening()
                destination = Destination.TUNER
            },
            onOpenMicrophoneTest = {
                chordViewModel.stopListening()
                destination = Destination.MICROPHONE_TEST
            },
            onOpenSongs = {
                chordViewModel.stopListening()
                destination = Destination.SONGS
            }
        )
        Destination.SONGS -> SongDestination(
            viewModel = songViewModel,
            onOpenChords = { destination = Destination.CHORDS },
            onTrainChord = { chord ->
                songViewModel.pause()
                chordViewModel.openChord(chord)
                destination = Destination.CHORDS
            }
        )
        Destination.TUNER -> TunerDestination(
            viewModel = tunerViewModel,
            onBack = {
                tunerViewModel.stopListening()
                destination = Destination.CHORDS
            }
        )
        Destination.MICROPHONE_TEST -> MicrophoneTestDestination(
            viewModel = microphoneTestViewModel,
            onBack = {
                microphoneTestViewModel.stopListening()
                destination = Destination.CHORDS
            }
        )
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun ChordDestination(
    viewModel: ChordViewModel,
    onOpenTuner: () -> Unit,
    onOpenMicrophoneTest: () -> Unit,
    onOpenSongs: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    val progress by viewModel.progress.collectAsState()
    ChordScreen(
        state = state,
        progress = progress,
        today = ProgressRepository.today(),
        listeningState = listeningState,
        onFilterSelected = viewModel::selectFilter,
        onChordSelected = viewModel::selectChord,
        onModeSelected = viewModel::selectMode,
        onRestartStrings = viewModel::restartStrings,
        onStartListening = { viewModel.startListening() },
        onStopListening = viewModel::stopListening,
        onOpenTuner = onOpenTuner,
        onOpenMicrophoneTest = onOpenMicrophoneTest,
        onPlayChord = viewModel::playChord,
        bottomBar = {
            AppNavigationBar(
                selected = AppSection.CHORDS,
                onSelected = { if (it == AppSection.SONGS) onOpenSongs() }
            )
        }
    )
}

@SuppressLint("MissingPermission")
@Composable
private fun SongDestination(
    viewModel: SongViewModel,
    onOpenChords: () -> Unit,
    onTrainChord: (Chord) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val playback = state.playback
    if (playback == null) {
        BackHandler(onBack = onOpenChords)
        SongListScreen(
            songs = state.songs,
            progress = progress,
            onSongSelected = viewModel::openSong,
            onTrainChord = onTrainChord,
            bottomBar = {
                AppNavigationBar(
                    selected = AppSection.SONGS,
                    onSelected = { if (it == AppSection.CHORDS) onOpenChords() }
                )
            }
        )
        return
    }
    BackHandler(onBack = viewModel::closeSong)
    SongScreen(
        state = playback,
        listeningState = listeningState,
        actions = SongActions(
            onModeSelected = viewModel::selectMode,
            onWatch = viewModel::watch,
            onWait = { viewModel.waitForChords() },
            onPlayAlong = { viewModel.playAlong() },
            onSkipChord = viewModel::skipChord,
            onTrainChord = onTrainChord,
            onPause = viewModel::pause,
            onReturnToStart = viewModel::returnToStart,
            onSpeedChanged = viewModel::changeSpeed,
            onPhraseSelected = viewModel::repeatPhrase,
            onGuitarChanged = viewModel::changeGuitar,
            onClickChanged = viewModel::changeClick,
            onBack = viewModel::closeSong
        )
    )
}

@SuppressLint("MissingPermission")
@Composable
private fun TunerDestination(viewModel: TunerViewModel, onBack: () -> Unit) {
    val session by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    BackHandler(onBack = onBack)
    TunerScreen(
        session = session,
        listeningState = listeningState,
        onStringSelected = viewModel::selectString,
        onStartListening = { viewModel.startListening() },
        onStopListening = viewModel::stopListening,
        onBack = onBack
    )
}

@SuppressLint("MissingPermission")
@Composable
private fun MicrophoneTestDestination(viewModel: MicrophoneTestViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    BackHandler(onBack = onBack)
    MicrophoneTestScreen(
        state = state,
        listeningState = listeningState,
        onStartListening = { viewModel.startListening() },
        onStopListening = viewModel::stopListening,
        onUndo = viewModel::undo,
        onRestart = viewModel::restart,
        onBack = onBack
    )
}
