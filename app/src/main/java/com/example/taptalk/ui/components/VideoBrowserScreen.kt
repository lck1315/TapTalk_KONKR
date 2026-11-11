package com.example.taptalk.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * 프리셋 영상 사이트 목록
 */
data class VideoSitePreset(
    val emoji: String,
    val name: String,
    val url: String
)

private val videoSitePresets = listOf(
    VideoSitePreset("🗣️", "영어회화", "https://m.youtube.com/results?search_query=english+conversation+practice+with+subtitles"),
    VideoSitePreset("🎬", "YouTube", "https://m.youtube.com"),
    VideoSitePreset("🎓", "TED", "https://www.ted.com/talks"),
    VideoSitePreset("📺", "BBC", "https://www.bbc.co.uk/learningenglish"),
    VideoSitePreset("✈️", "여행영어", "https://m.youtube.com/results?search_query=travel+english+conversation"),
    VideoSitePreset("💼", "비즈니스", "https://m.youtube.com/results?search_query=business+english+conversation"),
)

/**
 * YouTube 영상 URL 패턴을 감지하여 영상 URL을 추출하는 유틸
 */
private fun extractVideoUrl(url: String): String? {
    // YouTube 영상 페이지 패턴
    val youtubePatterns = listOf(
        Regex("(?:m\\.)?youtube\\.com/watch\\?v=([a-zA-Z0-9_-]+)"),
        Regex("youtu\\.be/([a-zA-Z0-9_-]+)"),
        Regex("(?:m\\.)?youtube\\.com/shorts/([a-zA-Z0-9_-]+)")
    )
    for (pattern in youtubePatterns) {
        val match = pattern.find(url)
        if (match != null) {
            return url
        }
    }

    // 일반 비디오 파일 URL (.mp4, .mkv, .avi, .mov, .webm 등)
    if (url.matches(Regex(".*\\.(mp4|mkv|avi|mov|webm|flv|ts|3gp|m4v|m3u8)(\\?.*)?$", RegexOption.IGNORE_CASE))) {
        return url
    }

    // TED Talks 패턴
    if (url.contains("ted.com/talks/") && !url.contains("/search")) {
        return url
    }

    return null
}

/**
 * URL이 영상 페이지인지 확인 (버튼 표시 여부 결정)
 */
private fun isVideoPage(url: String): Boolean {
    return extractVideoUrl(url) != null
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoBrowserScreen(
    onVideoSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentUrl by remember { mutableStateOf("https://m.youtube.com") }
    var pageTitle by remember { mutableStateOf("로딩 중...") }
    var isLoading by remember { mutableStateOf(true) }
    var detectedVideoUrl by remember { mutableStateOf<String?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var isApplying by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // URL 변경 시 영상 감지
    LaunchedEffect(currentUrl) {
        detectedVideoUrl = extractVideoUrl(currentUrl)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.98f)
                .fillMaxHeight(0.95f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ─── 1. 상단 네비게이션 바 ───
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // 상단 툴바: 닫기 + 제목 + 선택 버튼
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 닫기 버튼
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "닫기",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 뒤로/앞으로
                            IconButton(
                                onClick = { webView?.goBack() },
                                enabled = canGoBack,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.ArrowBack,
                                    contentDescription = "뒤로",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (canGoBack) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outline
                                )
                            }

                            IconButton(
                                onClick = { webView?.goForward() },
                                enabled = canGoForward,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.ArrowForward,
                                    contentDescription = "앞으로",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (canGoForward) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outline
                                )
                            }

                            // URL/제목 표시
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = pageTitle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentUrl,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }

                            // 새로고침
                            IconButton(
                                onClick = { webView?.reload() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (isLoading) Icons.Default.Close else Icons.Default.Refresh,
                                    contentDescription = "새로고침",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // 상단 URL 바로 우측 "이 영상 선택" 적용 버튼
                            AnimatedVisibility(
                                visible = detectedVideoUrl != null,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally()
                            ) {
                                Button(
                                    onClick = {
                                        detectedVideoUrl?.let { url ->
                                            isApplying = true
                                            coroutineScope.launch {
                                                kotlinx.coroutines.delay(350)
                                                onVideoSelected(url)
                                            }
                                        }
                                    },
                                    enabled = !isApplying,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isApplying) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .padding(start = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isApplying) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isApplying) "적용 완료" else "이 영상 선택",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // 상단 URL 바로 아래 "🎬 감지된 동영상 선택하여 적용하기" 강조 메인 배너
                        AnimatedVisibility(
                            visible = detectedVideoUrl != null,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                color = if (isApplying) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isApplying) {
                                        detectedVideoUrl?.let { url ->
                                            isApplying = true
                                            coroutineScope.launch {
                                                kotlinx.coroutines.delay(350)
                                                onVideoSelected(url)
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isApplying) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = if (isApplying) "🎉 [적용 완료] 플레이어로 바로 연결합니다!" else "🎬 감지된 동영상 선택하여 플레이어 적용",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = currentUrl,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            detectedVideoUrl?.let { url ->
                                                isApplying = true
                                                coroutineScope.launch {
                                                    kotlinx.coroutines.delay(350)
                                                    onVideoSelected(url)
                                                }
                                            }
                                        },
                                        enabled = !isApplying,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(
                                            text = if (isApplying) "적용 완료" else "선택 적용",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // 로딩 프로그레스 바
                        if (isLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // 빠른 사이트 접속 버튼들
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            videoSitePresets.forEach { preset ->
                                AssistChip(
                                    onClick = {
                                        webView?.loadUrl(preset.url)
                                    },
                                    label = {
                                        Text(
                                            "${preset.emoji} ${preset.name}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.height(26.dp)
                                )
                            }
                        }
                    }
                }

                // ─── 2. WebView 영역 ───
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val context = LocalContext.current

                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    setSupportZoom(true)
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                    userAgentString = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        isLoading = true
                                        url?.let { currentUrl = it }
                                        canGoBack = view?.canGoBack() ?: false
                                        canGoForward = view?.canGoForward() ?: false
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isLoading = false
                                        url?.let { currentUrl = it }
                                        view?.title?.let { pageTitle = it }
                                        canGoBack = view?.canGoBack() ?: false
                                        canGoForward = view?.canGoForward() ?: false
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString() ?: return false
                                        // 외부 앱으로 이동하는 intent는 차단
                                        if (url.startsWith("intent://") || url.startsWith("market://")) {
                                            return true
                                        }
                                        return false
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        title?.let { pageTitle = it }
                                    }
                                }

                                loadUrl("https://m.youtube.com")
                                webView = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )


                }
            }
        }
    }
}
