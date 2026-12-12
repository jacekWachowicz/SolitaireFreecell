package com.solitaire.freecell.data

interface SoundManager {
    fun playCardMove()
    fun playFoundation()
    fun playUndo()
    fun playWin()
    fun playInvalid()
}

class NoOpSoundManager : SoundManager {
    override fun playCardMove() = Unit
    override fun playFoundation() = Unit
    override fun playUndo() = Unit
    override fun playWin() = Unit
    override fun playInvalid() = Unit
}
