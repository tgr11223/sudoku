package com.example.sudoku.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

// 假设你的 PuzzleData, SudokuPuzzleResponse, SudokuApiResponse, NewBoard, GridData 类定义在其他地方
// 例如：
// data class PuzzleData(
//     val puzzle: List<List<Int>>,
//     val solution: List<List<Int>>?,
//     val difficulty: String,
//     val source: String
// )

// @kotlinx.serialization.Serializable
// data class SudokuPuzzleResponse(
//     val board: List<List<Int>>, // 或者仍然是 Array<IntArray> 如果json库直接这样解析
//     val solution: List<List<Int>>? = null // 或者 Array<IntArray>?
// )

// @kotlinx.serialization.Serializable
// data class SudokuApiResponse(
//     val newBoard: NewBoard
// )

// @kotlinx.serialization.Serializable
// data class NewBoard(
//     val grids: List<GridData>
// )

// @kotlinx.serialization.Serializable
// data class GridData(
//     val value: List<List<Int>>, // 或者 Array<IntArray>
//     val solution: List<List<Int>>? = null, // 或者 Array<IntArray>?
//     val difficulty: String?
// )


class SudokuNetworkService(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val SUGOKU_API_URL = "https://sugoku.herokuapp.com/board"
        private const val PUZZLE_DB_API_URL = "https://sudoku-api.vercel.app/api/dosuku"
        private const val TIMEOUT_MS = 10000L

        // 难度映射
        private val DIFFICULTY_MAPPING = mapOf(
            "easy" to "easy",
            "medium" to "medium",
            "hard" to "hard",
            "simple" to "easy",
            "expert" to "hard"
        )
    }

    // 检查网络连接
    fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // 从网络获取单个数独谜题
    suspend fun fetchPuzzle(difficulty: String = "easy"): PuzzleData? = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext null
        }

        // 优先尝试第一个API
        fetchFromSugoku(difficulty) ?: fetchFromPuzzleDB(difficulty) ?: generateFallbackPuzzle()
    }

    // 批量获取多个谜题
    suspend fun fetchMultiplePuzzles(
        count: Int = 5,
        difficulty: String = "easy"
    ): List<PuzzleData> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable() || count <= 0) {
            return@withContext emptyList()
        }

        val puzzles = mutableListOf<PuzzleData>()

        repeat(count) { index ->
            try {
                // 为了避免对API服务器造成过大压力，增加延迟
                if (index > 0) {
                    delay(1000L) // 每个请求间隔1秒
                }

                val puzzle = fetchPuzzle(difficulty)
                puzzle?.let { puzzles.add(it) }

            } catch (e: Exception) {
                e.printStackTrace()
                // 如果网络请求失败，添加一个备用谜题
                puzzles.add(generateFallbackPuzzle())
            }
        }

        // 确保至少有一些谜题可用
        if (puzzles.isEmpty()) {
            repeat(count) {
                puzzles.add(generateFallbackPuzzle())
            }
        }

        puzzles
    }

    // 从Sugoku API获取
    private suspend fun fetchFromSugoku(difficulty: String): PuzzleData? {
        return try {
            val mappedDifficulty = DIFFICULTY_MAPPING[difficulty] ?: "easy"
            val urlString = "$SUGOKU_API_URL?difficulty=$mappedDifficulty"
            val response = makeHttpRequest(urlString)

            // 假设 SudokuPuzzleResponse.board 是 List<List<Int>> 或者 Array<IntArray>
            // 如果是 Array<IntArray>，你需要在这里或者 SudokuPuzzleResponse 内部处理转换
            val apiResponse = json.decodeFromString<SudokuPuzzleResponse>(response)

            // 如果 apiResponse.board 是 Array<IntArray>，则进行转换
            // 否则，如果已经是 List<List<Int>>，则不需要转换
            val puzzleList: List<List<Int>> = if (apiResponse.board.firstOrNull() is IntArray) {
                (apiResponse.board as Array<IntArray>).map { it.toList() }
            } else {
                apiResponse.board as List<List<Int>> // 假设已经是 List<List<Int>>
            }


            val solutionList: List<List<Int>>? = apiResponse.solution?.let { sol ->
                if (sol.firstOrNull() is IntArray) {
                    (sol as Array<IntArray>).map { it.toList() }
                } else {
                    sol as List<List<Int>> // 假设已经是 List<List<Int>>
                }
            }


            PuzzleData(
                puzzle = puzzleList,
                solution = solutionList,
                difficulty = difficulty,
                source = "sugoku"
            )

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 从PuzzleDB API获取
    private suspend fun fetchFromPuzzleDB(difficulty: String): PuzzleData? {
        return try {
            val response = makeHttpRequest(PUZZLE_DB_API_URL)
            // 假设 SudokuApiResponse -> NewBoard -> GridData.value/solution 是 List<List<Int>> 或 Array<IntArray>
            val apiResponse = json.decodeFromString<SudokuApiResponse>(response)

            val grid = apiResponse.newBoard.grids.firstOrNull() ?: return null

            // 同上，如果 grid.value 是 Array<IntArray>，则进行转换
            val puzzleList: List<List<Int>> = if (grid.value.firstOrNull() is IntArray) {
                (grid.value as Array<IntArray>).map { it.toList() }
            } else {
                grid.value as List<List<Int>>
            }

            val solutionList: List<List<Int>>? = grid.solution?.let { sol ->
                if (sol.firstOrNull() is IntArray) {
                    (sol as Array<IntArray>).map { it.toList() }
                } else {
                    sol as List<List<Int>>
                }
            }

            PuzzleData(
                puzzle = puzzleList,
                solution = solutionList,
                difficulty = grid.difficulty ?: difficulty,
                source = "puzzledb"
            )

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 发起HTTP请求
    private fun makeHttpRequest(urlString: String): String {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection

        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT_MS.toInt()
            connection.readTimeout = TIMEOUT_MS.toInt()
            connection.setRequestProperty("User-Agent", "SudokuApp/1.0")

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = reader.readText()
                reader.close()
                response
            } else {
                throw Exception("HTTP $responseCode")
            }
        } finally {
            connection.disconnect()
        }
    }

    // 生成备用谜题
    private fun generateFallbackPuzzle(): PuzzleData {
        val fallbackPuzzlesArrays = listOf(
            arrayOf(
                intArrayOf(5, 3, 0, 0, 7, 0, 0, 0, 0),
                intArrayOf(6, 0, 0, 1, 9, 5, 0, 0, 0),
                intArrayOf(0, 9, 8, 0, 0, 0, 0, 6, 0),
                intArrayOf(8, 0, 0, 0, 6, 0, 0, 0, 3),
                intArrayOf(4, 0, 0, 8, 0, 3, 0, 0, 1),
                intArrayOf(7, 0, 0, 0, 2, 0, 0, 0, 6),
                intArrayOf(0, 6, 0, 0, 0, 0, 2, 8, 0),
                intArrayOf(0, 0, 0, 4, 1, 9, 0, 0, 5),
                intArrayOf(0, 0, 0, 0, 8, 0, 0, 7, 9)
            ),
            arrayOf(
                intArrayOf(0, 0, 1, 0, 0, 8, 0, 0, 0),
                intArrayOf(3, 0, 0, 0, 4, 0, 0, 0, 5),
                intArrayOf(0, 6, 0, 0, 0, 0, 0, 2, 0),
                intArrayOf(0, 0, 8, 5, 0, 0, 0, 0, 9),
                intArrayOf(0, 0, 0, 6, 0, 7, 0, 0, 0),
                intArrayOf(2, 0, 0, 0, 0, 3, 4, 0, 0),
                intArrayOf(0, 5, 0, 0, 0, 0, 0, 8, 0),
                intArrayOf(7, 0, 0, 0, 1, 0, 0, 0, 6),
                intArrayOf(0, 0, 0, 9, 0, 0, 2, 0, 0)
            )
        )

        val randomPuzzleArray = fallbackPuzzlesArrays[Random.nextInt(fallbackPuzzlesArrays.size)]

        // 将 Array<IntArray> 转换为 List<List<Int>>
        val puzzleList: List<List<Int>> = randomPuzzleArray.map { intArray ->
            intArray.toList()
        }

        return PuzzleData(
            puzzle = puzzleList,
            solution = null, // 如果备用谜题有解答，也需要转换
            difficulty = "easy",
            source = "fallback"
        )
    }
}

// 确保你的数据类定义如下 (或者类似，只要 puzzle 和 solution 是 List<List<Int>> 类型):
// data class PuzzleData(
//    val puzzle: List<List<Int>>,
//    val solution: List<List<Int>>?,
//    val difficulty: String,
//    val source: String
// )

// 并且你的API响应数据类 (SudokuPuzzleResponse, GridData) 中的 board, value, solution 字段
// 要么直接是 List<List<Int>> (如果kotlinx.serialization支持这样解析你的JSON)
// 要么仍然是 Array<IntArray> (如你最初的代码所示)，然后在上面的代码中进行转换。

// 如果 SudokuPuzzleResponse 和 GridData 已经将 board/value/solution 定义为 List<List<Int>>，
// 那么 fetchFromSugoku 和 fetchFromPuzzleDB 中的转换就不再需要了，可以直接使用
// apiResponse.board, grid.value 等。

// 根据你的原始代码，我假设 SudokuPuzzleResponse 和 GridData 中的相关字段最初是 Array<IntArray> 类型，
// 所以我添加了转换逻辑。如果它们已经是 List<List<Int>>，你可以简化转换部分。
