package io.github.robsonrjunior.treinodeviolao

import android.app.Application
import io.github.robsonrjunior.treinodeviolao.progress.ProgressRepository

class GuitarApplication : Application() {
    val progressRepository: ProgressRepository by lazy { ProgressRepository(this) }
}

val Application.progressRepository: ProgressRepository
    get() = (this as GuitarApplication).progressRepository
