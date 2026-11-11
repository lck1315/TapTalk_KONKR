package com.example.taptalk.data

import android.content.Context
import android.content.SharedPreferences
import com.example.taptalk.model.SavedWord
import com.example.taptalk.model.WordDetail
import org.json.JSONArray
import org.json.JSONObject

class VocabularyRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("taptalk_vocab_prefs", Context.MODE_PRIVATE)
    private val KEY_SAVED_WORDS = "key_saved_words"

    /**
     * 저장된 모든 단어 목록을 로컬 스토리지에서 조회합니다.
     */
    fun getSavedWords(): List<SavedWord> {
        val jsonString = prefs.getString(KEY_SAVED_WORDS, null) ?: return emptyList()
        val list = mutableListOf<SavedWord>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val wordObj = obj.getJSONObject("wordDetail")

                val wordDetail = WordDetail(
                    word = wordObj.optString("word"),
                    pronunciation = wordObj.optString("pronunciation"),
                    partOfSpeech = wordObj.optString("partOfSpeech", "단어"),
                    meaning = wordObj.optString("meaning"),
                    definition = wordObj.optString("definition"),
                    example = wordObj.optString("example"),
                    audioUrl = wordObj.optString("audioUrl")
                )

                list.add(
                    SavedWord(
                        id = obj.optString("id"),
                        wordDetail = wordDetail,
                        sourceSentence = obj.optString("sourceSentence"),
                        sourceStartMs = obj.optLong("sourceStartMs"),
                        savedAtMillis = obj.optLong("savedAtMillis")
                    )
                )
            }
        } catch (_: Exception) {
            // 파싱 오류 발생 시 안전하게 빈 목록 반환
        }
        return list
    }

    /**
     * 단어를 로컬 스토리지에 영구 저장합니다.
     */
    fun saveWord(savedWord: SavedWord) {
        val currentList = getSavedWords().toMutableList()
        // 중복 방지
        currentList.removeAll { it.wordDetail.word.equals(savedWord.wordDetail.word, ignoreCase = true) }
        currentList.add(0, savedWord) // 최신 저장 단어가 위로
        persistList(currentList)
    }

    /**
     * 단어를 로컬 스토리지에서 삭제합니다.
     */
    fun removeWord(wordId: String) {
        val currentList = getSavedWords().toMutableList()
        currentList.removeAll { it.id == wordId }
        persistList(currentList)
    }

    /**
     * 특정 단어 표제어로 삭제합니다.
     */
    fun removeWordByText(wordText: String) {
        val currentList = getSavedWords().toMutableList()
        currentList.removeAll { it.wordDetail.word.equals(wordText, ignoreCase = true) }
        persistList(currentList)
    }

    private fun persistList(list: List<SavedWord>) {
        val jsonArray = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("sourceSentence", item.sourceSentence)
                put("sourceStartMs", item.sourceStartMs)
                put("savedAtMillis", item.savedAtMillis)

                val wordObj = JSONObject().apply {
                    put("word", item.wordDetail.word)
                    put("pronunciation", item.wordDetail.pronunciation)
                    put("partOfSpeech", item.wordDetail.partOfSpeech)
                    put("meaning", item.wordDetail.meaning)
                    put("definition", item.wordDetail.definition)
                    put("example", item.wordDetail.example)
                    put("audioUrl", item.wordDetail.audioUrl)
                }
                put("wordDetail", wordObj)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_WORDS, jsonArray.toString()).apply()
    }
}
