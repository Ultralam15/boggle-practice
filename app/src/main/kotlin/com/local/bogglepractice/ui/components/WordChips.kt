package com.local.bogglepractice.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.bogglepractice.game.ScoringMode
import com.local.bogglepractice.game.ScoringRules
import com.local.bogglepractice.game.SubmitFeedback
import com.local.bogglepractice.game.SubmitOutcome
import com.local.bogglepractice.game.formatClock
import com.local.bogglepractice.ui.theme.NetflixColors
import kotlin.math.roundToInt

/**
 * Dark plum rounded capsule with thick crisp white outline matching Netflix Boggle Party chrome.
 */
@Composable
fun NetflixPillCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = NetflixColors.CardBorder,
    borderWidth: Dp = 2.dp,
    fillColor: Color = NetflixColors.CardDark,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.shadow(elevation = 6.dp, shape = RoundedCornerShape(cornerRadius), clip = false),
        shape = RoundedCornerShape(cornerRadius),
        color = fillColor,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        content()
    }
}

/**
 * Authentic dark-plum timer capsule with dark-outlined white hourglass icon, tabular digits,
 * white low-time progress border at ≤ 10s, and magenta flash at 0:00.
 */
@Composable
fun NetflixTimerPill(
    remainingMs: Long,
    totalDurationMs: Long,
    untimed: Boolean,
    isGrace: Boolean,
    modifier: Modifier = Modifier,
) {
    val isLowTime = !untimed && remainingMs in 1..10_999L
    val isTimeUp = !untimed && remainingMs == 0L
    val textColor = when {
        isTimeUp || isGrace -> NetflixColors.MinBadgeMagenta
        isLowTime -> NetflixColors.BonusGold
        else -> Color.White
    }
    val progress = if (!untimed && totalDurationMs > 0L) {
        (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    Box(modifier = modifier) {
        NetflixPillCard(
            cornerRadius = 50.dp,
            borderColor = if (isTimeUp) NetflixColors.MinBadgeMagenta else Color.White,
            borderWidth = 3.dp,
            fillColor = NetflixColors.PillDark,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                HourglassIcon(modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (untimed) "∞" else if (isGrace) "0:00" else formatClock(remainingMs),
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
        // Subtle low-time bottom depletion bar inside pill edge
        if (isLowTime) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                val barW = (size.width * progress).coerceAtLeast(0f)
                drawRoundRect(
                    color = NetflixColors.BonusGold,
                    topLeft = Offset(0f, size.height - 3.dp.toPx()),
                    size = Size(barW, 3.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
    }
}

/**
 * Always-visible corner counter showing ONLY the player's words found this round.
 * Total possible words are appended ONLY if the user explicitly enabled showRemainingCount.
 */
@Composable
fun CornerWordsCounter(
    foundCount: Int,
    totalPossibleIfEnabled: Int?,
    modifier: Modifier = Modifier,
) {
    NetflixPillCard(
        modifier = modifier,
        cornerRadius = 50.dp,
        borderColor = Color.White,
        borderWidth = 2.5.dp,
        fillColor = NetflixColors.PillDark,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp),
        ) {
            Text(
                text = if (totalPossibleIfEnabled != null) "$foundCount/$totalPossibleIfEnabled" else "$foundCount",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 17.sp,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                text = if (foundCount == 1 && totalPossibleIfEnabled == null) "word" else "words",
                color = NetflixColors.CyanAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                lineHeight = 10.sp,
            )
        }
    }
}

/** Electric neon-magenta minimum-length badge (#F951FF) directly matching Netflix's "5" badge. */
@Composable
fun MinLengthBadge(
    minLength: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(NetflixColors.MinBadgeMagenta)
            .border(2.dp, NetflixColors.PillDark, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = "MIN $minLength",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
        )
    }
}

/**
 * Floating pill popup directly above the board that pops up on the first selected letter,
 * pulses subtly as each letter is added/backtracked, and shows animated submit feedback
 * (mint-green/gold valid, amber duplicate, coral shake invalid) before fading away cleanly.
 * Always reserves fixed vertical height so the board never shifts.
 */
@Composable
fun WordPreviewPill(
    currentWord: String,
    feedback: SubmitFeedback?,
    minLength: Int,
    scoringMode: ScoringMode = ScoringMode.CLASSIC,
    modifier: Modifier = Modifier,
) {
    val popScale = remember { Animatable(1f) }
    val shakeOffsetPx = remember { Animatable(0f) }

    // Subtle pop pulse every time a letter is added or removed
    LaunchedEffect(currentWord) {
        if (currentWord.isNotEmpty()) {
            popScale.snapTo(1.10f)
            popScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
            )
        }
    }

    // Bounce on valid submit, horizontal shake on invalid submit
    LaunchedEffect(feedback?.id) {
        if (currentWord.isEmpty() && feedback != null) {
            when (feedback.outcome) {
                SubmitOutcome.VALID -> {
                    popScale.snapTo(1.18f)
                    popScale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
                SubmitOutcome.INVALID, SubmitOutcome.TOO_SHORT -> {
                    shakeOffsetPx.snapTo(0f)
                    for (dx in listOf(-22f, 22f, -14f, 14f, -6f, 0f)) {
                        shakeOffsetPx.animateTo(dx, spring(stiffness = Spring.StiffnessHigh))
                    }
                }
                SubmitOutcome.DUPLICATE -> {
                    popScale.snapTo(0.94f)
                    popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
            }
        }
    }

    val showPill = currentWord.isNotEmpty() || feedback != null

    val (bg, fg, text, badgeText) = when {
        currentWord.isNotEmpty() -> {
            val ready = currentWord.length >= minLength
            val pts = if (ready) "+${ScoringRules.score(currentWord.length, scoringMode)}" else null
            PillStyle(
                bg = if (ready) NetflixColors.PillDark else NetflixColors.PillAlt.copy(alpha = 0.94f),
                fg = if (ready) NetflixColors.CyanAccent else Color.White,
                text = currentWord,
                badge = pts,
            )
        }
        feedback != null -> when (feedback.outcome) {
            SubmitOutcome.VALID -> PillStyle(
                bg = if (feedback.isBonus) NetflixColors.BonusGold else NetflixColors.ValidMintGreen,
                fg = NetflixColors.ValidDarkText,
                text = feedback.word,
                badge = "+${feedback.points}",
            )
            SubmitOutcome.DUPLICATE -> PillStyle(
                bg = NetflixColors.DuplicateAmber,
                fg = NetflixColors.PillDark,
                text = "${feedback.word} · found",
                badge = null,
            )
            SubmitOutcome.TOO_SHORT -> PillStyle(
                bg = NetflixColors.PillAlt,
                fg = NetflixColors.MinBadgeMagenta,
                text = "Min $minLength letters",
                badge = null,
            )
            SubmitOutcome.INVALID -> PillStyle(
                bg = NetflixColors.InvalidCoral,
                fg = Color.White,
                text = feedback.word,
                badge = "×",
            )
        }
        else -> PillStyle(Color.Transparent, Color.Transparent, "", null)
    }

    // Reserve fixed height so the board below stays rock-steady
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(50.dp),
    ) {
        AnimatedVisibility(
            visible = showPill,
            enter = fadeIn() + scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = 0.65f)),
            exit = fadeOut() + scaleOut(targetScale = 0.88f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .offset { IntOffset(shakeOffsetPx.value.roundToInt(), 0) }
                    .scale(popScale.value)
                    .shadow(7.dp, RoundedCornerShape(50.dp))
                    .clip(RoundedCornerShape(50.dp))
                    .background(bg)
                    .border(
                        width = 2.5.dp,
                        color = if (currentWord.length >= minLength && currentWord.isNotEmpty()) {
                            NetflixColors.TileActiveFace
                        } else {
                            Color.White
                        },
                        shape = RoundedCornerShape(50.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 7.dp),
            ) {
                Text(
                    text = text,
                    color = fg,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (currentWord.isNotEmpty()) 21.sp else 16.sp,
                    letterSpacing = if (currentWord.isNotEmpty()) 2.sp else 0.6.sp,
                    maxLines = 1,
                )
                if (badgeText != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                if (currentWord.isNotEmpty()) NetflixColors.BonusGold
                                else Color.Black.copy(alpha = 0.16f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = badgeText,
                            color = if (currentWord.isNotEmpty()) NetflixColors.PillDark else fg,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

private data class PillStyle(
    val bg: Color,
    val fg: Color,
    val text: String,
    val badge: String?,
)

@Composable
fun NetflixChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) NetflixColors.TileActiveFace else NetflixColors.PillAlt)
            .border(
                width = 2.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (selected) NetflixColors.TileActiveText else Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun WordResultChip(
    word: String,
    points: Int,
    selected: Boolean,
    isFound: Boolean,
    isHinted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bg = when {
        selected -> NetflixColors.TileActiveFace
        isFound -> NetflixColors.PillDark
        else -> NetflixColors.PillAlt
    }
    val border = when {
        selected -> Color.White
        isHinted -> NetflixColors.BonusGold
        isFound -> NetflixColors.ValidMintGreen.copy(alpha = 0.7f)
        else -> Color.White.copy(alpha = 0.35f)
    }
    val fg = when {
        selected -> NetflixColors.TileActiveText
        word.length >= 6 && !isFound -> NetflixColors.CyanAccent
        isFound -> NetflixColors.ValidMintGreen
        else -> Color.White
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(bg)
            .border(1.8.dp, border, RoundedCornerShape(50.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text = word,
            color = fg,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.5.sp,
            textDecoration = if (isHinted && !selected) TextDecoration.Underline else TextDecoration.None,
        )
        Text(
            text = "+$points",
            color = if (selected) NetflixColors.PillDark.copy(alpha = 0.75f) else NetflixColors.BonusGold,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
        )
    }
}

@Composable
fun SmallIconPill(
    label: String,
    onClick: () -> Unit,
    accentColor: Color = Color.White,
    enabled: Boolean = true,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(NetflixColors.PillDark.copy(alpha = if (enabled) 0.92f else 0.45f))
            .border(
                width = 1.8.dp,
                color = if (enabled) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.3f),
                shape = RoundedCornerShape(50.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (enabled) accentColor else Color.White.copy(alpha = 0.45f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
        )
    }
}

@Composable
fun HourglassIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topPath = Path().apply {
            moveTo(w * 0.16f, h * 0.12f)
            lineTo(w * 0.84f, h * 0.12f)
            lineTo(w * 0.56f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.50f)
            close()
        }
        val botPath = Path().apply {
            moveTo(w * 0.44f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.50f)
            lineTo(w * 0.84f, h * 0.88f)
            lineTo(w * 0.16f, h * 0.88f)
            close()
        }
        drawPath(topPath, Color.White)
        drawPath(botPath, Color.White)
        val stroke = Stroke(width = 1.8.dp.toPx())
        drawPath(topPath, NetflixColors.PillDark, style = stroke)
        drawPath(botPath, NetflixColors.PillDark, style = stroke)
        // Top sand & bottom sand
        drawCircle(NetflixColors.BonusGold, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.78f))
    }
}

@Composable
fun GoldStarBadge(text: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CircleShape)
            .background(NetflixColors.BonusGold)
            .border(1.5.dp, NetflixColors.PillDark, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text = "★ $text", color = NetflixColors.PillDark, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
    }
}
