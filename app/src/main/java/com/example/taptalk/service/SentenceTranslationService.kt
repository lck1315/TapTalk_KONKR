package com.example.taptalk.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * 영어 문장을 기계적 단어 나열이 아닌 자연스럽고 매끄러운 한국어 문맥으로 번역하는 서비스
 */
object SentenceTranslationService {

    private val cache: ConcurrentHashMap<String, String> = ConcurrentHashMap()

    // 1. 미드(프렌즈 등) 및 일상 회화 단골 대사 자연스러운 번역 데이터베이스
    private val curatedTranslations: Map<String, String> = mapOf(
        // 프렌즈 S01E01 및 인기 미드 주요 명대사
        "There's nothing to tell. It's just some guy I work with." to "말할 것도 없어. 그냥 같이 일하는 사람일 뿐이야.",
        "There's nothing to tell! He's just some guy I work with!" to "말할 것도 없어! 그냥 같이 일하는 사람일 뿐이야!",
        "There's nothing to tell! It's just some guy I work with!" to "말할 것도 없어! 그냥 같이 일하는 사람일 뿐이야!",
        "Come on. You're going out with a guy." to "에이, 남자랑 데이트하러 가는 거잖아.",
        "C'mon, you're going out with the guy!" to "에이, 그 남자랑 데이트하러 가는 거잖아!",
        "There's gotta be something wrong with him!" to "분명 그 사람 어딘가 이상한 구석이 있을 거야!",
        "So does he have a hump and a hair piece?" to "혹이라도 달렸어? 혹에 가발이라도 썼냐고?",
        "So does he have a hump? A hump and a hairpiece?" to "그래서 혹이라도 있대? 혹에 가발까지 썼어?",
        "Wait, does he eat chalk?" to "잠깐, 분필이라도 씹어 먹는 사람이야?",
        "Just, 'cause, I don't want, her to go through what I went through with Carl- oh!" to "그냥 내가 칼이랑 겪었던 그런 끔찍한 일을 안 겪었으면 해서 그래!",
        "Okay, everybody relax. This is not even a date." to "자자 다들 진정해. 이건 데이트도 아니야.",
        "It's just two people going out to dinner and- not having sex." to "그냥 둘이 저녁 한 끼 먹는 거고, 잠자리는 없는 거야.",
        "Sounds like a date to me." to "내가 보기엔 완전 데이트 같은데.",
        "Carol moved her stuff out today." to "캐롤이 오늘 짐을 다 뺐어.",
        "Let me get you some coffee." to "커피 한 잔 가져다줄게.",
        "No, don't! Stop cleansing my aura!" to "아니, 하지 마! 내 아우라 정화하지 말라고!",
        "Just leave my aura alone, okay?" to "내 아우라 좀 그냥 내버려 둬, 알았지?",
        "I'll be fine, alright? Really, everyone. I hope she'll be very happy." to "난 괜찮을 거야, 알았지? 진짜로. 그 사람이 정말 행복하길 바라.",
        "No you don't." to "전혀 안 그렇잖아.",
        "No I don't, to hell with her, she left me!" to "그래 안 그래, 젠장 지옥에나 가라지, 날 버리고 떠났는데!",
        "And you never knew she was a lesbian?" to "그 여자가 레즈비언인 걸 진짜 몰랐어?",
        "No!! Okay?!" to "몰랐다고!! 됐어?!",
        "Why does everyone keep fixating on that?" to "왜 다들 그것만 물고 늘어지는 거야?",
        "She didn't know, how should I know?" to "본인도 몰랐는데 내가 어떻게 알았겠어?",
        "Sometimes I wish I was a lesbian..." to "가끔은 나도 레즈비언이었으면 좋겠어...",
        "Did I say that out loud?" to "내가 그걸 입 밖으로 소리 내서 말했나?",
        "I told mom and dad last night, they seemed to take it pretty well." to "어젯밤 부모님께 말씀드렸는데 꽤 담담하게 받아들이시더라고.",
        "Hi." to "안녕...",
        "This guy says hello, I wanna kill myself." to "이 사람은 인사만 해도 내가 다 죽고 싶어지네.",
        "...and tied it around my neck. -Cookie?" to "...그리고 내 목에 묶었어. -쿠키 먹을래?",
        "-...and tied it around my neck. -Cookie?" to "...그리고 내 목에 묶었어. -쿠키 먹을래?",
        "I just feel like someone reached down my throat, grabbed my small intestine, pulled it out of my mouth and tied it around my neck." to "누가 내 목구멍에 손을 집어넣어 창자를 꺼내서 목에 묶어놓은 기분이야.",
        "Cookie?" to "쿠키 먹을래?",
        "-Cookie?" to "-쿠키 먹을래?",
        "No, I'm fine, thanks." to "아니야, 난 됐어, 고마워.",
        "Sweet 'n Low?" to "설탕 대신 인공감미료 넣을까?",
        "Tell me, did she have the tape?" to "말해봐, 비디오테이프 가지고 있었어?",
        "Strip joint." to "스트립 클럽.",
        "Gravy boat." to "그레이비 소스 그릇.",
        "You got screwed." to "너 완전히 당했네.",
        "I know, I know." to "알아, 나도 안다고.",
        "So what are you going to do?" to "그래서 이제 어떻게 할 거야?",
        "I don't know." to "나도 모르겠어.",
        "Welcome to the real world! It sucks. You're gonna love it." to "현실 세계에 온 걸 환영해! 엉망진창이지만 아주 마음에 들 거야."
    )

