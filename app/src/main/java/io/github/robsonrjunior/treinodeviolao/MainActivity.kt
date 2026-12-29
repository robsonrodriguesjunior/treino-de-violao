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
import io.github.robsonrjunior.treinodeviolao.ui.chords.ChordScreen
import io.github.robsonrjunior.treinodeviolao.ui.chords.ChordViewModel
import io.github.robsonrjunior.treinodeviolao.ui.microphonetest.MicrophoneTestScreen
import io.github.robsonrjunior.treinodeviolao.ui.microphonetest.MicrophoneTestViewModel
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme
import io.github.robsonrjunior.treinodeviolao.ui.tuner.TunerScreen
import io.github.robsonrjunior.treinodeviolao.ui.tuner.TunerViewModel

private enum class Destination { CHORDS, TUNER, MICROPHONE_TEST }

class MainActivity : ComponentActivity() {
    private val chordViewModel: ChordViewModel by viewModels()
    private val tunerViewModel: TunerViewModel by viewModels()
    private val microphoneTestViewModel: MicrophoneTestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TreinoDeViolaoTheme {
                AppContent(chordViewModel, tunerViewModel, microphoneTestViewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        chordViewModel.stopListening()
        tunerViewModel.stopListening()
        microphoneTestViewModel.stopListening()
    }
}

@Composable
private fun AppContent(
    chordViewModel: ChordViewModel,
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
    onOpenMicrophoneTest: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    ChordScreen(
        state = state,
        listeningState = listeningState,
        onFilterSelected = viewModel::selectFilter,
        onChordSelected = viewModel::selectChord,
        onModeSelected = viewModel::selectMode,
        onRestartStrings = viewModel::restartStrings,
        onStartListening = { viewModel.startListening() },
        onStopListening = viewModel::stopListening,
        onOpenTuner = onOpenTuner,
        onOpenMicrophoneTest = onOpenMicrophoneTest,
        onPlayChord = viewModel::playChord
    )
}

@SuppressLint("MissingPermission")
@Composable
private fun TunerDestination(viewModel: TunerViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    BackHandler(onBack = onBack)
    TunerScreen(
        state = state,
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
