package com.local.bogglepractice.game

import com.local.bogglepractice.solver.BoggleSolver
import com.local.bogglepractice.solver.SolvedWord
import kotlin.random.Random

/**
 * Authentic standard Qu-only English Boggle dice sets matching Netflix Boggle Party style
 * across 4×4 (16 dice), 5×5 (25 dice), and 6×6 (36 dice). No double-letter or blocker cubes.
 */
object BoggleDice {

    // Official Hasbro 4×4 English Boggle dice (16 cubes, 6 faces each)
    private val DICE_4X4 = listOf(
        arrayOf("A", "A", "E", "E", "G", "N"),
        arrayOf("E", "L", "R", "T", "T", "Y"),
        arrayOf("A", "O", "O", "T", "T", "W"),
        arrayOf("A", "B", "B", "J", "O", "O"),
        arrayOf("E", "H", "R", "T", "V", "W"),
        arrayOf("C", "I", "M", "O", "T", "U"),
        arrayOf("D", "I", "S", "T", "T", "Y"),
        arrayOf("E", "I", "O", "S", "S", "T"),
        arrayOf("D", "E", "L", "R", "V", "Y"),
        arrayOf("A", "C", "H", "O", "P", "S"),
        arrayOf("H", "I", "M", "N", "QU", "U"),
        arrayOf("E", "E", "I", "N", "S", "U"),
        arrayOf("E", "E", "G", "H", "N", "W"),
        arrayOf("A", "F", "F", "K", "P", "S"),
        arrayOf("H", "L", "N", "N", "R", "Z"),
        arrayOf("D", "E", "I", "L", "R", "X"),
    )

    // Official Hasbro 5×5 Big Boggle English dice (25 cubes, 6 faces each)
    private val DICE_5X5 = listOf(
        arrayOf("A", "A", "A", "F", "R", "S"),
        arrayOf("A", "A", "E", "E", "E", "E"),
        arrayOf("A", "A", "F", "I", "R", "S"),
        arrayOf("A", "D", "E", "N", "N", "N"),
        arrayOf("A", "E", "E", "E", "E", "M"),
        arrayOf("A", "E", "E", "G", "M", "U"),
        arrayOf("A", "E", "G", "M", "N", "N"),
        arrayOf("A", "F", "I", "R", "S", "Y"),
        arrayOf("B", "J", "K", "QU", "X", "Z"),
        arrayOf("C", "C", "E", "N", "S", "T"),
        arrayOf("C", "E", "I", "I", "L", "T"),
        arrayOf("C", "E", "I", "L", "P", "T"),
        arrayOf("C", "E", "I", "P", "S", "T"),
        arrayOf("D", "D", "H", "N", "O", "T"),
        arrayOf("D", "H", "H", "L", "O", "R"),
        arrayOf("D", "H", "L", "N", "O", "R"),
        arrayOf("D", "H", "L", "N", "O", "R"),
        arrayOf("E", "I", "I", "I", "T", "T"),
        arrayOf("E", "M", "O", "T", "T", "T"),
        arrayOf("E", "N", "S", "S", "S", "U"),
        arrayOf("F", "I", "P", "R", "S", "Y"),
        arrayOf("G", "O", "R", "R", "V", "W"),
        arrayOf("I", "P", "R", "R", "R", "Y"),
        arrayOf("N", "O", "O", "T", "U", "W"),
        arrayOf("O", "O", "O", "T", "T", "U"),
    )

    // Balanced 6×6 Qu-only adaptation matching Netflix Boggle Party (36 cubes, no blockers/digraphs)
    private val DICE_6X6 = DICE_5X5 + listOf(
        arrayOf("A", "A", "E", "E", "O", "T"),
        arrayOf("A", "D", "E", "I", "N", "S"),
        arrayOf("A", "E", "I", "L", "N", "R"),
        arrayOf("B", "C", "E", "O", "R", "S"),
        arrayOf("D", "E", "G", "L", "O", "R"),
        arrayOf("E", "E", "F", "H", "I", "Y"),
        arrayOf("E", "I", "N", "S", "T", "U"),
        arrayOf("G", "H", "L", "N", "R", "U"),
        arrayOf("H", "I", "M", "N", "QU", "U"),
        arrayOf("K", "L", "O", "P", "S", "T"),
        arrayOf("M", "O", "P", "R", "S", "W"),
    )

    private const val SEED_ALPHABET = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    data class GeneratedBoard(
        val seed: String,
        val board: List<String>,
        val solvedWords: List<SolvedWord>,
    )

    fun roll(size: Int, seed: String): List<String> {
        val dice = when (size) {
            4 -> DICE_4X4
            5 -> DICE_5X5
            6 -> DICE_6X6
            else -> throw IllegalArgumentException("Unsupported board size: $size")
        }
        val rng = Random(seedToLong(seed, size))
        val indices = IntArray(dice.size) { it }
        // Fisher-Yates shuffle
        for (i in indices.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = indices[i]
            indices[i] = indices[j]
            indices[j] = tmp
        }
        return List(dice.size) { pos ->
            val die = dice[indices[pos]]
            die[rng.nextInt(die.size)]
        }
    }

    fun generate(
        size: Int,
        minLength: Int,
        solver: BoggleSolver,
        qualityFilter: Boolean = true,
        explicitSeed: String = "",
        randomSource: Random = Random.Default,
    ): GeneratedBoard {
        val cleanedSeed = explicitSeed.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleanedSeed.isNotEmpty()) {
            val board = roll(size, cleanedSeed)
            return GeneratedBoard(cleanedSeed, board, solver.solve(board, size, minLength))
        }

        val minWords = when (size) {
            4 -> when {
                minLength <= 3 -> 55
                minLength == 4 -> 24
                else -> 8
            }
            5 -> when {
                minLength <= 3 -> 110
                minLength == 4 -> 55
                else -> 22
            }
            else -> when {
                minLength <= 3 -> 180
                minLength == 4 -> 100
                else -> 45
            }
        }
        val targetLongest = if (minLength >= 5) 6 else 6

        val maxAttempts = if (qualityFilter) 16 else 1
        var best: GeneratedBoard? = null
        repeat(maxAttempts) {
            val seed = randomSeed(randomSource)
            val board = roll(size, seed)
            val words = solver.solve(board, size, minLength)
            val candidate = GeneratedBoard(seed, board, words)
            val bestSoFar = best
            if (bestSoFar == null || words.size > bestSoFar.solvedWords.size) {
                best = candidate
            }
            val hasLongWord = (words.firstOrNull()?.length ?: 0) >= targetLongest
            if (!qualityFilter || (words.size >= minWords && hasLongWord)) {
                return candidate
            }
        }
        return best ?: throw IllegalStateException("Failed to generate board")
    }

    fun randomSeed(random: Random = Random.Default): String = buildString(6) {
        repeat(6) {
            append(SEED_ALPHABET[random.nextInt(SEED_ALPHABET.length)])
        }
    }

    private fun seedToLong(seed: String, size: Int): Long {
        // Stable FNV-1a 64-bit hash so identical seeds produce identical boards on every device
        var hash = -0x340d631b7bdddcdbL
        val full = "$size:${seed.trim().uppercase()}"
        for (ch in full) {
            hash = hash xor ch.code.toLong()
            hash *= 0x100000001b3L
        }
        return hash
    }
}
