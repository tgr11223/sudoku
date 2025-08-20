package com.example.sudoku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sudoku.data.GameStorageManager
import com.example.sudoku.ui.SudokuScreen
import com.example.sudoku.ui.theme.SudokuTheme
import com.example.sudoku.viewmodel.SudokuViewModel

class MainActivity : ComponentActivity() {

    private lateinit var storageManager: GameStorageManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 初始化存储管理器
        storageManager = GameStorageManager(this)

        setContent {
            SudokuTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SudokuScreen(
                        storageManager = storageManager
                    )
                }
            }
        }
    }
}