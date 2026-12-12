package com.solitaire.freecell.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.XpProgressBar
import com.solitaire.freecell.ui.components.formatMultiplier
import com.solitaire.freecell.ui.home.difficultyName
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.TablePatternBackground

fun formatElapsedTime(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun StatsScreen(
    profile: PlayerProfile,
    levelProgress: LevelProgress,
    onBack: () -> Unit,
    onResetStats: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var selectedDifficulty by remember { mutableStateOf<Difficulty?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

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
                FilledTonalIconButton(onClick = onBack) {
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

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLow,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedDifficulty == null,
                    onClick = { selectedDifficulty = null },
                    label = {
                        Text(
                            text = appString(R.string.stats_all),
                            fontWeight = if (selectedDifficulty == null) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                )
                Difficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = selectedDifficulty == diff,
                        onClick = { selectedDifficulty = diff },
                        label = {
                            Text(
                                text = difficultyName(diff),
                                fontWeight = if (selectedDifficulty == diff) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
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
                val multiplier = XpCalculator.streakMultiplier(profile.globalCurrentStreak)

                StatsGrid(
                    gamesPlayed = profile.totalGamesPlayed,
                    gamesWon = profile.totalGamesWon,
                    winRate = profile.overallWinRatePercent,
                    currentStreak = profile.globalCurrentStreak,
                    bestStreak = profile.globalBestStreak,
                    bestTime = bestTime,
                    fewestMoves = fewestMoves,
                    highestScore = highestScore,
                    multiplierLabel = "${formatMultiplier(multiplier)} XP",
                )
            } else {
                val stats = profile.statsFor(diff)
                val multiplier = XpCalculator.streakMultiplier(profile.globalCurrentStreak)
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
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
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
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(appString(R.string.reset_stats_confirm_title), fontWeight = FontWeight.Bold) },
            text = { Text(appString(R.string.reset_stats_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetStats()
                    },
                ) {
                    Text(
                        text = appString(R.string.confirm),
                        color = colors.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(text = appString(R.string.cancel))
                }
            },
        )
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
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(appString(R.string.stat_games_played), gamesPlayed.toString(), Modifier.weight(1f))
            StatTile(appString(R.string.stat_games_won), gamesWon.toString(), Modifier.weight(1f))
            StatTile(appString(R.string.stat_win_rate), "$winRate%", Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(appString(R.string.stat_current_streak), currentStreak.toString(), Modifier.weight(1f))
            StatTile(appString(R.string.stat_best_streak), bestStreak.toString(), Modifier.weight(1f))
            StatTile(appString(R.string.stat_current_multiplier), multiplierLabel, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                appString(R.string.stat_best_time),
                bestTime?.let(::formatElapsedTime) ?: "—",
                Modifier.weight(1f),
            )
            StatTile(
                appString(R.string.stat_fewest_moves),
                fewestMoves?.toString() ?: "—",
                Modifier.weight(1f),
            )
            StatTile(
                appString(R.string.stat_highest_score),
                if (highestScore > 0) highestScore.toString() else "—",
                Modifier.weight(1f),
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
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                color = colors.primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = colors.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
            )
        }
    }
}
