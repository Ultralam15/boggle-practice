package com.local.bogglepractice.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.local.bogglepractice.game.BoardRotation
import com.local.bogglepractice.solver.CellCoord
import com.local.bogglepractice.ui.theme.NetflixColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private class TileRipple(
    val coord: CellCoord,
    val progress: Animatable<Float, *> = Animatable(0f),
)

/**
 * High-precision Netflix-styled 3D beveled Boggle board for 4×4, 5×5, and 6×6 grids.
 *
 * Uses a board-scoped CoroutineScope + independent per-tile animation jobs and self-cleaning
 * ripple objects so rapid swiping, backtracking, or releasing a word NEVER cancels another
 * tile's animation or leaves a tile stuck small, uncolored, or ringed with a frozen circle.
 */
@Composable
fun BoggleBoard(
    board: List<String>,
    size: Int,
    rotationQuarterTurns: Int = 0,
    activePathCanonical: List<CellCoord> = emptyList(),
    hintPathCanonical: List<CellCoord> = emptyList(),
    numberedReviewPath: Boolean = false,
    hideLetters: Boolean = false,
    interactive: Boolean = false,
    tapToSpell: Boolean = false,
    onPathChanged: (List<CellCoord>) -> Unit = {},
    onSwipeSubmitted: (List<CellCoord>) -> Unit = {},
    onTileTapped: (CellCoord) -> Unit = {},
    onGestureActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val latestPath by rememberUpdatedState(activePathCanonical)
    val latestRotation by rememberUpdatedState(rotationQuarterTurns)
    val latestOnPathChanged by rememberUpdatedState(onPathChanged)
    val latestOnSwipeSubmitted by rememberUpdatedState(onSwipeSubmitted)
    val latestOnTileTapped by rememberUpdatedState(onTileTapped)
    val latestOnGestureActive by rememberUpdatedState(onGestureActiveChanged)

    // Board-lifetime scope: NOT cancelled when activePathCanonical changes!
    val animScope = rememberCoroutineScope()

    var fingerPos by remember { mutableStateOf<Offset?>(null) }

    val tileAnim = remember(size) { List(size * size) { Animatable(0f) } }
    val letterPopAnim = remember(size) { List(size * size) { Animatable(0f) } }
    val letterTiltAnim = remember(size) { List(size * size) { Animatable(0f) } }

    // Per-tile job handles so updating tile B never interrupts tile A's animation
    val tileJobs = remember(size) { arrayOfNulls<Job>(size * size) }
    val letterPopJobs = remember(size) { arrayOfNulls<Job>(size * size) }
    val letterTiltJobs = remember(size) { arrayOfNulls<Job>(size * size) }

    // Independent self-removing ripple rings — impossible for a circle to ever freeze on screen
    val ripples = remember(size) { mutableStateListOf<TileRipple>() }
    var prevActiveSet by remember(size) { mutableStateOf<Set<CellCoord>>(emptySet()) }

    DisposableEffect(size) {
        onDispose {
            tileJobs.forEach { it?.cancel() }
            letterPopJobs.forEach { it?.cancel() }
            letterTiltJobs.forEach { it?.cancel() }
            ripples.clear()
        }
    }

    // This LaunchedEffect ONLY diffs membership and dispatches independent animations onto animScope
    LaunchedEffect(activePathCanonical, size) {
        val activeSet = activePathCanonical.toHashSet()

        for (r in 0 until size) {
            for (c in 0 until size) {
                val idx = r * size + c
                val coord = CellCoord(r, c)
                val isNowActive = coord in activeSet
                val wasActive = coord in prevActiveSet

                if (isNowActive && !wasActive) {
                    // Tile SELECTED: launch complete pop + color + tilt + ripple on animScope
                    tileJobs[idx]?.cancel()
                    letterPopJobs[idx]?.cancel()
                    letterTiltJobs[idx]?.cancel()

                    tileJobs[idx] = animScope.launch {
                        tileAnim[idx].animateTo(
                            1f,
                            animationSpec = spring(
                                dampingRatio = 0.56f,
                                stiffness = Spring.StiffnessHigh,
                            ),
                        )
                    }
                    letterPopJobs[idx] = animScope.launch {
                        val startVal = letterPopAnim[idx].value.coerceIn(0f, 0.45f)
                        letterPopAnim[idx].snapTo(startVal)
                        letterPopAnim[idx].animateTo(
                            1f,
                            animationSpec = spring(
                                dampingRatio = 0.36f,
                                stiffness = 560f,
                            ),
                        )
                    }
                    val tiltStart = if ((r + c) % 2 == 0) -11f else 11f
                    letterTiltJobs[idx] = animScope.launch {
                        letterTiltAnim[idx].snapTo(tiltStart)
                        letterTiltAnim[idx].animateTo(
                            0f,
                            animationSpec = spring(
                                dampingRatio = 0.42f,
                                stiffness = 520f,
                            ),
                        )
                    }

                    if (!numberedReviewPath) {
                        val ripple = TileRipple(coord)
                        ripples.add(ripple)
                        animScope.launch {
                            try {
                                ripple.progress.animateTo(1f, animationSpec = tween(durationMillis = 300))
                            } finally {
                                ripples.remove(ripple)
                            }
                        }
                    }
                } else if (!isNowActive && wasActive) {
                    // Tile UNSELECTED: finish reaching its peak first if released super fast, then settle cleanly!
                    tileJobs[idx]?.cancel()
                    letterPopJobs[idx]?.cancel()
                    letterTiltJobs[idx]?.cancel()

                    tileJobs[idx] = animScope.launch {
                        if (tileAnim[idx].value < 0.85f) {
                            tileAnim[idx].animateTo(1f, animationSpec = tween(durationMillis = 55))
                        }
                        tileAnim[idx].animateTo(0f, animationSpec = tween(durationMillis = 160))
                    }
                    letterPopJobs[idx] = animScope.launch {
                        if (letterPopAnim[idx].value < 0.78f) {
                            letterPopAnim[idx].animateTo(1f, animationSpec = tween(durationMillis = 70))
                        }
                        letterPopAnim[idx].animateTo(0f, animationSpec = tween(durationMillis = 155))
                    }
                    letterTiltJobs[idx] = animScope.launch {
                        letterTiltAnim[idx].animateTo(0f, animationSpec = tween(durationMillis = 135))
                    }
                }
            }
        }
        prevActiveSet = activeSet
    }

    val trayCorner = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(trayCorner)
            .background(
                Brush.verticalGradient(
                    listOf(NetflixColors.TrayTop, NetflixColors.TrayBottom)
                )
            )
            .pointerInput(interactive, tapToSpell, size) {
                if (!interactive) return@pointerInput
                if (tapToSpell) {
                    detectTapGestures { offset ->
                        hitTestTile(
                            offset = offset,
                            boardWidthPx = this.size.width.toFloat(),
                            gridSize = size,
                            paddingPx = 10.dp.toPx(),
                            gapPx = (if (size == 6) 5.dp else if (size == 5) 6.dp else 7.dp).toPx(),
                            useCircleRadius = false,
                        )?.let { displayCoord ->
                            val canonical = BoardRotation.displayToCanonical(displayCoord, size, latestRotation)
                            latestOnTileTapped(canonical)
                        }
                    }
                } else {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            fingerPos = startOffset
                            latestOnGestureActive(true)
                            val displayCoord = hitTestTile(
                                offset = startOffset,
                                boardWidthPx = this.size.width.toFloat(),
                                gridSize = size,
                                paddingPx = 10.dp.toPx(),
                                gapPx = (if (size == 6) 5.dp else if (size == 5) 6.dp else 7.dp).toPx(),
                                useCircleRadius = false,
                            )
                            if (displayCoord != null) {
                                val canonical = BoardRotation.displayToCanonical(displayCoord, size, latestRotation)
                                latestOnPathChanged(listOf(canonical))
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            fingerPos = change.position
                            val displayCoord = hitTestTile(
                                offset = change.position,
                                boardWidthPx = this.size.width.toFloat(),
                                gridSize = size,
                                paddingPx = 10.dp.toPx(),
                                gapPx = (if (size == 6) 5.dp else if (size == 5) 6.dp else 7.dp).toPx(),
                                useCircleRadius = true,
                            ) ?: return@detectDragGestures

                            val canonical = BoardRotation.displayToCanonical(displayCoord, size, latestRotation)
                            val current = latestPath
                            when {
                                current.isEmpty() -> latestOnPathChanged(listOf(canonical))
                                current.last() == canonical -> Unit
                                current.size >= 2 && current[current.size - 2] == canonical -> {
                                    latestOnPathChanged(current.dropLast(1))
                                }
                                canonical !in current && isAdjacent(current.last(), canonical) -> {
                                    latestOnPathChanged(current + canonical)
                                }
                            }
                        },
                        onDragEnd = {
                            val submitted = latestPath
                            fingerPos = null
                            latestOnGestureActive(false)
                            if (submitted.isNotEmpty()) {
                                latestOnSwipeSubmitted(submitted)
                            }
                            latestOnPathChanged(emptyList())
                        },
                        onDragCancel = {
                            fingerPos = null
                            latestOnGestureActive(false)
                            latestOnPathChanged(emptyList())
                        },
                    )
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 10.dp.toPx()
            val gap = (if (size == 6) 5.dp else if (size == 5) 6.dp else 7.dp).toPx()
            val innerW = this.size.width - pad * 2f
            val cellSize = (innerW - gap * (size - 1)) / size
            val bevelHeight = (cellSize * 0.085f).coerceIn(3.dp.toPx(), 7.dp.toPx())
            val corner = (cellSize * 0.16f).coerceIn(6.dp.toPx(), 14.dp.toPx())

            val activeSet = activePathCanonical.toHashSet()
            val hintSet = hintPathCanonical.toHashSet()

            fun tileOrigin(displayRow: Int, displayCol: Int): Offset = Offset(
                x = pad + displayCol * (cellSize + gap),
                y = pad + displayRow * (cellSize + gap),
            )

            fun tileCenter(canonical: CellCoord): Offset {
                val dc = BoardRotation.canonicalToDisplay(canonical, size, rotationQuarterTurns)
                val o = tileOrigin(dc.row, dc.col)
                return Offset(o.x + cellSize * 0.5f, o.y + (cellSize - bevelHeight * 0.4f) * 0.5f)
            }

            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD,
                )
            }

            fun drawTile(canonR: Int, canonC: Int) {
                val idx = canonR * size + canonC
                if (idx >= board.size) return
                val letter = board[idx]
                val canon = CellCoord(canonR, canonC)
                val disp = BoardRotation.canonicalToDisplay(canon, size, rotationQuarterTurns)
                val origin = tileOrigin(disp.row, disp.col)

                val p = tileAnim[idx].value
                val pColor = p.coerceIn(0f, 1f)
                val lp = letterPopAnim[idx].value
                val tilt = letterTiltAnim[idx].value
                val isHint = pColor < 0.1f && canon in hintSet
                val isElevated = pColor > 0.02f || lp > 0.02f || canon in activeSet

                val faceColor = if (isHint) {
                    NetflixColors.TileHintFace
                } else {
                    lerp(NetflixColors.TileFace, NetflixColors.TileActiveFace, pColor)
                }
                val bevelColor = if (isHint) {
                    NetflixColors.TileHintBevel
                } else {
                    lerp(NetflixColors.TileBevel, NetflixColors.TileActiveBevel, pColor)
                }
                val letterColor = if (isHint) {
                    NetflixColors.TileHintText
                } else {
                    lerp(NetflixColors.TileText, NetflixColors.TileActiveText, pColor)
                }

                val tileScale = if (numberedReviewPath) {
                    1f + p * 0.02f
                } else {
                    1f + p * 0.055f
                }
                val center = Offset(origin.x + cellSize * 0.5f, origin.y + cellSize * 0.5f)
                val faceH = cellSize - bevelHeight
                val pressOffset = if (isElevated && !numberedReviewPath) bevelHeight * 0.25f * pColor else 0f

                scale(scaleX = tileScale, scaleY = tileScale, pivot = center) {
                    if (pColor > 0.05f) {
                        drawRoundRect(
                            color = NetflixColors.CyanAccent.copy(alpha = 0.35f * pColor),
                            topLeft = Offset(origin.x - 2.dp.toPx(), origin.y - 2.dp.toPx()),
                            size = Size(cellSize + 4.dp.toPx(), cellSize + 4.dp.toPx()),
                            cornerRadius = CornerRadius(corner + 2.dp.toPx()),
                        )
                    }

                    // Bottom 3D bevel lip
                    drawRoundRect(
                        color = bevelColor,
                        topLeft = Offset(origin.x, origin.y + bevelHeight * 0.35f),
                        size = Size(cellSize, cellSize - bevelHeight * 0.35f),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                    // Flat top keycap face
                    drawRoundRect(
                        color = faceColor,
                        topLeft = Offset(origin.x, origin.y + pressOffset),
                        size = Size(cellSize, faceH),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                    // Crisp white selection rim on active / hint tiles
                    if (pColor > 0.05f || isHint) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (isHint) 0.85f else 0.92f * pColor),
                            topLeft = Offset(origin.x + 1f, origin.y + pressOffset + 1f),
                            size = Size(cellSize - 2f, faceH - 2f),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = 2.2.dp.toPx()),
                        )
                    }
                    // Subtle glossy sheen across top half of selected tile
                    if (pColor > 0.1f) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.24f * pColor),
                            topLeft = Offset(origin.x + 2.dp.toPx(), origin.y + pressOffset + 2.dp.toPx()),
                            size = Size(cellSize - 4.dp.toPx(), faceH * 0.42f),
                            cornerRadius = CornerRadius(corner * 0.85f, corner * 0.85f),
                        )
                    }

                    // Independent animated letter glyph: leaps, pops bigger with overshoot, wobbles slightly
                    val letterScale = if (numberedReviewPath) {
                        1f + lp.coerceIn(0f, 1.3f) * 0.08f
                    } else {
                        1f + lp.coerceAtLeast(0f) * 0.24f
                    }
                    val letterLiftY = if (numberedReviewPath) 0f else -lp.coerceAtLeast(0f) * cellSize * 0.055f

                    val displayText = if (hideLetters) "" else letter
                    if (displayText.isNotEmpty()) {
                        val fontScale = if (displayText.length >= 2) 0.41f else 0.52f
                        textPaint.textSize = cellSize * fontScale
                        textPaint.color = letterColor.toArgb()
                        val glyphCenter = Offset(origin.x + cellSize * 0.5f, origin.y + pressOffset + faceH * 0.5f)
                        val textY = glyphCenter.y - (textPaint.descent() + textPaint.ascent()) * 0.5f

                        translate(top = letterLiftY) {
                            rotate(degrees = tilt, pivot = glyphCenter) {
                                scale(scaleX = letterScale, scaleY = letterScale, pivot = glyphCenter) {
                                    if (lp > 0.08f) {
                                        textPaint.color = android.graphics.Color.argb(
                                            (55 * pColor).toInt(),
                                            49, 2, 82,
                                        )
                                        drawContext.canvas.nativeCanvas.drawText(
                                            displayText,
                                            glyphCenter.x,
                                            textY + 2.dp.toPx(),
                                            textPaint,
                                        )
                                        textPaint.color = letterColor.toArgb()
                                    }
                                    drawContext.canvas.nativeCanvas.drawText(
                                        displayText,
                                        glyphCenter.x,
                                        textY,
                                        textPaint,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pass 1: Idle tiles
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val idx = r * size + c
                    val animating = tileAnim[idx].value >= 0.02f || letterPopAnim[idx].value >= 0.02f
                    if (!animating && CellCoord(r, c) !in activeSet) {
                        drawTile(r, c)
                    }
                }
            }

            // Live pink-to-cyan swipe trail between idle and popped tiles
            val trailPath = when {
                activePathCanonical.isNotEmpty() -> activePathCanonical
                hintPathCanonical.size >= 2 -> hintPathCanonical
                else -> emptyList()
            }
            val finger = if (!numberedReviewPath && !tapToSpell) fingerPos else null
            if (!numberedReviewPath && (trailPath.size >= 2 || (trailPath.size == 1 && finger != null))) {
                val pts = trailPath.map { tileCenter(it) }.toMutableList()
                if (finger != null && activePathCanonical.isNotEmpty()) {
                    pts.add(finger)
                }
                if (pts.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    }
                    val strokeW = cellSize * 0.14f
                    drawPath(
                        path = linePath,
                        color = NetflixColors.PillDark.copy(alpha = 0.45f),
                        style = Stroke(width = strokeW + 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = linePath,
                        brush = Brush.linearGradient(
                            colors = listOf(NetflixColors.TrailStartPink, NetflixColors.TrailEndCyan),
                            start = pts.first(),
                            end = pts.last(),
                        ),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }

            // Pass 2: Active & settling tiles always draw cleanly on top
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val idx = r * size + c
                    val animating = tileAnim[idx].value >= 0.02f || letterPopAnim[idx].value >= 0.02f
                    if (animating || CellCoord(r, c) in activeSet) {
                        drawTile(r, c)
                    }
                }
            }

            // Independent self-removing ripple rings (every ripple completes and disappears cleanly)
            for (ripple in ripples) {
                val pp = ripple.progress.value
                if (pp in 0f..0.999f) {
                    val center = tileCenter(ripple.coord)
                    val radius = cellSize * (0.28f + 0.42f * pp)
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - pp) * 0.72f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx() * (1f - pp * 0.5f)),
                    )
                }
            }

            // Review mode: draw crisp pink-to-cyan trail + numbered step badges above tiles
            if (numberedReviewPath && activePathCanonical.isNotEmpty()) {
                val pts = activePathCanonical.map { tileCenter(it) }
                if (pts.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    }
                    val strokeW = cellSize * 0.12f
                    drawPath(
                        path = linePath,
                        color = NetflixColors.PillDark.copy(alpha = 0.45f),
                        style = Stroke(width = strokeW + 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = linePath,
                        brush = Brush.linearGradient(
                            colors = listOf(NetflixColors.TrailStartPink, NetflixColors.TrailEndCyan),
                            start = pts.first(),
                            end = pts.last(),
                        ),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                val badgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    textSize = (cellSize * 0.22f).coerceAtLeast(10.dp.toPx())
                }
                val badgeR = (cellSize * 0.16f).coerceAtLeast(8.dp.toPx())
                activePathCanonical.forEachIndexed { idx, canon ->
                    val disp = BoardRotation.canonicalToDisplay(canon, size, rotationQuarterTurns)
                    val o = tileOrigin(disp.row, disp.col)
                    val bx = o.x + cellSize - badgeR * 0.85f
                    val by = o.y + badgeR * 0.85f
                    val fill = when (idx) {
                        0 -> NetflixColors.BonusGold
                        activePathCanonical.lastIndex -> NetflixColors.MinBadgeMagenta
                        else -> Color.White
                    }
                    drawCircle(color = fill, radius = badgeR, center = Offset(bx, by))
                    drawCircle(
                        color = NetflixColors.PillDark,
                        radius = badgeR,
                        center = Offset(bx, by),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    val numY = by - (badgePaint.descent() + badgePaint.ascent()) * 0.5f
                    badgePaint.color = if (idx == activePathCanonical.lastIndex) {
                        android.graphics.Color.WHITE
                    } else {
                        android.graphics.Color.rgb(49, 2, 82)
                    }
                    drawContext.canvas.nativeCanvas.drawText((idx + 1).toString(), bx, numY, badgePaint)
                }
            }
        }
    }
}

private fun isAdjacent(a: CellCoord, b: CellCoord): Boolean {
    val dr = abs(a.row - b.row)
    val dc = abs(a.col - b.col)
    return dr <= 1 && dc <= 1 && (dr != 0 || dc != 0)
}

private fun hitTestTile(
    offset: Offset,
    boardWidthPx: Float,
    gridSize: Int,
    paddingPx: Float,
    gapPx: Float,
    useCircleRadius: Boolean,
): CellCoord? {
    val innerW = boardWidthPx - paddingPx * 2f
    if (innerW <= 0f) return null
    val cellSize = (innerW - gapPx * (gridSize - 1)) / gridSize
    val stride = cellSize + gapPx

    val col = ((offset.x - paddingPx) / stride).toInt()
    val row = ((offset.y - paddingPx) / stride).toInt()
    if (row !in 0 until gridSize || col !in 0 until gridSize) return null

    val cx = paddingPx + col * stride + cellSize * 0.5f
    val cy = paddingPx + row * stride + cellSize * 0.5f
    if (useCircleRadius) {
        val dist = hypot(offset.x - cx, offset.y - cy)
        if (dist > cellSize * 0.40f) return null
    }
    return CellCoord(row, col)
}
