package io.github.robsonrjunior.treinodeviolao.audio

interface AudioProcessor<out Event> {
    val level: Float
    val isNoisy: Boolean

    fun process(block: FloatArray): Event?
}
