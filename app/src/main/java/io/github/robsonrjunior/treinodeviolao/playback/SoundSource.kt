package io.github.robsonrjunior.treinodeviolao.playback

interface SoundSource {
    val endFrame: Long?

    fun render(block: FloatArray)
}

class SingleSound(private val samples: FloatArray) : SoundSource {
    private var renderedFrames = 0

    override val endFrame: Long = samples.size.toLong()

    override fun render(block: FloatArray) {
        for (index in block.indices) {
            block[index] = samples.getOrElse(renderedFrames + index) { 0f }
        }
        renderedFrames += block.size
    }
}
