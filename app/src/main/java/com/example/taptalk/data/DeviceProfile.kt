package com.example.taptalk.data

import android.content.Context
import android.os.Build
import kotlin.math.abs

/**
 * 안드로이드 버전 및 기기 하드웨어(KONKR Pocket Block 등) 자동 감지 유틸리티
 * - KONKR Pocket Block: Android 12 (API 31), 960x720 (4:3 비율)
 */
object DeviceProfile {
    val model: String get() = Build.MODEL ?: ""
    val device: String get() = Build.DEVICE ?: ""
    val product: String get() = Build.PRODUCT ?: ""
    val brand: String get() = Build.BRAND ?: ""
    val androidVersionRelease: String get() = Build.VERSION.RELEASE ?: ""
    val androidSdkInt: Int get() = Build.VERSION.SDK_INT

    /**
     * KONKR Pocket Block 기기 여부 확인
     */
    val isKonkrPocketBlock: Boolean
        get() {
            val combined = "$model $device $product".lowercase()
            return combined.contains("pocket block") ||
                combined.contains("pocket_block") ||
                combined.contains("pocketblock")
        }

    /**
     * 현재 디스플레이가 4:3 비율인지 확인 (가로 기준 width / height ≈ 1.333)
     */
    fun is4By3Display(context: Context): Boolean {
        val dm = context.resources.displayMetrics
        val w = maxOf(dm.widthPixels, dm.heightPixels).toFloat()
        val h = minOf(dm.widthPixels, dm.heightPixels).toFloat()
        if (h <= 0f) return false
        val ratio = w / h
        return abs(ratio - (4f / 3f)) <= 0.08f
    }

    /**
     * KONKR Pocket Block 전용 4:3 최적화 레이아웃 적용 여부
     * (16:9 비디오 디스플레이 + 하단 2줄 단어장)
     */
    fun usePocketBlockLayout(context: Context): Boolean {
        return isKonkrPocketBlock || (brand.equals("KONKR", ignoreCase = true) && is4By3Display(context))
    }

    fun getDeviceSummary(context: Context): String {
        val ratioLabel = if (is4By3Display(context)) "4:3" else "Wide"
        return "$model (Android $androidVersionRelease / API $androidSdkInt · $ratioLabel)"
    }
}
