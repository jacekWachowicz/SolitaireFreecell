package com.solitaire.freecell.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.solitaire.freecell.R
import com.solitaire.freecell.data.AppSettings
import com.solitaire.freecell.data.ThemeMode
import com.solitaire.freecell.ui.i18n.AppLanguage
import com.solitaire.freecell.ui.i18n.appString

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onZenModeChanged: (Boolean) -> Unit,
    onAutoSafeMoveChanged: (Boolean) -> Unit,
    onSingleTapMoveChanged: (Boolean) -> Unit,
    onShowAutoCompleteButtonChanged: (Boolean) -> Unit,
    onShowTimerAndScoreChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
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

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingToggleRow(
                        title = appString(R.string.settings_dynamic_color),
                        subtitle = appString(R.string.settings_dynamic_color_desc),
                        checked = settings.useDynamicColor,
                        onCheckedChange = onDynamicColorChanged,
                    )
                }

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
                    title = appString(R.string.settings_auto_safe_move),
                    subtitle = appString(R.string.settings_auto_safe_move_desc),
                    checked = settings.autoSafeMove,
                    onCheckedChange = onAutoSafeMoveChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_single_tap_move),
                    subtitle = appString(R.string.settings_single_tap_move_desc),
                    checked = settings.singleTapMove,
                    onCheckedChange = onSingleTapMoveChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_auto_complete_button),
                    subtitle = appString(R.string.settings_auto_complete_button_desc),
                    checked = settings.showAutoCompleteButton,
                    onCheckedChange = onShowAutoCompleteButtonChanged,
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    title = appString(R.string.settings_show_timer_score),
                    subtitle = null,
                    checked = settings.showTimerAndScore,
                    onCheckedChange = onShowTimerAndScoreChanged,
                )

                Spacer(modifier = Modifier.height(16.dp))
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
