package com.solitaire.freecell.data

import com.solitaire.freecell.ui.i18n.AppLanguage
import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    val language: AppLanguage = AppLanguage.POLISH,
    val autoSafeMove: Boolean = true,
    val singleTapMove: Boolean = true,
    val showTimerAndScore: Boolean = true,
    val selectedThemeId: String = "classic_green",
    val selectedCardBackId: String = "classic_blue",
    val soundEnabled: Boolean = true,
)
