package com.solitaire.freecell.ui.theme

import android.os.Build
import androidx.annotation.StringRes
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.data.ThemeMode

@Immutable
data class CardBackStyle(
    val id: String,
    val primaryColor: Color,
    val accentColor: Color,
    val borderColor: Color,
)

@Immutable
data class AppThemePreset(
    val id: String,
    @StringRes val nameResId: Int,
    val previewPrimary: Color,
    val previewTable: Color,
    val previewCard: Color,
)

@Immutable
data class SolitaireCardPalette(
    val themeId: String,
    val tableCenter: Color,
    val tableEdge: Color,
    val cardFace: Color,
    val cardFaceBottom: Color,
    val cardBorder: Color,
    val cardRed: Color,
    val cardBlack: Color,
    val slotContainer: Color,
    val slotBorder: Color,
    val foundationContainer: Color,
    val foundationBorder: Color,
    val selectionBlue: Color,
    val dropTargetColor: Color,
    val hintColor: Color,
    val xpGold: Color,
) {
    fun tableBrush(): Brush = Brush.verticalGradient(
        colors = listOf(tableCenter, tableEdge),
    )
}

object ThemeRegistry {
    const val THEME_MATERIAL_YOU = "material_you"
    const val THEME_CLASSIC_EMERALD = "classic_emerald"
    const val THEME_MIDNIGHT_OCEAN = "midnight_ocean"
    const val THEME_WARM_SAND = "warm_sand"
    const val THEME_AMOLED_MINIMAL = "amoled_minimal"

    val presets: List<AppThemePreset> = listOf(
        AppThemePreset(
            id = THEME_MATERIAL_YOU,
            nameResId = R.string.theme_material_you,
            previewPrimary = Color(0xFF1D6B4F),
            previewTable = Color(0xFFEAF3ED),
            previewCard = Color(0xFFFFFFFF),
        ),
        AppThemePreset(
            id = THEME_CLASSIC_EMERALD,
            nameResId = R.string.theme_classic_emerald,
            previewPrimary = Color(0xFF1B7443),
            previewTable = Color(0xFF135732),
            previewCard = Color(0xFFFFFDF7),
        ),
        AppThemePreset(
            id = THEME_MIDNIGHT_OCEAN,
            nameResId = R.string.theme_midnight_ocean,
            previewPrimary = Color(0xFF2872B8),
            previewTable = Color(0xFF16314D),
            previewCard = Color(0xFFF8FBFF),
        ),
        AppThemePreset(
            id = THEME_WARM_SAND,
            nameResId = R.string.theme_warm_sand,
            previewPrimary = Color(0xFF9C5427),
            previewTable = Color(0xFFEDE0D0),
            previewCard = Color(0xFFFDF8F0),
        ),
        AppThemePreset(
            id = THEME_AMOLED_MINIMAL,
            nameResId = R.string.theme_amoled_minimal,
            previewPrimary = Color(0xFF4B6285),
            previewTable = Color(0xFF000000),
            previewCard = Color(0xFF1A1E24),
        ),
    )

    val ClassicBlueCardBack = CardBackStyle(
        id = "classic_blue",
        primaryColor = Color(0xFF1A569D),
        accentColor = Color(0xFF64B5F6),
        borderColor = Color(0xFFFFFFFF),
    )

    val cardBacks: List<CardBackStyle> = listOf(ClassicBlueCardBack)
}

private val MaterialYouFallbackLight: ColorScheme = lightColorScheme(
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

private val MaterialYouFallbackDark: ColorScheme = darkColorScheme(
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

private val EmeraldLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF146C3E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9DF5BD),
    onPrimaryContainer = Color(0xFF002110),
    secondary = Color(0xFF476351),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC9E9D2),
    onSecondaryContainer = Color(0xFF042012),
    tertiary = Color(0xFFB68300),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE08D),
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFE3F2E8),
    onBackground = Color(0xFF122118),
    surface = Color(0xFFE3F2E8),
    onSurface = Color(0xFF122118),
    onSurfaceVariant = Color(0xFF3A4D41),
    surfaceContainerLowest = Color(0xFFF7FCF8),
    surfaceContainerLow = Color(0xFFD7ECDE),
    surfaceContainer = Color(0xFFCEE5D6),
    surfaceContainerHigh = Color(0xFFC4DFCE),
    surfaceContainerHighest = Color(0xFFBAD8C5),
    outlineVariant = Color(0xFF9ABAA7),
)

