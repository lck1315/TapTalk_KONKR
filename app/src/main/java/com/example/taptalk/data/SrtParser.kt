package com.example.taptalk.data

import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail
import com.example.taptalk.service.SentenceTranslationService
import java.io.File

object SrtParser {
    fun parse(content: String): List<SubtitleItem> {
        val items = mutableListOf<SubtitleItem>()
        val blocks = content.replace("\r\n", "\n").replace("\r", "\n").split("\n\n")

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.size < 2) continue

            val timeLineIndex = if (lines[0].contains("-->")) 0 else 1
            if (timeLineIndex >= lines.size || !lines[timeLineIndex].contains("-->")) continue

            val timeParts = lines[timeLineIndex].split("-->")
            if (timeParts.size != 2) continue

            val startMs = parseTimestamp(timeParts[0].trim()) ?: continue
            val endMs = parseTimestamp(timeParts[1].trim()) ?: (startMs + 3000L)

            val textLines = lines.subList(timeLineIndex + 1, lines.size)
            val fullText = textLines.joinToString(" ")
                .replace(Regex("<[^>]*>"), "")
                .replace(Regex("\\s+"), " ")
                .trim()

            if (fullText.isBlank()) continue

            val words = fullText.split(Regex("\\s+"))
                .map { it.replace(Regex("[^a-zA-Z]"), "") }
                .filter { it.isNotBlank() }
            val wordDetails = words.map { w ->
                val base = KoreanWordDictionary.lookup(w)
                    ?: WordDetail(
                        word = w,
                        pronunciation = "/${w.lowercase()}/",
                        partOfSpeech = "단어",
                        meaning = w,
                        example = fullText
                    )
                WordDictionaryHelper.enrichWordDetail(base, fullText)
            }

            val translation = SentenceTranslationService.translateFast(fullText) ?: ""

            items.add(
                SubtitleItem(
                    id = items.size + 1,
                    startMs = startMs,
                    endMs = endMs,
                    text = fullText,
                    translation = translation,
                    words = wordDetails
                )
            )
        }
        return items
    }

    private fun parseTimestamp(timeStr: String): Long? {
        try {
            val clean = timeStr.replace(",", ".").trim()
            val parts = clean.split(":")
            if (parts.size == 3) {
                val hours = parts[0].toLong()
                val minutes = parts[1].toLong()
                val secParts = parts[2].split(".")
                val seconds = secParts[0].toLong()
                val millis = if (secParts.size > 1) secParts[1].padEnd(3, '0').take(3).toLong() else 0L
                return (hours * 3600 + minutes * 60 + seconds) * 1000 + millis
            } else if (parts.size == 2) {
                val minutes = parts[0].toLong()
                val secParts = parts[1].split(".")
                val seconds = secParts[0].toLong()
                val millis = if (secParts.size > 1) secParts[1].padEnd(3, '0').take(3).toLong() else 0L
                return (minutes * 60 + seconds) * 1000 + millis
            }
        } catch (_: Exception) {}
        return null
    }

    fun parseFile(file: File): List<SubtitleItem> {
        return if (file.exists() && file.isFile) {
            parse(file.readText())
        } else {
            emptyList()
        }
    }
}
