package com.example.taptalk

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.taptalk.controller.GamepadAction
import com.example.taptalk.controller.GamepadEventManager
import com.example.taptalk.ui.PlayerScreen
import com.example.taptalk.ui.theme.TapTalkTheme
import kotlinx.coroutines.flow.MutableStateFlow

object IncomingVideoManager {
    val incomingVideoUri = MutableStateFlow<Uri?>(null)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 외부 파일 매니저에서 MKV, MP4, AVI 등 동영상 파일 열기 처리
        handleVideoIntent(intent)

        // 로컬/SD카드 동영상 및 자막 파일 직접 접근을 위한 저장소 권한 확인
        checkStoragePermissions()

        // 오프라인 92,000단어 영한사전 DB 비동기 초기화
        com.example.taptalk.data.KoreanWordDictionary.init(applicationContext)

        // 학습 및 플레이어 환경설정 매니저 초기화
        com.example.taptalk.data.AppSettingsManager.init(applicationContext)

        // 고음질 영어 TTS 엔진 초기화 (단어 및 예문 원어민 음성 재생)
        com.example.taptalk.data.TtsHelper.init(applicationContext)

        // 테마 매니저 초기화 (기본: 라스베가스 골드 시안)
        com.example.taptalk.ui.theme.ThemeManager.init(applicationContext)

        // 자연어 대사 번역 데이터베이스 비동기 초기화
        com.example.taptalk.service.SentenceTranslationService.init(applicationContext)

        // 화면 밝기 설정 복원 및 적용
        com.example.taptalk.data.BrightnessManager.applySavedBrightness(this)

        // 시스템 상태바 및 하단 내비게이션 바 완전 숨김 (1:1 화면 100% 풀스크린 몰입 모드)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        hideSystemBars()

        setContent {
            TapTalkTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PlayerScreen()
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
            com.example.taptalk.data.BrightnessManager.applySavedBrightness(this)
        }
    }

    private fun hideSystemBars() {
        val insetsController = WindowInsetsControllerCompat(window, window.decorView)
        // 상태바와 내비게이션 바 모두 숨겨서 하단 검은 여백을 완벽 제거
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleVideoIntent(intent)
    }

    private fun handleVideoIntent(intent: Intent?) {
        if (intent == null) return
        // 히스토리(최근 앱 목록)에서 다시 켜졌을 때 만료된 일회성 URI 재호출 방지
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) {
            return
        }
        val action = intent.action
        val type = intent.type
        if (Intent.ACTION_VIEW == action && (type == null || type.startsWith("video/") || type == "*/*")) {
            intent.data?.let { uri ->
                IncomingVideoManager.incomingVideoUri.value = uri
            }
        } else if (Intent.ACTION_SEND == action && type?.startsWith("video/") == true) {
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            uri?.let {
                IncomingVideoManager.incomingVideoUri.value = it
            }
        }
    }

    private fun checkStoragePermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val perm = android.Manifest.permission.READ_MEDIA_VIDEO
            if (checkSelfPermission(perm) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(perm), 101)
            }
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val perm = android.Manifest.permission.READ_EXTERNAL_STORAGE
            if (checkSelfPermission(perm) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(perm), 101)
            }
        }
    }

    /**
     * RG Rotate (및 안드로이드 게임패드/휴대용 콘솔) 물리 버튼 하드웨어 키 매핑
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // 반복 이벤트는 1회만 처리되도록 방지 (repeatCount > 0 무시)
        if (event != null && event.repeatCount > 0) {
            return super.onKeyDown(keyCode, event)
        }

        // R1 버튼 기능 삭제 (방향키로 다음 문장 이동 가능하므로 비활성화)
        if (keyCode == KeyEvent.KEYCODE_BUTTON_R1) {
            return true
        }

        // L1 버튼 기능 비활성화 (L2 버튼으로 안내창 이동)
        if (keyCode == KeyEvent.KEYCODE_BUTTON_L1) {
            return true
        }

        val action = when (keyCode) {
            // [X 버튼] 현재 영어 문장 반복 토글 (X/Y 스왑)
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_X -> GamepadAction.REPEAT_TOGGLE

            // [B 버튼] 음소거 / 소리 켬 토글
            KeyEvent.KEYCODE_BUTTON_B -> GamepadAction.MUTE_TOGGLE
            KeyEvent.KEYCODE_ESCAPE -> GamepadAction.BACK_OR_CLOSE

            // [Y 버튼] 재생 및 일시정지 토글 (X/Y 스왑)
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_Y,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> GamepadAction.PLAY_PAUSE

            // [A 버튼] 현재 문장 한글해석/문법 보고 닫기 토글
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_A -> GamepadAction.GRAMMAR_TOGGLE

            // [L2 어깨 트리거] 버튼 기능 안내 정보 창 열기 / 닫기 토글 (L1 -> L2 이동)
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_PAGE_UP -> GamepadAction.BUTTON_GUIDE_TOGGLE

            // [R2 어깨 트리거] 한 문장 끝날 때 자동 멈춤 토글 (쉐도잉 모드)
            KeyEvent.KEYCODE_BUTTON_R2 -> GamepadAction.AUTO_PAUSE_TOGGLE

            // [SELECT (SE) 버튼] 한글 번역 표시/숨김 토글 (ST/SE 직관성 스왑)
            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_MENU -> GamepadAction.TRANSLATION_TOGGLE

            // [START (ST) 버튼] 영어 문장 표시/숨김 토글 (ST/SE 직관성 스왑)
            KeyEvent.KEYCODE_BUTTON_START -> GamepadAction.ENGLISH_TOGGLE

            // [D-Pad Center / Enter] 확인 선택
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> GamepadAction.SELECT_OR_CONFIRM

            // [D-Pad 방향키]
            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.PREV_SENTENCE
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.NEXT_SENTENCE
            KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.DPAD_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DPAD_DOWN

            else -> null
        }

        if (action != null) {
            GamepadEventManager.emit(action)
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    private var lastMotionTime = 0L

    override fun onGenericMotionEvent(event: android.view.MotionEvent?): Boolean {
        if (event == null) return super.onGenericMotionEvent(event)

        val now = System.currentTimeMillis()
        if (now - lastMotionTime < 280L) {
            return super.onGenericMotionEvent(event)
        }

        val hatX = event.getAxisValue(android.view.MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(android.view.MotionEvent.AXIS_HAT_Y)
        val stickX = event.getAxisValue(android.view.MotionEvent.AXIS_X)
        val stickY = event.getAxisValue(android.view.MotionEvent.AXIS_Y)

        val effectiveX = if (Math.abs(hatX) > 0.5f) hatX else stickX
        val effectiveY = if (Math.abs(hatY) > 0.5f) hatY else stickY

        if (effectiveX < -0.6f) {
            lastMotionTime = now
            GamepadEventManager.emit(GamepadAction.DPAD_LEFT)
            return true
        } else if (effectiveX > 0.6f) {
            lastMotionTime = now
            GamepadEventManager.emit(GamepadAction.DPAD_RIGHT)
            return true
        }

        if (effectiveY < -0.6f) {
            lastMotionTime = now
            GamepadEventManager.emit(GamepadAction.DPAD_UP)
            return true
        } else if (effectiveY > 0.6f) {
            lastMotionTime = now
            GamepadEventManager.emit(GamepadAction.DPAD_DOWN)
            return true
        }

        return super.onGenericMotionEvent(event)
    }

    override fun onDestroy() {
        super.onDestroy()
        com.example.taptalk.data.TtsHelper.shutdown()
    }
}
