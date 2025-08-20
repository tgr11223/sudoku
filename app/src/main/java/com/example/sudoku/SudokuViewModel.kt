// app/src/main/java/com/example/sudoku/viewmodel/SudokuViewModel.kt
package com.example.sudoku.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.sudoku.data.GameSaveData
import com.example.sudoku.data.GameStatistics
import com.example.sudoku.data.GameStorageManager
import com.example.sudoku.network.PuzzleData
import com.example.sudoku.network.SudokuNetworkService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val storageManager = GameStorageManager(application)
    private val networkService = SudokuNetworkService(application)

    private val _boardState = MutableLiveData<Array<IntArray>?>(null)
    val boardState: LiveData<Array<IntArray>?> = _boardState

    private val _initialCellsState = MutableLiveData<Array<BooleanArray>?>(null)
    val initialCellsState: LiveData<Array<BooleanArray>?> = _initialCellsState

    private val _selectedCell = MutableLiveData<Pair<Int, Int>?>(null)
    val selectedCell: LiveData<Pair<Int, Int>?> = _selectedCell

    private val _isSolved = MutableLiveData(false)
    val isSolved: LiveData<Boolean> = _isSolved

    private val _conflicts = MutableLiveData<Set<Pair<Int, Int>>>(emptySet())
    val conflicts: LiveData<Set<Pair<Int, Int>>> = _conflicts

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _timeTaken = MutableLiveData<String?>(null)
    val timeTaken: LiveData<String?> = _timeTaken

    private val _gameStatistics = MutableLiveData<GameStatistics>()
    val gameStatistics: LiveData<GameStatistics> = _gameStatistics

    private val _networkStatus = MutableLiveData<String>()
    val networkStatus: LiveData<String> = _networkStatus

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    // 游戏状态
    private var gameStartTimeMillis: Long = 0L
    private var currentPuzzleIndex = 0
    private var cachedPuzzles: List<PuzzleData> = emptyList()
    private var isGameActive = false

    // 本地内置数独题库（以 Array<IntArray> 保存，便于内部处理）
    private val localPuzzlesRepository: List<Array<IntArray>> = listOf(
        arrayOf(
            intArrayOf(5, 3, 0, 6, 7, 8, 9, 1, 2),
            intArrayOf(6, 0, 2, 1, 9, 5, 3, 4, 8),
            intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
            intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
            intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
            intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
            intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
            intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
            intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 0)
        )
    )

    init {
        loadGameStatistics()
        loadCachedPuzzles()
        tryRestoreGame()
    }

    private fun tryRestoreGame() {
        viewModelScope.launch {
            _isLoading.value = true
            val savedGame = storageManager.loadCurrentGame()
            if (savedGame != null && !savedGame.isCompleted) {
                restoreGame(savedGame)
            } else {
                startNewGame()
            }
            _isLoading.value = false
        }
    }

    private suspend fun restoreGame(savedGame: GameSaveData) = withContext(Dispatchers.Main) {
        // GameSaveData 提供从保存记录还原数组的方法（假设项目中已有）
        _boardState.value = savedGame.getBoardAsArray()
        _initialCellsState.value = savedGame.getInitialCellsAsArray()
        gameStartTimeMillis = savedGame.gameStartTimeMillis
        currentPuzzleIndex = savedGame.currentPuzzleIndex
        isGameActive = true
        checkForConflicts()
        checkIfSolved()
        _networkStatus.value = "游戏已从保存状态恢复"
    }

    fun selectCell(row: Int, col: Int) {
        _selectedCell.value = if (_selectedCell.value == Pair(row, col)) null else Pair(row, col)
    }

    fun placeNumber(number: Int) {
        _selectedCell.value?.let { cell ->
            _boardState.value?.let { currentBoard ->
                if (_initialCellsState.value?.get(cell.first)?.get(cell.second) == true) {
                    _errorMessage.value = "不能修改初始数字"
                    return
                }
                val newBoard: Array<IntArray> = currentBoard.map { row: IntArray ->
                    row.copyOf()
                }.toTypedArray()
                newBoard[cell.first][cell.second] = number
                _boardState.value = newBoard
                autoSaveGame()
                checkForConflicts()
                checkIfSolved()
            }
        }
    }

    fun startNewGame(
        difficulty: String = storageManager.getDifficultyPreference(),
        preferNetwork: Boolean = true
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _timeTaken.value = null
            _isSolved.value = false
            _conflicts.value = emptySet()
            _selectedCell.value = null
            isGameActive = true

            try {
                val puzzleData = if (preferNetwork && networkService.isNetworkAvailable()) {
                    _networkStatus.value = "正在从网络获取新谜题..."
                    fetchNetworkPuzzle(difficulty)
                } else {
                    _networkStatus.value = if (!networkService.isNetworkAvailable() && preferNetwork) {
                        "网络不可用，使用本地谜题..."
                    } else {
                        "使用本地谜题..."
                    }
                    getLocalPuzzle()
                }

                initializeGame(puzzleData)

                _networkStatus.value = when (puzzleData.source) {
                    "network" -> "已获取网络谜题 ($difficulty)"
                    "cache" -> "使用缓存谜题 ($difficulty)"
                    "local" -> "使用本地谜题 ($difficulty)"
                    "fallback" -> "使用后备谜题 ($difficulty)"
                    else -> "谜题加载完成"
                }

            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = "加载游戏失败: ${e.message}"
                _networkStatus.value = "加载失败，使用默认后备谜题"
                initializeGame(getDefaultFallbackPuzzle())
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun fetchNetworkPuzzle(difficulty: String): PuzzleData = withContext(Dispatchers.IO) {
        try {
            val networkPuzzle = networkService.fetchPuzzle(difficulty)
            if (networkPuzzle != null) {
                val updatedCache = cachedPuzzles.toMutableList()
                updatedCache.add(networkPuzzle)
                while (updatedCache.size > 20) updatedCache.removeAt(0)
                cachedPuzzles = updatedCache
                storageManager.savePuzzlesCache(cachedPuzzles)
                return@withContext networkPuzzle.copy(source = "network")
            } else {
                _networkStatus.postValue("网络获取失败，尝试本地...")
                return@withContext getLocalPuzzle()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _networkStatus.postValue("网络错误，尝试本地...")
            return@withContext getLocalPuzzle()
        }
    }

    private suspend fun getLocalPuzzle(): PuzzleData = withContext(Dispatchers.Default) {
        if (cachedPuzzles.isNotEmpty()) {
            currentPuzzleIndex = (currentPuzzleIndex + 1) % cachedPuzzles.size
            return@withContext cachedPuzzles[currentPuzzleIndex].copy(source = "cache")
        }
        if (localPuzzlesRepository.isNotEmpty()) {
            currentPuzzleIndex = (currentPuzzleIndex + 1) % localPuzzlesRepository.size
            val localBoard: Array<IntArray> = localPuzzlesRepository[currentPuzzleIndex]
            // 注意：项目中 PuzzleData.puzzle 很可能是 List<List<Int>>，所以这里将数组转换为 List<List<Int>> 以匹配构造期望
            return@withContext PuzzleData(
                puzzle = arrayToList(localBoard),
                solution = null,
                difficulty = "easy",
                source = "local"
            )
        }
        return@withContext getDefaultFallbackPuzzle()
    }

    /**
     * Initialize game robustly: PuzzleData.puzzle 在不同项目里类型可能不同（Array<IntArray> 或 List<List<Int>>），
     * 所以统一用 anyPuzzleToArray 做强制转换，得到 Array<IntArray> 供内部使用。
     */
    private suspend fun initializeGame(puzzleData: PuzzleData) = withContext(Dispatchers.Default) {
        val baseArray: Array<IntArray> = anyPuzzleToArray(puzzleData.puzzle)
        // 克隆每一行，保证内部使用独立副本
        val newBoard: Array<IntArray> = baseArray.map { row -> row.copyOf() }.toTypedArray()

        val newInitialCells = Array(9) { row ->
            BooleanArray(9) { col ->
                newBoard[row][col] != 0
            }
        }

        withContext(Dispatchers.Main) {
            _boardState.value = newBoard
            _initialCellsState.value = newInitialCells
            _selectedCell.value = null
            _isSolved.value = false
            _conflicts.value = emptySet()
            gameStartTimeMillis = System.currentTimeMillis()
            isGameActive = true
        }
        saveCurrentGame()
    }

    private fun autoSaveGame() {
        if (!storageManager.isAutoSaveEnabled() || !isGameActive || _isSolved.value == true) return
        viewModelScope.launch { saveCurrentGame() }
    }

    private suspend fun saveCurrentGame() {
        val boardArray = _boardState.value ?: return
        val initialCellsArray = _initialCellsState.value ?: return

        val gameData = GameSaveData.fromArrays(
            boardArray = boardArray,
            initialCellsArray = initialCellsArray,
            gameStartTimeMillis = gameStartTimeMillis,
            currentPuzzleIndex = currentPuzzleIndex,
            isCompleted = _isSolved.value == true
        )
        storageManager.saveCurrentGame(gameData)
    }

    private fun loadGameStatistics() {
        viewModelScope.launch { _gameStatistics.value = storageManager.loadGameStatistics() }
    }

    private fun loadCachedPuzzles() {
        viewModelScope.launch(Dispatchers.IO) {
            cachedPuzzles = storageManager.loadPuzzlesCache()
        }
    }

    fun preloadPuzzles(count: Int = 5, difficulty: String = storageManager.getDifficultyPreference()) {
        viewModelScope.launch {
            if (!networkService.isNetworkAvailable()) {
                _networkStatus.value = "网络不可用，无法预加载"
                return@launch
            }
            // 可在此处实现预加载逻辑（略）
        }
    }

    private fun getDefaultFallbackPuzzle(): PuzzleData {
        val defaultPuzzleBoard: Array<IntArray> = localPuzzlesRepository.firstOrNull() ?: arrayOf(
            intArrayOf(0,0,0,2,6,0,7,0,1),
            intArrayOf(6,8,0,0,7,0,0,9,0),
            intArrayOf(1,9,0,0,0,4,5,0,0),
            intArrayOf(8,2,0,1,0,0,0,4,0),
            intArrayOf(0,0,4,6,0,2,9,0,0),
            intArrayOf(0,5,0,0,0,3,0,2,8),
            intArrayOf(0,0,9,3,0,0,0,7,4),
            intArrayOf(0,4,0,0,5,0,0,3,6),
            intArrayOf(7,0,3,0,1,8,0,0,0)
        )
        return PuzzleData(
            puzzle = arrayToList(defaultPuzzleBoard), // 转换为 List<List<Int>>
            solution = null,
            difficulty = "easy",
            source = "fallback"
        )
    }

    private fun checkForConflicts() {
        val board = _boardState.value ?: return
        val newConflicts = mutableSetOf<Pair<Int, Int>>()

        // 行冲突
        for (r in 0 until 9) {
            val rowCounts = IntArray(10)
            for (c in 0 until 9) {
                val num = board[r][c]
                if (num != 0) {
                    if (rowCounts[num] > 0) {
                        newConflicts.add(Pair(r, c))
                        for (prev_c in 0 until c) {
                            if (board[r][prev_c] == num) newConflicts.add(Pair(r, prev_c))
                        }
                    }
                    rowCounts[num]++
                }
            }
        }

        // 列冲突
        for (c in 0 until 9) {
            val colCounts = IntArray(10)
            for (r in 0 until 9) {
                val num = board[r][c]
                if (num != 0) {
                    if (colCounts[num] > 0) {
                        newConflicts.add(Pair(r, c))
                        for (prev_r in 0 until r) {
                            if (board[prev_r][c] == num) newConflicts.add(Pair(prev_r, c))
                        }
                    }
                    colCounts[num]++
                }
            }
        }

        // 3x3 宫格冲突
        for (boxRow in 0 until 3) {
            for (boxCol in 0 until 3) {
                val boxCounts = IntArray(10)
                for (r_offset in 0 until 3) {
                    for (c_offset in 0 until 3) {
                        val r = boxRow * 3 + r_offset
                        val c = boxCol * 3 + c_offset
                        val num = board[r][c]
                        if (num != 0) {
                            if (boxCounts[num] > 0) {
                                newConflicts.add(Pair(r, c))
                                for (prev_r_offset in 0..r_offset) {
                                    val end_c = if (prev_r_offset == r_offset) c_offset else 3
                                    for (prev_c_offset in 0 until end_c) {
                                        if (board[boxRow * 3 + prev_r_offset][boxCol * 3 + prev_c_offset] == num) {
                                            newConflicts.add(Pair(boxRow * 3 + prev_r_offset, boxCol * 3 + prev_c_offset))
                                        }
                                    }
                                }
                            }
                            boxCounts[num]++
                        }
                    }
                }
            }
        }

        _conflicts.value = newConflicts
    }

    private fun checkIfSolved() {
        val board = _boardState.value ?: return
        if (_conflicts.value?.isNotEmpty() == true) {
            _isSolved.value = false
            return
        }
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (board[r][c] == 0) {
                    _isSolved.value = false
                    return
                }
            }
        }
        if (_isSolved.value == false) {
            _isSolved.value = true
            isGameActive = false
            val endTimeMillis = System.currentTimeMillis()
            val durationMillis = endTimeMillis - gameStartTimeMillis
            _timeTaken.value = formatDuration(durationMillis)
            viewModelScope.launch {
                storageManager.updateGameStatistics(true, durationMillis)
                loadGameStatistics()
                storageManager.clearCurrentGame()
            }
        }
    }

    private fun formatDuration(millis: Long): String {
        if (millis <= 0) return "0秒"
        val minutes = TimeUnit.MILLISECONDS.toMinutes(millis)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) - TimeUnit.MINUTES.toSeconds(minutes)
        return when {
            minutes > 0 -> String.format("%d分%02d秒", minutes, seconds)
            else -> String.format("%d秒", seconds)
        }
    }

    fun clearErrorMessage() { _errorMessage.value = null }
    fun getCacheInfo(): String = "缓存谜题: ${cachedPuzzles.size} 个"

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            cachedPuzzles = emptyList()
            storageManager.savePuzzlesCache(cachedPuzzles)
            withContext(Dispatchers.Main) { _networkStatus.value = "缓存已清除" }
        }
    }

    fun resetStatistics() {
        viewModelScope.launch {
            storageManager.saveGameStatistics(GameStatistics())
            loadGameStatistics()
        }
    }

    fun setAutoSavePreference(enabled: Boolean) = storageManager.setAutoSaveEnabled(enabled)
    fun getAutoSavePreference(): Boolean = storageManager.isAutoSaveEnabled()
    fun setDifficultyPreference(difficulty: String) = storageManager.setDifficultyPreference(difficulty)
    fun getDifficultyPreference(): String = storageManager.getDifficultyPreference()
    fun setSoundPreference(enabled: Boolean) = storageManager.setSoundEnabled(enabled)
    fun getSoundPreference(): Boolean = storageManager.isSoundEnabled()

    override fun onCleared() {
        super.onCleared()
        if (isGameActive && _isSolved.value == false) {
            viewModelScope.launch { saveCurrentGame() }
        }
    }

    // ---------- 辅助函数 ----------

    /**
     * 把任意常见的 puzzle 表示（Array<IntArray> / List<List<Int>> / Array<Array<Int>> / List<IntArray> 等）
     * 统一转换成 Array<IntArray>（9x9，短的行会以 0 补齐，超长会截断，缺少行会补空行）。
     */
    private fun anyPuzzleToArray(puzzle: Any?): Array<IntArray> {
        if (puzzle == null) return Array(9) { IntArray(9) }

        val rows: List<IntArray> = when (puzzle) {
            is Array<*> -> {
                puzzle.map { row ->
                    when (row) {
                        is IntArray -> row.copyOf()
                        is Array<*> -> row.map { toIntSafe(it) }.toIntArray()
                        is List<*> -> row.map { toIntSafe(it) }.toIntArray()
                        else -> IntArray(9)
                    }
                }
            }
            is List<*> -> {
                puzzle.map { row ->
                    when (row) {
                        is List<*> -> row.map { toIntSafe(it) }.toIntArray()
                        is IntArray -> row.copyOf()
                        is Array<*> -> row.map { toIntSafe(it) }.toIntArray()
                        else -> IntArray(9)
                    }
                }
            }
            else -> List(0) { IntArray(9) }
        }

        // 保证 9 行，每行 9 列
        return Array(9) { r ->
            if (r < rows.size) {
                val row = rows[r]
                if (row.size >= 9) row.sliceArray(0 until 9) else IntArray(9).apply { row.copyInto(this) }
            } else {
                IntArray(9)
            }
        }
    }

    private fun toIntSafe(value: Any?): Int {
        return when (value) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull() ?: 0
            else -> 0
        }
    }

    /**
     * 把 Array<IntArray> 转换为 List<List<Int>>（便于传给可能期望 List<List<Int>> 的 PuzzleData 构造参数）
     */
    private fun arrayToList(board: Array<IntArray>): List<List<Int>> {
        return board.map { row -> row.toList() }
    }
}
