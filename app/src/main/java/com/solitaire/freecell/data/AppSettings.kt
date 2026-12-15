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
    val language: AppLanguage = AppLanguage.SYSTEM,
    val autoSafeMove: Boolean = true,
    val doubleTapSmartMove: Boolean = true,
    val showTimerAndScore: Boolean = true,
    val zenMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cardThemeMode: ThemeMode = ThemeMode.LIGHT,
    val useDynamicColor: Boolean = true,
    val selectedThemeId: String = "material_you",
    val selectedCardBackId: String = "classic_blue",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val homeAnimationsEnabled: Boolean = true,
    val shuffleAnimationsEnabled: Boolean = true,
    val accessibleCards: Boolean = false,
    val debugOptionsEnabled: Boolean = false,
)