    init {
        // 엄선 번역들을 캐시에 등록
        curatedTranslations.forEach { (en, ko) ->
            cache[normalizeKey(en)] = ko
        }
    }

    /**
     * assets/friends_s01e01.json 등 오프라인 자연어 대사 데이터베이스 로드
     */
    fun init(context: android.content.Context) {
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            try {
                context.assets.open("friends_s01e01.json").use { stream ->
                    val reader = java.io.InputStreamReader(stream, "UTF-8")
                    val json = JSONObject(reader.readText())
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val en = keys.next()
                        val ko = json.optString(en, "")
                        if (ko.isNotBlank()) {
                            cache[normalizeKey(en)] = ko
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun normalizeKey(text: String): String {
        return text.trim()
            .replace(Regex("^[\\-\\s\\.]+"), "")
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("[^a-zA-Z0-9 ]"), "")
            .replace(Regex("\\s+"), " ")
            .lowercase()
    }

    /**
     * 캐시 또는 엄선 데이터베이스에서 즉시 반환 (0ms 지연)
     */
    fun translateFast(englishText: String): String? {
        val clean = englishText.trim()
        if (clean.isBlank()) return ""

        val key = normalizeKey(clean)
        cache[key]?.let { return it }

        // 문장 부호 약간 달라도 매칭
        val strippedKey = key.replace(Regex("[^a-zA-Z0-9 ]"), "").trim()
        val found = cache.entries.firstOrNull {
            it.key.replace(Regex("[^a-zA-Z0-9 ]"), "").trim() == strippedKey
        }
        if (found != null) {
            cache[key] = found.value
            return found.value
        }

        return null
    }

    /**
     * 문장 전체 맥락을 고려한 고품질 실시간 온라인 자연어 번역 (비동기 처리)
     */
    suspend fun translateOnline(englishText: String): String = withContext(Dispatchers.IO) {
        val clean = englishText.trim().replace(Regex("[\\r\\n\\t]+"), " ").replace(Regex("\\s+"), " ")
        if (clean.isBlank()) return@withContext ""

        translateFast(clean)?.let { return@withContext it }

        val key = normalizeKey(clean)

        // 1차: Google GTX Full-Sentence Translation Engine
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val targetUrl = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ko&dt=t&q=$encoded"
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3000
                readTimeout = 3000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val json = JSONArray(text)
                val lines = json.optJSONArray(0)
                if (lines != null && lines.length() > 0) {
                    val sb = StringBuilder()
                    for (i in 0 until lines.length()) {
                        val part = lines.optJSONArray(i)?.optString(0, "") ?: ""
                        sb.append(part)
                    }
                    val result = sb.toString().trim()
                    if (result.isNotBlank() && Regex("[가-힣]").containsMatchIn(result)) {
                        cache[key] = result
                        return@withContext result
                    }
                }
            }
        } catch (_: Exception) {}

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
                val json = JSONObject(text)
                val trans = json.optJSONObject("responseData")?.optString("translatedText", "")?.trim() ?: ""
                if (trans.isNotBlank() && !trans.startsWith("MYMEMORY WARNING") && Regex("[가-힣]").containsMatchIn(trans)) {
                    cache[key] = trans
                    return@withContext trans
                }
            }
        } catch (_: Exception) {}

        // 실패 시 단어 조합이 아닌, 원문 또는 깔끔한 기본 반환 (기계적 단어 이어붙이기 방지)
        return@withContext clean
    }
}
