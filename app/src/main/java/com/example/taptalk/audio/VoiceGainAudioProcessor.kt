package com.example.taptalk.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

/**
 * 시스템 볼륨을 억지로 올리지 않고도, 기기 스피커에서
 * 기본 음성/사운드 자체가 크고 시원하게 출력되도록 PCM 레벨에서 +6dB~+8dB 게인을 직접 증폭하는 오디오 프로세서.
 */
@UnstableApi
class VoiceGainAudioProcessor(
    var gainFactor: Float = 2.2f // 약 +7dB 순수 게인 증폭 (기본 사운드 파워 2배 이상 향상)
) : BaseAudioProcessor() {

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val count = inputBuffer.remaining()
        if (count == 0) return

        val outputBuffer = replaceOutputBuffer(count)

        // 16비트 PCM 샘플을 읽어 게인을 적용하고 소프트 클리핑 처리
        while (inputBuffer.hasRemaining()) {
            val sample = inputBuffer.short
            val boosted = (sample * gainFactor).toInt()
            val clamped = boosted.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outputBuffer.putShort(clamped)
        }

        outputBuffer.flip()
    }
}
