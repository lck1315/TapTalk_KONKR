package com.example.taptalk.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.taptalk.model.WordDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

enum class M5ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

/**
 * M5Stick BLE 디바이스 정보 래퍼 (디바이스 + 광고 패킷 이름)
 */
data class BleDeviceInfo(
    val device: BluetoothDevice,
    val displayName: String,
    val address: String,
    val rssi: Int
)

object M5StickManager {

    // Classic Bluetooth SPP UUID
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    // 표준 Nordic UART Service (NUS) 및 ESP32 BLE UART 호환 UUID
    private val NORDIC_UART_SERVICE: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
    private val NORDIC_UART_RX_CHAR: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E") // Phone -> M5 (Write)
    private val NORDIC_UART_TX_CHAR: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E") // M5 -> Phone (Notify)

    // Classic SPP용 스트림
    private var socket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null

    // BLE GATT용
    private var bluetoothGatt: BluetoothGatt? = null
    private var gattTxCharacteristic: BluetoothGattCharacteristic? = null
    private var currentMtu: Int = 23 // 기본 ATT MTU

    private val _connectionState = MutableStateFlow(M5ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<M5ConnectionState> = _connectionState.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _logs = MutableSharedFlow<String>(extraBufferCapacity = 100)
    val logs: SharedFlow<String> = _logs.asSharedFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _sendProgress = MutableStateFlow(Pair(0, 0)) // (current, total)
    val sendProgress: StateFlow<Pair<Int, Int>> = _sendProgress.asStateFlow()

    private val _currentSendingWord = MutableStateFlow<String?>(null)
    val currentSendingWord: StateFlow<String?> = _currentSendingWord.asStateFlow()

    // BLE 스캔 목록 (하위 호환용 BluetoothDevice 리스트)
    private val _scannedBleDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val scannedBleDevices: StateFlow<List<BluetoothDevice>> = _scannedBleDevices.asStateFlow()

    // 상세 정보 포함 스캔 목록
    private val _scannedDeviceInfoList = MutableStateFlow<List<BleDeviceInfo>>(emptyList())
    val scannedDeviceInfoList: StateFlow<List<BleDeviceInfo>> = _scannedDeviceInfoList.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var bleScanCallback: ScanCallback? = null
    private var cancelSendRequested = false

    // GATT Write 완료 동기화를 위한 Latch
    @Volatile
    private var writeLatch: CountDownLatch? = null

    /**
     * RG Rotate 및 기기에서 BLE(Bluetooth Low Energy)를 지원하는지 점검
     */
    fun isBleSupported(context: Context): Boolean {
        val pm = context.packageManager
        val hasBleFeature = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter ?: BluetoothAdapter.getDefaultAdapter()
        return hasBleFeature && adapter != null
    }

    private fun getBluetoothAdapter(context: Context): BluetoothAdapter? {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return bm?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<BluetoothDevice> {
        val adapter = getBluetoothAdapter(context) ?: return emptyList()
        return try {
            adapter.bondedDevices?.toList() ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startBleScan(context: Context) {
        val adapter = getBluetoothAdapter(context)
        if (adapter == null || !adapter.isEnabled) {
            _logs.tryEmit("⚠️ [BLE] 블루투스가 꺼져있거나 사용 불가능한 상태입니다.")
            return
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _logs.tryEmit("⚠️ [BLE] BLE 스캐너를 초기화할 수 없습니다. 블루투스 설정을 확인해주세요.")
            return
        }

        _scannedBleDevices.value = emptyList()
        _scannedDeviceInfoList.value = emptyList()
        _isScanning.value = true
        _logs.tryEmit("🔍 [BLE] M5Stick S3 및 주변 BLE 기기 정밀 검색 시작...")

        val discoveredMap = mutableMapOf<String, BleDeviceInfo>()

        bleScanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                val device = result?.device ?: return
                val address = device.address ?: return
                
                // 1. 광고 패킷 내 서비스 UUID 확인 (Nordic UART Service 감지)
                val uuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString().uppercase() } ?: emptyList()
                val isNordicUartService = uuids.any { it.contains("6E400001") }

                // 2. 광고 패킷 이름 우선 확인 후 device.name 확인
                val scanName = result.scanRecord?.deviceName
                val deviceName = try { device.name } catch (_: SecurityException) { null }
                
                val resolvedName = when {
                    !scanName.isNullOrBlank() -> scanName
                    !deviceName.isNullOrBlank() -> deviceName
                    isNordicUartService -> "M5Stick (M5S3 BLE)"
                    else -> "알 수 없는 기기 ($address)"
                }

                val isM5 = isNordicUartService ||
                           resolvedName.contains("m5", ignoreCase = true) ||
                           resolvedName.contains("stick", ignoreCase = true) ||
                           resolvedName.contains("s3", ignoreCase = true)

                if (!discoveredMap.containsKey(address) || (isM5 && !discoveredMap[address]!!.displayName.contains("M5", ignoreCase = true))) {
                    val info = BleDeviceInfo(
                        device = device,
                        displayName = resolvedName,
                        address = address,
                        rssi = result.rssi
                    )
                    discoveredMap[address] = info
                    // M5Stick 기기를 최상단에 오도록 정렬
                    _scannedDeviceInfoList.value = discoveredMap.values.sortedByDescending { 
                        it.displayName.contains("m5", ignoreCase = true) || it.displayName.contains("s3", ignoreCase = true) 
                    }
                    _scannedBleDevices.value = _scannedDeviceInfoList.value.map { it.device }

                    if (isM5) {
                        _logs.tryEmit("🎯 [M5Stick 발견!] $resolvedName ($address, RSSI: ${result.rssi}dBm)")
                    } else {
                        _logs.tryEmit("📡 [BLE 발견] $resolvedName ($address)")
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                _isScanning.value = false
                _logs.tryEmit("❌ [BLE] 검색 실패 (에러 코드: $errorCode)")
            }
        }

        try {
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, bleScanCallback)
        } catch (e: Exception) {
            _isScanning.value = false
            _logs.tryEmit("❌ [BLE] 검색 시작 오류: ${e.localizedMessage}")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleScan(context: Context) {
        if (!_isScanning.value) return
        val adapter = getBluetoothAdapter(context)
        val scanner = adapter?.bluetoothLeScanner
        if (scanner != null && bleScanCallback != null) {
            try {
                scanner.stopScan(bleScanCallback)
            } catch (_: Exception) {}
        }
        bleScanCallback = null
        _isScanning.value = false
        _logs.tryEmit("🛑 [BLE] 주변 기기 검색 완료/중지")
    }

    /**
     * M5Stick S3 및 블루투스 디바이스 연결
     * ESP32-S3는 Classic BT(BR/EDR)가 없고 BLE 전용이므로,
     * BLE 장치 또는 M5 관련 장치인 경우 즉시 BLE GATT 프로토콜로 직행합니다!
     */
    @SuppressLint("MissingPermission")
    suspend fun connect(context: Context, device: BluetoothDevice): Boolean {
        // 1. 진행 중인 스캔 중단 및 칩셋 안정 대기 (GATT 133 방지의 핵심)
        stopBleScan(context)
        delay(400)

        return withContext(Dispatchers.IO) {
            _connectionState.value = M5ConnectionState.CONNECTING
            val rawName = try { device.name } catch (_: SecurityException) { null }
            val devName = rawName ?: device.address
            _connectedDeviceName.value = devName
            _logs.tryEmit("⚡ [연결] $devName 연결 시도 중...")

            val adapter = getBluetoothAdapter(context)
            try {
                adapter?.cancelDiscovery()
            } catch (_: Exception) {}

            // 기존 잔여 연결 완전 정리
            disconnectInternal()
            delay(200)

            // 기기 유형 판단
            // ESP32-S3 기반 M5Stick은 DEVICE_TYPE_LE이며 Classic Bluetooth SPP가 하드웨어적으로 없습니다.
            val deviceType = try { device.type } catch (_: SecurityException) { BluetoothDevice.DEVICE_TYPE_UNKNOWN }
            val isLikelyBle = deviceType == BluetoothDevice.DEVICE_TYPE_LE ||
                    deviceType == BluetoothDevice.DEVICE_TYPE_UNKNOWN ||
                    deviceType == BluetoothDevice.DEVICE_TYPE_DUAL ||
                    (rawName != null && (rawName.contains("m5", ignoreCase = true) ||
                                         rawName.contains("stick", ignoreCase = true) ||
                                         rawName.contains("s3", ignoreCase = true) ||
                                         rawName.contains("ble", ignoreCase = true)))

            var success = false

            if (isLikelyBle) {
                _logs.tryEmit("💡 [BLE 감지] ESP32-S3 BLE GATT 최적화 모드로 연결 시도...")
                success = connectBleGatt(context, device, retryCount = 1)
            } else if (deviceType == BluetoothDevice.DEVICE_TYPE_CLASSIC) {
                _logs.tryEmit("💡 [Classic BT] 레거시 SPP 프로토콜 연결 시도...")
                success = connectClassicSpp(device)
                if (!success) {
                    _logs.tryEmit("🔄 SPP 실패 -> BLE GATT로 대체 연결 시도...")
                    success = connectBleGatt(context, device, retryCount = 1)
                }
            } else {
                _logs.tryEmit("💡 BLE GATT 우선 연결 시도...")
                success = connectBleGatt(context, device, retryCount = 1)
                if (!success) {
                    _logs.tryEmit("🔄 BLE 실패 -> Classic SPP 대체 연결 시도...")
                    success = connectClassicSpp(device)
                }
            }

            if (success) {
                _connectionState.value = M5ConnectionState.CONNECTED
                _logs.tryEmit("🎉 [연결 성공] $devName 과 정상 연결되었습니다!")
            } else {
                disconnect()
                _logs.tryEmit("❌ [연결 실패] $devName 연결에 실패했습니다.")
                _logs.tryEmit("💡 [안내] M5Stick S3 화면에서 M5 버튼(A버튼)을 5초간 길게 눌러 BLE가 켜져 있는지 확인해주세요.")
            }
            success
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectClassicSpp(device: BluetoothDevice): Boolean {
        return try {
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket?.connect()
            inputStream = socket?.inputStream
            outputStream = socket?.outputStream
            true
        } catch (_: Exception) {
            try {
                val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                socket = m.invoke(device, 1) as BluetoothSocket
                socket?.connect()
                inputStream = socket?.inputStream
                outputStream = socket?.outputStream
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * BLE GATT 연결 (안드로이드 최신 안정성 패턴 적용 + MainThread connectGatt + 재시도 지원)
     */
    @SuppressLint("MissingPermission")
    private suspend fun connectBleGatt(context: Context, device: BluetoothDevice, retryCount: Int): Boolean {
        var gattSuccess = false
        val latch = CountDownLatch(1)
        currentMtu = 23

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                    _logs.tryEmit("📡 [BLE GATT] 물리 연결 성공! 서비스 목록 탐색 중...")
                    // 안드로이드 BLE 베스트 프랙티스: 서비스 탐색(discoverServices)을 먼저 완료한 후 MTU를 요청
                    try {
                        gatt?.discoverServices()
                    } catch (e: Exception) {
                        _logs.tryEmit("⚠️ [BLE GATT] discoverServices 호출 예외: ${e.message}")
                        latch.countDown()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                    _logs.tryEmit("⚠️ [BLE GATT] 연결 끊김 또는 상태 오류 (status: $status, newState: $newState)")
                    try {
                        gatt?.close()
                    } catch (_: Exception) {}
                    if (bluetoothGatt == gatt) {
                        bluetoothGatt = null
                    }
                    gattSuccess = false
                    latch.countDown()
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    currentMtu = mtu
                    _logs.tryEmit("📦 [BLE GATT] MTU 확장 성공: ${mtu}바이트 (고속 전송 활성화)")
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && gatt != null) {
                    bluetoothGatt = gatt
                    // 1. Nordic UART Service 우선 탐색 (M5StickS3 공식 UUID)
                    var writeChar: BluetoothGattCharacteristic? = null
                    val nordicService = gatt.getService(NORDIC_UART_SERVICE)
                    if (nordicService != null) {
                        writeChar = nordicService.getCharacteristic(NORDIC_UART_RX_CHAR)
                        if (writeChar != null) {
                            _logs.tryEmit("✅ [BLE GATT] Nordic UART 특성(RX Write: 6E400002) 바인딩 성공")
                        }
                    }

                    // 2. 만약 Nordic UART가 아니라면 전송 가능한 Characteristic 탐색
                    if (writeChar == null) {
                        for (service in gatt.services) {
                            for (char in service.characteristics) {
                                val props = char.properties
                                val canWrite = (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) ||
                                        (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0)
                                if (canWrite) {
                                    writeChar = char
                                    _logs.tryEmit("✅ [BLE GATT] 범용 전송 특성 발견: ${char.uuid}")
                                    break
                                }
                            }
                            if (writeChar != null) break
                        }
                    }

                    if (writeChar != null) {
                        gattTxCharacteristic = writeChar
                        gattSuccess = true
                        _logs.tryEmit("🚀 [BLE GATT] M5Stick 데이터 송수신 파이프라인 준비 완료!")
                        // 서비스 탐색 및 바인딩 완료 후 MTU 256 요청 (전송 청크 효율 극대화)
                        try {
                            gatt.requestMtu(256)
                        } catch (_: Exception) {}
                    } else {
                        _logs.tryEmit("⚠️ [BLE GATT] 쓰기 가능한 Characteristic을 찾지 못했습니다.")
                        gattSuccess = false
                    }
                } else {
                    _logs.tryEmit("❌ [BLE GATT] 서비스 디스커버리 실패 (status: $status)")
                    gattSuccess = false
                }
                latch.countDown()
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt?,
                characteristic: BluetoothGattCharacteristic?,
                status: Int
            ) {
                writeLatch?.countDown()
            }
        }

        try {
            // Android BLE 공식 권장: connectGatt는 반드시 Main Thread에서 호출해야 콜백 핸들러가 누락되지 않음
            withContext(Dispatchers.Main) {
                bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
                } else {
                    device.connectGatt(context, false, gattCallback)
                }
            }
            latch.await(8, TimeUnit.SECONDS)
        } catch (e: Exception) {
            _logs.tryEmit("❌ [BLE GATT] connectGatt 예외: ${e.localizedMessage}")
            gattSuccess = false
        }

        // 1회 실패 시 자동 재시도
        if (!gattSuccess && retryCount > 0) {
            _logs.tryEmit("🔄 [BLE GATT] 연결 재시도 중 (GATT 캐시 정리 및 재시도)...")
            disconnectInternal()
            delay(500)
            return connectBleGatt(context, device, retryCount - 1)
        }

        return gattSuccess
    }

    private fun disconnectInternal() {
        try {
            inputStream?.close()
            outputStream?.close()
            socket?.close()
        } catch (_: Exception) {}
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) {}

        inputStream = null
        outputStream = null
        socket = null
        bluetoothGatt = null
        gattTxCharacteristic = null
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        cancelSend()
        try {
            inputStream?.close()
            outputStream?.close()
            socket?.close()
        } catch (_: Exception) {}
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) {}

        inputStream = null
        outputStream = null
        socket = null
        bluetoothGatt = null
        gattTxCharacteristic = null

        _connectionState.value = M5ConnectionState.DISCONNECTED
        _connectedDeviceName.value = null
        _logs.tryEmit("🔌 [블루투스] 연결이 해제되었습니다.")
    }

    /**
     * BLE GATT 및 Classic SPP 양쪽 모두를 완벽하게 지원하는 데이터 전송 함수
     */
    @SuppressLint("MissingPermission")
    suspend fun sendRaw(data: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val bytes = data.toByteArray(Charsets.UTF_8)

                // 1. Classic SPP 전송
                if (outputStream != null) {
                    outputStream?.write(bytes)
                    outputStream?.flush()
                    return@withContext true
                }

                // 2. BLE GATT 전송
                val gatt = bluetoothGatt
                val char = gattTxCharacteristic
                if (gatt != null && char != null) {
                    // MTU 기준 청크 크기 계산 (헤더 3바이트 제외, 안전하게 최대 120바이트)
                    val chunkSize = (currentMtu - 3).coerceIn(20, 120)
                    var offset = 0

                    while (offset < bytes.size) {
                        val length = (bytes.size - offset).coerceAtMost(chunkSize)
                        val chunk = bytes.copyOfRange(offset, offset + length)

                        writeLatch = CountDownLatch(1)

                        val writeType = if ((char.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
                            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                        } else {
                            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                        }

                        val writeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeCharacteristic(char, chunk, writeType) == BluetoothGatt.GATT_SUCCESS
                        } else {
                            @Suppress("DEPRECATION")
                            char.value = chunk
                            @Suppress("DEPRECATION")
                            char.writeType = writeType
                            @Suppress("DEPRECATION")
                            gatt.writeCharacteristic(char)
                        }

                        if (!writeOk) {
                            _logs.tryEmit("❌ [BLE GATT] 패킷 쓰기 실패")
                            return@withContext false
                        }

                        // Response 모드일 때 콜백 대기, No Response 모드일 때 약간의 딜레이
                        if (writeType == BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) {
                            writeLatch?.await(500, TimeUnit.MILLISECONDS)
                        } else {
                            delay(25)
                        }

                        offset += length
                    }
                    return@withContext true
                }

                _logs.tryEmit("⚠️ 전송할 통신 채널(SPP 또는 BLE GATT)이 열려있지 않습니다.")
                false
            } catch (e: Exception) {
                _logs.tryEmit("❌ 전송 실패: ${e.localizedMessage}")
                disconnect()
                false
            }
        }
    }

    suspend fun clearM5Words(): Boolean {
        _logs.tryEmit("🧹 [M5Stick] 단어 전체 삭제 명령 (clear) 전송")
        val ok = sendRaw("clear\r\n")
        delay(350) // M5Stick 내부 플래시 메모리 초기화 대기
        return ok
    }

    suspend fun goToFirstWord(): Boolean {
        _logs.tryEmit("⏮️ [M5Stick] 첫 번째 단어로 이동 명령 (first) 전송")
        return sendRaw("first\r\n")
    }

    suspend fun setBrightness(level: Int): Boolean {
        val clamped = level.coerceIn(0, 255)
        _logs.tryEmit("💡 [M5Stick] 화면 밝기 설정 (bl $clamped)")
        return sendRaw("bl $clamped\r\n")
    }

    suspend fun setAutoInterval(seconds: Int): Boolean {
        val clamped = seconds.coerceIn(1, 60)
        _logs.tryEmit("⏱️ [M5Stick] 자동 넘김 간격 설정 (auto $clamped 초)")
        return sendRaw("auto $clamped\r\n")
    }

    suspend fun setSleepTimeout(minutes: Int): Boolean {
        val clamped = minutes.coerceIn(1, 120)
        _logs.tryEmit("💤 [M5Stick] 절전 꺼짐 시간 설정 (time $clamped 분)")
        return sendRaw("time $clamped\r\n")
    }

    /**
     * M5Stick S3 화면(135x240)에 맞춰 한글 뜻을 25자 이내로 자연스럽게 정제
     * 단어나 문장이 중간에 어색하게 끊기지 않도록 쉼표/어절 단위로 지능적 조절
     */
    fun trimKoreanMeaning(meaning: String, maxChars: Int = 25): String {
        // 1. 개행문자, 슬래시, 다중 공백 정리
        val cleaned = meaning.trim()
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("/", ",")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (cleaned.length <= maxChars) {
            return cleaned
        }

        // 2. 괄호 부가설명 '(...)', '[...]' 제거 후 25자 이하인지 검사
        val withoutBrackets = cleaned
            .replace(Regex("\\([^)]*\\)"), "")
            .replace(Regex("\\[[^]]*\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (withoutBrackets.isNotEmpty() && withoutBrackets.length <= maxChars) {
            return withoutBrackets.trimEnd(',', '.', ' ', ';')
        }

        val target = if (withoutBrackets.isNotEmpty()) withoutBrackets else cleaned

        // 3. 쉼표(,)나 세미콜론(;)으로 구분된 의미 단위가 있는 경우
        val delimiter = if (target.contains(";")) ";" else ","
        if (target.contains(delimiter)) {
            val parts = target.split(delimiter).map { it.trim() }.filter { it.isNotEmpty() }
            val resultParts = mutableListOf<String>()
            var curLen = 0
            for (part in parts) {
                val extra = if (resultParts.isEmpty()) 0 else 2
                if (curLen + part.length + extra <= maxChars) {
                    resultParts.add(part)
                    curLen += part.length + extra
                } else {
                    break
                }
            }
            if (resultParts.isNotEmpty()) {
                return resultParts.joinToString(", ").trimEnd(',', '.', ' ', ';')
            }
        }

        // 4. 문장/긴 어절 형태: 25자 이내에서 가장 자연스러운 어절(공백) 경계에서 자르기
        val sub = target.take(maxChars)
        val lastSpace = sub.lastIndexOf(' ')
        if (lastSpace >= 8) { // 최소 8자 이상 의미가 있을 때 어절 단위로 끊기
            return sub.substring(0, lastSpace).trimEnd(',', '.', ' ', ';')
        }

        return sub.trimEnd(',', '.', ' ', ';')
    }

    /**
     * M5Stick S3 단어 추가 명령 포맷팅 (공식 스펙: w [영어단어] / [한글단어])
     * 슬래시(/)를 기준으로 앞/뒤 한글-영어 전환 단어로 M5Stick에 등록됩니다.
     * 한글단어(뜻)는 M5Stick 화면 규격(135x240)을 넘기지 않도록 25자 이내로 자연스럽게 정제됩니다.
     * 무조건 한글(가-힣)이 포함되어야 하며, 영단어 단순 반복이나 발음 표기는 차단됩니다.
     */
    fun formatWordCommand(wordDetail: WordDetail, maxKoreanLength: Int = 25): String {
        val english = wordDetail.word.trim().replace("/", "").replace("\r", "").replace("\n", "")
        var korean = trimKoreanMeaning(wordDetail.meaning, maxKoreanLength)

        if (korean.isBlank() || !korean.any { it in '\uAC00'..'\uD7A3' } || korean.equals(english, ignoreCase = true)) {
            val genuine = com.example.taptalk.data.KoreanWordDictionary.getGenuineKoreanMeaning(english)
            if (genuine != null) {
                korean = trimKoreanMeaning(genuine, maxKoreanLength)
            }
        }
        return "w $english / $korean"
    }

    /**
     * M5Stick S3 단어 추가 명령 전송 (한글 뜻이 유효한 단어만 안전하게 전송)
     */
    suspend fun sendSingleWord(wordDetail: WordDetail): Boolean {
        val english = wordDetail.word.trim().replace("/", "").replace("\r", "").replace("\n", "")
        val genuine = com.example.taptalk.data.KoreanWordDictionary.getGenuineKoreanMeaning(english)
            ?: if (wordDetail.meaning.any { it in '\uAC00'..'\uD7A3' } && !wordDetail.meaning.equals(english, ignoreCase = true)) wordDetail.meaning else null

        if (genuine == null) {
            _logs.tryEmit("⚠️ [건너뜀] 한글 번역 뜻이 없는 단어 제외: $english")
            return true
        }

        val sendLine = "${formatWordCommand(wordDetail.copy(meaning = genuine))}\r\n"
        return sendRaw(sendLine)
    }

    /**
     * 단어 목록 일괄 전송
     * @param intervalSec 단어 간 전송 지연 시간(초 단위, 예: 0.5초, 1.0초, 2.0초)
     */
    suspend fun transferWordList(
        wordList: List<WordDetail>,
        clearExisting: Boolean = true,
        intervalSec: Float = 0.5f
    ): Boolean {
        if (_connectionState.value != M5ConnectionState.CONNECTED) {
            _logs.tryEmit("⚠️ [M5Stick] 연결된 기기가 없습니다.")
            return false
        }

        // 전송 대상 단어 중 진짜 한글 번역이 존재하는 단어만 엄격 선별
        val verifiedWords = mutableListOf<WordDetail>()
        for (w in wordList) {
            val genuine = com.example.taptalk.data.KoreanWordDictionary.getGenuineKoreanMeaning(w.word)
                ?: if (w.meaning.any { it in '\uAC00'..'\uD7A3' } && !w.meaning.equals(w.word, ignoreCase = true)) w.meaning else null
            if (genuine != null) {
                verifiedWords.add(w.copy(meaning = genuine))
            }
        }

        if (verifiedWords.isEmpty()) {
            _logs.tryEmit("⚠️ [M5Stick] 전송 가능한 유효 한글 번역 단어가 없습니다.")
            return false
        }

        cancelSendRequested = false
        _isSending.value = true
        _sendProgress.value = Pair(0, verifiedWords.size)

        val delayMs = (intervalSec * 1000).toLong().coerceIn(50L, 10000L)
        _logs.tryEmit("🚀 [M5Stick] 총 ${verifiedWords.size}개 유효 번역 단어 전송 시작 (전송 속도: ${intervalSec}초 간격)")
        if (verifiedWords.size > 50) {
            _logs.tryEmit("⚠️ [M5Stick S3] 전송 단어가 50개를 초과했습니다 (${verifiedWords.size}개). 50개 단위 세트 전송을 권장합니다.")
        }

        // 전송 시작 전 기존 단어 전체 초기화 (clear)
        if (clearExisting) {
            _logs.tryEmit("🧹 [M5Stick] 전송 시작 전 기존 단어 전체 초기화 진행 (clear)")
            clearM5Words()
        }

        var successCount = 0
        for ((index, word) in verifiedWords.withIndex()) {
            if (cancelSendRequested) {
                _logs.tryEmit("🛑 [M5Stick] 사용자에 의해 전송 취소됨")
                break
            }

            _currentSendingWord.value = word.word
            _sendProgress.value = Pair(index + 1, verifiedWords.size)
            
            val formattedCmd = formatWordCommand(word)
            _logs.tryEmit("📤 [${index + 1}/${verifiedWords.size}] 전송: $formattedCmd")

            val ok = sendSingleWord(word)
            if (!ok) {
                _logs.tryEmit("❌ 단어 전송 중 오류 발생: $formattedCmd")
                break
            }
            successCount++
            
            // 사용자가 설정한 초 단위 딜레이 적용
            delay(delayMs)
        }

        // 전송 완료 후 기기를 자동으로 첫 번째 단어 위치로 점프 (first)
        if (successCount > 0 && !cancelSendRequested) {
            delay(200)
            goToFirstWord()
        }

        _isSending.value = false
        _currentSendingWord.value = null

        val finalSuccess = (successCount == wordList.size && !cancelSendRequested)
        if (finalSuccess) {
            _logs.tryEmit("🎉 [M5Stick] 총 ${successCount}개 단어 전송 완료 및 1번 단어로 이동 (first)")
        } else {
            _logs.tryEmit("⚠️ [M5Stick] ${successCount}/${wordList.size}개 단어 전송 후 중단됨")
        }
        return finalSuccess
    }

    fun cancelSend() {
        cancelSendRequested = true
        _isSending.value = false
        _currentSendingWord.value = null
    }
}
