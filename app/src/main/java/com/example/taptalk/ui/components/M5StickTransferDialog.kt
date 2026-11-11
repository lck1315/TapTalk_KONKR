@file:Suppress("DEPRECATION")

package com.example.taptalk.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.taptalk.bluetooth.BleDeviceInfo
import com.example.taptalk.bluetooth.M5ConnectionState
import com.example.taptalk.bluetooth.M5StickManager
import com.example.taptalk.controller.BindDialogGamepadKeys
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.taptalk.data.KoreanWordDictionary
import com.example.taptalk.data.WordDictionaryHelper
import com.example.taptalk.model.SavedWord
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
@Composable
fun M5StickTransferDialog(
    allSubtitles: List<SubtitleItem>,
    savedWords: List<SavedWord>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val connectionState by M5StickManager.connectionState.collectAsState()
    val connectedDeviceName by M5StickManager.connectedDeviceName.collectAsState()
    val isSending by M5StickManager.isSending.collectAsState()
    val sendProgress by M5StickManager.sendProgress.collectAsState()
    val currentSendingWord by M5StickManager.currentSendingWord.collectAsState()

    val scannedBleDevices by M5StickManager.scannedBleDevices.collectAsState()
    val scannedDeviceInfoList by M5StickManager.scannedDeviceInfoList.collectAsState()
    val isScanning by M5StickManager.isScanning.collectAsState()
    val isBleSupported = remember { M5StickManager.isBleSupported(context) }

    val devNameMap = remember(scannedDeviceInfoList) {
        scannedDeviceInfoList.associate { it.address to it.displayName }
    }

    val prefs = remember { context.getSharedPreferences("taptalk_bluetooth", Context.MODE_PRIVATE) }
    var lastConnectedAddr by remember { mutableStateOf(prefs.getString("last_ble_addr", null)) }
    var lastConnectedName by remember { mutableStateOf(prefs.getString("last_ble_name", null)) }

    var pairedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var selectedDevice by remember { mutableStateOf<BluetoothDevice?>(null) }
    var showDevicePickerPopup by remember { mutableStateOf(false) }
    var connectingDeviceAddress by remember { mutableStateOf<String?>(null) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: 현재 영상 추출 단어, 1: 내 단어장 저장 단어
    var sendIntervalSec by remember { mutableFloatStateOf(prefs.getFloat("send_interval_sec", 0.5f)) }
    var clearFirst by remember { mutableStateOf(true) }
    var hasPermission by remember { mutableStateOf(true) }

    // 단어 리스트 전용 팝업 표시 여부
    var showWordListPopup by remember { mutableStateOf(false) }
    // M5Stick 화면/절전/자동넘김 설정 팝업 표시 여부
    var showM5SettingsDialog by remember { mutableStateOf(false) }
    // 4:3 시뮬레이션 팝업 다이얼로그 표시 여부
    var show4By3SimDialog by remember { mutableStateOf(false) }
    // 4:3 시뮬레이션 카드 펼침/접힘 상태
    var is4By3SimExpanded by remember { mutableStateOf(true) }

    // 권한 요청 런처
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        hasPermission = granted
        if (granted) {
            pairedDevices = M5StickManager.getPairedDevices(context)
            if (selectedDevice == null && pairedDevices.isNotEmpty()) {
                selectedDevice = pairedDevices.firstOrNull {
                    it.name?.contains("m5", ignoreCase = true) == true ||
                    it.name?.contains("stick", ignoreCase = true) == true ||
                    it.name?.contains("s3", ignoreCase = true) == true
                } ?: pairedDevices.first()
            }
        }
    }

    // 초기 권한 확인 및 페어링 기기 조회
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasConnect = androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            hasPermission = hasConnect
            if (!hasConnect) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                    )
                )
            } else {
                pairedDevices = M5StickManager.getPairedDevices(context)
            }
        } else {
            pairedDevices = M5StickManager.getPairedDevices(context)
        }

        if (selectedDevice == null && pairedDevices.isNotEmpty()) {
            selectedDevice = pairedDevices.firstOrNull {
                it.name?.contains("m5", ignoreCase = true) == true ||
                it.name?.contains("stick", ignoreCase = true) == true ||
                it.name?.contains("s3", ignoreCase = true) == true
            } ?: pairedDevices.first()
        }
    }

    // 영상 자막에서 추출된 단어 목록 (중복 제거 및 영한사전 매칭, 무조건 한글 번역 뜻이 검증된 단어만 추출)
    val extractedWords = remember(allSubtitles) {
        val wordSet = mutableSetOf<String>()
        val result = mutableListOf<WordDetail>()

        allSubtitles.forEach { sub ->
            val tokens = sub.text.replace(Regex("[\\r\\n\\t]+"), " ")
                .split(Regex("\\s+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            tokens.forEach { token ->
                val clean = token.lowercase().replace(Regex("[^a-zA-Z]"), "").trim()
                if ((clean.length >= 2 || clean == "i") && wordSet.add(clean)) {
                    val rawDisplay = token.replace(Regex("^[^a-zA-Z0-9']+"), "").replace(Regex("[^a-zA-Z0-9']+$"), "")
                    val genuineMeaning = KoreanWordDictionary.getGenuineKoreanMeaning(clean)
                        ?: KoreanWordDictionary.getGenuineKoreanMeaning(rawDisplay)

                    if (genuineMeaning != null) {
                        val baseLookup = KoreanWordDictionary.lookup(rawDisplay) ?: KoreanWordDictionary.lookup(clean)
                        val wordDetail = WordDetail(
                            word = if (clean == "i") "I" else rawDisplay.ifBlank { clean },
                            pronunciation = baseLookup?.pronunciation ?: "/$clean/",
                            partOfSpeech = baseLookup?.partOfSpeech ?: "단어",
                            meaning = genuineMeaning,
                            definition = baseLookup?.definition ?: "",
                            example = sub.text
                        )
                        result.add(wordDetail)
                    }
                }
            }
        }
        result
    }

    val savedWordDetails = remember(savedWords) {
        savedWords.mapNotNull { saved ->
            val genuine = KoreanWordDictionary.getGenuineKoreanMeaning(saved.wordDetail.word)
                ?: if (saved.wordDetail.meaning.any { it in '\uAC00'..'\uD7A3' } && !saved.wordDetail.meaning.equals(saved.wordDetail.word, ignoreCase = true)) saved.wordDetail.meaning else null
            if (genuine != null) {
                saved.wordDetail.copy(meaning = genuine)
            } else null
        }
    }

    val currentCandidateWords = if (selectedTab == 0) extractedWords else savedWordDetails

    // M5Stick S3 메모리 한계(50개)에 맞춘 50개 단위 분할 청크
    val wordChunks = remember(currentCandidateWords) {
        if (currentCandidateWords.isEmpty()) emptyList() else currentCandidateWords.chunked(50)
    }

    val selectedWords = remember(selectedTab, currentCandidateWords) {
        mutableStateListOf<WordDetail>().apply {
            if (currentCandidateWords.size > 50) {
                // 50개 초과 시 M5Stick S3 용량(최대 50개)에 맞춰 첫 세트(50개)를 기본 선택
                addAll(currentCandidateWords.take(50))
            } else {
                addAll(currentCandidateWords)
            }
        }
    }

    val handleConnectDevice: (BluetoothDevice, String) -> Unit = { dev, name ->
        connectingDeviceAddress = dev.address
        selectedDevice = dev
        coroutineScope.launch {
            val ok = M5StickManager.connect(context, dev)
            connectingDeviceAddress = null
            if (ok) {
                lastConnectedAddr = dev.address
                lastConnectedName = name
                prefs.edit()
                    .putString("last_ble_addr", dev.address)
                    .putString("last_ble_name", name)
                    .apply()
                showDevicePickerPopup = false
                Toast.makeText(context, "🎉 $name 연결 성공!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "❌ $name 연결 실패. 전원/BLE 상태를 확인하세요", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 블루투스 기기 선택 전용 팝업 다이얼로그 (새로운 개선 방식!)
    if (showDevicePickerPopup) {
        BluetoothDevicePickerDialog(
            context = context,
            pairedDevices = pairedDevices,
            scannedDeviceInfoList = scannedDeviceInfoList,
            isScanning = isScanning,
            connectingDeviceAddress = connectingDeviceAddress,
            onStartScan = { M5StickManager.startBleScan(context) },
            onStopScan = { M5StickManager.stopBleScan(context) },
            onConnect = { dev, name -> handleConnectDevice(dev, name) },
            onDismiss = { showDevicePickerPopup = false }
        )
    }

    // 단어 리스트 전용 팝업 다이얼로그 (사용자 요청: 별도 팝업으로 시원하게 목록 표시)
    if (showWordListPopup) {
        WordListSelectionDialog(
            extractedWords = extractedWords,
            savedWordDetails = savedWordDetails,
            selectedTab = selectedTab,
            onTabChanged = { selectedTab = it },
            selectedWords = selectedWords,
            onDismiss = { showWordListPopup = false }
        )
    }

    // M5Stick S3 화면 밝기 및 시간 설정 팝업
    if (showM5SettingsDialog) {
        M5StickSettingsDialog(
            context = context,
            onDismiss = { showM5SettingsDialog = false }
        )
    }

    // 4:3 시뮬레이션 전용 팝업 다이얼로그
    if (show4By3SimDialog) {
        M5Stick4By3SimulationDialog(
            selectedWords = selectedWords,
            isSending = isSending,
            currentSendingWord = currentSendingWord,
            connectionState = connectionState,
            onDismiss = { show4By3SimDialog = false }
        )
    }

    // 메인 M5Stick 블루투스 관리 다이얼로그
    Dialog(
        onDismissRequest = {
            if (!isSending) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BindDialogGamepadKeys(
            onDismiss = {
                if (!isSending) onDismiss()
            }
        )
        Card(
            modifier = Modifier
                .fillMaxWidth(0.99f)
                .fillMaxHeight(0.995f)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                // 1. 다이얼로그 헤더 (고정)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF00E5FF).copy(alpha = 0.18f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "M5Stick S3 단어 전송",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "블루투스 SPP / BLE로 단어를 기기에 전송합니다",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSending,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "닫기",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. 스크롤 가능한 본문 영역 (작은 화면이나 1:1 비율에서도 잘리지 않도록 verticalScroll 적용)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 블루투스 기기 연결 카드 (혁신적이고 깔끔한 디바이스 카드 방식)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (connectionState == M5ConnectionState.CONNECTED) Color(0xFF00B0FF).copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. 상태 헤더
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when (connectionState) {
                                            M5ConnectionState.CONNECTED -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                                            M5ConnectionState.CONNECTING -> Color(0xFFFF9800).copy(alpha = 0.2f)
                                            M5ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when (connectionState) {
                                                            M5ConnectionState.CONNECTED -> Color(0xFF4CAF50)
                                                            M5ConnectionState.CONNECTING -> Color(0xFFFF9800)
                                                            M5ConnectionState.DISCONNECTED -> Color(0xFF9E9E9E)
                                                        }
                                                    )
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = when (connectionState) {
                                                M5ConnectionState.CONNECTED -> "M5Stick S3 연결 완료 🟢"
                                                M5ConnectionState.CONNECTING -> "기기 연결 중... 🟠"
                                                M5ConnectionState.DISCONNECTED -> "M5Stick S3 미연결 ⚪"
                                            },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (connectionState) {
                                                M5ConnectionState.CONNECTED -> Color(0xFF4CAF50)
                                                M5ConnectionState.CONNECTING -> Color(0xFFFF9800)
                                                M5ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = if (connectionState == M5ConnectionState.CONNECTED) {
                                                "장치: ${connectedDeviceName ?: "M5Stick S3"} (BLE GATT 정상 통신 중)"
                                            } else {
                                                "버튼을 눌러 M5Stick S3를 검색 및 연결하세요"
                                            },
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isBleSupported) Color(0xFF00B0FF).copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = if (isBleSupported) "BLE 5.0" else "BLE 불가",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBleSupported) Color(0xFF00B0FF) else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // 2. 조작 영역 (연결 상태별 동적 UI)
                            if (connectionState == M5ConnectionState.CONNECTED) {
                                // [연결 상태일 때]: 기기 정보 카드 + [기기 변경] + [연결 해제]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showDevicePickerPopup = true },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.BluetoothSearching, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("다른 기기로 변경", fontSize = 11.5.sp)
                                    }

                                    Button(
                                        onClick = { M5StickManager.disconnect() },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text("연결 해제", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                // [미연결 상태일 때]
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // 1) 큼직한 '블루투스 기기 찾기 및 선택' Primary 버튼
                                    Button(
                                        onClick = { showDevicePickerPopup = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF00B0FF)
                                        ),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BluetoothSearching,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "🔍 블루투스 기기 찾기 및 선택",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }

                                    // 2) 최근 연결 기기 메모리 또는 선택된 기기가 있는 경우 빠른 연결 버튼
                                    val quickDevice = selectedDevice ?: pairedDevices.firstOrNull { it.address == lastConnectedAddr }
                                    val quickName = selectedDevice?.let { devNameMap[it.address] ?: it.name ?: it.address }
                                        ?: lastConnectedName

                                    if (quickName != null && quickDevice != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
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
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text("⚡ 최근 기기:", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.outline)
                                                    Text(quickName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }

                                                FilledTonalButton(
                                                    onClick = {
                                                        handleConnectDevice(quickDevice, quickName)
                                                    },
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(26.dp)
                                                ) {
                                                    if (connectingDeviceAddress == quickDevice.address) {
                                                        CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.5.dp)
                                                    } else {
                                                        Text("바로 연결", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2-1. 4:3 비율 M5Stick S3 화면 시뮬레이션 영역 (사용자 요청: 4:3 시뮬레이션 화면 추가)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                Text(
                                    text = "📺 4:3 화면 시뮬레이션 미리보기",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "4:3 LCD",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TextButton(
                                    onClick = { is4By3SimExpanded = !is4By3SimExpanded },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text(
                                        text = if (is4By3SimExpanded) "접기 ▲" else "펼치기 ▼",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                TextButton(
                                    onClick = { show4By3SimDialog = true },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("🔍 크게보기", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        AnimatedVisibility(visible = is4By3SimExpanded) {
                            M5Stick4By3SimulationCard(
                                selectedWords = selectedWords,
                                isSending = isSending,
                                currentSendingWord = currentSendingWord,
                                connectionState = connectionState,
                                onOpenFullDialog = { show4By3SimDialog = true }
                            )
                        }
                    }

                    // 3. 전송 대상 단어 요약 및 별도 팝업 열기 카드 (새로운 구조!)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "전송할 단어 목록",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedWords.size > 50) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "${selectedWords.size}개 선택됨" + if (selectedWords.size > 50) " (50개 초과⚠️)" else "",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (selectedTab == 0) {
                                    "🎬 현재 영상에서 추출된 단어 (${currentCandidateWords.size}개 중 ${selectedWords.size}개 선택)"
                                } else {
                                    "⭐ 내 단어장에 저장된 단어 (${currentCandidateWords.size}개 중 ${selectedWords.size}개 선택)"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // 50개 초과 시 알림 및 50개 자동 자르기 버튼
                            if (selectedWords.size > 50) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "⚠️ M5Stick S3는 최대 50개 단어만 지원합니다!",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = {
                                                val first50 = selectedWords.take(50).toList()
                                                selectedWords.clear()
                                                selectedWords.addAll(first50)
                                                Toast.makeText(context, "상위 50개 단어로 맞췄습니다", Toast.LENGTH_SHORT).show()
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Text("50개로 자르기", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // 50개 단위 분할 세트 선택 바 (50개 초과 시)
                            if (wordChunks.size > 1) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "📦 50개씩 분리 선택 (총 ${wordChunks.size}세트):",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "터치 시 즉시 50개 전환",
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        wordChunks.forEachIndexed { index, chunk ->
                                            val startIdx = index * 50 + 1
                                            val endIdx = startIdx + chunk.size - 1
                                            val isCurrent = selectedWords.size == chunk.size &&
                                                    selectedWords.firstOrNull()?.word == chunk.firstOrNull()?.word
                                            FilterChip(
                                                selected = isCurrent,
                                                onClick = {
                                                    selectedWords.clear()
                                                    selectedWords.addAll(chunk)
                                                    Toast.makeText(
                                                        context,
                                                        "✨ ${index + 1}세트 (${startIdx}~${endIdx}번, ${chunk.size}개) 선택됨!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                label = {
                                                    Text(
                                                        text = "${index + 1}세트 ($startIdx~$endIdx)",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = if (isCurrent) {
                                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                                } else null,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.height(28.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 전송 형식 안내 배너 (w 영어 / 한글 구조화 포맷)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("📝", fontSize = 12.sp)
                                    Column {
                                        Text(
                                            text = "전송 형식: w [영어단어] / [한글단어] (최대 25자 자동 최적화)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        val sample = selectedWords.firstOrNull()
                                        if (sample != null) {
                                            Text(
                                                text = "예시: ${M5StickManager.formatWordCommand(sample)}",
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // 팝업 열기 버튼 (사용자 요청: 단어 리스트를 별도 팝업에서 넓게 보기)
                            Button(
                                onClick = { showWordListPopup = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatListBulleted,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "단어 목록 상세 확인 및 직접 선택 (팝업)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // 전송 예정 단어 미리보기 (메인 창에서도 내용이 바로 보이도록 지원)
                            if (selectedWords.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "📋 전송 예정 단어 (상위 5개 미리보기):",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "총 ${selectedWords.size}개",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        selectedWords.take(5).forEachIndexed { idx, item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { showWordListPopup = true }
                                                    .padding(vertical = 1.5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${idx + 1}. ",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.outline
                                                )
                                                Text(
                                                    text = item.word,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "/ ${M5StickManager.trimKoreanMeaning(item.meaning, 25)}",
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        if (selectedWords.size > 5) {
                                            Text(
                                                text = "외 ${selectedWords.size - 5}개 더 있음 (터치하여 전체 확인/편집)",
                                                fontSize = 9.5.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clickable { showWordListPopup = true }
                                                    .padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 옵션: 기존 단어 clear 전체 삭제 후 전송 (기본 우선)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { clearFirst = !clearFirst }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Checkbox(
                                        checked = clearFirst,
                                        onCheckedChange = { clearFirst = it },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "시작할 때 기존 단어 전체 삭제 (clear) 후 전송",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    "기본 우선",
                                                    fontSize = 8.5.sp,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (clearFirst) {
                                                "깨끗한 단어장 관리를 위해 clear 명령을 우선 실행한 뒤 전송합니다"
                                            } else {
                                                "체크 해제됨: 기존 M5Stick 단어 목록 뒤에 누적해서 추가됩니다"
                                            },
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }

                            // M5Stick S3 원격 제어 툴바 (연결 시 상시 사용 가능)
                            if (connectionState == M5ConnectionState.CONNECTED) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "🎮 M5Stick S3 원격 제어 명령:",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val ok = M5StickManager.clearM5Words()
                                                    if (ok) Toast.makeText(context, "🧹 M5Stick 전체 삭제 완료 (clear)", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("🧹 전체 삭제 (clear)", fontSize = 10.5.sp)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val ok = M5StickManager.goToFirstWord()
                                                    if (ok) Toast.makeText(context, "⏮️ 1번 단어로 이동 완료 (first)", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("⏮️ 1번 단어 (first)", fontSize = 10.5.sp)
                                        }

                                        FilledTonalButton(
                                            onClick = { show4By3SimDialog = true },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("📺 4:3 시뮬레이터", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }

                                        FilledTonalButton(
                                            onClick = { showM5SettingsDialog = true },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("⚙️ 밝기/시간 설정 (bl, auto, time)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 4. 전송 진행 상태 바 (고정 하단)
                AnimatedVisibility(visible = isSending) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🚀 전송 중: ${sendProgress.first} / ${sendProgress.second}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            currentSendingWord?.let {
                                Text(
                                    text = it,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (sendProgress.second > 0) {
                                    sendProgress.first.toFloat() / sendProgress.second.toFloat()
                                } else 0f
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // 4-1. 전송 속도(간격) 초단위 조절 바
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "전송 속도:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "%.1f초".format(sendIntervalSec),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0.2f to "0.2s", 0.5f to "0.5s", 1.0f to "1.0s", 2.0f to "2.0s").forEach { (sec, label) ->
                            val isSel = kotlin.math.abs(sendIntervalSec - sec) < 0.05f
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.clickable {
                                    sendIntervalSec = sec
                                    prefs.edit().putFloat("send_interval_sec", sec).apply()
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // 미세 조정 [-] [+]
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                val next = (sendIntervalSec - 0.1f).coerceIn(0.1f, 5.0f)
                                sendIntervalSec = (kotlin.math.round(next * 10f) / 10f)
                                prefs.edit().putFloat("send_interval_sec", sendIntervalSec).apply()
                            }
                        ) {
                            Text("-", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                val next = (sendIntervalSec + 0.1f).coerceIn(0.1f, 5.0f)
                                sendIntervalSec = (kotlin.math.round(next * 10f) / 10f)
                                prefs.edit().putFloat("send_interval_sec", sendIntervalSec).apply()
                            }
                        ) {
                            Text("+", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 5. 하단 전송 실행 버튼
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSending) {
                        Button(
                            onClick = { M5StickManager.cancelSend() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("전송 중지", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                if (connectionState != M5ConnectionState.CONNECTED) {
                                    Toast.makeText(context, "먼저 M5Stick 블루투스를 연결해주세요", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (selectedWords.isEmpty()) {
                                    Toast.makeText(context, "전송할 단어를 1개 이상 선택해주세요", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                coroutineScope.launch {
                                    val wordsToSend = if (selectedWords.size > 50) {
                                        Toast.makeText(context, "M5Stick S3 용량(최대 50개)에 맞춰 상위 50개만 전송합니다", Toast.LENGTH_SHORT).show()
                                        selectedWords.take(50).toList()
                                    } else {
                                        selectedWords.toList()
                                    }

                                    val isSuccess = M5StickManager.transferWordList(
                                        wordList = wordsToSend,
                                        clearExisting = clearFirst,
                                        intervalSec = sendIntervalSec
                                    )
                                    if (isSuccess) {
                                        Toast.makeText(context, "🎉 ${wordsToSend.size}개 단어 전송 완료!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "단어 전송 중 오류 또는 취소되었습니다", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = connectionState == M5ConnectionState.CONNECTED && selectedWords.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedWords.size > 50) MaterialTheme.colorScheme.error else Color(0xFF00B0FF)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    selectedWords.isEmpty() -> "전송할 단어를 선택해주세요"
                                    selectedWords.size > 50 -> "M5Stick으로 50개 전송 (현재 ${selectedWords.size}개 선택됨)"
                                    else -> "M5Stick으로 ${selectedWords.size}개 단어 전송하기"
                                },
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 단어 리스트를 시원하고 넓게 보며 선택/해제/검색할 수 있는 독립 전용 팝업 다이얼로그
 */
@Composable
fun WordListSelectionDialog(
    extractedWords: List<WordDetail>,
    savedWordDetails: List<WordDetail>,
    selectedTab: Int,
    onTabChanged: (Int) -> Unit,
    selectedWords: androidx.compose.runtime.snapshots.SnapshotStateList<WordDetail>,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val currentList = if (selectedTab == 0) extractedWords else savedWordDetails

    // M5Stick S3 50개 단위 분할 세트
    val currentChunks = remember(currentList) {
        if (currentList.isEmpty()) emptyList() else currentList.chunked(50)
    }
    var selectedChunkFilter by remember(selectedTab, currentList) { mutableIntStateOf(-1) } // -1: 전체, 0: 1세트, 1: 2세트...

    val baseList = remember(currentList, selectedChunkFilter, currentChunks) {
        if (selectedChunkFilter in currentChunks.indices) {
            currentChunks[selectedChunkFilter]
        } else {
            currentList
        }
    }

    val filteredList = remember(baseList, searchQuery) {
        if (searchQuery.isBlank()) {
            baseList
        } else {
            val q = searchQuery.trim().lowercase()
            baseList.filter {
                it.word.lowercase().contains(q) || it.meaning.contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.99f)
                .fillMaxHeight(0.995f)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                // 1. [초슬림 1행] 타이틀 + 뱃지 + 세그먼트 탭 + 닫기버튼 올인원 (높이 ~32dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 좌측: 타이틀 및 선택 개수 뱃지
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "단어 선택",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedWords.size > 50) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${selectedWords.size}개",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedWords.size > 50) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // 중앙: 초슬림 세그먼트 탭
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val tab0Active = selectedTab == 0
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (tab0Active) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier.clickable { onTabChanged(0) }
                        ) {
                            Text(
                                text = "🎬 영상(${extractedWords.size})",
                                fontSize = 11.sp,
                                fontWeight = if (tab0Active) FontWeight.Bold else FontWeight.Normal,
                                color = if (tab0Active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        val tab1Active = selectedTab == 1
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (tab1Active) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier.clickable { onTabChanged(1) }
                        ) {
                            Text(
                                text = "⭐ 단어장(${savedWordDetails.size})",
                                fontSize = 11.sp,
                                fontWeight = if (tab1Active) FontWeight.Bold else FontWeight.Normal,
                                color = if (tab1Active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // 우측: 닫기 아이콘
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "닫기",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. [초슬림 2행] 컴팩트 검색창 + 전체선택 체크박스 + 초과 경고 (높이 ~32dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 슬림 검색창
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "단어/뜻 검색...",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "지우기",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { searchQuery = "" },
                                tint = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    // 전체선택 체크박스
                    val activeScopeList = baseList
                    val isAllActiveSelected = activeScopeList.isNotEmpty() && activeScopeList.all { item ->
                        selectedWords.any { it.word == item.word }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                if (isAllActiveSelected) {
                                    selectedWords.removeAll { sw -> activeScopeList.any { it.word == sw.word } }
                                } else {
                                    val toAdd = activeScopeList.filterNot { sw -> selectedWords.any { it.word == sw.word } }
                                    selectedWords.addAll(toAdd)
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = isAllActiveSelected,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    val toAdd = activeScopeList.filterNot { sw -> selectedWords.any { it.word == sw.word } }
                                    selectedWords.addAll(toAdd)
                                } else {
                                    selectedWords.removeAll { sw -> activeScopeList.any { it.word == sw.word } }
                                }
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (selectedChunkFilter == -1) "전체 (${activeScopeList.size})" else "${selectedChunkFilter + 1}세트",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // 50개 초과 시 초간단 "50개 자르기" 버튼
                    if (selectedWords.size > 50) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.clickable {
                                val first50 = selectedWords.take(50).toList()
                                selectedWords.clear()
                                selectedWords.addAll(first50)
                            }
                        ) {
                            Text(
                                text = "⚠️ 50개자르기",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 3. [초슬림 3행] 50개 세트 분할 칩 바 (50개 초과 시 한 줄 노출, 높이 ~26dp)
                if (currentChunks.size > 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "50개세트:",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.outline
                        )

                        // [전체] 칩
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selectedChunkFilter == -1) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.clickable { selectedChunkFilter = -1 }
                        ) {
                            Text(
                                text = "전체 (${currentList.size})",
                                fontSize = 10.5.sp,
                                fontWeight = if (selectedChunkFilter == -1) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedChunkFilter == -1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }

                        // 각 세트 칩들
                        currentChunks.forEachIndexed { index, chunk ->
                            val start = index * 50 + 1
                            val end = start + chunk.size - 1
                            val isSelected = selectedChunkFilter == index
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.clickable { selectedChunkFilter = index }
                            ) {
                                Text(
                                    text = "${index + 1}세트 ($start~$end)",
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // 선택 세트 일괄 담기 단축키
                        if (selectedChunkFilter in currentChunks.indices) {
                            val targetChunk = currentChunks[selectedChunkFilter]
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.clickable {
                                    selectedWords.clear()
                                    selectedWords.addAll(targetChunk)
                                }
                            ) {
                                Text(
                                    text = "✨ ${selectedChunkFilter + 1}세트만 선택",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 4. 단어 스크롤 리스트 (상단 다이어트로 대폭 넓어진 메인 영역!)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                        .padding(4.dp)
                ) {
                    if (filteredList.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "검색된 단어가 없습니다." else "등록된 단어가 없습니다.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(filteredList, key = { it.word }) { item ->
                                val isChecked = selectedWords.any { it.word == item.word }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .clickable {
                                            if (isChecked) {
                                                selectedWords.removeAll { it.word == item.word }
                                            } else {
                                                selectedWords.add(item)
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { check ->
                                            if (check) selectedWords.add(item)
                                            else selectedWords.removeAll { it.word == item.word }
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val cmdPreview = remember(item) { M5StickManager.formatWordCommand(item) }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.word,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = cmdPreview,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = M5StickManager.trimKoreanMeaning(item.meaning, 25),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 5. 하단 선택 완료 버튼 (슬림형)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(vertical = 0.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedWords.size > 50) "선택 완료 (${selectedWords.size}개 - M5Stick은 50개 권장)" else "선택 완료 (${selectedWords.size}개)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

/**
 * 블루투스 / BLE 기기를 시원하고 직관적으로 검색하고 한 번에 연결할 수 있는 전용 다이얼로그
 */
@Composable
fun BluetoothDevicePickerDialog(
    context: Context,
    pairedDevices: List<BluetoothDevice>,
    scannedDeviceInfoList: List<BleDeviceInfo>,
    isScanning: Boolean,
    connectingDeviceAddress: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnect: (BluetoothDevice, String) -> Unit,
    onDismiss: () -> Unit
) {
    // 팝업이 열리면 자동으로 주변 BLE 스캔 시작
    LaunchedEffect(Unit) {
        onStartScan()
    }

    // 팝업 닫힐 때 스캔 중지
    DisposableEffect(Unit) {
        onDispose {
            onStopScan()
        }
    }

    // M5Stick S3 관련 기기 (이름에 m5, stick, s3 포함) 우선 분류
    val m5Devices = remember(scannedDeviceInfoList, pairedDevices) {
        val list = mutableListOf<Pair<BluetoothDevice, String>>()
        scannedDeviceInfoList.forEach { info ->
            val name = info.displayName
            if (name.contains("m5", ignoreCase = true) ||
                name.contains("stick", ignoreCase = true) ||
                name.contains("s3", ignoreCase = true)
            ) {
                if (list.none { it.first.address == info.device.address }) {
                    list.add(Pair(info.device, name))
                }
            }
        }
        pairedDevices.forEach { dev ->
            val name = dev.name ?: ""
            if (name.contains("m5", ignoreCase = true) ||
                name.contains("stick", ignoreCase = true) ||
                name.contains("s3", ignoreCase = true)
            ) {
                if (list.none { it.first.address == dev.address }) {
                    list.add(Pair(dev, name))
                }
            }
        }
        list
    }

    // 기타 주변 BLE 기기
    val otherBleDevices = remember(scannedDeviceInfoList, m5Devices) {
        scannedDeviceInfoList.filter { info ->
            m5Devices.none { it.first.address == info.device.address }
        }
    }

    // 기타 페어링된 기기
    val otherPairedDevices = remember(pairedDevices, m5Devices) {
        pairedDevices.filter { dev ->
            m5Devices.none { it.first.address == dev.address }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.98f)
                .fillMaxHeight(0.96f)
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                // 1. 헤더 영역
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF00E5FF).copy(alpha = 0.18f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.BluetoothSearching,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "블루투스 기기 선택",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isScanning) "주변 BLE 기기를 실시간 탐색 중입니다..." else "원하는 기기를 터치하여 연결하세요",
                                fontSize = 11.sp,
                                color = if (isScanning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "닫기",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. 검색 컨트롤 바
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("주변 스캔 중...", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                            Text("스캔 대기", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            if (isScanning) onStopScan() else onStartScan()
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isScanning) Icons.Default.Stop else Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2-1. M5Stick BLE 활성화 안내 배너
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("💡", fontSize = 12.sp)
                        Text(
                            text = "M5Stick S3 기기에서 M5 버튼(A)을 5초간 길게 누르면 비프음과 함께 BLE가 켜집니다.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            lineHeight = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 3. 기기 리스트 (세로 스크롤)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1) 🎯 M5Stick S3 발견 기기 (최우선 추천 섹션)
                    if (m5Devices.isNotEmpty()) {
                        item {
                            Text(
                                text = "🎯 발견된 M5Stick S3 기기 (${m5Devices.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00B0FF)
                            )
                        }

                        items(m5Devices, key = { "m5_${it.first.address}" }) { (dev, devName) ->
                            val isConnectingThis = connectingDeviceAddress == dev.address
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isConnectingThis) {
                                        onConnect(dev, devName)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF00E5FF).copy(alpha = 0.12f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF00B0FF))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF00B0FF),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("M5", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                            }
                                        }

                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(devName, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color(0xFF00B0FF)
                                                ) {
                                                    Text(
                                                        "추천 기기",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = dev.address,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { onConnect(dev, devName) },
                                        enabled = !isConnectingThis,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B0FF)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        if (isConnectingThis) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                                        } else {
                                            Text("⚡ 연결", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(4.dp)) }
                    }

                    // 2) 📡 실시간 감지된 주변 BLE 기기
                    if (otherBleDevices.isNotEmpty()) {
                        item {
                            Text(
                                text = "📡 실시간 감지된 주변 BLE 기기 (${otherBleDevices.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(otherBleDevices, key = { "ble_${it.address}" }) { info ->
                            val isConnectingThis = connectingDeviceAddress == info.address
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isConnectingThis) {
                                        onConnect(info.device, info.displayName)
                                    },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bluetooth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )

                                        Column {
                                            Text(info.displayName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(info.address, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.outline)
                                                Text("• ${info.rssi} dBm", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onConnect(info.device, info.displayName) },
                                        enabled = !isConnectingThis,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        if (isConnectingThis) {
                                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                        } else {
                                            Text("연결", fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(4.dp)) }
                    }

                    // 3) 📋 페어링된 기기
                    if (otherPairedDevices.isNotEmpty()) {
                        item {
                            Text(
                                text = "📋 이 기기와 페어링된 블루투스 기기 (${otherPairedDevices.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(otherPairedDevices, key = { "paired_${it.address}" }) { dev ->
                            val devName = dev.name ?: dev.address
                            val isConnectingThis = connectingDeviceAddress == dev.address
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isConnectingThis) {
                                        onConnect(dev, devName)
                                    },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BluetoothConnected,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(devName, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(dev.address, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.outline)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onConnect(dev, devName) },
                                        enabled = !isConnectingThis,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        if (isConnectingThis) {
                                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                        } else {
                                            Text("연결", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 검색된 기기가 하나도 없을 때
                    if (m5Devices.isEmpty() && otherBleDevices.isEmpty() && otherPairedDevices.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                    Text(
                                        "주변 M5Stick 및 BLE 기기를 찾는 중...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        "M5Stick S3의 전원이 켜져 있고\nBLE 광고 중인지 확인해주세요.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4. 하단 닫기 버튼
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("취소 / 닫기", fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * M5Stick S3 시스템 설정 (화면 밝기 bl, 자동 넘김 간격 auto, 절전 꺼짐 시간 time) 제어 다이얼로그
 */
@Composable
fun M5StickSettingsDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var brightness by remember { mutableFloatStateOf(25f) } // 기본 표준 밝기 25 (0~255)
    var autoSeconds by remember { mutableFloatStateOf(3f) } // 기본 자동 넘김 3초
    var sleepMinutes by remember { mutableFloatStateOf(5f) } // 기본 절전 꺼짐 5분

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 헤더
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
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("⚙️ M5Stick S3 기기 설정", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "닫기")
                    }
                }

                // 1. 화면 밝기 (bl 0~255)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("💡 화면 백라이트 밝기 (bl)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${brightness.toInt()} / 255", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = 0f..255f,
                        onValueChangeFinished = {
                            coroutineScope.launch {
                                M5StickManager.setBrightness(brightness.toInt())
                            }
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("꺼짐 (0)", fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
                        Text("표준 (25)", fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
                        Text("최대 (255)", fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
                    }
                }

                // 2. 자동 넘김 간격 (auto 초)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("⏱️ 단어 자동 넘김 간격 (auto)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${autoSeconds.toInt()}초", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = autoSeconds,
                        onValueChange = { autoSeconds = it },
                        valueRange = 1f..30f,
                        steps = 28,
                        onValueChangeFinished = {
                            coroutineScope.launch {
                                M5StickManager.setAutoInterval(autoSeconds.toInt())
                            }
                        }
                    )
                }

                // 3. 절전 꺼짐 시간 (time 분)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("💤 슬림 모드 대기 시간 (time)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${sleepMinutes.toInt()}분 뒤 슬립", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = sleepMinutes,
                        onValueChange = { sleepMinutes = it },
                        valueRange = 1f..60f,
                        steps = 58,
                        onValueChangeFinished = {
                            coroutineScope.launch {
                                M5StickManager.setSleepTimeout(sleepMinutes.toInt())
                            }
                        }
                    )
                }

                // 적용 버튼
                Button(
                    onClick = {
                        coroutineScope.launch {
                            M5StickManager.setBrightness(brightness.toInt())
                            delay(80)
                            M5StickManager.setAutoInterval(autoSeconds.toInt())
                            delay(80)
                            M5StickManager.setSleepTimeout(sleepMinutes.toInt())
                            Toast.makeText(context, "M5Stick S3 설정 적용 완료!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("모든 설정 기기에 적용", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * 4:3 비율의 M5Stick S3 디스플레이 시뮬레이션 카드
 * 단어가 LCD 화면에 표현되는 모습을 4:3 비율 프레임으로 실시간 미리보기합니다.
 */
@Composable
fun M5Stick4By3SimulationCard(
    selectedWords: List<WordDetail>,
    isSending: Boolean,
    currentSendingWord: String?,
    connectionState: M5ConnectionState,
    onOpenFullDialog: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var simIndex by remember { mutableIntStateOf(0) }
    var isAutoPlay by remember { mutableStateOf(false) }

    // 전송 중일 경우, 전송 중인 단어에 맞춰 자동 동기화
    LaunchedEffect(isSending, currentSendingWord) {
        if (isSending && currentSendingWord != null && selectedWords.isNotEmpty()) {
            val idx = selectedWords.indexOfFirst { it.word == currentSendingWord }
            if (idx >= 0) {
                simIndex = idx
            }
        }
    }

    // 시뮬레이션 자동 플레이 타이머
    LaunchedEffect(isAutoPlay, selectedWords.size) {
        if (isAutoPlay && selectedWords.isNotEmpty()) {
            while (true) {
                delay(2000L)
                simIndex = (simIndex + 1) % selectedWords.size
            }
        }
    }

    // 단어 삭제 등으로 인덱스 범위 초과 방지
    val displayIndex = if (selectedWords.isNotEmpty()) simIndex.coerceIn(0, selectedWords.size - 1) else 0
    val currentWord = selectedWords.getOrNull(displayIndex)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1B1D28) // M5Stick S3 하드웨어 섀시 다크 아노다이징
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 시뮬레이터 타이틀 바
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (connectionState) {
                                    M5ConnectionState.CONNECTED -> Color(0xFF00E676)
                                    M5ConnectionState.CONNECTING -> Color(0xFFFFB300)
                                    M5ConnectionState.DISCONNECTED -> Color(0xFF757575)
                                }
                            )
                    )
                    Text(
                        text = "📱 M5Stick S3 4:3 디스플레이 시뮬레이터",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF00E5FF).copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "비율 4:3",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (onOpenFullDialog != null) {
                        IconButton(
                            onClick = onOpenFullDialog,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = "크게 보기",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // [4:3 비율 LCD 화면 미리보기 - 핵심 AspectRatio]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(10.dp))
                    .border(2.dp, Color(0xFF2A2D3D), RoundedCornerShape(10.dp))
                    .background(Color(0xFF08090E)) // OLED/LCD 스크린 베젤 백그라운드
                    .padding(10.dp)
            ) {
                if (currentWord != null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 1) 상태 표시 줄
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "M5Stick S3",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00E5FF)
                                )
                                Text(
                                    text = if (isSending) "• SENDING" else "• READY",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSending) Color(0xFFFFB300) else Color(0xFF8888AA)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF00B0FF).copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "${displayIndex + 1}/${selectedWords.size}",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00E5FF),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text("🔋98%", fontSize = 8.5.sp, color = Color(0xFF8888AA))
                            }
                        }

                        // 2) 메인 단어 표시 영역
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = currentWord.word,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (currentWord.pronunciation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${currentWord.pronunciation}  [${currentWord.partOfSpeech}]",
                                    fontSize = 11.sp,
                                    color = Color(0xFFFFD54F),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF182232),
                                modifier = Modifier.fillMaxWidth(0.95f)
                            ) {
                                Text(
                                    text = M5StickManager.trimKoreanMeaning(currentWord.meaning, 25),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF80D8FF),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 3) 커맨드 포맷 스트림 미리보기
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF10121A),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "CMD: ${M5StickManager.formatWordCommand(currentWord)}",
                                    fontSize = 9.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = Color(0xFF00E5FF).copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "4:3 LCD",
                                    fontSize = 8.sp,
                                    color = Color(0xFF666688)
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = null,
                                tint = Color(0xFF555577),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "선택된 단어가 없습니다",
                                fontSize = 12.sp,
                                color = Color(0xFF8888AA)
                            )
                            Text(
                                text = "목록에서 단어를 선택하면 4:3 화면에 시뮬레이션됩니다",
                                fontSize = 10.sp,
                                color = Color(0xFF666688)
                            )
                        }
                    }
                }
            }

            // 하단 조작 버튼
            if (selectedWords.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (selectedWords.isNotEmpty()) {
                                    simIndex = (simIndex - 1 + selectedWords.size) % selectedWords.size
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "이전", modifier = Modifier.size(12.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("이전", fontSize = 10.5.sp, color = Color.White)
                        }

                        OutlinedButton(
                            onClick = {
                                if (selectedWords.isNotEmpty()) {
                                    simIndex = (simIndex + 1) % selectedWords.size
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("다음", fontSize = 10.5.sp, color = Color.White)
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = "다음", modifier = Modifier.size(12.dp), tint = Color.White)
                        }
                    }

                    FilterChip(
                        selected = isAutoPlay,
                        onClick = { isAutoPlay = !isAutoPlay },
                        label = {
                            Text(
                                text = if (isAutoPlay) "⏸️ 재생 중" else "▶️ 4:3 자동 시뮬레이션",
                                fontSize = 10.sp,
                                fontWeight = if (isAutoPlay) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(28.dp)
                    )
                }
            }
        }
    }
}

/**
 * 4:3 비율의 M5Stick S3 디스플레이 시뮬레이션 전용 다이얼로그 팝업
 */
@Composable
fun M5Stick4By3SimulationDialog(
    selectedWords: List<WordDetail>,
    isSending: Boolean,
    currentSendingWord: String?,
    connectionState: M5ConnectionState,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Text("📺 M5Stick S3 4:3 화면 시뮬레이터", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "닫기")
                    }
                }

                M5Stick4By3SimulationCard(
                    selectedWords = selectedWords,
                    isSending = isSending,
                    currentSendingWord = currentSendingWord,
                    connectionState = connectionState
                )

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("닫기", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}



