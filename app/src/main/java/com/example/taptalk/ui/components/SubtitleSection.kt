package com.example.taptalk.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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

                                val englishSlotHeight = (64f * fontScale.coerceIn(0.9f, 1.25f)).dp
                                val koreanSlotHeight = (40f * fontScale.coerceIn(0.9f, 1.25f)).dp

                                // [영역 1: 영어 문장 전용 고정 구역] 영상 하단 안쪽에 고정 배치되어 아래 빈 공간으로 내려가지 않음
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
                                    contentAlignment = Alignment.Center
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
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xCC0D111C),
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "🙈 영어 자막 숨김 중 (Start 버튼 또는 터치하여 표시)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(1.dp))

                                // [영역 2: 한글 번역 전용 고정 구역] 영상 하단 테두리 안쪽에 고정되어 아래 빈 공간을 침범하지 않음
                                Box(
                                    modifier = if (isOverlayMode) {
                                        Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = koreanSlotHeight)
                                            .wrapContentHeight()
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (showTranslation && currentSubtitle.translation.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xCC121726),
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)),
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .padding(horizontal = 4.dp)
                                                .clickable { onGrammarClick(currentSubtitle) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (isSentenceRepeatActive) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.tertiary,
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.padding(end = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = "🔁 반복",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = MaterialTheme.colorScheme.onTertiary,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Translate,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                }
                                                Text(
                                                    text = currentSubtitle.translation,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontSize = koreanFontSize,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    lineHeight = koreanLineHeight,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                )
                                            }
                                        }
                                    } else if (!showTranslation) {
                                        Surface(
                                            onClick = { onToggleTranslation(true) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xCC0D111C),
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "💬 한글 해석 숨김 중 (Select 버튼 또는 터치하여 표시)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.outline,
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
            isPressed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            isOverlayMode -> Color(0xCC0D111C)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "chipBgAnim"
    )

    val chipBorderColor by animateColorAsState(
        targetValue = when {
            isPressed -> MaterialTheme.colorScheme.primary
            isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
        },
        label = "chipBorderAnim"
    )

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = chipBackgroundColor,
        border = BorderStroke(0.8.dp, chipBorderColor),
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
 * 16:9 영상 아래 남는 하단 빈 공간 전용: 왼쪽에 현재 어플 심볼 포인트 배지를 두고 핵심 영단어 뜻을 잘림 없이 표시하는 바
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

    val fontScale by ThemeManager.fontScale.collectAsState()
    val wordCount = keyWords.size
    val totalCharLen = remember(keyWords) {
        keyWords.sumOf { it.word.length + it.meaning.length }
    }
    val bottomScale = fontScale.coerceIn(0.85f, 1.15f)
    val wordFontSize = if (isTwoRowMode) {
        ((if (wordCount > 10 || totalCharLen > 80) 12.5f else 13.5f) * bottomScale).sp
    } else {
        ((if (wordCount > 6 || totalCharLen > 48) 12.0f else if (wordCount > 3 || totalCharLen > 28) 13.0f else 14.5f) * bottomScale).sp
    }
    val meaningFontSize = if (isTwoRowMode) {
        ((if (wordCount > 10 || totalCharLen > 80) 12.0f else 13.0f) * bottomScale).sp
    } else {
        ((if (wordCount > 6 || totalCharLen > 48) 11.5f else if (wordCount > 3 || totalCharLen > 28) 12.5f else 14.0f) * bottomScale).sp
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // 좌측 포인트: 현재 어플(TapTalk) 심볼 아이콘 (중앙 정렬에 영향을 주지 않고 왼쪽 끝에 독립 배치)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_background),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "TapTalk 앱 심볼",
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.35f)
            )
        }

        // 화면 전체 기준 정중앙 정렬된 핵심/전체 영단어 뜻 목록
        // (Pocket Block 4:3: 1줄에 다 들어가면 상하 정중앙 1줄 표시, 1줄을 넘어갈 때만 자동으로 2줄 분배)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 38.dp, vertical = if (isTwoRowMode) 3.dp else 0.dp),
            contentAlignment = Alignment.Center
        ) {
            val availableWidthDp = maxWidth.value

            if (currentSubtitle != null && keyWords.isNotEmpty()) {
                if (isTwoRowMode) {
                    val oneLineWordSp = (14.5f * bottomScale)
                    val oneLineMeaningSp = (14.0f * bottomScale)

                    fun estimateItemWidthDp(
                        item: com.example.taptalk.model.WordDetail,
                        wSp: Float,
                        mSp: Float
                    ): Float {
                        val wordW = item.word.length * (wSp * 0.62f)
                        var meaningW = 0f
                        item.meaning.forEach { ch ->
                            meaningW += if (ch in '\uAC00'..'\uD7A3') mSp * 1.02f else mSp * 0.55f
                        }
                        return wordW + 3.5f + meaningW
                    }

                    val itemWidthsOneLine = remember(keyWords, oneLineWordSp, oneLineMeaningSp) {
                        keyWords.map { estimateItemWidthDp(it, oneLineWordSp, oneLineMeaningSp) }
                    }
                    val totalOneLineWidthDp = remember(itemWidthsOneLine) {
                        if (itemWidthsOneLine.isEmpty()) 0f
                        else itemWidthsOneLine.sum() + (itemWidthsOneLine.size - 1) * 27f
                    }

                    val needsTwoRows = keyWords.size > 1 && totalOneLineWidthDp > (availableWidthDp * 0.94f)

                    if (!needsTwoRows) {
                        // 1줄로 충분히 들어가는 경우: 상하 정중앙에 1줄로 깔끔하게 표시
                        VocabWordRow(
                            words = keyWords,
                            currentSubtitle = currentSubtitle,
                            wordFontSize = oneLineWordSp.sp,
                            meaningFontSize = oneLineMeaningSp.sp,
                            onWordClick = onWordClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // 1줄을 넘어갈 때만 윗줄/아랫줄 2줄로 균형 있게 자동 분배
                        val (firstRowWords, secondRowWords) = remember(keyWords, wordFontSize, meaningFontSize) {
                            val widths = keyWords.map { estimateItemWidthDp(it, wordFontSize.value, meaningFontSize.value) }
                            val totalW = widths.sum() + (widths.size - 1) * 27f
                            val halfW = totalW / 2f
                            var acc = 0f
                            var splitIdx = 1
                            for (i in 0 until keyWords.size - 1) {
                                acc += widths[i] + if (i > 0) 27f else 0f
                                splitIdx = i + 1
                                if (acc >= halfW) break
                            }
                            Pair(keyWords.take(splitIdx), keyWords.drop(splitIdx))
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            VocabWordRow(
                                words = firstRowWords,
                                currentSubtitle = currentSubtitle,
                                wordFontSize = wordFontSize,
                                meaningFontSize = meaningFontSize,
                                onWordClick = onWordClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            if (secondRowWords.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .padding(vertical = 1.dp),
                                    thickness = 0.5.dp,
                                    color = Color.White.copy(alpha = 0.12f)
                                )
                                VocabWordRow(
                                    words = secondRowWords,
                                    currentSubtitle = currentSubtitle,
                                    wordFontSize = wordFontSize,
                                    meaningFontSize = meaningFontSize,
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
                        wordFontSize = wordFontSize,
                        meaningFontSize = meaningFontSize,
                        onWordClick = onWordClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (keywordCountLimit == 0) {
                Text(
                    text = "핵심 단어 표시 OFF",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.35f),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 우측 하단 포인트: 사용자 이니셜 "Ck" 시그니처 심볼 (왼쪽 22dp 앱 심볼과 동일한 정사각형 크기 & 꽉 차는 글자 크기)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1E26))
                .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.65f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Ck",
                fontSize = 13.5.sp,
                lineHeight = 13.5.sp,
                letterSpacing = (-0.5).sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFFD54F)
            )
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
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            words.forEachIndexed { index, item ->
                if (index > 0) {
                    Text(
                        text = "｜",
                        fontSize = 11.0.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.28f)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onWordClick(item.word, currentSubtitle)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Text(
                        text = item.word,
                        fontSize = wordFontSize,
                        lineHeight = wordFontSize,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1
                    )
                    Text(
                        text = item.meaning,
                        fontSize = meaningFontSize,
                        lineHeight = meaningFontSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.95f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
