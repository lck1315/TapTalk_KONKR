package com.example.taptalk.data

import android.content.Context
import android.content.SharedPreferences

data class LastPlaybackInfo(
    val videoUrl: String,
    val positionMs: Long,
    val channelId: String,
    val channelTitle: String,
    val channelDescription: String,
    val channelCategory: String,
    val channelBadge: String
)

/**
 * 앱 종료 후 재실행 시 마지막으로 보던 영상과 재생 시점을 그대로 복원하는 매니저
 */
object LastPlaybackManager {
    private const val PREFS_NAME = "taptalk_last_playback"
    private const val KEY_VIDEO_URL = "last_video_url"
    private const val KEY_POSITION_MS = "last_position_ms"
    private const val KEY_CHANNEL_ID = "last_channel_id"
    private const val KEY_CHANNEL_TITLE = "last_channel_title"
    private const val KEY_CHANNEL_DESC = "last_channel_desc"
    private const val KEY_CHANNEL_CAT = "last_channel_cat"
    private const val KEY_CHANNEL_BADGE = "last_channel_badge"
    private const val KEY_AUTO_PLAY = "auto_play_on_start"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * 앱 시작 시 자동 재생 여부 반환 (기본값: false - 일시정지 상태로 대기)
     */
    fun isAutoPlayOnStart(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_PLAY, false)
    }

    /**
     * 앱 시작 시 자동 재생 설정 변경
     */
    fun setAutoPlayOnStart(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_PLAY, enabled).apply()
    }

    /**
     * 현재 재생 중인 영상 정보 및 위치 저장
     */
    fun savePlayback(
        context: Context,
        channel: VideoChannel,
        videoUrl: String,
        positionMs: Long
    ) {
        if (videoUrl.isBlank() || videoUrl == SampleData.FALLBACK_VIDEO_URL) return

        // SAF content URI인 경우 영구적으로 접근 가능한 실제 파일 경로로 승격하여 저장
        val safePath = VideoPathResolver.resolveToFilePath(context, videoUrl)
        val urlToSave = if (safePath != null) {
            android.net.Uri.fromFile(java.io.File(safePath)).toString()
        } else {
            videoUrl
        }

        getPrefs(context).edit().apply {
            putString(KEY_VIDEO_URL, urlToSave)
            putLong(KEY_POSITION_MS, positionMs.coerceAtLeast(0L))
            putString(KEY_CHANNEL_ID, channel.id)
            putString(KEY_CHANNEL_TITLE, channel.title)
            putString(KEY_CHANNEL_DESC, channel.description)
            putString(KEY_CHANNEL_CAT, channel.category)
            putString(KEY_CHANNEL_BADGE, channel.badge)
            commit() // 비동기 지연으로 인한 손실을 막기 위해 즉시 디스크 동기 저장!
        }
        android.util.Log.d("LastPlaybackManager", "저장 완료: url=$urlToSave, pos=$positionMs, title=${channel.title}")
    }

    /**
     * 실시간 재생 위치(ms)만 가볍게 갱신
     */
    fun savePosition(context: Context, positionMs: Long) {
        if (positionMs >= 0L) {
            getPrefs(context).edit().putLong(KEY_POSITION_MS, positionMs).commit()
        }
    }

    /**
     * 마지막 재생 정보 로드 (저장된 URL이 content://인 경우에도 즉시 영구 로컬 파일 경로로 자동 승격)
     */
    fun getLastPlayback(context: Context): LastPlaybackInfo? {
        val prefs = getPrefs(context)
        val rawUrl = prefs.getString(KEY_VIDEO_URL, null) ?: return null
        if (rawUrl.isBlank() || rawUrl == SampleData.FALLBACK_VIDEO_URL) return null

        // content:// URI가 저장되어 있더라도, 현재 실제 파일 경로가 존재하면 즉시 file:/// 로 보정
        val safeLocalPath = VideoPathResolver.resolveToFilePath(context, rawUrl)
        val finalUrl = if (safeLocalPath != null) {
            android.net.Uri.fromFile(java.io.File(safeLocalPath)).toString()
        } else {
            rawUrl
        }

        val position = prefs.getLong(KEY_POSITION_MS, 0L)
        val id = prefs.getString(KEY_CHANNEL_ID, "") ?: ""
        val title = prefs.getString(KEY_CHANNEL_TITLE, "마지막 재생 영상") ?: "마지막 재생 영상"
        val desc = prefs.getString(KEY_CHANNEL_DESC, "이어서 재생 중") ?: "이어서 재생 중"
        val cat = prefs.getString(KEY_CHANNEL_CAT, "로컬") ?: "로컬"
        val badge = prefs.getString(KEY_CHANNEL_BADGE, "이어서") ?: "이어서"

        android.util.Log.d("LastPlaybackManager", "불러오기 성공: url=$finalUrl, pos=$position, title=$title")

        return LastPlaybackInfo(
            videoUrl = finalUrl,
            positionMs = position,
            channelId = id,
            channelTitle = title,
            channelDescription = desc,
            channelCategory = cat,
            channelBadge = badge
        )
    }
}
