package com.local.bogglepractice.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.bogglepractice.feedback.FeedbackPlayer
import com.local.bogglepractice.game.ActiveRoundState
import com.local.bogglepractice.game.RoundPhase
import com.local.bogglepractice.game.ScoringRules
import com.local.bogglepractice.game.SubmitFeedback
import com.local.bogglepractice.solver.CellCoord
import kotlinx.coroutines.delay
import com.local.bogglepractice.ui.components.BoggleBoard
import com.local.bogglepractice.ui.components.CornerWordsCounter
import com.local.bogglepractice.ui.components.MinLengthBadge
import com.local.bogglepractice.ui.components.NetflixBackground
import com.local.bogglepractice.ui.components.NetflixPillCard
import com.local.bogglepractice.ui.components.NetflixTimerPill
import com.local.bogglepractice.ui.components.SmallIconPill
import com.local.bogglepractice.ui.components.WordPreviewPill
import com.local.bogglepractice.ui.components.WordResultChip
import com.local.bogglepractice.ui.theme.NetflixColors
import kotlin.math.abs

@Composable
fun GameScreen(
    state: ActiveRoundState,
    soundEnabled: Boolean,
    feedbackPlayer: FeedbackPlayer,
    onSubmitWord: (String) -> Unit,
    onRotate: (Int) -> Unit,
    onHintClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onEndEarlyClick: () -> Unit,
    onQuitToHome: () -> Unit,
    onToggleSound: () -> Unit,
    onGestureActiveChanged: (Boolean) -> Unit,
) {
    val view = LocalView.current
    var activePath by remember(state.seed, state.roundNumber) { mutableStateOf<List<CellCoord>>(emptyList()) }
    var showEndDialog by remember { mutableStateOf(false) }
    var showFoundList by remember { mutableStateOf(true) }
    var visibleFeedback by remember(state.seed, state.roundNumber) { mutableStateOf<SubmitFeedback?>(null) }

    LaunchedEffect(state.phase) {
        if (state.phase == RoundPhase.ENDED) {
            activePath = emptyList()
        }
    }

    // Auto-fade submit feedback popup after ~1.3s so the area above the board stays clean
    LaunchedEffect(state.lastFeedback?.id) {
        val fb = state.lastFeedback ?: return@LaunchedEffect
        visibleFeedback = fb
        delay(1_300L)
        if (visibleFeedback?.id == fb.id) {
            visibleFeedback = null
        }
    }

    val currentWord = remember(activePath, state.board) {
        activePath.joinToString("") { coord ->
            val idx = coord.row * state.config.gridSize + coord.col
            state.board.getOrNull(idx).orEmpty()
        }
    }

    val totalDurationMs = if (state.config.untimed) 0L else state.config.durationSeconds * 1000L
    val isPlayable = state.phase == RoundPhase.PLAYING || state.phase == RoundPhase.GRACE
    val lowTimeIntensity = when {
        state.config.untimed -> 0f
        state.phase == RoundPhase.GRACE -> 1f
        state.phase == RoundPhase.PLAYING && state.remainingMs in 1..10_999L -> {
            ((11_000L - state.remainingMs).toFloat() / 10_000f).coerceIn(0.15f, 1f)
        }
        else -> 0f
    }

    NetflixBackground(
        showTimeUpStripes = state.showTimeUpFlash,
        lowTimeIntensity = lowTimeIntensity,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top HUD bar — words-found counter is ALWAYS pinned in the top-right corner!
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NetflixTimerPill(
                        remainingMs = state.remainingMs,
                        totalDurationMs = totalDurationMs,
                        untimed = state.config.untimed,
                        isGrace = state.phase == RoundPhase.GRACE,
                    )

                    // Score pill (+ round X/Y in multi-round sessions)
                    NetflixPillCard(cornerRadius = 50.dp, borderWidth = 2.dp) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${state.score} pts",
                                color = NetflixColors.BonusGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                            )
                            if (state.totalRounds > 1) {
                                Text(
                                    text = "Round ${state.roundNumber}/${state.totalRounds}",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // ALWAYS-VISIBLE words-found corner counter (never reveals total unless aid is ON!)
                    CornerWordsCounter(
                        foundCount = state.foundCount,
                        totalPossibleIfEnabled = if (state.config.showRemainingCount) state.totalPossibleWords else null,
                    )
                }

                // Secondary row: Min badge, Pause, End + optional sound toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MinLengthBadge(state.config.minLength)
                        Text(
                            text = "${state.config.gridSize}×${state.config.gridSize}",
                            color = NetflixColors.PillDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallIconPill(
                            label = if (soundEnabled) "♪ On" else "♪ Off",
                            onClick = onToggleSound,
                        )
                        SmallIconPill(label = "Pause", onClick = onPauseClick)
                        SmallIconPill(
                            label = "End",
                            onClick = { showEndDialog = true },
                            accentColor = NetflixColors.BonusGold,
                        )
                    }
                }

                // Optional length-breakdown practice aid (hidden when OFF)
                if (state.config.showLengthBreakdown) {
                    val foundSet = state.foundSet
                    val remainingByLen = state.allValidWords
                        .filter { it.word !in foundSet }
                        .groupingBy { if (it.length >= 8) 8 else it.length }
                        .eachCount()
                        .toSortedMap(compareByDescending { it })
                    val summary = if (remainingByLen.isEmpty()) {
                        "All words found!"
                    } else {
                        remainingByLen.entries.joinToString("  ·  ") { (len, cnt) ->
                            val lbl = if (len == 8) "8+" else "$len"
                            "$lbl: $cnt"
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        NetflixPillCard(
                            cornerRadius = 50.dp,
                            borderWidth = 1.5.dp,
                            fillColor = NetflixColors.PillDark.copy(alpha = 0.80f),
                        ) {
                            Text(
                                text = "Left — $summary",
                                color = NetflixColors.CyanAccent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Middle: Live Word Preview + 3D Beveled Board
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WordPreviewPill(
                    currentWord = currentWord,
                    feedback = visibleFeedback,
                    minLength = state.config.minLength,
                    scoringMode = state.config.scoringMode,
                )

                BoggleBoard(
                    board = state.board,
                    size = state.config.gridSize,
                    rotationQuarterTurns = state.rotationQuarterTurns,
                    activePathCanonical = if (state.phase == RoundPhase.COUNTDOWN || state.phase == RoundPhase.PAUSED) {
                        emptyList()
                    } else {
                        activePath
                    },
                    hintPathCanonical = if (state.phase == RoundPhase.COUNTDOWN || state.phase == RoundPhase.PAUSED) {
                        emptyList()
                    } else {
                        state.activeHint?.revealedPath ?: emptyList()
                    },
                    hideLetters = state.phase == RoundPhase.COUNTDOWN || state.phase == RoundPhase.PAUSED,
                    interactive = isPlayable,
                    tapToSpell = state.config.tapToSpell,
                    onPathChanged = { next ->
                        if (next.size != activePath.size && next.isNotEmpty()) {
                            feedbackPlayer.letterPop(
                                view = view,
                                pathLength = next.size,
                                isBacktrack = next.size < activePath.size,
                                hapticsEnabled = state.config.hapticsEnabled,
                                soundEnabled = state.config.soundEnabled,
                            )
                        }
                        activePath = next
                    },
                    onSwipeSubmitted = { path ->
                        val word = path.joinToString("") { c ->
                            state.board.getOrNull(c.row * state.config.gridSize + c.col).orEmpty()
                        }
                        if (path.size >= 2 || word.length >= state.config.minLength) {
                            onSubmitWord(word)
                        }
                    },
                    onTileTapped = { coord ->
                        val last = activePath.lastOrNull()
                        when {
                            last == null -> {
                                activePath = listOf(coord)
                                feedbackPlayer.letterPop(
                                    view, 1, isBacktrack = false,
                                    state.config.hapticsEnabled, state.config.soundEnabled,
                                )
                            }
                            last == coord -> {
                                activePath = activePath.dropLast(1)
                                feedbackPlayer.letterPop(
                                    view, activePath.size, isBacktrack = true,
                                    state.config.hapticsEnabled, state.config.soundEnabled,
                                )
                            }
                            coord !in activePath &&
                                abs(last.row - coord.row) <= 1 &&
                                abs(last.col - coord.col) <= 1 -> {
                                val next = activePath + coord
                                activePath = next
                                feedbackPlayer.letterPop(
                                    view, next.size, isBacktrack = false,
                                    state.config.hapticsEnabled, state.config.soundEnabled,
                                )
                            }
                        }
                    },
                    onGestureActiveChanged = onGestureActiveChanged,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Tap-to-spell submit/clear buttons
                if (state.config.tapToSpell) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SmallIconPill(
                            label = "Clear",
                            onClick = { activePath = emptyList() },
                            enabled = activePath.isNotEmpty(),
                        )
                        Button(
                            onClick = {
                                if (currentWord.isNotEmpty()) {
                                    onSubmitWord(currentWord)
                                    activePath = emptyList()
                                }
                            },
                            enabled = currentWord.isNotEmpty() && isPlayable,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NetflixColors.ValidMintGreen,
                                contentColor = NetflixColors.ValidDarkText,
                            ),
                            border = BorderStroke(2.dp, Color.White),
                        ) {
                            Text("Submit", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Bottom bar: Rotate CW/CCW, optional Hint, and collapsible Found-Words strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallIconPill(label = "⟲ Rotate", onClick = { onRotate(-1) })
                        SmallIconPill(label = "⟳ Rotate", onClick = { onRotate(1) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.config.hintsEnabled) {
                            val hintLabel = when (state.activeHint?.revealedStep) {
                                1 -> "Hint 2/3"
                                2 -> "Hint 3/3"
                                3 -> "Next Hint"
                                else -> "★ Hint"
                            }
                            SmallIconPill(
                                label = hintLabel,
                                onClick = onHintClick,
                                accentColor = NetflixColors.BonusGold,
                                enabled = isPlayable,
                            )
                        }
                        SmallIconPill(
                            label = if (showFoundList) "Hide list" else "Show list",
                            onClick = { showFoundList = !showFoundList },
                        )
                    }
                }

                if (showFoundList) {
                    NetflixPillCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        cornerRadius = 16.dp,
                        borderWidth = 1.8.dp,
                        fillColor = NetflixColors.PillDark.copy(alpha = 0.80f),
                    ) {
                        if (state.foundWords.isEmpty()) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "Found words appear here",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp),
                            ) {
                                state.foundWords.forEach { w ->
                                    WordResultChip(
                                        word = w,
                                        points = ScoringRules.score(w.length, state.config.scoringMode),
                                        selected = false,
                                        isFound = true,
                                        isHinted = w in state.hintedWords,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3-2-1 Start Countdown Overlay
        if (state.phase == RoundPhase.COUNTDOWN) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(NetflixColors.PillDark.copy(alpha = 0.72f))
                    .clickable(enabled = true) {},
            ) {
                NetflixPillCard(cornerRadius = 32.dp, borderWidth = 4.dp) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 42.dp, vertical = 28.dp),
                    ) {
                        Text(
                            text = if (state.totalRounds > 1) "ROUND ${state.roundNumber}" else "GET READY",
                            color = NetflixColors.CyanAccent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            letterSpacing = 2.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${state.countdownSecondsLeft}",
                            color = NetflixColors.BonusGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 72.sp,
                        )
                    }
                }
            }
        }

        // Pause Overlay
        if (state.phase == RoundPhase.PAUSED) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(NetflixColors.PillDark.copy(alpha = 0.86f))
                    .clickable(enabled = true) {},
            ) {
                NetflixPillCard(cornerRadius = 26.dp, borderWidth = 3.dp) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 34.dp, vertical = 26.dp),
                    ) {
                        Text("PAUSED", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
                        Text(
                            text = "${state.foundCount} words found  ·  ${state.score} pts",
                            color = NetflixColors.CyanAccent,
                            fontWeight = FontWeight.Bold,
                        )
                        Button(
                            onClick = onResumeClick,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NetflixColors.ValidMintGreen,
                                contentColor = NetflixColors.ValidDarkText,
                            ),
                            border = BorderStroke(2.dp, Color.White),
                            modifier = Modifier.width(200.dp),
                        ) {
                            Text("Resume", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                        SmallIconPill(label = "End Round & Review", onClick = onEndEarlyClick, accentColor = NetflixColors.BonusGold)
                        SmallIconPill(label = "Quit to Home", onClick = onQuitToHome)
                    }
                }
            }
        }

        if (showEndDialog) {
            AlertDialog(
                onDismissRequest = { showEndDialog = false },
                containerColor = NetflixColors.PillDark,
                titleContentColor = Color.White,
                textContentColor = NetflixColors.SubtleText,
                title = { Text("End round early?", fontWeight = FontWeight.ExtraBold) },
                text = { Text("Your ${state.foundCount} found words will be scored and opened in Review.") },
                confirmButton = {
                    TextButton(onClick = { showEndDialog = false; onEndEarlyClick() }) {
                        Text("End & Review", color = NetflixColors.CyanAccent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEndDialog = false }) {
                        Text("Keep Playing", color = Color.White)
                    }
                },
            )
        }
    }
}
