package com.solitaire.freecell.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.data.SavedGameSession
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.StreakPill
import com.solitaire.freecell.ui.components.XpProgressBar
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.TablePatternBackground

@Composable
fun difficultyName(difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> appString(R.string.difficulty_easy)
    Difficulty.MEDIUM -> appString(R.string.difficulty_medium)
    Difficulty.HARD -> appString(R.string.difficulty_hard)
    Difficulty.EXPERT -> appString(R.string.difficulty_expert)
}

@Composable
fun difficultyDescription(difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> appString(R.string.difficulty_easy_desc)
    Difficulty.MEDIUM -> appString(R.string.difficulty_medium_desc)
    Difficulty.HARD -> appString(R.string.difficulty_hard_desc)
    Difficulty.EXPERT -> appString(R.string.difficulty_expert_desc)
}

fun Difficulty.accentColor(): Color = when (this) {
    Difficulty.EASY -> Color(0xFF2E9B5C)
    Difficulty.MEDIUM -> Color(0xFF2B7FD8)
    Difficulty.HARD -> Color(0xFFE68A00)
    Difficulty.EXPERT -> Color(0xFFD9383A)
}

@Composable
fun HomeScreen(
    profile: PlayerProfile,
    levelProgress: LevelProgress,
    savedGame: SavedGameSession?,
    isGeneratingDeal: Boolean,
    onContinueGame: () -> Unit,
    onStartGame: (Difficulty) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nextStreakMultiplier = XpCalculator.streakMultiplier(profile.globalCurrentStreak + 1)
    val currentMultiplier = XpCalculator.streakMultiplier(profile.globalCurrentStreak)

    TablePatternBackground(
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isLandscape = maxWidth > maxHeight

            Column(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                // Top Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.primaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "♠",
                                    color = colors.onPrimaryContainer,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = appString(R.string.app_name),
                                color = colors.onBackground,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = appString(R.string.app_subtitle),
                                color = colors.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = onOpenStats) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = appString(R.string.stats),
                            )
                        }
                        FilledTonalIconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = appString(R.string.settings),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Player Progression Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LevelBadge(
                            level = levelProgress.level,
                            tier = levelProgress.tier,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            XpProgressBar(progress = levelProgress)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StreakPill(
                                    streak = profile.globalCurrentStreak,
                                    multiplier = currentMultiplier,
                                )
                                Text(
                                    text = appString(R.string.total_xp_label, profile.totalXp),
                                    color = colors.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // Continue Game Banner
                if (savedGame != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appString(R.string.continue_game),
                                    color = colors.onPrimaryContainer,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${difficultyName(savedGame.state.difficulty)} · " +
                                        "${appString(R.string.deal_number_short, savedGame.state.dealNumber)} · " +
                                        "${appString(R.string.moves_label)}: ${savedGame.state.moveCount}",
                                    color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = onContinueGame,
                                enabled = !isGeneratingDeal,
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = appString(R.string.continue_action),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = appString(R.string.choose_difficulty),
                    color = colors.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(10.dp))

                val difficulties = Difficulty.entries
                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        difficulties.forEach { diff ->
                            DifficultyCard(
                                difficulty = diff,
                                profile = profile,
                                nextMultiplier = nextStreakMultiplier,
                                enabled = !isGeneratingDeal,
                                onClick = { onStartGame(diff) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DifficultyCard(
                                difficulty = Difficulty.EASY,
                                profile = profile,
                                nextMultiplier = nextStreakMultiplier,
                                enabled = !isGeneratingDeal,
                                onClick = { onStartGame(Difficulty.EASY) },
                                modifier = Modifier.weight(1f),
                            )
                            DifficultyCard(
                                difficulty = Difficulty.MEDIUM,
                                profile = profile,
                                nextMultiplier = nextStreakMultiplier,
                                enabled = !isGeneratingDeal,
                                onClick = { onStartGame(Difficulty.MEDIUM) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DifficultyCard(
                                difficulty = Difficulty.HARD,
                                profile = profile,
                                nextMultiplier = nextStreakMultiplier,
                                enabled = !isGeneratingDeal,
                                onClick = { onStartGame(Difficulty.HARD) },
                                modifier = Modifier.weight(1f),
                            )
                            DifficultyCard(
                                difficulty = Difficulty.EXPERT,
                                profile = profile,
                                nextMultiplier = nextStreakMultiplier,
                                enabled = !isGeneratingDeal,
                                onClick = { onStartGame(Difficulty.EXPERT) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        if (isGeneratingDeal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = colors.primary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = appString(R.string.preparing_deal),
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun DifficultyCard(
    difficulty: Difficulty,
    profile: PlayerProfile,
    nextMultiplier: Double,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val accent = difficulty.accentColor()
    val stats = profile.statsFor(difficulty)
    val potentialXp = XpCalculator.calculateXpEarned(difficulty, profile.globalCurrentStreak + 1)

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(4) { idx ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (idx < difficulty.stars) accent else colors.outlineVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = appString(R.string.xp_with_streak_label, potentialXp),
                        color = colors.onSecondaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = difficultyName(difficulty),
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = difficultyDescription(difficulty),
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appString(R.string.wins_summary, stats.gamesWon, stats.winRatePercent),
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                if (nextMultiplier > 1.0) {
                    Text(
                        text = appString(R.string.base_xp_label, difficulty.baseXp),
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}
