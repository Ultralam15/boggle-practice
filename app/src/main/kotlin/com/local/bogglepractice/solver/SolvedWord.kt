package com.local.bogglepractice.solver

data class CellCoord(val row: Int, val col: Int)

data class SolvedWord(
    val word: String,
    val score: Int,
    val path: List<CellCoord>,
) {
    val length: Int get() = word.length
}

fun boggleScore(length: Int): Int = when {
    length < 3 -> 0
    length <= 4 -> 1
    length == 5 -> 2
    length == 6 -> 3
    length == 7 -> 5
    else -> 11
}
