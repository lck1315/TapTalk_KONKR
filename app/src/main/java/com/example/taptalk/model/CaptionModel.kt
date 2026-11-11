package com.example.taptalk.model

/**
 * 단어 상세 정보 모델
 * @param word 단어 표제어
 * @param pronunciation 발음 기호 (IPA)
 * @param partOfSpeech 품사 (명사, 동사, 구동사 등)
 * @param meaning 한국어 주요 의미
 * @param example 예문
 */
data class WordDetail(
    val word: String,
    val pronunciation: String = "",
    val partOfSpeech: String = "단어",
    val meaning: String,
    val definition: String = "",
    val example: String = "",
    val audioUrl: String = "",
    val meaningsList: List<String> = emptyList(),
    val definitionsList: List<String> = emptyList(),
    val examplesList: List<Pair<String, String>> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList()
)

/**
 * 자막 데이터 모델
 * @param id 자막 식별자
 * @param startMs 시작 시점 (밀리초)
 * @param endMs 종료 시점 (밀리초)
 * @param text 영어 원문
 * @param translation 한국어 번역
 * @param words 문장 내 주요 단어 및 숙어 사전 정보 목록
 */
data class SubtitleItem(
    val id: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val translation: String,
    val words: List<WordDetail> = emptyList(),
    val grammar: SentenceGrammar? = null
)

/**
 * 내 단어장에 저장된 단어
 */
data class SavedWord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val wordDetail: WordDetail,
    val sourceSentence: String = "",
    val sourceStartMs: Long = 0L,
    val savedAtMillis: Long = System.currentTimeMillis()
)
