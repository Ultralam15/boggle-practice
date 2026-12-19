package com.local.bogglepractice.game

import com.local.bogglepractice.solver.CellCoord
import com.local.bogglepractice.solver.SolvedWord

enum class ScoringMode(val label: String, val hint: String) {
    CLASSIC("Classic", "3–4: 1 · 5: 2 · 6: 3 · 7: 5 · 8+: 11"),
    LENGTH_BONUS("Long+", "3: 1 · 4: 2 · 5: 4 · 6: 7 · 7: 11 · 8+: 16"),
}

object ScoringRules {
    fun score(length: Int, mode: ScoringMode): Int = when (mode) {
        ScoringMode.CLASSIC -> when {
            length < 3 -> 0
            length <= 4 -> 1
            length == 5 -> 2
            length == 6 -> 3
            length == 7 -> 5
            else -> 11
        }
        ScoringMode.LENGTH_BONUS -> when {
            length < 3 -> 0
            length == 3 -> 1
            length == 4 -> 2
            length == 5 -> 4
            length == 6 -> 7
            length == 7 -> 11
            else -> 16
        }
    }
}

data class GameConfig(
    val gridSize: Int = 4,
    val durationSeconds: Int = 180,
    val untimed: Boolean = false,
    val roundsPerSession: Int = 1,
    val minLength: Int = 4,
    val scoringMode: ScoringMode = ScoringMode.CLASSIC,
    val countdownEnabled: Boolean = true,
    val graceFinishEnabled: Boolean = true,
    val tapToSpell: Boolean = false,
    // Practice aids — explicitly OFF by default as requested
    val showRemainingCount: Boolean = false,
    val showLengthBreakdown: Boolean = false,
    val hintsEnabled: Boolean = false,
    val qualityFilter: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val customSeed: String = "",
) {
    val durationKey: String get() = if (untimed) "untimed" else "${durationSeconds}s"
    val durationLabel: String
        get() = if (untimed) "Untimed" else formatClock(durationSeconds * 1000L)

    companion object {
        const val MIN_DURATION_SEC = 30
        const val MAX_DURATION_SEC = 600
        const val STEP_DURATION_SEC = 15
        val QUICK_TIMER_CHIPS = listOf(60, 90, 120, 180)
        val MIN_LENGTH_OPTIONS = listOf(3, 4, 5)
        val GRID_SIZE_OPTIONS = listOf(4, 5, 6)
        val SESSION_ROUND_OPTIONS = listOf(1, 3, 5)

        fun clampDuration(seconds: Int): Int {
            val clamped = seconds.coerceIn(MIN_DURATION_SEC, MAX_DURATION_SEC)
            val steps = ((clamped - MIN_DURATION_SEC) + STEP_DURATION_SEC / 2) / STEP_DURATION_SEC
            return (MIN_DURATION_SEC + steps * STEP_DURATION_SEC).coerceIn(MIN_DURATION_SEC, MAX_DURATION_SEC)
        }
    }
}

fun formatClock(ms: Long): String {
    val safeSec = ((ms.coerceAtLeast(0L) + 999L) / 1000L)
    val mins = safeSec / 60L
    val secs = safeSec % 60L
    return "%d:%02d".format(mins, secs)
}

enum class RoundPhase { COUNTDOWN, PLAYING, GRACE, PAUSED, ENDED }

enum class SubmitOutcome { VALID, DUPLICATE, TOO_SHORT, INVALID }

data class SubmitFeedback(
    val word: String,
    val outcome: SubmitOutcome,
    val points: Int = 0,
    val isBonus: Boolean = false,
    val id: Long = 0L,
)

data class HintState(
    val targetWord: String,
    val revealedPath: List<CellCoord>,
    val revealedStep: Int, // 1 = start tile, 2 = first 2 tiles, 3 = full path
)

data class ActiveRoundState(
    val phase: RoundPhase = RoundPhase.PLAYING,
    val roundNumber: Int = 1,
    val totalRounds: Int = 1,
    val seed: String = "",
    val config: GameConfig = GameConfig(),
    val board: List<String> = emptyList(),
    val rotationQuarterTurns: Int = 0,
    val allValidWords: List<SolvedWord> = emptyList(),
    val foundWords: List<String> = emptyList(), // ordered newest-first for UI display
    val hintedWords: Set<String> = emptySet(),
    val score: Int = 0,
    val maxScore: Int = 0,
    val remainingMs: Long = 180_000L,
    val countdownSecondsLeft: Int = 3,
    val activeHint: HintState? = null,
    val lastFeedback: SubmitFeedback? = null,
    val endedByTimer: Boolean = false,
    val showTimeUpFlash: Boolean = false,
) {
    val foundCount: Int get() = foundWords.size
    val totalPossibleWords: Int get() = allValidWords.size
    val foundSet: Set<String> get() = foundWords.toHashSet()
}

data class CompletedRound(
    val id: String,
    val timestampMs: Long,
    val seed: String,
    val gridSize: Int,
    val durationSeconds: Int,
    val untimed: Boolean,
    val minLength: Int,
    val scoringMode: ScoringMode,
    val board: List<String>,
    val foundWords: List<String>,
    val hintedWords: List<String>,
    val score: Int,
    val maxScore: Int,
    val totalPossibleWords: Int,
    val longestFound: String,
    val longestPossible: String,
    val elapsedSeconds: Int = durationSeconds,
) {
    val durationKey: String get() = if (untimed) "untimed" else "${durationSeconds}s"
    val scorePercent: Int get() = if (maxScore > 0) ((score * 100f) / maxScore).toInt().coerceIn(0, 100) else 0
    val wpm: Double
        get() {
            val sec = elapsedSeconds.coerceAtLeast(1)
            return foundWords.size / (sec / 60.0)
        }
    val isNewPersonalBest: Boolean get() = false // computed externally against HistoryStore
}

/**
 * Pure coordinate rotation helpers so canonical board indices & solver paths stay stable
 * while the player rotates the board 90° CW or CCW mid-round.
 */
object BoardRotation {
    fun canonicalToDisplay(coord: CellCoord, size: Int, quarterTurnsCw: Int): CellCoord {
        val t = ((quarterTurnsCw % 4) + 4) % 4
        return when (t) {
            0 -> coord
            1 -> CellCoord(coord.col, size - 1 - coord.row)
            2 -> CellCoord(size - 1 - coord.row, size - 1 - coord.col)
            else -> CellCoord(size - 1 - coord.col, coord.row)
        }
    }

    fun displayToCanonical(coord: CellCoord, size: Int, quarterTurnsCw: Int): CellCoord {
        return canonicalToDisplay(coord, size, -quarterTurnsCw)
    }
}
