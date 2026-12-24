package com.example.taptalk.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import com.example.taptalk.R
import com.example.taptalk.ui.theme.ThemeManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taptalk.data.KoreanWordDictionary
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleSection(
    currentSubtitle: SubtitleItem?,
    showEnglishText: Boolean = true,
    showTranslation: Boolean = true,
    isPlaying: Boolean = true,
    isMuted: Boolean = false,
    isSentenceRepeatActive: Boolean = false,
    hasPreviousSentence: Boolean = true,
    hasNextSentence: Boolean = true,
    onToggleEnglishText: (Boolean) -> Unit = {},
    onToggleTranslation: (Boolean) -> Unit = {},
    onToggleSentenceRepeat: () -> Unit = {},
    onPlayPauseToggle: () -> Unit = {},
    onMuteToggle: () -> Unit = {},
    onPreviousSentence: () -> Unit = {},
    onNextSentence: () -> Unit = {},
    onRestartVideo: () -> Unit = {},
    onWordClick: (String, SubtitleItem) -> Unit = { _, _ -> },
    onGrammarClick: (SubtitleItem) -> Unit = {},
    onPlaySubtitle: (SubtitleItem) -> Unit = {},
    currentTimeMs: Long = 0L,
    isOverlayMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        BoxWithConstraints(
            modifier = if (isOverlayMode) {
                modifier.fillMaxWidth().wrapContentHeight()
            } else {
                modifier.fillMaxSize()
            }
        ) {
            val isCompactWidth = maxWidth < 420.dp

            Box(
                modifier = if (isOverlayMode) {
                    Modifier.fillMaxWidth().wrapContentHeight()
                } else {
                    Modifier.fillMaxSize()
                }
            ) {
                Column(
                    modifier = (if (isOverlayMode) {
                        Modifier.fillMaxWidth().wrapContentHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }).padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    // 1. 자막 영역 (영어 문장 + 한글 해석이 영상 하단에 자연스럽게 오버레이되도록 구성)
                    Box(
                        modifier = if (isOverlayMode) {
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(top = 1.dp, bottom = 1.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(top = 1.dp, bottom = 2.dp)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = if (isOverlayMode) {
                                Modifier.fillMaxWidth().wrapContentHeight()
                            } else {
                                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (currentSubtitle != null) {
                                val fontScale by ThemeManager.fontScale.collectAsState()
                                val words = remember(currentSubtitle.id, currentSubtitle.text) {
                                    currentSubtitle.text
                                        .replace(Regex("[\\r\\n\\t]+"), " ")
                                        .split(Regex("\\s+"))
                                        .map { it.trim() }
                                        .filter { it.isNotBlank() }
                                }

                                // 영어 문장 폰트 (글자 길이에 따라 줄어들지 않고 정해진 폰트 크기 고정 유지, 사용자 설정 fontScale 반영)
                                val englishFontSize = remember(isCompactWidth, fontScale) {
                                    val baseSp = if (isCompactWidth) 16.5f else 18.5f
                                    (baseSp * fontScale).sp
                                }

                                // 한글 번역 폰트 (글자 길이에 따라 줄어들지 않고 정해진 폰트 크기 고정 유지, 사용자 설정 fontScale 반영)
                                val koreanFontSizePair = remember(isCompactWidth, fontScale) {
                                    val (baseSp, baseLineSp) = if (isCompactWidth) {
                                        Pair(14.5f, 17.5f)
                                    } else {
                                        Pair(16.5f, 19.5f)
                                    }
                                    Pair((baseSp * fontScale).sp, (baseLineSp * fontScale).sp)
                                }
                                val (koreanFontSize, koreanLineHeight) = koreanFontSizePair

                                // 폰트 크기에 비례하여 한글 번역 2줄이 여유 있게 들어가는 고정 높이 계산 (문장 길이가 달라도 높이 불변 -> 울렁거림 완전 차단)
                                val koreanSlotHeight = (koreanLineHeight.value * 2f + 18f).dp
                                val englishLineEstimateDp = (englishFontSize.value * 1.15f + 8f)
                                val englishSlotHeight = (englishLineEstimateDp * 2f).dp

                                // [영역 1: 영어 문장 전용 구역]
                                // 하단 기준선(Alignment.BottomCenter)을 한글 영역 바로 위에 고정하여
                                // 영어 문장이 길어지더라도 아래(한글 영역)로 내려오지 않고 위로만 자연스럽게 확장됨
                                Box(
                                    modifier = if (isOverlayMode) {
                                        Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = englishSlotHeight)
                                            .wrapContentHeight()
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                    },
                                    contentAlignment = if (isOverlayMode) Alignment.BottomCenter else Alignment.Center
                                ) {
                                    if (showEnglishText) {
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            words.forEach { rawToken ->
                                                val cleanWord = rawToken.trim()
                                                    .replace(Regex("^[^a-zA-Z]+"), "")
                                                    .replace(Regex("[^a-zA-Z]+$"), "")

                                                WordChip(
                                                    displayText = rawToken,
                                                    cleanWord = cleanWord,
                                                    onClick = {
                                                        onWordClick(cleanWord.ifBlank { rawToken }, currentSubtitle)
                                                    },
                                                    fontSize = englishFontSize,
                                                    isOverlayMode = isOverlayMode,
                                                    modifier = Modifier.wrapContentSize()
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            onClick = { onToggleEnglishText(true) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xD9101013),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Text(
                                                text = "영어 자막 숨김 (Start 또는 터치)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFFA1A1AA),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // [영역 2: 한글 번역 전용 완전 고정 구역]
                                // 한글이 1줄이든 2줄이든 숨김 상태든 항상 동일한 높이(koreanSlotHeight)를 유지하여
                                // 위쪽 영어 자막 위치가 문장마다 위아래로 울렁거리지 않게 완전 고정
                                Box(
                                    modifier = if (isOverlayMode) {
                                        Modifier
                                            .fillMaxWidth()
                                            .height(koreanSlotHeight)
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (showTranslation && currentSubtitle.translation.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xD9101013),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)),
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .padding(horizontal = 4.dp)
                                                .clickable { onGrammarClick(currentSubtitle) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .padding(horizontal = 10.dp, vertical = 2.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (isSentenceRepeatActive) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.padding(end = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = "반복",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = currentSubtitle.translation,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    fontSize = koreanFontSize,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFE4E4E7),
                                                    lineHeight = koreanLineHeight,
                                                    softWrap = true,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                        }
                                    } else if (!showTranslation) {
                                        Surface(
                                            onClick = { onToggleTranslation(true) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xD9101013),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Text(
                                                text = "한글 해석 숨김 (Select 또는 터치)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFFA1A1AA),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            } else if (!isOverlayMode) {
                                // 대기 화면
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "▶ 비디오를 재생하면 실시간 영어·한글 자막이 표시됩니다.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.outline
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
private fun GamepadControlPill(
    keyBadge: String,
    label: String,
    isActive: Boolean,
    enabled: Boolean = true,
    isErrorStyle: Boolean = false,
    isTertiaryStyle: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        isErrorStyle -> MaterialTheme.colorScheme.errorContainer
        isTertiaryStyle -> MaterialTheme.colorScheme.tertiaryContainer
        isActive -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    }
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        isErrorStyle -> MaterialTheme.colorScheme.error
        isTertiaryStyle -> MaterialTheme.colorScheme.tertiary
        isActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val badgeBgColor = when {
        isErrorStyle -> MaterialTheme.colorScheme.error
        isTertiaryStyle -> MaterialTheme.colorScheme.tertiary
        isActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    }
    val badgeTextColor = when {
        isErrorStyle -> MaterialTheme.colorScheme.onError
        isTertiaryStyle -> MaterialTheme.colorScheme.onTertiary
        isActive -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.primary
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.outline
        isErrorStyle -> MaterialTheme.colorScheme.onErrorContainer
        isTertiaryStyle -> MaterialTheme.colorScheme.onTertiaryContainer
        isActive -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(0.7.dp, borderColor),
        modifier = modifier.fillMaxHeight()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                color = badgeBgColor,
                shape = RoundedCornerShape(3.dp)
            ) {
                Text(
                    text = keyBadge,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeTextColor,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                )
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

/**
 * 터치 및 호버 시 은은한 배경색 하이라이트 효과를 지닌 인터랙티브 단어 칩
 */
@Composable
fun WordChip(
    displayText: String,
    cleanWord: String,
    onClick: () -> Unit,
    fontSize: TextUnit = 14.5.sp,
    isOverlayMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val chipBackgroundColor by animateColorAsState(
        targetValue = when {
            isPressed -> Color.White.copy(alpha = 0.24f)
            isHovered -> Color.White.copy(alpha = 0.14f)
            isOverlayMode -> Color(0xD9101013)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "chipBgAnim"
    )

    val chipBorderColor by animateColorAsState(
        targetValue = when {
            isPressed -> Color.White.copy(alpha = 0.70f)
            isHovered -> Color.White.copy(alpha = 0.40f)
            isOverlayMode -> Color.White.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "chipBorderAnim"
    )

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = chipBackgroundColor,
        border = BorderStroke(0.6.dp, chipBorderColor),
        modifier = modifier
            .padding(vertical = 0.5.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Text(
            text = displayText,
            fontSize = fontSize,
            lineHeight = fontSize * 1.15f,
            fontWeight = FontWeight.Bold,
            color = if (isOverlayMode) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                horizontal = if (fontSize < 13.sp) 4.dp else 5.5.dp,
                vertical = if (fontSize < 16.sp) 1.2.dp else 2.dp
            )
        )
    }
}

/**
 * 16:9 영상 아래 하단 전용 핵심 영단어 바 (불필요한 좌우 장식을 제거하고 단어 가독성 및 공간 활용 최적화)
 */
@Composable
fun BottomKeyVocabularyStrip(
    currentSubtitle: SubtitleItem?,
    onWordClick: (String, SubtitleItem) -> Unit,
    modifier: Modifier = Modifier,
    isTwoRowMode: Boolean = false
) {
    val keywordCountLimit by com.example.taptalk.data.AppSettingsManager.keywordCount.collectAsState()

    val keyWords = remember(currentSubtitle?.id, currentSubtitle?.text, keywordCountLimit) {
        if (currentSubtitle != null && keywordCountLimit != 0) {
            KoreanWordDictionary.extractKeyWordsForSentence(currentSubtitle.text, maxCount = keywordCountLimit)
        } else {
            emptyList()
        }
    }

    val bottomWordFontScale by ThemeManager.bottomWordFontScale.collectAsState()
    val wordCount = keyWords.size
    val totalCharLen = remember(keyWords) {
        keyWords.sumOf { it.word.length + it.meaning.length }
    }
    val bottomScale = bottomWordFontScale.coerceIn(0.65f, 1.25f)
    val singleRowFallbackWordSp = ((if (wordCount > 6 || totalCharLen > 45) 14.0f else if (wordCount > 3 || totalCharLen > 26) 15.0f else 16.0f) * bottomScale).coerceIn(10.0f, 22.0f).sp
    val singleRowFallbackMeaningSp = ((if (wordCount > 6 || totalCharLen > 45) 13.0f else if (wordCount > 3 || totalCharLen > 26) 14.0f else 15.0f) * bottomScale).coerceIn(9.5f, 20.5f).sp

    val bgTopColor = MaterialTheme.colorScheme.surface
    val bgMidColor = MaterialTheme.colorScheme.surfaceVariant
    val bgBottomColor = MaterialTheme.colorScheme.background
    val accentGlowColor = MaterialTheme.colorScheme.primary
    val secondaryGlowColor = MaterialTheme.colorScheme.tertiary
    val hasWords = currentSubtitle != null && keyWords.isNotEmpty()
    val patternBaseColor = MaterialTheme.colorScheme.onSurface
    val hatchColor = patternBaseColor.copy(alpha = if (hasWords) 0.135f else 0.19f)
    val dotColor = patternBaseColor.copy(alpha = if (hasWords) 0.22f else 0.30f)
    val bottomBevelColor = patternBaseColor.copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to bgMidColor.copy(alpha = 0.96f),
                        0.45f to bgTopColor,
                        1.0f to bgBottomColor
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // 은은한 그라데이션 앰비언트 글로우 + 세련된 사선·도트 텍스처 패턴 배경
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            // 0. 좌·중앙·우 은은한 입체 앰비언트 라디얼 그라데이션 (단어 가독성을 해치지 않는 부드러운 깊이감)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentGlowColor.copy(alpha = 0.16f),
                        secondaryGlowColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.15f),
                    radius = size.width * 0.62f
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = 0.22f),
                        0.18f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.22f)
                    )
                )
            )

            // 1. 45도 미세 사선 텍스처 라인
            val hatchStep = 11.dp.toPx()
            val hatchStroke = 0.85.dp.toPx()
            var startX = -size.height
            while (startX < size.width + size.height) {
                drawLine(
                    color = hatchColor,
                    start = Offset(startX, size.height),
                    end = Offset(startX + size.height, 0f),
                    strokeWidth = hatchStroke
                )
                startX += hatchStep
            }

            // 2. 정밀 도트 매트릭스 패턴
            val dotStep = 14.dp.toPx()
            val dotRadius = 1.05.dp.toPx()
            var y = dotStep / 2f
            while (y < size.height) {
                var x = dotStep / 2f
                while (x < size.width) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    x += dotStep
                }
                y += dotStep
            }

            // 3. 상단 은은한 라이트 라인 하이라이트 & 하단 미세 베벨
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentGlowColor.copy(alpha = 0.42f),
                        Color.Transparent
                    )
                ),
                start = Offset(0f, 0.75.dp.toPx()),
                end = Offset(size.width, 0.75.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = bottomBevelColor,
                start = Offset(0f, size.height - 0.5.dp.toPx()),
                end = Offset(size.width, size.height - 0.5.dp.toPx()),
                strokeWidth = 0.6.dp.toPx()
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = if (isTwoRowMode) 2.dp else 2.dp),
            contentAlignment = Alignment.Center
        ) {
            val availableWidthDp = maxWidth.value
            val availableHeightDp = maxHeight.value

            if (currentSubtitle != null && keyWords.isNotEmpty()) {
                if (isTwoRowMode) {
                    // 2줄 영역 높이와 사용자 설정(하단 단어 폰트 크기 65%~125%)을 반영하여 잘림 없이 정밀 조절
                    val rowHeightDp = ((availableHeightDp - 3f) / 2f).coerceAtLeast(24f)
                    val maxFittingTwoRowSp = ((rowHeightDp - 4.5f) / 1.10f).coerceIn(18.0f, 25.0f)
                    val baseTwoRowWordSp = ((rowHeightDp - 5.5f) / 1.15f).coerceIn(17.5f, 22.0f)
                    val twoRowWordSp = (baseTwoRowWordSp * bottomScale).coerceIn(11.5f, maxFittingTwoRowSp)
                    val twoRowMeaningSp = (twoRowWordSp * 0.88f).coerceIn(10.5f, maxFittingTwoRowSp * 0.90f)
                    val oneLineWordSp = ((baseTwoRowWordSp + 1.5f) * bottomScale).coerceIn(12.5f, 28.0f)
                    val oneLineMeaningSp = (oneLineWordSp * 0.88f).coerceIn(11.5f, 25.0f)
                    val chipHorizontalOverheadDp = 18f
                    val chipGapDp = 6f

                    fun estimateChipWidthDp(item: WordDetail, wSp: Float, mSp: Float): Float {
                        val wordW = item.word.length * (wSp * 0.62f)
                        var meaningW = 0f
                        item.meaning.forEach { ch ->
                            meaningW += if (ch in '\uAC00'..'\uD7A3') mSp * 1.02f else mSp * 0.55f
                        }
                        val cappedMeaningW = meaningW.coerceAtMost(170f)
                        return wordW + cappedMeaningW + chipHorizontalOverheadDp
                    }

                    val itemWidthsOneLine = remember(keyWords, oneLineWordSp, oneLineMeaningSp) {
                        keyWords.map { estimateChipWidthDp(it, oneLineWordSp, oneLineMeaningSp) }
                    }
                    val totalOneLineWidthDp = remember(itemWidthsOneLine) {
                        if (itemWidthsOneLine.isEmpty()) 0f
                        else itemWidthsOneLine.sum() + (itemWidthsOneLine.size - 1) * chipGapDp
                    }

                    val needsTwoRows = keyWords.size > 1 && totalOneLineWidthDp > (availableWidthDp * 0.96f)

                    if (!needsTwoRows) {
                        VocabWordRow(
                            words = keyWords,
                            currentSubtitle = currentSubtitle,
                            wordFontSize = oneLineWordSp.sp,
                            meaningFontSize = oneLineMeaningSp.sp,
                            onWordClick = onWordClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val (firstRowWords, secondRowWords) = remember(keyWords, twoRowWordSp, twoRowMeaningSp) {
                            val widths = keyWords.map { estimateChipWidthDp(it, twoRowWordSp, twoRowMeaningSp) }
                            val totalW = widths.sum() + (widths.size - 1) * chipGapDp
                            val halfW = totalW / 2f
                            var acc = 0f
                            var splitIdx = 1
                            for (i in 0 until keyWords.size - 1) {
                                acc += widths[i] + if (i > 0) chipGapDp else 0f
                                splitIdx = i + 1
                                if (acc >= halfW) break
                            }
                            Pair(keyWords.take(splitIdx), keyWords.drop(splitIdx))
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            VocabWordRow(
                                words = firstRowWords,
                                currentSubtitle = currentSubtitle,
                                wordFontSize = twoRowWordSp.sp,
                                meaningFontSize = twoRowMeaningSp.sp,
                                onWordClick = onWordClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            if (secondRowWords.isNotEmpty()) {
                                VocabWordRow(
                                    words = secondRowWords,
                                    currentSubtitle = currentSubtitle,
                                    wordFontSize = twoRowWordSp.sp,
                                    meaningFontSize = twoRowMeaningSp.sp,
                                    onWordClick = onWordClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    VocabWordRow(
                        words = keyWords,
                        currentSubtitle = currentSubtitle,
                        wordFontSize = singleRowFallbackWordSp,
                        meaningFontSize = singleRowFallbackMeaningSp,
                        onWordClick = onWordClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabWordRow(
    words: List<com.example.taptalk.model.WordDetail>,
    currentSubtitle: SubtitleItem,
    wordFontSize: TextUnit,
    meaningFontSize: TextUnit,
    onWordClick: (String, SubtitleItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            words.forEach { item ->
                Surface(
                    onClick = { onWordClick(item.word, currentSubtitle) },
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.80f),
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val compactTextStyle = LocalTextStyle.current.copy(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                        Text(
                            text = item.word,
                            fontSize = wordFontSize,
                            lineHeight = wordFontSize * 1.05f,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = compactTextStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = item.meaning,
                            fontSize = meaningFontSize,
                            lineHeight = meaningFontSize * 1.05f,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = compactTextStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 170.dp)
                        )
                    }
                }
            }
        }
    }
}
