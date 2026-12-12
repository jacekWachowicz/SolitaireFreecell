package com.solitaire.freecell.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.data.ThemeMode

@Immutable
data class CardBackStyle(
    val id: String,
    val primaryColor: Color,
    val accentColor: Color,
    val borderColor: Color,
)

@Immutable
data class SolitaireCardPalette(
    val cardFace: Color,
    val cardFaceBottom: Color,
    val cardBorder: Color,
    val cardRed: Color,
    val cardBlack: Color,
    val slotContainer: Color,
    val slotBorder: Color,
    val foundationContainer: Color,
    val foundationBorder: Color,
    val selectionColor: Color,
    val hintColor: Color,
    val xpGold: Color,
)

object ThemeRegistry {
    val ClassicBlueCardBack = CardBackStyle(
        id = "classic_blue",
        primaryColor = Color(0xFF1A569D),
        accentColor = Color(0xFF64B5F6),
        borderColor = Color(0xFFFFFFFF),
    )

    val cardBacks: List<CardBackStyle> = listOf(ClassicBlueCardBack)
}

private val FallbackLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1D6B4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA7F2D0),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF4C6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEE9DA),
    onSecondaryContainer = Color(0xFF092017),
    tertiary = Color(0xFF3E6374),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1E8FC),
    onTertiaryContainer = Color(0xFF001F2A),
    background = Color(0xFFF6FBF6),
    onBackground = Color(0xFF171D1A),
    surface = Color(0xFFF6FBF6),
    onSurface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFFDBE5DD),
    onSurfaceVariant = Color(0xFF404943),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5F0),
    surfaceContainer = Color(0xFFEAEFEA),
    surfaceContainerHigh = Color(0xFFE4EAE5),
    surfaceContainerHighest = Color(0xFFDFE4DF),
    outline = Color(0xFF707973),
    outlineVariant = Color(0xFFBFC9C2),
)

private val FallbackDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF8CD5B5),
    onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF005139),
    onPrimaryContainer = Color(0xFFA7F2D0),
    secondary = Color(0xFFB3CCBE),
    onSecondary = Color(0xFF1E352B),
    secondaryContainer = Color(0xFF354B41),
    onSecondaryContainer = Color(0xFFCEE9DA),
    tertiary = Color(0xFFA6CCE0),
    onTertiary = Color(0xFF093544),
    tertiaryContainer = Color(0xFF254B5C),
    onTertiaryContainer = Color(0xFFC1E8FC),
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFDFE4DF),
    surface = Color(0xFF0F1512),
    onSurface = Color(0xFFDFE4DF),
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Color(0xFFBFC9C2),
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = Color(0xFF171D1A),
    surfaceContainer = Color(0xFF1B211E),
    surfaceContainerHigh = Color(0xFF262B28),
    surfaceContainerHighest = Color(0xFF303632),
    outline = Color(0xFF89938C),
    outlineVariant = Color(0xFF404943),
)

val LocalSolitaireCardPalette = staticCompositionLocalOf {
    SolitaireCardPalette(
        cardFace = Color(0xFFFFFFFF),
        cardFaceBottom = Color(0xFFF6F8F6),
        cardBorder = Color(0xFFCFD6D1),
        cardRed = Color(0xFFC62828),
        cardBlack = Color(0xFF1A1E24),
        slotContainer = Color(0xFFEAEFEA),
        slotBorder = Color(0xFFBFC9C2),
        foundationContainer = Color(0xFFD5F0E3),
        foundationBorder = Color(0xFF1D6B4F),
        selectionColor = Color(0xFF1D6B4F),
        hintColor = Color(0xFF3E6374),
        xpGold = Color(0xFFD99B00),
    )
}

val LocalIsDarkTheme = staticCompositionLocalOf { false }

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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDarkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    val cardPalette = SolitaireCardPalette(
        cardFace = if (isDarkTheme) Color(0xFFF6F6F2) else Color(0xFFFFFFFF),
        cardFaceBottom = if (isDarkTheme) Color(0xFFECECE6) else Color(0xFFF7F8F7),
        cardBorder = if (isDarkTheme) Color(0xFF454B47) else colorScheme.outlineVariant,
        cardRed = Color(0xFFC62828),
        cardBlack = Color(0xFF1A1E24),
        slotContainer = colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        slotBorder = colorScheme.outlineVariant,
        foundationContainer = colorScheme.primaryContainer.copy(alpha = 0.45f),
        foundationBorder = colorScheme.primary.copy(alpha = 0.45f),
        selectionColor = colorScheme.primary,
        hintColor = colorScheme.tertiary,
        xpGold = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFC98A00),
    )

    CompositionLocalProvider(
        LocalSolitaireCardPalette provides cardPalette,
        LocalIsDarkTheme provides isDarkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SolitaireTypography,
            content = content,
        )
    }
}
