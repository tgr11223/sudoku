package com.example.sudoku.game // (请替换为你的包名)

class SudokuGame {

    // 数独棋盘，0 代表空格
    var board: Array<IntArray> = Array(9) { IntArray(9) }
    private var solution: Array<IntArray> = Array(9) { IntArray(9) } // 完整答案，用于校验

    // 记录哪些格子是初始给定的，不可修改
    var initialCells: Array<BooleanArray> = Array(9) { BooleanArray(9) { false } }

    init {
        // 示例：初始化一个简单的谜题和答案
        // 在实际应用中，你需要一个谜题生成算法
        val samplePuzzle = arrayOf(
            intArrayOf(5, 3, 0, 0, 7, 0, 0, 0, 0),
            intArrayOf(6, 0, 0, 1, 9, 5, 0, 0, 0),
            intArrayOf(0, 9, 8, 0, 0, 0, 0, 6, 0),
            intArrayOf(8, 0, 0, 0, 6, 0, 0, 0, 3),
            intArrayOf(4, 0, 0, 8, 0, 3, 0, 0, 1),
            intArrayOf(7, 0, 0, 0, 2, 0, 0, 0, 6),
            intArrayOf(0, 6, 0, 0, 0, 0, 2, 8, 0),
            intArrayOf(0, 0, 0, 4, 1, 9, 0, 0, 5),
            intArrayOf(0, 0, 0, 0, 8, 0, 0, 7, 9)
        )

        val sampleSolution = arrayOf(
            intArrayOf(5, 3, 4, 6, 7, 8, 9, 1, 2),
            intArrayOf(6, 7, 2, 1, 9, 5, 3, 4, 8),
            intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
            intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
            intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
            intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
            intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
            intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
            intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 9)
        )

        for (i in 0..8) {
            for (j in 0..8) {
                board[i][j] = samplePuzzle[i][j]
                solution[i][j] = sampleSolution[i][j]
                if (board[i][j] != 0) {
                    initialCells[i][j] = true
                }
            }
        }
    }

    /**
     * 尝试在指定位置填入数字
     * @return 如果填入成功且数字合法，则返回 true，否则 false
     */
    fun placeNumber(row: Int, col: Int, number: Int): Boolean {
        if (row !in 0..8 || col !in 0..8 || number !in 1..9) return false
        if (initialCells[row][col]) return false // 初始数字不可修改

        // 简单校验 (更完整的校验应该在 ViewModel 中进行，并给出反馈)
        // 这里只是为了演示，实际应用中校验逻辑会更复杂
        board[row][col] = number
        return true // 假设总是合法的，实际需要校验
    }

    /**
     * 检查当前棋盘是否完成且正确
     */
    fun isSolved(): Boolean {
        for (i in 0..8) {
            for (j in 0..8) {
                if (board[i][j] == 0 || board[i][j] != solution[i][j]) {
                    return false
                }
            }
        }
        return true
    }

    /**
     * 检查数字是否可以安全地放置在 (row, col)
     */
    fun isValidPlacement(row: Int, col: Int, number: Int): Boolean {
        if (number == 0) return true // 清除数字总是合法的

        // 检查行
        for (c in 0..8) {
            if (board[row][c] == number) return false
        }
        // 检查列
        for (r in 0..8) {
            if (board[r][col] == number) return false
        }
        // 检查 3x3 小宫格
        val startRow = row - row % 3
        val startCol = col - col % 3
        for (i in 0..2) {
            for (j in 0..2) {
                if (board[startRow + i][startCol + j] == number) return false
            }
        }
        return true
    }

    fun clearCell(row: Int, col: Int) {
        if (!initialCells[row][col]) {
            board[row][col] = 0
        }
    }

    fun getNumberAt(row: Int, col: Int): Int {
        return board[row][col]
    }
}
