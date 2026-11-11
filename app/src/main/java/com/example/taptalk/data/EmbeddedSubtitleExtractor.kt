package com.example.taptalk.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import com.example.taptalk.service.SentenceTranslationService
import java.nio.ByteBuffer

object EmbeddedSubtitleExtractor {
    private const val TAG = "EmbeddedSubExtractor"

    fun extractSubtitles(filePathOrUri: String, context: Context): List<SubtitleItem> {
        val safePath = VideoPathResolver.resolveToFilePath(context, filePathOrUri)
        val directFile = safePath?.let { java.io.File(it) } ?: if (filePathOrUri.startsWith("/") || filePathOrUri.startsWith("file://")) {
            java.io.File(filePathOrUri.removePrefix("file://"))
        } else null

        // 1. MKV / WebM 파일인 경우 Media3 기반 초고속 MatroskaSubtitleExtractor 우선 적용
        if (directFile != null && directFile.exists() && directFile.isFile) {
            val ext = directFile.extension.lowercase()
            if (ext == "mkv" || ext == "webm") {
                Log.i(TAG, "Attempting MatroskaSubtitleExtractor on: ${directFile.absolutePath}")
                val mkvSubs = MatroskaSubtitleExtractor.extractSubtitles(directFile, context)
                if (mkvSubs.isNotEmpty()) {
                    Log.i(TAG, "MatroskaSubtitleExtractor extracted ${mkvSubs.size} subtitles!")
                    return mkvSubs
                }
            }
        }

        // 2. 기타 포맷 또는 Fallback: Android 프레임워크 MediaExtractor
        val extractor = MediaExtractor()
        var pfd: android.os.ParcelFileDescriptor? = null
        return try {
            if (directFile != null && directFile.exists() && directFile.isFile) {
                extractor.setDataSource(directFile.absolutePath)
            } else if (filePathOrUri.startsWith("/") || filePathOrUri.startsWith("file://")) {
                val cleanPath = filePathOrUri.removePrefix("file://")
                val localFile = java.io.File(cleanPath)
                if (localFile.exists() && localFile.isFile) {
                    extractor.setDataSource(localFile.absolutePath)
                } else {
                    Log.w(TAG, "File path does not exist on disk: $cleanPath")
                    return emptyList()
                }
            } else {
                val uri = Uri.parse(filePathOrUri)
                pfd = context.contentResolver.openFileDescriptor(uri, "r")
                if (pfd != null) {
                    extractor.setDataSource(pfd.fileDescriptor)
                } else {
                    extractor.setDataSource(context, uri, null)
                }
            }

            var textTrackIndex = -1
            var bestScore = -1

            Log.e(TAG, "Starting extraction for: $filePathOrUri (safePath=$safePath)")
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                val lang = if (format.containsKey(MediaFormat.KEY_LANGUAGE)) format.getString(MediaFormat.KEY_LANGUAGE) else ""
                Log.e(TAG, "Track $i: mime=$mime, lang=$lang, format=$format")

                if (mime.startsWith("text/") || mime.contains("subrip") || mime.contains("vtt") || mime.contains("ssa")) {
                    var score = 1
                    if (lang?.equals("eng", ignoreCase = true) == true || lang?.equals("en", ignoreCase = true) == true) {
                        score = 10
                    }
                    if (score > bestScore) {
                        bestScore = score
                        textTrackIndex = i
                    }
                }
            }

            if (textTrackIndex == -1) {
                Log.e(TAG, "No embedded subtitle track found in $filePathOrUri (trackCount=${extractor.trackCount})")
                return emptyList()
            }

            extractor.selectTrack(textTrackIndex)
            val buffer = ByteBuffer.allocate(65536)
            val result = mutableListOf<SubtitleItem>()
            var cueId = 1

            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val timeUs = extractor.sampleTime
                val startMs = timeUs / 1000L
                val bytes = ByteArray(sampleSize)
                buffer.get(bytes)
                val rawText = String(bytes, Charsets.UTF_8).trim()

                val cleanText = cleanSubText(rawText)
                if (cleanText.isNotBlank()) {
                    val words = cleanText.split(Regex("\\s+"))
                        .map { it.replace(Regex("[^a-zA-Z]"), "") }
                        .filter { it.isNotBlank() }
                    val wordDetails = words.map { w ->
                        val base = KoreanWordDictionary.lookup(w)
                            ?: WordDetail(
                                word = w,
                                pronunciation = "/${w.lowercase()}/",
                                partOfSpeech = "단어",
                                meaning = w,
                                example = cleanText
                            )
                        WordDictionaryHelper.enrichWordDetail(base, cleanText)
                    }

                    val fastTranslation = SentenceTranslationService.translateFast(cleanText) ?: ""

                    result.add(
                        SubtitleItem(
                            id = cueId++,
                            startMs = startMs,
                            endMs = startMs + 3500L,
                            text = cleanText,
                            translation = fastTranslation,
                            words = wordDetails
                        )
                    )
                }
                extractor.advance()
            }

            // endMs 보정: 다음 자막의 시작 시간 직전까지로 자동 조정
            for (i in 0 until result.size - 1) {
                val nextStart = result[i + 1].startMs
                if (result[i].endMs > nextStart) {
                    result[i] = result[i].copy(endMs = nextStart)
                }
            }

            Log.d(TAG, "Extracted ${result.size} embedded subtitles from $filePathOrUri!")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting embedded subtitles from $filePathOrUri", e)
            emptyList()
        } finally {
            try {
                pfd?.close()
            } catch (_: Exception) {}
            try {
                extractor.release()
            } catch (_: Exception) {}
        }
    }

    private fun cleanSubText(text: String): String {
        return text
            .replace(Regex("<[^>]*>"), "")           // HTML 태그 제거
            .replace(Regex("\\{[^}]*\\}"), "")         // SSA/ASS 스타일 태그 {\an8}, {\pos...} 제거
            .replace(Regex("[\\r\\n\\t]+"), " ")       // 개행 정규화
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
