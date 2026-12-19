package com.local.bogglepractice.data

import android.content.Context
import com.local.bogglepractice.game.CompletedRound
import com.local.bogglepractice.game.ScoringMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PersonalBest(
    val gridSize: Int,
    val durationKey: String,
    val bestScore: Int,
    val bestPercent: Int,
    val bestWords: Int,
)

data class LongestWordRecord(
    val word: String,
    val gridSize: Int,
    val timestampMs: Long,
)

data class WpmStats(
    val overallWpm: Double?,
    val wpmBySize: Map<Int, Double?>,
    val totalMinutes: Double,
)

/**
 * Zero-dependency local JSON history store:
 * - Up to 100 recent completed rounds (for Review replay & Personal Bests)
 * - Persistent all-time top 20 longest words EVER found (never lost even past 100 rounds)
 * - Weighted overall and per-board-size WPM statistics
 */
class HistoryStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "practice_history.json")
    private val longestFile = File(context.applicationContext.filesDir, "longest_words.json")

    fun loadHistory(): List<CompletedRound> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            List(arr.length()) { i -> parseRound(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    fun loadLongestWordsEver(fallbackHistory: List<CompletedRound> = emptyList()): List<LongestWordRecord> {
        val stored = if (longestFile.exists()) {
            runCatching {
                val arr = JSONArray(longestFile.readText())
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    LongestWordRecord(
                        word = o.getString("word"),
                        gridSize = o.getInt("gridSize"),
                        timestampMs = o.getLong("timestampMs"),
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        // Merge with existing history so rounds played before this update are immediately included!
        val merged = HashMap<String, LongestWordRecord>()
        for (rec in stored) {
            merged[rec.word] = rec
        }
        for (r in fallbackHistory) {
            for (w in r.foundWords) {
                if (w !in merged) {
                    merged[w] = LongestWordRecord(w, r.gridSize, r.timestampMs)
                }
            }
        }
        return merged.values
            .sortedWith(compareByDescending<LongestWordRecord> { it.word.length }.thenByDescending { it.timestampMs })
            .take(MAX_LONGEST)
    }

    /** Returns true if this round set a new personal best score for its (gridSize, durationKey). */
    fun saveRound(round: CompletedRound): Boolean {
        val existing = loadHistory()
        val prevBest = existing
            .filter { it.gridSize == round.gridSize && it.durationKey == round.durationKey && it.hintedWords.isEmpty() }
            .maxOfOrNull { it.score } ?: -1
        val isNewPb = round.hintedWords.isEmpty() && round.score > 0 && round.score > prevBest

        val updated = (listOf(round) + existing).take(MAX_HISTORY)
        val arr = JSONArray()
        for (r in updated) arr.put(toJson(r))
        runCatching { file.writeText(arr.toString()) }

        // Update persistent all-time longest words record
        val mergedLongest = loadLongestWordsEver(updated)
        val lArr = JSONArray()
        for (rec in mergedLongest) {
            lArr.put(
                JSONObject().apply {
                    put("word", rec.word)
                    put("gridSize", rec.gridSize)
                    put("timestampMs", rec.timestampMs)
                }
            )
        }
        runCatching { longestFile.writeText(lArr.toString()) }
        return isNewPb
    }

    fun clearAll() {
        runCatching { if (file.exists()) file.delete() }
        runCatching { if (longestFile.exists()) longestFile.delete() }
    }

    fun computeWpmStats(history: List<CompletedRound>): WpmStats {
        fun calc(rounds: List<CompletedRound>): Double? {
            if (rounds.isEmpty()) return null
            val words = rounds.sumOf { it.foundWords.size }
            val totalSec = rounds.sumOf { it.elapsedSeconds.coerceAtLeast(1) }
            if (totalSec < 5) return null
            return words / (totalSec / 60.0)
        }

        val totalSecAll = history.sumOf { it.elapsedSeconds.coerceAtLeast(1) }
        return WpmStats(
            overallWpm = calc(history),
            wpmBySize = mapOf(
                4 to calc(history.filter { it.gridSize == 4 }),
                5 to calc(history.filter { it.gridSize == 5 }),
                6 to calc(history.filter { it.gridSize == 6 }),
            ),
            totalMinutes = totalSecAll / 60.0,
        )
    }

    fun personalBests(history: List<CompletedRound>): List<PersonalBest> {
        return history
            .groupBy { it.gridSize to it.durationKey }
            .map { (key, list) ->
                val clean = list.filter { it.hintedWords.isEmpty() }.ifEmpty { list }
                PersonalBest(
                    gridSize = key.first,
                    durationKey = key.second,
                    bestScore = clean.maxOf { it.score },
                    bestPercent = clean.maxOf { it.scorePercent },
                    bestWords = clean.maxOf { it.foundWords.size },
                )
            }
            .sortedWith(compareBy<PersonalBest> { it.gridSize }.thenBy { it.durationKey })
    }

    private fun toJson(r: CompletedRound): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("timestampMs", r.timestampMs)
        put("seed", r.seed)
        put("gridSize", r.gridSize)
        put("durationSeconds", r.durationSeconds)
        put("untimed", r.untimed)
        put("minLength", r.minLength)
        put("scoringMode", r.scoringMode.name)
        put("board", JSONArray(r.board))
        put("foundWords", JSONArray(r.foundWords))
        put("hintedWords", JSONArray(r.hintedWords))
        put("score", r.score)
        put("maxScore", r.maxScore)
        put("totalPossibleWords", r.totalPossibleWords)
        put("longestFound", r.longestFound)
        put("longestPossible", r.longestPossible)
        put("elapsedSeconds", r.elapsedSeconds)
    }

    private fun parseRound(o: JSONObject): CompletedRound {
        val dur = o.getInt("durationSeconds")
        return CompletedRound(
            id = o.getString("id"),
            timestampMs = o.getLong("timestampMs"),
            seed = o.getString("seed"),
            gridSize = o.getInt("gridSize"),
            durationSeconds = dur,
            untimed = o.optBoolean("untimed", false),
            minLength = o.optInt("minLength", 4),
            scoringMode = runCatching {
                ScoringMode.valueOf(o.optString("scoringMode", ScoringMode.CLASSIC.name))
            }.getOrDefault(ScoringMode.CLASSIC),
            board = o.getJSONArray("board").toStringList(),
            foundWords = o.getJSONArray("foundWords").toStringList(),
            hintedWords = o.optJSONArray("hintedWords")?.toStringList() ?: emptyList(),
            score = o.getInt("score"),
            maxScore = o.getInt("maxScore"),
            totalPossibleWords = o.getInt("totalPossibleWords"),
            longestFound = o.optString("longestFound", ""),
            longestPossible = o.optString("longestPossible", ""),
            elapsedSeconds = o.optInt("elapsedSeconds", dur).coerceAtLeast(1),
        )
    }

    private fun JSONArray.toStringList(): List<String> = List(length()) { i -> getString(i) }

    companion object {
        private const val MAX_HISTORY = 100
        private const val MAX_LONGEST = 20
    }
}
