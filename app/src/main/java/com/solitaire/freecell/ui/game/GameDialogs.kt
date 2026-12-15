package com.solitaire.freecell.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.domain.model.XpAward
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.LocalSolitaireHaptics
import com.solitaire.freecell.ui.components.XpProgressBar
import com.solitaire.freecell.ui.components.formatMultiplier
import com.solitaire.freecell.ui.home.accentColor
import com.solitaire.freecell.ui.home.difficultyName
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.stats.formatElapsedTime
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette

@Composable
fun VictoryDialog(
    gameState: GameState,
    award: XpAward,
    finalLevelProgress: LevelProgress,
    onNextDeal: () -> Unit,
    onChangeDifficulty: () -> Unit,
    onOpenStats: () -> Unit,
    onNavigateHome: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val palette = LocalSolitaireCardPalette.current
    val initialTotalXp = (finalLevelProgress.totalXp - award.totalXpEarned).coerceAtLeast(0L)
    val startProgress = remember(award) { XpCalculator.calculateLevelProgress(initialTotalXp) }
    val barProgress = remember(award) { Animatable(startProgress.progressFraction) }
    var displayedLevel by remember(award) { mutableIntStateOf(startProgress.level) }

    LaunchedEffect(award) {
        if (award.levelsGained > 0) {
            barProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
            )
            displayedLevel = finalLevelProgress.level
            barProgress.snapTo(0f)
        }
        barProgress.animateTo(
            targetValue = finalLevelProgress.progressFraction,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        )
    }

    val displayedProgress = if (displayedLevel == finalLevelProgress.level) {
        finalLevelProgress
    } else {
        startProgress
    }

    Dialog(
        onDismissRequest = onNavigateHome,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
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
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = palette.xpGold,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = appString(R.string.victory_title),
                    color = colors.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = appString(
                        R.string.victory_subtitle,
                        gameState.dealNumber,
                        difficultyName(gameState.difficulty),
                    ),
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        SummaryMetric(appString(R.string.time_label), formatElapsedTime(gameState.elapsedSeconds))
                        SummaryMetric(appString(R.string.moves_label), gameState.moveCount.toString())
                        SummaryMetric(appString(R.string.score_label), gameState.score.toString())
                    }
                }

                if (award.beatBestTime || award.beatFewestMoves || award.belowAverageTime) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val singleBonus = XpCalculator.singleRecordBonusXp(award.difficulty)
                        if (award.beatBestTime) {
                            RecordHighlightBanner(
                                icon = Icons.Rounded.EmojiEvents,
                                label = appString(R.string.new_record_best_time),
                                bonusText = "+$singleBonus XP",
                                containerColor = palette.xpGold.copy(alpha = 0.18f),
                                contentColor = palette.xpGold,
                            )
                        }
                        if (award.beatFewestMoves) {
                            RecordHighlightBanner(
                                icon = Icons.Rounded.EmojiEvents,
                                label = appString(R.string.new_record_fewest_moves),
                                bonusText = "+$singleBonus XP",
                                containerColor = palette.xpGold.copy(alpha = 0.18f),
                                contentColor = palette.xpGold,
                            )
                        }
                        if (award.belowAverageTime) {
                            val avgFormatted = formatElapsedTime(award.previousAverageTimeSeconds ?: 0L)
                            RecordHighlightBanner(
                                icon = Icons.Rounded.Timer,
                                label = appString(R.string.below_average_time_banner, avgFormatted),
                                bonusText = null,
                                containerColor = colors.secondaryContainer.copy(alpha = 0.72f),
                                contentColor = colors.onSecondaryContainer,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = appString(R.string.xp_earned_title),
                            color = colors.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        XpBreakdownRow(
                            label = appString(R.string.base_xp_row, difficultyName(award.difficulty)),
                            value = "+${award.baseXp} XP",
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        XpBreakdownRow(
                            label = appString(R.string.streak_bonus_row, award.newStreak),
                            value = formatMultiplier(award.streakMultiplier),
                            valueColor = colors.primary,
                        )
                        if (award.recordBonusXp > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            XpBreakdownRow(
                                label = appString(R.string.record_bonus_row),
                                value = "+${award.recordBonusXp} XP",
                                valueColor = palette.xpGold,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = colors.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        XpBreakdownRow(
                            label = appString(R.string.total_xp_row),
                            value = "+${award.totalXpEarned} XP",
                            valueColor = colors.primary,
                            bold = true,
                        )
                    }
                }

                if (award.leveledUp) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appString(R.string.level_up_banner, award.newLevel),
                                color = colors.onPrimaryContainer,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LevelBadge(
                        level = displayedProgress.level,
                        tier = displayedProgress.tier,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    XpProgressBar(
                        progress = displayedProgress,
                        animatedFraction = barProgress.value,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onNextDeal,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                ) {
                    Text(
                        text = appString(R.string.next_deal),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onChangeDifficulty,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = appString(R.string.change_difficulty),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenStats,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = appString(R.string.stats),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onNavigateHome,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = appString(R.string.main_menu),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordHighlightBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bonusText: String?,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    color = contentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (bonusText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = bonusText,
                    color = contentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = colors.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = label,
            color = colors.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun XpBreakdownRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = if (bold) colors.onSurface else colors.onSurfaceVariant,
            fontSize = if (bold) 14.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (bold) 15.sp else 13.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun NoMoreMovesDialog(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onNewGame: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(text = appString(R.string.no_more_moves_title), fontWeight = FontWeight.Bold)
        },
        text = {
            Text(text = appString(R.string.no_more_moves_message))
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canUndo) {
                    TextButton(onClick = onUndo) {
                        Text(text = appString(R.string.undo), fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onRestart) {
                    Text(text = appString(R.string.restart_deal))
                }
                TextButton(onClick = onNewGame) {
                    Text(text = appString(R.string.new_game), fontWeight = FontWeight.Bold)
                }
            }
        },
    )
}

@Composable
fun StreakResetConfirmDialog(
    currentStreak: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = appString(R.string.abandon_game_title), fontWeight = FontWeight.Bold)
        },
        text = {
            val message = if (currentStreak > 0) {
                appString(R.string.abandon_game_loss_and_streak_message, currentStreak)
            } else {
                appString(R.string.abandon_game_loss_message)
            }
            Text(text = message)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = appString(R.string.confirm), color = colors.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = appString(R.string.cancel))
            }
        },
    )
}

