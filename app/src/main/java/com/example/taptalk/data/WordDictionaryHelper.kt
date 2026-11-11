package com.example.taptalk.data

import androidx.compose.ui.graphics.Color
import com.example.taptalk.model.WordDetail

/**
 * 단어장과 사전 UI를 풍부하게 만들기 위한 헬퍼 클래스
 * - 여러 가지 한국어 뜻(다의어) 분리 및 번호화
 * - 고품질 사전 표준 예문 및 한국어 번역 매핑
 * - 품사별 맞춤 컬러 및 뱃지 스타일링 제공
 */
object WordDictionaryHelper {

    /**
     * 하나의 긴 뜻 문자열을 영한사전처럼 여러 개의 명확한 뜻 리스트로 분리합니다.
     * 예: "의미하다, 뜻하다, 못된, 비열한" -> ["의미하다, 뜻하다", "못된, 비열한"]
     * 예: "1. 달리다 2. 운영하다" -> ["달리다", "운영하다"]
     */
    fun splitMeanings(rawMeaning: String): List<String> {
        val trimmed = rawMeaning.trim()
        if (trimmed.isBlank()) return emptyList()

        // 1. 이미 "1.", "2." 또는 "(1)", "(2)" 형식으로 번호가 매겨진 경우
        if (trimmed.contains(Regex("[1-9]\\.|\\([1-9]\\)"))) {
            val tokens = trimmed.split(Regex("(?=[1-9]\\.|\\([1-9]\\))"))
                .map { it.replace(Regex("^[1-9]\\.|^\\([1-9]\\)"), "").trim() }
                .filter { it.isNotBlank() }
            if (tokens.isNotEmpty()) return tokens
        }

        // 2. 세미콜론(;) 또는 슬래시(/)로 크게 의미가 구분된 경우
        if (trimmed.contains(";") || trimmed.contains(" / ")) {
            val tokens = trimmed.split(Regex("[;]|\\s+/\\s+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
            if (tokens.isNotEmpty()) return tokens
        }

        // 3. 쉼표(,)로 나열된 뜻들 스마트 그룹핑
        val rawTokens = trimmed.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (rawTokens.size <= 2) {
            return rawTokens
        }

        // 뜻이 3개 이상이면 2개씩 묶어서 다의어 맥락을 형성 (예: ["의미하다, 뜻하다", "못된, 비열한"])
        val result = mutableListOf<String>()
        var i = 0
        while (i < rawTokens.size) {
            if (i + 1 < rawTokens.size && result.size < 3) {
                result.add("${rawTokens[i]}, ${rawTokens[i + 1]}")
                i += 2
            } else {
                result.add(rawTokens[i])
                i += 1
            }
        }
        return result.take(4) // 최대 4개 주요 뜻
    }

    /**
     * 단어에 대한 대표 사전 예문과 한국어 번역 쌍(English Sentence, Korean Translation)을 반환합니다.
     */
    fun getRichExample(
        word: String,
        partOfSpeech: String = "",
        meaning: String = "",
        fallbackSentence: String = ""
    ): Pair<String, String> {
        val clean = word.lowercase().replace(Regex("[^a-zA-Z]"), "").trim()

        // 1. 큐레이션된 고품질 대표 영한사전 예문 DB
        richExamples[clean]?.let { return it }

        // 2. 어형 복원(stemming)된 기본형 예문 탐색
        val stemmed = when {
            clean.endsWith("ing") && clean.length > 4 -> clean.removeSuffix("ing")
            clean.endsWith("ed") && clean.length > 3 -> clean.removeSuffix("ed")
            clean.endsWith("s") && clean.length > 3 -> clean.removeSuffix("s")
            else -> null
        }
        if (stemmed != null) {
            richExamples[stemmed]?.let { return it }
        }

        // 3. 영상 자막 문맥 문장이 있으면 해당 문장과 한국어 번역을 대표 예문으로 활용
        if (fallbackSentence.isNotBlank()) {
            val koTrans = SampleData.translateSentenceToKorean(fallbackSentence)
            val validKo = if (koTrans.isNotBlank() && koTrans != "번역 중...") koTrans else "영상 속 실제 회화 문장입니다."
            return Pair(fallbackSentence, validKo)
        }

        // 4. 단어에 대한 자연스러운 기본 안내 문장 반환 (어색한 기계식 단어 끼워넣기 방지)
        val displayWord = word.ifBlank { clean }
        val primaryMeaning = meaning.split(Regex("[,;/]")).firstOrNull()?.trim() ?: displayWord

        return Pair(
            "Let's remember the word \"$displayWord\" in this sentence.",
            "이 문장에서 '$displayWord'($primaryMeaning) 단어를 꼭 기억해 보세요."
        )
    }

    /**
     * 품사별 산뜻하고 명확한 뱃지 색상 테마
     */
    fun getPartOfSpeechColors(pos: String): Pair<Color, Color> {
        return when {
            pos.contains("동사") -> Pair(Color(0xFFE8F5E9), Color(0xFF2E7D32)) // 그린 톤
            pos.contains("명사") -> Pair(Color(0xFFE3F2FD), Color(0xFF1565C0)) // 블루 톤
            pos.contains("형용사") -> Pair(Color(0xFFFFF3E0), Color(0xFFE65100)) // 오렌지 톤
            pos.contains("부사") -> Pair(Color(0xFFF3E5F5), Color(0xFF7B1FA2)) // 퍼플 톤
            pos.contains("대명사") -> Pair(Color(0xFFE0F7FA), Color(0xFF00838F)) // 사이언 톤
            pos.contains("전치사") -> Pair(Color(0xFFFBE9E7), Color(0xFFD84315)) // 딥 오렌지
            pos.contains("접속사") -> Pair(Color(0xFFEDE7F6), Color(0xFF512DA8)) // 인디고
            pos.contains("감탄사") -> Pair(Color(0xFFFCE4EC), Color(0xFFC2185B)) // 핑크
            else -> Pair(Color(0xFFECEFF1), Color(0xFF455A64)) // 슬레이트
        }
    }

    // 일상 회화 및 영화/미드/자막 필수 200여 단어 대표 예문 DB
    private val richExamples: Map<String, Pair<String, String>> = mapOf(
        "hello" to Pair("Hello! It's so great to see you again.", "안녕하세요! 다시 뵙게 되어 정말 반갑습니다."),
        "welcome" to Pair("Welcome to our daily English learning session!", "매일 영어 학습 시간에 오신 것을 환영합니다!"),
        "daily" to Pair("Daily practice will take your fluency to the next level.", "매일의 꾸준한 연습이 유창성을 한 단계 끌어올립니다."),
        "practice" to Pair("Practice makes perfect, so keep speaking out loud.", "연습이 완벽을 만드니 소리 내어 계속 말해보세요."),
        "english" to Pair("Learning English opens up countless opportunities.", "영어를 배우면 수많은 새로운 기회가 열립니다."),
        "listen" to Pair("Listen carefully to the native speaker's intonation.", "원어민의 억양을 주의 깊게 들어보세요."),
        "speak" to Pair("Don't be afraid to speak and make mistakes.", "실수하는 것을 두려워하지 말고 말해보세요."),
        "understand" to Pair("Do you understand what the character is feeling?", "등장인물이 어떤 감정을 느끼는지 이해가 되시나요?"),
        "learn" to Pair("We learn best when we enjoy the process.", "학습 과정을 즐길 때 가장 효과적으로 배울 수 있습니다."),
        "remember" to Pair("Remember to review the saved words before going to bed.", "잠들기 전에 저장한 단어들을 복습하는 것을 잊지 마세요."),
        "think" to Pair("What do you think about this conversation?", "이 대화에 대해 어떻게 생각하시나요?"),
        "know" to Pair("I didn't know you could speak English so naturally!", "영어를 그렇게 자연스럽게 하실 줄 몰랐어요!"),
        "mean" to Pair("What does this phrase mean in this specific context?", "이 문맥에서 이 표현은 구체적으로 무슨 뜻인가요?"),
        "make" to Pair("Mistakes make us grow faster in language learning.", "실수는 언어 학습에서 우리를 더 빠르게 성장시켜 줍니다."),
        "take" to Pair("Take your time and listen to the sentence one more time.", "조급해하지 말고 문장을 한 번 더 들어보세요."),
        "get" to Pair("Can you get me a cup of warm coffee, please?", "따뜻한 커피 한 잔만 가져다주시겠어요?"),
        "give" to Pair("Give it a try; you have nothing to lose.", "한번 시도해 보세요; 손해 볼 건 전혀 없으니까요."),
        "look" to Pair("Look at how the actor stresses the key words.", "배우가 핵심 단어를 어떻게 강조하는지 살펴보세요."),
        "find" to Pair("You will find many useful idioms in this movie.", "이 영화에서 유용한 관용구를 많이 찾으실 수 있을 거예요."),
        "feel" to Pair("I feel much more confident speaking English today.", "오늘따라 영어로 말하는 데 훨씬 자신감이 생기네요."),
        "try" to Pair("Try repeating each subtitle sentence right after the speaker.", "화자가 말한 직후에 각 자막 문장을 따라 말해 보세요."),
        "help" to Pair("Could you help me pronounce this tricky word?", "발음하기 까다로운 이 단어 발음 좀 도와주시겠어요?"),
        "start" to Pair("It is never too late to start learning something new.", "새로운 것을 배우기 시작하는 데 너무 늦은 때란 없습니다."),
        "keep" to Pair("Keep up the good work; you are doing amazingly well.", "지금처럼 꾸준히 잘 해보세요; 정말 훌륭하게 하고 계십니다."),
        "call" to Pair("Feel free to call me if you have any questions.", "궁금한 점이 있으시면 언제든지 편하게 연락주세요."),
        "tell" to Pair("Can you tell me more about your experience?", "당신의 경험에 대해 조금 더 말씀해 주시겠어요?"),
        "ask" to Pair("Never hesitate to ask when you don't understand.", "이해가 되지 않을 때는 주저하지 말고 질문하세요."),
        "need" to Pair("You don't need to memorize every single grammar rule.", "모든 문법 규칙을 일일이 다 외울 필요는 없습니다."),
        "want" to Pair("I really want to improve my listening comprehension.", "영어 듣기 이해력을 꼭 향상시키고 싶어요."),
        "change" to Pair("A small daily habit can change your entire life.", "매일의 작은 습관 하나가 당신의 인생 전체를 바꿀 수 있습니다."),
        "time" to Pair("Time flies when you are immersed in a great movie.", "좋은 영화에 푹 빠져있으면 시간이 순식간에 지나갑니다."),
        "way" to Pair("This is the best way to master conversational phrases.", "이것이 실전 회화 표현을 마스터하는 가장 좋은 방법입니다."),
        "day" to Pair("Have a wonderful day and enjoy your study!", "오늘 하루도 멋진 하루 보내시고 즐겁게 공부하세요!"),
        "world" to Pair("English connects you with people all around the world.", "영어는 당신을 전 세계 사람들과 연결해 줍니다."),
        "life" to Pair("Language is not just words; it's a way of life.", "언어는 단순한 단어가 아니라 삶의 방식입니다."),
        "people" to Pair("Meeting new people is one of the joys of travel.", "새로운 사람들을 만나는 것은 여행의 큰 기쁨 중 하나입니다."),
        "friend" to Pair("A true friend is someone who supports your growth.", "진정한 친구는 당신의 성장을 곁에서 응원해 주는 사람입니다."),
        "heart" to Pair("Speak from the heart, and people will understand you.", "마음에서 우러나온 말을 하면 사람들은 진심을 알아챕니다."),
        "mind" to Pair("Keep an open mind and embrace new cultures.", "열린 마음을 갖고 새로운 문화를 받아들여 보세요."),
        "good" to Pair("Good job! You pronounced that phrase perfectly.", "잘하셨어요! 그 문장 발음이 아주 완벽했습니다."),
        "great" to Pair("That is a great idea; let's put it into practice.", "참 좋은 생각이네요; 바로 실천에 옮겨봅시다."),
        "important" to Pair("Consistency is far more important than speed.", "속도보다 훨씬 더 중요한 것은 꾸준함입니다."),
        "easy" to Pair("It gets easier and easier the more you practice.", "연습을 거듭할수록 점점 더 쉬워질 것입니다."),
        "difficult" to Pair("Nothing is too difficult when broken into small steps.", "작은 단계로 쪼개어 접근하면 어떤 것도 너무 어렵지 않습니다."),
        "beautiful" to Pair("The cinematography in this scene is truly beautiful.", "이 장면의 영상미는 정말이지 아름답습니다."),
        "clear" to Pair("The actor's pronunciation is very clear and crisp.", "배우의 발음이 아주 또렷하고 명확합니다."),
        "natural" to Pair("Try to sound as natural as possible when you speak.", "말할 때 가능한 한 자연스럽게 들리도록 연습해 보세요."),
        "fluent" to Pair("Her dream is to become completely fluent in English.", "그녀의 꿈은 영어를 완벽하게 유창하게 구사하는 것입니다."),
        "confident" to Pair("Stand tall and be confident in your speaking abilities.", "당당하게 서서 당신의 말하기 능력에 자신감을 가지세요."),
        "happy" to Pair("I am so happy to see your English skills improving.", "영어 실력이 향상되는 모습을 보니 정말 기쁩니다."),
        "ready" to Pair("Are you ready for the next listening challenge?", "다음 듣기 챌린지에 도전할 준비가 되셨나요?"),
        "perfect" to Pair("Your pronunciation of this sentence is almost perfect!", "이 문장에 대한 발음이 거의 완벽에 가깝네요!"),
        "favorite" to Pair("What is your favorite quote from this video?", "이 영상에서 가장 마음에 드는 대사는 무엇인가요?"),
        "wonder" to Pair("I wonder what will happen in the next scene.", "다음 장면에서 무슨 일이 일어날지 궁금하네요."),
        "realize" to Pair("I didn't realize how fast native speakers talk.", "원어민들이 이렇게 빠르게 말하는 줄 미처 몰랐습니다."),
        "expect" to Pair("Don't expect overnight results; focus on progress.", "하룻밤 사이의 결과를 기대하지 말고 과정에 집중하세요."),
        "actually" to Pair("Actually, that's one of the most common idioms.", "사실, 그건 가장 흔하게 쓰이는 관용 표현 중 하나예요."),
        "personally" to Pair("Personally, I find learning through videos most engaging.", "개인적으로 영상을 통해 배우는 것이 가장 흥미롭다고 생각합니다."),
        "completely" to Pair("I completely agree with the moral of this story.", "이 이야기의 교훈에 전적으로 동의합니다."),
        "together" to Pair("Let's study English together and achieve our goals!", "함께 영어를 공부하며 우리의 목표를 이뤄봅시다!"),
        "always" to Pair("Always remember why you started this journey.", "이 배움의 여정을 왜 시작했는지 늘 기억하세요."),
        "never" to Pair("Never give up, even when it feels challenging.", "어렵고 힘들게 느껴지더라도 절대 포기하지 마세요.")
    )

    data class PosColorTheme(val bg: Color, val text: Color, val border: Color)

    fun getPartOfSpeechTheme(pos: String): PosColorTheme {
        val (bg, text) = getPartOfSpeechColors(pos)
        return PosColorTheme(bg = bg, text = text, border = text.copy(alpha = 0.35f))
    }

    /**
     * 기본 WordDetail 객체를 전자사전 수준으로 풍부하게 보강합니다.
     */
    fun enrichWordDetail(
        base: WordDetail,
        contextSentence: String? = null,
        contextTranslation: String? = null
    ): WordDetail {
        val clean = base.word.lowercase().replace(Regex("[^a-zA-Z]"), "").trim()

        // 1. 다중 의미 목록 보강
        val meanings = if (base.meaningsList.isNotEmpty()) {
            base.meaningsList
        } else {
            splitMeanings(base.meaning).ifEmpty { listOf(base.meaning) }
        }

        // 2. 예문 목록 보강 (사전 대표 예문 + 영상 문맥 예문)
        val examples = base.examplesList.toMutableList()
        if (examples.isEmpty()) {
            val rich = getRichExample(clean, base.partOfSpeech, base.meaning, contextSentence ?: "")
            examples.add(rich)
            if (base.example.isNotBlank() && !base.example.equals(rich.first, ignoreCase = true)) {
                examples.add(Pair(base.example, "문맥 예문"))
            }
        }

        // 3. 영영 정의 목록 보강
        val definitions = if (base.definitionsList.isNotEmpty()) {
            base.definitionsList
        } else if (base.definition.isNotBlank()) {
            listOf(base.definition)
        } else {
            emptyList()
        }

        // 4. 유의어 / 반의어 보강
        val syn = if (base.synonyms.isNotEmpty()) base.synonyms else commonSynonyms[clean] ?: emptyList()
        val ant = if (base.antonyms.isNotEmpty()) base.antonyms else commonAntonyms[clean] ?: emptyList()

        return base.copy(
            meaningsList = meanings,
            definitionsList = definitions,
            examplesList = examples,
            synonyms = syn,
            antonyms = ant
        )
    }

    private val commonSynonyms: Map<String, List<String>> = mapOf(
        "happy" to listOf("joyful", "cheerful", "glad", "delighted"),
        "sad" to listOf("unhappy", "sorrowful", "depressed", "gloomy"),
        "big" to listOf("large", "huge", "enormous", "gigantic"),
        "small" to listOf("tiny", "little", "miniature", "compact"),
        "fast" to listOf("quick", "rapid", "swift", "speedy"),
        "slow" to listOf("unhurried", "leisurely", "gradual"),
        "good" to listOf("fine", "excellent", "great", "wonderful"),
        "bad" to listOf("poor", "terrible", "awful", "dreadful"),
        "smart" to listOf("clever", "intelligent", "bright", "wise"),
        "start" to listOf("begin", "commence", "initiate", "launch"),
        "stop" to listOf("halt", "cease", "pause", "terminate"),
        "help" to listOf("assist", "aid", "support", "serve"),
        "important" to listOf("crucial", "essential", "vital", "significant"),
        "difficult" to listOf("hard", "challenging", "tough", "demanding"),
        "easy" to listOf("simple", "effortless", "straightforward"),
        "love" to listOf("adore", "cherish", "treasure"),
        "hate" to listOf("detest", "loathe", "despise"),
        "beautiful" to listOf("pretty", "gorgeous", "lovely", "attractive"),
        "think" to listOf("consider", "believe", "ponder", "reflect"),
        "talk" to listOf("speak", "chat", "converse", "communicate")
    )

    private val commonAntonyms: Map<String, List<String>> = mapOf(
        "happy" to listOf("sad", "unhappy", "depressed"),
        "big" to listOf("small", "tiny", "little"),
        "fast" to listOf("slow", "sluggish"),
        "good" to listOf("bad", "poor"),
        "smart" to listOf("foolish", "stupid"),
        "start" to listOf("stop", "finish", "end"),
        "difficult" to listOf("easy", "simple"),
        "love" to listOf("hate", "loathe"),
        "beautiful" to listOf("ugly"),
        "always" to listOf("never"),
        "early" to listOf("late")
    )
}

