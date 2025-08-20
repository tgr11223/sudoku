package com.example.sudoku.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color // 确保 Color 被正确导入
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SudokuBoard(
    board: Array<IntArray>, // 最好将 board 声明为不可空，如果可能是空的，则需要在调用处或内部处理
    initialCells: Array<BooleanArray>, // 同上
    selectedCell: Pair<Int, Int>?,
    conflicts: Set<Pair<Int, Int>>,
    onCellClick: (row: Int, col: Int) -> Unit,
    cellSize: Dp =40.dp // 可以根据屏幕调整
) {
    Box(
        modifier = Modifier
            .border(BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface))
        // .padding(1.dp) // 这个 padding 可能会导致内容与外部边框之间有1dp的间隙，
        // 如果你希望单元格紧贴外部粗边框，可以考虑移除或调整它。
        // 如果保留，外部边框和内部的单元格网格之间会有这个间隙。
    ) {
        Column { // 这个 Column 负责垂直排列每一行
            for (row in 0..8) {
                Row(
                    // --- 修改开始 ---
                    modifier = Modifier.fillMaxWidth(), // 让每一行填满 Column 的宽度
                    horizontalArrangement = Arrangement.Start // 单元格从行的开始处紧密排列
                    // 如果 cellSize 是精确的，这应该能保证它们对齐
                    // 如果希望单元格之间有额外的、由 Compose 自动计算的间距以填满行，
                    // 可以用 Arrangement.SpaceEvenly，但这可能会与你的 drawBehind 边框设计冲突。
                    // 对于网格，通常是固定大小的单元格紧密排列，或者单元格使用 weight。
                    // --- 修改结束 ---
                ) {
                    for (col in 0..8) {
                        val number = board[row][col] // 如果 board 可能为 null, 这里需要安全调用 board?.[row]?.[col]
                        val isSelected = selectedCell?.first == row && selectedCell.second == col
                        val isInitial = initialCells[row][col] // 如果 initialCells 可能为 null, 同理
                        val isConflict = conflicts.contains(Pair(row, col))

                        val cellBackgroundColor = when {
                            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            isConflict -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.surface // 确保 surface 有合适的对比度
                        }
                        val cellTextColor = when {
                            isConflict -> MaterialTheme.colorScheme.onErrorContainer
                            isInitial -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            else -> MaterialTheme.colorScheme.primary
                        }

                        val gridLineColor = MaterialTheme.colorScheme.onSurface // 已经正确提取

                        Box(
                            modifier = Modifier
                                .size(cellSize)
                                .background(cellBackgroundColor)
                                .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)))
                                .clickable { onCellClick(row, col) }
                                .drawBehind {
                                    val thickness = 1.5.dp.toPx() // 定义为常量或参数可能更好
                                    // 绘制右边粗线
                                    if ((col + 1) % 3 == 0 && col < 8) {
                                        drawLine(
                                            color = gridLineColor,
                                            start = Offset(size.width, 0f),
                                            end = Offset(size.width, size.height),
                                            strokeWidth = thickness
                                        )
                                    }
                                    // 绘制底部粗线
                                    if ((row + 1) % 3 == 0 && row < 8) {
                                        drawLine(
                                            color = gridLineColor,
                                            start = Offset(0f, size.height),
                                            end = Offset(size.width, size.height),
                                            strokeWidth = thickness
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (number != 0) {
                                Text(
                                    text = number.toString(),
                                    style = TextStyle(
                                        fontSize = (cellSize.value * 0.6).sp, // 动态字体大小，不错
                                        fontWeight = if (isInitial) FontWeight.Bold else FontWeight.Normal,
                                        color = cellTextColor
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

