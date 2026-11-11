package com.example.taptalk.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import java.io.File

/**
 * SD카드 및 로컬 저장소 영상의 SAF(content://) URI를 영구 접근 가능한 실제 파일 경로로 해석하여,
 * 앱 재시작 시 권한 만료로 인해 영상이 열리지 않는 문제를 원천 해결하는 유틸리티
 */
object VideoPathResolver {

    /**
     * content:// URI 또는 파일 경로 문자열로부터 실제 존재하는 로컬 파일의 절대 경로를 찾아 반환합니다.
     */
    fun resolveToFilePath(context: Context, urlOrUri: String): String? {
        if (urlOrUri.isBlank()) return null

        try {
            // 1. 이미 file:// 또는 절대 경로인 경우
            if (urlOrUri.startsWith("/") || urlOrUri.startsWith("file://")) {
                val cleanPath = urlOrUri.removePrefix("file://")
                val directFile = File(cleanPath)
                if (directFile.exists() && directFile.length() > 0L) {
                    return directFile.absolutePath
                }
            }

            val decodedUrl = Uri.decode(urlOrUri)

            // 2. SAF document URI 파싱 (예: content://.../document/video%3A140 또는 primary%3AMovies%2Ftest.mp4)
            if (decodedUrl.contains("document/")) {
                val docPart = decodedUrl.substringAfter("document/")

                // 2-A. MediaStore ID 형식 (예: video:140)
                if (docPart.startsWith("video:")) {
                    val id = docPart.removePrefix("video:")
                    try {
                        val contentUri = android.content.ContentUris.withAppendedId(
                            android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            id.toLong()
                        )
                        context.contentResolver.query(
                            contentUri,
                            arrayOf(android.provider.MediaStore.Video.Media.DATA),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val dataIdx = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.DATA)
                                if (dataIdx != -1) {
                                    val dataPath = cursor.getString(dataIdx)
                                    if (!dataPath.isNullOrBlank()) {
                                        val mediaFile = File(dataPath)
                                        if (mediaFile.exists() && mediaFile.length() > 0L) {
                                            return mediaFile.absolutePath
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }

                if (docPart.contains(":")) {
                    val colonIdx = docPart.indexOf(":")
                    val storageId = docPart.substring(0, colonIdx)
                    val subPath = docPart.substring(colonIdx + 1)

                    // 내부 저장소 기본 경로
                    val primaryCand = if (storageId.equals("primary", ignoreCase = true)) {
                        File("/storage/emulated/0/$subPath")
                    } else {
                        File("/storage/$storageId/$subPath")
                    }
                    if (primaryCand.exists() && primaryCand.length() > 0L) {
                        return primaryCand.absolutePath
                    }

                    // 외장 SD카드 볼륨 목록 전체 스캔 매칭
                    val storageRoot = File("/storage")
                    if (storageRoot.exists() && storageRoot.isDirectory) {
                        val volumes = storageRoot.listFiles()
                        if (volumes != null) {
                            for (vol in volumes) {
                                val cand = File(vol, subPath)
                                if (cand.exists() && cand.length() > 0L) {
                                    return cand.absolutePath
                                }
                            }
                        }
                    }
                }
            }

            // 3. content:// URI에서 _data 및 파일명을 쿼리하여 실제 경로 탐색
            if (urlOrUri.startsWith("content://")) {
                val uri = Uri.parse(urlOrUri)
                try {
                    context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME, "_data"),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val dataIdx = cursor.getColumnIndex("_data")
                            if (dataIdx != -1) {
                                val dataPath = cursor.getString(dataIdx)
                                if (!dataPath.isNullOrBlank()) {
                                    val f = File(dataPath)
                                    if (f.exists() && f.length() > 0L) {
                                        return f.absolutePath
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}

                var displayName: String? = null
                try {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIdx != -1) {
                                displayName = cursor.getString(nameIdx)
                            }
                        }
                    }
                } catch (_: Exception) {}

                if (!displayName.isNullOrBlank()) {
                    val searchDirs = mutableListOf<File>()
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.let { searchDirs.add(it) }
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)?.let { searchDirs.add(it) }
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)?.let { searchDirs.add(it) }
                    searchDirs.add(File("/storage/emulated/0"))

                    val storageRoot = File("/storage")
                    if (storageRoot.exists() && storageRoot.isDirectory) {
                        storageRoot.listFiles()?.let { searchDirs.addAll(it) }
                    }

                    for (dir in searchDirs) {
                        if (dir.exists()) {
                            val target = File(dir, displayName)
                            if (target.exists() && target.length() > 0L) {
                                return target.absolutePath
                            }
                            // 하위 DCIM 폴더 등 1단계 탐색
                            val subDcim = File(dir, "DCIM/$displayName")
                            if (subDcim.exists() && subDcim.length() > 0L) {
                                return subDcim.absolutePath
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        return null
    }

    /**
     * ExoPlayer에서 재생 가능한 안전하고 지속적인 Uri를 반환합니다.
     * 실제 로컬 파일이 발견되면 영구적인 file:/// Uri로 반환하여 권한 만료를 방지합니다.
     */
    fun resolveSafePlaybackUri(context: Context, urlOrUri: String): Uri {
        val localPath = resolveToFilePath(context, urlOrUri)
        if (localPath != null) {
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                return Uri.fromFile(file)
            }
        }

        if (urlOrUri.startsWith("/") || urlOrUri.startsWith("file://")) {
            return Uri.fromFile(File(urlOrUri.removePrefix("file://")))
        }

        return Uri.parse(urlOrUri)
    }
}
