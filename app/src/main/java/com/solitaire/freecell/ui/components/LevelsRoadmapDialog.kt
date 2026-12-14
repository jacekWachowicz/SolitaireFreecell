package com.solitaire.freecell.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
    var selectedTab by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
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
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = {
                            Text(
                                text = appString(R.string.tab_ranks),
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = {
                            Text(
                                text = appString(R.string.tab_levels),
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (selectedTab == 0) {
                    RanksTabContent(
                        levelProgress = levelProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(316.dp),
                    )
                } else {
                    LevelsTabContent(
                        levelProgress = levelProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(316.dp),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tierColor.copy(alpha = if (isUnlocked) 1f else 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isUnlocked && !isCurrent) Icons.Rounded.Check else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tierLabel(tier),
                            color = colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$levelRangeText · ${appString(R.string.xp_total_threshold, thresholdXp)}",
                            color = colors.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val pillBg = when {
                        isCurrent -> colors.primary
                        isUnlocked -> colors.secondaryContainer
                        else -> colors.surfaceContainerHigh
                    }
                    val pillTextColor = when {
                        isCurrent -> colors.onPrimary
                        isUnlocked -> colors.onSecondaryContainer
                        else -> colors.onSurfaceVariant
                    }
                    val statusLabel = when {
                        isCurrent -> appString(R.string.current_rank_badge)
                        isUnlocked -> appString(R.string.unlocked_badge)
                        else -> appString(
                            R.string.xp_remaining_label,
                            (thresholdXp - levelProgress.totalXp).coerceAtLeast(0L),
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = pillBg,
                    ) {
                        Text(
                            text = statusLabel,
                            color = pillTextColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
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
    val maxLevel = maxOf(55, levelProgress.level + 10)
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
                .height(292.dp),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(tierColor.copy(alpha = if (isReached) 1f else 0.45f)),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${appString(R.string.level_label, lvl)} · ${tierLabel(tier)}",
                                color = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = appString(R.string.xp_total_threshold, thresholdXp),
                                color = if (isCurrent) {
                                    colors.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    colors.onSurfaceVariant
                                },
                                fontSize = 11.sp,
                            )
                        }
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
            item { Spacer(modifier = Modifier.height(2.dp)) }
        }
    }
}
