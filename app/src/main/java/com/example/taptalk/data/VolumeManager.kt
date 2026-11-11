package com.example.taptalk.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * 기기 미디어 볼륨 제어 및 실시간 상태 감지 관리자
 */
object VolumeManager {

    private val _volumeFlow = MutableStateFlow(0.5f)
    val volumeFlow: StateFlow<Float> = _volumeFlow.asStateFlow()

    /**
     * 현재 미디어 볼륨 비율 (0.0f ~ 1.0f)
     */
    fun getVolumeRatio(context: Context): Float {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.5f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return 0f
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val ratio = (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        _volumeFlow.value = ratio
        return ratio
    }

    /**
     * 볼륨 비율 설정 (0.0f ~ 1.0f)
     * flags = 0을 사용하여 기본 시스템 볼륨 HUD 오버레이 없이 앱 UI로만 부드럽게 제어
     */
    fun setVolumeRatio(context: Context, ratio: Float) {
        val safeRatio = ratio.coerceIn(0f, 1f)
        _volumeFlow.value = safeRatio
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return
        val targetIndex = (safeRatio * max).roundToInt()
        try {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
        } catch (_: Exception) {}

        if (targetIndex == 0) {
            TtsHelper.isMuted = true
            TtsHelper.stop()
        } else {
            TtsHelper.isMuted = false
        }
    }

    /**
     * 음소거 토글: 0 초과면 0으로, 0이면 50%로 복원
     */
    fun toggleMute(context: Context): Float {
        val current = getVolumeRatio(context)
        val newRatio = if (current > 0.02f) 0f else 0.5f
        setVolumeRatio(context, newRatio)
        return newRatio
    }
}
