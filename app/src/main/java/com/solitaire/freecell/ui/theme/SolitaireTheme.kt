package com.solitaire.freecell.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R

@Immutable
data class CardBackStyle(
    val id: String,
    val primaryColor: Color,
    val accentColor: Color,
    val borderColor: Color,
)

@Immutable
data class SolitaireTableTheme(
    val id: String,
    @StringRes val nameResId: Int,
    val feltCenter: Color,
    val feltMid: Color,
    val feltEdge: Color,
    val hudSurface: Color,
    val hudBorder: Color,
    val cardPanelSurface: Color,
    val slotFill: Color,
    val slotBorder: Color,
    val foundationFill: Color,
    val foundationBorder: Color,
    val goldAccent: Color,
    val fluentBlue: Color,
    val cardFace: Color,
    val cardFaceBottom: Color,
    val cardBorder: Color,
    val cardRed: Color,
    val cardBlack: Color,
    val selectionGlow: Color,
    val hintGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
) {
    fun feltBrush(): Brush = Brush.radialGradient(
        colors = listOf(feltCenter, feltMid, feltEdge),
    )
}

object ThemeRegistry {
    val ClassicGreenTheme = SolitaireTableTheme(
        id = "classic_green",
        nameResId = R.string.theme_classic_green,
        feltCenter = Color(0xFF1E7E45),
        feltMid = Color(0xFF145D33),
        feltEdge = Color(0xFF0A391E),
        hudSurface = Color(0xCC092E18),
        hudBorder = Color(0x33FFFFFF),
        cardPanelSurface = Color(0xB80C3D21),
        slotFill = Color(0x36041E0F),
        slotBorder = Color(0x52FFFFFF),
        foundationFill = Color(0x45052613),
        foundationBorder = Color(0x70F5C542),
        goldAccent = Color(0xFFF5C542),
        fluentBlue = Color(0xFF2B88D8),
        cardFace = Color(0xFFFFFFFF),
        cardFaceBottom = Color(0xFFF3F6F4),
        cardBorder = Color(0xFFCDD5D0),
        cardRed = Color(0xFFD32F2F),
        cardBlack = Color(0xFF1A2129),
        selectionGlow = Color(0xFFF5C542),
        hintGlow = Color(0xFF38BDF8),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCFE8D7),
    )

    val ClassicBlueCardBack = CardBackStyle(
        id = "classic_blue",
        primaryColor = Color(0xFF1A569D),
        accentColor = Color(0xFF64B5F6),
        borderColor = Color(0xFFFFFFFF),
    )

    val themes: List<SolitaireTableTheme> = listOf(ClassicGreenTheme)
    val cardBacks: List<CardBackStyle> = listOf(ClassicBlueCardBack)

    val defaultTheme: SolitaireTableTheme = ClassicGreenTheme

    fun themeById(id: String): SolitaireTableTheme =
        themes.firstOrNull { it.id == id } ?: defaultTheme
}

val LocalSolitaireTheme = staticCompositionLocalOf { ThemeRegistry.defaultTheme }

private val SolitaireTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun FreeCellSolitaireTheme(
    themeId: String = ThemeRegistry.defaultTheme.id,
    content: @Composable () -> Unit,
) {
    val solitaireTheme = ThemeRegistry.themeById(themeId)
    val colorScheme = darkColorScheme(
        primary = solitaireTheme.fluentBlue,
        secondary = solitaireTheme.goldAccent,
        background = solitaireTheme.feltEdge,
        surface = solitaireTheme.hudSurface,
        onPrimary = Color.White,
        onSecondary = Color(0xFF1A1A1A),
        onBackground = solitaireTheme.textPrimary,
        onSurface = solitaireTheme.textPrimary,
    )

    CompositionLocalProvider(LocalSolitaireTheme provides solitaireTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SolitaireTypography,
            content = content,
        )
    }
}
