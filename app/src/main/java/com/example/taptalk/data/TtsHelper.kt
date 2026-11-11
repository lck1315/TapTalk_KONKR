package com.example.taptalk.data

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

object TtsHelper {
    private const val TAG = "TtsHelper"
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    // 음소거 상태 플래그 (true이면 TTS 음성 출력을 일절 차단)
    @Volatile
    var isMuted: Boolean = false

    fun init(context: Context) {
        if (tts != null) return
        val appContext = context.applicationContext
        try {
            var tempTts: TextToSpeech? = null
            tempTts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val targetTts = tempTts ?: tts
                    val langResult = targetTts?.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        targetTts?.setLanguage(Locale.ENGLISH)
                    }
                    targetTts?.setSpeechRate(0.88f) // 초보자를 위한 자연스럽고 또박또박한 발음 속도
                    isInitialized = true
                    Log.d(TAG, "TTS initialized successfully with US/English locale")
                } else {
                    Log.e(TAG, "TTS initialization failed with status: $status")
                }
            }
            tts = tempTts
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech instance", e)
        }
    }

    fun speak(text: String, context: Context? = null) {
        // 1. 앱 레벨 음소거가 켜져 있으면 조용한 환경 유지를 위해 일체 소리를 내지 않음
        if (isMuted) {
            Log.d(TAG, "TTS muted by app mute state, skipping speech")
            return
        }

        // 2. 기기 미디어 볼륨(STREAM_MUSIC)이 0인 경우에도 소리 차단
        if (context != null) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null && am.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0) {
                Log.d(TAG, "TTS muted by system STREAM_MUSIC volume 0, skipping speech")
                return
            }
        }

        if (text.isBlank()) return
        val instance = tts
        if (instance != null) {
            instance.stop()
            instance.speak(text.trim(), TextToSpeech.QUEUE_FLUSH, null, "TapTalkTTS_${System.currentTimeMillis()}")
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        isInitialized = false
    }
}
