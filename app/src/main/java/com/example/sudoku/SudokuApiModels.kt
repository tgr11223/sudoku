package com.example.sudoku.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SudokuPuzzleResponse(
    @SerialName("board")
    val board: List<List<Int>>,
    @SerialName("solution")
    val solution: List<List<Int>>? = null,
    @SerialName("difficulty")
    val difficulty: String? = null,
    @SerialName("id")
    val id: String? = null
)

@Serializable
data class SudokuApiResponse(
    @SerialName("newboard")
    val newBoard: SudokuBoard,
    @SerialName("message")
    val message: String? = null,
    @SerialName("status")
    val status: String? = null
)

@Serializable
data class SudokuBoard(
    @SerialName("grids")
    val grids: List<SudokuGrid>
)

@Serializable
data class SudokuGrid(
    @SerialName("value")
    val value: List<List<Int>>,
    @SerialName("solution")
    val solution: List<List<Int>>? = null,
    @SerialName("difficulty")
    val difficulty: String? = null
)

// 为了兼容不同API格式的通用数据类 - 修改为使用 List
@Serializable
data class PuzzleData(
    val puzzle: List<List<Int>>,
    val solution: List<List<Int>>? = null,
    val difficulty: String = "unknown",
    val source: String = "local"
) {
    fun toGameSaveData(gameStartTime: Long, puzzleIndex: Int): com.example.sudoku.data.GameSaveData {
        val initialCells = puzzle.map { row ->
            row.map { cell -> cell != 0 }
        }

        return com.example.sudoku.data.GameSaveData(
            board = puzzle,
            initialCells = initialCells,
            gameStartTimeMillis = gameStartTime,
            currentPuzzleIndex = puzzleIndex
        )
    }

    // 如果其他地方需要 Array 格式，提供转换方法
    fun getPuzzleAsArray(): Array<IntArray> = puzzle.map { it.toIntArray() }.toTypedArray()

    fun getSolutionAsArray(): Array<IntArray>? = solution?.map { it.toIntArray() }?.toTypedArray()

    // 从 Array 创建 PuzzleData 的便利构造方法
    companion object {
        fun fromArrays(
            puzzleArray: Array<IntArray>,
            solutionArray: Array<IntArray>? = null,
            difficulty: String = "unknown",
            source: String = "local"
        ): PuzzleData = PuzzleData(
            puzzle = puzzleArray.map { it.toList() },
            solution = solutionArray?.map { it.toList() },
            difficulty = difficulty,
            source = source
        )
    }
}