@Composable
fun NewGameDialog(
    profile: PlayerProfile,
    hasActiveGame: Boolean,
    onSelectDifficulty: (Difficulty) -> Unit,
    onRestartCurrentDeal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalSolitaireHaptics.current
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
                    text = appString(R.string.new_game_dialog_title),
                    color = colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appString(R.string.new_game_dialog_subtitle),
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))

                Difficulty.entries.forEach { diff ->
                    val xp = XpCalculator.calculateXpEarned(diff, profile.globalCurrentStreak + 1)
                    val accent = diff.accentColor()
                    val rowBgStart = lerp(colors.surfaceContainer, accent, if (isDark) 0.44f else 0.30f)
                    val rowBgEnd = lerp(colors.surfaceContainer, accent, if (isDark) 0.26f else 0.16f)
                    val rowBorder = accent.copy(alpha = if (isDark) 0.75f else 0.58f)
                    val starTint = if (isDark) lerp(accent, Color.White, 0.25f) else accent
                    val xpBadgeBg = accent.copy(alpha = if (isDark) 0.42f else 0.26f)
                    val xpBadgeText = if (isDark) Color.White else lerp(accent, Color.Black, 0.46f)

                    Surface(
                        onClick = {
                            haptics?.actionClick()
                            onSelectDifficulty(diff)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = rowBgEnd,
                        border = BorderStroke(1.4.dp, rowBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(rowBgStart, rowBgEnd)))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(diff.stars) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = starTint,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = difficultyName(diff),
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(xpBadgeBg)
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = appString(R.string.xp_with_streak_label, xp),
                                    color = xpBadgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }

                if (hasActiveGame) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onRestartCurrentDeal,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = appString(R.string.restart_deal), fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = appString(R.string.cancel))
                    }
                }
            }
        }
    }
}
