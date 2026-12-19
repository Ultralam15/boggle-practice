package com.local.bogglepractice.game

import com.local.bogglepractice.solver.BoggleSolver
import com.local.bogglepractice.solver.TrieDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun countdownPlayPauseGraceAndEndWorkDeterministically() {
        var nowMs = 1_000L
        val engine = GameEngine(clockMs = { nowMs })
        val dict = TrieDictionary.fromWords(listOf("quiet", "mode", "tone", "note", "mod", "quote"))
        val solver = BoggleSolver(dict)

        val config = GameConfig(
            gridSize = 4,
            durationSeconds = 60,
            minLength = 4,
            countdownEnabled = true,
            graceFinishEnabled = true,
            qualityFilter = false,
            customSeed = "TEST01",
        )
        engine.startNewSession(config, solver)
        assertEquals(RoundPhase.COUNTDOWN, engine.round.value.phase)

        // Advance through 3s countdown
        nowMs += 3_050L
        assertNull(engine.tick())
        assertEquals(RoundPhase.PLAYING, engine.round.value.phase)
        assertEquals(60_000L, engine.round.value.remainingMs)

        // Spend 12s, pause for 30s, resume -> remaining should stay 48s
        nowMs += 12_000L
        assertNull(engine.tick())
        assertEquals(48_000L, engine.round.value.remainingMs)
        engine.pause()
        assertEquals(RoundPhase.PAUSED, engine.round.value.phase)
        nowMs += 30_000L
        engine.resume()
        assertEquals(RoundPhase.PLAYING, engine.round.value.phase)
        assertNull(engine.tick())
        assertEquals(48_000L, engine.round.value.remainingMs)

        // Expire timer while a swipe is active -> enters 2s GRACE
        nowMs += 48_000L
        assertNull(engine.tick(isGestureActive = true))
        assertEquals(RoundPhase.GRACE, engine.round.value.phase)

        // Releasing finger ends the round immediately
        val completed = engine.tick(isGestureActive = false)
        assertNotNull(completed)
        assertEquals(RoundPhase.ENDED, engine.round.value.phase)
        assertTrue(engine.round.value.endedByTimer)
        assertEquals(60, completed!!.elapsedSeconds) // full 60s timer, excluding 3s countdown & 30s pause
    }

    @Test
    fun submitsValidDuplicateTooShortInvalidAndProgressiveHints() {
        var nowMs = 0L
        val engine = GameEngine(clockMs = { nowMs })
        val dict = TrieDictionary.fromWords(listOf("cats", "cast", "star", "arts", "carts", "car"))
        val solver = BoggleSolver(dict)

        // Find a real seed that contains at least 1 valid word using custom generation
        val config = GameConfig(
            gridSize = 4,
            durationSeconds = 90,
            minLength = 4,
            countdownEnabled = false,
            hintsEnabled = true,
            qualityFilter = false,
        )
        var pickedSeed = ""
        for (i in 0..200) {
            val s = "HINT$i"
            val board = BoggleDice.roll(4, s)
            if (solver.solve(board, 4, 4).isNotEmpty()) {
                pickedSeed = s
                break
            }
        }
        assertTrue("Expected to find seed with valid word", pickedSeed.isNotEmpty())
        engine.startNewSession(config.copy(customSeed = pickedSeed), solver)

        val target = engine.round.value.allValidWords.first().word
        assertEquals(SubmitOutcome.TOO_SHORT, engine.submitWord("AB").outcome)
        assertEquals(SubmitOutcome.INVALID, engine.submitWord("ZZZZZ").outcome)

        val valid = engine.submitWord(target)
        assertEquals(SubmitOutcome.VALID, valid.outcome)
        assertTrue(valid.points > 0)
        assertEquals(1, engine.round.value.foundCount)
        assertEquals(valid.points, engine.round.value.score)

        assertEquals(SubmitOutcome.DUPLICATE, engine.submitWord(target).outcome)
        assertEquals(1, engine.round.value.foundCount)
        assertEquals(valid.points, engine.round.value.score)

        // Test progressive hint if another word exists
        if (engine.round.value.allValidWords.size > 1) {
            engine.requestHint()
            assertEquals(1, engine.round.value.activeHint?.revealedStep)
            engine.requestHint()
            assertEquals(2, engine.round.value.activeHint?.revealedStep)
            engine.requestHint()
            assertEquals(3, engine.round.value.activeHint?.revealedStep)
            assertTrue(engine.round.value.hintedWords.isNotEmpty())
        }
    }
}