private val EmeraldDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF82DB9F),
    onPrimary = Color(0xFF00391D),
    primaryContainer = Color(0xFF0A542E),
    onPrimaryContainer = Color(0xFFB3F7C8),
    secondary = Color(0xFFB0CEB8),
    onSecondary = Color(0xFF1C3626),
    secondaryContainer = Color(0xFF18452C),
    onSecondaryContainer = Color(0xFFCCEAD4),
    tertiary = Color(0xFFF5C542),
    onTertiary = Color(0xFF312200),
    tertiaryContainer = Color(0xFF564208),
    onTertiaryContainer = Color(0xFFFFE59D),
    background = Color(0xFF0C3820),
    onBackground = Color(0xFFE8F5EC),
    surface = Color(0xFF0C3820),
    onSurface = Color(0xFFE8F5EC),
    onSurfaceVariant = Color(0xFFB7D6C1),
    surfaceContainerLowest = Color(0xFF082716),
    surfaceContainerLow = Color(0xFF0E4427),
    surfaceContainer = Color(0xFF124D2D),
    surfaceContainerHigh = Color(0xFF175734),
    surfaceContainerHighest = Color(0xFF1E633D),
    outlineVariant = Color(0xFF387551),
)

private val OceanLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1C60A5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2E4FF),
    onPrimaryContainer = Color(0xFF001C3A),
    secondary = Color(0xFF4F6078),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E4FE),
    onSecondaryContainer = Color(0xFF0B1D32),
    tertiary = Color(0xFF35677D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBDE9FF),
    onTertiaryContainer = Color(0xFF001F2A),
    background = Color(0xFFE5EFF9),
    onBackground = Color(0xFF141D28),
    surface = Color(0xFFE5EFF9),
    onSurface = Color(0xFF141D28),
    onSurfaceVariant = Color(0xFF414C5A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFDAE6F3),
    surfaceContainer = Color(0xFFD1DFEE),
    surfaceContainerHigh = Color(0xFFC8D8E9),
    surfaceContainerHighest = Color(0xFFBFD0E3),
    outlineVariant = Color(0xFFA4B6CA),
)

private val OceanDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF9AC8FF),
    onPrimary = Color(0xFF00315D),
    primaryContainer = Color(0xFF0C4880),
    onPrimaryContainer = Color(0xFFD2E4FF),
    secondary = Color(0xFFB7C8E0),
    onSecondary = Color(0xFF213247),
    secondaryContainer = Color(0xFF1A3552),
    onSecondaryContainer = Color(0xFFD3E4FE),
    tertiary = Color(0xFF9CD0EA),
    onTertiary = Color(0xFF003547),
    tertiaryContainer = Color(0xFF164C62),
    onTertiaryContainer = Color(0xFFBDE9FF),
    background = Color(0xFF0E2136),
    onBackground = Color(0xFFE5EFFA),
    surface = Color(0xFF0E2136),
    onSurface = Color(0xFFE5EFFA),
    onSurfaceVariant = Color(0xFFB2C7DF),
    surfaceContainerLowest = Color(0xFF091727),
    surfaceContainerLow = Color(0xFF122A44),
    surfaceContainer = Color(0xFF163250),
    surfaceContainerHigh = Color(0xFF1C3C5E),
    surfaceContainerHighest = Color(0xFF23466C),
    outlineVariant = Color(0xFF3E6185),
)

private val WarmSandLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF944B1E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC7),
    onPrimaryContainer = Color(0xFF331300),
    secondary = Color(0xFF755847),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBC7),
    onSecondaryContainer = Color(0xFF2B170A),
    tertiary = Color(0xFF67602A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEEE4A2),
    onTertiaryContainer = Color(0xFF201C00),
    background = Color(0xFFF3EAE0),
    onBackground = Color(0xFF221A14),
    surface = Color(0xFFF3EAE0),
    onSurface = Color(0xFF221A14),
    onSurfaceVariant = Color(0xFF53443A),
    surfaceContainerLowest = Color(0xFFFFFBF7),
    surfaceContainerLow = Color(0xFFEBE0D4),
    surfaceContainer = Color(0xFFE4D8CB),
    surfaceContainerHigh = Color(0xFFDDD0C2),
    surfaceContainerHighest = Color(0xFFD6C8B9),
    outlineVariant = Color(0xFFC8B8A7),
)

