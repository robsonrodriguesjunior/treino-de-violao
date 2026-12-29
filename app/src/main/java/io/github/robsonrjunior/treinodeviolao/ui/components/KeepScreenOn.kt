package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

@Composable
fun KeepScreenOn(isEnabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isEnabled) {
        view.keepScreenOn = isEnabled
        onDispose { view.keepScreenOn = false }
    }
}
