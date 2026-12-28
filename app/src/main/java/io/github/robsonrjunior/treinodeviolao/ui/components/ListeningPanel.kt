package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.ui.ListeningState
import kotlin.math.log10
import kotlin.math.max

private const val QUIETEST_DECIBELS = -60f

@Composable
fun ListeningPanel(
    state: ListeningState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val permission = rememberMicrophonePermission(onGranted = onStart)
    KeepScreenOn(isEnabled = state.isListening)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.isListening) {
            LinearProgressIndicator(
                progress = { levelFraction(state.level) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { }
            )
            OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.stop_listening))
            }
        } else {
            Button(onClick = permission.runWhenGranted, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.start_listening))
            }
        }
        if (state.isNoisy) StatusText(stringResource(R.string.too_noisy))
        if (state.hasFailed) StatusText(stringResource(R.string.microphone_unavailable))
        if (permission.wasDenied && !state.isListening) {
            StatusText(stringResource(R.string.microphone_permission_needed))
            TextButton(onClick = permission.openSettings) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun KeepScreenOn(isEnabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isEnabled) {
        view.keepScreenOn = isEnabled
        onDispose { view.keepScreenOn = false }
    }
}

private fun levelFraction(level: Float): Float {
    val decibels = 20 * log10(max(level, 1e-6f))
    return ((decibels - QUIETEST_DECIBELS) / -QUIETEST_DECIBELS).coerceIn(0f, 1f)
}
