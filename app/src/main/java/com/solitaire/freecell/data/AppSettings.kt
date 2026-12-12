package com.solitaire.freecell.data

import com.solitaire.freecell.ui.i18n.AppLanguage
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
data class AppSettings(
    val language: AppLanguage = AppLanguage.POLISH,
    val autoSafeMove: Boolean = false,
    val doubleTapSmartMove: Boolean = true,
    val showAutoCompleteButton: Boolean = false,
    val showTimerAndScore: Boolean = true,
    val zenMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val selectedThemeId: String = "material_you",
    val selectedCardBackId: String = "classic_blue",
    val soundEnabled: Boolean = true,
)
