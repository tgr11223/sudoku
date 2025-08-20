package com.example.sudoku.data

import kotlinx.serialization.Serializable

@Serializable
data class GameSaveData(
    val board: List<List<Int>>,
    val initialCells: List<List<Boolean>>,
    val gameStartTimeMillis: Long,
    val currentPuzzleIndex: Int,
    val isCompleted: Boolean = false,
    val completionTimeMillis: Long? = null
) {
    // 便利方法：获取 Array 格式（如果其他代码需要）
    fun getBoardAsArray(): Array<IntArray> = board.map { it.toIntArray() }.toTypedArray()

    fun getInitialCellsAsArray(): Array<BooleanArray> = initialCells.map { it.toBooleanArray() }.toTypedArray()

    // 便利方法：检查某个位置是否是初始给定的数字
    fun isInitialCell(row: Int, col: Int): Boolean {
        return if (row in 0..8 && col in 0..8) {
            initialCells[row][col]
        } else false
    }

    // 便利方法：获取某个位置的值
    fun getCellValue(row: Int, col: Int): Int {
        return if (row in 0..8 && col in 0..8) {
            board[row][col]
        } else 0
    }

    // 便利方法：创建修改后的游戏数据
    fun withUpdatedBoard(newBoard: List<List<Int>>): GameSaveData {
        return copy(board = newBoard)
    }

    fun withCompletionData(completionTime: Long): GameSaveData {
        return copy(
            isCompleted = true,
            completionTimeMillis = completionTime
        )
    }

    companion object {
        // 从 Array 创建 GameSaveData 的便利构造方法
        fun fromArrays(
            boardArray: Array<IntArray>,
            initialCellsArray: Array<BooleanArray>,
            gameStartTimeMillis: Long,
            currentPuzzleIndex: Int,
            isCompleted: Boolean = false,
            completionTimeMillis: Long? = null
        ): GameSaveData = GameSaveData(
            board = boardArray.map { it.toList() },
            initialCells = initialCellsArray.map { it.toList() },
            gameStartTimeMillis = gameStartTimeMillis,
            currentPuzzleIndex = currentPuzzleIndex,
            isCompleted = isCompleted,
            completionTimeMillis = completionTimeMillis
        )

        // 创建空白游戏数据
        fun createEmpty(puzzleIndex: Int): GameSaveData {
            val emptyBoard = List(9) { List(9) { 0 } }
            val emptyInitialCells = List(9) { List(9) { false } }
            return GameSaveData(
                board = emptyBoard,
                initialCells = emptyInitialCells,
                gameStartTimeMillis = System.currentTimeMillis(),
                currentPuzzleIndex = puzzleIndex
            )
        }
    }
}

@Serializable
data class GameStatistics(
    val totalGamesPlayed: Int = 0,
    val totalGamesCompleted: Int = 0,
    val bestTimeMillis: Long? = null,
    val averageTimeMillis: Long? = null,
    val totalPlayTimeMillis: Long = 0L
) {
    // 计算完成率
    val completionRate: Double
        get() = if (totalGamesPlayed > 0) {
            totalGamesCompleted.toDouble() / totalGamesPlayed.toDouble()
        } else 0.0

    // 格式化最佳时间
    fun getBestTimeFormatted(): String? {
        return bestTimeMillis?.let { formatTime(it) }
    }

    // 格式化平均时间
    fun getAverageTimeFormatted(): String? {
        return averageTimeMillis?.let { formatTime(it) }
    }

    // 格式化总游戏时间
    fun getTotalPlayTimeFormatted(): String {
        return formatTime(totalPlayTimeMillis)
    }

    // 更新统计数据
    fun updateWithNewGame(gameTimeMillis: Long): GameStatistics {
        val newTotalGamesPlayed = totalGamesPlayed + 1
        val newTotalGamesCompleted = totalGamesCompleted + 1
        val newTotalPlayTime = totalPlayTimeMillis + gameTimeMillis

        val newBestTime = if (bestTimeMillis == null || gameTimeMillis < bestTimeMillis) {
            gameTimeMillis
        } else {
            bestTimeMillis
        }

        val newAverageTime = newTotalPlayTime / newTotalGamesCompleted

        return copy(
            totalGamesPlayed = newTotalGamesPlayed,
            totalGamesCompleted = newTotalGamesCompleted,
            bestTimeMillis = newBestTime,
            averageTimeMillis = newAverageTime,
            totalPlayTimeMillis = newTotalPlayTime
        )
    }

    // 只增加游戏次数（未完成的游戏）
    fun incrementGamesPlayed(): GameStatistics {
        return copy(totalGamesPlayed = totalGamesPlayed + 1)
    }

    private fun formatTime(millis: Long): String {
        val seconds = millis / 1000
        val minutes = seconds / 60
        val hours = minutes / 60

        return when {
            hours > 0 -> "%d:%02d:%02d".format(hours, minutes % 60, seconds % 60)
            minutes > 0 -> "%d:%02d".format(minutes, seconds % 60)
            else -> "%d秒".format(seconds)
        }
    }
}