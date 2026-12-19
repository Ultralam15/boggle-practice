package com.local.bogglepractice.solver

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Compact CSR (Compressed Sparse Row) Trie storing lowercase ASCII words (aâ€“z).
 * Uses ~4â€“6 MB of heap for the full 172k-word ENABLE1 dictionary with near-zero GC overhead.
 */
class TrieDictionary private constructor(
    private val childStart: IntArray,
    private val childCount: ByteArray,
    private val edgeChar: ByteArray,
    private val edgeTarget: IntArray,
    private val terminal: BooleanArray,
    val wordCount: Int,
) {
    val nodeCount: Int get() = childStart.size

    fun step(node: Int, charIndex: Int): Int {
        val count = childCount[node].toInt() and 0xFF
        val start = childStart[node]
        val end = start + count
        val target = charIndex.toByte()
        if (count <= 8) {
            for (i in start until end) {
                val c = edgeChar[i]
                if (c == target) return edgeTarget[i]
                if (c > target) return -1
            }
            return -1
        }
        // Binary search for nodes with higher branching factor (e.g., root, common prefixes)
        var lo = start
        var hi = end - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = edgeChar[mid]
            when {
                c < target -> lo = mid + 1
                c > target -> hi = mid - 1
                else -> return edgeTarget[mid]
            }
        }
        return -1
    }

    fun isWord(node: Int): Boolean = terminal[node]

    companion object {
        fun fromStream(inputStream: InputStream, minStoredLength: Int = 3): TrieDictionary {
            val words = ArrayList<String>(180_000)
            BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                reader.lineSequence().forEach { raw ->
                    val cleaned = raw.trim().lowercase()
                    if (cleaned.length >= minStoredLength && isLowerAscii(cleaned)) {
                        words.add(cleaned)
                    }
                }
            }
            return fromWords(words, minStoredLength)
        }

        fun fromWords(rawWords: Iterable<String>, minStoredLength: Int = 3): TrieDictionary {
            val sorted = rawWords.asSequence()
                .map { it.trim().lowercase() }
                .filter { it.length >= minStoredLength && isLowerAscii(it) }
                .toMutableList()
                .also { it.sort() }

            // Dynamic primitive buffers for finalized CSR nodes & edges
            var nodeCap = maxOf(64, sorted.size * 2)
            var edgeCap = nodeCap
            var nodeStarts = IntArray(nodeCap)
            var nodeCounts = ByteArray(nodeCap)
            var nodeTerminal = BooleanArray(nodeCap)
            var edgesChar = ByteArray(edgeCap)
            var edgesTarget = IntArray(edgeCap)
            var nextNodeId = 1 // 0 = root
            var edgeCursor = 0

            fun ensureNodeCap(id: Int) {
                if (id >= nodeCap) {
                    val newCap = maxOf(nodeCap * 2, id + 1)
                    nodeStarts = nodeStarts.copyOf(newCap)
                    nodeCounts = nodeCounts.copyOf(newCap)
                    nodeTerminal = nodeTerminal.copyOf(newCap)
                    nodeCap = newCap
                }
            }

            fun ensureEdgeCap(needed: Int) {
                if (needed > edgeCap) {
                    val newCap = maxOf(edgeCap * 2, needed)
                    edgesChar = edgesChar.copyOf(newCap)
                    edgesTarget = edgesTarget.copyOf(newCap)
                    edgeCap = newCap
                }
            }

            class OpenFrame(val id: Int, val charCode: Byte) {
                var childCount = 0
                val childChars = ByteArray(26)
                val childTargets = IntArray(26)
            }

            val stack = ArrayList<OpenFrame>(32)
            stack.add(OpenFrame(0, -1))

            fun popAndFinalize() {
                val frame = stack.removeAt(stack.size - 1)
                ensureNodeCap(frame.id)
                val count = frame.childCount
                ensureEdgeCap(edgeCursor + count)
                nodeStarts[frame.id] = edgeCursor
                nodeCounts[frame.id] = count.toByte()
                for (i in 0 until count) {
                    edgesChar[edgeCursor] = frame.childChars[i]
                    edgesTarget[edgeCursor] = frame.childTargets[i]
                    edgeCursor++
                }
                if (stack.isNotEmpty()) {
                    val parent = stack[stack.size - 1]
                    val idx = parent.childCount++
                    parent.childChars[idx] = frame.charCode
                    parent.childTargets[idx] = frame.id
                }
            }

            var prev = ""
            var uniqueCount = 0
            for (w in sorted) {
                if (w == prev) continue
                val limit = minOf(prev.length, w.length)
                var lcp = 0
                while (lcp < limit && prev[lcp] == w[lcp]) lcp++

                while (stack.size - 1 > lcp) {
                    popAndFinalize()
                }
                for (i in lcp until w.length) {
                    val id = nextNodeId++
                    ensureNodeCap(id)
                    stack.add(OpenFrame(id, (w[i] - 'a').toByte()))
                }
                nodeTerminal[stack[stack.size - 1].id] = true
                prev = w
                uniqueCount++
            }

            while (stack.isNotEmpty()) {
                popAndFinalize()
            }

            return TrieDictionary(
                childStart = nodeStarts.copyOf(nextNodeId),
                childCount = nodeCounts.copyOf(nextNodeId),
                edgeChar = edgesChar.copyOf(edgeCursor),
                edgeTarget = edgesTarget.copyOf(edgeCursor),
                terminal = nodeTerminal.copyOf(nextNodeId),
                wordCount = uniqueCount,
            )
        }

        private fun isLowerAscii(s: String): Boolean {
            for (i in s.indices) {
                val c = s[i]
                if (c < 'a' || c > 'z') return false
            }
            return true
        }
    }
}
