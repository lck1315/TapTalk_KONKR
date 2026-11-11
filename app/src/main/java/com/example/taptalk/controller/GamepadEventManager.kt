package com.example.taptalk.controller

import android.view.KeyEvent
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class GamepadAction(val label: String) {
    PLAY_PAUSE("재생 / 일시정지 (X)"),
    MUTE_TOGGLE("음소거 / 소리 켬 (B)"),
    PAUSE_ONLY("일시정지"),
    RESTART_VIDEO("처음부터 다시 시작"),
    PREV_SENTENCE("이전 문장 (◀)"),
    NEXT_SENTENCE("다음 문장 (▶)"),
    GRAMMAR_TOGGLE("문장 해석 및 문법 보기/닫기 (A)"),
    REPEAT_TOGGLE("현재 문장 반복 (Y)"),
    TRANSLATION_TOGGLE("한글 번역 숨김/표시 (Select)"),
    ENGLISH_TOGGLE("영어 문장 숨김/표시 (Start)"),
    BUTTON_GUIDE_TOGGLE("버튼 기능 정보 창 열기/닫기 (L2)"),
    AUTO_PAUSE_TOGGLE("한 문장 끝 자동 멈춤 토글 (R2)"),
    SELECT_OR_CONFIRM("확인 / 사전 / 저장"),
    BACK_OR_CLOSE("닫기 / 취소"),
    SWITCH_TAB("화면 탭 전환"),
    DPAD_LEFT("이전 문장 (<)"),
    DPAD_RIGHT("다음 문장 (>)"),
    DPAD_UP("빨리감기 +5초 (▲)"),
    DPAD_DOWN("뒤로감기 -5초 (▼)")
}

object GamepadEventManager {
    private val _actions = MutableSharedFlow<GamepadAction>(extraBufferCapacity = 10)
    val actions: SharedFlow<GamepadAction> = _actions.asSharedFlow()

    fun emit(action: GamepadAction) {
        _actions.tryEmit(action)
    }

    /**
     * 공통 물리 버튼 매핑 처리기 (MainActivity 및 다이얼로그/바텀시트 Window에서 공통 사용)
     */
    fun mapKeyCodeToAction(keyCode: Int): GamepadAction? {
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_X -> GamepadAction.REPEAT_TOGGLE

            KeyEvent.KEYCODE_BUTTON_B -> GamepadAction.MUTE_TOGGLE
            KeyEvent.KEYCODE_ESCAPE -> GamepadAction.BACK_OR_CLOSE

            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_Y,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> GamepadAction.PLAY_PAUSE

            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_A -> GamepadAction.GRAMMAR_TOGGLE

            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_PAGE_UP -> GamepadAction.BUTTON_GUIDE_TOGGLE

            KeyEvent.KEYCODE_BUTTON_R2 -> GamepadAction.AUTO_PAUSE_TOGGLE

            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_MENU -> GamepadAction.TRANSLATION_TOGGLE

            KeyEvent.KEYCODE_BUTTON_START -> GamepadAction.ENGLISH_TOGGLE

            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> GamepadAction.SELECT_OR_CONFIRM

            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.PREV_SENTENCE
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.NEXT_SENTENCE
            KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.DPAD_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DPAD_DOWN

            else -> null
        }
    }
}

/**
 * 다이얼로그(Dialog)나 바텀시트(ModalBottomSheet)가 열려 있을 때도
 * 해당 창을 연 물리 버튼(예: L1, A 등)이나 닫기 버튼(B)을 다시 누르면 즉시 닫히고,
 * 필요한 게임패드 동작이 먹통이 되지 않도록 DialogWindow의 키 이벤트를 연결합니다.
 *
 * @param onDismiss 창을 닫을 때 호출할 콜백
 * @param toggleCloseKeyCodes 이 창을 열 때 사용한 버튼 키코드 목록 (다시 누르면 창이 닫힘)
 * @param forwardPlaybackKeys true이면 다이얼로그가 열린 상태에서도 Y/X/Select/Start 등 플레이어 단축키를 전달
 * @param customKeyHandler 다이얼로그 전용 커스텀 키 처리 (예: 문법 창의 상하 스크롤, 좌우 탭 전환)
 */
@Composable
fun BindDialogGamepadKeys(
    onDismiss: () -> Unit,
    toggleCloseKeyCodes: Set<Int> = emptySet(),
    forwardPlaybackKeys: Boolean = false,
    customKeyHandler: ((KeyEvent) -> Boolean)? = null
) {
    val view = LocalView.current
    val currentOnDismiss = rememberUpdatedState(onDismiss)
    val currentToggleKeys = rememberUpdatedState(toggleCloseKeyCodes)
    val currentForwardKeys = rememberUpdatedState(forwardPlaybackKeys)
    val currentCustomHandler = rememberUpdatedState(customKeyHandler)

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

        val originalCallback = dialogWindow?.callback
        if (dialogWindow != null && originalCallback != null) {
            dialogWindow.callback = object : Window.Callback by originalCallback {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount > 0) {
                        return true
                    }
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        val keyCode = event.keyCode

                        // 1. 다이얼로그 전용 커스텀 핸들러 우선 실행 (예: 문법 창 내부 스크롤/탭 전환)
                        if (currentCustomHandler.value?.invoke(event) == true) {
                            return true
                        }

                        // 2. 이 창을 연 버튼(예: L2, L1, A 등)을 다시 누르면 즉시 닫기
                        if (keyCode in currentToggleKeys.value) {
                            currentOnDismiss.value.invoke()
                            return true
                        }

                        // 3. B 버튼 / ESC / 뒤로가기 버튼을 누르면 열린 창 닫기
                        if (keyCode == KeyEvent.KEYCODE_BUTTON_B ||
                            keyCode == KeyEvent.KEYCODE_ESCAPE ||
                            keyCode == KeyEvent.KEYCODE_BACK
                        ) {
                            currentOnDismiss.value.invoke()
                            return true
                        }

                        // 4. L2 / L1 버튼은 다른 창이 열려 있을 때도 버튼 안내 창을 바로 토글할 수 있도록 전달
                        if (keyCode == KeyEvent.KEYCODE_BUTTON_L2 ||
                            keyCode == KeyEvent.KEYCODE_BUTTON_L1 ||
                            keyCode == KeyEvent.KEYCODE_PAGE_UP
                        ) {
                            currentOnDismiss.value.invoke()
                            GamepadEventManager.emit(GamepadAction.BUTTON_GUIDE_TOGGLE)
                            return true
                        }

                        // 5. L1 버튼 기능 안내 창 등에서는 Y, X, Select, Start 등 단축키도 실시간 작동
                        if (currentForwardKeys.value) {
                            val mapped = GamepadEventManager.mapKeyCodeToAction(keyCode)
                            if (mapped != null) {
                                if (mapped == GamepadAction.GRAMMAR_TOGGLE) {
                                    currentOnDismiss.value.invoke()
                                }
                                GamepadEventManager.emit(mapped)
                                return true
                            }
                        }
                    }
                    return originalCallback.dispatchKeyEvent(event)
                }
            }
        }

        onDispose {
            if (dialogWindow != null && originalCallback != null) {
                dialogWindow.callback = originalCallback
            }
        }
    }
}
