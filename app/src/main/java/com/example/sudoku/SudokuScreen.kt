package com.example.sudoku.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sudoku.R
import com.example.sudoku.data.GameStorageManager
import com.example.sudoku.viewmodel.SudokuViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuScreen(
    sudokuViewModel: SudokuViewModel = viewModel(),
    storageManager: GameStorageManager? = null
) {
    val boardState: Array<IntArray>? by sudokuViewModel.boardState.observeAsState()
    val initialCellsState: Array<BooleanArray>? by sudokuViewModel.initialCellsState.observeAsState()
    val selectedCellState: Pair<Int, Int>? by sudokuViewModel.selectedCell.observeAsState()
    val isSolvedState: Boolean by sudokuViewModel.isSolved.observeAsState(initial = false)
    val conflictsState: Set<Pair<Int, Int>> by sudokuViewModel.conflicts.observeAsState(initial = emptySet())
    val isLoading: Boolean by sudokuViewModel.isLoading.observeAsState(initial = false)
    val timeTakenState: String? by sudokuViewModel.timeTaken.observeAsState()
    val networkStatus: String by sudokuViewModel.networkStatus.observeAsState(initial = "")
    val errorMessage: String? by sudokuViewModel.errorMessage.observeAsState()

    var showSolvedDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showNetworkDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isSolvedState) {
        if (isSolvedState && !showSolvedDialog) {
            showSolvedDialog = true
        }
    }

    // 错误信息处理
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            // 3秒后自动清除错误信息
            kotlinx.coroutines.delay(3000)
            sudokuViewModel.clearErrorMessage()
        }
    }

    if (showSettingsScreen) {
        if (storageManager != null) {
            SettingsScreen(
                viewModel = sudokuViewModel,
                storageManager = storageManager,
                onBackClick = { showSettingsScreen = false }
            )
        }
        return
    }

    if (showSolvedDialog) {
        AlertDialog(
            onDismissRequest = { showSolvedDialog = false },
            title = {
                Text(
                    text = "🎉 太棒了！",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                val message = StringBuilder("恭喜你完成游戏！")
                timeTakenState?.let { time ->
                    message.append("\n⏱️ 用时：$time")
                }
                Text(
                    text = message.toString(),
                    textAlign = TextAlign.Center,
                    fontSize = 16.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSolvedDialog = false
                        sudokuViewModel.startNewGame()
                    }
                ) {
                    Text("🆕 开始新游戏")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSolvedDialog = false }) {
                    Text("关闭")
                }
            }
        )
    }

    // 网络谜题选择对话框
    if (showNetworkDialog) {
        AlertDialog(
            onDismissRequest = { showNetworkDialog = false },
            title = { Text("选择谜题来源") },
            text = { Text("你希望从哪里获取新的数独谜题？") },
            confirmButton = {
                Button(
                    onClick = {
                        showNetworkDialog = false
                        sudokuViewModel.startNewGame(preferNetwork = true)
                    }
                ) {
                    Text("🌐 在线获取")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNetworkDialog = false
                        sudokuViewModel.startNewGame(preferNetwork = false)
                    }
                ) {
                    Text("📱 本地谜题")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .paint(
                painter = painterResource(id = R.drawable.background_sudoku),
                contentScale = ContentScale.Crop
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 标题栏和设置按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "数独游戏",
                    fontSize = 24.sp,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Row {
                    IconButton(
                        onClick = { showNetworkDialog = true }
                    ) {
                        Icon(
                            Icons.Default.CloudDownload,
                            contentDescription = "网络谜题",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (storageManager != null) {
                        IconButton(
                            onClick = { showSettingsScreen = true }
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "设置",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 状态信息
            if (networkStatus.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                    )
                ) {
                    Text(
                        text = networkStatus,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 错误信息
            errorMessage?.let { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 数独棋盘
            SudokuBoard(
                board = boardState,
                initialCells = initialCellsState,
                selectedCell = selectedCellState,
                conflicts = conflictsState,
                onCellClick = { row, col ->
                    if (!showSolvedDialog && !isLoading) {
                        sudokuViewModel.selectCell(row, col)
                    }
                }
            )

            // 数字输入区域
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberGrid(
                    onNumberClick = { number ->
                        if (!showSolvedDialog && !isLoading) {
                            sudokuViewModel.placeNumber(number)
                        }
                    }
                )

                // 功能按钮行
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (!showSolvedDialog && !isLoading) {
                                sudokuViewModel.placeNumber(0)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !showSolvedDialog && !isLoading
                    ) {
                        Text("🗑️ 清除", fontSize = 14.sp)
                    }

                    Button(
                        onClick = {
                            if (showSolvedDialog) {
                                showSolvedDialog = false
                            }
                            if (!isLoading) {
                                showNetworkDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isLoading
                    ) {
                        Text("🆕 新游戏", fontSize = 14.sp)
                    }
                }
            }

            // 冲突提示
            if (conflictsState.isNotEmpty() && !isSolvedState && !showSolvedDialog) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    )
                ) {
                    Text(
                        "❌ 棋盘上存在冲突，请检查重复的数字",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else if (!isSolvedState && !showSolvedDialog) {
                Spacer(Modifier.height(44.dp)) // 保持布局稳定
            }
        }

        // 加载遮罩
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(enabled = false, onClick = {}),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.padding(32.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            "加载中...",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SudokuBoard(
    board: Array<IntArray>?,
    initialCells: Array<BooleanArray>?,
    selectedCell: Pair<Int, Int>?,
    conflicts: Set<Pair<Int, Int>>,
    onCellClick: (row: Int, col: Int) -> Unit
) {
    if (board == null) {
        Card(
            modifier = Modifier.size(300.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "🎯 加载棋盘中...",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp
                )
            }
        }
        return
    }

    Column(
        Modifier
            .fillMaxWidth()
            .border(BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            .padding(4.dp)
    ) {
        board.forEachIndexed { rowIndex, rowArray ->
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                rowArray.forEachIndexed { colIndex, cellValue ->
                    val cellPair = Pair(rowIndex, colIndex)
                    val isSelected = selectedCell == cellPair
                    val isConflict = conflicts.contains(cellPair)
                    val isInitial = initialCells?.getOrNull(rowIndex)?.getOrNull(colIndex) ?: false

                    SudokuCell(
                        number = cellValue,
                        isSelected = isSelected,
                        isConflict = isConflict,
                        isInitial = isInitial,
                        onClick = { onCellClick(rowIndex, colIndex) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if ((rowIndex + 1) % 3 == 0 && rowIndex < 8) {
                Spacer(modifier = Modifier
                    .height(2.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer))
            }
        }
    }
}

@Composable
fun SudokuCell(
    number: Int,
    isSelected: Boolean,
    isConflict: Boolean,
    isInitial: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cellFontSize = 18.sp

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)))
            .background(
                when {
                    isConflict -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.2f)
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (number == 0) "" else number.toString(),
            fontSize = cellFontSize,
            fontWeight = if (isInitial) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isConflict -> MaterialTheme.colorScheme.onErrorContainer
                isInitial -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.primary
            }
        )
    }
}

@Composable
fun NumberGrid(onNumberClick: (Int) -> Unit) {
    val numbers = (1..9).toList()
    val numbersInRows = numbers.chunked(3)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(8.dp)
        ) {
            numbersInRows.forEach { rowNumbers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowNumbers.forEach { number ->
                        Button(
                            onClick = { onNumberClick(number) },
                            modifier = Modifier
                                .size(24.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = number.toString(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}