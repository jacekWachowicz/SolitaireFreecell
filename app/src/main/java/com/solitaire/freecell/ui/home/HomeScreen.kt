package com.solitaire.freecell.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.solitaire.freecell.R
import com.solitaire.freecell.data.SavedGameSession
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.LevelsRoadmapDialog
import com.solitaire.freecell.ui.components.LocalSolitaireHaptics
import com.solitaire.freecell.ui.components.StreakPill
import com.solitaire.freecell.ui.components.XpProgressBar
import com.solitaire.freecell.ui.components.expressivePress
import com.solitaire.freecell.ui.components.rankPillFrame
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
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
    orbitController: HomeOrbitController,
    isGeneratingDeal: Boolean = false,
    onContinueGame: () -> Unit,
    onStartGame: (Difficulty) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptics = LocalSolitaireHaptics.current
    var homeRootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var showLevelsDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        TablePatternBackground(
            modifier = Modifier.fillMaxSize(),
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    homeRootOriginInRoot = coords.boundsInRoot().topLeft
                },
        ) {
            val isLandscape = maxWidth > maxHeight
            val baseHeroHeight = (maxHeight * 0.34f).coerceIn(245.dp, 315.dp)
            val heroHeight = if (isLandscape) {
                144.dp
            } else {
                (baseHeroHeight - 34.dp).coerceAtLeast(210.dp)
            }
            val heroShiftCompensation = if (isLandscape) {
                0.dp
            } else {
                (baseHeroHeight - heroHeight).coerceAtLeast(0.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Samsung One UI Reachability Top Hero Header centered cleanly below status bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = if (isLandscape) 4.dp else 10.dp + heroShiftCompensation,
                                bottom = 4.dp,
                            ),
                    ) {
                        HeroCardOrbitPill(
                            controller = orbitController,
                            isLandscape = isLandscape,
                            homeRootOriginProvider = { homeRootOriginInRoot },
                            modifier = Modifier.align(
                                if (isLandscape) Alignment.CenterStart else Alignment.Center,
                            ),
                        ) {
                            Text(
                                text = appString(R.string.app_name),
                                color = colors.onBackground,
                                fontSize = if (isLandscape) 24.sp else 33.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.headlineMedium,
                            )
                        }

                        if (isLandscape) {
                            HomeUtilityButtons(
                                onOpenStats = onOpenStats,
                                onOpenSettings = onOpenSettings,
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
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
                    if (!isLandscape) {
                        HomeUtilityButtons(
                            onOpenStats = onOpenStats,
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier.align(Alignment.End),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Player Progression Card (tap to view all Levels & Ranks)
                    val progressionInteraction = remember { MutableInteractionSource() }
                    val progressionPressed by progressionInteraction.collectIsPressedAsState()
                    val progressionCorner by animateDpAsState(
                        targetValue = if (progressionPressed) 28.dp else 24.dp,
                        animationSpec = spring(dampingRatio = 0.50f, stiffness = 500f),
                        label = "progressionCorner",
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
                            LevelBadge(
                                level = levelProgress.level,
                                tier = levelProgress.tier,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                XpProgressBar(progress = levelProgress)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = appString(
                                            R.string.wins_summary,
                                            profile.totalGamesWon,
                                            profile.overallWinRatePercent,
                                        ),
                                        color = colors.onSurfaceVariant,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = appString(R.string.total_xp_label, profile.totalXp),
                                        color = colors.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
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

                    // Continue Game Banner with miniature live game-state background behind Continue button
                    if (savedGame != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp)),
                            ) {
                                MiniSavedBoardPreview(
                                    gameState = savedGame.state,
                                    modifier = Modifier.matchParentSize(),
                                )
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
                                            color = colors.onPrimaryContainer.copy(alpha = 0.84f),
                                            fontSize = 12.sp,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    val continueInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = {
                                            haptics?.actionClick()
                                            onContinueGame()
                                        },
                                        interactionSource = continueInteraction,
                                        enabled = !isGeneratingDeal,
                                        shape = CircleShape,
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                        modifier = Modifier.expressivePress(continueInteraction, pressedScale = 0.92f),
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
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                                    enabled = !isGeneratingDeal,
                                    onClick = {
                                        haptics?.actionClick()
                                        onStartGame(diff)
                                    },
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
                                    enabled = !isGeneratingDeal,
                                    onClick = {
                                        haptics?.actionClick()
                                        onStartGame(Difficulty.EASY)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                DifficultyCard(
                                    difficulty = Difficulty.MEDIUM,
                                    profile = profile,
                                    enabled = !isGeneratingDeal,
                                    onClick = {
                                        haptics?.actionClick()
                                        onStartGame(Difficulty.MEDIUM)
                                    },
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
                                    enabled = !isGeneratingDeal,
                                    onClick = {
                                        haptics?.actionClick()
                                        onStartGame(Difficulty.HARD)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                DifficultyCard(
                                    difficulty = Difficulty.EXPERT,
                                    profile = profile,
                                    enabled = !isGeneratingDeal,
                                    onClick = {
                                        haptics?.actionClick()
                                        onStartGame(Difficulty.EXPERT)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            FallingOrbitCardsOverlay(
                controller = orbitController,
                screenHeightPx = with(density) { maxHeight.toPx() },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(50f),
            )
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
private fun HomeUtilityButtons(
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val statsInteraction = remember { MutableInteractionSource() }
    val settingsInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(
            onClick = {
                haptics?.selectionTick()
                onOpenStats()
            },
            interactionSource = statsInteraction,
            shape = CircleShape,
            contentPadding = PaddingValues(start = 14.dp, end = 16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.surfaceContainerHigh.copy(alpha = 0.90f),
                contentColor = colors.onSurface,
            ),
            modifier = Modifier.expressivePress(statsInteraction, pressedScale = 0.92f),
        ) {
            Icon(
                imageVector = Icons.Rounded.BarChart,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = appString(R.string.stats),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        FilledTonalIconButton(
            onClick = {
                haptics?.selectionTick()
                onOpenSettings()
            },
            interactionSource = settingsInteraction,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = colors.surfaceContainerHigh.copy(alpha = 0.90f),
                contentColor = colors.onSurface,
            ),
            modifier = Modifier.expressivePress(settingsInteraction, pressedScale = 0.90f),
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = appString(R.string.settings),
            )
        }
    }
}

@Composable
private fun DifficultyCard(
    difficulty: Difficulty,
    profile: PlayerProfile,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 28.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 500f),
        label = "diffCardCorner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = 520f),
        label = "diffCardScale",
    )
    val accent = difficulty.accentColor()
    val stats = profile.statsFor(difficulty)
    val currentStreak = stats.currentStreak
    val currentMultiplier = XpCalculator.streakMultiplier(currentStreak)
    val nextMultiplier = XpCalculator.streakMultiplier(currentStreak + 1)
    val potentialXp = XpCalculator.calculateXpEarned(difficulty, currentStreak + 1)

    val cardBgTop = lerp(colors.surfaceContainerLow, accent, if (isDark) 0.46f else 0.34f)
    val cardBgBottom = lerp(colors.surfaceContainerLow, accent, if (isDark) 0.28f else 0.20f)
    val borderColor = accent.copy(alpha = if (isDark) 0.78f else 0.62f)
    val xpChipBg = accent.copy(alpha = if (isDark) 0.44f else 0.28f)
    val xpChipText = if (isDark) {
        Color.White
    } else {
        lerp(accent, Color.Black, 0.46f)
    }
    val starTint = if (isDark) lerp(accent, Color.White, 0.25f) else accent
    val secondaryTextTint = if (isDark) {
        Color.White.copy(alpha = 0.82f)
    } else {
        colors.onSurface.copy(alpha = 0.78f)
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        enabled = enabled,
        modifier = modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        shape = RoundedCornerShape(cornerRadius),
        color = cardBgBottom,
        border = BorderStroke(1.5.dp, borderColor),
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
                                    starTint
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
                    color = secondaryTextTint,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StreakPill(
                    streak = currentStreak,
                    multiplier = currentMultiplier,
                )
                Text(
                    text = appString(R.string.wins_summary, stats.gamesWon, stats.winRatePercent),
                    color = secondaryTextTint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (nextMultiplier > 1.0) {
                    Text(
                        text = appString(R.string.base_xp_label, difficulty.baseXp),
                        color = secondaryTextTint.copy(alpha = 0.85f),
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
