package com.example.taptalk.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taptalk.data.VolumeManager
import kotlin.math.roundToInt

/**
 * 상단 바용 미디어 볼륨 조절 버튼 및 슬라이더 팝업 컴포넌트
 * - 밝기 조절(BrightnessControl)과 일관된 비주얼 디자인과 사용성 제공
 * - 0% ~ 100% 슬라이더 및 빠른 프리셋 ([음소거], [25%], [50%], [75%], [100%])
 * - 기기 물리 볼륨 버튼 조작 시에도 실시간 동기화
 */
@Composable
fun VolumeControl(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val flowVolume by VolumeManager.volumeFlow.collectAsState()
    var currentVolume by remember { mutableFloatStateOf(VolumeManager.getVolumeRatio(context)) }
    LaunchedEffect(flowVolume) {
        currentVolume = flowVolume
    }
    var isMenuOpen by remember { mutableStateOf(false) }
    var showNumberPad by remember { mutableStateOf(false) }

    // 기기 물리 볼륨 버튼 또는 외부 변경 시 실시간 동기화
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                currentVolume = VolumeManager.getVolumeRatio(context)
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {}

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
        }
    }

    val currentPercent = (currentVolume * 100).roundToInt()
    val volumeCyan = Color(0xFF29B6F6) // 청량하고 세련된 스카이블루/사이언

    // 볼륨 수치에 따른 아이콘 선택
    val icon = when {
        currentVolume <= 0.02f -> Icons.AutoMirrored.Filled.VolumeOff
        currentVolume < 0.50f -> Icons.AutoMirrored.Filled.VolumeDown
        else -> Icons.AutoMirrored.Filled.VolumeUp
    }

    Box(modifier = modifier) {
        // 상단 바 볼륨 버튼 (밝기 버튼과 동일한 컴팩트 Pill 형태)
        Surface(
            onClick = { isMenuOpen = !isMenuOpen },
            shape = RoundedCornerShape(12.dp),
            color = if (isMenuOpen) volumeCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                0.8.dp,
                if (isMenuOpen) volumeCyan else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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
                    contentDescription = "미디어 볼륨 조절",
                    tint = if (currentVolume <= 0.02f) MaterialTheme.colorScheme.error else volumeCyan,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (currentVolume <= 0.02f) "0%" else "$currentPercent%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 버튼을 눌렀을 때 열리는 볼륨 조절 슬라이더 팝업 (320dp 넉넉한 너비)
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
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (currentVolume <= 0.02f) MaterialTheme.colorScheme.error else volumeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "미디어 볼륨 조절",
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
                        color = if (currentVolume <= 0.02f) MaterialTheme.colorScheme.errorContainer else volumeCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (currentVolume <= 0.02f) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else volumeCyan.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (currentVolume <= 0.02f) "0%" else "$currentPercent%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (currentVolume <= 0.02f) MaterialTheme.colorScheme.onErrorContainer else volumeCyan
                            )
                            Text(
                                text = "⌨",
                                fontSize = 10.sp,
                                color = if (currentVolume <= 0.02f) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f) else volumeCyan.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // 2. 슬라이더 (양옆 최소/최대 아이콘 & 원터치 음소거/최대 전환)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "음소거",
                        tint = if (currentVolume <= 0.02f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable {
                                currentVolume = VolumeManager.toggleMute(context)
                            }
                    )

                    Slider(
                        value = currentVolume,
                        onValueChange = { newValue ->
                            currentVolume = newValue
                            VolumeManager.setVolumeRatio(context, newValue)
                        },
                        valueRange = 0.0f..1.0f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = volumeCyan,
                            activeTrackColor = volumeCyan,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "최대 볼륨",
                        tint = volumeCyan,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable {
                                currentVolume = 1.0f
                                VolumeManager.setVolumeRatio(context, 1.0f)
                            }
                    )
                }

                // 3. 원터치 볼륨 프리셋 버튼들 (음소거, 5%, 25%, 50%, 75%, 100%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val presets = listOf(
                        0.0f to "음소거",
                        0.05f to "5%",
                        0.25f to "25%",
                        0.50f to "50%",
                        0.75f to "75%",
                        1.00f to "100%"
                    )

                    presets.forEach { (presetValue, label) ->
                        val isSelected = if (presetValue == 0f) {
                            currentVolume <= 0.02f
                        } else {
                            kotlin.math.abs(currentVolume - presetValue) < 0.04f
                        }
                        Surface(
                            onClick = {
                                currentVolume = presetValue
                                VolumeManager.setVolumeRatio(context, presetValue)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) volumeCyan else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = if (label == "음소거") 9.5.sp else 10.5.sp,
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
            title = "미디어 볼륨 설정 (0 ~ 100%)",
            icon = icon,
            initialValue = currentPercent,
            themeColor = volumeCyan,
            onDismissRequest = { showNumberPad = false },
            onConfirm = { percent ->
                val ratio = (percent / 100f).coerceIn(0f, 1f)
                currentVolume = ratio
                VolumeManager.setVolumeRatio(context, ratio)
            }
        )
    }
}
