package com.solitaire.freecell.ui.components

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerTier
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.LocalSolitaireTheme
import java.util.Locale

fun PlayerTier.color(): Color = when (this) {
    PlayerTier.BRONZE -> Color(0xFFCD7F32)
    PlayerTier.SILVER -> Color(0xFFC0C9D4)
    PlayerTier.GOLD -> Color(0xFFF5C542)
    PlayerTier.PLATINUM -> Color(0xFF56CCF2)
    PlayerTier.DIAMOND -> Color(0xFFB388FF)
    PlayerTier.LEGEND -> Color(0xFF2EE59D)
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
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .background(tierColor.copy(alpha = 0.22f))
                .border(1.dp, tierColor.copy(alpha = 0.7f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = tierColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = appString(R.string.level_short, level),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(tierColor, tierColor.copy(alpha = 0.55f)),
                    ),
                )
                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = level.toString(),
                    color = Color(0xFF0A1D12),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 20.sp,
                )
                Text(
                    text = "LVL",
                    color = Color(0xFF0A1D12),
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
    val theme = LocalSolitaireTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${appString(R.string.level_label, progress.level)} · ${tierLabel(progress.tier)}",
                color = theme.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = appString(
                    R.string.xp_progress_label,
                    progress.currentLevelXp,
                    progress.xpRequiredForNextLevel,
                ),
                color = theme.goldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.35f))
                .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFE5A100), theme.goldAccent),
                        ),
                    ),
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
    val bgColor = if (active) Color(0x3DF59E0B) else Color(0x26FFFFFF)
    val borderColor = if (active) Color(0xB3F5C542) else Color(0x33FFFFFF)
    val iconColor = if (active) Color(0xFFFFA726) else Color(0x99FFFFFF)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = streak.toString(),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        if (multiplier > 1.0) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "· ${formatMultiplier(multiplier)} XP",
                color = Color(0xFFF5C542),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
