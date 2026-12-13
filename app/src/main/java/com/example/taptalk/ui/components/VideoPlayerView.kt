@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.taptalk.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.taptalk.data.BrightnessManager
import com.example.taptalk.data.TtsHelper
import com.example.taptalk.data.VolumeManager
import kotlin.math.roundToInt

private enum class SwipeAdjustMode {
    NONE,
    BRIGHTNESS,
    VOLUME
}

@Composable
fun VideoPlayerView(
    player: ExoPlayer,
    currentTimeMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isControlsVisible: Boolean? = null,
    onControlsVisibilityChange: ((Boolean) -> Unit)? = null,
    preserveAspectRatio: Boolean = false
) {
    val context = LocalContext.current
    var internalShowControls by remember { mutableStateOf(false) }
    val showControls = isControlsVisible ?: internalShowControls
    fun updateControls(visible: Boolean) {
        if (onControlsVisibilityChange != null) {
            onControlsVisibilityChange(visible)
        } else {
            internalShowControls = visible
        }
    }

    var isZoomCropMode by remember { mutableStateOf(false) }

    // 화면 크기 및 좌(밝기)/우(볼륨) 상하 드래그 제스처 상태
    var containerWidthPx by remember { mutableIntStateOf(1) }
    var containerHeightPx by remember { mutableIntStateOf(1) }
    var activeSwipeMode by remember { mutableStateOf(SwipeAdjustMode.NONE) }
    var lastSwipeMode by remember { mutableStateOf(SwipeAdjustMode.BRIGHTNESS) }
    var swipeHudVisible by remember { mutableStateOf(false) }

    val brightnessFlow by BrightnessManager.brightnessFlow.collectAsState()
    val volumeFlow by VolumeManager.volumeFlow.collectAsState()

    var currentBrightness by remember { mutableFloatStateOf(BrightnessManager.getBrightness(context)) }
    var currentVolume by remember { mutableFloatStateOf(VolumeManager.getVolumeRatio(context)) }

    LaunchedEffect(brightnessFlow) {
        currentBrightness = brightnessFlow
    }
    LaunchedEffect(volumeFlow) {
        currentVolume = volumeFlow
    }

    // 드래그 종료 후 HUD 자동 숨김 타이머
    LaunchedEffect(activeSwipeMode, swipeHudVisible) {
        if (activeSwipeMode == SwipeAdjustMode.NONE && swipeHudVisible) {
            kotlinx.coroutines.delay(900)
            swipeHudVisible = false
        }
    }

    // 재생 중일 때(드래그 중이 아닐 때) 2.5초 후 컨트롤 자동 숨김
    LaunchedEffect(showControls, isPlaying, activeSwipeMode) {
        if (showControls && isPlaying && activeSwipeMode == SwipeAdjustMode.NONE) {
            kotlinx.coroutines.delay(2500)
            updateControls(false)
        }
    }

    // 시간 포맷 헬퍼 (mm:ss)
    fun formatTime(ms: Long): String {
        val totalSecs = (ms.coerceAtLeast(0) / 1000).toInt()
        val minutes = totalSecs / 60
        val seconds = totalSecs % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    val darkGlassBg = Color(0xFF141820).copy(alpha = 0.76f)
    val subtleBorder = Color.White.copy(alpha = 0.24f)
    val accentGold = Color(0xFFFFD54F)
    val accentMint = Color(0xFF4BE0C8)
    val volumeCyan = Color(0xFF29B6F6)

    // 좌측(밝기) / 우측(볼륨) 상하 드래그 처리 Modifier 생성 헬퍼
    fun Modifier.verticalBrightnessVolumeSwipe(): Modifier = this.pointerInput(containerWidthPx, containerHeightPx) {
        var dragMode = SwipeAdjustMode.NONE
        var dragValue = 0f
        detectVerticalDragGestures(
            onDragStart = { startOffset ->
                val isLeftSide = startOffset.x < (containerWidthPx / 2f)
                if (isLeftSide) {
                    dragMode = SwipeAdjustMode.BRIGHTNESS
                    dragValue = BrightnessManager.getBrightness(context)
                } else {
                    dragMode = SwipeAdjustMode.VOLUME
                    dragValue = VolumeManager.getVolumeRatio(context)
                }
                activeSwipeMode = dragMode
                lastSwipeMode = dragMode
                swipeHudVisible = true
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                // 상하 스와이프 폭을 대폭 넓혀 볼륨 및 밝기가 너무 민감하게 튀지 않고 정밀하고 부드럽게 조절되도록 감도 완화
                val rangePx = if (dragMode == SwipeAdjustMode.VOLUME) {
                    (containerHeightPx * 1.6f).coerceAtLeast(500f)
                } else {
                    (containerHeightPx * 1.2f).coerceAtLeast(350f)
                }
                // 위로 드래그(dragAmount < 0) 시 증가(+), 아래로 드래그(dragAmount > 0) 시 감소(-)
                val delta = -dragAmount / rangePx
                when (dragMode) {
                    SwipeAdjustMode.BRIGHTNESS -> {
                        dragValue = (dragValue + delta).coerceIn(0.05f, 1.0f)
                        currentBrightness = dragValue
                        BrightnessManager.setBrightness(context, dragValue)
                    }
                    SwipeAdjustMode.VOLUME -> {
                        dragValue = (dragValue + delta).coerceIn(0.0f, 1.0f)
                        currentVolume = dragValue
                        if (dragValue > 0f && (player.volume == 0f || TtsHelper.isMuted)) {
                            player.volume = 1.0f
                            TtsHelper.isMuted = false
                        }
                        VolumeManager.setVolumeRatio(context, dragValue)
                    }
                    SwipeAdjustMode.NONE -> {}
                }
            },
            onDragEnd = {
                activeSwipeMode = SwipeAdjustMode.NONE
            },
            onDragCancel = {
                activeSwipeMode = SwipeAdjustMode.NONE
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged {
                containerWidthPx = it.width.coerceAtLeast(1)
                containerHeightPx = it.height.coerceAtLeast(1)
            }
    ) {
        val videoBoxModifier = Modifier.fillMaxSize()

        // 1. ExoPlayer 16:9 와이드 화면 렌더링 뷰 (단순 터치: 정지/재생, 좌/우 상하 드래그: 밝기/볼륨 조절)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    subtitleView?.visibility = android.view.View.GONE
                    resizeMode = if (isZoomCropMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else if (preserveAspectRatio) {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FILL
                    }
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                playerView.player = player
                playerView.resizeMode = if (isZoomCropMode) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else if (preserveAspectRatio) {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            },
            modifier = videoBoxModifier
                .background(Color.Black)
                .verticalBrightnessVolumeSwipe()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    val willPause = isPlaying
                    onPlayPauseToggle()
                    updateControls(willPause)
                }
        )

        // 2. 심플 & 모던 비디오 터치 오버레이 컨트롤러
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = videoBoxModifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .verticalBrightnessVolumeSwipe()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val willPause = isPlaying
                        onPlayPauseToggle()
                        updateControls(willPause)
                    }
            ) {
                // [우측 상단] 화면 비율(원본비율/꽉찬화면) & 음소거 미니 컨트롤 (높이 28dp 통일)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { isZoomCropMode = !isZoomCropMode },
                        shape = RoundedCornerShape(14.dp),
                        color = darkGlassBg,
                        border = BorderStroke(0.8.dp, subtleBorder),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isZoomCropMode) Icons.Default.CropFree else Icons.Default.AspectRatio,
                                contentDescription = "화면 비율 전환",
                                tint = accentGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isZoomCropMode) "꽉찬화면" else "원본비율",
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (player.volume == 0f || TtsHelper.isMuted) {
                                player.volume = 1.0f
                                TtsHelper.isMuted = false
                            } else {
                                player.volume = 0f
                                TtsHelper.isMuted = true
                                TtsHelper.stop()
                            }
                        },
                        shape = CircleShape,
                        color = darkGlassBg,
                        border = BorderStroke(0.8.dp, subtleBorder),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (player.volume == 0f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (player.volume == 0f) "음소거 해제" else "음소거",
                                tint = if (player.volume == 0f) Color(0xFFFF6B6B) else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // [중앙 상·중단] 정지/재생 & 앞·뒤 버튼 + 심플한 슬림 위치 바 (하단 자막과 겹치지 않도록 배치)
                Column(
                    modifier = Modifier
                        .align(BiasAlignment(0f, -0.22f))
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 1) [-5초 뒤로]   <--- 56dp 간격 --->   [재생/일시정지]   <--- 56dp 간격 --->   [+5초 앞으로]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(56.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // -5초 뒤로 이동 버튼
                        Surface(
                            onClick = {
                                val newTime = (currentTimeMs - 5000L).coerceAtLeast(0L)
                                onSeekTo(newTime)
                            },
                            shape = CircleShape,
                            color = darkGlassBg,
                            border = BorderStroke(1.dp, subtleBorder),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FastRewind,
                                    contentDescription = "5초 뒤로",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // 중앙 재생 / 일시정지 메인 버튼 (통일된 다크 글래스 + 골드 포인트 테두리)
                        Surface(
                            onClick = {
                                val willPause = isPlaying
                                onPlayPauseToggle()
                                updateControls(willPause)
                            },
                            shape = CircleShape,
                            color = Color(0xFF141820).copy(alpha = 0.88f),
                            border = BorderStroke(1.5.dp, accentGold.copy(alpha = 0.85f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "일시정지" else "재생",
                                    tint = accentGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        // +5초 앞으로 이동 버튼
                        Surface(
                            onClick = {
                                val newTime = (currentTimeMs + 5000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                                onSeekTo(newTime)
                            },
                            shape = CircleShape,
                            color = darkGlassBg,
                            border = BorderStroke(1.dp, subtleBorder),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FastForward,
                                    contentDescription = "5초 앞으로",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // 2) 심플한 일체형 슬림 화면 위치 바: [ 12:28   ━━━━━━●━━━━━━━━   22:51 ]
                    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
                    val progress = (currentTimeMs.toFloat() / safeDuration).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = darkGlassBg,
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(30.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 현재 재생 시간
                            Text(
                                text = formatTime(currentTimeMs),
                                color = accentGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            // 초슬림 커스텀 시크바 (터치 & 드래그 탐색 지원)
                            var barWidthPx by remember { mutableIntStateOf(1) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                                    .pointerInput(safeDuration) {
                                        detectTapGestures { offset ->
                                            val ratio = (offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                                            onSeekTo((ratio * safeDuration).toLong())
                                        }
                                    }
                                    .pointerInput(safeDuration) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val ratio = (change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                                            onSeekTo((ratio * safeDuration).toLong())
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                // 배경 트랙 (3.5dp 슬림 라인)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.22f))
                                )

                                // 진행 트랙 (골드 -> 민트 그라데이션)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(accentGold, accentMint)
                                            )
                                        )
                                )

                                // 원형 핸들 (Thumb)
                                val thumbSize = 11.dp
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            val xPx = (progress * barWidthPx).roundToInt() - (thumbSize.toPx() / 2f).roundToInt()
                                            IntOffset(xPx.coerceIn(0, barWidthPx), 0)
                                        }
                                        .size(thumbSize)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, accentGold, CircleShape)
                                )
                            }

                            // 전체 영상 시간
                            Text(
                                text = formatTime(durationMs),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // 3. 상하 드래그 중 실시간 밝기/볼륨 피드백 캡슐 HUD (컨트롤이 꺼져 있을 때도 드래그 시 자동 표시)
        AnimatedVisibility(
            visible = swipeHudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        ) {
            val isBrightMode = lastSwipeMode == SwipeAdjustMode.BRIGHTNESS
            val ratio = if (isBrightMode) currentBrightness else (if (player.volume == 0f) 0f else currentVolume)
            val percent = (ratio * 100).roundToInt()
            val badgeAccent = if (isBrightMode) accentGold else volumeCyan
            val badgeIcon = if (isBrightMode) {
                when {
                    ratio < 0.35f -> Icons.Default.BrightnessLow
                    ratio < 0.70f -> Icons.Default.BrightnessMedium
                    else -> Icons.Default.BrightnessHigh
                }
            } else {
                when {
                    ratio <= 0.02f -> Icons.AutoMirrored.Filled.VolumeOff
                    ratio < 0.50f -> Icons.AutoMirrored.Filled.VolumeDown
                    else -> Icons.AutoMirrored.Filled.VolumeUp
                }
            }
            val labelText = if (isBrightMode) "밝기" else "볼륨"

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF141820).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.65f)),
                shadowElevation = 4.dp,
                modifier = Modifier.height(32.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = labelText,
                        tint = badgeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = labelText,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(badgeAccent)
                        )
                    }
                    Text(
                        text = "$percent%",
                        color = badgeAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
