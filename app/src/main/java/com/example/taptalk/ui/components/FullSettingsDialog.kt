package com.example.taptalk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.taptalk.controller.BindDialogGamepadKeys
import com.example.taptalk.data.AppSettingsManager
import com.example.taptalk.data.LastPlaybackManager
import com.example.taptalk.ui.theme.AppTheme
import com.example.taptalk.ui.theme.ThemeManager
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FullSettingsDialog(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val currentFontScale by ThemeManager.fontScale.collectAsState()
    val fontScalePercent = (currentFontScale * 100).roundToInt()
    val currentBottomWordFontScale by ThemeManager.bottomWordFontScale.collectAsState()
    val bottomWordFontPercent = (currentBottomWordFontScale * 100).roundToInt()

    val playbackSpeed by AppSettingsManager.playbackSpeed.collectAsState()
    val repeatCountLimit by AppSettingsManager.repeatCountLimit.collectAsState()
    val pauseOnWordClick by AppSettingsManager.pauseOnWordClick.collectAsState()
    val shadowingAutoPause by AppSettingsManager.shadowingAutoPause.collectAsState()
    val keywordCount by AppSettingsManager.keywordCount.collectAsState()
    val autoReplayOnEnd by AppSettingsManager.autoReplayOnEnd.collectAsState()
    val sleepTimerEndMs by AppSettingsManager.sleepTimerEndMs.collectAsState()

    var isAutoPlayOnStart by remember { mutableStateOf(LastPlaybackManager.isAutoPlayOnStart(context)) }

    // 슬립 타이머 잔여 시간 계산
    val remainingSleepMinutes = remember(sleepTimerEndMs) {
        if (sleepTimerEndMs <= System.currentTimeMillis()) 0
        else (((sleepTimerEndMs - System.currentTimeMillis()) / 60000L) + 1).toInt()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BindDialogGamepadKeys(onDismiss = onDismiss)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp,
            modifier = Modifier
                .width(440.dp)
                .heightIn(max = 410.dp)
                .padding(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "회화 학습 & 플레이어 설정",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "닫기",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Scrollable Settings List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. 영상 재생 배속 조절
                    SettingSectionCard(title = "영상 재생 배속", badge = "${String.format("%.2f", playbackSpeed)}x") {
                        val speedList = listOf(0.75f, 0.85f, 1.0f, 1.25f, 1.5f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            speedList.forEach { spd ->
                                val isSelected = abs(playbackSpeed - spd) < 0.04f
                                Surface(
                                    onClick = { AppSettingsManager.setPlaybackSpeed(context, spd) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).height(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (spd == 1.0f) "1.0x" else "${spd}x",
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. 문장 반복 횟수 설정
                    SettingSectionCard(
                        title = "구간 반복 횟수",
                        badge = if (repeatCountLimit == 0) "무한 반복" else "${repeatCountLimit}회 반복"
                    ) {
                        val repeatOptions = listOf(0 to "무한", 1 to "1회", 3 to "3회", 5 to "5회")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            repeatOptions.forEach { (count, label) ->
                                val isSelected = repeatCountLimit == count
                                Surface(
                                    onClick = { AppSettingsManager.setRepeatCountLimit(context, count) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).height(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. 자막 & 하단 단어 폰트 크기 개별 조절
                    SettingSectionCard(title = "자막 폰트 크기", badge = "$fontScalePercent%") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "가", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = currentFontScale,
                                onValueChange = { ThemeManager.setFontScale(context, it) },
                                valueRange = 0.80f..1.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f).height(22.dp)
                            )
                            Text(text = "가", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        val fontPresets = listOf(
                            0.85f to "작게 85%",
                            1.00f to "기본 100%",
                            1.15f to "크게 115%",
                            1.30f to "특대 130%"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            fontPresets.forEach { (presetScale, label) ->
                                val isSelected = abs(currentFontScale - presetScale) < 0.03f
                                Surface(
                                    onClick = { ThemeManager.setFontScale(context, presetScale) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).height(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        // 하단 단어 폰트 크기 개별 조절
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "하단 단어 폰트 크기",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "$bottomWordFontPercent%",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "Aa", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = currentBottomWordFontScale,
                                onValueChange = { ThemeManager.setBottomWordFontScale(context, it) },
                                valueRange = 0.65f..1.25f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f).height(22.dp)
                            )
                            Text(text = "Aa", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        val bottomWordPresets = listOf(
                            0.70f to "작게 70%",
                            0.85f to "보통 85%",
                            1.00f to "크게 100%",
                            1.20f to "최대 120%"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            bottomWordPresets.forEach { (presetScale, label) ->
                                val isSelected = abs(currentBottomWordFontScale - presetScale) < 0.03f
                                Surface(
                                    onClick = { ThemeManager.setBottomWordFontScale(context, presetScale) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).height(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. 하단 핵심 단어 개수
                    SettingSectionCard(
                        title = "하단 핵심 단어 표시 개수",
                        badge = when (keywordCount) {
                            0 -> "표시 안함"
                            -1 -> "전체"
                            else -> "${keywordCount}개"
                        }
                    ) {
                        val countOptions = listOf(
                            0 to "끄기",
                            3 to "3개",
                            5 to "5개",
                            -1 to "전체"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            countOptions.forEach { (count, label) ->
                                val isSelected = keywordCount == count
                                Surface(
                                    onClick = { AppSettingsManager.setKeywordCount(context, count) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).height(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. 토글 스위치 설정들
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SettingSwitchRow(
                                title = "앱 실행 시 바로 시작",
                                subtitle = if (isAutoPlayOnStart) "앱을 켜면 영상이 바로 재생됩니다" else "앱을 켜면 일시정지 상태로 대기합니다",
                                checked = isAutoPlayOnStart,
                                onCheckedChange = { checked ->
                                    isAutoPlayOnStart = checked
                                    LastPlaybackManager.setAutoPlayOnStart(context, checked)
                                }
                            )

                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                            SettingSwitchRow(
                                title = "단어 클릭 시 영상 자동 일시정지",
                                subtitle = if (pauseOnWordClick) "사전 검색 창이 열릴 때 영상을 정지합니다" else "사전 검색 중에도 영상 소리를 계속 재생합니다",
                                checked = pauseOnWordClick,
                                onCheckedChange = { AppSettingsManager.setPauseOnWordClick(context, it) }
                            )

                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                            SettingSwitchRow(
                                title = "한 문장 끝 자동 멈춤 (쉐도잉 모드)",
                                subtitle = if (shadowingAutoPause) "문장마다 멈춰 따라 말하기를 연습할 수 있습니다" else "멈추지 않고 연속으로 영상을 시청합니다",
                                checked = shadowingAutoPause,
                                onCheckedChange = { AppSettingsManager.setShadowingAutoPause(context, it) }
                            )

                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                            SettingSwitchRow(
                                title = "영상 종료 시 처음부터 자동 연속 재생",
                                subtitle = if (autoReplayOnEnd) "영상이 끝나면 처음부터 이어서 계속 재생합니다" else "영상이 끝나면 재생을 정지합니다",
                                checked = autoReplayOnEnd,
                                onCheckedChange = { AppSettingsManager.setAutoReplayOnEnd(context, it) }
                            )
                        }
                    }

                    // 6. 취침 예약 타이머
                    SettingSectionCard(
                        title = "취침 예약 타이머",
                        badge = if (remainingSleepMinutes > 0) "${remainingSleepMinutes}분 후 정지" else "OFF"
                    ) {
                        val timerOptions = listOf(0 to "끄기", 15 to "15분", 30 to "30분", 45 to "45분", 60 to "60분")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            timerOptions.forEach { (mins, label) ->
                                val isSelected = (mins == 0 && remainingSleepMinutes == 0) ||
                                        (mins > 0 && abs(remainingSleepMinutes - mins) <= 1)
                                Surface(
                                    onClick = { AppSettingsManager.setSleepTimerMinutes(mins) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).height(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. 디자인 테마 선택
                    Text(
                        text = "디자인 테마",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                    )

                    AppTheme.values().forEach { theme ->
                        val isSelected = theme == currentTheme
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (isSelected) 1.dp else 0.6.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTheme(theme)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(theme.accentColor)
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = theme.title,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = theme.badge,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(text = theme.subtitle, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "선택됨",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSectionCard(
    title: String,
    badge: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.height(24.dp)
        )
    }
}
