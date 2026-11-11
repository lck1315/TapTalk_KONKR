package com.example.taptalk.service

import com.example.taptalk.data.KoreanWordDictionary
import com.example.taptalk.data.SampleData
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern

/**
 * 유튜브(YouTube) 동영상 URL에서 비디오 ID를 추출하고 공식/자동 생성 자막(TimedText)을 가져와
 * 영어 문장, 한글 번역, 클릭 가능한 단어 사전을 100% 자동 생성하는 서비스
 */
object YouTubeCaptionService {

    /**
     * 다양한 형식의 유튜브 URL에서 11자리 Video ID 추출
     */
    fun extractVideoId(url: String): String? {
        val patterns = listOf(
            Pattern.compile("(?:m\\.)?youtube\\.com/watch\\?v=([a-zA-Z0-9_-]{11})"),
            Pattern.compile("youtu\\.be/([a-zA-Z0-9_-]{11})"),
            Pattern.compile("(?:m\\.)?youtube\\.com/shorts/([a-zA-Z0-9_-]{11})"),
            Pattern.compile("(?:m\\.)?youtube\\.com/embed/([a-zA-Z0-9_-]{11})")
        )
        for (pattern in patterns) {
            val matcher = pattern.matcher(url)
            if (matcher.find()) {
                return matcher.group(1)
            }
        }
        return null
    }

    /**
     * 비디오 ID를 기반으로 유튜브 자막(TimedText)을 비동기로 가져옵니다.
     */
    suspend fun fetchCaptionsForVideo(videoId: String): List<SubtitleItem> = withContext(Dispatchers.IO) {
        val captions = mutableListOf<SubtitleItem>()
        try {
            // 1. 영어 수동/공식 자막 시도 -> 실패 시 영어 자동생성(ASR) 자막 시도
            var xmlContent = fetchTimedTextXml("https://www.youtube.com/api/timedtext?v=$videoId&lang=en")
            if (xmlContent.isBlank() || !xmlContent.contains("<text")) {
                xmlContent = fetchTimedTextXml("https://www.youtube.com/api/timedtext?v=$videoId&lang=en&kind=asr")
            }
            if (xmlContent.isBlank() || !xmlContent.contains("<text")) {
                // 한국어 기본 자막도 시도
                xmlContent = fetchTimedTextXml("https://www.youtube.com/api/timedtext?v=$videoId&lang=ko")
            }

            if (xmlContent.isNotBlank() && xmlContent.contains("<text")) {
                val parsedItems = parseTimedTextXml(xmlContent)
                captions.addAll(parsedItems)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 자막을 가져오지 못했거나 없는 경우 빈 리스트 반환
        captions
    }

    /**
     * 유튜브 TimedText XML 규격 파싱 유틸
     * <text start="1.5" dur="3.2">Hello world</text>
     */
    private suspend fun parseTimedTextXml(xml: String): List<SubtitleItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<SubtitleItem>()
        val regex = Pattern.compile("<text\\s+start=\"([0-9.]+)\"(?:\\s+dur=\"([0-9.]+)\")?[^>]*>(.*?)</text>")
        val matcher = regex.matcher(xml)

        var idCounter = 1
        while (matcher.find()) {
            try {
                val startSec = matcher.group(1)?.toDoubleOrNull() ?: continue
                val durSec = matcher.group(2)?.toDoubleOrNull() ?: 3.5
                var rawText = matcher.group(3) ?: continue

                // HTML 엔티티 해제 (&amp; -> &, &#39; -> ', &quot; -> " 등)
                rawText = rawText
                    .replace("&amp;", "&")
                    .replace("&#39;", "'")
                    .replace("&quot;", "\"")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("\n", " ")
                    .replace(Regex("<[^>]*>"), "")
                    .trim()

                if (rawText.isBlank()) continue

                val startMs = (startSec * 1000).toLong()
                val endMs = startMs + (durSec * 1000).toLong()

                // 한국어 번역문 매칭
                val fastTrans = SentenceTranslationService.translateFast(rawText)
                val finalTranslation = fastTrans ?: SentenceTranslationService.translateOnline(rawText)

                // 문장 내 영어 단어 사전 데이터 구축
                val cleanTokens = rawText.split(Regex("\\s+"))
                    .map { it.replace(Regex("[^a-zA-Z]"), "") }
                    .filter { it.isNotBlank() }

                val wordDetails = cleanTokens.map { token ->
                    KoreanWordDictionary.lookup(token)
                        ?: WordDetail(
                            word = token,
                            pronunciation = "/${token.lowercase()}/",
                            meaning = "단어",
                            example = rawText
                        )
                }

                result.add(
                    SubtitleItem(
                        id = 50000 + idCounter++,
                        startMs = startMs,
                        endMs = endMs,
                        text = rawText,
                        translation = finalTranslation.ifBlank { SampleData.translateSentenceToKorean(rawText) },
                        words = wordDetails
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        result
    }

    /**
     * HTTP GET 요청으로 TimedText XML 본문을 읽어오는 유틸
     */
    private fun fetchTimedTextXml(urlString: String): String {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line)
                }
                reader.close()
                sb.toString()
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        } finally {
            conn?.disconnect()
        }
    }
}
