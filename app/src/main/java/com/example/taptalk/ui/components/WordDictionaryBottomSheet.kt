@file:Suppress("DEPRECATION")

package com.example.taptalk.ui.components

import android.app.Activity
import android.content.ContextWrapper
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.taptalk.data.TtsHelper
import android.view.Window
import android.view.WindowManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taptalk.controller.BindDialogGamepadKeys
import com.example.taptalk.data.WordDictionaryHelper
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import com.example.taptalk.ui.components.SentenceGrammarBottomSheet
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordDictionaryBottomSheet(
    wordDetail: WordDetail?,
    isLoading: Boolean,
    isSaved: Boolean,
    autoResumeOnClose: Boolean,
    onToggleAutoResume: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    onToggleSave: (WordDetail) -> Unit,
    contextSentence: String = "",
    contextTranslation: String = "",
    modifier: Modifier = Modifier
) {
    if (wordDetail == null) return

    val context = LocalContext.current
    var showSentenceGrammar by remember { mutableStateOf(false) }

    // 단어 사전이 열릴 때 원어민 TTS 자동 재생 (음소거 상태가 아닐 때만 재생)
    LaunchedEffect(wordDetail.word) {
        TtsHelper.init(context)
        kotlinx.coroutines.delay(200)
        TtsHelper.speak(wordDetail.word, context)
    }

    // TTS로 특정 문장 읽기
    fun playSentence(text: String) {
        if (TtsHelper.isMuted) {
            android.widget.Toast.makeText(context, "🔇 현재 음소거 상태입니다 (B 버튼으로 소리 켜기)", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        TtsHelper.speak(text, context)
    }

    // 원어민 발음 듣기 (TTS 직접 재생)
    fun playPronunciation() {
        if (TtsHelper.isMuted) {
            android.widget.Toast.makeText(context, "🔇 현재 음소거 상태입니다 (B 버튼으로 소리 켜기)", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        TtsHelper.speak(wordDetail.word, context)
    }

    // 다중 의미 및 품사 스타일 분리
    val meanings = remember(wordDetail) {
        if (wordDetail.meaningsList.isNotEmpty()) {
            wordDetail.meaningsList
        } else {
            WordDictionaryHelper.splitMeanings(wordDetail.meaning).ifEmpty { listOf(wordDetail.meaning) }
        }
    }
    val posColors = remember(wordDetail.partOfSpeech) {
        WordDictionaryHelper.getPartOfSpeechTheme(wordDetail.partOfSpeech)
    }
    val examples = remember(wordDetail, contextSentence) {
        val rich = WordDictionaryHelper.getRichExample(
            word = wordDetail.word,
            partOfSpeech = wordDetail.partOfSpeech,
            meaning = wordDetail.meaning,
            fallbackSentence = contextSentence
        )
        val list = mutableListOf(rich)
        wordDetail.examplesList.forEach { (en, ko) ->
            if (en.isNotBlank() && !en.equals(rich.first, ignoreCase = true) && ko.isNotBlank() && ko != "사전 예문") {
                list.add(Pair(en, ko))
            }
        }
        list.take(2)
    }
    val definitions = remember(wordDetail) {
        if (wordDetail.definitionsList.isNotEmpty()) {
            wordDetail.definitionsList
        } else if (wordDetail.definition.isNotBlank()) {
            listOf(wordDetail.definition)
        } else {
            emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 760.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(top = 6.dp, bottom = 2.dp)
                    .width(38.dp)
                    .height(4.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ) {}
        },
        modifier = modifier
    ) {
        val view = LocalView.current
        BindDialogGamepadKeys(
            onDismiss = onDismissRequest,
            customKeyHandler = { event ->
                // 단어 사전 창 안에서 A 버튼을 누르면 창을 닫지 않고 '내 단어장 저장/해제' 토글 동작 수행
                if (event.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A ||
                    event.keyCode == android.view.KeyEvent.KEYCODE_A
                ) {
                    onToggleSave(wordDetail)
                    true
                } else {
                    false
                }
            }
        )
        SideEffect {
            var parent = view.parent
            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    val w = parent.window
                    w.setFlags(
                        WindowManager.LayoutParams.FLAG_FULLSCREEN,
                        WindowManager.LayoutParams.FLAG_FULLSCREEN
                    )
                    WindowCompat.setDecorFitsSystemWindows(w, false)
                    val controller = WindowInsetsControllerCompat(w, w.decorView)
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    break
                }
                parent = parent.parent
            }
            val activity = (context as? Activity)
                ?: ((context as? ContextWrapper)?.baseContext as? Activity)
            activity?.window?.let { w ->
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        ) {
            // 상단 편의 옵션: 닫을 때 이어서 재생 여부 설정
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = if (autoResumeOnClose) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "닫을 때 비디오 이어서 재생",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = autoResumeOnClose,
                    onCheckedChange = onToggleAutoResume,
                    modifier = Modifier.height(22.dp)
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 1. [전자사전 헤더] 단어 표제어 & 품사 뱃지 & 발음기호 & 원어민 오디오/TTS 스피커 (4:3 최적화)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = wordDetail.word,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // 품사별 맞춤 컬러 뱃지
                        Surface(
                            color = posColors.bg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, posColors.border)
                        ) {
                            Text(
                                text = wordDetail.partOfSpeech,
                                color = posColors.text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }

                        // API 로딩 인디케이터
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // 발음 기호
                    if (wordDetail.pronunciation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = wordDetail.pronunciation,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // 발음 듣기 원형 버튼
                FilledIconButton(
                    onClick = { playPronunciation() },
                    modifier = Modifier.size(34.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "원어민 발음 듣기",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. [전자사전 핵심] 한국어 다중 의미 목록 (1., 2., 3...)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "한국어 뜻 (사전 정의)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    meanings.forEachIndexed { index, m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(posColors.bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = posColors.text
                                )
                            }
                            Text(
                                text = m,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 3. [전자사전 핵심] 사전 대표 예문 목록 (영어 + 한글 + TTS 재생)
            if (examples.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "사전 대표 예문 및 해석",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        examples.forEachIndexed { idx, pair ->
                            val (enEx, koEx) = pair
                            if (enEx.isNotBlank()) {
                                if (idx > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "\"$enEx\"",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 20.sp
                                        )
                                        if (koEx.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = koEx,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { playSentence(enEx) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "예문 발음 듣기",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. [영상 속 실제 대사 & 문맥] (사용자가 시청 중인 영상 자막)
            if (contextSentence.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    onClick = { showSentenceGrammar = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "영상 속 실제 대사 (탭하여 문법 확인)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = contextSentence,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )

                        if (contextTranslation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = contextTranslation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // 5. [영영사전 정의 (English Definitions)]
            if (definitions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "영영사전 풀이 (English Definitions)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        definitions.take(3).forEachIndexed { index, def ->
                            Text(
                                text = "${index + 1}. $def",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // 6. [유의어 & 반의어 (Synonyms & Antonyms)]
            if (wordDetail.synonyms.isNotEmpty() || wordDetail.antonyms.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        if (wordDetail.synonyms.isNotEmpty()) {
                            Text(
                                text = "유의어 (Synonyms)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                wordDetail.synonyms.forEach { syn ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = syn,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (wordDetail.synonyms.isNotEmpty() && wordDetail.antonyms.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (wordDetail.antonyms.isNotEmpty()) {
                            Text(
                                text = "반의어 (Antonyms)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                wordDetail.antonyms.forEach { ant ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = ant,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 7. '내 단어장에 저장' 메인 버튼 (4:3 최적화 컴팩트 44dp)
            Button(
                onClick = { onToggleSave(wordDetail) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = if (isSaved) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Check else Icons.Default.Bookmark,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSaved) "내 단어장에 저장됨" else "내 단어장에 저장",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showSentenceGrammar && contextSentence.isNotBlank()) {
        SentenceGrammarBottomSheet(
            subtitle = SubtitleItem(
                id = 0,
                startMs = 0L,
                endMs = 0L,
                text = contextSentence,
                translation = contextTranslation
            ),
            onDismissRequest = { showSentenceGrammar = false }
        )
    }
}

