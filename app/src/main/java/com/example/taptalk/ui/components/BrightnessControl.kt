package com.example.taptalk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.taptalk.data.BrightnessManager
import kotlin.math.roundToInt

/**
 * 상단 바용 화면 밝기 조절 버튼 및 슬라이더 팝업 컴포넌트
 * - 조도 센서가 없거나 자동 밝기가 미지원되는 기기에서도 상단 버튼을 눌러 슬라이더로 쉽게 밝기 조절 가능
 * - 변경된 밝기는 SharedPreferences에 영구 보존되어 앱 재실행 시에도 유지됩니다.
 */
@Composable
fun BrightnessControl(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val flowBrightness by BrightnessManager.brightnessFlow.collectAsState()
    var currentBrightness by remember { mutableFloatStateOf(BrightnessManager.getBrightness(context)) }
    LaunchedEffect(flowBrightness) {
        currentBrightness = flowBrightness
    }
    var isMenuOpen by remember { mutableStateOf(false) }
    var showNumberPad by remember { mutableStateOf(false) }

    // 밝기 수치에 따른 아이콘 선택
    val icon = when {
        currentBrightness < 0.35f -> Icons.Default.BrightnessLow
        currentBrightness < 0.70f -> Icons.Default.BrightnessMedium
        else -> Icons.Default.BrightnessHigh
    }

    val currentPercent = (currentBrightness * 100).roundToInt()
    val sunnyAmber = Color(0xFFFFB300)

    Box(modifier = modifier) {
        // 상단 바 밝기 버튼 (컴팩트 Pill 형태)
        Surface(
            onClick = { isMenuOpen = !isMenuOpen },
            shape = RoundedCornerShape(12.dp),
            color = if (isMenuOpen) sunnyAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                0.8.dp,
                if (isMenuOpen) sunnyAmber else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.height(26.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "화면 밝기 조절",
                    tint = sunnyAmber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "$currentPercent%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 버튼을 눌렀을 때 열리는 밝기 조절 슬라이더 팝업
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = { isMenuOpen = false },
            modifier = Modifier
                .width(320.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. 헤더: 아이콘 + 제목 + 현재 수치 뱃지
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = null,
                            tint = sunnyAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "화면 밝기 조절",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // % 수치 뱃지 (터치 시 숫자 키패드로 직접 입력 가능)
                    Surface(
                        onClick = {
                            isMenuOpen = false
                            showNumberPad = true
                        },
                        color = sunnyAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, sunnyAmber.copy(alpha = 0.6f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$currentPercent%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sunnyAmber
                            )
                            Text(
                                text = "⌨",
                                fontSize = 10.sp,
                                color = sunnyAmber.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // 2. 슬라이더 (양옆 최소/최대 아이콘)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BrightnessLow,
                        contentDescription = "어둡게",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )

                    Slider(
                        value = currentBrightness,
                        onValueChange = { newValue ->
                            currentBrightness = newValue
                            BrightnessManager.setBrightness(context, newValue)
                        },
                        valueRange = 0.05f..1.0f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = sunnyAmber,
                            activeTrackColor = sunnyAmber,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    Icon(
                        imageVector = Icons.Default.BrightnessHigh,
                        contentDescription = "밝게",
                        tint = sunnyAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // 3. 원터치 밝기 프리셋 버튼들 (5%, 25%, 50%, 75%, 100%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val presets = listOf(
                        0.05f to "5%",
                        0.25f to "25%",
                        0.50f to "50%",
                        0.75f to "75%",
                        1.00f to "100%"
                    )

                    presets.forEach { (presetValue, label) ->
                        val isSelected = kotlin.math.abs(currentBrightness - presetValue) < 0.04f
                        Surface(
                            onClick = {
                                currentBrightness = presetValue
                                BrightnessManager.setBrightness(context, presetValue)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) sunnyAmber else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // % 클릭 시 열리는 숫자 패드 다이얼로그
    if (showNumberPad) {
        NumberPadDialog(
            title = "화면 밝기 설정 (0 ~ 100%)",
            icon = Icons.Default.WbSunny,
            initialValue = currentPercent,
            themeColor = sunnyAmber,
            onDismissRequest = { showNumberPad = false },
            onConfirm = { percent ->
                val ratio = (percent / 100f).coerceIn(0.05f, 1.0f)
                currentBrightness = ratio
                BrightnessManager.setBrightness(context, ratio)
            }
        )
    }
}
