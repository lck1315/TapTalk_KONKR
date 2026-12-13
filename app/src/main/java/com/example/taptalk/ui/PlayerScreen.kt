@file:Suppress("DEPRECATION")
@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.taptalk.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.AudioAttributes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.taptalk.audio.VoiceGainAudioProcessor
import android.speech.tts.TextToSpeech
import android.content.Context
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import java.util.Locale
import com.example.taptalk.data.SampleData
import com.example.taptalk.data.VideoChannel
import com.example.taptalk.data.VocabularyRepository
import com.example.taptalk.data.LastPlaybackManager
import com.example.taptalk.model.SavedWord
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import com.example.taptalk.service.DictionaryApiService
import com.example.taptalk.service.VideoDownloadManager
import com.example.taptalk.ui.components.SubtitleSection
import com.example.taptalk.ui.components.VideoPlayerView
import com.example.taptalk.ui.components.WordDictionaryBottomSheet
import com.example.taptalk.ui.components.SentenceGrammarBottomSheet
import com.example.taptalk.ui.components.VideoSourceDialog
import com.example.taptalk.ui.components.VideoBrowserScreen
import com.example.taptalk.IncomingVideoManager
import androidx.compose.material.icons.filled.Bluetooth
import com.example.taptalk.ui.components.M5StickTransferDialog
import com.example.taptalk.ui.components.BrightnessControl
import com.example.taptalk.ui.components.VolumeControl
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.filled.Tv
import androidx.compose.foundation.border
import com.example.taptalk.ui.theme.ThemeManager
import com.example.taptalk.ui.theme.AppTheme
import com.example.taptalk.ui.components.FullSettingsDialog
import com.example.taptalk.ui.components.BottomKeyVocabularyStrip
import com.example.taptalk.data.AppSettingsManager
import com.example.taptalk.data.TtsHelper
import com.example.taptalk.controller.BindDialogGamepadKeys
import com.example.taptalk.controller.GamepadAction
import com.example.taptalk.controller.GamepadEventManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vocabRepo = remember { VocabularyRepository(context) }
    val downloadManager = remember { VideoDownloadManager(context) }

    val lastPlayback = remember { LastPlaybackManager.getLastPlayback(context) }
    val initialChannel = remember {
        if (lastPlayback != null) {
            val safeUrl = com.example.taptalk.data.VideoPathResolver.resolveSafePlaybackUri(context, lastPlayback.videoUrl).toString()
            SampleData.videoChannels.find { it.id == lastPlayback.channelId || it.videoUrl == lastPlayback.videoUrl }
                ?: VideoChannel(
                    id = lastPlayback.channelId.ifBlank { "last_${System.currentTimeMillis()}" },
                    title = lastPlayback.channelTitle,
                    description = lastPlayback.channelDescription,
                    videoUrl = safeUrl,
                    category = lastPlayback.channelCategory,
                    badge = lastPlayback.channelBadge,
                    durationText = "이어서 재생",
                    subtitles = SampleData.sampleSubtitles
                )
        } else {
            SampleData.videoChannels.first()
        }
    }
    val initialUrl = remember { initialChannel.videoUrl }

    var currentChannel by remember { mutableStateOf(initialChannel) }
    var currentVideoUrl by remember { mutableStateOf(initialUrl) }
    val downloadingProgressMap = remember { mutableStateMapOf<String, Float>() }
    val downloadedUrls = remember {
        mutableStateListOf<String>().apply {
            SampleData.videoChannels.forEach { ch ->
                if (ch.videoUrl.startsWith("asset:///") || downloadManager.isDownloaded(ch.videoUrl)) {
                    add(ch.videoUrl)
                }
            }
        }
    }
    var isCurrentVideoDownloaded by remember { mutableStateOf(downloadManager.isDownloaded(currentVideoUrl)) }
    var showVideoSourceDialog by remember { mutableStateOf(false) }
    var showVideoBrowser by remember { mutableStateOf(false) }
    var browserSelectedUrl by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    val currentTheme by ThemeManager.currentTheme.collectAsState()
    var isSideBySideMode by remember { mutableStateOf(false) }
    var is4By3DeviceFrameSimulation by remember { mutableStateOf(false) }

    var externalSubtitles by remember { mutableStateOf<List<SubtitleItem>>(emptyList()) }
    var gamepadOsdMessage by remember { mutableStateOf<String?>(null) }

    // 비디오 재생 시 유튜브 자막(TimedText) 자동 추출 또는 동일 디렉토리/스토리지의 .srt 자막 탐색 및 로드
    LaunchedEffect(currentVideoUrl) {
        externalSubtitles = emptyList()

        val ytVideoId = com.example.taptalk.service.YouTubeCaptionService.extractVideoId(currentVideoUrl)
        if (ytVideoId != null) {
            val ytSubtitles = com.example.taptalk.service.YouTubeCaptionService.fetchCaptionsForVideo(ytVideoId)
            if (ytSubtitles.isNotEmpty()) {
                externalSubtitles = ytSubtitles
                gamepadOsdMessage = "유튜브 공식 자막 동기화 완료 (${ytSubtitles.size}문장)"
                return@LaunchedEffect
            }
        }

        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                var foundSrt: java.io.File? = null
                var resolvedPath: String? = com.example.taptalk.data.VideoPathResolver.resolveToFilePath(context, currentVideoUrl)
                if (resolvedPath == null) {
                    val decodedUrl = android.net.Uri.decode(currentVideoUrl)
                    if (decodedUrl.contains("document/")) {
                        val docPart = decodedUrl.substringAfter("document/")
                        if (docPart.contains(":")) {
                            val colonIdx = docPart.indexOf(":")
                            val storageId = docPart.substring(0, colonIdx)
                            val subPath = docPart.substring(colonIdx + 1)
                            resolvedPath = if (storageId.equals("primary", ignoreCase = true)) {
                                "/storage/emulated/0/$subPath"
                            } else {
                                "/storage/$storageId/$subPath"
                            }
                        }
                    } else if (currentVideoUrl.startsWith("/") || currentVideoUrl.startsWith("file://")) {
                        resolvedPath = currentVideoUrl.removePrefix("file://")
                    }
                }

                if (resolvedPath != null) {
                    val videoFile = java.io.File(resolvedPath)
                    val baseName = videoFile.nameWithoutExtension
                    val parent = videoFile.parentFile
                    if (parent != null) {
                        val cand1 = java.io.File(parent, "$baseName.srt")
                        val cand2 = java.io.File(parent, "$baseName.vtt")
                        if (cand1.exists()) foundSrt = cand1
                        else if (cand2.exists()) foundSrt = cand2
                    }
                }

                if (foundSrt == null) {
                    val dcimDir = java.io.File("/storage/6333-3663/DCIM")
                    if (dcimDir.exists()) {
                        val matching = dcimDir.listFiles { f -> f.extension.equals("srt", ignoreCase = true) }
                        if (!matching.isNullOrEmpty()) {
                            foundSrt = matching.first()
                        }
                    }
                }

                if (foundSrt == null) {
                    val dlDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                    if (dlDir != null && dlDir.exists()) {
                        val matching = dlDir.listFiles { f -> f.extension.equals("srt", ignoreCase = true) }
                        if (!matching.isNullOrEmpty()) {
                            foundSrt = matching.first()
                        }
                    }
                }

                if (foundSrt != null && foundSrt.exists()) {
                    val parsed = com.example.taptalk.data.SrtParser.parseFile(foundSrt)
                    if (parsed.isNotEmpty()) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            externalSubtitles = parsed
                            gamepadOsdMessage = "자막 동기화 완료 (${parsed.size}문장)"
                        }
                    }
                } else {
                    // 외부 SRT가 없을 때 MKV, MP4 등 미디어 파일 내장 전체 자막 추출 시도
                    val embedded = com.example.taptalk.data.EmbeddedSubtitleExtractor.extractSubtitles(
                        resolvedPath ?: currentVideoUrl,
                        context
                    )
                    if (embedded.isNotEmpty()) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            externalSubtitles = embedded
                            gamepadOsdMessage = "동영상 내장 전체 자막 추출 완료 (${embedded.size}문장)"
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    val activeSubtitles = remember(currentChannel, externalSubtitles) {
        if (externalSubtitles.isNotEmpty()) {
            externalSubtitles
        } else if (currentChannel.id.startsWith("sdcard") || currentChannel.id.startsWith("incoming")) {
            emptyList()
        } else {
            currentChannel.subtitles.ifEmpty { SampleData.sampleSubtitles }
        }
    }

    // TTS (Text-To-Speech) 원어민 음성 엔진 초기화
    var tts: TextToSpeech? by remember { mutableStateOf(null) }
    DisposableEffect(context) {
        var ttsInst: TextToSpeech? = null
        ttsInst = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInst?.language = Locale.US
            }
        }
        tts = ttsInst
        onDispose {
            ttsInst.stop()
            ttsInst.shutdown()
        }
    }

    // PCM 레벨에서 직접 +7dB 음성 게인을 증폭하여 시스템 볼륨을 건드리지 않고도 기본 사운드를 시원하게 출력
    val voiceGainProcessor = remember { VoiceGainAudioProcessor(gainFactor = 2.2f) }

    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }

    fun applyLoudnessBoost(sessionId: Int) {
        if (sessionId <= 0 || sessionId == C.AUDIO_SESSION_ID_UNSET) return
        try {
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                setTargetGain(1000) // 하드웨어 DSP 지원 기기용 추가 부스트
                enabled = true
            }
        } catch (_: Exception) {}
    }

    val audioAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }

    val renderersFactory = remember {
        object : DefaultRenderersFactory(context) {
            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink? {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(voiceGainProcessor))
                    .build()
            }
        }.apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            setEnableDecoderFallback(true)
        }
    }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguage("eng")
                    .setPreferredTextLanguage("eng")
                    .setSelectUndeterminedTextLanguage(true)
            )
        }
    }

    // 앱 시작 시 자동 재생 여부 설정 (기본값: false - 바로 시작하지 않고 일시정지 대기)
    var isAutoPlayOnStart by remember { mutableStateOf(LastPlaybackManager.isAutoPlayOnStart(context)) }

    // ExoPlayer 인스턴스 초기화 (소프트웨어 디코더 폴백 및 멀티 트랙 셀렉터 적용)
    val player = remember {
        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .build().apply {
                setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
                volume = 1.0f

                val resumePos = lastPlayback?.positionMs ?: 0L
                val initialUri = if (initialUrl.startsWith("content://") || initialUrl.startsWith("file://") || initialUrl.startsWith("/")) {
                    com.example.taptalk.data.VideoPathResolver.resolveSafePlaybackUri(context, initialUrl)
                } else {
                    Uri.parse(downloadManager.resolvePlaybackUri(initialUrl))
                }
                val mediaItem = MediaItem.fromUri(initialUri)
                if (resumePos > 0L) {
                    setMediaItem(mediaItem, resumePos)
                } else {
                    setMediaItem(mediaItem)
                }
                prepare()
                playWhenReady = LastPlaybackManager.isAutoPlayOnStart(context)
            }
    }

    // 하단 탭 상태 (0: 플레이어, 1: 단어장)
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // SD카드 / 로컬 영상 파일 선택을 위한 시스템 SAF Document Picker
    val sdCardVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    selectedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Ignore if permission persists are not applicable
            }

            var fileName = "SD카드 동영상"
            try {
                context.contentResolver.query(selectedUri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            val safeLocalPath = com.example.taptalk.data.VideoPathResolver.resolveToFilePath(context, selectedUri.toString())
            val uriString = if (safeLocalPath != null) {
                Uri.fromFile(java.io.File(safeLocalPath)).toString()
            } else {
                selectedUri.toString()
            }
            val playUri = if (safeLocalPath != null) Uri.fromFile(java.io.File(safeLocalPath)) else selectedUri

            val sdCardChannel = VideoChannel(
                id = "sd_card_${System.currentTimeMillis()}",
                title = "💾 $fileName",
                description = "SD카드 영상 재생 중 (실시간 회화 자막 & 번역 연결)",
                videoUrl = uriString,
                category = "SD카드/로컬",
                badge = "💾 SD카드",
                durationText = "재생 중",
                subtitles = SampleData.sampleSubtitles
            )

            currentChannel = sdCardChannel
            currentVideoUrl = uriString
            LastPlaybackManager.savePlayback(context, sdCardChannel, uriString, 0L)

            player.setMediaItem(MediaItem.fromUri(playUri))
            player.prepare()
            player.play()

            showVideoSourceDialog = false
            selectedTabIndex = 0
            gamepadOsdMessage = "SD카드 영상 연결 완료: $fileName"
        }
    }

    // 외부 파일 매니저에서 MKV, MP4, AVI 동영상 파일 직접 열기 감지
    val incomingUri by IncomingVideoManager.incomingVideoUri.collectAsState()
    LaunchedEffect(incomingUri) {
        incomingUri?.let { selectedUri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    selectedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Ignore
            }

            var fileName = "열린 동영상 파일"
            try {
                context.contentResolver.query(selectedUri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            val safeLocalPath = com.example.taptalk.data.VideoPathResolver.resolveToFilePath(context, selectedUri.toString())
            val uriString = if (safeLocalPath != null) {
                Uri.fromFile(java.io.File(safeLocalPath)).toString()
            } else {
                selectedUri.toString()
            }
            val playUri = if (safeLocalPath != null) Uri.fromFile(java.io.File(safeLocalPath)) else selectedUri

            val sdCardChannel = VideoChannel(
                id = "incoming_${System.currentTimeMillis()}",
                title = "💾 $fileName",
                description = "열린 동영상 파일 재생 중 (MKV, MP4, AVI 등 자막 번역 연결)",
                videoUrl = uriString,
                category = "SD카드/로컬",
                badge = "💾 동영상",
                durationText = "재생 중",
                subtitles = SampleData.sampleSubtitles
            )

            currentChannel = sdCardChannel
            currentVideoUrl = uriString
            LastPlaybackManager.savePlayback(context, sdCardChannel, uriString, 0L)

            player.setMediaItem(MediaItem.fromUri(playUri))
            player.prepare()
            player.play()

            selectedTabIndex = 0
            gamepadOsdMessage = "동영상 연결 완료: $fileName"
            IncomingVideoManager.incomingVideoUri.value = null
        }
    }

    // 플레이어 상태 추적
    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var currentTimeMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isVideoControlsVisible by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // 문장 단위 구간 반복 상태 및 반복 횟수 카운터
    var isSentenceRepeatActive by remember { mutableStateOf(false) }
    var currentRepeatCount by remember { mutableIntStateOf(0) }

    // 설정값 구독
    val playbackSpeed by AppSettingsManager.playbackSpeed.collectAsState()
    val repeatCountLimit by AppSettingsManager.repeatCountLimit.collectAsState()
    val pauseOnWordClick by AppSettingsManager.pauseOnWordClick.collectAsState()
    val shadowingAutoPause by AppSettingsManager.shadowingAutoPause.collectAsState()
    val autoReplayOnEnd by AppSettingsManager.autoReplayOnEnd.collectAsState()
    val sleepTimerEndMs by AppSettingsManager.sleepTimerEndMs.collectAsState()

    LaunchedEffect(autoReplayOnEnd) {
        player.repeatMode = if (autoReplayOnEnd) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    // 배속 설정 ExoPlayer 연동
    LaunchedEffect(playbackSpeed) {
        player.setPlaybackSpeed(playbackSpeed)
    }

    // 취침 타이머 체크 루프
    LaunchedEffect(sleepTimerEndMs) {
        while (sleepTimerEndMs > 0L) {
            val now = System.currentTimeMillis()
            if (now >= sleepTimerEndMs) {
                if (player.isPlaying) {
                    player.pause()
                }
                AppSettingsManager.setSleepTimerMinutes(0)
                gamepadOsdMessage = "🌙 취침 타이머에 의해 영상이 정지되었습니다."
                break
            }
            delay(1000)
        }
    }

    // 자막 및 단어장 UI 상태
    var showEnglishText by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(true) }
    var repeatStartMs by remember { mutableLongStateOf(0L) }
    var repeatEndMs by remember { mutableLongStateOf(0L) }
    var selectedWordDetail by remember { mutableStateOf<WordDetail?>(null) }
    var showDictionarySheet by remember { mutableStateOf(false) }
    var isDictionaryLoading by remember { mutableStateOf(false) }
    var showGrammarSheet by remember { mutableStateOf(false) }
    var selectedGrammarSubtitle by remember { mutableStateOf<SubtitleItem?>(null) }
    var grammarScrollTrigger by remember { mutableLongStateOf(0L) }
    var grammarScrollAmount by remember { mutableFloatStateOf(0f) }
    var wasPlayingBeforePopup by remember { mutableStateOf(false) }
    var autoResumeOnClose by remember { mutableStateOf(true) }
    var clickedSentenceText by remember { mutableStateOf("") }
    var clickedSentenceTranslation by remember { mutableStateOf("") }

    // 문법 창이 열릴 때 영상 일시정지 보장
    LaunchedEffect(showGrammarSheet) {
        if (showGrammarSheet) {
            wasPlayingBeforePopup = player.isPlaying
            if (player.isPlaying) {
                player.pause()
            }
        }
    }

    // 로컬 스토리지에서 단어장 초기화
    val savedWords = remember { mutableStateListOf<SavedWord>().apply { addAll(vocabRepo.getSavedWords()) } }

    // M5Stick S3 블루투스 전송 다이얼로그 표시 상태
    var showM5StickDialog by remember { mutableStateOf(false) }

    // ST(Start) 버튼을 눌렀을 때 열리는 게임패드 버튼 기능 안내 정보 창 표시 상태 (평소에는 숨김)
    var showButtonGuideDialog by remember { mutableStateOf(false) }

    // 백그라운드에서 현재 영상 자동 다운로드 & 캐싱 시도
    val collectedEmbeddedSubtitles = remember { mutableStateListOf<SubtitleItem>() }

    LaunchedEffect(currentVideoUrl) {
        collectedEmbeddedSubtitles.clear()
        isCurrentVideoDownloaded = downloadManager.isDownloaded(currentVideoUrl)
        if (!isCurrentVideoDownloaded && !downloadingProgressMap.containsKey(currentVideoUrl)) {
            downloadingProgressMap[currentVideoUrl] = 0.05f
            val res = downloadManager.downloadVideo(currentVideoUrl) { progress ->
                downloadingProgressMap[currentVideoUrl] = progress
            }
            downloadingProgressMap.remove(currentVideoUrl)
            if (res.isSuccess) {
                if (!downloadedUrls.contains(currentVideoUrl)) {
                    downloadedUrls.add(currentVideoUrl)
                }
            }
            isCurrentVideoDownloaded = downloadManager.isDownloaded(currentVideoUrl)
        }
    }

    var liveEmbeddedSubtitle by remember { mutableStateOf<SubtitleItem?>(null) }
    var currentActiveCueText by remember { mutableStateOf<String?>(null) }
    var lastPausedSentenceText by remember { mutableStateOf<String?>(null) }

    // ExoPlayer 수명주기 및 이벤트 리스너 (재생 실패 시 예비 URL로 자동 Fallback)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                applyLoudnessBoost(audioSessionId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    durationMs = player.duration.coerceAtLeast(0L)
                    applyLoudnessBoost(player.audioSessionId)

                    // 만약 복원된 위치가 비디오 끝자락(남은 시간 2.5초 미만)이면 처음부터 다시 재생
                    if (durationMs > 3000L && player.currentPosition >= durationMs - 2500L) {
                        player.seekTo(0L)
                    }

                    if (player.playWhenReady && !player.isPlaying) {
                        player.play()
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    // 영상이 끝까지 재생 완료되면 다시 볼 수 있도록 0초(처음)로 위치 초기화 및 설정에 따라 연속 재생
                    player.seekTo(0L)
                    if (AppSettingsManager.autoReplayOnEnd.value) {
                        player.play()
                        gamepadOsdMessage = "영상 자동 반복 재생 (처음부터)"
                    } else {
                        player.pause()
                    }
                }
            }

            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                val cueTexts = cueGroup.cues.mapNotNull { cue ->
                    cue.text?.toString()
                        ?.replace(Regex("[\\r\\n\\t]+"), " ")
                        ?.trim()
                }.filter { it.isNotBlank() }

                if (cueTexts.isNotEmpty()) {
                    val fullText = cueTexts.joinToString(" ").replace(Regex("\\s+"), " ").trim()
                    currentActiveCueText = fullText
                    val cur = player.currentPosition
                    val words = fullText.split(Regex("\\s+")).map { it.replace(Regex("[^a-zA-Z]"), "") }.filter { it.isNotBlank() }
                    val wordDetails = words.map { w ->
                        com.example.taptalk.data.KoreanWordDictionary.lookup(w)
                            ?: WordDetail(w, "/${w.lowercase()}/", "단어", "'${w}'", fullText)
                    }

                    val fastTranslation = com.example.taptalk.service.SentenceTranslationService.translateFast(fullText)
                    val initialTranslation = fastTranslation ?: ""

                    val newItem = SubtitleItem(
                        id = (cur / 1000).toInt() + 9000,
                        startMs = cur,
                        endMs = cur + 4000L,
                        text = fullText,
                        translation = initialTranslation,
                        words = wordDetails
                    )
                    liveEmbeddedSubtitle = newItem
                    if (!collectedEmbeddedSubtitles.any { it.text.equals(fullText, ignoreCase = true) }) {
                        collectedEmbeddedSubtitles.add(newItem)
                    }

                    // 캐시에 없는 문장은 온라인 고품질 자연어 번역 엔진으로 즉시 보강
                    if (fastTranslation == null) {
                        coroutineScope.launch {
                            val natural = com.example.taptalk.service.SentenceTranslationService.translateOnline(fullText)
                            if (natural.isNotBlank()) {
                                if (liveEmbeddedSubtitle?.text == fullText) {
                                    liveEmbeddedSubtitle = liveEmbeddedSubtitle?.copy(translation = natural)
                                }
                                val idx = collectedEmbeddedSubtitles.indexOfFirst { it.text.equals(fullText, ignoreCase = true) }
                                if (idx != -1) {
                                    collectedEmbeddedSubtitles[idx] = collectedEmbeddedSubtitles[idx].copy(translation = natural)
                                }
                            }
                        }
                    }
                } else {
                    // [대사 종료 감지] 화면에 표시되던 대사가 끝난 시점!
                    val finishedText = currentActiveCueText
                    currentActiveCueText = null
                    if (finishedText != null && finishedText.isNotBlank()) {
                        val endPos = player.currentPosition
                        if (liveEmbeddedSubtitle?.text == finishedText) {
                            liveEmbeddedSubtitle = liveEmbeddedSubtitle?.copy(endMs = endPos)
                        }
                        val idx = collectedEmbeddedSubtitles.indexOfFirst { it.text.equals(finishedText, ignoreCase = true) }
                        if (idx != -1) {
                            collectedEmbeddedSubtitles[idx] = collectedEmbeddedSubtitles[idx].copy(endMs = endPos)
                        }

                        // 🎯 문장 끝 자동 멈춤: 대사가 끝난 바로 그 순간 칼같이 정지!
                        if (shadowingAutoPause && player.isPlaying && !isSentenceRepeatActive) {
                            if (finishedText != lastPausedSentenceText) {
                                lastPausedSentenceText = finishedText
                                player.pause()
                                isVideoControlsVisible = false
                                gamepadOsdMessage = "🗣️ 문장 끝 자동 정지 (따라 읽은 후 X로 재생)"
                            }
                        }
                    }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // 1. SAF content URI 권한 만료 또는 경로 문제로 오류 발생 시, 실제 파일 경로로 자동 복구 시도
                val localFilePath = com.example.taptalk.data.VideoPathResolver.resolveToFilePath(context, currentVideoUrl)
                if (localFilePath != null) {
                    val file = java.io.File(localFilePath)
                    if (file.exists() && file.length() > 0L) {
                        val fileUri = Uri.fromFile(file)
                        if (currentVideoUrl != fileUri.toString()) {
                            currentVideoUrl = fileUri.toString()
                            val resumePos = player.currentPosition.coerceAtLeast(0L)
                            player.setMediaItem(MediaItem.fromUri(fileUri), resumePos)
                            player.prepare()
                            player.play()
                            gamepadOsdMessage = "로컬 파일 경로로 자동 복구하여 재생합니다."
                            return
                        }
                    }
                }

                // 2. 만약 위치 seek 문제나 디코더 타이밍 오류일 수 있으므로 0초(처음)부터 1회 재시도
                if (player.currentPosition > 0L) {
                    player.seekTo(0L)
                    player.prepare()
                    player.play()
                    gamepadOsdMessage = "영상을 처음부터 다시 재생합니다."
                    return
                }

                // 3. 복구 불가능한 경우에만 예비 영상으로 Fallback (원래 영상 기록은 LastPlaybackManager에 안전 보존)
                if (currentVideoUrl != SampleData.FALLBACK_VIDEO_URL) {
                    gamepadOsdMessage = "영상을 열 수 없어 예비 영상으로 연결합니다."
                    val fallbackUri = downloadManager.resolvePlaybackUri(SampleData.FALLBACK_VIDEO_URL)
                    player.setMediaItem(MediaItem.fromUri(fallbackUri))
                    player.prepare()
                    player.play()
                }
            }
        }
        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            try {
                val totalDur = player.duration
                val curPos = player.currentPosition
                // 영상 끝자락에서 종료된 경우 다음 번에 처음부터 볼 수 있도록 0L로 저장
                val posToSave = if (totalDur > 3000L && curPos >= totalDur - 2500L) 0L else curPos.coerceAtLeast(0L)
                LastPlaybackManager.savePlayback(context, currentChannel, currentVideoUrl, posToSave)
            } catch (_: Exception) {}
            try {
                loudnessEnhancer?.release()
                loudnessEnhancer = null
            } catch (_: Exception) {}
            player.release()
        }
    }

    // 화면 슬립 모드(화면 꺼짐: ACTION_SCREEN_OFF) 시 자동 정지, 화면 깨어남(ACTION_SCREEN_ON / ON_RESUME) 시 자동 재생
    var wasPausedBySleep by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player, context) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    if (player.isPlaying) {
                        wasPausedBySleep = true
                        player.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    // 앱이 메인으로 활성화되고, 슬립모드로 정지되었던 상태라면 자동 재생 설정이 켜져 있을 때만 자동 재생
                    if (wasPausedBySleep && selectedTabIndex == 0) {
                        wasPausedBySleep = false
                        if (LastPlaybackManager.isAutoPlayOnStart(context)) {
                            player.play()
                        }
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        val screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        wasPausedBySleep = true
                        if (player.isPlaying) {
                            player.pause()
                        }
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        // 화면 잠금이 풀렸을 때 앱이 메인 포그라운드(RESUMED) 상태이고, 자동 재생 설정이 켜져 있을 때만 자동 실행
                        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            if (wasPausedBySleep && selectedTabIndex == 0) {
                                wasPausedBySleep = false
                                if (LastPlaybackManager.isAutoPlayOnStart(context)) {
                                    player.play()
                                }
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        context.registerReceiver(screenReceiver, filter)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            try {
                context.unregisterReceiver(screenReceiver)
            } catch (_: Exception) {}
        }
    }

    // 100ms 주기로 재생 위치(currentTimeMs) 업데이트 및 주기적 마지막 재생 위치 자동 저장
    LaunchedEffect(isPlaying) {
        var lastSavedTime = 0L
        while (true) {
            currentTimeMs = player.currentPosition
            durationMs = player.duration.coerceAtLeast(0L)
            val now = System.currentTimeMillis()
            if (isPlaying && currentTimeMs > 0L && (now - lastSavedTime >= 1500L)) {
                lastSavedTime = now
                val posToSave = if (durationMs > 3000L && currentTimeMs >= durationMs - 2500L) 0L else currentTimeMs
                LastPlaybackManager.savePlayback(context, currentChannel, currentVideoUrl, posToSave)
            }
            delay(100)
        }
    }

    // 플레이어 영상의 모든 자막(기본 자막 + 임베디드 자막 추출본) 통합 목록
    val allVideoSubtitles = remember(activeSubtitles, collectedEmbeddedSubtitles.size) {
        if (activeSubtitles.isNotEmpty() && activeSubtitles != SampleData.sampleSubtitles) {
            (activeSubtitles + collectedEmbeddedSubtitles).distinctBy { it.text.trim().lowercase() }
        } else if (collectedEmbeddedSubtitles.isNotEmpty()) {
            collectedEmbeddedSubtitles.toList()
        } else {
            activeSubtitles
        }
    }

    fun getSeamlessSubtitleAtTime(timeMs: Long): SubtitleItem {
        if (liveEmbeddedSubtitle != null && timeMs in liveEmbeddedSubtitle!!.startMs..liveEmbeddedSubtitle!!.endMs) {
            return liveEmbeddedSubtitle!!
        }

        // 내장 자막(MKV/MP4 등)이 있는 영상에서는 대사 공백 구간에 엉뚱한 샘플 문장으로 바뀌지 않도록 마지막 자막 유지
        if (collectedEmbeddedSubtitles.isNotEmpty() || liveEmbeddedSubtitle != null) {
            val prevEmbedded = collectedEmbeddedSubtitles.filter { it.startMs <= timeMs }.maxByOrNull { it.startMs }
            if (prevEmbedded != null) return prevEmbedded
            if (liveEmbeddedSubtitle != null) return liveEmbeddedSubtitle!!
        }

        val candidateSubtitles = if (allVideoSubtitles.isNotEmpty()) allVideoSubtitles else activeSubtitles
        if (candidateSubtitles.isNotEmpty()) {
            val exactMatch = candidateSubtitles.firstOrNull { timeMs in it.startMs..it.endMs }
            if (exactMatch != null) return exactMatch

            val prevSub = candidateSubtitles.filter { it.startMs <= timeMs }.maxByOrNull { it.startMs }
            val nextSub = candidateSubtitles.filter { it.startMs > timeMs }.minByOrNull { it.startMs }

            if (prevSub != null && nextSub != null) {
                val midpoint = (prevSub.endMs + nextSub.startMs) / 2
                return if (timeMs <= midpoint) prevSub else nextSub
            } else if (prevSub != null && timeMs <= prevSub.endMs + 3000L) {
                return prevSub
            } else if (nextSub != null && timeMs >= nextSub.startMs - 1500L) {
                return nextSub
            }
        }

        return SampleData.getDynamicSubtitleAtTime(timeMs, currentChannel)
    }

    // 현재 재생 시점에 해당하는 실시간 자막 및 번역 계산 (연속 심리스 리졸버 적용으로 자막 전환 시 반짝임 100% 제거)
    var currentSubtitle by remember { mutableStateOf<SubtitleItem?>(null) }

    LaunchedEffect(currentTimeMs, activeSubtitles, liveEmbeddedSubtitle, collectedEmbeddedSubtitles.size) {
        if (currentChannel.id.startsWith("sdcard") &&
            activeSubtitles.isEmpty() &&
            collectedEmbeddedSubtitles.isEmpty() &&
            liveEmbeddedSubtitle == null
        ) {
            return@LaunchedEffect
        }

        var newSub = getSeamlessSubtitleAtTime(currentTimeMs)

        if (newSub.translation.isBlank()) {
            val trans = SampleData.translateSentenceToKorean(newSub.text)
            newSub = newSub.copy(translation = trans)
        }

        if (currentSubtitle == null ||
            currentSubtitle?.id != newSub.id ||
            currentSubtitle?.text != newSub.text ||
            currentSubtitle?.translation != newSub.translation
        ) {
            currentSubtitle = newSub
        }
    }

    // [핵심 기능 1] 현재 문장 반복 (Repeat Current Sentence) 자동 되감기 루프 (반복 횟수 제한 연동)
    LaunchedEffect(isPlaying, isSentenceRepeatActive, repeatStartMs, repeatEndMs, repeatCountLimit) {
        while (isPlaying && isSentenceRepeatActive && repeatEndMs > repeatStartMs) {
            if (player.currentPosition >= repeatEndMs || player.currentPosition < repeatStartMs) {
                if (repeatCountLimit > 0) {
                    currentRepeatCount++
                    if (currentRepeatCount >= repeatCountLimit) {
                        isSentenceRepeatActive = false
                        currentRepeatCount = 0
                        gamepadOsdMessage = "문장 ${repeatCountLimit}회 반복 완료 → 다음 문장으로 진행"
                        // 다음 문장 위치로 자연스럽게 이동
                        player.seekTo(repeatEndMs + 50L)
                        break
                    } else {
                        gamepadOsdMessage = "문장 반복 ($currentRepeatCount / ${repeatCountLimit}회)"
                        player.seekTo(repeatStartMs)
                    }
                } else {
                    player.seekTo(repeatStartMs)
                }
            }
            delay(50)
        }
    }

    // [핵심 기능 4] 한 문장 끝 자동 멈춤 (자막 실시간 추적 및 정확한 문장 끝 감지)
    var lastShadowingSubId by remember { mutableIntStateOf(-1) }
    LaunchedEffect(isPlaying, shadowingAutoPause, isSentenceRepeatActive) {
        while (isPlaying && shadowingAutoPause && !isSentenceRepeatActive) {
            val pos = player.currentPosition
            val sub = currentSubtitle ?: getSeamlessSubtitleAtTime(pos)

            if (sub.text.isNotBlank() && sub.endMs > sub.startMs && sub.id != lastShadowingSubId && sub.text != lastPausedSentenceText) {
                val targetEnd = sub.endMs
                while (player.isPlaying && shadowingAutoPause && !isSentenceRepeatActive && player.currentPosition < targetEnd - 50L) {
                    delay(30)
                }
                if (player.isPlaying && shadowingAutoPause && !isSentenceRepeatActive && player.currentPosition >= targetEnd - 180L) {
                    lastShadowingSubId = sub.id
                    lastPausedSentenceText = sub.text
                    player.pause()
                    isVideoControlsVisible = false
                    gamepadOsdMessage = "🗣️ 문장 끝 자동 정지 (따라 읽은 후 X로 재생)"
                }
            }
            delay(40)
        }
    }

    val hasPreviousSentence = true
    val hasNextSentence = true

    fun findBestSentenceAtPosition(pos: Long): SubtitleItem {
        return getSeamlessSubtitleAtTime(pos)
    }

    fun goToPreviousSentence() {
        lastPausedSentenceText = null
        val pos = player.currentPosition
        val candidateSubtitles = if (allVideoSubtitles.isNotEmpty()) allVideoSubtitles else activeSubtitles
        val sortedList = candidateSubtitles.filter { it.text.isNotBlank() }.distinctBy { it.startMs }.sortedBy { it.startMs }

        val lastStaticStart = sortedList.lastOrNull()?.startMs ?: 0L

        // 1. 현재 재생 위치가 마지막 정적 자막 범위 이내인 경우 (정적/추출 자막 적용)
        if (sortedList.isNotEmpty() && pos <= lastStaticStart + 5000L) {
            val curSub = findBestSentenceAtPosition(pos)
            val cutoff = if (pos - curSub.startMs < 1200L) {
                curSub.startMs - 300L
            } else {
                pos - 500L
            }

            val prevSub = sortedList
                .filter { it.startMs < cutoff }
                .maxByOrNull { it.startMs }

            if (prevSub != null) {
                player.seekTo(prevSub.startMs)
                player.play()
                gamepadOsdMessage = "이전 문장 (A / <)"
                return
            } else {
                val firstSub = sortedList.first()
                if (pos > firstSub.startMs + 500L) {
                    player.seekTo(firstSub.startMs)
                    player.play()
                    gamepadOsdMessage = "첫 문장으로"
                } else {
                    player.seekTo(0L)
                    player.play()
                    gamepadOsdMessage = "처음으로 (0초)"
                }
                return
            }
        }

        // 2. 현재 위치가 정적 자막 범위를 벗어난 긴 영상/유튜브인 경우 (상대적 4.5초 슬롯 이동)
        val slotDuration = 4500L
        val curSlot = (pos.coerceAtLeast(0L) / slotDuration)
        val slotStart = curSlot * slotDuration

        val target = if (pos - slotStart > 1500L) {
            slotStart
        } else {
            (curSlot - 1).coerceAtLeast(0L) * slotDuration
        }

        player.seekTo(target)
        player.play()
        gamepadOsdMessage = "이전 문장 (A / <)"
    }

    fun goToNextSentence() {
        lastPausedSentenceText = null
        val pos = player.currentPosition
        val candidateSubtitles = if (allVideoSubtitles.isNotEmpty()) allVideoSubtitles else activeSubtitles
        val sortedList = candidateSubtitles.filter { it.text.isNotBlank() }.distinctBy { it.startMs }.sortedBy { it.startMs }

        val lastStaticStart = sortedList.lastOrNull()?.startMs ?: 0L

        // 1. 현재 재생 위치가 정적 자막 범위 이내인 경우
        if (sortedList.isNotEmpty() && pos < lastStaticStart) {
            val curSub = findBestSentenceAtPosition(pos)
            val cutoff = maxOf(pos + 300L, curSub.startMs + 300L)

            val nextSub = sortedList
                .filter { it.startMs > cutoff }
                .minByOrNull { it.startMs }

            if (nextSub != null) {
                player.seekTo(nextSub.startMs)
                player.play()
                gamepadOsdMessage = "다음 문장 (R1 / >)"
                return
            }
        }

        // 2. 동적 구간 이동
        val slotDuration = 4500L
        val curSlot = (pos.coerceAtLeast(0L) / slotDuration)
        val dur = if (player.duration > 0L) player.duration else Long.MAX_VALUE
        val target = ((curSlot + 1) * slotDuration).coerceAtMost(dur)

        player.seekTo(target)
        player.play()
        gamepadOsdMessage = "다음 문장 (R1 / >)"
    }

    // RG Rotate OSD 자동 숨김 타이머
    LaunchedEffect(gamepadOsdMessage) {
        if (gamepadOsdMessage != null) {
            delay(1400)
            gamepadOsdMessage = null
        }
    }

    // RG Rotate 물리 버튼 (GamepadAction) 처리기
    LaunchedEffect(Unit) {
        GamepadEventManager.actions.collect { action ->
            when (action) {
                GamepadAction.PLAY_PAUSE -> {
                    if (player.isPlaying) {
                        player.pause()
                        isVideoControlsVisible = true
                        gamepadOsdMessage = "일시정지 (Y)"
                    } else {
                        player.play()
                        isVideoControlsVisible = false
                        gamepadOsdMessage = "재생 중 (Y)"
                    }
                }
                GamepadAction.MUTE_TOGGLE -> {
                    // 팝업/메뉴/단어장 탭이 열려 있을 때는 B 버튼이 음소거 대신 '열린 창 닫기'로 우선 동작
                    if (showButtonGuideDialog) {
                        showButtonGuideDialog = false
                        gamepadOsdMessage = "버튼 기능 안내 창 닫기 (B)"
                    } else if (showGrammarSheet) {
                        showGrammarSheet = false
                        gamepadOsdMessage = "문장 풀이 닫기 (B)"
                        if (autoResumeOnClose && wasPlayingBeforePopup) {
                            player.play()
                        }
                    } else if (showDictionarySheet) {
                        showDictionarySheet = false
                        gamepadOsdMessage = "단어 사전 닫기 (B)"
                        if (autoResumeOnClose && wasPlayingBeforePopup) {
                            player.play()
                        }
                    } else if (showVideoBrowser) {
                        showVideoBrowser = false
                        gamepadOsdMessage = "브라우저 닫기 (B)"
                    } else if (showVideoSourceDialog) {
                        showVideoSourceDialog = false
                        gamepadOsdMessage = "채널 보관함 닫기 (B)"
                    } else if (showThemeDialog) {
                        showThemeDialog = false
                        gamepadOsdMessage = "테마 선택 닫기 (B)"
                    } else if (showM5StickDialog) {
                        showM5StickDialog = false
                        gamepadOsdMessage = "M5Stick 전송 창 닫기 (B)"
                    } else if (showMenu) {
                        showMenu = false
                    } else if (isVideoControlsVisible) {
                        isVideoControlsVisible = false
                        gamepadOsdMessage = "화면 오버레이 닫기 (B)"
                    } else if (selectedTabIndex == 1) {
                        selectedTabIndex = 0
                        gamepadOsdMessage = "영상 화면으로 복귀 (B)"
                    } else {
                        if (player.volume == 0f || TtsHelper.isMuted) {
                            player.volume = 1.0f
                            TtsHelper.isMuted = false
                            gamepadOsdMessage = "소리 켬 (B)"
                        } else {
                            player.volume = 0f
                            TtsHelper.isMuted = true
                            TtsHelper.stop()
                            gamepadOsdMessage = "음소거 (B)"
                        }
                    }
                }
                GamepadAction.ENGLISH_TOGGLE -> {
                    showEnglishText = !showEnglishText
                    gamepadOsdMessage = if (showEnglishText) "영어 문장 표시 (Start)" else "영어 문장 숨김 (Start)"
                }
                GamepadAction.TRANSLATION_TOGGLE -> {
                    showTranslation = !showTranslation
                    gamepadOsdMessage = if (showTranslation) "한글 번역 표시 (Select)" else "한글 번역 숨김 (Select)"
                }
                GamepadAction.BUTTON_GUIDE_TOGGLE -> {
                    showButtonGuideDialog = !showButtonGuideDialog
                    gamepadOsdMessage = if (showButtonGuideDialog) "버튼 기능 안내 창 열기 (L2)" else "버튼 기능 안내 창 닫기 (L2)"
                }
                GamepadAction.AUTO_PAUSE_TOGGLE -> {
                    val nextState = !shadowingAutoPause
                    AppSettingsManager.setShadowingAutoPause(context, nextState)
                    gamepadOsdMessage = if (nextState) "한 문장 끝 자동 멈춤 ON (R2)" else "한 문장 끝 자동 멈춤 OFF (R2)"
                }
                GamepadAction.RESTART_VIDEO -> {
                    player.seekTo(0L)
                    player.play()
                    gamepadOsdMessage = "영상 처음부터 다시 시작"
                }
                GamepadAction.REPEAT_TOGGLE -> {
                    isSentenceRepeatActive = !isSentenceRepeatActive
                    if (isSentenceRepeatActive) {
                        val pos = player.currentPosition
                        val activeSub = findBestSentenceAtPosition(pos)
                        repeatStartMs = activeSub.startMs
                        repeatEndMs = activeSub.endMs
                        player.seekTo(repeatStartMs)
                        player.play()
                        gamepadOsdMessage = "현재 영어문장 반복 ON (X)"
                    } else {
                        gamepadOsdMessage = "문장 반복 OFF (X)"
                    }
                }
                GamepadAction.PREV_SENTENCE -> {
                    goToPreviousSentence()
                }
                GamepadAction.NEXT_SENTENCE -> {
                    goToNextSentence()
                }
                GamepadAction.GRAMMAR_TOGGLE -> {
                    if (showGrammarSheet) {
                        showGrammarSheet = false
                        gamepadOsdMessage = "문장 해석 닫기 (A)"
                        if (autoResumeOnClose && wasPlayingBeforePopup) {
                            player.play()
                        }
                    } else {
                        if (showDictionarySheet) {
                            showDictionarySheet = false
                        }
                        val targetSub = currentSubtitle ?: getSeamlessSubtitleAtTime(currentTimeMs)
                        if (targetSub.text.isNotBlank()) {
                            wasPlayingBeforePopup = player.isPlaying
                            if (player.isPlaying) {
                                player.pause()
                            }
                            selectedGrammarSubtitle = targetSub
                            showGrammarSheet = true
                            gamepadOsdMessage = "문장 해석 및 문법 보기 (A)"
                        }
                    }
                }
                GamepadAction.SWITCH_TAB -> {
                    selectedTabIndex = if (selectedTabIndex == 0) 1 else 0
                    gamepadOsdMessage = if (selectedTabIndex == 1) "내 단어장 (Select)" else "플레이어 (Select)"
                }
                GamepadAction.SELECT_OR_CONFIRM -> {
                    if (showDictionarySheet && selectedWordDetail != null) {
                        val currentWord = selectedWordDetail!!
                        val isAlreadySaved = savedWords.any { it.wordDetail.word.equals(currentWord.word, ignoreCase = true) }
                        if (isAlreadySaved) {
                            vocabRepo.removeWordByText(currentWord.word)
                            gamepadOsdMessage = "단어장에서 제거됨 (A)"
                        } else {
                            val newSaved = SavedWord(
                                wordDetail = currentWord,
                                sourceSentence = currentSubtitle?.text ?: "",
                                sourceStartMs = currentSubtitle?.startMs ?: 0L
                            )
                            vocabRepo.saveWord(newSaved)
                            gamepadOsdMessage = "단어장에 저장됨 (A)"
                        }
                        savedWords.clear()
                        savedWords.addAll(vocabRepo.getSavedWords())
                    } else {
                        if (player.isPlaying) {
                            player.pause()
                            isVideoControlsVisible = true
                            gamepadOsdMessage = "일시정지 (A)"
                        } else {
                            player.play()
                            isVideoControlsVisible = false
                            gamepadOsdMessage = "재생 (A)"
                        }
                    }
                }
                GamepadAction.BACK_OR_CLOSE -> {
                    if (showButtonGuideDialog) {
                        showButtonGuideDialog = false
                        gamepadOsdMessage = "버튼 기능 안내 창 닫기 (B)"
                    } else if (showGrammarSheet) {
                        showGrammarSheet = false
                        gamepadOsdMessage = "문법 해설 닫기 (B)"
                        if (autoResumeOnClose && wasPlayingBeforePopup) {
                            player.play()
                        }
                    } else if (showDictionarySheet) {
                        showDictionarySheet = false
                        gamepadOsdMessage = "사전 닫기 (B)"
                        if (autoResumeOnClose && wasPlayingBeforePopup) {
                            player.play()
                        }
                    } else if (showVideoSourceDialog) {
                        showVideoSourceDialog = false
                    } else if (selectedTabIndex == 1) {
                        selectedTabIndex = 0
                    } else {
                        if (player.isPlaying) player.pause()
                        gamepadOsdMessage = "일시정지 (B)"
                    }
                }
                GamepadAction.DPAD_LEFT -> {
                    showDictionarySheet = false
                    showGrammarSheet = false
                    goToPreviousSentence()
                }
                GamepadAction.DPAD_RIGHT -> {
                    showDictionarySheet = false
                    showGrammarSheet = false
                    goToNextSentence()
                }
                GamepadAction.DPAD_UP -> {
                    if (showGrammarSheet) {
                        grammarScrollAmount = -320f
                        grammarScrollTrigger = System.currentTimeMillis()
                        gamepadOsdMessage = "문법 위로 스크롤 (▲)"
                    } else {
                        val curDur = if (player.duration > 0L) player.duration else Long.MAX_VALUE
                        val target = (player.currentPosition + 5000L).coerceAtMost(curDur)
                        player.seekTo(target)
                        player.play()
                        gamepadOsdMessage = "빨리감기 +5초 (▲)"
                    }
                }
                GamepadAction.DPAD_DOWN -> {
                    if (showGrammarSheet) {
                        grammarScrollAmount = 320f
                        grammarScrollTrigger = System.currentTimeMillis()
                        gamepadOsdMessage = "문법 아래로 스크롤 (▼)"
                    } else {
                        val target = (player.currentPosition - 5000L).coerceAtLeast(0L)
                        player.seekTo(target)
                        player.play()
                        gamepadOsdMessage = "뒤로감기 -5초 (▼)"
                    }
                }
                else -> {}
            }
        }
    }

    val isPocketBlockMode = remember(context) {
        com.example.taptalk.data.DeviceProfile.usePocketBlockLayout(context)
    }

    @Composable
    fun RenderMainContent() {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (selectedTabIndex == 0) {
                // 상단 헤더 바 (Pocket Block 4:3에서는 36dp로 슬림화하여 하단 2줄 단어장 공간 최대 확보)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isPocketBlockMode) 36.dp else 38.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 좌측: 회화 플레이어 추천 영상 채널 및 기능 드롭다운 메뉴
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Box {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showMenu = !showMenu }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = "동영상 및 기능 메뉴",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = currentChannel.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 220.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // 상단 타이틀 클릭 시 동영상 가져오기 및 설정 메뉴
                                val compactMenuPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    modifier = Modifier.width(340.dp)
                                ) {
                                    Text(
                                        text = if (isPocketBlockMode) {
                                            "🎮 KONKR Pocket Block (4:3 · Android ${com.example.taptalk.data.DeviceProfile.androidVersionRelease})"
                                        } else {
                                            "🎮 KONKR Advance 미디어 & 설정 메뉴 (Android ${com.example.taptalk.data.DeviceProfile.androidVersionRelease})"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                    HorizontalDivider()

                                    // 0. 추천 학습 채널 & 다운로드 보관함 열기
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.VideoLibrary,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Column {
                                                    Text("🎬 추천 학습 채널 & 영상 보관함", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    Text("내장 영어회화 채널 선택 및 오프라인 다운로드", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showVideoSourceDialog = true
                                        }
                                    )

                                    HorizontalDivider()

                                    // 1. SD카드 / 내 기기 영상 파일 열기
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SdCard,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Column {
                                                    Text("💾 SD카드 / 내 기기 영상 파일 열기", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    Text("MKV, MP4, AVI, MOV 등 모든 동영상 열기", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            sdCardVideoPickerLauncher.launch(arrayOf("video/*", "*/*"))
                                        }
                                    )

                                    HorizontalDivider()

                                    // 2. 유튜브 / 웹사이트에서 영상 찾기
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Language,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Column {
                                                    Text("🌐 유튜브 / 웹사이트에서 영상 찾기", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    Text("YouTube, 웹사이트 등에서 영상을 탐색하여 적용", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showVideoBrowser = true
                                        }
                                    )

                                    HorizontalDivider()

                                    // 3. M5Stick S3 블루투스 단어 전송
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bluetooth,
                                                    contentDescription = null,
                                                    tint = Color(0xFF00E5FF),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Column {
                                                    Text("⚡ M5Stick S3 단어 전송 (블루투스)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    Text("추출된 단어를 블루투스로 M5Stick S3에 전송", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showM5StickDialog = true
                                        }
                                    )

                                    HorizontalDivider()

                                    // 4. 자막 및 하단 단어 폰트 크기 조절
                                    val currentFontScale by ThemeManager.fontScale.collectAsState()
                                    val fontScalePercent = kotlin.math.round(currentFontScale * 100f).toInt()
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "🔤 폰트 크기 조절 ($fontScalePercent%)",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        "자막 및 하단 핵심 단어 글자 크기",
                                                        fontSize = 9.5.sp,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Surface(
                                                        onClick = {
                                                            ThemeManager.setFontScale(context, currentFontScale - 0.05f)
                                                        },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                                    ) {
                                                        Text(
                                                            text = "－",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            ThemeManager.setFontScale(context, 1.0f)
                                                        },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = "기본",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            ThemeManager.setFontScale(context, currentFontScale + 0.05f)
                                                        },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                                    ) {
                                                        Text(
                                                            text = "＋",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showThemeDialog = true
                                        }
                                    )

                                    HorizontalDivider()

                                    // 5. 시작 시 자동 재생 ON/OFF 토글
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (isAutoPlayOnStart) "▶ 앱 실행 시 바로 시작 (ON)" else "⏸ 앱 실행 시 바로 시작 (OFF)",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (isAutoPlayOnStart) "앱 실행 시 영상이 자동으로 재생됩니다" else "앱 실행 시 일시정지 상태로 시작합니다",
                                                        fontSize = 9.5.sp,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                                Switch(
                                                    checked = isAutoPlayOnStart,
                                                    onCheckedChange = { checked ->
                                                        isAutoPlayOnStart = checked
                                                        LastPlaybackManager.setAutoPlayOnStart(context, checked)
                                                        gamepadOsdMessage = if (checked) "앱 실행 시 바로 시작 ON" else "앱 실행 시 바로 시작 OFF (정지 대기)"
                                                    },
                                                    modifier = Modifier.height(24.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            isAutoPlayOnStart = !isAutoPlayOnStart
                                            LastPlaybackManager.setAutoPlayOnStart(context, isAutoPlayOnStart)
                                            gamepadOsdMessage = if (isAutoPlayOnStart) "앱 실행 시 바로 시작 ON" else "앱 실행 시 바로 시작 OFF (정지 대기)"
                                        }
                                    )

                                    HorizontalDivider()

                                    // 6. 회화 학습 & 플레이어 전체 상세 설정
                                    DropdownMenuItem(
                                        contentPadding = compactMenuPadding,
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Column {
                                                    Text("⚙️ 회화 학습 & 플레이어 상세 설정", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    Text("배속, 반복횟수, 쉐도잉모드, 단어개수, 취침예약, 테마", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showThemeDialog = true
                                        }
                                    )
                                }
                            }

                            // 원터치 영상 보관함 열기/닫기 퀵 버튼
                            Surface(
                                onClick = { showVideoSourceDialog = !showVideoSourceDialog },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = "채널 선택",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "채널",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        // 우측: L2 버튼 안내, 상하/좌우 뷰모드, 밝기 조절, 볼륨 조절 & 단어장 전환 버튼
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 🎮 L2 버튼 기능 안내 정보 창 열기 버튼
                            Surface(
                                onClick = { showButtonGuideDialog = !showButtonGuideDialog },
                                shape = RoundedCornerShape(12.dp),
                                color = if (showButtonGuideDialog) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Gamepad,
                                        contentDescription = "L2 버튼 안내",
                                        tint = if (showButtonGuideDialog) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "L2 키안내",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (showButtonGuideDialog) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // 🔲 4:3 화면 뷰 모드 전환 버튼 (상하 균형 ↕ / 좌우 분할 ↔)
                            Surface(
                                onClick = {
                                    isSideBySideMode = !isSideBySideMode
                                    gamepadOsdMessage = if (isSideBySideMode) "좌우 듀얼 뷰 (4:3)" else "상하 균형 뷰 (4:3)"
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSideBySideMode) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSideBySideMode) Icons.Default.ViewSidebar else Icons.Default.ViewAgenda,
                                        contentDescription = "화면 분할 모드 전환",
                                        tint = if (isSideBySideMode) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isSideBySideMode) "좌우 뷰" else "상하 뷰",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSideBySideMode) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // ☀️ 화면 밝기 조절 버튼 & 슬라이더
                            BrightnessControl()

                            // 🔊 미디어 볼륨 조절 버튼 & 슬라이더
                            VolumeControl()

                            // 단어장 / 영상 재생 토글 버튼
                            Surface(
                                onClick = { selectedTabIndex = if (selectedTabIndex == 0) 1 else 0 },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedTabIndex == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selectedTabIndex == 1) Icons.Default.PlayCircle else Icons.Default.MenuBook,
                                        contentDescription = "화면 전환",
                                        tint = if (selectedTabIndex == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (selectedTabIndex == 1) "영상 재생" else "단어장",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedTabIndex == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                // 상단 메뉴와 16:9 영상 사이 구분선 (1번 스타일: 은은한 그라데이션 광선)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF121418),
                                    Color(0xFF287A72),
                                    Color(0xFF4BE0C8),
                                    Color(0xFF287A72),
                                    Color(0xFF121418)
                                )
                            )
                        )
                )
            }

            // 본문 콘텐츠
            if (selectedTabIndex == 0) {
                // [탭 1] KONKR Advance 4:3 액정 최적화 플레이어 화면
                if (!isSideBySideMode) {
                    // [기본 모드: 상단 여유 있는 메뉴 + 중앙 16:9 영상(본 자막 포함) + 하단 34dp 고정 단어 영역(앱 심볼 + 핵심 단어 뜻)]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Black)
                    ) {
                        val openWordDetail: (String, SubtitleItem) -> Unit = { cleanWord, subtitle ->
                            wasPlayingBeforePopup = player.isPlaying
                            if (pauseOnWordClick && player.isPlaying) {
                                player.pause()
                            }

                            val fallback = SampleData.findWordDetail(cleanWord, subtitle)
                            clickedSentenceText = subtitle.text
                            clickedSentenceTranslation = subtitle.translation
                            selectedWordDetail = fallback
                            showDictionarySheet = true
                            isDictionaryLoading = true

                            coroutineScope.launch {
                                val apiResult = DictionaryApiService.fetchWordDetail(cleanWord, fallback)
                                selectedWordDetail = apiResult
                                isDictionaryLoading = false
                            }
                        }

                        // 1. 중앙 16:9 비디오 플레이어 & 본 자막(영어 단어 칩 + 한글 번역) 영역
                        // KONKR Pocket Block (4:3 화면)에서는 정확한 16:9 비율로 비디오 디스플레이를 고정하고 남은 하단 공간에 2줄 단어장을 배치
                        Box(
                            modifier = if (isPocketBlockMode) {
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color.Black)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(Color.Black)
                            }
                        ) {
                            VideoPlayerView(
                                player = player,
                                currentTimeMs = currentTimeMs,
                                durationMs = durationMs,
                                isPlaying = isPlaying,
                                onPlayPauseToggle = {
                                    if (player.isPlaying) {
                                        player.pause()
                                        isVideoControlsVisible = true
                                    } else {
                                        player.play()
                                        isVideoControlsVisible = false
                                    }
                                },
                                onSeekTo = { targetMs ->
                                    player.seekTo(targetMs)
                                    currentTimeMs = targetMs
                                },
                                isControlsVisible = isVideoControlsVisible,
                                onControlsVisibilityChange = { isVideoControlsVisible = it },
                                preserveAspectRatio = isPocketBlockMode,
                                modifier = Modifier.fillMaxSize()
                            )

                            SubtitleSection(
                                currentSubtitle = currentSubtitle,
                                showEnglishText = showEnglishText,
                                showTranslation = showTranslation,
                                isPlaying = isPlaying,
                                isMuted = player.volume == 0f,
                                isSentenceRepeatActive = isSentenceRepeatActive,
                                hasPreviousSentence = hasPreviousSentence,
                                hasNextSentence = hasNextSentence,
                                onToggleEnglishText = { showEnglishText = it },
                                onToggleTranslation = { showTranslation = it },
                                onToggleSentenceRepeat = {
                                    isSentenceRepeatActive = !isSentenceRepeatActive
                                    if (isSentenceRepeatActive) {
                                        val activeSub = currentSubtitle ?: findBestSentenceAtPosition(player.currentPosition)
                                        repeatStartMs = activeSub.startMs
                                        repeatEndMs = activeSub.endMs
                                    }
                                },
                                onPlayPauseToggle = {
                                    if (player.isPlaying) player.pause() else player.play()
                                },
                                onMuteToggle = {
                                    if (player.volume == 0f || TtsHelper.isMuted) {
                                        player.volume = 1.0f
                                        TtsHelper.isMuted = false
                                        gamepadOsdMessage = "소리 켬 (B)"
                                    } else {
                                        player.volume = 0f
                                        TtsHelper.isMuted = true
                                        TtsHelper.stop()
                                        gamepadOsdMessage = "음소거 (B)"
                                    }
                                },
                                onPreviousSentence = { goToPreviousSentence() },
                                onNextSentence = { goToNextSentence() },
                                onRestartVideo = {
                                    player.seekTo(0L)
                                    player.play()
                                },
                                onWordClick = openWordDetail,
                                onGrammarClick = { subtitle ->
                                    wasPlayingBeforePopup = player.isPlaying
                                    if (player.isPlaying) {
                                        player.pause()
                                    }
                                    selectedGrammarSubtitle = subtitle
                                    showGrammarSheet = true
                                },
                                onPlaySubtitle = { subtitle ->
                                    player.seekTo(subtitle.startMs)
                                    player.play()
                                },
                                currentTimeMs = currentTimeMs,
                                isOverlayMode = true,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 6.dp, bottom = 4.dp)
                            )
                        }

                        // 2. 영상과 하단 단어 영역 사이 구분선 (2번 스타일: 실시간 영상 재생 진행 바)
                        val playbackProgress = remember(currentTimeMs, durationMs) {
                            if (durationMs > 0L) {
                                (currentTimeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color(0xFF323741))
                        ) {
                            if (playbackProgress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(playbackProgress)
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFFFFB74D),
                                                    Color(0xFFFFD54F),
                                                    Color(0xFF4BE0C8)
                                                )
                                            )
                                        )
                                ) {
                                    // 재생 위치 끝단 밝은 포인트
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(Color(0xFFE0FFF9))
                                    )
                                }
                            }
                        }

                        // 3. 하단 단어 영역: Pocket Block (4:3)에서는 16:9 영상 아래 남은 공간을 2줄 단어장으로 활용, 그 외 34dp 1줄
                        Box(
                            modifier = if (isPocketBlockMode) {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(Color(0xFF262A33))
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(Color(0xFF262A33))
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            BottomKeyVocabularyStrip(
                                currentSubtitle = currentSubtitle,
                                onWordClick = openWordDetail,
                                isTwoRowMode = isPocketBlockMode
                            )
                        }
                    }
                } else {
                    // [좌우 분할 모드] 4:3 가로 디스플레이 특화 듀얼 뷰 (좌: 비디오 55%, 우: 자막 및 패드 45%)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        // 좌측: 비디오 플레이어 영역
                        Box(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            VideoPlayerView(
                                player = player,
                                currentTimeMs = currentTimeMs,
                                durationMs = durationMs,
                                isPlaying = isPlaying,
                                onPlayPauseToggle = {
                                    if (player.isPlaying) {
                                        player.pause()
                                        isVideoControlsVisible = true
                                    } else {
                                        player.play()
                                        isVideoControlsVisible = false
                                    }
                                },
                                onSeekTo = { targetMs ->
                                    player.seekTo(targetMs)
                                    currentTimeMs = targetMs
                                },
                                isControlsVisible = isVideoControlsVisible,
                                onControlsVisibilityChange = { isVideoControlsVisible = it },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 좌우 구분선
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxHeight()
                        )

                        // 우측: 세로형 인터랙티브 자막 카드
                        SubtitleSection(
                            currentSubtitle = currentSubtitle,
                            showEnglishText = showEnglishText,
                            showTranslation = showTranslation,
                            isPlaying = isPlaying,
                            isMuted = player.volume == 0f,
                            isSentenceRepeatActive = isSentenceRepeatActive,
                            hasPreviousSentence = hasPreviousSentence,
                            hasNextSentence = hasNextSentence,
                            onToggleEnglishText = { showEnglishText = it },
                            onToggleTranslation = { showTranslation = it },
                            onToggleSentenceRepeat = {
                                isSentenceRepeatActive = !isSentenceRepeatActive
                                if (isSentenceRepeatActive) {
                                    val activeSub = currentSubtitle ?: findBestSentenceAtPosition(player.currentPosition)
                                    repeatStartMs = activeSub.startMs
                                    repeatEndMs = activeSub.endMs
                                }
                            },
                            onPlayPauseToggle = {
                                if (player.isPlaying) player.pause() else player.play()
                            },
                            onMuteToggle = {
                                if (player.volume == 0f || TtsHelper.isMuted) {
                                    player.volume = 1.0f
                                    TtsHelper.isMuted = false
                                    gamepadOsdMessage = "소리 켬 (B)"
                                } else {
                                    player.volume = 0f
                                    TtsHelper.isMuted = true
                                    TtsHelper.stop()
                                    gamepadOsdMessage = "음소거 (B)"
                                }
                            },
                            onPreviousSentence = { goToPreviousSentence() },
                            onNextSentence = { goToNextSentence() },
                            onRestartVideo = {
                                player.seekTo(0L)
                                player.play()
                            },
                            onWordClick = { cleanWord, subtitle ->
                                wasPlayingBeforePopup = player.isPlaying
                                if (player.isPlaying) {
                                    player.pause()
                                }

                                val fallback = SampleData.findWordDetail(cleanWord, subtitle)
                                clickedSentenceText = subtitle.text
                                clickedSentenceTranslation = subtitle.translation
                                selectedWordDetail = fallback
                                showDictionarySheet = true
                                isDictionaryLoading = true

                                coroutineScope.launch {
                                    val apiResult = DictionaryApiService.fetchWordDetail(cleanWord, fallback)
                                    selectedWordDetail = apiResult
                                    isDictionaryLoading = false
                                }
                            },
                            onGrammarClick = { subtitle ->
                                wasPlayingBeforePopup = player.isPlaying
                                if (player.isPlaying) {
                                    player.pause()
                                }
                                selectedGrammarSubtitle = subtitle
                                showGrammarSheet = true
                            },
                            onPlaySubtitle = { subtitle ->
                                player.seekTo(subtitle.startMs)
                                player.play()
                            },
                            currentTimeMs = currentTimeMs,
                            isOverlayMode = false,
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .padding(3.dp)
                        )
                    }
                }
            } else {
                // [단어장 독립 전체 화면: 영상 전체 단어장 & 저장 단어장]
                VocabularyScreen(
                    savedWords = savedWords,
                    videoSubtitles = allVideoSubtitles,
                    onDeleteWord = { wordToDelete ->
                        vocabRepo.removeWord(wordToDelete.id)
                        savedWords.clear()
                        savedWords.addAll(vocabRepo.getSavedWords())
                    },
                    onToggleSaveWord = { wordDetail, sentence, startMs ->
                        val existing = savedWords.find { it.wordDetail.word.equals(wordDetail.word, ignoreCase = true) }
                        if (existing != null) {
                            vocabRepo.removeWord(existing.id)
                        } else {
                            vocabRepo.saveWord(SavedWord(wordDetail = wordDetail, sourceSentence = sentence, sourceStartMs = startMs))
                        }
                        savedWords.clear()
                        savedWords.addAll(vocabRepo.getSavedWords())
                    },
                    onJumpToSentence = { startMs ->
                        selectedTabIndex = 0
                        player.seekTo(startMs)
                        player.play()
                    },
                    onBackToPlayer = {
                        selectedTabIndex = 0
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF06070B)),
        contentAlignment = Alignment.Center
    ) {
        val hostRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else (4f / 3f)
        val isNative4By3Screen = kotlin.math.abs(hostRatio - (4f / 3f)) <= 0.08f

        if (is4By3DeviceFrameSimulation && !isNative4By3Screen) {
            // 16:9 등 와이드 기기에서 실행 시 정확한 4:3 비율 프레임으로 중앙 정렬
            val frameModifier = if (hostRatio > (4f / 3f)) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(4f / 3f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            }
            Box(
                modifier = frameModifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                RenderMainContent()
            }
        } else {
            // 실제 4:3 KONKR Advance 디스플레이 또는 전체화면 모드일 때 100% 풀스크린 렌더링
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                RenderMainContent()
            }
        }

    // 4. 단어 사전 바텀시트
    if (showDictionarySheet && selectedWordDetail != null) {
        val currentWord = selectedWordDetail!!
        val isAlreadySaved = savedWords.any { it.wordDetail.word.equals(currentWord.word, ignoreCase = true) }

        WordDictionaryBottomSheet(
            wordDetail = currentWord,
            isLoading = isDictionaryLoading,
            isSaved = isAlreadySaved,
            autoResumeOnClose = autoResumeOnClose,
            onToggleAutoResume = { autoResumeOnClose = it },
            onDismissRequest = {
                showDictionarySheet = false
                if (autoResumeOnClose && wasPlayingBeforePopup) {
                    player.play()
                }
            },
            onToggleSave = { wordToToggle ->
                if (isAlreadySaved) {
                    vocabRepo.removeWordByText(wordToToggle.word)
                    savedWords.clear()
                    savedWords.addAll(vocabRepo.getSavedWords())
                } else {
                    val newSaved = SavedWord(
                        wordDetail = wordToToggle,
                        sourceSentence = currentSubtitle?.text ?: "",
                        sourceStartMs = currentSubtitle?.startMs ?: 0L
                    )
                    vocabRepo.saveWord(newSaved)
                    savedWords.clear()
                    savedWords.addAll(vocabRepo.getSavedWords())
                }
            },
            contextSentence = clickedSentenceText,
            contextTranslation = clickedSentenceTranslation
        )
    }

    // 4-1. 한국인을 위한 영문법 해설 바텀시트
    if (showGrammarSheet && selectedGrammarSubtitle != null) {
        SentenceGrammarBottomSheet(
            subtitle = selectedGrammarSubtitle,
            scrollTrigger = grammarScrollTrigger,
            scrollAmount = grammarScrollAmount,
            onDismissRequest = {
                showGrammarSheet = false
                if (autoResumeOnClose && wasPlayingBeforePopup) {
                    player.play()
                }
            }
        )
    }

    // 5. 영상 채널 선택 및 다운로드 다이얼로그 (원터치 선택 & 다운로드)
    if (showVideoSourceDialog) {
        VideoSourceDialog(
            currentVideoUrl = currentVideoUrl,
            onSelectChannel = { channel ->
                currentChannel = channel
                currentVideoUrl = channel.videoUrl
                isCurrentVideoDownloaded = downloadManager.isDownloaded(currentVideoUrl)
                LastPlaybackManager.savePlayback(context, channel, channel.videoUrl, 0L)
                val uri = downloadManager.resolvePlaybackUri(currentVideoUrl)
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                player.play()
                showVideoSourceDialog = false
                browserSelectedUrl = ""
            },
            onDownloadVideoUrl = { url ->
                if (!downloadManager.isDownloaded(url) && !downloadingProgressMap.containsKey(url)) {
                    coroutineScope.launch {
                        downloadingProgressMap[url] = 0.05f
                        val res = downloadManager.downloadVideo(url) { progress ->
                            downloadingProgressMap[url] = progress
                        }
                        downloadingProgressMap.remove(url)
                        if (res.isSuccess) {
                            if (!downloadedUrls.contains(url)) {
                                downloadedUrls.add(url)
                            }
                        }
                        isCurrentVideoDownloaded = downloadManager.isDownloaded(currentVideoUrl)
                    }
                }
            },
            isUrlDownloaded = { url ->
                url in downloadedUrls || downloadManager.isDownloaded(url)
            },
            downloadingUrls = downloadingProgressMap,
            onCustomUrlSubmit = { customUrl ->
                val customChannel = VideoChannel(
                    id = "custom_" + System.currentTimeMillis(),
                    title = "가져온 커스텀 영상",
                    description = customUrl,
                    videoUrl = customUrl,
                    category = "유튜브/쇼츠",
                    badge = "외부 영상",
                    durationText = "재생 중",
                    subtitles = SampleData.sampleSubtitles
                )
                currentChannel = customChannel
                currentVideoUrl = customUrl
                isCurrentVideoDownloaded = downloadManager.isDownloaded(currentVideoUrl)
                LastPlaybackManager.savePlayback(context, customChannel, customUrl, 0L)
                val uri = downloadManager.resolvePlaybackUri(customUrl)
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                player.play()
                showVideoSourceDialog = false
                browserSelectedUrl = ""
            },
            onOpenBrowser = {
                showVideoSourceDialog = false
                showVideoBrowser = true
            },
            onSelectSdCardFile = {
                showVideoSourceDialog = false
                sdCardVideoPickerLauncher.launch(arrayOf("video/*", "*/*"))
            },
            onDismissRequest = {
                showVideoSourceDialog = false
                browserSelectedUrl = ""
            },
            initialCustomUrl = browserSelectedUrl
        )
    }

    // 5-1. 인앱 영상 브라우저 (WebView에서 영상 탐색 → URL 선택 후 VideoSourceDialog로 복귀)
    if (showVideoBrowser) {
        VideoBrowserScreen(
            onVideoSelected = { selectedUrl ->
                // 브라우저에서 선택한 URL을 저장하고, VideoSourceDialog로 돌아가서 입력란에 반영
                browserSelectedUrl = selectedUrl
                showVideoBrowser = false
                showVideoSourceDialog = true
            },
            onDismiss = { showVideoBrowser = false }
        )
    }

    // 6. RG Rotate 게임패드 실시간 OSD 플로팅 토스트 배너
    if (gamepadOsdMessage != null) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 54.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Gamepad,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = gamepadOsdMessage!!,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    if (showThemeDialog) {
        FullSettingsDialog(
            currentTheme = currentTheme,
            onSelectTheme = { selected ->
                ThemeManager.setTheme(context, selected)
                gamepadOsdMessage = "테마 변경: ${selected.title}"
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    // 7. M5Stick S3 블루투스 단어 전송 다이얼로그
    if (showM5StickDialog) {
        M5StickTransferDialog(
            allSubtitles = allVideoSubtitles,
            savedWords = savedWords,
            onDismiss = { showM5StickDialog = false }
        )
    }

    // 8. [L2 버튼] KONKR Advance 하드웨어 버튼 기능 안내 정보 창 (평소에는 숨김, L2 버튼 누르면 표시)
    if (showButtonGuideDialog) {
        GamepadButtonGuideDialog(
            isPlaying = isPlaying,
            isMuted = player.volume == 0f,
            isSentenceRepeatActive = isSentenceRepeatActive,
            isAutoPauseActive = shadowingAutoPause,
            showEnglishText = showEnglishText,
            showTranslation = showTranslation,
            onPlayPauseToggle = {
                if (player.isPlaying) {
                    player.pause()
                    isVideoControlsVisible = true
                } else {
                    player.play()
                    isVideoControlsVisible = false
                }
            },
            onGrammarClick = {
                showButtonGuideDialog = false
                val targetSub = currentSubtitle ?: getSeamlessSubtitleAtTime(currentTimeMs)
                if (targetSub.text.isNotBlank()) {
                    wasPlayingBeforePopup = player.isPlaying
                    if (player.isPlaying) player.pause()
                    selectedGrammarSubtitle = targetSub
                    showGrammarSheet = true
                }
            },
            onRepeatToggle = {
                isSentenceRepeatActive = !isSentenceRepeatActive
                if (isSentenceRepeatActive) {
                    val activeSub = currentSubtitle ?: findBestSentenceAtPosition(player.currentPosition)
                    repeatStartMs = activeSub.startMs
                    repeatEndMs = activeSub.endMs
                }
            },
            onAutoPauseToggle = {
                val nextState = !shadowingAutoPause
                AppSettingsManager.setShadowingAutoPause(context, nextState)
                gamepadOsdMessage = if (nextState) "한 문장 끝 자동 멈춤 ON (R2)" else "한 문장 끝 자동 멈춤 OFF (R2)"
            },
            onMuteToggle = {
                if (player.volume == 0f || TtsHelper.isMuted) {
                    player.volume = 1.0f
                    TtsHelper.isMuted = false
                } else {
                    player.volume = 0f
                    TtsHelper.isMuted = true
                    TtsHelper.stop()
                }
            },
            onPrevSentence = { goToPreviousSentence() },
            onNextSentence = { goToNextSentence() },
            onToggleEnglish = { showEnglishText = !showEnglishText },
            onToggleKorean = { showTranslation = !showTranslation },
            onDismiss = {
                showButtonGuideDialog = false
                gamepadOsdMessage = "버튼 기능 안내 창 닫기 (L2)"
            }
        )
    }
    }
}

@Composable
private fun GamepadButtonGuideDialog(
    isPlaying: Boolean,
    isMuted: Boolean,
    isSentenceRepeatActive: Boolean,
    isAutoPauseActive: Boolean,
    showEnglishText: Boolean,
    showTranslation: Boolean,
    onPlayPauseToggle: () -> Unit,
    onGrammarClick: () -> Unit,
    onRepeatToggle: () -> Unit,
    onAutoPauseToggle: () -> Unit,
    onMuteToggle: () -> Unit,
    onPrevSentence: () -> Unit,
    onNextSentence: () -> Unit,
    onToggleEnglish: () -> Unit,
    onToggleKorean: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BindDialogGamepadKeys(
            onDismiss = onDismiss,
            toggleCloseKeyCodes = setOf(
                android.view.KeyEvent.KEYCODE_BUTTON_L2,
                android.view.KeyEvent.KEYCODE_BUTTON_L1,
                android.view.KeyEvent.KEYCODE_PAGE_UP
            ),
            forwardPlaybackKeys = true
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // 헤더
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Gamepad,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🎮 KONKR Advance 버튼 기능 안내 (L2)",
                                fontSize = 13.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "물리 버튼을 누르거나 카드를 터치하면 즉시 작동합니다 (L2 / B 버튼으로 닫기)",
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDismiss() }
                    ) {
                        Text(
                            text = "L2 / 닫기 ✕",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // 2열 그리드로 버튼 기능 상세 안내 & 터치 실행 지원
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GuideActionCard(
                            keyBadge = "A",
                            title = "문장 해석 & 영문법 풀이",
                            desc = "현재 대사의 직독직해·문법 창 열기/닫기",
                            isActive = false,
                            onClick = onGrammarClick,
                            modifier = Modifier.weight(1f)
                        )
                        GuideActionCard(
                            keyBadge = "B",
                            title = if (isMuted) "음소거 중 (소리 켜기)" else "소리 켜짐 (음소거 토글)",
                            desc = "음소거 토글 / 열린 팝업 창 닫기",
                            isActive = isMuted,
                            onClick = onMuteToggle,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GuideActionCard(
                            keyBadge = "X",
                            title = if (isSentenceRepeatActive) "현재 문장 반복 [ON]" else "현재 문장 반복 [OFF]",
                            desc = "현재 영어 대사 구간을 반복 재생",
                            isActive = isSentenceRepeatActive,
                            onClick = onRepeatToggle,
                            modifier = Modifier.weight(1f)
                        )
                        GuideActionCard(
                            keyBadge = "Y",
                            title = if (isPlaying) "일시정지 (현재 재생 중)" else "영상 재생 (현재 정지됨)",
                            desc = "비디오 재생 및 일시정지 전환",
                            isActive = isPlaying,
                            onClick = onPlayPauseToggle,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GuideActionCard(
                            keyBadge = "◀ / ▶",
                            title = "이전 문장 / 다음 문장",
                            desc = "D-Pad 좌(◀) 이전 대사 · 우(▶) 다음 대사 이동",
                            isActive = false,
                            onClick = onPrevSentence,
                            modifier = Modifier.weight(1f)
                        )
                        GuideActionCard(
                            keyBadge = "R2",
                            title = if (isAutoPauseActive) "문장 끝 자동 멈춤 [ON]" else "문장 끝 자동 멈춤 [OFF]",
                            desc = "대사 끝날 때 자동 일시정지 (쉐도잉 / 따라 말하기)",
                            isActive = isAutoPauseActive,
                            onClick = onAutoPauseToggle,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GuideActionCard(
                            keyBadge = "Select",
                            title = if (showTranslation) "한글 번역 표시 [ON]" else "한글 번역 표시 [OFF]",
                            desc = "Select 버튼으로 한국어 번역 표시/숨김 전환",
                            isActive = showTranslation,
                            onClick = onToggleKorean,
                            modifier = Modifier.weight(1f)
                        )
                        GuideActionCard(
                            keyBadge = "Start (ST)",
                            title = if (showEnglishText) "영어 자막 표시 [ON]" else "영어 자막 표시 [OFF]",
                            desc = "Start 버튼으로 영어 문장 표시/숨김 전환",
                            isActive = showEnglishText,
                            onClick = onToggleEnglish,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GuideActionCard(
                            keyBadge = "▲ / ▼",
                            title = "±5초 이동 / 문법창 스크롤",
                            desc = "평소에는 +5초/-5초 탐색 · 문법창에서는 상하 스크롤",
                            isActive = false,
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        )
                        GuideActionCard(
                            keyBadge = "L2",
                            title = "버튼 기능 정보 창 열기/닫기",
                            desc = "평소에는 숨겨두고 L2 어깨 버튼을 누를 때만 표시",
                            isActive = true,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideActionCard(
    keyBadge: String,
    title: String,
    desc: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            0.9.dp,
            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ) {
                Text(
                    text = keyBadge,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = desc,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
