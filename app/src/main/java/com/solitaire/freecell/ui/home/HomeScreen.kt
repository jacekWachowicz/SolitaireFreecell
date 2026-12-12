package com.solitaire.freecell.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette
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
    val palette = LocalSolitaireCardPalette.current
    val isDark = LocalIsDarkTheme.current
    val nextStreakMultiplier = XpCalculator.streakMultiplier(profile.globalCurrentStreak + 1)
    val currentMultiplier = XpCalculator.streakMultiplier(profile.globalCurrentStreak)

    TablePatternBackground(
        modifier = Modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
        ) {
            val isLandscape = maxWidth > maxHeight
            val heroHeight = if (isLandscape) {
                136.dp
            } else {
                (maxHeight * 0.37f).coerceIn(250.dp, 340.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Samsung One UI Reachability Top Hero Header with angled Solitaire board banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    // Angled board artwork fading cleanly to transparent at the bottom
                    Image(
                        painter = painterResource(id = R.drawable.home_hero_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.0f to Color.White.copy(alpha = if (isDark) 0.78f else 0.62f),
                                        0.50f to Color.White.copy(alpha = if (isDark) 0.84f else 0.68f),
                                        0.82f to Color.White.copy(alpha = 0.24f),
                                        1.0f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    )

                    // Theme-adaptive veil so hero typography stays legible in both Light and Dark themes
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to palette.tableCenter.copy(alpha = if (isDark) 0.34f else 0.56f),
                                    0.45f to palette.tableCenter.copy(alpha = if (isDark) 0.30f else 0.52f),
                                    0.85f to palette.tableCenter.copy(alpha = if (isDark) 0.14f else 0.28f),
                                    1.0f to Color.Transparent,
                                ),
                            ),
                    )

                    // Foreground One UI Header Title + Reachable Action Buttons
                    Box(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .align(if (isLandscape) Alignment.CenterStart else Alignment.Center)
                                .padding(bottom = if (isLandscape) 0.dp else 18.dp),
                            horizontalAlignment = if (isLandscape) Alignment.Start else Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = appString(R.string.app_name),
                                color = colors.onBackground,
                                fontSize = if (isLandscape) 26.sp else 33.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                                textAlign = if (isLandscape) TextAlign.Start else TextAlign.Center,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    shadow = Shadow(
                                        color = if (isDark) {
                                            Color.Black.copy(alpha = 0.65f)
                                        } else {
                                            Color.White.copy(alpha = 0.72f)
                                        },
                                        offset = Offset(0f, 2f),
                                        blurRadius = 10f,
                                    ),
                                ),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceContainerLow.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = appString(R.string.app_subtitle),
                                    color = colors.primary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Reachable utility actions tucked at the bottom-end of the hero header
                        Row(
                            modifier = Modifier.align(Alignment.BottomEnd),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalIconButton(
                                onClick = onOpenStats,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.surfaceContainerHigh.copy(alpha = 0.90f),
                                    contentColor = colors.onSurface,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = appString(R.string.stats),
                                )
                            }
                            FilledTonalIconButton(
                                onClick = onOpenSettings,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.surfaceContainerHigh.copy(alpha = 0.90f),
                                    contentColor = colors.onSurface,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = appString(R.string.settings),
                                )
                            }
                        }
                    }
                }

                // Main interactive content anchored comfortably within lower thumb reach
                Column(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxWidth()
                        .displayCutoutPadding()
                        .padding(horizontal = 18.dp),
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            difficulties.forEach { diff ->
                                DifficultyCard(
                                    difficulty = diff,
                                    profile = profile,
                                    nextMultiplier = nextStreakMultiplier,
                                    enabled = !isGeneratingDeal,
                                    onClick = { onStartGame(diff) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                DifficultyCard(
                                    difficulty = Difficulty.EASY,
                                    profile = profile,
                                    nextMultiplier = nextStreakMultiplier,
                                    enabled = !isGeneratingDeal,
                                    onClick = { onStartGame(Difficulty.EASY) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                DifficultyCard(
                                    difficulty = Difficulty.MEDIUM,
                                    profile = profile,
                                    nextMultiplier = nextStreakMultiplier,
                                    enabled = !isGeneratingDeal,
                                    onClick = { onStartGame(Difficulty.MEDIUM) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                DifficultyCard(
                                    difficulty = Difficulty.HARD,
                                    profile = profile,
                                    nextMultiplier = nextStreakMultiplier,
                                    enabled = !isGeneratingDeal,
                                    onClick = { onStartGame(Difficulty.HARD) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                DifficultyCard(
                                    difficulty = Difficulty.EXPERT,
                                    profile = profile,
                                    nextMultiplier = nextStreakMultiplier,
                                    enabled = !isGeneratingDeal,
                                    onClick = { onStartGame(Difficulty.EXPERT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))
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
    val isDark = LocalIsDarkTheme.current
    val accent = difficulty.accentColor()
    val stats = profile.statsFor(difficulty)
    val potentialXp = XpCalculator.calculateXpEarned(difficulty, profile.globalCurrentStreak + 1)

    val cardBgTop = lerp(colors.surfaceContainerLow, accent, if (isDark) 0.28f else 0.17f)
    val cardBgBottom = lerp(colors.surfaceContainerLow, accent, if (isDark) 0.15f else 0.08f)
    val borderColor = accent.copy(alpha = if (isDark) 0.52f else 0.36f)
    val xpChipBg = accent.copy(alpha = if (isDark) 0.30f else 0.18f)
    val xpChipText = if (isDark) {
        lerp(accent, Color.White, 0.58f)
    } else {
        lerp(accent, Color.Black, 0.38f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = cardBgBottom,
        border = BorderStroke(1.2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors = listOf(cardBgTop, cardBgBottom)))
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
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
                                tint = if (idx < difficulty.stars) {
                                    accent
                                } else {
                                    colors.onSurface.copy(alpha = 0.22f)
                                },
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(xpChipBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = appString(R.string.xp_with_streak_label, potentialXp),
                            color = xpChipText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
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
            }

            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = appString(R.string.wins_summary, stats.gamesWon, stats.winRatePercent),
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (nextMultiplier > 1.0) {
                    Text(
                        text = appString(R.string.base_xp_label, difficulty.baseXp),
                        color = colors.onSurfaceVariant.copy(alpha = 0.80f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