private val WarmSandDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB68E),
    onPrimary = Color(0xFF562100),
    primaryContainer = Color(0xFF753409),
    onPrimaryContainer = Color(0xFFFFDBC7),
    secondary = Color(0xFFE4BFA9),
    onSecondary = Color(0xFF422B1D),
    secondaryContainer = Color(0xFF423127),
    onSecondaryContainer = Color(0xFFFFDBC7),
    tertiary = Color(0xFFD2C888),
    onTertiary = Color(0xFF363102),
    tertiaryContainer = Color(0xFF4E4815),
    onTertiaryContainer = Color(0xFFEEE4A2),
    background = Color(0xFF1F1713),
    onBackground = Color(0xFFF3E7DD),
    surface = Color(0xFF1F1713),
    onSurface = Color(0xFFF3E7DD),
    onSurfaceVariant = Color(0xFFD5C3B6),
    surfaceContainerLowest = Color(0xFF16100C),
    surfaceContainerLow = Color(0xFF281F1A),
    surfaceContainer = Color(0xFF2F251F),
    surfaceContainerHigh = Color(0xFF3A2F28),
    surfaceContainerHighest = Color(0xFF463931),
    outlineVariant = Color(0xFF66564B),
)

private val AmoledLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2B5EA7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E4FF),
    onPrimaryContainer = Color(0xFF001B3F),
    secondary = Color(0xFF545F71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E3F8),
    onSecondaryContainer = Color(0xFF111C2B),
    tertiary = Color(0xFF4A607B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2E4FF),
    onTertiaryContainer = Color(0xFF041D34),
    background = Color(0xFFF8F9FB),
    onBackground = Color(0xFF16181C),
    surface = Color(0xFFF8F9FB),
    onSurface = Color(0xFF16181C),
    onSurfaceVariant = Color(0xFF464A52),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F3F6),
    surfaceContainer = Color(0xFFEBEEF2),
    surfaceContainerHigh = Color(0xFFE4E8ED),
    surfaceContainerHighest = Color(0xFFDDE2E8),
    outlineVariant = Color(0xFFC5CBD4),
)

private val AmoledDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF002E69),
    primaryContainer = Color(0xFF174587),
    onPrimaryContainer = Color(0xFFD9E4FF),
    secondary = Color(0xFFBCC7DC),
    onSecondary = Color(0xFF263141),
    secondaryContainer = Color(0xFF1E242D),
    onSecondaryContainer = Color(0xFFD8E3F8),
    tertiary = Color(0xFF9AC7F5),
    onTertiary = Color(0xFF003356),
    tertiaryContainer = Color(0xFF1E3B56),
    onTertiaryContainer = Color(0xFFD2E4FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF0F2F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFFB3B8C2),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0C0E11),
    surfaceContainer = Color(0xFF13161B),
    surfaceContainerHigh = Color(0xFF1D2126),
    surfaceContainerHighest = Color(0xFF282D34),
    outlineVariant = Color(0xFF3E444D),
)

val LocalSolitaireCardPalette = staticCompositionLocalOf {
    SolitaireCardPalette(
        themeId = ThemeRegistry.THEME_MATERIAL_YOU,
        tableCenter = Color(0xFFF6FBF6),
        tableEdge = Color(0xFFEAEFEA),
        cardFace = Color(0xFFFFFFFF),
        cardFaceBottom = Color(0xFFF6F8F6),
        cardBorder = Color(0xFFCFD6D1),
        cardRed = Color(0xFFDC1B24),
        cardBlack = Color(0xFF141820),
        slotContainer = Color(0xFFEAEFEA),
        slotBorder = Color(0xFFBFC9C2),
        foundationContainer = Color(0xFFD5F0E3),
        foundationBorder = Color(0xFF1D6B4F),
        selectionBlue = Color(0xFF1E88E5),
        dropTargetColor = Color(0xFF1D6B4F),
        hintColor = Color(0xFFD98A00),
        xpGold = Color(0xFFD99B00),
    )
}

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@OptIn(ExperimentalTextApi::class)
val GoogleSansFontFamily: FontFamily = FontFamily(
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

private val BaseTypography = Typography()

private val SolitaireTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = GoogleSansFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = GoogleSansFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = GoogleSansFontFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = GoogleSansFontFamily),
    headlineMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = GoogleSansFontFamily),
    titleLarge = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = GoogleSansFontFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = GoogleSansFontFamily),
    bodyMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = GoogleSansFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = GoogleSansFontFamily),
    labelMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = GoogleSansFontFamily),
)

