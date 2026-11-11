@file:Suppress("DEPRECATION")

package com.example.taptalk.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taptalk.data.KoreanWordDictionary
import com.example.taptalk.data.WordDictionaryHelper
import com.example.taptalk.ui.components.BrightnessControl
import com.example.taptalk.ui.components.VolumeControl
import com.example.taptalk.ui.components.WordDictionaryBottomSheet
import com.example.taptalk.ui.components.SentenceGrammarBottomSheet
import com.example.taptalk.model.SavedWord
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import android.os.Environment
import android.widget.Toast
import androidx.compose.material.icons.filled.FileDownload
import java.io.File
import java.util.Locale

/**
 * 영상 자막 속 추출 단어 항목 모델
 */
data class VideoWordItem(
    val word: String,
    val cleanWord: String,
    val wordDetail: WordDetail,
    val sourceSentence: String,
    val sourceStartMs: Long,
    val count: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    savedWords: List<SavedWord>,
    videoSubtitles: List<SubtitleItem> = emptyList(),
    onDeleteWord: (SavedWord) -> Unit,
    onToggleSaveWord: (WordDetail, String, Long) -> Unit = { _, _, _ -> },
    onJumpToSentence: (Long) -> Unit,
    onBackToPlayer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tts: TextToSpeech? by remember { mutableStateOf(null) }

    // 상세 사전 바텀시트 상태 (단어 정보, 문맥 문장)
    var selectedWordForDetail by remember { mutableStateOf<Pair<WordDetail, String>?>(null) }
    var selectedSentenceForGrammar by remember { mutableStateOf<SubtitleItem?>(null) }

    // 0: 영상 전체 단어장, 1: 저장한 단어장
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var dictLoadedTrigger by remember { mutableStateOf(KoreanWordDictionary.isJsonLoaded) }

    LaunchedEffect(Unit) {
        while (!KoreanWordDictionary.isJsonLoaded) {
            kotlinx.coroutines.delay(100)
        }
        dictLoadedTrigger = true
    }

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

    fun playPronunciation(word: String, audioUrl: String = "") {
        if (audioUrl.isNotBlank()) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(audioUrl)
                    setOnPreparedListener { start() }
                    setOnCompletionListener { release() }
                    setOnErrorListener { _, _, _ ->
                        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
                        true
                    }
                    prepareAsync()
                }
            } catch (_: Exception) {
                tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
            }
        } else {
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    fun playSentence(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    // 현재 단어장 목록을 CSV 파일로 기기 다운로드 폴더에 내보내기
    fun exportVocabularyToFile(currentList: List<VideoWordItem>, currentSaved: List<SavedWord>) {
        try {
            val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadDir.exists()) downloadDir.mkdirs()

            val tabName = if (activeTab == 0) "영상중요단어" else "저장단어장"
            val timeTag = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(java.util.Date())
            val exportFile = File(downloadDir, "TapTalk_${tabName}_$timeTag.csv")

            exportFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                // UTF-8 BOM 삽입으로 엑셀 한글 깨짐 방지
                writer.write("\uFEFF")
                writer.write("단어,발음,품사,한국어 뜻,등장횟수,영상 속 대사 예문\n")

                if (activeTab == 0) {
                    currentList.forEach { item ->
                        val escapedWord = item.word.replace("\"", "\"\"")
                        val escapedPron = item.wordDetail.pronunciation.replace("\"", "\"\"")
                        val escapedPos = item.wordDetail.partOfSpeech.replace("\"", "\"\"")
                        val escapedMeaning = item.wordDetail.meaning.replace("\"", "\"\"").replace("\n", " ")
                        val escapedEx = item.sourceSentence.replace("\"", "\"\"").replace("\n", " ")
                        writer.write("\"$escapedWord\",\"$escapedPron\",\"$escapedPos\",\"$escapedMeaning\",${item.count},\"$escapedEx\"\n")
                    }
                } else {
                    currentSaved.forEach { item ->
                        val escapedWord = item.wordDetail.word.replace("\"", "\"\"")
                        val escapedPron = item.wordDetail.pronunciation.replace("\"", "\"\"")
                        val escapedPos = item.wordDetail.partOfSpeech.replace("\"", "\"\"")
                        val escapedMeaning = item.wordDetail.meaning.replace("\"", "\"\"").replace("\n", " ")
                        val escapedEx = item.sourceSentence.replace("\"", "\"\"").replace("\n", " ")
                        writer.write("\"$escapedWord\",\"$escapedPron\",\"$escapedPos\",\"$escapedMeaning\",1,\"$escapedEx\"\n")
                    }
                }
            }

            Toast.makeText(
                context,
                "📁 다운로드 폴더에 ${exportFile.name} (으)로 저장되었습니다!",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            Toast.makeText(context, "파일 저장 실패: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    // 플레이어 영상의 모든 자막 문장에서 단어들을 전체 정리 (중복 제거 및 빈도수 집계)
    val videoWords: List<VideoWordItem> = remember(videoSubtitles, dictLoadedTrigger) {
        val wordMap = mutableMapOf<String, MutableList<Pair<SubtitleItem, String>>>()

        videoSubtitles.forEach { sub ->
            val tokens = sub.text.replace(Regex("[\\r\\n\\t]+"), " ")
                .split(Regex("\\s+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            tokens.forEach { token ->
                val clean = token.lowercase().replace(Regex("[^a-zA-Z]"), "").trim()
                if (clean.length >= 2 || clean == "i" || clean == "a") {
                    val list = wordMap.getOrPut(clean) { mutableListOf() }
                    list.add(Pair(sub, token))
                }
            }
        }

        wordMap.map { (clean, occurrences) ->
            val firstSub = occurrences.first().first
            val originalDisplayToken = occurrences.first().second.replace(Regex("[^a-zA-Z]"), "").ifBlank { clean }

            // 1) 자막 내 이미 저장/파싱된 단어 정보 우선 참조
            val foundInSub = occurrences.firstNotNullOfOrNull { (sub, _) ->
                sub.words.find { it.word.equals(clean, ignoreCase = true) && it.meaning.isNotBlank() && !it.meaning.contains("조회") }
            }

            // 2) 내장 고품질 오프라인 한국어 사전 조회 및 전자사전 데이터 보강
            val detail = foundInSub ?: KoreanWordDictionary.lookup(clean) ?: WordDetail(
                word = if (clean == "i") "I" else originalDisplayToken,
                pronunciation = "/${clean}/",
                partOfSpeech = "단어",
                meaning = clean
            )
            val enrichedDetail = WordDictionaryHelper.enrichWordDetail(detail, firstSub.text)

            VideoWordItem(
                word = if (clean == "i") "I" else enrichedDetail.word.ifBlank { originalDisplayToken },
                cleanWord = clean,
                wordDetail = enrichedDetail,
                sourceSentence = firstSub.text,
                sourceStartMs = firstSub.startMs,
                count = occurrences.size
            )
        }.sortedWith(compareByDescending<VideoWordItem> { it.count }.thenBy { it.cleanWord })
    }

    // 검색 필터링된 영상 단어 목록
    val filteredVideoWords = remember(videoWords, searchQuery) {
        if (searchQuery.isBlank()) videoWords
        else {
            val q = searchQuery.trim().lowercase()
            videoWords.filter {
                it.cleanWord.contains(q) ||
                it.wordDetail.meaning.contains(q) ||
                it.sourceSentence.lowercase().contains(q)
            }
        }
    }

    // 검색 필터링된 저장 단어 목록
    val filteredSavedWords = remember(savedWords, searchQuery) {
        if (searchQuery.isBlank()) savedWords
        else {
            val q = searchQuery.trim().lowercase()
            savedWords.filter {
                it.wordDetail.word.lowercase().contains(q) ||
                it.wordDetail.meaning.contains(q) ||
                it.sourceSentence.lowercase().contains(q)
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. 최상단 타이틀 바
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onBackToPlayer,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowBack,
                                    contentDescription = "플레이어로 돌아가기",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "동영상 단어 총정리",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // 화면 밝기 조절
                            BrightnessControl()

                            // 미디어 볼륨 조절
                            VolumeControl()

                            // 파일로 저장(내보내기) 버튼
                            Surface(
                                onClick = {
                                    exportVocabularyToFile(filteredVideoWords, filteredSavedWords)
                                },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = "파일로 저장",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "파일로 저장",
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            // 전체 문장 및 단어 수 통계 뱃지
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (activeTab == 0) "${videoWords.size}개 어휘" else "${savedWords.size}개 저장",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // 2. 4:3 가로 디스플레이 최적화: 탭 전환 바 + 검색창 가로 1열 통합 (세로 50% 절약)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 좌측: 탭 전환 Pill 버튼 (영상 전체 단어 vs 저장한 단어)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(
                                    onClick = { activeTab = 0 },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (activeTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VideoLibrary,
                                            contentDescription = null,
                                            tint = if (activeTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "영상 단어 (${videoWords.size})",
                                            fontSize = 11.sp,
                                            fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium,
                                            color = if (activeTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { activeTab = 1 },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (activeTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = if (activeTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "저장 단어 (${savedWords.size})",
                                            fontSize = 11.sp,
                                            fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium,
                                            color = if (activeTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // 우측: 컴팩트 실시간 검색창
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.5.sp),
                            placeholder = {
                                Text(
                                    text = if (activeTab == 0) "단어 또는 한글 뜻 검색..." else "저장 단어 검색...",
                                    fontSize = 11.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "검색어 지우기",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        if (activeTab == 0) {
            // [탭 1] 영상 전체 단어장 목록
            if (filteredVideoWords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "검색 결과가 없습니다" else "영상 자막을 불러오는 중입니다",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "다른 단어나 한글 뜻으로 검색해 보세요."
                                else "동영상이 재생되면 나오는 모든 문장의 단어들이\n이곳에 사전식으로 자동 정리됩니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    items(filteredVideoWords, key = { it.cleanWord }) { item ->
                        val isSaved = savedWords.any { it.wordDetail.word.equals(item.cleanWord, ignoreCase = true) }

                        VideoWordCard(
                            item = item,
                            isSaved = isSaved,
                            onPlayAudio = { playPronunciation(item.word, item.wordDetail.audioUrl) },
                            onPlayExample = { playSentence(it) },
                            onToggleSave = {
                                onToggleSaveWord(item.wordDetail, item.sourceSentence, item.sourceStartMs)
                            },
                            onJumpToSentence = { onJumpToSentence(item.sourceStartMs) },
                            onCardClick = {
                                selectedWordForDetail = Pair(item.wordDetail, item.sourceSentence)
                            }
                        )
                    }
                }
            }
        } else {
            // [탭 2] 내가 저장한 단어장 목록
            if (filteredSavedWords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "검색된 단어가 없습니다" else "아직 저장된 단어가 없습니다",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "다른 단어로 검색해 보세요."
                                else "영상 전체 단어 탭에서 별표(★)를 누르거나\n자막 단어를 터치하여 단어를 저장해 보세요!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    items(filteredSavedWords, key = { it.id }) { item ->
                        VocabularyCard(
                            savedWord = item,
                            onPlayAudio = {
                                playPronunciation(item.wordDetail.word, item.wordDetail.audioUrl)
                            },
                            onPlayExample = { playSentence(it) },
                            onDelete = { onDeleteWord(item) },
                            onJumpToSentence = { onJumpToSentence(item.sourceStartMs) },
                            onCardClick = {
                                selectedWordForDetail = Pair(item.wordDetail, item.sourceSentence)
                            }
                        )
                    }
                }
            }
        }
    }

    // 단어 카드 터치 시 열리는 종합 상세 영한 사전 바텀시트
    if (selectedWordForDetail != null) {
        val (detail, sentence) = selectedWordForDetail!!
        WordDictionaryBottomSheet(
            wordDetail = detail,
            isLoading = false,
            isSaved = savedWords.any { it.wordDetail.word.equals(detail.word, ignoreCase = true) },
            autoResumeOnClose = false,
            onToggleAutoResume = {},
            onDismissRequest = { selectedWordForDetail = null },
            onToggleSave = { word ->
                onToggleSaveWord(word, sentence, 0L)
            },
            contextSentence = sentence,
            contextTranslation = com.example.taptalk.data.SampleData.translateSentenceToKorean(sentence)
        )
    }

    if (selectedSentenceForGrammar != null) {
        SentenceGrammarBottomSheet(
            subtitle = selectedSentenceForGrammar,
            onDismissRequest = { selectedSentenceForGrammar = null }
        )
    }
}

/**
 * 영상 전체 단어장용 카드 UI (풍부한 영한사전 스타일)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoWordCard(
    item: VideoWordItem,
    isSaved: Boolean,
    onPlayAudio: () -> Unit,
    onPlayExample: (String) -> Unit,
    onToggleSave: () -> Unit,
    onJumpToSentence: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meanings = remember(item.wordDetail.meaning) {
        WordDictionaryHelper.splitMeanings(item.wordDetail.meaning)
    }
    val (posBg, posFg) = remember(item.wordDetail.partOfSpeech) {
        WordDictionaryHelper.getPartOfSpeechColors(item.wordDetail.partOfSpeech)
    }
    val (exampleEn, exampleKo) = remember(item.word, item.wordDetail.meaning, item.sourceSentence) {
        WordDictionaryHelper.getRichExample(
            word = item.word,
            partOfSpeech = item.wordDetail.partOfSpeech,
            meaning = item.wordDetail.meaning,
            fallbackSentence = item.sourceSentence
        )
    }

    Card(
        onClick = onCardClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // 1. 상단 행: 단어 표제어, 품사 뱃지, 발음기호, 빈도수, 발음 재생 & 저장 버튼
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.word,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 품사별 특색 뱃지
                    Surface(
                        color = posBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.wordDetail.partOfSpeech,
                            color = posFg,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // 발음 기호
                    if (item.wordDetail.pronunciation.isNotBlank()) {
                        Text(
                            text = item.wordDetail.pronunciation,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 빈도수 뱃지
                    if (item.count > 1) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${item.count}회 등장",
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPlayAudio,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "원어민 발음",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isSaved) "저장 해제" else "단어장에 저장",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2. 다중 의미 (여러 가지 뜻 사전식 넘버링)
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                meanings.forEachIndexed { idx, meaningText ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
                            )
                        }

                        Text(
                            text = meaningText,
                            fontSize = 13.5.sp,
                            fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. 영영 정의 (Definition)
            if (item.wordDetail.definition.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = "📖 ${item.wordDetail.definition}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            // 4. 영어사전 대표 예문 박스
            if (exampleEn.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "사전 대표 예문",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = { onPlayExample(exampleEn) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "예문 발음 듣기",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Text(
                            text = exampleEn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        if (exampleKo.isNotBlank()) {
                            Text(
                                text = exampleKo,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            // 5. 영상 속 실제 자막 대사 (Context Sentence) & 점프 버튼
            if (item.sourceSentence.isNotBlank() && item.sourceSentence != exampleEn) {
                Surface(
                    onClick = onJumpToSentence,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "\"${item.sourceSentence}\"",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = formatTime(item.sourceStartMs),
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }

            // 6. 유의어 (Synonyms) 칩 목록
            if (item.wordDetail.synonyms.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "유의어: ",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    item.wordDetail.synonyms.take(4).forEach { syn ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = syn,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocabularyCard(
    savedWord: SavedWord,
    onPlayAudio: () -> Unit,
    onPlayExample: (String) -> Unit,
    onDelete: () -> Unit,
    onJumpToSentence: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meanings = remember(savedWord.wordDetail.meaning) {
        WordDictionaryHelper.splitMeanings(savedWord.wordDetail.meaning)
    }
    val (posBg, posFg) = remember(savedWord.wordDetail.partOfSpeech) {
        WordDictionaryHelper.getPartOfSpeechColors(savedWord.wordDetail.partOfSpeech)
    }
    val (exampleEn, exampleKo) = remember(savedWord.wordDetail.word, savedWord.wordDetail.meaning, savedWord.sourceSentence) {
        WordDictionaryHelper.getRichExample(
            word = savedWord.wordDetail.word,
            partOfSpeech = savedWord.wordDetail.partOfSpeech,
            meaning = savedWord.wordDetail.meaning,
            fallbackSentence = savedWord.sourceSentence
        )
    }

    Card(
        onClick = onCardClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // 1. 상단 행: 단어, 품사, 발음기호, 발음 듣기, 삭제 버튼
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = savedWord.wordDetail.word,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        color = posBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = savedWord.wordDetail.partOfSpeech,
                            color = posFg,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (savedWord.wordDetail.pronunciation.isNotBlank()) {
                        Text(
                            text = savedWord.wordDetail.pronunciation,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPlayAudio,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "원어민 발음",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "단어 삭제",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2. 다중 의미 (사전식 넘버링 목록)
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                meanings.forEachIndexed { idx, meaningText ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
                            )
                        }

                        Text(
                            text = meaningText,
                            fontSize = 13.5.sp,
                            fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. 영영 정의 (Definition)
            if (savedWord.wordDetail.definition.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = "📖 ${savedWord.wordDetail.definition}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            // 4. 영어사전 대표 예문 박스
            if (exampleEn.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "사전 대표 예문",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = { onPlayExample(exampleEn) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "예문 발음 듣기",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Text(
                            text = exampleEn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        if (exampleKo.isNotBlank()) {
                            Text(
                                text = exampleKo,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            // 5. 저장된 문맥 영상 대사 & 재생 점프
            if (savedWord.sourceSentence.isNotBlank() && savedWord.sourceSentence != exampleEn) {
                Surface(
                    onClick = onJumpToSentence,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "\"${savedWord.sourceSentence}\"",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = formatTime(savedWord.sourceStartMs),
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }

            // 6. 유의어 (Synonyms) 칩 목록
            if (savedWord.wordDetail.synonyms.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "유의어: ",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    savedWord.wordDetail.synonyms.take(4).forEach { syn ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = syn,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}
