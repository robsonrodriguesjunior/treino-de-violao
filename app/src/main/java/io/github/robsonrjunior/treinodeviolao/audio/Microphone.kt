package io.github.robsonrjunior.treinodeviolao.audio

import android.Manifest
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

class Microphone(private val context: Context) {
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun blocks(blockSize: Int): Flow<FloatArray> = flow {
        val recorder = createRecorder(blockSize)
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED)
            recorder.startRecording()
            while (currentCoroutineContext().isActive) {
                emit(readBlock(recorder, blockSize))
            }
        } finally {
            recorder.release()
        }
    }.flowOn(Dispatchers.IO)

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private fun createRecorder(blockSize: Int): AudioRecord {
        val minimumBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_FLOAT
        )
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .build()
        return AudioRecord.Builder()
            .setAudioSource(preferredSource())
            .setAudioFormat(format)
            .setBufferSizeInBytes(max(minimumBytes, blockSize * Float.SIZE_BYTES * BUFFERED_BLOCKS))
            .build()
    }

    private fun preferredSource(): Int {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val supportsUnprocessed = audioManager
            .getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
            .toBoolean()
        return if (supportsUnprocessed) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }
    }

    private fun readBlock(recorder: AudioRecord, blockSize: Int): FloatArray {
        val block = FloatArray(blockSize)
        var filled = 0
        while (filled < blockSize) {
            val count = recorder.read(block, filled, blockSize - filled, AudioRecord.READ_BLOCKING)
            check(count > 0)
            filled += count
        }
        return block
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        private const val BUFFERED_BLOCKS = 8
    }
}
