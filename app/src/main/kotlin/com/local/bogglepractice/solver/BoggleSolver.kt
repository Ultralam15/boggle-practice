package com.local.bogglepractice.solver

/**
 * Trie-pruned DFS backtracking solver for 4Ã—4, 5Ã—5, and 6Ã—6 (or any NÃ—N) Boggle boards.
 * Supports multi-character tiles such as "QU" natively (stepping through each letter in order).
 */
class BoggleSolver(private val dictionary: TrieDictionary) {

    private var runId = 0
    private val foundInRun = IntArray(dictionary.nodeCount)

    @Synchronized
    fun solve(
        board: List<String>,
        size: Int,
        minLength: Int = 4,
        sortByScore: Boolean = false,
    ): List<SolvedWord> {
        require(size in 2..8) { "Unsupported board size: $size" }
        require(board.size == size * size) { "Expected ${size * size} tiles, got ${board.size}" }

        // Handle integer wraparound safely
        runId++
        if (runId == 0) {
            foundInRun.fill(0)
            runId = 1
        }
        val currentRun = runId
        val totalCells = size * size

        // Pre-encode each tile into lowercase ASCII indices (e.g., "QU" -> [16, 20])
        val tileLetters = Array(totalCells) { idx ->
            val raw = board[idx].trim().lowercase()
            if (raw.isEmpty() || raw.any { it < 'a' || it > 'z' }) {
                IntArray(0)
            } else {
                IntArray(raw.length) { raw[it] - 'a' }
            }
        }
        val tileText = Array(totalCells) { idx -> board[idx].trim().uppercase() }

        val visited = BooleanArray(totalCells)
        val pathRows = IntArray(totalCells)
        val pathCols = IntArray(totalCells)
        val wordBuf = StringBuilder(totalCells * 2)
        val results = ArrayList<SolvedWord>(256)

        fun dfs(cellIdx: Int, row: Int, col: Int, parentNode: Int, depth: Int) {
            val letters = tileLetters[cellIdx]
            if (letters.isEmpty()) return

            var node = parentNode
            for (i in letters.indices) {
                node = dictionary.step(node, letters[i])
                if (node == -1) return
            }

            visited[cellIdx] = true
            pathRows[depth] = row
            pathCols[depth] = col
            val prevLen = wordBuf.length
            wordBuf.append(tileText[cellIdx])

            if (wordBuf.length >= minLength && dictionary.isWord(node) && foundInRun[node] != currentRun) {
                foundInRun[node] = currentRun
                val path = ArrayList<CellCoord>(depth + 1)
                for (p in 0..depth) {
                    path.add(CellCoord(pathRows[p], pathCols[p]))
                }
                val word = wordBuf.toString()
                results.add(SolvedWord(word, boggleScore(word.length), path))
            }

            val rMin = maxOf(0, row - 1)
            val rMax = minOf(size - 1, row + 1)
            val cMin = maxOf(0, col - 1)
            val cMax = minOf(size - 1, col + 1)
            for (nr in rMin..rMax) {
                val rowBase = nr * size
                for (nc in cMin..cMax) {
                    val nIdx = rowBase + nc
                    if (!visited[nIdx]) {
                        dfs(nIdx, nr, nc, node, depth + 1)
                    }
                }
            }

            wordBuf.setLength(prevLen)
            visited[cellIdx] = false
        }

        for (r in 0 until size) {
            val base = r * size
            for (c in 0 until size) {
                dfs(base + c, r, c, 0, 0)
            }
        }

        results.sortWith(
            if (sortByScore) {
                compareByDescending<SolvedWord> { it.score }
                    .thenByDescending { it.length }
                    .thenBy { it.word }
            } else {
                compareByDescending<SolvedWord> { it.length }
                    .thenByDescending { it.score }
                    .thenBy { it.word }
            }
        )
        return results
    }
}
