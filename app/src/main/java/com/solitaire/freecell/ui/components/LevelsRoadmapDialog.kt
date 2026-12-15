package com.solitaire.freecell.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerTier
import com.solitaire.freecell.ui.i18n.appString

@Composable
fun LevelsRoadmapDialog(
    levelProgress: LevelProgress,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    var selectedTab by remember { mutableIntStateOf(0) }

    ExpressiveModalDialog(
        onDismiss = onDismiss,
        zIndex = 200f,
    ) { requestDismiss ->
        if (isLandscape) {
            val dialogHeight = (configuration.screenHeightDp * 0.88f).coerceIn(250f, 410f).dp
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 760.dp)
                    .height(dialogHeight),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = appString(R.string.levels_and_ranks_title),
                                color = colors.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    LevelBadge(level = levelProgress.level, tier = levelProgress.tier)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        XpProgressBar(progress = levelProgress)
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = appString(R.string.total_xp_label, levelProgress.totalXp),
                                            color = colors.onSurfaceVariant,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExpressiveFilterChip(
                                    label = appString(R.string.tab_ranks),
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                )
                                ExpressiveFilterChip(
                                    label = appString(R.string.tab_levels),
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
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
                                Text(
                                    text = appString(R.string.close),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "levelsLandscapeTab",
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                    ) { tab ->
                        if (tab == 0) {
                            RanksTabContent(
                                levelProgress = levelProgress,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            LevelsTabContent(
                                levelProgress = levelProgress,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        } else {
            val maxDialogHeight = (configuration.screenHeightDp * 0.88f).coerceAtLeast(320f).dp
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 460.dp)
                    .heightIn(max = maxDialogHeight),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = appString(R.string.levels_and_ranks_title),
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LevelBadge(level = levelProgress.level, tier = levelProgress.tier)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                XpProgressBar(progress = levelProgress)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = appString(R.string.total_xp_label, levelProgress.totalXp),
                                    color = colors.onSurfaceVariant,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveFilterChip(
                            label = appString(R.string.tab_ranks),
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                        )
                        ExpressiveFilterChip(
                            label = appString(R.string.tab_levels),
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "levelsPortraitTab",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 200.dp, max = 330.dp),
                    ) { tab ->
                        if (tab == 0) {
                            RanksTabContent(
                                levelProgress = levelProgress,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            LevelsTabContent(
                                levelProgress = levelProgress,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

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
                            Text(
                                text = appString(R.string.close),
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
private fun RanksTabContent(
    levelProgress: LevelProgress,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tiers = PlayerTier.entries

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tiers.forEachIndexed { idx, tier ->
            val nextTierMinLevel = tiers.getOrNull(idx + 1)?.minLevel
            val levelRangeText = if (nextTierMinLevel != null) {
                appString(R.string.level_range_label, tier.minLevel, nextTierMinLevel - 1)
            } else {
                appString(R.string.level_min_label, tier.minLevel)
            }
            val thresholdXp = XpCalculator.totalXpForLevel(tier.minLevel)
            val isCurrent = tier == levelProgress.tier
            val isUnlocked = levelProgress.level >= tier.minLevel
            val tierColor = tier.color()

            val cardColor = when {
                isCurrent -> colors.primaryContainer.copy(alpha = 0.45f)
                isUnlocked -> colors.surfaceContainer
                else -> colors.surfaceContainerLow
            }
            val border = if (isCurrent) {
                BorderStroke(1.5.dp, colors.primary)
            } else {
                BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = border,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(tierColor.copy(alpha = if (isUnlocked) 1f else 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isUnlocked && !isCurrent) Icons.Rounded.Check else Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = tierLabel(tier),
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        if (isCurrent || isUnlocked) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (isCurrent) colors.primary else colors.secondaryContainer,
                            ) {
                                Text(
                                    text = appString(
                                        if (isCurrent) R.string.current_rank_badge else R.string.unlocked_badge,
                                    ),
                                    color = if (isCurrent) colors.onPrimary else colors.onSecondaryContainer,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = levelRangeText,
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            text = appString(R.string.xp_total_threshold, thresholdXp),
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }

                    if (!isUnlocked) {
                        Spacer(modifier = Modifier.height(5.dp))
                        val remainingXp = (thresholdXp - levelProgress.totalXp).coerceAtLeast(0L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = appString(R.string.xp_remaining_label, remainingXp),
                                    color = colors.primary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelsTabContent(
    levelProgress: LevelProgress,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val maxLevel = maxOf(110, levelProgress.level + 20)
    val levels = remember(maxLevel) { (1..maxLevel).toList() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (levelProgress.level - 2).coerceAtLeast(0),
    )

    Column(modifier = modifier) {
        Text(
            text = appString(R.string.level_xp_formula_hint),
            color = colors.onSurfaceVariant,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }
            items(levels, key = { it }) { lvl ->
                val tier = XpCalculator.tierForLevel(lvl)
                val tierColor = tier.color()
                val thresholdXp = XpCalculator.totalXpForLevel(lvl)
                val stepXp = XpCalculator.xpRequiredForNextLevel(lvl)
                val isCurrent = lvl == levelProgress.level
                val isReached = lvl <= levelProgress.level

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) colors.primaryContainer else colors.surfaceContainer,
                    border = if (isCurrent) BorderStroke(1.2.dp, colors.primary) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(tierColor.copy(alpha = if (isReached) 1f else 0.45f)),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = appString(R.string.level_label, lvl),
                                    color = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = tierColor.copy(alpha = if (isCurrent) 0.22f else 0.14f),
                            ) {
                                Text(
                                    text = tierLabel(tier),
                                    color = if (isCurrent) colors.onPrimaryContainer else tierColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = appString(R.string.xp_total_threshold, thresholdXp),
                                color = if (isCurrent) {
                                    colors.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    colors.onSurfaceVariant
                                },
                                fontSize = 11.5.sp,
                            )
                            Text(
                                text = appString(R.string.xp_for_level_step, stepXp),
                                color = if (isCurrent) colors.onPrimaryContainer else colors.primary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(2.dp)) }
        }
    }
}
