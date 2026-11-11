@file:Suppress("DEPRECATION")

package com.example.taptalk.ui.components

import android.speech.tts.TextToSpeech
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import android.app.Activity
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.taptalk.controller.BindDialogGamepadKeys
import com.example.taptalk.data.GrammarHelper
import com.example.taptalk.model.BeginnerFaq
import com.example.taptalk.model.GrammarPoint
import com.example.taptalk.model.LegoBlock
import com.example.taptalk.model.PatternPractice
import com.example.taptalk.model.SentenceChunk
import com.example.taptalk.model.SentenceGrammar
import com.example.taptalk.model.SubtitleItem
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
private fun SetupImmersiveModeForDialog() {
    val view = LocalView.current
    val context = LocalContext.current

    fun applyImmersive(win: Window?) {
        win?.let { w ->
            w.setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
            )
            WindowCompat.setDecorFitsSystemWindows(w, false)
            val controller = WindowInsetsControllerCompat(w, w.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    SideEffect {
        var parent = view.parent
        var dialogWindow: Window? = null
        while (parent != null) {
            if (parent is DialogWindowProvider) {
                dialogWindow = parent.window
                break
            }
            parent = parent.parent
        }
        applyImmersive(dialogWindow)

        val activity = (context as? Activity)
            ?: ((context as? ContextWrapper)?.baseContext as? Activity)
        applyImmersive(activity?.window)
    }

    DisposableEffect(view) {
        var parent = view.parent
        var dialogWindow: Window? = null
        while (parent != null) {
            if (parent is DialogWindowProvider) {
                dialogWindow = parent.window
                break
            }
            parent = parent.parent
        }
        applyImmersive(dialogWindow)

        val activity = (context as? Activity)
            ?: ((context as? ContextWrapper)?.baseContext as? Activity)
        applyImmersive(activity?.window)

        onDispose {
            applyImmersive(activity?.window)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SentenceGrammarBottomSheet(
    subtitle: SubtitleItem?,
    onDismissRequest: () -> Unit,
    scrollTrigger: Long = 0L,
    scrollAmount: Float = 0f,
    modifier: Modifier = Modifier
) {
    if (subtitle == null) return

    val context = LocalContext.current
    var tts: TextToSpeech? by remember { mutableStateOf(null) }

    DisposableEffect(context) {
        val ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
        tts = ttsInstance

        onDispose {
            ttsInstance.stop()
            ttsInstance.shutdown()
        }
    }

    fun playSentence(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    val grammar = remember(subtitle.id, subtitle.text) {
        GrammarHelper.getGrammarExplanation(subtitle)
    }

    // 0: 🐣 1초 레고 해설, 1: 🎓 1~5형식 구문 분석
    var modeIndex by remember { mutableIntStateOf(0) }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(scrollTrigger) {
        if (scrollTrigger > 0L && scrollAmount != 0f) {
            scrollState.animateScrollBy(scrollAmount)
        }
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 760.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = Color(0xFF11131E),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 2.dp)
                    .width(38.dp)
                    .height(4.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ) {}
        },
        modifier = modifier
    ) {
        // Dialog Window 및 Activity Window의 상단 상태바(시간, 배터리 등) 완벽 숨김
        SetupImmersiveModeForDialog()
        BindDialogGamepadKeys(
            onDismiss = onDismissRequest,
            toggleCloseKeyCodes = setOf(
                android.view.KeyEvent.KEYCODE_BUTTON_A,
                android.view.KeyEvent.KEYCODE_A
            ),
            customKeyHandler = { event ->
                when (event.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                        coroutineScope.launch { scrollState.animateScrollBy(-300f) }
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                        coroutineScope.launch { scrollState.animateScrollBy(300f) }
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                        modeIndex = 0
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        modeIndex = 1
                        true
                    }
                    else -> false
                }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.DirectionUp -> {
                                coroutineScope.launch {
                                    scrollState.animateScrollBy(-300f)
                                }
                                true
                            }
                            Key.DirectionDown -> {
                                coroutineScope.launch {
                                    scrollState.animateScrollBy(300f)
                                }
                                true
                            }
                            Key.DirectionLeft -> {
                                modeIndex = 0
                                true
                            }
                            Key.DirectionRight -> {
                                modeIndex = 1
                                true
                            }
                            Key.ButtonA,
                            Key.A -> {
                                onDismissRequest()
                                true
                            }
                            Key.ButtonB,
                            Key.Escape,
                            Key.Back -> {
                                onDismissRequest()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState)
        ) {
            // ═══════════════════════════════════════
            // 헤더 영역 (심플 & 정갈)
            // ═══════════════════════════════════════
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF3F51B5).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color(0xFF5C6BC0).copy(alpha = 0.6f)),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF90CAF9),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = "🐣 초등학생도 3초 만에 이해하는 쉬운 문장 풀이",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "어려운 문법 용어 없이 앞에서부터 레고처럼 쉽게 조립해요!",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFA0A0C0)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color(0xFF222638),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "A: 닫기",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF82B1FF),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "닫기",
                            tint = Color(0xFFD0D0E0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // ═══════════════════════════════════════
            // 모드 선택 탭 (🐣 1초 레고 해설 vs 🎓 1~5형식 구문 분석)
            // ═══════════════════════════════════════
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1B1E2E))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { modeIndex = 0 },
                    shape = RoundedCornerShape(6.dp),
                    color = if (modeIndex == 0) Color(0xFF3949AB) else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "🐣 1초 레고 해설",
                        fontSize = 12.5.sp,
                        fontWeight = if (modeIndex == 0) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (modeIndex == 0) Color.White else Color(0xFFA0A0C0),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Surface(
                    onClick = { modeIndex = 1 },
                    shape = RoundedCornerShape(6.dp),
                    color = if (modeIndex == 1) Color(0xFF3949AB) else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "🎓 1~5형식 구문 분석",
                        fontSize = 12.5.sp,
                        fontWeight = if (modeIndex == 1) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (modeIndex == 1) Color.White else Color(0xFFA0A0C0),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ═══════════════════════════════════════
            // 1. 현재 문장 Hero 카드 (원문 + 한글 해석 + 듣기 버튼)
            // ═══════════════════════════════════════
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF182035)
                ),
                border = BorderStroke(1.dp, Color(0xFF3949AB).copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = subtitle.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 20.sp,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        FilledTonalIconButton(
                            onClick = { playSentence(subtitle.text) },
                            modifier = Modifier.size(28.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color(0xFF3949AB).copy(alpha = 0.45f),
                                contentColor = Color(0xFF90CAF9)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "문장 전체 듣기",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = subtitle.translation,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF80D8FF),
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ═══════════════════════════════════════
            // 2. 💡 3초 핵심 요약 & 스피킹 치트키 배너
            // ═══════════════════════════════════════
            val rawSummary = grammar.easySummary.ifBlank {
                "『${grammar.patternSummary}』"
            }.removePrefix("💡").trim()
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(9.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF241C10)
                ),
                border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "💡 $rawSummary",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFE082),
                        lineHeight = 17.sp
                    )

                    if (grammar.speakingCheatKey.isNotBlank()) {
                        Text(
                            text = grammar.speakingCheatKey,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFD54F),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ═══════════════════════════════════════
            // 3. 모드별 컨텐츠
            // ═══════════════════════════════════════
            if (modeIndex == 0) {
                // [🐣 1초 레고 해설 모드]

                // ───────────────────────────────────────
                // 1. 한 조각씩 끊어 읽기 & 친절한 풀이
                // ───────────────────────────────────────
                SectionHeader(icon = Icons.Default.ViewKanban, title = "1. 앞에서부터 순서대로 끊어 읽기 🧩")
                EasyBlockList(
                    chunks = grammar.chunks,
                    onPlayChunk = { playSentence(it) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // ───────────────────────────────────────
                // 2. 비주얼 레고 블록 조립 공식
                // ───────────────────────────────────────
                SectionHeader(icon = Icons.Default.ViewModule, title = "2. 한눈에 보는 레고 블록 순서 🧱")
                LegoBlocksSection(
                    legoBlocks = grammar.legoBlocks,
                    formula = grammar.easyFormula,
                    skeleton = grammar.coreSkeleton,
                    onPlayChunk = { playSentence(it) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // ───────────────────────────────────────
                // 3. 꼭 알아두면 좋은 알짜 표현 & 궁금증 해결
                // ───────────────────────────────────────
                SectionHeader(icon = Icons.Default.Lightbulb, title = "3. 꼭 알아두면 좋은 알짜 표현 & 쉬운 설명 💡")
                NativeMindsetAndFaqSection(
                    nativeMindset = grammar.nativeMindset,
                    englishOrderFlow = grammar.englishOrderFlow,
                    points = grammar.points,
                    faqs = grammar.beginnerFaqs
                )

                Spacer(modifier = Modifier.height(12.dp))

                // ───────────────────────────────────────
                // 4. 단어만 쏙 갈아끼우는 스피킹 연습
                // ───────────────────────────────────────
                if (grammar.patternPractices.isNotEmpty()) {
                    SectionHeader(icon = Icons.Default.RecordVoiceOver, title = "4. 단어만 바꿔서 나도 말해보기 🗣️")
                    PatternPracticeSection(
                        practices = grammar.patternPractices,
                        onPlayText = { playSentence(it) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            } else {
                // [🎓 정통 문법 분석 모드]
                SectionHeader(icon = Icons.Default.AccountTree, title = "문장 5형식 및 구조 판별")
                FormalPatternCard(grammar = grammar)

                Spacer(modifier = Modifier.height(10.dp))

                SectionHeader(icon = Icons.Default.FormatListBulleted, title = "성분별 정밀 분석 (S·V·O·C·M)")
                FormalChunkList(
                    chunks = grammar.chunks,
                    onPlayChunk = { playSentence(it) }
                )

                if (grammar.points.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(icon = Icons.Default.AutoAwesome, title = "핵심 영문법 상세 해설")
                    FormalPointsSection(points = grammar.points)
                }
            }

            // 하단 닫기 안내
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF161824),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = Color(0xFF90CAF9),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "게임패드 [A] 또는 [B] 버튼으로 언제든 닫을 수 있습니다.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFA0A0C0)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF64B5F6),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
    }
}

/**
 * 🧱 비주얼 레고 블록 조립 컴포넌트
 */
@Composable
private fun LegoBlocksSection(
    legoBlocks: List<LegoBlock>,
    formula: String,
    skeleton: String,
    onPlayChunk: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151826)
        ),
        border = BorderStroke(0.8.dp, Color(0xFF3F51B5).copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // (1) 가로 스크롤 레고 블록 (컴팩트 & 탭 가능)
            if (legoBlocks.isNotEmpty()) {
                val blockScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(blockScroll),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    legoBlocks.forEachIndexed { idx, block ->
                        LegoBlockCard(block = block, onPlay = { onPlayChunk(block.english) })

                        if (idx < legoBlocks.size - 1) {
                            Text(
                                text = "➔",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64B5F6)
                            )
                        }
                    }
                }
            }

            // (2) 뼈대 한 줄 요약
            if (skeleton.isNotBlank()) {
                Surface(
                    color = Color(0xFF283593).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "뼈대:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF90CAF9)
                        )
                        Text(
                            text = skeleton,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegoBlockCard(
    block: LegoBlock,
    onPlay: () -> Unit
) {
    val (bgColor, borderColor, textColor) = when (block.colorType) {
        "blue" -> Triple(Color(0xFF19263E), Color(0xFF64B5F6), Color(0xFF90CAF9))
        "red" -> Triple(Color(0xFF381920), Color(0xFFFF6E6E), Color(0xFFFF8A80))
        "green" -> Triple(Color(0xFF183828), Color(0xFF69F0AE), Color(0xFFA7F3D0))
        "purple" -> Triple(Color(0xFF32193D), Color(0xFFE040FB), Color(0xFFEA80FC))
        "yellow" -> Triple(Color(0xFF383018), Color(0xFFFFD54F), Color(0xFFFFE082))
        else -> Triple(Color(0xFF183238), Color(0xFF80DEEA), Color(0xFFB2EBF2))
    }

    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = Modifier.widthIn(min = 90.dp, max = 160.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(text = block.emoji, fontSize = 11.sp)
                Text(
                    text = block.roleLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }

            Text(
                text = block.english,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                lineHeight = 17.sp
            )

            Text(
                text = block.korean,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = textColor.copy(alpha = 0.95f),
                lineHeight = 15.sp
            )
        }
    }
}

/**
 * 🧩 쉬운 블록 리스트 (직독직해 & 단어 팁)
 */
@Composable
private fun EasyBlockList(
    chunks: List<SentenceChunk>,
    onPlayChunk: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chunks.forEachIndexed { index, chunk ->
            val roleLabel = chunk.easyRole.ifBlank { chunk.role }
            Card(
                onClick = { onPlayChunk(chunk.chunk) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF171A27)
                ),
                border = BorderStroke(0.8.dp, getRoleColor(chunk.role).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = getRoleColor(chunk.role).copy(alpha = 0.2f),
                                border = BorderStroke(0.8.dp, getRoleColor(chunk.role)),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = roleLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = getRoleColor(chunk.role),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                                )
                            }
                            Text(
                                text = chunk.chunk,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "듣기",
                            tint = Color(0xFF90CAF9),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(text = "👉", fontSize = 12.sp)
                        Text(
                            text = chunk.meaning,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF80D8FF),
                            lineHeight = 18.sp
                        )
                    }

                    // 단어 팁 칩 (품사 + 뜻 + 힌트)
                    if (chunk.wordTips.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            chunk.wordTips.forEach { tip ->
                                Surface(
                                    color = Color(0xFF202436),
                                    shape = RoundedCornerShape(5.dp),
                                    border = BorderStroke(0.6.dp, Color(0xFF64B5F6).copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (tip.pos.isNotBlank()) {
                                             Surface(
                                                color = Color(0xFF3949AB).copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(3.dp)
                                            ) {
                                                Text(
                                                    text = tip.pos,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF90CAF9),
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${tip.word}: ${tip.meaning}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFFD54F)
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
}

/**
 * 💡 원어민 어순 비결 & 족집게 Q&A 통합 섹션
 */
@Composable
private fun NativeMindsetAndFaqSection(
    nativeMindset: String,
    englishOrderFlow: String,
    points: List<GrammarPoint>,
    faqs: List<BeginnerFaq>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF161C2C)
        ),
        border = BorderStroke(0.8.dp, Color(0xFF5C6BC0).copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // (1) 원어민 생각의 순서 흐름
            if (englishOrderFlow.isNotBlank() || nativeMindset.isNotBlank()) {
                Surface(
                    color = Color(0xFF20273D),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (englishOrderFlow.isNotBlank()) {
                            Text(
                                text = "🇺🇸 영어 어순: $englishOrderFlow",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF90CAF9)
                            )
                        }
                        if (nativeMindset.isNotBlank()) {
                            Text(
                                text = nativeMindset,
                                fontSize = 12.sp,
                                color = Color(0xFFD0D0E8),
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            // (2) 핵심 문법 포인트 / FAQ 1~2개
            points.take(2).forEach { point ->
                EasyPointCard(point = point)
            }

            faqs.take(1).forEach { faq ->
                Surface(
                    color = Color(0xFF1B2132),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, Color(0xFF64B5F6).copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "Q. ${faq.question}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "👉 ${faq.answer}",
                            fontSize = 12.sp,
                            color = Color(0xFFE0E0F0),
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EasyPointCard(point: GrammarPoint) {
    Surface(
        color = Color(0xFF1D1B2A),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.7.dp, Color(0xFFFF6E6E).copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "Q. ${point.title}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            val explanationText = point.easyExplanation.ifBlank { point.explanation }
            Text(
                text = "👉 $explanationText",
                fontSize = 12.sp,
                color = Color(0xFFE8F5E9),
                lineHeight = 17.sp
            )
        }
    }
}

/**
 * 🗣️ 단어 갈아끼우기 패턴 연습 섹션
 */
@Composable
private fun PatternPracticeSection(
    practices: List<PatternPractice>,
    onPlayText: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        practices.forEach { practice ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1F182C)
                ),
                border = BorderStroke(0.8.dp, Color(0xFFAB47BC).copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color(0xFFAB47BC),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "패턴 틀",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = practice.patternMeaning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE1BEE7)
                        )
                    }

                    Text(
                        text = practice.template,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )

                    // 변형 예문 3개
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        practice.variations.forEach { variation ->
                            Surface(
                                onClick = { onPlayText(variation.english) },
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF161220),
                                border = BorderStroke(0.5.dp, Color(0xFFAB47BC).copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = variation.english,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = variation.korean,
                                            fontSize = 11.5.sp,
                                            color = Color(0xFFCE93D8)
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "듣기",
                                        tint = Color(0xFFCE93D8),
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

/**
 * 🎓 정통 1~5형식 카드
 */
@Composable
private fun FormalPatternCard(grammar: SentenceGrammar) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1E2E)
        ),
        border = BorderStroke(0.8.dp, Color(0xFF5C6BC0).copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFF3949AB),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = grammar.sentencePattern,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                    )
                }

                Surface(
                    color = Color(0xFF283593).copy(alpha = 0.5f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = grammar.sentenceType,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF90CAF9),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                    )
                }
            }

            Text(
                text = grammar.patternSummary,
                fontSize = 12.5.sp,
                color = Color(0xFFE0E0F0),
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * 🎓 정통 성분 리스트 (S, V, O, C, M)
 */
@Composable
private fun FormalChunkList(
    chunks: List<SentenceChunk>,
    onPlayChunk: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chunks.forEachIndexed { index, chunk ->
            Card(
                onClick = { onPlayChunk(chunk.chunk) },
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1A1E2E)
                ),
                border = BorderStroke(0.8.dp, getRoleColor(chunk.role).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = getRoleColor(chunk.role).copy(alpha = 0.2f),
                                border = BorderStroke(0.8.dp, getRoleColor(chunk.role)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = chunk.role,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = getRoleColor(chunk.role),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = chunk.chunk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "듣기",
                            tint = Color(0xFF90CAF9),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "👉 ${chunk.meaning}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF80D8FF)
                    )
                }
            }
        }
    }
}

/**
 * 🎓 정통 학술 문법 포인트
 */
@Composable
private fun FormalPointsSection(points: List<GrammarPoint>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        points.forEach { point ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1A1E2E)
                ),
                border = BorderStroke(0.6.dp, Color(0xFF5C6BC0).copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Text(
                        text = point.title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = point.explanation,
                        fontSize = 12.sp,
                        color = Color(0xFFE0E0F0),
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun getRoleColor(role: String): Color {
    return when {
        role.contains("주어", ignoreCase = true) || role.contains("(S)", ignoreCase = true) || role.contains("인사", ignoreCase = true) || role.contains("주인공") -> Color(0xFF64B5F6)
        role.contains("동사", ignoreCase = true) || role.contains("(V)", ignoreCase = true) || role.contains("행동") || role.contains("했다") -> Color(0xFFFF6E6E)
        role.contains("목적어", ignoreCase = true) || role.contains("(O)", ignoreCase = true) || role.contains("대상") || role.contains("하려고") -> Color(0xFF69F0AE)
        role.contains("보어", ignoreCase = true) || role.contains("(C)", ignoreCase = true) || role.contains("상태") -> Color(0xFFE040FB)
        role.contains("장소") || role.contains("시간") || role.contains("수식어") || role.contains("(M)") || role.contains("방법") -> Color(0xFFFFD54F)
        role.contains("왜냐하면") || role.contains("접속사") || role.contains("조건") -> Color(0xFF82B1FF)
        else -> Color(0xFF80DEEA)
    }
}
