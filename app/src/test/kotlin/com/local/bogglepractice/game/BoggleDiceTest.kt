package com.local.bogglepractice.game

import com.local.bogglepractice.solver.BoggleSolver
import com.local.bogglepractice.solver.CellCoord
import com.local.bogglepractice.solver.TrieDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BoggleDiceTest {

    private fun loadSolver(): BoggleSolver {
        val file = File("src/main/assets/dictionaries/enable1.txt")
        assertTrue("Missing enable1.txt at ${file.absolutePath}", file.exists())
        return BoggleSolver(file.inputStream().use { TrieDictionary.fromStream(it, 3) })
    }

    @Test
    fun seedsAreDeterministicAcrossAllGridSizes() {
        for (size in listOf(4, 5, 6)) {
            val a = BoggleDice.roll(size, "NETFX1")
            val b = BoggleDice.roll(size, "NETFX1")
            val c = BoggleDice.roll(size, "NETFX2")
            assertEquals(size * size, a.size)
            assertEquals("Same seed must match identically on ${size}x$size", a, b)
            assertFalse("Different seeds should differ on ${size}x$size", a == c)
            assertTrue("All tiles must be single letter or QU", a.all { it.length == 1 || it == "QU" })
        }
    }

    @Test
    fun qualityFilterProducesRichBoardsFor4x4_5x5_And6x6() {
        val solver = loadSolver()
        val b4 = BoggleDice.generate(4, minLength = 4, solver = solver, qualityFilter = true)
        val b5 = BoggleDice.generate(5, minLength = 4, solver = solver, qualityFilter = true)
        val b6 = BoggleDice.generate(6, minLength = 4, solver = solver, qualityFilter = true)
        assertTrue("4x4 should have >=24 words, got ${b4.solvedWords.size}", b4.solvedWords.size >= 24)
        assertTrue("5x5 should have >=55 words, got ${b5.solvedWords.size}", b5.solvedWords.size >= 55)
        assertTrue("6x6 should have >=100 words, got ${b6.solvedWords.size}", b6.solvedWords.size >= 100)
        println("Quality boards: 4x4=${b4.solvedWords.size} wds (${b4.seed}), 5x5=${b5.solvedWords.size} wds (${b5.seed}), 6x6=${b6.solvedWords.size} wds (${b6.seed})")
    }

    @Test
    fun rotationTransformsRoundTripCorrectly() {
        for (size in listOf(4, 5, 6)) {
            for (turns in -3..4) {
                for (r in 0 until size) {
                    for (c in 0 until size) {
                        val canon = CellCoord(r, c)
                        val disp = BoardRotation.canonicalToDisplay(canon, size, turns)
                        val back = BoardRotation.displayToCanonical(disp, size, turns)
                        assertEquals("Round-trip failed size=$size turns=$turns $canon", canon, back)
                    }
                }
            }
        }
    }

    @Test
    fun durationSliderSnapsTo15SecondIncrements() {
        assertEquals(30, GameConfig.clampDuration(10))
        assertEquals(30, GameConfig.clampDuration(30))
        assertEquals(45, GameConfig.clampDuration(44))
        assertEquals(45, GameConfig.clampDuration(46))
        assertEquals(60, GameConfig.clampDuration(60))
        assertEquals(180, GameConfig.clampDuration(180))
        assertEquals(600, GameConfig.clampDuration(700))
        assertEquals(listOf(60, 90, 120, 180), GameConfig.QUICK_TIMER_CHIPS)
        assertEquals(4, GameConfig().minLength)
        assertFalse(GameConfig().showRemainingCount)
        assertFalse(GameConfig().showLengthBreakdown)
        assertFalse(GameConfig().hintsEnabled)
    }
}
