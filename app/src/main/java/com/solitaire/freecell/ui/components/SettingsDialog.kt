package com.solitaire.freecell.ui.components

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.solitaire.freecell.R
import com.solitaire.freecell.data.AppSettings
import com.solitaire.freecell.data.ThemeMode
import com.solitaire.freecell.ui.i18n.AppLanguage
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.AppThemePreset
import com.solitaire.freecell.ui.theme.ThemeRegistry

private const val GITHUB_REPO_URL = "https://github.com/jacekWachowicz/SolitaireFreecell"

@Composable
fun SettingsDialog(
    settings: AppSettings,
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
    onOpenTutorial: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val versionName = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
        }.getOrNull() ?: "1.0.0"
    }

    val configuration = LocalConfiguration.current
    val maxDialogHeight = (configuration.screenHeightDp * 0.88f).coerceAtLeast(300f).dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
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

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = onOpenTutorial,
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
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
                                    text = appString(R.string.about_version_label, versionName),
                                    color = colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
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
                        OutlinedButton(
                            onClick = { uriHandler.openUri(GITHUB_REPO_URL) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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
                    TextButton(onClick = onDismiss) {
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.6f),
        ),
        modifier = Modifier.fillMaxWidth(),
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
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
