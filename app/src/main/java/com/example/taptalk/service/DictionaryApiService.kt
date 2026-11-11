package com.example.taptalk.service

import com.example.taptalk.data.KoreanWordDictionary
import com.example.taptalk.model.WordDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object DictionaryApiService {

    private const val FREE_DICT_URL = "https://api.dictionaryapi.dev/api/v2/entries/en/"

    /**
     * 영단어에 대해 한국어 뜻(meaning), 발음기호, 오디오 URL, 영영 정의를 조회합니다.
     * 1) 내장 영한 사전(KoreanWordDictionary) 1차 조회 (오프라인 지원)
     * 2) Free Dictionary API로 정확한 발음 기호 및 원어민 발음 오디오 URL 조회
     * 3) 한국어 뜻이 없을 경우 Google Translate 무료 API를 통해 실시간 한글 뜻 번역 보강
     */
    suspend fun fetchWordDetail(
        word: String,
        fallbackDetail: WordDetail? = null
    ): WordDetail = withContext(Dispatchers.IO) {
        val cleanWord = word.trim().lowercase().replace(Regex("[^a-zA-Z]"), "")
        if (cleanWord.isEmpty()) {
            return@withContext fallbackDetail ?: WordDetail(word = word, meaning = "단어를 찾을 수 없습니다.")
        }

        // 1. 오프라인 사전 로딩 대기 (최대 1초)
        var waitCount = 0
        while (!KoreanWordDictionary.isJsonLoaded && waitCount < 20) {
            kotlinx.coroutines.delay(50)
            waitCount++
        }

        // 2. 내장 영한 종합 사전 조회 (우선순위 1)
        val localDict = KoreanWordDictionary.lookup(cleanWord)

        // fallbackDetail 한국어 뜻 유효성 검사 (단어가 일치하거나 숙어 보강된 경우만 허용)
        val isFallbackValid = fallbackDetail?.let { fb ->
            val fbClean = fb.word.lowercase().replace(Regex("[^a-zA-Z]"), "")
            val text = fb.meaning
            (fbClean == cleanWord || text.contains("(")) &&
                Regex("[가-힣]").containsMatchIn(text) &&
                !text.contains("조회") &&
                !text.contains("찾을 수 없")
        } == true

        var meaning = when {
            isFallbackValid -> fallbackDetail!!.meaning
            localDict != null && localDict.meaning.isNotBlank() && !localDict.meaning.contains("찾을 수 없") -> localDict.meaning
            else -> ""
        }
        var pronunciation = localDict?.pronunciation?.takeIf { it.isNotBlank() && !it.contains("/$cleanWord/") }
            ?: fallbackDetail?.pronunciation?.takeIf { it.isNotBlank() && !it.contains("/$cleanWord/") }
            ?: ""
        var partOfSpeech = when {
            localDict != null && localDict.partOfSpeech.isNotBlank() && localDict.partOfSpeech != "단어" -> localDict.partOfSpeech
            fallbackDetail != null && fallbackDetail.partOfSpeech.isNotBlank() && fallbackDetail.partOfSpeech != "단어" -> fallbackDetail.partOfSpeech
            else -> "단어"
        }
        var example = fallbackDetail?.example ?: localDict?.example ?: ""
        var englishDefinition = ""
        var audioUrl = ""
        val collectedDefinitions = mutableListOf<String>()
        val collectedExamples = mutableListOf<Pair<String, String>>()
        val collectedSynonyms = mutableSetOf<String>()
        val collectedAntonyms = mutableSetOf<String>()

        // 3. Free Dictionary API로 정확한 발음 기호, 영문 품사, 영영 정의, 원어민 오디오 조회
        try {
            val url = URL(FREE_DICT_URL + cleanWord)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3000
                readTimeout = 3000
                setRequestProperty("Accept", "application/json")
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = reader.use { it.readText() }
                connection.disconnect()

                val jsonArray = JSONArray(response)
                if (jsonArray.length() > 0) {
                    val firstEntry = jsonArray.getJSONObject(0)
                    val phonetic = firstEntry.optString("phonetic", "")
                    if (phonetic.isNotBlank() && pronunciation.isBlank()) {
                        pronunciation = phonetic
                    }

                    // 오디오 파싱
                    val phoneticsArray = firstEntry.optJSONArray("phonetics")
                    if (phoneticsArray != null) {
                        for (i in 0 until phoneticsArray.length()) {
                            val pObj = phoneticsArray.getJSONObject(i)
                            if (pronunciation.isBlank() && pObj.has("text")) {
                                pronunciation = pObj.optString("text", "")
                            }
                            if (audioUrl.isBlank() && pObj.has("audio") && pObj.optString("audio").isNotBlank()) {
                                audioUrl = pObj.optString("audio")
                            }
                        }
                    }

                    // 품사, 영영 정의, 예문, 유의어/반의어 다중 파싱
                    val meaningsArray = firstEntry.optJSONArray("meanings")
                    if (meaningsArray != null && meaningsArray.length() > 0) {
                        for (mIdx in 0 until meaningsArray.length()) {
                            val mObj = meaningsArray.getJSONObject(mIdx)
                            val posRaw = mObj.optString("partOfSpeech", "")
                            val posKor = mapEnglishPosToKorean(posRaw)

                            if (partOfSpeech == "단어" || partOfSpeech.isBlank()) {
                                partOfSpeech = posKor
                            }

                            // 유의어/반의어 수집
                            val synArr = mObj.optJSONArray("synonyms")
                            if (synArr != null) {
                                for (s in 0 until synArr.length()) {
                                    val synWord = synArr.getString(s).trim()
                                    if (synWord.isNotBlank()) collectedSynonyms.add(synWord)
                                }
                            }
                            val antArr = mObj.optJSONArray("antonyms")
                            if (antArr != null) {
                                for (a in 0 until antArr.length()) {
                                    val antWord = antArr.getString(a).trim()
                                    if (antWord.isNotBlank()) collectedAntonyms.add(antWord)
                                }
                            }

                            val defArray = mObj.optJSONArray("definitions")
                            if (defArray != null) {
                                for (dIdx in 0 until defArray.length()) {
                                    val dObj = defArray.getJSONObject(dIdx)
                                    val defText = dObj.optString("definition", "").trim()
                                    if (defText.isNotBlank()) {
                                        val formattedDef = if (posKor.isNotBlank()) "[$posKor] $defText" else defText
                                        collectedDefinitions.add(formattedDef)
                                    }
                                    val apiEx = dObj.optString("example", "").trim().removeSurrounding("\"")
                                    if (apiEx.isNotBlank() && collectedExamples.isEmpty()) {
                                        val koEx = translateToKorean(apiEx)
                                        if (koEx.isNotBlank() && Regex("[가-힣]").containsMatchIn(koEx)) {
                                            collectedExamples.add(Pair(apiEx, koEx))
                                        }
                                    }
                                }
                            }
                        }

                        if (collectedDefinitions.isNotEmpty()) {
                            englishDefinition = collectedDefinitions.first()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Free Dictionary API 실패 무시
        }

        // 4. 한국어 뜻이 아직 비어있다면 실시간 온라인 번역 API로 한글 뜻 보강!
        val meaningHasKorean = Regex("[가-힣]").containsMatchIn(meaning) && !meaning.contains("조회")
        if (!meaningHasKorean) {
            val translated = translateToKorean(cleanWord)
            if (translated.isNotBlank() && Regex("[가-힣]").containsMatchIn(translated)) {
                meaning = translated
            } else if (localDict != null && localDict.meaning.isNotBlank()) {
                meaning = localDict.meaning
            } else {
                meaning = "'$cleanWord' (사전 준비 중)"
            }
        }

        val rawDetail = WordDetail(
            word = word.trim().replace(Regex("[^a-zA-Z]"), "").ifBlank { cleanWord },
            pronunciation = pronunciation.ifBlank { "/$cleanWord/" },
            partOfSpeech = partOfSpeech,
            meaning = meaning,
            definition = englishDefinition,
            example = example,
            audioUrl = audioUrl,
            definitionsList = collectedDefinitions,
            examplesList = collectedExamples,
            synonyms = collectedSynonyms.take(10),
            antonyms = collectedAntonyms.take(10)
        )

        return@withContext com.example.taptalk.data.WordDictionaryHelper.enrichWordDetail(
            base = rawDetail,
            contextSentence = fallbackDetail?.example
        )
    }

    private fun mapEnglishPosToKorean(pos: String): String {
        return when (pos.lowercase().trim()) {
            "noun" -> "명사"
            "verb" -> "동사"
            "adjective" -> "형용사"
            "adverb" -> "부사"
            "pronoun" -> "대명사"
            "preposition" -> "전치사"
            "conjunction" -> "접속사"
            "interjection", "exclamation" -> "감탄사"
            else -> pos
        }
    }

    /**
     * 다중 온라인 번역 엔드포인트를 통해 영단어를 한국어로 실시간 번역 (1차 Google Dict, 2차 MyMemory, 3차 Google GTX)
     */
    private fun translateToKorean(englishWord: String): String {
        val clean = englishWord.trim().lowercase()
        if (clean.isEmpty()) return ""

        // 1차: Google Chrome Dictionary API (가장 빠르고 429 차단 없음)
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val targetUrl = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=en&tl=ko&q=$encoded"
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2500
                readTimeout = 2500
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val json = JSONArray(text)
                if (json.length() > 0) {
                    val result = json.optString(0, "").trim()
                    if (result.isNotBlank() && !result.equals(clean, ignoreCase = true)) {
                        return result
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to next engine
        }

        // 2차: MyMemory Translation API
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val targetUrl = "https://api.mymemory.translated.net/get?q=$encoded&langpair=en|ko"
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3000
                readTimeout = 3000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val json = org.json.JSONObject(text)
                val trans = json.optJSONObject("responseData")?.optString("translatedText", "")?.trim() ?: ""
                if (trans.isNotBlank() && !trans.equals(clean, ignoreCase = true) && !trans.startsWith("MYMEMORY WARNING")) {
                    return trans
                }
            }
        } catch (_: Exception) {
            // Fallback to next engine
        }

        // 3차: Google GTX Translation API
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val targetUrl = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ko&dt=t&q=$encoded"
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2500
                readTimeout = 2500
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val json = JSONArray(text)
                val lines = json.optJSONArray(0)
                if (lines != null && lines.length() > 0) {
                    val firstLine = lines.optJSONArray(0)
                    if (firstLine != null) {
                        val result = firstLine.optString(0, "").trim()
                        if (result.isNotBlank() && !result.equals(clean, ignoreCase = true)) {
                            return result
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // All online engines failed
        }

        return ""
    }
}
