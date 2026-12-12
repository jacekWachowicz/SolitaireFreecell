package com.solitaire.freecell.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.solitaire.freecell.R
import com.solitaire.freecell.data.AppSettings
import com.solitaire.freecell.ui.i18n.AppLanguage
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.LocalSolitaireTheme
import com.solitaire.freecell.ui.theme.ThemeRegistry

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAutoSafeMoveChanged: (Boolean) -> Unit,
    onSingleTapMoveChanged: (Boolean) -> Unit,
    onShowTimerAndScoreChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = LocalSolitaireTheme.current
    val activeTheme = ThemeRegistry.themeById(settings.selectedThemeId)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0E3920),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text(
                    text = appString(R.string.settings),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appString(R.string.settings_language),
                    color = theme.goldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageChip(
                        label = appString(R.string.language_polish),
                        selected = settings.language == AppLanguage.POLISH,
                        onClick = { onLanguageSelected(AppLanguage.POLISH) },
                        modifier = Modifier.weight(1f),
                    )
                    LanguageChip(
                        label = appString(R.string.language_english),
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                        modifier = Modifier.weight(1f),
                    )
                    LanguageChip(
                        label = appString(R.string.language_system),
                        selected = settings.language == AppLanguage.SYSTEM,
                        onClick = { onLanguageSelected(AppLanguage.SYSTEM) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = appString(R.string.settings_gameplay),
                    color = theme.goldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))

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
                    title = appString(R.string.settings_show_timer_score),
                    subtitle = null,
                    checked = settings.showTimerAndScore,
                    onCheckedChange = onShowTimerAndScoreChanged,
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = appString(R.string.settings_appearance),
                    color = theme.goldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = appString(R.string.settings_table_theme),
                        color = Color.White,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = appString(activeTheme.nameResId),
                        color = theme.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = theme.goldAccent),
                    ) {
                        Text(text = appString(R.string.close), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSolitaireTheme.current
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
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Black.copy(alpha = 0.22f),
            labelColor = Color.White.copy(alpha = 0.85f),
            selectedContainerColor = theme.fluentBlue,
            selectedLabelColor = Color.White,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.White.copy(alpha = 0.22f),
            selectedBorderColor = Color.White.copy(alpha = 0.6f),
        ),
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val theme = LocalSolitaireTheme.current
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
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = theme.textSecondary.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = theme.fluentBlue,
                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                uncheckedTrackColor = Color.Black.copy(alpha = 0.35f),
            ),
        )
    }
}
