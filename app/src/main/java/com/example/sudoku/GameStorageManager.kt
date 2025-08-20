package com.example.sudoku.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class GameStorageManager(private val context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("sudoku_game_prefs", Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        private const val CURRENT_GAME_KEY = "current_game"
        private const val GAME_STATISTICS_KEY = "game_statistics"
        private const val SAVED_PUZZLES_KEY = "saved_puzzles"
        private const val AUTO_SAVE_ENABLED_KEY = "auto_save_enabled"
        private const val DIFFICULTY_PREFERENCE_KEY = "difficulty_preference"
        private const val SOUND_ENABLED_KEY = "sound_enabled"
    }

    // 保存当前游戏状态
    suspend fun saveCurrentGame(gameData: GameSaveData) = withContext(Dispatchers.IO) {
        try {
            val jsonString = json.encodeToString(gameData)
            sharedPreferences.edit()
                .putString(CURRENT_GAME_KEY, jsonString)
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 读取当前游戏状态
    suspend fun loadCurrentGame(): GameSaveData? = withContext(Dispatchers.IO) {
        try {
            val jsonString = sharedPreferences.getString(CURRENT_GAME_KEY, null)
            jsonString?.let { json.decodeFromString<GameSaveData>(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 清除当前游戏状态
    suspend fun clearCurrentGame() = withContext(Dispatchers.IO) {
        sharedPreferences.edit()
            .remove(CURRENT_GAME_KEY)
            .apply()
    }

    // 保存游戏统计
    suspend fun saveGameStatistics(stats: GameStatistics) = withContext(Dispatchers.IO) {
        try {
            val jsonString = json.encodeToString(stats)
            sharedPreferences.edit()
                .putString(GAME_STATISTICS_KEY, jsonString)
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 读取游戏统计
    suspend fun loadGameStatistics(): GameStatistics = withContext(Dispatchers.IO) {
        try {
            val jsonString = sharedPreferences.getString(GAME_STATISTICS_KEY, null)
            jsonString?.let { json.decodeFromString<GameStatistics>(it) } ?: GameStatistics()
        } catch (e: Exception) {
            e.printStackTrace()
            GameStatistics()
        }
    }

    // 保存多个数独谜题（缓存从网络获取的谜题）
    suspend fun savePuzzlesCache(puzzles: List<com.example.sudoku.network.PuzzleData>) =
        withContext(Dispatchers.IO) {
            try {
                val jsonString = json.encodeToString(puzzles)
                sharedPreferences.edit()
                    .putString(SAVED_PUZZLES_KEY, jsonString)
                    .apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

    // 读取缓存的谜题
    suspend fun loadPuzzlesCache(): List<com.example.sudoku.network.PuzzleData> =
        withContext(Dispatchers.IO) {
            try {
                val jsonString = sharedPreferences.getString(SAVED_PUZZLES_KEY, null)
                jsonString?.let {
                    json.decodeFromString<List<com.example.sudoku.network.PuzzleData>>(it)
                } ?: emptyList()
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }
        }

    // 设置偏好
    fun setAutoSaveEnabled(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(AUTO_SAVE_ENABLED_KEY, enabled)
            .apply()
    }

    fun isAutoSaveEnabled(): Boolean {
        return sharedPreferences.getBoolean(AUTO_SAVE_ENABLED_KEY, true)
    }

    fun setDifficultyPreference(difficulty: String) {
        sharedPreferences.edit()
            .putString(DIFFICULTY_PREFERENCE_KEY, difficulty)
            .apply()
    }

    fun getDifficultyPreference(): String {
        return sharedPreferences.getString(DIFFICULTY_PREFERENCE_KEY, "easy") ?: "easy"
    }

    fun setSoundEnabled(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(SOUND_ENABLED_KEY, enabled)
            .apply()
    }

    fun isSoundEnabled(): Boolean {
        return sharedPreferences.getBoolean(SOUND_ENABLED_KEY, true)
    }

    // 更新游戏统计
    suspend fun updateGameStatistics(
        isCompleted: Boolean,
        gameTimeMillis: Long
    ) = withContext(Dispatchers.IO) {
        val currentStats = loadGameStatistics()

        val newTotalGamesPlayed = currentStats.totalGamesPlayed + 1
        val newTotalGamesCompleted = if (isCompleted) {
            currentStats.totalGamesCompleted + 1
        } else {
            currentStats.totalGamesCompleted
        }

        val newBestTime = if (isCompleted) {
            if (currentStats.bestTimeMillis == null || gameTimeMillis < currentStats.bestTimeMillis) {
                gameTimeMillis
            } else {
                currentStats.bestTimeMillis
            }
        } else {
            currentStats.bestTimeMillis
        }

        val newTotalPlayTime = currentStats.totalPlayTimeMillis + gameTimeMillis
        val newAverageTime = if (newTotalGamesCompleted > 0) {
            newTotalPlayTime / newTotalGamesCompleted
        } else {
            null
        }

        val updatedStats = GameStatistics(
            totalGamesPlayed = newTotalGamesPlayed,
            totalGamesCompleted = newTotalGamesCompleted,
            bestTimeMillis = newBestTime,
            averageTimeMillis = newAverageTime,
            totalPlayTimeMillis = newTotalPlayTime
        )

        saveGameStatistics(updatedStats)
    }
}