@Composable
fun FreeCellSolitaireTheme(
    themeId: String = ThemeRegistry.THEME_MATERIAL_YOU,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    cardThemeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val isDarkCards = when (cardThemeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when (themeId) {
        ThemeRegistry.THEME_CLASSIC_EMERALD -> if (isDarkTheme) EmeraldDarkScheme else EmeraldLightScheme
        ThemeRegistry.THEME_MIDNIGHT_OCEAN -> if (isDarkTheme) OceanDarkScheme else OceanLightScheme
        ThemeRegistry.THEME_WARM_SAND -> if (isDarkTheme) WarmSandDarkScheme else WarmSandLightScheme
        ThemeRegistry.THEME_AMOLED_MINIMAL -> if (isDarkTheme) AmoledDarkScheme else AmoledLightScheme
        else -> when {
            useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            isDarkTheme -> MaterialYouFallbackDark
            else -> MaterialYouFallbackLight
        }
    }

    val cardPalette = buildCardPalette(
        themeId = themeId,
        isDarkTheme = isDarkTheme,
        isDarkCards = isDarkCards,
        colorScheme = colorScheme,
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

private fun buildCardPalette(
    themeId: String,
    isDarkTheme: Boolean,
    isDarkCards: Boolean,
    colorScheme: ColorScheme,
): SolitaireCardPalette {
    val selectionBlue = if (isDarkTheme) Color(0xFF64B5F6) else Color(0xFF1976D2)
    val hintGold = if (isDarkTheme) Color(0xFFFFCA28) else Color(0xFFE68A00)

    return when (themeId) {
        ThemeRegistry.THEME_CLASSIC_EMERALD -> SolitaireCardPalette(
            themeId = themeId,
            tableCenter = if (isDarkTheme) Color(0xFF1B6E41) else Color(0xFFE7F5EC),
            tableEdge = if (isDarkTheme) Color(0xFF0A361E) else Color(0xFFD5EBDD),
            cardFace = if (isDarkCards) Color(0xFF17221B) else Color(0xFFFFFDF7),
            cardFaceBottom = if (isDarkCards) Color(0xFF111914) else Color(0xFFF6F2E7),
            cardBorder = when {
                isDarkCards -> Color(0xFF314438)
                isDarkTheme -> Color(0xFFD2D7D3)
                else -> Color(0xFFB8CBBF)
            },
            cardRed = if (isDarkCards) Color(0xFFFF5258) else Color(0xFFE01E26),
            cardBlack = if (isDarkCards) Color(0xFFEAF2EC) else Color(0xFF121814),
            slotContainer = if (isDarkTheme) Color(0x3D041C0E) else Color(0xFFCEE3D6),
            slotBorder = if (isDarkTheme) Color(0x5CE8F5EC) else Color(0xFF93B39F),
            foundationContainer = if (isDarkTheme) Color(0x52082E18) else Color(0xFFBCE4CB),
            foundationBorder = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFB58200),
            selectionBlue = selectionBlue,
            dropTargetColor = if (isDarkTheme) Color(0xFF82DB9F) else Color(0xFF146C3E),
            hintColor = hintGold,
            xpGold = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFB58200),
        )

        ThemeRegistry.THEME_MIDNIGHT_OCEAN -> SolitaireCardPalette(
            themeId = themeId,
            tableCenter = if (isDarkTheme) Color(0xFF18385C) else Color(0xFFEAF2FA),
            tableEdge = if (isDarkTheme) Color(0xFF0B1C30) else Color(0xFFD7E5F4),
            cardFace = if (isDarkCards) Color(0xFF18222E) else Color(0xFFF9FCFF),
            cardFaceBottom = if (isDarkCards) Color(0xFF111923) else Color(0xFFEEF4FB),
            cardBorder = when {
                isDarkCards -> Color(0xFF33455C)
                isDarkTheme -> Color(0xFFC8D5E3)
                else -> Color(0xFFB6C7DA)
            },
            cardRed = if (isDarkCards) Color(0xFFFF5664) else Color(0xFFE22434),
            cardBlack = if (isDarkCards) Color(0xFFE7EFF8) else Color(0xFF111B26),
            slotContainer = if (isDarkTheme) Color(0x3D061221) else Color(0xFFD2E1F0),
            slotBorder = if (isDarkTheme) Color(0x59D2E4FF) else Color(0xFF97AEC7),
            foundationContainer = if (isDarkTheme) Color(0x520B2746) else Color(0xFFC2DCFA),
            foundationBorder = if (isDarkTheme) Color(0xFF8EC2FF) else Color(0xFF1C60A5),
            selectionBlue = if (isDarkTheme) Color(0xFF7CC4FF) else Color(0xFF1565C0),
            dropTargetColor = colorScheme.primary,
            hintColor = hintGold,
            xpGold = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFC98A00),
        )

        ThemeRegistry.THEME_WARM_SAND -> SolitaireCardPalette(
            themeId = themeId,
            tableCenter = if (isDarkTheme) Color(0xFF2B201A) else Color(0xFFF6EFE7),
            tableEdge = if (isDarkTheme) Color(0xFF19120E) else Color(0xFFE8DDD0),
            cardFace = if (isDarkCards) Color(0xFF241D18) else Color(0xFFFFFAF2),
            cardFaceBottom = if (isDarkCards) Color(0xFF1A1511) else Color(0xFFF5ECE0),
            cardBorder = when {
                isDarkCards -> Color(0xFF473A32)
                isDarkTheme -> Color(0xFFDCCFC2)
                else -> Color(0xFFCBBBA9)
            },
            cardRed = if (isDarkCards) Color(0xFFFF5A54) else Color(0xFFC92228),
            cardBlack = if (isDarkCards) Color(0xFFF3EAE1) else Color(0xFF1E1612),
            slotContainer = if (isDarkTheme) Color(0x47120C09) else Color(0xFFE5D9CB),
            slotBorder = if (isDarkTheme) Color(0x59E4BFA9) else Color(0xFFB5A391),
            foundationContainer = if (isDarkTheme) Color(0x52442716) else Color(0xFFF7D5C1),
            foundationBorder = if (isDarkTheme) Color(0xFFFFB68E) else Color(0xFF944B1E),
            selectionBlue = selectionBlue,
            dropTargetColor = colorScheme.primary,
            hintColor = hintGold,
            xpGold = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFB07800),
        )

        ThemeRegistry.THEME_AMOLED_MINIMAL -> SolitaireCardPalette(
            themeId = themeId,
            tableCenter = if (isDarkTheme) Color(0xFF000000) else Color(0xFFF8F9FB),
            tableEdge = if (isDarkTheme) Color(0xFF000000) else Color(0xFFEEF1F5),
            cardFace = if (isDarkCards) Color(0xFF1B1F26) else Color(0xFFFFFFFF),
            cardFaceBottom = if (isDarkCards) Color(0xFF13161C) else Color(0xFFF5F6F8),
            cardBorder = if (isDarkCards) Color(0xFF38404D) else Color(0xFFC8CFD8),
            cardRed = if (isDarkCards) Color(0xFFFF5258) else Color(0xFFDC1B24),
            cardBlack = if (isDarkCards) Color(0xFFE8EDF5) else Color(0xFF101318),
            slotContainer = if (isDarkTheme) Color(0xFF090B0E) else Color(0xFFEAECEF),
            slotBorder = if (isDarkTheme) Color(0xFF262C35) else Color(0xFFBCC4CF),
            foundationContainer = if (isDarkTheme) Color(0xFF0D131D) else Color(0xFFD8E4FA),
            foundationBorder = if (isDarkTheme) Color(0xFFA8C7FA) else Color(0xFF2B5EA7),
            selectionBlue = if (isDarkTheme) Color(0xFF70B8FF) else Color(0xFF1976D2),
            dropTargetColor = colorScheme.primary,
            hintColor = hintGold,
            xpGold = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFC98A00),
        )

        else -> SolitaireCardPalette(
            themeId = ThemeRegistry.THEME_MATERIAL_YOU,
            tableCenter = colorScheme.background,
            tableEdge = colorScheme.surfaceContainerLow,
            cardFace = when {
                isDarkCards -> Color(0xFF1D221F)
                isDarkTheme -> Color(0xFFF6F6F2)
                else -> Color(0xFFFFFFFF)
            },
            cardFaceBottom = when {
                isDarkCards -> Color(0xFF141816)
                isDarkTheme -> Color(0xFFECECE6)
                else -> Color(0xFFF6F8F6)
            },
            cardBorder = when {
                isDarkCards -> Color(0xFF3A433E)
                isDarkTheme -> Color(0xFFD2D7D3)
                else -> colorScheme.outlineVariant
            },
            cardRed = if (isDarkCards) Color(0xFFFF5258) else Color(0xFFDC1B24),
            cardBlack = if (isDarkCards) Color(0xFFEAF0EC) else Color(0xFF141820),
            slotContainer = colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
            slotBorder = colorScheme.outlineVariant,
            foundationContainer = colorScheme.primaryContainer.copy(alpha = 0.55f),
            foundationBorder = colorScheme.primary,
            selectionBlue = selectionBlue,
            dropTargetColor = colorScheme.primary,
            hintColor = hintGold,
            xpGold = if (isDarkTheme) Color(0xFFF5C542) else Color(0xFFC98A00),
        )
    }
}
