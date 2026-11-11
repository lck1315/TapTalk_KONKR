package com.example.taptalk.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 기기 화면 밝기 조절 및 영구 저장 관리자
 * 조도 센서가 없거나 자동 밝기가 지원되지 않는 기기에서도
 * 앱 내에서 직접 슬라이더로 화면 밝기를 1% ~ 100%까지 자유롭게 제어할 수 있도록 지원합니다.
 */
object BrightnessManager {
    private const val PREFS_NAME = "taptalk_brightness_prefs"
    private const val KEY_BRIGHTNESS = "saved_brightness"
    private const val DEFAULT_BRIGHTNESS = 0.75f // 기본 밝기 75%

    private val _brightnessFlow = MutableStateFlow(DEFAULT_BRIGHTNESS)
    val brightnessFlow: StateFlow<Float> = _brightnessFlow.asStateFlow()

    /**
     * 저장된 밝기 값 반환 (0.05f ~ 1.0f)
     * 최초 실행 시 기기 현재 시스템 밝기를 읽어오거나 75%로 초기화
     */
    fun getBrightness(context: Context): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_BRIGHTNESS)) {
            val saved = prefs.getFloat(KEY_BRIGHTNESS, DEFAULT_BRIGHTNESS).coerceIn(0.05f, 1.0f)
            _brightnessFlow.value = saved
            return saved
        }

        // 저장된 값이 없는 경우 시스템 기본 밝기 감지 시도
        val systemBrightness = try {
            val raw = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
            (raw / 255f).coerceIn(0.05f, 1.0f)
        } catch (_: Exception) {
            DEFAULT_BRIGHTNESS
        }

        prefs.edit().putFloat(KEY_BRIGHTNESS, systemBrightness).apply()
        _brightnessFlow.value = systemBrightness
        return systemBrightness
    }

    /**
     * 화면 밝기 변경 및 SharedPreferences에 영구 저장
     */
    fun setBrightness(context: Context, brightness: Float) {
        val safeBrightness = brightness.coerceIn(0.05f, 1.0f)
        _brightnessFlow.value = safeBrightness
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_BRIGHTNESS, safeBrightness).apply()

        context.findActivity()?.let { activity ->
            applyToWindow(activity, safeBrightness)
        }
    }

    /**
     * 액티비티 윈도우에 현재 저장된 밝기 즉시 적용
     */
    fun applySavedBrightness(activity: Activity) {
        val brightness = getBrightness(activity)
        applyToWindow(activity, brightness)
    }

    private fun applyToWindow(activity: Activity, brightness: Float) {
        try {
            val window = activity.window ?: return
            val layoutParams = window.attributes
            layoutParams.screenBrightness = brightness.coerceIn(0.05f, 1.0f)
            window.attributes = layoutParams
        } catch (_: Exception) {
            // 안드로이드 윈도우 파라미터 적용 오류 방지
        }
    }
}

/**
 * Context로부터 Activity를 안전하게 탐색하는 확장 함수
 */
fun Context.findActivity(): Activity? {
    var cur = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}
