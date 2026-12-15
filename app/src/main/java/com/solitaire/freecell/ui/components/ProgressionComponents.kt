package com.solitaire.freecell.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerTier
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette
import java.util.Locale

fun PlayerTier.color(): Color = when (this) {
    PlayerTier.BRONZE -> Color(0xFFCD7F32)
    PlayerTier.SILVER -> Color(0xFF9AA5B4)
    PlayerTier.GOLD -> Color(0xFFE5A91A)
    PlayerTier.PLATINUM -> Color(0xFF2EA3D0)
    PlayerTier.DIAMOND -> Color(0xFF8C62E6)
    PlayerTier.LEGEND -> Color(0xFF17A572)
}

@Composable
fun tierLabel(tier: PlayerTier): String = when (tier) {
    PlayerTier.BRONZE -> appString(R.string.tier_bronze)
    PlayerTier.SILVER -> appString(R.string.tier_silver)
    PlayerTier.GOLD -> appString(R.string.tier_gold)
    PlayerTier.PLATINUM -> appString(R.string.tier_platinum)
    PlayerTier.DIAMOND -> appString(R.string.tier_diamond)
    PlayerTier.LEGEND -> appString(R.string.tier_legend)
}

fun formatMultiplier(multiplier: Double): String {
    val clean = if (multiplier % 1.0 == 0.0) {
        String.format(Locale.US, "%.1f", multiplier)
    } else {
        String.format(Locale.US, "%.2f", multiplier).trimEnd('0').trimEnd('.')
    }
    return "x$clean"
}

@Composable
fun LevelBadge(
    level: Int,
    tier: PlayerTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val tierColor = tier.color()
    if (compact) {
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = tierColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = appString(R.string.level_short, level),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(tierColor, tierColor.copy(alpha = 0.72f)),
                    ),
                )
                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = level.toString(),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 20.sp,
                )
                Text(
                    text = "LVL",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 9.sp,
                )
            }
        }
    }
}

@Composable
fun XpProgressBar(
    progress: LevelProgress,
    modifier: Modifier = Modifier,
    animatedFraction: Float = progress.progressFraction,
) {
    val colors = MaterialTheme.colorScheme
    val smoothFraction by animateFloatAsState(
        targetValue = animatedFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
        label = "xpBarFraction",
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "${appString(R.string.level_label, progress.level)} · ${tierLabel(progress.tier)}",
            color = colors.onSurface,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(colors.primary),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = appString(
                    R.string.xp_progress_label,
                    progress.currentLevelXp,
                    progress.xpRequiredForNextLevel,
                ),
                color = colors.primary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun StreakPill(
    streak: Int,
    multiplier: Double,
    modifier: Modifier = Modifier,
) {
    val active = streak > 0
    val colors = MaterialTheme.colorScheme
    val palette = LocalSolitaireCardPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (active) colors.tertiaryContainer else colors.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 200),
        label = "streakBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) colors.onTertiaryContainer else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "streakContent",
    )

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (active) palette.xpGold else colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = streak.toString(),
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            if (multiplier > 1.0) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "· ${formatMultiplier(multiplier)} XP",
                    color = contentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
