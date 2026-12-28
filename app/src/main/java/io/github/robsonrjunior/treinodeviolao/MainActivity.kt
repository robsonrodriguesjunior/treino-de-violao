package io.github.robsonrjunior.treinodeviolao

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.robsonrjunior.treinodeviolao.ui.chords.ChordScreen
import io.github.robsonrjunior.treinodeviolao.ui.chords.ChordViewModel
import io.github.robsonrjunior.treinodeviolao.ui.theme.TreinoDeViolaoTheme

class MainActivity : ComponentActivity() {
    private val chordViewModel: ChordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TreinoDeViolaoTheme {
                ChordDestination(chordViewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        chordViewModel.stopListening()
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun ChordDestination(viewModel: ChordViewModel) {
    val state by viewModel.state.collectAsState()
    val listeningState by viewModel.listeningState.collectAsState()
    ChordScreen(
        state = state,
        listeningState = listeningState,
        onFilterSelected = viewModel::selectFilter,
        onChordSelected = viewModel::selectChord,
        onStartListening = { viewModel.startListening() },
        onStopListening = viewModel::stopListening
    )
}
