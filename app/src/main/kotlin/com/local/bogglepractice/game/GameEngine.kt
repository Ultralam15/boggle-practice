package com.local.bogglepractice.game

import com.local.bogglepractice.solver.BoggleSolver
import com.local.bogglepractice.solver.SolvedWord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Pure-Kotlin round & multi-round session state machine with a monotonic clock abstraction.
 * Handles countdown, pause/resume, grace-finish swiping, board rotation, progressive hints,
 * word submission validation, and building CompletedRound review records.
 */
class GameEngine(
    private val clockMs: () -> Long = { System.nanoTime() / 1_000_000L },
) {
    private val _round = MutableStateFlow(ActiveRoundState())
    val round: StateFlow<ActiveRoundState> = _round.asStateFlow()

    private val _sessionRounds = MutableStateFlow<List<CompletedRound>>(emptyList())
    val sessionRounds: StateFlow<List<CompletedRound>> = _sessionRounds.asStateFlow()

    private var validWordMap: Map<String, SolvedWord> = emptyMap()
    private var endDeadlineMs: Long = 0L
    private var countdownDeadlineMs: Long = 0L
    private var graceDeadlineMs: Long = 0L
    private var activeSegmentStartMs: Long = 0L
    private var accumulatedActiveMs: Long = 0L
    private var feedbackSeq: Long = 0L
    private var currentBoardSeed: String = ""

    fun startNewSession(config: GameConfig, solver: BoggleSolver) {
        _sessionRounds.value = emptyList()
        startRound(roundNumber = 1, config = config, solver = solver, forcedSeed = config.customSeed)
    }

    fun startNextRound(solver: BoggleSolver) {
        val current = _round.value
        val nextNum = current.roundNumber + 1
        startRound(
            roundNumber = nextNum,
            config = current.config.copy(customSeed = ""),
            solver = solver,
            forcedSeed = "",
        )
    }

    fun retrySameBoard(solver: BoggleSolver) {
        val current = _round.value
        startRound(
            roundNumber = 1,
            config = current.config.copy(roundsPerSession = 1, customSeed = currentBoardSeed),
            solver = solver,
            forcedSeed = currentBoardSeed,
        )
    }

    fun replayCompletedRound(record: CompletedRound, currentConfig: GameConfig, solver: BoggleSolver) {
        val replayConfig = currentConfig.copy(
            gridSize = record.gridSize,
            durationSeconds = record.durationSeconds,
            untimed = record.untimed,
            roundsPerSession = 1,
            minLength = record.minLength,
            scoringMode = record.scoringMode,
            customSeed = record.seed,
        )
        _sessionRounds.value = emptyList()
        startRound(roundNumber = 1, config = replayConfig, solver = solver, forcedSeed = record.seed)
    }

    private fun startRound(
        roundNumber: Int,
        config: GameConfig,
        solver: BoggleSolver,
        forcedSeed: String,
    ) {
        val generated = BoggleDice.generate(
            size = config.gridSize,
            minLength = config.minLength,
            solver = solver,
            qualityFilter = config.qualityFilter,
            explicitSeed = forcedSeed,
        )
        currentBoardSeed = generated.seed
        val scoredWords = generated.solvedWords.map { sw ->
            sw.copy(score = ScoringRules.score(sw.length, config.scoringMode))
        }
        validWordMap = scoredWords.associateBy { it.word }
        val maxScore = scoredWords.sumOf { it.score }
        val now = clockMs()
        val initialRemainingMs = if (config.untimed) Long.MAX_VALUE else config.durationSeconds * 1000L

        accumulatedActiveMs = 0L
        val initialPhase = if (config.countdownEnabled) {
            countdownDeadlineMs = now + 3_000L
            endDeadlineMs = 0L
            activeSegmentStartMs = 0L
            RoundPhase.COUNTDOWN
        } else {
            countdownDeadlineMs = 0L
            endDeadlineMs = if (config.untimed) 0L else now + initialRemainingMs
            activeSegmentStartMs = now
            RoundPhase.PLAYING
        }

        _round.value = ActiveRoundState(
            phase = initialPhase,
            roundNumber = roundNumber,
            totalRounds = config.roundsPerSession,
            seed = generated.seed,
            config = config,
            board = generated.board,
            rotationQuarterTurns = 0,
            allValidWords = scoredWords,
            foundWords = emptyList(),
            hintedWords = emptySet(),
            score = 0,
            maxScore = maxScore,
            remainingMs = initialRemainingMs,
            countdownSecondsLeft = 3,
            activeHint = null,
            lastFeedback = null,
            endedByTimer = false,
            showTimeUpFlash = false,
        )
    }

    /**
     * Advances the monotonic timer. Returns a newly CompletedRound exactly once when a round finishes.
     */
    fun tick(isGestureActive: Boolean = false): CompletedRound? {
        val current = _round.value
        val now = clockMs()

        when (current.phase) {
            RoundPhase.COUNTDOWN -> {
                val leftMs = countdownDeadlineMs - now
                if (leftMs <= 0L) {
                    val durMs = if (current.config.untimed) Long.MAX_VALUE else current.config.durationSeconds * 1000L
                    endDeadlineMs = if (current.config.untimed) 0L else now + durMs
                    activeSegmentStartMs = now
                    _round.update {
                        it.copy(
                            phase = RoundPhase.PLAYING,
                            remainingMs = durMs,
                            countdownSecondsLeft = 0,
                        )
                    }
                } else {
                    val secs = ((leftMs + 999L) / 1000L).toInt().coerceIn(1, 3)
                    if (secs != current.countdownSecondsLeft) {
                        _round.update { it.copy(countdownSecondsLeft = secs) }
                    }
                }
                return null
            }

            RoundPhase.PLAYING -> {
                if (current.config.untimed) return null
                val remaining = (endDeadlineMs - now).coerceAtLeast(0L)
                if (remaining == 0L) {
                    return if (current.config.graceFinishEnabled && isGestureActive) {
                        graceDeadlineMs = now + 2_000L
                        _round.update { it.copy(phase = RoundPhase.GRACE, remainingMs = 0L) }
                        null
                    } else {
                        finishRound(endedByTimer = true)
                    }
                }
                if (remaining != current.remainingMs) {
                    _round.update { it.copy(remainingMs = remaining) }
                }
                return null
            }

            RoundPhase.GRACE -> {
                if (!isGestureActive || now >= graceDeadlineMs) {
                    return finishRound(endedByTimer = true)
                }
                return null
            }

            RoundPhase.PAUSED, RoundPhase.ENDED -> return null
        }
    }

    fun submitWord(rawWord: String): SubmitFeedback {
        val current = _round.value
        val word = rawWord.trim().uppercase()
        if (current.phase != RoundPhase.PLAYING && current.phase != RoundPhase.GRACE) {
            return SubmitFeedback(word, SubmitOutcome.INVALID, id = ++feedbackSeq)
        }

        val feedback = when {
            word.length < current.config.minLength -> {
                SubmitFeedback(word, SubmitOutcome.TOO_SHORT, id = ++feedbackSeq)
            }
            word in current.foundSet -> {
                SubmitFeedback(word, SubmitOutcome.DUPLICATE, id = ++feedbackSeq)
            }
            word in validWordMap -> {
                val solved = validWordMap[word]!!
                val newFound = listOf(word) + current.foundWords
                val nextHint = current.activeHint?.takeIf { it.targetWord != word }
                _round.update {
                    it.copy(
                        foundWords = newFound,
                        score = it.score + solved.score,
                        activeHint = nextHint,
                    )
                }
                SubmitFeedback(
                    word = word,
                    outcome = SubmitOutcome.VALID,
                    points = solved.score,
                    isBonus = word.length >= 6,
                    id = ++feedbackSeq,
                )
            }
            else -> {
                SubmitFeedback(word, SubmitOutcome.INVALID, id = ++feedbackSeq)
            }
        }

        _round.update { it.copy(lastFeedback = feedback) }
        return feedback
    }

    fun rotate(deltaQuarterTurns: Int) {
        _round.update { it.copy(rotationQuarterTurns = it.rotationQuarterTurns + deltaQuarterTurns) }
    }

    fun requestHint() {
        val current = _round.value
        if (!current.config.hintsEnabled) return
        if (current.phase != RoundPhase.PLAYING) return

        val found = current.foundSet
        val existing = current.activeHint
        if (existing != null && existing.targetWord !in found && existing.revealedStep < 3) {
            val solved = validWordMap[existing.targetWord] ?: return
            val nextStep = existing.revealedStep + 1
            val revealedCount = when (nextStep) {
                1 -> 1
                2 -> minOf(2, solved.path.size)
                else -> solved.path.size
            }
            _round.update {
                it.copy(
                    activeHint = existing.copy(
                        revealedStep = nextStep,
                        revealedPath = solved.path.take(revealedCount),
                    ),
                    hintedWords = it.hintedWords + existing.targetWord,
                )
            }
            return
        }

        // Prefer longest unfound word (top pool) so hints genuinely teach high-value patterns
        val candidate = current.allValidWords.firstOrNull { it.word !in found } ?: return
        _round.update {
            it.copy(
                activeHint = HintState(
                    targetWord = candidate.word,
                    revealedPath = candidate.path.take(1),
                    revealedStep = 1,
                ),
                hintedWords = it.hintedWords + candidate.word,
            )
        }
    }

    fun clearHint() {
        _round.update { it.copy(activeHint = null) }
    }

    fun pause() {
        val current = _round.value
        val now = clockMs()
        if (current.phase == RoundPhase.PLAYING) {
            if (activeSegmentStartMs > 0L) {
                accumulatedActiveMs += (now - activeSegmentStartMs).coerceAtLeast(0L)
                activeSegmentStartMs = 0L
            }
            val rem = if (current.config.untimed) Long.MAX_VALUE else (endDeadlineMs - now).coerceAtLeast(0L)
            _round.update { it.copy(phase = RoundPhase.PAUSED, remainingMs = rem) }
        } else if (current.phase == RoundPhase.COUNTDOWN) {
            _round.update { it.copy(phase = RoundPhase.PAUSED) }
        }
    }

    fun resume() {
        val current = _round.value
        if (current.phase != RoundPhase.PAUSED) return
        val now = clockMs()
        activeSegmentStartMs = now
        if (!current.config.untimed) {
            endDeadlineMs = now + current.remainingMs
        }
        _round.update { it.copy(phase = RoundPhase.PLAYING) }
    }

    fun endRoundEarly(): CompletedRound = finishRound(endedByTimer = false)

    private fun finishRound(endedByTimer: Boolean): CompletedRound {
        val current = _round.value
        val now = clockMs()
        if (activeSegmentStartMs > 0L) {
            accumulatedActiveMs += (now - activeSegmentStartMs).coerceAtLeast(0L)
            activeSegmentStartMs = 0L
        }
        val elapsedSec = if (endedByTimer && !current.config.untimed) {
            current.config.durationSeconds
        } else {
            ((accumulatedActiveMs + 500L) / 1000L).toInt().coerceAtLeast(1)
        }
        val longestFound = current.foundWords.maxByOrNull { it.length } ?: ""
        val longestPossible = current.allValidWords.maxByOrNull { it.length }?.word ?: ""
        val completed = CompletedRound(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            seed = current.seed,
            gridSize = current.config.gridSize,
            durationSeconds = current.config.durationSeconds,
            untimed = current.config.untimed,
            minLength = current.config.minLength,
            scoringMode = current.config.scoringMode,
            board = current.board,
            foundWords = current.foundWords.sortedWith(compareByDescending<String> { it.length }.thenBy { it }),
            hintedWords = current.hintedWords.toList(),
            score = current.score,
            maxScore = current.maxScore,
            totalPossibleWords = current.allValidWords.size,
            longestFound = longestFound,
            longestPossible = longestPossible,
            elapsedSeconds = elapsedSec,
        )
        _round.update {
            it.copy(
                phase = RoundPhase.ENDED,
                remainingMs = if (endedByTimer && !it.config.untimed) 0L else it.remainingMs,
                endedByTimer = endedByTimer,
                showTimeUpFlash = endedByTimer,
                activeHint = null,
            )
        }
        _sessionRounds.update { it + completed }
        return completed
    }
}
