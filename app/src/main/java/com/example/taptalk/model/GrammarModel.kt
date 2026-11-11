package com.example.taptalk.model

/**
 * 청크 내 핵심 단어에 대한 왕초보용 연상 꿀팁
 */
data class WordTip(
    val word: String,
    val meaning: String,
    val pos: String = "",       // 품사 (명사, 동사, 형용사, 부사 등)
    val hint: String = ""       // 1초 연상 팁 / 뉘앙스
)

/**
 * 왕초보를 위한 단어 갈아끼우기 패턴 연습 예시
 */
data class PatternVariation(
    val english: String,
    val korean: String,
    val highlightWord: String = ""
)

/**
 * 왕초보 패턴 연습 템플릿 ("이 틀에 단어만 갈아끼우면 내 문장이 돼요!")
 */
data class PatternPractice(
    val template: String,
    val patternMeaning: String,
    val variations: List<PatternVariation> = emptyList()
)

/**
 * 왕초보가 가장 궁금해하는 1분 족집게 Q&A
 */
data class BeginnerFaq(
    val question: String,
    val answer: String,
    val iconEmoji: String = "💡"
)

/**
 * 왕초보 눈높이 비주얼 레고 블록 조립 모델
 */
data class LegoBlock(
    val roleLabel: String,   // 예: "주인공", "행동", "대상", "장소", "이유"
    val emoji: String,       // 예: "👤", "⚡", "🎯", "📍", "❓"
    val english: String,     // 예: "I", "bought", "a coffee", "at the cafe"
    val korean: String,      // 예: "내가", "샀어", "커피를", "카페에서"
    val colorType: String = "blue" // "blue", "red", "green", "purple", "yellow", "cyan"
)

/**
 * 직독직해 및 문장 성분 분해 조각 (청크)
 * @param chunk 영어 어구/구문
 * @param role 문장 성분 (예: "주어 (S)", "동사 (V)", "목적어 (O)", "보어 (C)", "수식어 (M)")
 * @param easyRole 초보자도 바로 이해하는 역할 질문 (예: "👤 누가?", "⚡ 한다/상태", "🎯 무엇을?", "💡 어떤 상태?", "🎈 어디로/어떻게?")
 * @param meaning 직독직해 한국어 의미
 * @param explanation 성분에 대한 추가 설명
 * @param wordTips 조각 내 주요 단어들에 대한 왕초보 꿀팁 목록
 */
data class SentenceChunk(
    val chunk: String,
    val role: String,
    val meaning: String,
    val explanation: String = "",
    val easyRole: String = "",
    val wordTips: List<WordTip> = emptyList()
)

/**
 * 개별 핵심 영문법 포인트 해설
 * @param title 문법 항목 제목 (예: "동명사 주어", "5형식 문장구조", "관계대명사의 생략")
 * @param explanation 친절하고 알기 쉬운 한국어 문법 설명
 * @param easyExplanation 초보자도 1초 만에 이해되는 친근한 쉬운 우리말 설명 (비유, 쉬운 예시)
 * @param whyUsed "왜 이 문법을 썼을까? (원어민의 속마음)"
 * @param targetPhrase 문장에서 해당 문법이 적용된 어구
 * @param category 문법 분류 태그 (예: "문장구조", "동사/시제", "준동사", "조동사", "품사")
 */
data class GrammarPoint(
    val title: String,
    val explanation: String,
    val targetPhrase: String = "",
    val category: String = "핵심문법",
    val easyExplanation: String = "",
    val whyUsed: String = ""
)

/**
 * 문장 전체에 대한 종합 한국식 영문법 분석 모델
 * @param sentenceType 문장 유형 (평서문, 의문문, 명령문, 감탄문 등)
 * @param sentencePattern 문장 5형식 및 구조 (예: "3형식 (S + V + O)", "명령문 (V + M)")
 * @param patternSummary 형식에 대한 이해하기 쉬운 요약
 * @param easySummary 3초 만에 꿰뚫는 한 줄 초간단 핵심 요약
 * @param easyFormula 초보자를 위한 쉬운 우리말 조립 공식 (예: "『누가』 + 『이다』 + 『무엇』 (A = B 공식)")
 * @param coreSkeleton 문장의 진짜 알맹이 뼈대 (예: "I (나) + bought (샀다)")
 * @param skeletonExplanation 뼈대에 대한 왕초보 1초 설명
 * @param nativeMindset 원어민의 뇌구조 / 속마음 설명
 * @param speakingCheatKey 오늘 바로 입에 붙이는 1초 스피킹 치트키
 * @param legoBlocks 왕초보 시각적 레고 블록 조립 목록
 * @param chunks 문장 끊어 읽기(직독직해) 및 성분 분해 목록
 * @param points 핵심 문법 포인트 목록
 * @param patternPractices 왕초보 단어 갈아끼우기 패턴 연습 목록
 * @param beginnerFaqs 왕초보 족집게 Q&A 목록
 * @param koreanContrastTip 한국어 어순과의 비교 및 직독직해 꿀팁
 * @param englishOrderFlow 영어 말하기 어순 순서 흐름 (예: "누가 → 한다 → 무엇을")
 * @param koreanOrderFlow 한국어 말하기 어순 순서 흐름 (예: "누가 → 무엇을 → 한다")
 */
data class SentenceGrammar(
    val sentenceType: String = "평서문",
    val sentencePattern: String = "3형식 (S + V + O)",
    val patternSummary: String = "주어가 목적어를 대상으로 행동하는 구조입니다.",
    val easySummary: String = "",
    val easyFormula: String = "",
    val coreSkeleton: String = "",
    val skeletonExplanation: String = "",
    val nativeMindset: String = "",
    val speakingCheatKey: String = "",
    val legoBlocks: List<LegoBlock> = emptyList(),
    val chunks: List<SentenceChunk> = emptyList(),
    val points: List<GrammarPoint> = emptyList(),
    val patternPractices: List<PatternPractice> = emptyList(),
    val beginnerFaqs: List<BeginnerFaq> = emptyList(),
    val koreanContrastTip: String = "",
    val englishOrderFlow: String = "",
    val koreanOrderFlow: String = ""
)

