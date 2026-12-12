package com.solitaire.freecell

import android.app.Application
import com.solitaire.freecell.data.NoOpSoundManager
import com.solitaire.freecell.data.SolitaireStorage
import com.solitaire.freecell.data.SoundManager

class SolitaireContainer(application: Application) {
    val storage: SolitaireStorage by lazy { SolitaireStorage(application.applicationContext) }
    val soundManager: SoundManager by lazy { NoOpSoundManager() }
}

class FreeCellApplication : Application() {
    lateinit var container: SolitaireContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = SolitaireContainer(this)
    }
}
