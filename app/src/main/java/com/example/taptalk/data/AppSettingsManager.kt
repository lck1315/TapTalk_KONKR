package com.example.taptalk.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 학습 및 플레이어 환경설정 통합 관리자
 * 1. 재생 배속 (0.75x ~ 1.5x)
 * 2. 문장 반복 횟수 (0: 무한, 1회, 3회, 5회)
 * 3. 단어 클릭 시 자동 일시정지 (ON/OFF)
 * 4. 한 문장 끝 자동 정지 (쉐도잉 모드 ON/OFF)
 * 5. 하단 핵심 단어 개수 (0: 끄기, 1개, 2개, 3개)
 * 6. 취침 예약 타이머 (0: OFF, 15분, 30분, 45분, 60분)
 */
object AppSettingsManager {
    private const val PREFS_NAME = "taptalk_app_settings"

    private const val KEY_PLAYBACK_SPEED = "playback_speed"
    private const val KEY_REPEAT_COUNT_LIMIT = "repeat_count_limit"
    private const val KEY_PAUSE_ON_WORD_CLICK = "pause_on_word_click"
    private const val KEY_SHADOWING_AUTO_PAUSE = "shadowing_auto_pause"
    private const val KEY_KEYWORD_COUNT = "keyword_count"
    private const val KEY_AUTO_REPLAY_ON_END = "auto_replay_on_end"

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _repeatCountLimit = MutableStateFlow(0) // 0: 무한 반복
    val repeatCountLimit: StateFlow<Int> = _repeatCountLimit.asStateFlow()

    private val _pauseOnWordClick = MutableStateFlow(true)
    val pauseOnWordClick: StateFlow<Boolean> = _pauseOnWordClick.asStateFlow()

    private val _shadowingAutoPause = MutableStateFlow(false)
    val shadowingAutoPause: StateFlow<Boolean> = _shadowingAutoPause.asStateFlow()

    private val _keywordCount = MutableStateFlow(-1) // 0: 끄기, 3: 3개, 5: 5개, -1: 전체 (모든 단어)
    val keywordCount: StateFlow<Int> = _keywordCount.asStateFlow()

    private val _autoReplayOnEnd = MutableStateFlow(true) // 기본값 true: 영상 종료 시 처음부터 자동 반복 재생
    val autoReplayOnEnd: StateFlow<Boolean> = _autoReplayOnEnd.asStateFlow()

    // 슬립 타이머 종료 시각 (0L: 미작동)
    private val _sleepTimerEndMs = MutableStateFlow(0L)
    val sleepTimerEndMs: StateFlow<Long> = _sleepTimerEndMs.asStateFlow()

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun init(context: Context) {
        val prefs = getPrefs(context)
        _playbackSpeed.value = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        _repeatCountLimit.value = prefs.getInt(KEY_REPEAT_COUNT_LIMIT, 0)
        _pauseOnWordClick.value = prefs.getBoolean(KEY_PAUSE_ON_WORD_CLICK, true)
        _shadowingAutoPause.value = prefs.getBoolean(KEY_SHADOWING_AUTO_PAUSE, false)
        _keywordCount.value = prefs.getInt(KEY_KEYWORD_COUNT, -1)
        _autoReplayOnEnd.value = prefs.getBoolean(KEY_AUTO_REPLAY_ON_END, true)
    }

    fun setPlaybackSpeed(context: Context, speed: Float) {
        _playbackSpeed.value = speed
        getPrefs(context).edit().putFloat(KEY_PLAYBACK_SPEED, speed).apply()
    }

    fun setRepeatCountLimit(context: Context, limit: Int) {
        _repeatCountLimit.value = limit
        getPrefs(context).edit().putInt(KEY_REPEAT_COUNT_LIMIT, limit).apply()
    }

    fun setPauseOnWordClick(context: Context, enabled: Boolean) {
        _pauseOnWordClick.value = enabled
        getPrefs(context).edit().putBoolean(KEY_PAUSE_ON_WORD_CLICK, enabled).apply()
    }

    fun setShadowingAutoPause(context: Context, enabled: Boolean) {
        _shadowingAutoPause.value = enabled
        getPrefs(context).edit().putBoolean(KEY_SHADOWING_AUTO_PAUSE, enabled).apply()
    }

    fun setKeywordCount(context: Context, count: Int) {
        _keywordCount.value = count
        getPrefs(context).edit().putInt(KEY_KEYWORD_COUNT, count).apply()
    }

    fun setAutoReplayOnEnd(context: Context, enabled: Boolean) {
        _autoReplayOnEnd.value = enabled
        getPrefs(context).edit().putBoolean(KEY_AUTO_REPLAY_ON_END, enabled).apply()
    }

    fun setSleepTimerMinutes(minutes: Int) {
        if (minutes <= 0) {
            _sleepTimerEndMs.value = 0L
        } else {
            _sleepTimerEndMs.value = System.currentTimeMillis() + (minutes * 60 * 1000L)
        }
    }
}

