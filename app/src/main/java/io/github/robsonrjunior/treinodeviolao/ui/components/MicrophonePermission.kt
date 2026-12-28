package io.github.robsonrjunior.treinodeviolao.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

class MicrophonePermission(
    val wasDenied: Boolean,
    val runWhenGranted: () -> Unit,
    val openSettings: () -> Unit
)

@Composable
fun rememberMicrophonePermission(onGranted: () -> Unit): MicrophonePermission {
    val context = LocalContext.current
    var wasDenied by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        wasDenied = !isGranted
        if (isGranted) onGranted()
    }
    return MicrophonePermission(
        wasDenied = wasDenied,
        runWhenGranted = {
            if (context.canRecordAudio()) {
                wasDenied = false
                onGranted()
            } else {
                launcher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        openSettings = {
            val packageUri = Uri.fromParts("package", context.packageName, null)
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            )
        }
    )
}

private fun Context.canRecordAudio(): Boolean = ContextCompat.checkSelfPermission(
    this,
    Manifest.permission.RECORD_AUDIO
) == PackageManager.PERMISSION_GRANTED
