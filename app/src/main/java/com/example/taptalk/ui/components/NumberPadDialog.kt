package com.example.taptalk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * 밝기 및 볼륨 조절 시 퍼센트(%)를 눌렀을 때 나타나는 터치 숫자 패드 다이얼로그
 * - 0 ~ 100% 범위의 수치를 직관적인 3x4 숫자 키패드로 바로 입력
 * - 가상 키보드가 화면을 가리지 않는 편리한 원터치 인터랙션
 */
@Composable
fun NumberPadDialog(
    title: String,
    icon: ImageVector,
    initialValue: Int,
    themeColor: Color,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var inputString by remember { mutableStateOf(initialValue.coerceIn(0, 100).toString()) }

    fun addDigit(digit: String) {
        val next = if (inputString == "0" || inputString.isEmpty()) {
            digit
        } else {
            inputString + digit
        }
        val num = next.toIntOrNull() ?: 0
        inputString = num.coerceIn(0, 100).toString()
    }

    fun removeDigit() {
        inputString = if (inputString.length <= 1) {
            "0"
        } else {
            inputString.dropLast(1)
        }
    }

    fun applyPreset(value: Int) {
        inputString = value.coerceIn(0, 100).toString()
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.2.dp, themeColor.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. 헤더: 타이틀 + 닫기 버튼
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(themeColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = themeColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "닫기",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 2. 현재 입력된 % 대형 디스플레이 박스
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = themeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, themeColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = inputString.ifEmpty { "0" },
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = themeColor
                        )
                        Text(
                            text = "%",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColor.copy(alpha = 0.8f),
                            modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                        )
                    }
                }

                // 3. 빠른 프리셋 칩 (0%, 5%, 25%, 50%, 75%, 100%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(0, 5, 25, 50, 75, 100).forEach { p ->
                        val isCurr = (inputString.toIntOrNull() ?: -1) == p
                        Surface(
                            onClick = { applyPreset(p) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurr) themeColor else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$p%",
                                    fontSize = 10.sp,
                                    fontWeight = if (isCurr) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurr) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 4. 3x4 터치 숫자 패드 (4:3 액정 최적화 컴팩트 38dp 높이)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1, 2, 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NumberKey(text = "1", onClick = { addDigit("1") }, modifier = Modifier.weight(1f))
                        NumberKey(text = "2", onClick = { addDigit("2") }, modifier = Modifier.weight(1f))
                        NumberKey(text = "3", onClick = { addDigit("3") }, modifier = Modifier.weight(1f))
                    }

                    // 4, 5, 6
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NumberKey(text = "4", onClick = { addDigit("4") }, modifier = Modifier.weight(1f))
                        NumberKey(text = "5", onClick = { addDigit("5") }, modifier = Modifier.weight(1f))
                        NumberKey(text = "6", onClick = { addDigit("6") }, modifier = Modifier.weight(1f))
                    }

                    // 7, 8, 9
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NumberKey(text = "7", onClick = { addDigit("7") }, modifier = Modifier.weight(1f))
                        NumberKey(text = "8", onClick = { addDigit("8") }, modifier = Modifier.weight(1f))
                        NumberKey(text = "9", onClick = { addDigit("9") }, modifier = Modifier.weight(1f))
                    }

                    // 지우기(⌫), 0, 설정완료(✓)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 백스페이스 키
                        Surface(
                            onClick = { removeDigit() },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "지우기",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // 0 키
                        NumberKey(text = "0", onClick = { addDigit("0") }, modifier = Modifier.weight(1f))

                        // 완료 키
                        Surface(
                            onClick = {
                                val finalNum = (inputString.toIntOrNull() ?: 0).coerceIn(0, 100)
                                onConfirm(finalNum)
                                onDismissRequest()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = themeColor,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "완료",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = modifier.height(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
