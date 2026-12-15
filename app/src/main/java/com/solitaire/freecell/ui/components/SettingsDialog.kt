package com.solitaire.freecell.ui.components

import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.data.AppSettings
import com.solitaire.freecell.data.ThemeMode
import com.solitaire.freecell.ui.i18n.AppLanguage
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.AppThemePreset
import com.solitaire.freecell.ui.theme.ThemeRegistry
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/jacekWachowicz/SolitaireFreecell"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: AppSettings,
    debugXpDelta: Long = 0L,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onCardThemeModeSelected: (ThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onHomeAnimationsChanged: (Boolean) -> Unit,
    onShuffleAnimationsChanged: (Boolean) -> Unit,
    onAccessibleCardsChanged: (Boolean) -> Unit,
    onZenModeChanged: (Boolean) -> Unit,
    onAutoSafeMoveChanged: (Boolean) -> Unit,
    onDoubleTapSmartMoveChanged: (Boolean) -> Unit,
    onShowTimerAndScoreChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onSoundEnabledChanged: (Boolean) -> Unit = {},
    onDebugOptionsChanged: (Boolean) -> Unit = {},
    onAdjustDebugXp: (Long) -> Unit = {},
    onResetDebugXp: () -> Unit = {},
    onOpenTutorial: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val versionDisplay = remember(context) {
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val name = info.versionName ?: "1.1.0"
            val buildCode = PackageInfoCompat.getLongVersionCode(info)
            "$name ($buildCode)"
        }.getOrNull() ?: "1.1.0 (2)"
    }

    val configuration = LocalConfiguration.current
    val maxDialogHeight = (configuration.screenHeightDp * 0.88f).coerceAtLeast(300f).dp
    val haptics = LocalSolitaireHaptics.current
    var versionTapCount by remember(settings.debugOptionsEnabled) { mutableIntStateOf(0) }

    ExpressiveModalDialog(
        onDismiss = onDismiss,
        zIndex = 200f,
    ) { requestDismiss ->
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .heightIn(max = maxDialogHeight),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Text(
                    text = appString(R.string.settings),
                    color = colors.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(16.dp))

                SectionTitle(appString(R.string.settings_language))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OptionChip(
                        label = appString(R.string.language_polish),
                        selected = settings.language == AppLanguage.POLISH,
                        onClick = { onLanguageSelected(AppLanguage.POLISH) },
                        modifier = Modifier.weight(1f),
                    )
                    OptionChip(
                        label = appString(R.string.language_english),
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                        modifier = Modifier.weight(1f),
                    )
                    OptionChip(
                        label = appString(R.string.language_system),
                        selected = settings.language == AppLanguage.SYSTEM,
                        onClick = { onLanguageSelected(AppLanguage.SYSTEM) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                SectionTitle(appString(R.string.settings_appearance))
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = appString(R.string.settings_table_theme),
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeRegistry.presets.forEach { preset ->
                        ThemePresetRow(
                            preset = preset,
                            selected = settings.selectedThemeId == preset.id,
                            onClick = { onThemeSelected(preset.id) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = appString(R.string.settings_theme_mode),
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OptionChip(
                        label = appString(R.string.theme_mode_system),
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f),
                    )
                    OptionChip(
                        label = appString(R.string.theme_mode_light),
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    OptionChip(
                        label = appString(R.string.theme_mode_dark),
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeSelected(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = appString(R.string.settings_card_theme_mode),
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OptionChip(
                        label = appString(R.string.theme_mode_system),
                        selected = settings.cardThemeMode == ThemeMode.SYSTEM,
                        onClick = { onCardThemeModeSelected(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f),
                    )
                    OptionChip(
                        label = appString(R.string.theme_mode_light),
                        selected = settings.cardThemeMode == ThemeMode.LIGHT,
                        onClick = { onCardThemeModeSelected(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    OptionChip(
                        label = appString(R.string.theme_mode_dark),
                        selected = settings.cardThemeMode == ThemeMode.DARK,
                        onClick = { onCardThemeModeSelected(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (
                    settings.selectedThemeId == ThemeRegistry.THEME_MATERIAL_YOU &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingToggleRow(
                        title = appString(R.string.settings_dynamic_color),
                        subtitle = appString(R.string.settings_dynamic_color_desc),
                        checked = settings.useDynamicColor,
                        onCheckedChange = onDynamicColorChanged,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    title = appString(R.string.settings_home_animations),
                    subtitle = appString(R.string.settings_home_animations_desc),
                    checked = settings.homeAnimationsEnabled,
                    onCheckedChange = onHomeAnimationsChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    title = appString(R.string.settings_shuffle_animations),
                    subtitle = appString(R.string.settings_shuffle_animations_desc),
                    checked = settings.shuffleAnimationsEnabled,
                    onCheckedChange = onShuffleAnimationsChanged,
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                SectionTitle(appString(R.string.settings_accessibility))
                Spacer(modifier = Modifier.height(8.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_accessible_cards),
                    subtitle = appString(R.string.settings_accessible_cards_desc),
                    checked = settings.accessibleCards,
                    onCheckedChange = onAccessibleCardsChanged,
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                SectionTitle(appString(R.string.settings_gameplay))
                Spacer(modifier = Modifier.height(8.dp))

                SettingToggleRow(
                    title = appString(R.string.zen_mode),
                    subtitle = appString(R.string.zen_mode_desc),
                    checked = settings.zenMode,
                    onCheckedChange = onZenModeChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_double_tap_move),
                    subtitle = appString(R.string.settings_double_tap_move_desc),
                    checked = settings.doubleTapSmartMove,
                    onCheckedChange = onDoubleTapSmartMoveChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_auto_safe_move),
                    subtitle = appString(R.string.settings_auto_safe_move_desc),
                    checked = settings.autoSafeMove,
                    onCheckedChange = onAutoSafeMoveChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_show_timer_score),
                    subtitle = null,
                    checked = settings.showTimerAndScore,
                    onCheckedChange = onShowTimerAndScoreChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_haptics),
                    subtitle = appString(R.string.settings_haptics_desc),
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChanged,
                    isHapticsMasterToggle = true,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_sound),
                    subtitle = appString(R.string.settings_sound_desc),
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundEnabledChanged,
                )

                Spacer(modifier = Modifier.height(12.dp))

                val tutorialInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        haptics?.selectionTick()
                        onOpenTutorial()
                    },
                    interactionSource = tutorialInteraction,
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressivePress(tutorialInteraction, pressedScale = 0.96f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appString(R.string.tutorial_title),
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appString(R.string.tutorial_button_desc),
                                color = colors.onSurfaceVariant,
                                fontSize = 11.5.sp,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (settings.debugOptionsEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colors.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    SectionTitle(appString(R.string.settings_debug_options))
                    Spacer(modifier = Modifier.height(8.dp))

                    SettingToggleRow(
                        title = appString(R.string.settings_debug_enable),
                        subtitle = appString(R.string.settings_debug_enable_desc),
                        checked = settings.debugOptionsEnabled,
                        onCheckedChange = onDebugOptionsChanged,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainer,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        ) {
                            Text(
                                text = appString(R.string.settings_debug_xp_title),
                                color = colors.onSurface,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = appString(R.string.settings_debug_xp_desc),
                                color = colors.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                            if (debugXpDelta != 0L) {
                                Spacer(modifier = Modifier.height(6.dp))
                                val formattedDelta = if (debugXpDelta > 0L) "+$debugXpDelta" else debugXpDelta.toString()
                                Text(
                                    text = appString(R.string.settings_debug_xp_active, formattedDelta),
                                    color = colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(-5000L to "-5k", -500L to "-500", 500L to "+500", 5000L to "+5k", 50000L to "+50k")
                                    .forEach { (delta, label) ->
                                        ExpressiveFilterChip(
                                            label = "$label XP",
                                            selected = false,
                                            onClick = { onAdjustDebugXp(delta) },
                                            height = 32.dp,
                                            horizontalPadding = 10.dp,
                                            fontSizeSp = 11.5f,
                                        )
                                    }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val restoreInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = {
                                    haptics?.selectionTick()
                                    onResetDebugXp()
                                },
                                interactionSource = restoreInteraction,
                                enabled = debugXpDelta != 0L,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.expressivePress(restoreInteraction, pressedScale = 0.94f),
                            ) {
                                Text(
                                    text = appString(R.string.settings_debug_xp_restore),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                SectionTitle(appString(R.string.settings_about))
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF228B54),
                                                Color(0xFF145E37),
                                                Color(0xFF09321C),
                                            ),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.42f
                                            scaleY = 1.42f
                                        },
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appString(R.string.app_name),
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = appString(R.string.about_version_label, versionDisplay),
                                    color = colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            if (!settings.debugOptionsEnabled) {
                                                versionTapCount++
                                                if (versionTapCount >= 7) {
                                                    versionTapCount = 0
                                                    onDebugOptionsChanged(true)
                                                }
                                            }
                                        },
                                    ),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = appString(R.string.about_description),
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        val githubInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                haptics?.selectionTick()
                                uriHandler.openUri(GITHUB_REPO_URL)
                            },
                            interactionSource = githubInteraction,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.expressivePress(githubInteraction, pressedScale = 0.94f),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(R.string.about_github_button),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    val closeInteraction = remember { MutableInteractionSource() }
                    TextButton(
                        onClick = {
                            haptics?.selectionTick()
                            requestDismiss()
                        },
                        interactionSource = closeInteraction,
                        shape = CircleShape,
                        modifier = Modifier.expressivePress(closeInteraction, pressedScale = 0.93f),
                    ) {
                        Text(text = appString(R.string.close), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePresetRow(
    preset: AppThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 22.dp else 14.dp,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 480f),
        label = "themeCorner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "themePressScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainer,
        animationSpec = tween(durationMillis = 180),
        label = "themeContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.6f),
        animationSpec = tween(durationMillis = 180),
        label = "themeBorder",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = tween(durationMillis = 180),
        label = "themeLabelColor",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = 500f),
        label = "themeCheckScale",
    )

    Surface(
        onClick = {
            haptics?.selectionTick()
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preset.previewTable)
                            .border(1.dp, colors.outlineVariant, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preset.previewPrimary)
                            .border(1.dp, colors.outlineVariant, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preset.previewCard)
                            .border(1.dp, colors.outlineVariant, CircleShape),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = appString(preset.nameResId),
                    color = labelColor,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
            if (checkScale > 0.01f) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveFilterChip(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        height = 36.dp,
        horizontalPadding = 8.dp,
        fontSizeSp = 12f,
    )
}

@Composable
private fun ExpressiveSwitch(
    checked: Boolean,
    isPressed: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "switchThumbPos",
    )
    val thumbWidth by animateDpAsState(
        targetValue = when {
            isPressed -> 28.dp
            checked -> 24.dp
            else -> 16.dp
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 520f),
        label = "switchThumbWidth",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (checked || isPressed) 24.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 520f),
        label = "switchThumbHeight",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 550f),
        label = "switchPressScale",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surfaceContainerHighest,
        animationSpec = tween(durationMillis = 160),
        label = "switchTrackColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.outline,
        animationSpec = tween(durationMillis = 160),
        label = "switchBorderColor",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.onPrimary else colors.outline,
        animationSpec = tween(durationMillis = 160),
        label = "switchThumbColor",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "switchIconScale",
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(trackColor)
            .border(width = if (checked) 0.dp else 2.dp, color = borderColor, shape = CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset {
                    val minCenterPx = thumbWidth.toPx() * 0.5f + 4.dp.toPx()
                    val maxCenterPx = 52.dp.toPx() - 4.dp.toPx() - thumbWidth.toPx() * 0.5f
                    val targetCenterPx = 16.dp.toPx() + 20.dp.toPx() * thumbProgress
                    val clampedCenterPx = targetCenterPx.coerceIn(
                        minOf(minCenterPx, maxCenterPx),
                        maxOf(minCenterPx, maxCenterPx),
                    )
                    val offsetX = (clampedCenterPx - thumbWidth.toPx() * 0.5f).roundToInt()
                    IntOffset(x = offsetX, y = 0)
                }
                .size(width = thumbWidth, height = thumbHeight)
                .clip(CircleShape)
                .background(thumbColor),
            contentAlignment = Alignment.Center,
        ) {
            if (iconScale > 0.01f) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isHapticsMasterToggle: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = { next ->
                    haptics?.toggle(next, isHapticsMasterToggle = isHapticsMasterToggle)
                    onCheckedChange(next)
                },
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        ExpressiveSwitch(
            checked = checked,
            isPressed = isPressed,
        )
    }
}
