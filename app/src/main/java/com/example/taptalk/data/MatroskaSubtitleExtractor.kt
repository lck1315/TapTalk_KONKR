package com.example.taptalk.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.extractor.*
import androidx.media3.extractor.mkv.MatroskaExtractor
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.service.SentenceTranslationService
import java.io.File

object MatroskaSubtitleExtractor {
    private const val TAG = "MatroskaSubExtractor"

    fun extractSubtitles(file: File, context: Context): List<SubtitleItem> {
        val cacheDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
        val cacheFile = File(cacheDir, "${file.name}.srt")
        if (cacheFile.exists() && cacheFile.length() > 0) {
            val cachedSubs = SrtParser.parseFile(cacheFile)
            if (cachedSubs.isNotEmpty()) {
                Log.i(TAG, "⚡ Loaded ${cachedSubs.size} subtitles from fast cache: ${cacheFile.name}")
                return cachedSubs
            }
        }

        val result = mutableListOf<SubtitleItem>()
        return try {
            val dataSource = DefaultDataSource.Factory(context).createDataSource()
            val dataSpec = DataSpec(Uri.fromFile(file))
            val length = dataSource.open(dataSpec)
            var extractorInput: ExtractorInput = DefaultExtractorInput(dataSource, 0, length)

            val extractor = MatroskaExtractor()
            val capturedCues = mutableListOf<Pair<Long, String>>()

            val dummyOutput = DummyTrackOutput()

            val extractorOutput = object : ExtractorOutput {
                override fun track(id: Int, type: Int): TrackOutput {
                    if (type == C.TRACK_TYPE_TEXT) {
                        return object : TrackOutput {
                            override fun format(format: Format) {
                                Log.i(TAG, "Subtitle track $id format: $format")
                            }

                            override fun sampleData(
                                input: androidx.media3.common.DataReader,
                                length: Int,
                                allowEndOfInput: Boolean,
                                sampleDataPart: Int
                            ): Int {
                                val bytes = ByteArray(length)
                                return input.read(bytes, 0, length)
                            }

                            override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
                                val bytes = ByteArray(length)
                                data.readBytes(bytes, 0, length)
                                val text = String(bytes, Charsets.UTF_8).trim()
                                if (text.isNotBlank()) {
                                    capturedCues.add(Pair(0L, text))
                                }
                            }

                            override fun sampleMetadata(
                                timeUs: Long,
                                flags: Int,
                                size: Int,
                                offset: Int,
                                cryptoData: TrackOutput.CryptoData?
                            ) {
                                val timeMs = timeUs / 1000L
                                if (capturedCues.isNotEmpty()) {
                                    val last = capturedCues.last()
                                    if (last.first == 0L) {
                                        capturedCues[capturedCues.size - 1] = Pair(timeMs, last.second)
                                    }
                                }
                            }
                        }
                    }
                    return dummyOutput
                }

                override fun endTracks() {}
                override fun seekMap(seekMap: SeekMap) {}
            }

            extractor.init(extractorOutput)
            val positionHolder = PositionHolder()

            while (true) {
                val readResult = extractor.read(extractorInput, positionHolder)
                if (readResult == Extractor.RESULT_END_OF_INPUT) {
                    break
                } else if (readResult == Extractor.RESULT_SEEK) {
                    dataSource.close()
                    val newSpec = DataSpec.Builder().setUri(Uri.fromFile(file)).setPosition(positionHolder.position).build()
                    val newLength = dataSource.open(newSpec)
                    extractorInput = DefaultExtractorInput(dataSource, positionHolder.position, newLength)
                }
            }

            dataSource.close()
            Log.i(TAG, "Extracted ${capturedCues.size} raw subtitle cues from MKV: ${file.name}")

            var id = 1
            capturedCues.forEach { (timeMs, rawText) ->
                val clean = cleanText(rawText)
                if (clean.isNotBlank()) {
                    result.add(
                        SubtitleItem(
                            id = id++,
                            startMs = timeMs,
                            endMs = timeMs + 3500L,
                            text = clean,
                            translation = SentenceTranslationService.translateFast(clean) ?: ""
                        )
                    )
                }
            }

            // endMs 보정
            for (i in 0 until result.size - 1) {
                val nextStart = result[i + 1].startMs
                if (result[i].endMs > nextStart) {
                    result[i] = result[i].copy(endMs = nextStart)
                }
            }

            // 고속 로딩을 위해 앱 캐시에 SRT 파일로 보관
            try {
                val sb = java.lang.StringBuilder()
                result.forEach { sub ->
                    val startFormatted = formatSrtTime(sub.startMs)
                    val endFormatted = formatSrtTime(sub.endMs)
                    sb.append("${sub.id}\n")
                    sb.append("$startFormatted --> $endFormatted\n")
                    sb.append("${sub.text}\n\n")
                }
                cacheFile.writeText(sb.toString(), Charsets.UTF_8)
                Log.i(TAG, "💾 Cached ${result.size} subtitles to: ${cacheFile.name}")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to write subtitle cache", e)
            }

            result
        } catch (e: Exception) {
            Log.e(TAG, "Error in MatroskaSubtitleExtractor", e)
            result
        }
    }

    private fun formatSrtTime(ms: Long): String {
        val hours = ms / 3600000
        val minutes = (ms % 3600000) / 60000
        val seconds = (ms % 60000) / 1000
        val millis = ms % 1000
        return String.format("%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    private fun cleanText(text: String): String {
        return text
            .replace(Regex("<[^>]*>"), "")
            .replace(Regex("\\{[^}]*\\}"), "")
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
