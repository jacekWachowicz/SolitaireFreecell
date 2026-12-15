package com.solitaire.freecell.ui.stats

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.ui.components.ExpressiveFilterChip
import com.solitaire.freecell.ui.components.ExpressiveModalDialog
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.LevelsRoadmapDialog
import com.solitaire.freecell.ui.components.LocalSolitaireHaptics
import com.solitaire.freecell.ui.components.XpProgressBar
import com.solitaire.freecell.ui.components.expressivePress
import com.solitaire.freecell.ui.components.rankPillFrame
import com.solitaire.freecell.ui.components.formatMultiplier
import com.solitaire.freecell.ui.home.difficultyName
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.TablePatternBackground

fun formatElapsedTime(seconds: Long): String {
    val clean = seconds.coerceAtLeast(0L)
    val hours = clean / 3600L
    val mins = (clean % 3600L) / 60L
    val secs = clean % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}

fun formatTotalPlayTime(seconds: Long): String {
    val clean = seconds.coerceAtLeast(0L)
    val hours = clean / 3600L
    val mins = (clean % 3600L) / 60L
    return if (hours > 0L) {
        "${hours}h %02dm".format(mins)
    } else {
        formatElapsedTime(clean)
    }
}

@Composable
fun StatsScreen(
    profile: PlayerProfile,
    levelProgress: LevelProgress,
    onBack: () -> Unit,
    onResetStats: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    var selectedDifficulty by remember { mutableStateOf<Difficulty?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLevelsDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        TablePatternBackground(
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val backInteraction = remember { MutableInteractionSource() }
                        FilledTonalIconButton(
                            onClick = {
                                haptics?.selectionTick()
                                onBack()
                            },
                            interactionSource = backInteraction,
                            modifier = Modifier.expressivePress(backInteraction, pressedScale = 0.90f),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = appString(R.string.back),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = appString(R.string.stats),
                            color = colors.onBackground,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val progressionInteraction = remember { MutableInteractionSource() }
                    val progressionPressed by progressionInteraction.collectIsPressedAsState()
                    val progressionCorner by animateDpAsState(
                        targetValue = if (progressionPressed) 28.dp else 24.dp,
                        animationSpec = spring(dampingRatio = 0.50f, stiffness = 500f),
                        label = "statsProgCorner",
                    )
                    Surface(
                        onClick = {
                            haptics?.selectionTick()
                            showLevelsDialog = true
                        },
                        interactionSource = progressionInteraction,
                        shape = RoundedCornerShape(progressionCorner),
                        color = colors.surfaceContainerLow,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePress(progressionInteraction, pressedScale = 0.97f)
                            .rankPillFrame(
                                tier = levelProgress.tier,
                                cornerRadius = progressionCorner,
                            ),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LevelBadge(level = levelProgress.level, tier = levelProgress.tier)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                XpProgressBar(progress = levelProgress)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = appString(R.string.total_xp_label, profile.totalXp),
                                    color = colors.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveFilterChip(
                            label = appString(R.string.stats_all),
                            selected = selectedDifficulty == null,
                            onClick = { selectedDifficulty = null },
                        )
                        Difficulty.entries.forEach { diff ->
                            ExpressiveFilterChip(
                                label = difficultyName(diff),
                                selected = selectedDifficulty == diff,
                                onClick = { selectedDifficulty = diff },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val diff = selectedDifficulty
                    if (diff == null) {
                        val bestTime = Difficulty.entries
                            .mapNotNull { profile.statsFor(it).bestTimeSeconds }
                            .minOrNull()
                        val fewestMoves = Difficulty.entries
                            .mapNotNull { profile.statsFor(it).fewestMoves }
                            .minOrNull()
                        val highestScore = Difficulty.entries
                            .maxOf { profile.statsFor(it).highestScore }
                        val maxCurrentStreak = Difficulty.entries.maxOf { profile.statsFor(it).currentStreak }
                        val maxBestStreak = maxOf(
                            profile.globalBestStreak,
                            Difficulty.entries.maxOf { profile.statsFor(it).bestStreak },
                        )

                        StatsGrid(
                            gamesPlayed = profile.totalGamesPlayed,
                            gamesWon = profile.totalGamesWon,
                            winRate = profile.overallWinRatePercent,
                            currentStreak = maxCurrentStreak,
                            bestStreak = maxBestStreak,
                            bestTime = bestTime,
                            fewestMoves = fewestMoves,
                            highestScore = highestScore,
                            multiplierLabel = "—",
                            averageTime = profile.overallAverageTimeSeconds,
                            totalTime = profile.overallTotalTimeSeconds,
                        )
                    } else {
                        val stats = profile.statsFor(diff)
                        val multiplier = XpCalculator.streakMultiplier(stats.currentStreak)
                        StatsGrid(
                            gamesPlayed = stats.gamesPlayed,
                            gamesWon = stats.gamesWon,
                            winRate = stats.winRatePercent,
                            currentStreak = stats.currentStreak,
                            bestStreak = stats.bestStreak,
                            bestTime = stats.bestTimeSeconds,
                            fewestMoves = stats.fewestMoves,
                            highestScore = stats.highestScore,
                            multiplierLabel = "${formatMultiplier(multiplier)} XP",
                            averageTime = stats.averageTimeSeconds,
                            totalTime = null,
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val resetInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = {
                            haptics?.selectionTick()
                            showResetConfirm = true
                        },
                        interactionSource = resetInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePress(resetInteraction, pressedScale = 0.96f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                    ) {
                        Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = appString(R.string.reset_stats), fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        if (showResetConfirm) {
            ExpressiveModalDialog(
                onDismiss = { showResetConfirm = false },
                zIndex = 200f,
            ) { requestDismiss ->
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .widthIn(max = 420.dp),
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(
                            text = appString(R.string.reset_stats_confirm_title),
                            color = colors.onSurface,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = appString(R.string.reset_stats_confirm_message),
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        ) {
                            val cancelInteraction = remember { MutableInteractionSource() }
                            TextButton(
                                onClick = {
                                    haptics?.selectionTick()
                                    requestDismiss()
                                },
                                interactionSource = cancelInteraction,
                                shape = CircleShape,
                                modifier = Modifier.expressivePress(cancelInteraction, pressedScale = 0.93f),
                            ) {
                                Text(text = appString(R.string.cancel))
                            }
                            val confirmInteraction = remember { MutableInteractionSource() }
                            TextButton(
                                onClick = {
                                    haptics?.actionClick()
                                    showResetConfirm = false
                                    onResetStats()
                                },
                                interactionSource = confirmInteraction,
                                shape = CircleShape,
                                modifier = Modifier.expressivePress(confirmInteraction, pressedScale = 0.93f),
                            ) {
                                Text(
                                    text = appString(R.string.confirm),
                                    color = colors.error,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showLevelsDialog) {
            LevelsRoadmapDialog(
                levelProgress = levelProgress,
                onDismiss = { showLevelsDialog = false },
            )
        }
    }
}

@Composable
private fun StatsGrid(
    gamesPlayed: Int,
    gamesWon: Int,
    winRate: Int,
    currentStreak: Int,
    bestStreak: Int,
    bestTime: Long?,
    fewestMoves: Int?,
    highestScore: Int,
    multiplierLabel: String,
    averageTime: Long?,
    totalTime: Long?,
) {
    Column(
        modifier = Modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(appString(R.string.stat_games_played), gamesPlayed.toString(), Modifier.weight(1f).fillMaxHeight())
            StatTile(appString(R.string.stat_games_won), gamesWon.toString(), Modifier.weight(1f).fillMaxHeight())
            StatTile(appString(R.string.stat_win_rate), "$winRate%", Modifier.weight(1f).fillMaxHeight())
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(appString(R.string.stat_current_streak), currentStreak.toString(), Modifier.weight(1f).fillMaxHeight())
            StatTile(appString(R.string.stat_best_streak), bestStreak.toString(), Modifier.weight(1f).fillMaxHeight())
            StatTile(appString(R.string.stat_current_multiplier), multiplierLabel, Modifier.weight(1f).fillMaxHeight())
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                appString(R.string.stat_best_time),
                bestTime?.let(::formatElapsedTime) ?: "—",
                Modifier.weight(1f).fillMaxHeight(),
            )
            StatTile(
                appString(R.string.stat_fewest_moves),
                fewestMoves?.toString() ?: "—",
                Modifier.weight(1f).fillMaxHeight(),
            )
            StatTile(
                appString(R.string.stat_highest_score),
                if (highestScore > 0) highestScore.toString() else "—",
                Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (totalTime != null) {
                StatTile(
                    appString(R.string.stat_total_time),
                    if (totalTime > 0L) formatTotalPlayTime(totalTime) else "—",
                    Modifier.weight(1f).fillMaxHeight(),
                )
            }
            StatTile(
                appString(R.string.stat_average_time),
                averageTime?.let(::formatElapsedTime) ?: "—",
                Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = value,
                color = colors.primary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = colors.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
