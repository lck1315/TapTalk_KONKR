package com.example.taptalk.data

import com.example.taptalk.model.BeginnerFaq
import com.example.taptalk.model.GrammarPoint
import com.example.taptalk.model.LegoBlock
import com.example.taptalk.model.PatternPractice
import com.example.taptalk.model.PatternVariation
import com.example.taptalk.model.SentenceChunk
import com.example.taptalk.model.SentenceGrammar
import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordTip

/**
 * 영어 왕초보를 위한 눈높이 맞춤형 실전 영문법 분석 및 해설 헬퍼
 * - 3초 핵심 요약 & 비주얼 레고 블록 조립 공식
 * - 1초 직독직해 말풍선 & 원어민 발음 지원
 * - 원어민의 진짜 뇌구조 / 속마음 해설
 * - 1분 족집게 과외 Q&A & 단어 갈아끼우기 스피킹 패턴
 */
object GrammarHelper {

    /**
     * 특정 자막 문장에 대한 문법 분석 데이터 가져오기
     */
    fun getGrammarExplanation(subtitle: SubtitleItem): SentenceGrammar {
        subtitle.grammar?.let { return it }

        val normalized = subtitle.text.trim().lowercase()
        curatedGrammarMap.entries.firstOrNull {
            normalized.contains(it.key.lowercase()) || it.key.lowercase().contains(normalized)
        }?.value?.let {
            return it
        }

        return analyzeSentence(subtitle.text, subtitle.translation)
    }

    /**
     * 문장 자동 분석 엔진 (실제 구문 성분 분석 + 문맥 맞춤형 해설)
     */
    fun analyzeSentence(text: String, translation: String): SentenceGrammar {
        val trimmed = text.trim()
        val lower = trimmed.lowercase()

        val isQuestion = trimmed.endsWith("?")
        val isExclamation = trimmed.endsWith("!")
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }

        // 1. 문장 유형 정확 판별
        val sentenceType = when {
            isQuestion -> "궁금한 걸 묻는 질문문 (의문문)"
            isExclamation -> "감정이 터져 나오는 감탄문"
            startsWithImperative(trimmed) -> "행동을 이끄는 명령/권유문"
            else -> "사실을 전달하는 설명문 (평서문)"
        }

        // 2. 정밀 구문 파서 (문장 성분 S, V, O, C, M 및 절 정밀 분해)
        val parsedStructure = parseSentenceSyntacticStructure(trimmed, translation)
        val chunks = parsedStructure.chunks

        // 3. 실제 구조에 기반한 1~5형식 및 패턴 판별
        val (sentencePattern, patternSummary, easyFormula, easySummary) = determinePatternFromStructure(
            trimmed,
            sentenceType,
            parsedStructure
        )

        // 4. 레고 블록 생성
        val legoBlocks = generateLegoBlocksFromChunks(chunks)

        // 5. 핵심 알맹이 뼈대 (주인공 + 핵심 행동 + 대상/보어) 정밀 추출
        val (coreSkeleton, skeletonExplanation) = extractPreciseCoreSkeleton(parsedStructure, sentenceType)

        // 6. 원어민 생각 순서 및 뇌구조 해설
        val nativeMindset = generatePreciseNativeMindset(parsedStructure, sentenceType)

        // 7. 오늘 바로 써먹는 1초 스피킹 치트키
        val speakingCheatKey = generatePreciseSpeakingCheatKey(parsedStructure, trimmed)

        // 8. 단어 갈아끼우기 실전 패턴
        val patternPractices = generatePrecisePatternPractices(parsedStructure, trimmed)

        // 9. 왕초보 1분 족집게 Q&A
        val beginnerFaqs = generatePreciseBeginnerFaqs(parsedStructure, trimmed)

        // 10. 핵심 문법 포인트
        val points = generatePreciseGrammarPoints(parsedStructure, trimmed, sentenceType)

        // 11. 한국어 vs 영어 어순 비교
        val koreanContrastTip = generatePreciseKoreanContrastTip(parsedStructure, sentenceType)

        val finalEasySummary = easySummary.ifBlank {
            generateAutoEasySummary(trimmed, translation, sentenceType)
        }

        val (engOrder, korOrder) = generateOrderFlows(sentenceType, chunks)

        return SentenceGrammar(
            sentenceType = sentenceType,
            sentencePattern = sentencePattern,
            patternSummary = patternSummary,
            easySummary = finalEasySummary,
            easyFormula = easyFormula,
            coreSkeleton = coreSkeleton,
            skeletonExplanation = skeletonExplanation,
            nativeMindset = nativeMindset,
            speakingCheatKey = speakingCheatKey,
            legoBlocks = legoBlocks,
            chunks = chunks,
            points = points,
            patternPractices = patternPractices,
            beginnerFaqs = beginnerFaqs,
            koreanContrastTip = koreanContrastTip,
            englishOrderFlow = engOrder,
            koreanOrderFlow = korOrder
        )
    }

    /**
     * 문장 구조 분석 결과 데이터 클래스
     */
    private data class ParsedSentenceStructure(
        val interjection: String?,
        val subject: String?,
        val verbPhrase: String?,
        val mainVerb: String?,
        val auxiliaryVerb: String?,
        val directObject: String?,
        val indirectObject: String?,
        val complement: String?,
        val objectComplement: String?,
        val modifiers: List<String>,
        val subordinateClause: String?,
        val isPassive: Boolean,
        val isThereBe: Boolean,
        val isItTo: Boolean,
        val detectedPattern: Int, // 1 to 5
        val chunks: List<SentenceChunk>
    )

    private val INTERJECTIONS = setOf(
        "oh", "ah", "wow", "oops", "ouch", "gosh", "hey", "hi", "hello",
        "yeah", "yes", "no", "nope", "yup", "well", "um", "uh", "hmm", "huh",
        "right", "alright", "okay", "ok", "sure", "look", "listen", "please",
        "thanks", "thank you", "by the way", "actually", "honestly", "in fact", "you know", "i mean"
    )

    private fun isInterjection(word: String): Boolean {
        val clean = word.lowercase().replace(Regex("[^a-z]"), "")
        return INTERJECTIONS.contains(clean)
    }

    /**
     * 정밀 구문 파서 (POS Tagger & Syntactic Constituency Engine)
     */
    private fun parseSentenceSyntacticStructure(text: String, translation: String): ParsedSentenceStructure {
        val trimmed = text.trim()
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }

        var interjection: String? = null
        var startIndex = 0

        // 1. 문두 감탄사/추임새 분리
        val firstClean = words.firstOrNull()?.lowercase()?.replace(Regex("[^a-z]"), "") ?: ""
        if (isInterjection(firstClean) && words.isNotEmpty()) {
            interjection = words[0]
            startIndex = 1
        }

        val restWords = words.drop(startIndex)
        val restText = restWords.joinToString(" ")
        val lowerRest = restText.lowercase()

        // 2. 특수 구문 판별
        val isPassive = Regex("\\b(am|is|are|was|were|been|being)\\s+([a-z]+ed|written|made|done|seen|taken|given|told|built|discovered|kept|broken)\\b", RegexOption.IGNORE_CASE).containsMatchIn(restText)
        val isThereBe = Regex("^there\\s+(is|are|was|were|will be|has been|have been)\\b", RegexOption.IGNORE_CASE).containsMatchIn(restText)
        val isItTo = Regex("^it\\s+(is|was|'s)\\s+[a-z]+\\s+to\\s+[a-z]+", RegexOption.IGNORE_CASE).containsMatchIn(restText)

        // 3. 부사절/접속사 분리 (because, although, if, when, while, since 등)
        var mainClauseText = restText
        var subClauseText: String? = null

        val subConjRegex = Regex("\\b(because of|because|although|even though|since|as soon as|when|while|if|unless|so that)\\b", RegexOption.IGNORE_CASE)
        val subMatch = subConjRegex.find(restText)
        if (subMatch != null && subMatch.range.first > 0) {
            mainClauseText = restText.substring(0, subMatch.range.first).trim().trimEnd(',', ';')
            subClauseText = restText.substring(subMatch.range.first).trim()
        }

        // 4. 주절의 성분(주어, 동사구, 목적어, 보어, 수식어) 추출
        val mainWords = mainClauseText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val isImperative = startsWithImperative(mainClauseText)

        var extractedSubject: String? = null
        var extractedVerbPhrase: String? = null
        var extractedMainVerb: String? = null
        var extractedAux: String? = null
        var extractedDirectObject: String? = null
        var extractedIndirectObject: String? = null
        var extractedComplement: String? = null
        var extractedObjectComplement: String? = null
        val extractedModifiers = mutableListOf<String>()

        var patternNumber = 3

        if (isImperative) {
            extractedSubject = "(You) 당신"
            val verbEndIdx = findVerbPhraseEnd(mainWords, 0)
            extractedVerbPhrase = mainWords.take(verbEndIdx).joinToString(" ")
            extractedMainVerb = extractedVerbPhrase
            val afterVerbWords = mainWords.drop(verbEndIdx)
            if (afterVerbWords.isNotEmpty()) {
                val afterText = afterVerbWords.joinToString(" ")
                extractedDirectObject = afterText
            }
            patternNumber = 3
        } else if (isThereBe) {
            extractedSubject = "There (거기)"
            extractedVerbPhrase = mainWords.take(2).joinToString(" ")
            extractedMainVerb = mainWords.getOrNull(1) ?: "be"
            val after = mainWords.drop(2).joinToString(" ")
            extractedComplement = after
            patternNumber = 1
        } else {
            // 평서문 / 의문문 주어 & 동사구 분리
            val verbStartIdx = findMainVerbStartIndex(mainWords)
            if (verbStartIdx > 0 && verbStartIdx < mainWords.size) {
                extractedSubject = mainWords.take(verbStartIdx).joinToString(" ")
                val verbEndIdx = findVerbPhraseEnd(mainWords, verbStartIdx)
                val verbWords = mainWords.subList(verbStartIdx, verbEndIdx)
                extractedVerbPhrase = verbWords.joinToString(" ")
                extractedMainVerb = verbWords.lastOrNull()

                if (verbWords.size > 1 && isAuxiliary(verbWords.first())) {
                    extractedAux = verbWords.first()
                }

                // 동사 뒤 성분 (목적어, 보어, 전치사구 수식어) 분석
                val remainAfterVerb = mainWords.drop(verbEndIdx)
                if (remainAfterVerb.isNotEmpty()) {
                    val (obj, comp, mods, pat) = analyzePostVerbElements(extractedMainVerb ?: "", remainAfterVerb)
                    extractedDirectObject = obj
                    extractedComplement = comp
                    extractedModifiers.addAll(mods)
                    patternNumber = pat
                } else {
                    patternNumber = 1
                }
            } else {
                // 단일 절 또는 짧은 문장
                extractedSubject = mainWords.firstOrNull() ?: "주어"
                extractedVerbPhrase = mainWords.drop(1).joinToString(" ").ifBlank { "동사" }
                extractedMainVerb = extractedVerbPhrase
                patternNumber = 1
            }
        }

        // 5. 청크 리스트 조합
        val finalChunks = mutableListOf<SentenceChunk>()

        // (1) 감탄사 청크
        if (interjection != null) {
            val trans = translateChunkToKorean(interjection, "", 0, 1)
            finalChunks.add(
                SentenceChunk(
                    chunk = interjection,
                    role = "감탄사/추임새",
                    meaning = trans,
                    explanation = "기분이나 감정을 자연스럽게 여는 추임새예요.",
                    easyRole = "👋 감탄/추임새",
                    wordTips = extractWordTipsForChunk(interjection)
                )
            )
        }

        // (2) 주어 청크
        if (!extractedSubject.isNullOrBlank() && extractedSubject != "(You) 당신") {
            val trans = translateSubjectToKorean(extractedSubject)
            finalChunks.add(
                SentenceChunk(
                    chunk = extractedSubject,
                    role = "주어 (누가)",
                    meaning = trans,
                    explanation = "이 문장의 주인공이에요.",
                    easyRole = "👤 1단계: 누가?",
                    wordTips = extractWordTipsForChunk(extractedSubject)
                )
            )
        }

        // (3) 동사구 청크
        if (!extractedVerbPhrase.isNullOrBlank()) {
            val trans = translateChunkToKorean(extractedVerbPhrase, "", 2, 3)
            finalChunks.add(
                SentenceChunk(
                    chunk = extractedVerbPhrase,
                    role = "동사 (뭐했어?)",
                    meaning = trans,
                    explanation = "주인공이 한 행동이나 상태를 말해요.",
                    easyRole = "⚡ 2단계: 뭐했어?",
                    wordTips = extractWordTipsForChunk(extractedVerbPhrase)
                )
            )
        }

        // (4) 목적어 / 보어 청크
        if (!extractedDirectObject.isNullOrBlank()) {
            val trans = translateChunkToKorean(extractedDirectObject, "", 3, 4)
            finalChunks.add(
                SentenceChunk(
                    chunk = extractedDirectObject,
                    role = "대상 (무엇을)",
                    meaning = trans,
                    explanation = "행동의 대상이 되는 내용이에요.",
                    easyRole = "🎯 3단계: 무엇을?",
                    wordTips = extractWordTipsForChunk(extractedDirectObject)
                )
            )
        } else if (!extractedComplement.isNullOrBlank()) {
            val trans = translateChunkToKorean(extractedComplement, "", 3, 4)
            finalChunks.add(
                SentenceChunk(
                    chunk = extractedComplement,
                    role = "상태 설명 (보어)",
                    meaning = trans,
                    explanation = "주인공이 어떤 상태인지 설명해요.",
                    easyRole = "💡 3단계: 어떤 상태?",
                    wordTips = extractWordTipsForChunk(extractedComplement)
                )
            )
        }

        // (5) 수식어구 (전치사구 등)
        extractedModifiers.forEach { mod ->
            val trans = translateChunkToKorean(mod, "", 4, 5)
            val easyRole = when {
                mod.lowercase().startsWith("in ") || mod.lowercase().startsWith("at ") || mod.lowercase().startsWith("on ") -> "📍 어디서?"
                mod.lowercase().startsWith("with ") || mod.lowercase().startsWith("without ") -> "🤝 어떻게/누구와?"
                mod.lowercase().startsWith("to ") -> "🎯 어디로/무엇을 향해?"
                mod.lowercase().startsWith("for ") -> "🎁 무엇을 위해?"
                else -> "💡 덧붙임 (수식)"
            }
            finalChunks.add(
                SentenceChunk(
                    chunk = mod,
                    role = "수식어구 (M)",
                    meaning = trans,
                    explanation = "문장을 더 풍성하고 구체적으로 묘사해요.",
                    easyRole = easyRole,
                    wordTips = extractWordTipsForChunk(mod)
                )
            )
        }

        // (6) 부사절 / 이유 / 조건절
        if (subClauseText != null) {
            val trans = translateChunkToKorean(subClauseText, "", 5, 5)
            val easyRole = when {
                subClauseText.lowercase().startsWith("because") -> "❓ 왜냐하면?"
                subClauseText.lowercase().startsWith("if") -> "🔮 만약에?"
                subClauseText.lowercase().startsWith("when") || subClauseText.lowercase().startsWith("while") -> "⏰ 언제?"
                else -> "➕ 추가 설명"
            }
            finalChunks.add(
                SentenceChunk(
                    chunk = subClauseText,
                    role = "부사절 / 종속절 (Clause)",
                    meaning = trans,
                    explanation = "이유, 조건, 시간 등 문맥을 완성해주는 연결 절이에요.",
                    easyRole = easyRole,
                    wordTips = extractWordTipsForChunk(subClauseText)
                )
            )
        }

        // 최소 1개 보장
        val chunksToUse = if (finalChunks.isEmpty()) {
            listOf(
                SentenceChunk(
                    chunk = trimmed,
                    role = "문장 전체",
                    meaning = translation.ifBlank { trimmed },
                    explanation = "핵심 문장",
                    easyRole = "💬 문장",
                    wordTips = extractWordTipsForChunk(trimmed)
                )
            )
        } else finalChunks

        return ParsedSentenceStructure(
            interjection = interjection,
            subject = extractedSubject,
            verbPhrase = extractedVerbPhrase,
            mainVerb = extractedMainVerb,
            auxiliaryVerb = extractedAux,
            directObject = extractedDirectObject,
            indirectObject = extractedIndirectObject,
            complement = extractedComplement,
            objectComplement = extractedObjectComplement,
            modifiers = extractedModifiers,
            subordinateClause = subClauseText,
            isPassive = isPassive,
            isThereBe = isThereBe,
            isItTo = isItTo,
            detectedPattern = patternNumber,
            chunks = chunksToUse
        )
    }

    private fun isAuxiliary(word: String): Boolean {
        val clean = word.lowercase().replace(Regex("[^a-z]"), "")
        return setOf(
            "can", "could", "will", "would", "shall", "should", "may", "might", "must",
            "do", "does", "did", "have", "has", "had", "am", "is", "are", "was", "were", "be"
        ).contains(clean)
    }

    private fun findMainVerbStartIndex(words: List<String>): Int {
        val knownPronouns = setOf(
            "i", "you", "he", "she", "it", "we", "they", "this", "that", "these", "those",
            "everyone", "someone", "nobody", "nothing", "everything",
            "i'm", "you're", "we're", "they're", "he's", "she's", "it's", "that's", "i've", "i'll", "you'll"
        )
        val determiners = setOf("the", "a", "an", "my", "your", "his", "her", "our", "their", "every", "all", "some", "any", "no")
        val preVerbAdverbs = setOf("finally", "really", "always", "never", "completely", "already", "just", "also", "still", "even", "actually", "first")

        // 대명사로 시작하면 대명사 바로 뒤(또는 축약형 내부)부터 동사구(부사 포함)로 처리
        if (words.isNotEmpty() && knownPronouns.contains(words[0].lowercase().replace(Regex("[,?!.]"), ""))) {
            return 1
        }

        val knownVerbs = setOf(
            "is", "am", "are", "was", "were", "be", "been", "being",
            "can", "could", "will", "would", "shall", "should", "may", "might", "must",
            "do", "does", "did", "have", "has", "had",
            "make", "makes", "made", "take", "takes", "took", "give", "gives", "gave",
            "keep", "keeps", "kept", "bring", "brings", "brought", "feel", "feels", "felt",
            "see", "sees", "saw", "know", "knows", "knew", "think", "thinks", "thought",
            "go", "goes", "went", "come", "comes", "came", "want", "wants", "wanted",
            "need", "needs", "needed", "like", "likes", "liked", "help", "helps", "helped",
            "say", "says", "said", "tell", "tells", "told", "ask", "asks", "asked",
            "practice", "practices", "practiced", "learn", "learns", "learned", "study", "studies", "studied",
            "listen", "listens", "listened", "speak", "speaks", "spoke", "spoken", "look", "looks", "looked",
            "work", "works", "worked", "play", "plays", "played", "live", "lives", "lived",
            "figured", "figure", "turned", "turn", "solve", "agree", "review", "optimize", "wrap", "worry"
        )

        for (i in words.indices) {
            val w = words[i].lowercase().replace(Regex("[^a-z]"), "")
            if (i > 0 && preVerbAdverbs.contains(w)) {
                return i
            }
            if (knownVerbs.contains(w) || (i > 0 && (w.endsWith("ed") || (w.endsWith("s") && w.length > 3 && !determiners.contains(w))))) {
                return i
            }
        }

        return (words.size / 2).coerceAtLeast(1)
    }

    private fun findVerbPhraseEnd(words: List<String>, startIdx: Int): Int {
        val preVerbAdverbs = setOf("finally", "really", "always", "never", "completely", "already", "just", "also", "still", "even", "actually", "first")
        var endIdx = startIdx + 1
        while (endIdx < words.size) {
            val prev = words[endIdx - 1].lowercase().replace(Regex("[^a-z]"), "")
            val w = words[endIdx].lowercase().replace(Regex("[^a-z]"), "")
            // 부사 또는 조동사 뒤 본동사 (예: finally figured out, can do, is doing, keep practicing)
            if (isAuxiliary(words[endIdx - 1]) || preVerbAdverbs.contains(prev) || prev in setOf("keep", "welcome", "looking", "forward", "come", "up", "turned", "figured", "wrap")) {
                if (w in setOf("to", "on", "at", "up", "out", "for", "with", "be") || preVerbAdverbs.contains(prev) || isAuxiliary(words[endIdx - 1])) {
                    endIdx++
                } else {
                    break
                }
            } else if (setOf("to", "on", "at", "up", "out", "for", "with").contains(w) && endIdx - startIdx <= 2) {
                endIdx++
            } else {
                break
            }
        }
        return endIdx.coerceAtMost(words.size)
    }

    private data class PostVerbAnalysis(
        val directObject: String?,
        val complement: String?,
        val modifiers: List<String>,
        val pattern: Int
    )

    private fun analyzePostVerbElements(verb: String, words: List<String>): PostVerbAnalysis {
        val linkingVerbs = setOf("is", "am", "are", "was", "were", "be", "become", "look", "feel", "sound", "seem", "taste", "smell")
        val prepWords = setOf("in", "at", "on", "to", "for", "with", "without", "from", "by", "about", "into", "through")

        val cleanVerb = verb.lowercase().replace(Regex("[^a-z]"), "")
        val isLinking = linkingVerbs.contains(cleanVerb)

        val text = words.joinToString(" ")

        // 전치사구 분리
        val prepIndex = words.indexOfFirst { prepWords.contains(it.lowercase().replace(Regex("[^a-z]"), "")) }
        val coreWords = if (prepIndex >= 0) words.take(prepIndex) else words
        val modWords = if (prepIndex >= 0) words.drop(prepIndex) else emptyList()

        val coreText = coreWords.joinToString(" ").trim()
        val modText = modWords.joinToString(" ").trim()
        val modifiers = if (modText.isNotBlank()) listOf(modText) else emptyList()

        if (isLinking) {
            return PostVerbAnalysis(
                directObject = null,
                complement = coreText.ifBlank { null },
                modifiers = modifiers,
                pattern = 2
            )
        }

        if (coreText.isNotBlank()) {
            return PostVerbAnalysis(
                directObject = coreText,
                complement = null,
                modifiers = modifiers,
                pattern = 3
            )
        }

        return PostVerbAnalysis(
            directObject = null,
            complement = null,
            modifiers = modifiers,
            pattern = 1
        )
    }

    /**
     * 실제 구조에 기반한 1~5형식 및 패턴 정밀 매핑
     */
    private fun determinePatternFromStructure(
        text: String,
        sentenceType: String,
        structure: ParsedSentenceStructure
    ): Quadruple {
        if (structure.isPassive) {
            return Quadruple(
                "수동태 구문 (받는 입장 공식)",
                "주어가 직접 행동하는 것이 아니라 '행동을 받거나 당함'을 설명하는 구조예요.",
                "『주어(받는 대상) 👤』 ➔ 『~되어졌다(be + pp) ⚡』 ➔ 『수식어/이유 🎯』",
                "💡 '내가 한 게 아니라 ~에 의해 되었다!' 받는 입장을 주인공으로 세운 문장이에요."
            )
        }

        if (structure.isItTo) {
            return Quadruple(
                "가주어-진주어 구문 (느낌 결론 먼저)",
                "느낌과 결론부터 시원하게 뱉고, 진짜 내용(to + 행동)은 뒤에 붙이는 구조예요.",
                "『그거 참 ~해! 💡』 ➔ 『뭐 하는 게? (to + 행동) 🎯』",
                "💡 '그거 진짜 좋아/어려워!'라고 결론 느낌부터 1초 만에 먼저 던지는 공식이에요."
            )
        }

        if (structure.isThereBe) {
            return Quadruple(
                "There be 구문 (대상을 눈앞에 콕 소개)",
                "상대방 눈앞에 새로운 대상을 콕 짚어 소개하는 구조예요.",
                "『저기에 있어! 📍』 ➔ 『무엇이? (사물/사람) 🎁』 ➔ 『어디에? 🧭』",
                "💡 '~가 저기 있어!'라고 대상을 눈앞에 바로 꺼내 보여주는 소개 공식이에요."
            )
        }

        if (sentenceType.contains("질문")) {
            val isWh = Regex("^(what|why|how|when|where|who|which)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)
            return if (isWh) {
                Quadruple(
                    "의문사 질문문 (궁금한 핵심부터 콕!)",
                    "가장 궁금한 핵심(무엇/왜/어떻게 등)을 맨 처음에 쏘아 올리는 질문 구조예요.",
                    "『의문사(핵심 궁금증) ❓』 ➔ 『질문 신호(be/조동사) ⚡』 ➔ 『주어 👤』 ➔ 『행동 🏃』",
                    "💡 가장 궁금한 핵심 단어를 맨 처음에 1초 만에 먼저 던지는 공식이에요."
                )
            } else {
                Quadruple(
                    "일반 의문문 (Yes/No 질문 신호탄)",
                    "문장 맨 앞 단어 순서를 뒤집어 '나 지금 물어본다!' 신호를 먼저 쏘는 구조예요.",
                    "『질문 신호탄(Do/Can/Is) ❓』 ➔ 『누가 👤』 ➔ 『행동해? ⚡』 ➔ 『무엇을 🎯』",
                    "💡 앞 단어 2개만 봐도 질문인지 1초 만에 알 수 있는 확실한 신호 공식이에요."
                )
            }
        }

        if (sentenceType.contains("명령") || sentenceType.contains("권유")) {
            return Quadruple(
                "명령/권유문 (행동 직진 공식)",
                "주어(You)를 쏙 빼고, 지금 당장 해야 할 핵심 행동부터 바로 외치는 구조예요.",
                "『핵심 행동부터 외치기! ⚡』 ➔ 『대상/세부내용 🎯』",
                "💡 '너'라는 말은 생략하고, 행동부터 시원하게 직진하는 돌직구 문장이에요!"
            )
        }

        return when (structure.detectedPattern) {
            1 -> Quadruple(
                "1형식 (주어 + 스스로 행동하다)",
                "주어가 대상 없이 스스로 혼자서 행동하는 자립적인 구조예요.",
                "『누가(S) 👤』 ➔ 『행동한다(V) ⚡』 ➔ 『(어디서/언제/어떻게) 📍』",
                "💡 '주인공이 혼자서 멋지게 행동했다!' 대상(목적어) 없이도 완벽한 문장이에요."
            )
            2 -> Quadruple(
                "2형식 (A = B 등호 공식)",
                "주어의 정체나 기분, 상태를 수학 등호(=)처럼 이어주는 구조예요.",
                "『누가(A) 👤』 ➔ 『~이다/느껴진다(V) ⚡』 ➔ 『어떤 상태/정체(B) 💡』",
                "💡 'A는 곧 B다!' 주인공의 상태를 수학 등호(=)처럼 이어주는 명쾌한 공식이에요."
            )
            else -> Quadruple(
                "3형식 (누가 + 했다 + 무엇을)",
                "주어가 대상을 향해 행동하는 가장 표준적인 기본 구조예요.",
                "『누가(S) 👤』 ➔ 『행동했다(V) ⚡』 ➔ 『무엇을(O) 🎯』",
                "💡 '누가 무엇을 했다!' 전 세계 영어에서 가장 흔하고 든든한 기본 공식이에요."
            )
        }
    }

    private fun generateLegoBlocksFromChunks(chunks: List<SentenceChunk>): List<LegoBlock> {
        return chunks.map { chunk ->
            val roleLower = chunk.role.lowercase()
            val easyLower = chunk.easyRole.lowercase()

            val (label, emoji, colorType) = when {
                easyLower.contains("감탄") || roleLower.contains("감탄") -> Triple("감탄/추임새", "👋", "cyan")
                easyLower.contains("주인공") || roleLower.contains("주어") -> Triple("주인공", "👤", "blue")
                easyLower.contains("행동") || roleLower.contains("서술어") || roleLower.contains("동사") -> Triple("행동/상태", "⚡", "red")
                easyLower.contains("대상") || roleLower.contains("목적어") -> Triple("대상", "🎯", "green")
                easyLower.contains("상태") || roleLower.contains("보어") -> Triple("어떤 상태", "💡", "purple")
                easyLower.contains("어디") || roleLower.contains("장소") -> Triple("어디서", "📍", "yellow")
                easyLower.contains("언제") || roleLower.contains("시간") -> Triple("언제", "⏰", "yellow")
                easyLower.contains("어떻게") || roleLower.contains("방법") -> Triple("어떻게", "🤝", "yellow")
                easyLower.contains("왜") || roleLower.contains("이유") || roleLower.contains("부사절") -> Triple("왜냐하면", "❓", "cyan")
                else -> Triple(chunk.easyRole.ifBlank { "덧붙임" }, "💡", "yellow")
            }

            LegoBlock(
                roleLabel = label,
                emoji = emoji,
                english = chunk.chunk,
                korean = chunk.meaning,
                colorType = colorType
            )
        }
    }

    private fun extractPreciseCoreSkeleton(
        structure: ParsedSentenceStructure,
        sentenceType: String
    ): Pair<String, String> {
        if (sentenceType.contains("명령") || sentenceType.contains("권유")) {
            val verb = structure.verbPhrase ?: "Action"
            val target = structure.directObject?.let { " ➔ 🎯 $it" } ?: ""
            return Pair(
                "⚡ [핵심 행동] $verb $target !",
                "수식어를 다 빼면 '너, 지금 바로 이것부터 해!'라는 직관적인 행동 뼈대예요."
            )
        }

        val subject = structure.subject ?: "주어"
        val verb = structure.verbPhrase ?: "동사"
        val interPrefix = if (structure.interjection != null) "👋 ${structure.interjection} ➔ " else ""

        val skeleton = when {
            structure.directObject != null -> "$interPrefix👤 $subject  ➔  ⚡ $verb  ➔  🎯 ${structure.directObject}"
            structure.complement != null -> "$interPrefix👤 $subject  ➔  ⚡ $verb  ➔  💡 ${structure.complement}"
            else -> "$interPrefix👤 $subject  ➔  ⚡ $verb"
        }

        return Pair(
            skeleton,
            "결국 '$subject'이(가) '$verb'했다는 명쾌하고 군더더기 없는 핵심 레고 뼈대예요!"
        )
    }

    private fun generatePreciseNativeMindset(
        structure: ParsedSentenceStructure,
        sentenceType: String
    ): String {
        val subject = structure.subject ?: "주인공"
        val verb = structure.verbPhrase ?: "행동"

        return when {
            sentenceType.contains("명령") || sentenceType.contains("권유") ->
                "💡 **[원어민 생각법]** '너(You)'는 눈앞에 있으니 생략하고, 지금 당장 해야 할 **행동($verb)**부터 1초 만에 바로 외쳐요!"
            sentenceType.contains("질문") ->
                "💡 **[원어민 생각법]** 상대방이 헷갈리지 않게 문장 맨 처음에 **질문 신호탄(Do/Can/Is/What 등)**부터 먼저 쏘아 올려요!"
            structure.isThereBe ->
                "💡 **[원어민 생각법]** '저기 봐!' 하듯이 **There be**로 대상을 손가락으로 먼저 가리킨 뒤 이름을 말해요!"
            structure.interjection != null ->
                "💡 **[원어민 생각법]** 감탄사(${structure.interjection})로 리액션한 후, 결론 **'$subject ➔ $verb'**를 1초 만에 바로 뱉어요!"
            else ->
                "💡 **[원어민 생각법]** 한국어는 결론(동사)을 끝까지 숨기지만, 원어민은 **'$subject ➔ $verb'** 결론부터 1초 만에 뱉고 살을 붙여요!"
        }
    }

    private fun generatePreciseSpeakingCheatKey(
        structure: ParsedSentenceStructure,
        fullText: String
    ): String {
        val lower = fullText.lowercase()
        val subject = structure.subject ?: "I"
        val verb = structure.verbPhrase ?: "speak"

        return when {
            lower.contains("i want to") || lower.contains("want to") -> "🗝️ 『I want to + [행동]』 ➔ 나 [행동]하고 싶어!"
            lower.contains("can i") -> "🗝️ 『Can I + [행동]?』 ➔ 저 [행동]해도 될까요?"
            lower.contains("could you") -> "🗝️ 『Could you + [행동]?』 ➔ 혹시 [행동]해주실 수 있나요?"
            lower.contains("i'm going to") || lower.contains("i am going to") -> "🗝️ 『I'm going to + [행동]』 ➔ 나 [행동]할 계획이야!"
            lower.contains("have to") -> "🗝️ 『I have to + [행동]』 ➔ 나 꼭 [행동]해야 해!"
            lower.contains("let's") || lower.contains("lets") -> "🗝️ 『Let's + [행동]!』 ➔ 우리 같이 [행동]하자!"
            lower.contains("how about") -> "🗝️ 『How about + [명사/ing]?』 ➔ [이거] 하는 건 어때?"
            lower.contains("why don't you") -> "🗝️ 『Why don't you + [행동]?』 ➔ [행동]해보는 게 어때?"
            lower.contains("there is") || lower.contains("there are") -> "🗝️ 『There is/are + [사물]』 ➔ [사물]이 있어!"
            lower.contains("keep ") -> "🗝️ 『Keep + [동사-ing]!』 ➔ 멈추지 말고 계속 [행동]해!"
            lower.contains("welcome to") -> "🗝️ 『Welcome to + [장소]!』 ➔ [장소]에 오신 걸 환영해요!"
            structure.directObject != null -> "🗝️ 『$subject + $verb + [대상]』 ➔ $subject 는 [대상]을 $verb 해!"
            structure.complement != null -> "🗝️ 『$subject + $verb + [상태]』 ➔ $subject 는 [상태]이다!"
            else -> "🗝️ 『$subject + $verb』 ➔ 앞에서부터 순서대로 뱉기!"
        }
    }

    private fun generatePrecisePatternPractices(
        structure: ParsedSentenceStructure,
        fullText: String
    ): List<PatternPractice> {
        val lower = fullText.lowercase()
        val practices = mutableListOf<PatternPractice>()
        val subj = structure.subject?.replace("(You) ", "")?.ifBlank { "I" } ?: "I"
        val verb = structure.mainVerb?.lowercase()?.replace(Regex("[^a-z]"), "") ?: "speak"
        val verbPhrase = structure.verbPhrase ?: verb

        when {
            // 1. 환영 인사 구문
            lower.contains("welcome to") -> {
                practices.add(
                    PatternPractice(
                        template = "Welcome to [ 장소 / 모임 ]!",
                        patternMeaning = "[ 장소/모임 ]에 오신 것을 환영해요!",
                        variations = listOf(
                            PatternVariation("Welcome to Korea!", "한국에 오신 것을 환영해요!", "Korea"),
                            PatternVariation("Welcome to my house!", "우리 집에 온 걸 환영해!", "my house"),
                            PatternVariation("Welcome to our team!", "우리 팀에 합류한 걸 환영합니다!", "our team")
                        )
                    )
                )
            }

            // 2. 포기 금지 구문
            lower.contains("never give up") || lower.contains("give up") -> {
                practices.add(
                    PatternPractice(
                        template = "Never give up on [ 소중한 것 ]!",
                        patternMeaning = "[ 소중한 것 ]을 절대 포기하지 마!",
                        variations = listOf(
                            PatternVariation("Never give up on your dreams!", "너의 꿈을 절대 포기하지 마!", "your dreams"),
                            PatternVariation("Never give up on hope!", "희망을 결코 버리지 마!", "hope"),
                            PatternVariation("Don't give up on yourself!", "너 자신을 포기하지 마!", "yourself")
                        )
                    )
                )
            }

            // 3. 지속 권유 (Keep + -ing)
            lower.contains("keep ") -> {
                practices.add(
                    PatternPractice(
                        template = "Keep [ 동사-ing ]!",
                        patternMeaning = "멈추지 말고 계속 [ 행동 ]해봐!",
                        variations = listOf(
                            PatternVariation("Keep going!", "계속 나아가!", "going"),
                            PatternVariation("Keep smiling!", "계속 미소 지어봐!", "smiling"),
                            PatternVariation("Keep practicing!", "계속 연습해봐!", "practicing")
                        )
                    )
                )
            }

            // 4. 의도/희망 (want to / hope to / need to)
            lower.contains("want to") || lower.contains("wants to") || lower.contains("need to") || lower.contains("hope to") -> {
                val intentVerb = if (lower.contains("need to")) "need to" else if (lower.contains("hope to")) "hope to" else "want to"
                practices.add(
                    PatternPractice(
                        template = "$subj $intentVerb [ 하고 싶은 행동 ]",
                        patternMeaning = "$subj 는 [ 행동 ]하고 싶어요",
                        variations = listOf(
                            PatternVariation("$subj $intentVerb speak English fluently.", "$subj 는 영어를 유창하게 말하고 싶어요.", "speak English fluently"),
                            PatternVariation("$subj $intentVerb learn something new.", "$subj 는 새로운 것을 배우고 싶어요.", "learn something new"),
                            PatternVariation("$subj $intentVerb travel around the world.", "$subj 는 세계 여행을 하고 싶어요.", "travel around the world")
                        )
                    )
                )
            }

            // 5. 능력/허가 조동사 (can / could / should / must / will)
            structure.auxiliaryVerb != null || lower.contains("can ") || lower.contains("could ") || lower.contains("should ") || lower.contains("must ") || lower.contains("will ") -> {
                val aux = structure.auxiliaryVerb ?: if (lower.contains("should")) "should" else if (lower.contains("must")) "must" else if (lower.contains("will")) "will" else "can"
                val meaning = when (aux) {
                    "can" -> "할 수 있어요"
                    "could" -> "할 수 있었어요 / 해주시겠어요"
                    "should" -> "하는 게 좋아요"
                    "must" -> "반드시 해야 해요"
                    "will" -> "할 거예요"
                    else -> "할 수 있어요"
                }
                practices.add(
                    PatternPractice(
                        template = "$subj $aux [ 행동 동사원형 ]",
                        patternMeaning = "$subj 는 [ 행동 ] $meaning",
                        variations = listOf(
                            PatternVariation("$subj $aux do this step by step.", "$subj 는 이걸 차근차근 $meaning.", "do this step by step"),
                            PatternVariation("$subj $aux achieve the goal.", "$subj 는 목표를 달성 $meaning.", "achieve the goal"),
                            PatternVariation("$subj $aux make a big difference.", "$subj 는 큰 변화를 만들 $meaning.", "make a big difference")
                        )
                    )
                )
            }

            // 6. 2형식 상태 설명 (Be동사 / 감각동사 look, feel, seem)
            structure.complement != null || structure.detectedPattern == 2 || setOf("is", "am", "are", "was", "were", "look", "feel", "sound", "seem").contains(verb) -> {
                val beOrLink = if (setOf("look", "feel", "sound", "seem").contains(verb)) verb else if (subj in listOf("I", "i")) "am" else if (subj in listOf("You", "you", "We", "we", "They", "they")) "are" else "is"
                practices.add(
                    PatternPractice(
                        template = "$subj $beOrLink [ 상태 / 형용사 ]",
                        patternMeaning = "$subj 는 [ 상태 ]한 모습/기분이에요",
                        variations = listOf(
                            PatternVariation("$subj $beOrLink really helpful.", "$subj 는 정말 큰 도움이 돼요.", "really helpful"),
                            PatternVariation("$subj $beOrLink getting better every day.", "$subj 는 매일매일 더 좋아지고 있어요.", "getting better every day"),
                            PatternVariation("$subj $beOrLink full of confidence.", "$subj 는 자신감이 가득해요.", "full of confidence")
                        )
                    )
                )
            }

            // 7. 3형식 타동사 + 목적어 (실제 문장의 동사 직접 활용)
            structure.directObject != null -> {
                val actVerb = structure.mainVerb ?: "practice"
                val customVariations = when (verb) {
                    "need", "needs" -> listOf(
                        PatternVariation("$subj need more practice.", "$subj 는 더 많은 연습이 필요해요.", "more practice"),
                        PatternVariation("$subj need a short break.", "$subj 는 짧은 휴식이 필요해요.", "a short break"),
                        PatternVariation("$subj need your support.", "$subj 는 당신의 응원이 필요해요.", "your support")
                    )
                    "like", "likes", "love", "loves", "enjoy", "enjoys" -> listOf(
                        PatternVariation("$subj enjoy learning English.", "$subj 는 영어 배우는 것을 즐겨요.", "learning English"),
                        PatternVariation("$subj enjoy this conversation.", "$subj 는 이 대화를 즐겨요.", "this conversation"),
                        PatternVariation("$subj enjoy good coffee in the morning.", "$subj 는 아침의 맛있는 커피를 즐겨요.", "good coffee in the morning")
                    )
                    "take", "takes", "took" -> listOf(
                        PatternVariation("$subj take time to practice.", "$subj 는 연습할 시간을 가져요.", "time to practice"),
                        PatternVariation("$subj take a deep breath.", "$subj 는 깊은숨을 들이마셔요.", "a deep breath"),
                        PatternVariation("$subj take every opportunity.", "$subj 는 모든 기회를 잡아요.", "every opportunity")
                    )
                    "make", "makes", "made" -> listOf(
                        PatternVariation("$subj make great progress.", "$subj 는 눈부신 발전을 이뤄내요.", "great progress"),
                        PatternVariation("$subj make time for study.", "$subj 는 공부할 시간을 만들어요.", "time for study"),
                        PatternVariation("$subj make good friends.", "$subj 는 좋은 친구들을 사귀어요.", "good friends")
                    )
                    "find", "finds", "found" -> listOf(
                        PatternVariation("$subj find the right answer.", "$subj 는 올바른 답을 찾아내요.", "the right answer"),
                        PatternVariation("$subj find English very interesting.", "$subj 는 영어가 아주 흥미롭다는 걸 발견해요.", "English very interesting"),
                        PatternVariation("$subj find new motivation.", "$subj 는 새로운 동기부여를 찾아요.", "new motivation")
                    )
                    else -> listOf(
                        PatternVariation("I can do this step by step.", "나는 한 걸음씩 차근차근 해낼 수 있어요.", "do this step by step"),
                        PatternVariation("We can solve this problem together.", "우리는 이 문제를 함께 해결할 수 있어요.", "solve this problem"),
                        PatternVariation("You will do a great job today.", "당신은 오늘 정말 멋지게 해낼 거예요.", "do a great job")
                    )
                }

                practices.add(
                    PatternPractice(
                        template = "주인공(누가) + 행동(동사) + 대상(무엇을)",
                        patternMeaning = "누가 무엇을 하는지 앞에서부터 순서대로 말해요!",
                        variations = customVariations
                    )
                )
            }

            // 8. There be 구문
            structure.isThereBe || lower.contains("there is") || lower.contains("there are") -> {
                practices.add(
                    PatternPractice(
                        template = "There is / are [ 사물 / 사람 ] [ 장소 ]",
                        patternMeaning = "[ 장소 ]에 [ 사물/사람 ]이 있어요",
                        variations = listOf(
                            PatternVariation("There is always a way.", "언제나 방법은 있어요.", "always a way"),
                            PatternVariation("There are many chances to speak.", "말할 수 있는 기회가 많이 있어요.", "many chances to speak"),
                            PatternVariation("There is no problem at all.", "전혀 문제없어요.", "no problem at all")
                        )
                    )
                )
            }

            // 9. 명령문 / 권유문
            structure.subject == "(You) 당신" || lower.startsWith("let's") -> {
                practices.add(
                    PatternPractice(
                        template = "Let's + [ 함께 할 행동 ]!",
                        patternMeaning = "우리 함께 [ 행동 ]해 봐요!",
                        variations = listOf(
                            PatternVariation("Let's practice English every day!", "우리 매일 영어를 연습해 봐요!", "practice English"),
                            PatternVariation("Let's grab a cup of coffee!", "우리 같이 커피 한 잔 마셔요!", "grab a cup of coffee"),
                            PatternVariation("Keep up the good work!", "지금처럼 계속 멋지게 해봐요!", "Keep up the good work")
                        )
                    )
                )
            }

            // 10. 기본 동적 패턴
            else -> {
                practices.add(
                    PatternPractice(
                        template = "주인공(I / You / We) + 행동 + 대상",
                        patternMeaning = "가장 기본이 되는 영어 말하기 순서예요",
                        variations = listOf(
                            PatternVariation("I enjoy learning English every day.", "나는 매일 영어 배우는 것을 즐겨요.", "enjoy learning English"),
                            PatternVariation("You are making great progress.", "당신은 멋지게 실력이 늘고 있어요.", "making great progress"),
                            PatternVariation("We can figure it out together.", "우리는 함께 답을 알아낼 수 있어요.", "figure it out together")
                        )
                    )
                )
            }
        }

        return practices
    }

    private fun generatePreciseBeginnerFaqs(
        structure: ParsedSentenceStructure,
        fullText: String
    ): List<BeginnerFaq> {
        val faqs = mutableListOf<BeginnerFaq>()
        val lower = fullText.lowercase()

        // 1. be동사 vs 일반동사
        if (structure.verbPhrase?.contains("is", ignoreCase = true) == true ||
            structure.verbPhrase?.contains("are", ignoreCase = true) == true ||
            structure.verbPhrase?.contains("am", ignoreCase = true) == true ||
            structure.verbPhrase?.contains("was", ignoreCase = true) == true ||
            structure.verbPhrase?.contains("were", ignoreCase = true) == true) {
            faqs.add(
                BeginnerFaq(
                    question = "be동사(am, is, are)는 도대체 언제 쓰는 건가요?",
                    answer = "수학의 등호(=)라고 생각하세요! 'I am happy'는 '나 = 행복한 상태', 'He is a doctor'는 '그 = 의사'처럼 주인공의 정체나 기분 상태를 이어주는 다리 역할을 해요.",
                    iconEmoji = "🤝"
                )
            )
        }

        // 2. 3인칭 단수 -s
        if (structure.mainVerb?.endsWith("s") == true && structure.mainVerb.length > 3 && !lower.contains("is") && !lower.contains("has") && !lower.contains("was")) {
            faqs.add(
                BeginnerFaq(
                    question = "동사 뒤에 왜 '-s'가 붙나요?",
                    answer = "주인공이 '나'도 아니고 '너'도 아닌, 제3자 한 명(he, she, it, my friend 등)일 때 영어에서는 동사에 짝꿍 스티커 '-s'를 꼭 붙여주는 규칙이 있답니다!",
                    iconEmoji = "🏷️"
                )
            )
        }

        // 3. to 화살표
        if (lower.contains(" to ")) {
            faqs.add(
                BeginnerFaq(
                    question = "단어 사이에 'to'는 왜 자꾸 들어가는 건가요?",
                    answer = "to는 손가락으로 콕 찌르는 화살표(➡️)예요! 앞 동작에서 다음 목적지나 다음 행동으로 시선을 자연스럽게 징검다리처럼 이어주는 역할을 해요.",
                    iconEmoji = "➡️"
                )
            )
        }

        if (faqs.isEmpty()) {
            faqs.add(
                BeginnerFaq(
                    question = "영어 문장을 볼 때 어디부터 봐야 하나요?",
                    answer = "무조건 문장 맨 앞 2단어(누가 + 뭐했어?)만 먼저 찾으세요! 결론부터 팍 터트리는 것이 영어의 본질이라서, 앞의 2단어만 잡으면 문장의 80%는 이미 이해한 것이랍니다.",
                    iconEmoji = "🎯"
                )
            )
        }

        return faqs
    }

    private fun generatePreciseGrammarPoints(
        structure: ParsedSentenceStructure,
        fullText: String,
        sentenceType: String
    ): List<GrammarPoint> {
        val points = mutableListOf<GrammarPoint>()
        val words = fullText.split(Regex("\\s+"))

        // 1. 명령문
        if (sentenceType.contains("명령") || sentenceType.contains("권유")) {
            points.add(
                GrammarPoint(
                    title = "왜 문장이 주어 없이 바로 행동부터 시작해요?",
                    explanation = "상대방에게 행동을 즉시 요청할 때는 주어(You)를 생략하고 동사원형으로 시작합니다.",
                    easyExplanation = "친구한테 '야, 이리 와!' 할 때 '너 이리 와!'라고 안 하죠?\n영어도 똑같아요! 바로 눈앞의 상대에게 말할 때는 'You'를 쏙 빼고 **행동(동사)**부터 바로 외쳐요. 그래서 문장이 동사로 시작하는 거예요! 💡",
                    whyUsed = "'지금 당장 행동해!'라는 생생한 현장감을 전달하기 위해 이렇게 썼어요.",
                    targetPhrase = structure.verbPhrase ?: (words.firstOrNull() ?: ""),
                    category = "왕초보필수"
                )
            )
        }

        // 2. 진행형
        val progressiveMatch = Regex("\\b(am|is|are|was|were)\\s+([a-z]+ing)\\b", RegexOption.IGNORE_CASE).find(fullText)
        if (progressiveMatch != null) {
            points.add(
                GrammarPoint(
                    title = "'-ing'가 붙으면 무슨 느낌이 드나요?",
                    explanation = "현재 진행 중인 동작이나 생생한 현장감을 나타냅니다.",
                    easyExplanation = "📸 멈춘 사진이 아니라 **'동영상'**이라고 생각하세요!\n\n• eat(먹다) ➔ eating(지금 냠냠 먹는 중! 🍔)\n• run(달리다) ➔ running(지금 땀 흘리며 달리는 중! 🏃)\n\n'지금 이 순간' 벌어지는 모습을 생생하게 눈앞에 그려주는 마법이에요!",
                    whyUsed = "평소에 늘 하는 게 아니라 '바로 지금 한창 하고 있다'는 현장감을 주기 위해서예요.",
                    targetPhrase = progressiveMatch.value,
                    category = "시제마스터"
                )
            )
        }

        // 3. 조동사
        val modalMatch = Regex("\\b(can|could|will|would|should|must|may|might)\\b", RegexOption.IGNORE_CASE).find(fullText)
        if (modalMatch != null) {
            val modal = modalMatch.value.lowercase()
            val (meaning, easyEx) = when (modal) {
                "can" -> Pair("~할 수 있어! (능력/자신감)", "'can'은 '나 이거 할 수 있어!'라는 자신감 장착 버튼이에요! 💪\n• I speak ➔ 말해요\n• I CAN speak ➔ 말할 수 있어요! (슈퍼파워 획득!)")
                "could" -> Pair("~해주실 수 있나요? (공손한 부탁)", "'could'는 'can'의 얌전하고 공손한 버전이에요. 🎩\n어른이나 낯선 사람에게 예의 바르게 다가갈 때 써요.")
                "will" -> Pair("~할 거야! (단단한 결심/미래)", "'will'은 '앞으로 꼭 하고야 말겠다!'는 결심의 화살표예요! 🔮")
                "would" -> Pair("~하고 싶어요 / ~하시겠어요?", "'would'는 마음을 부드럽고 우아하게 감싸서 전하는 마법의 단어예요. ☕")
                "should" -> Pair("~하는 게 좋아 (다정한 조언)", "'should'는 강요가 아니라 '너를 위해 추천해!'라는 친구의 따뜻한 조언이에요. 🤗")
                "must" -> Pair("반드시 ~해야 해! (절대 규칙)", "'must'는 선택의 여지가 없는 빨간 신호등 같은 필수 규칙이에요! 🚨")
                else -> Pair("~일지도 몰라", "확실하진 않지만 조심스럽게 가능성을 열어두는 표현이에요. 💡")
            }
            points.add(
                GrammarPoint(
                    title = "'$modal'은 어떤 마음을 담고 있나요?",
                    explanation = meaning,
                    easyExplanation = easyEx,
                    whyUsed = "말하는 사람의 감정과 뉘앙스를 실어 나르기 위해 넣었어요.",
                    targetPhrase = modal,
                    category = "마음전달조동사"
                )
            )
        }

        // 4. To부정사 (전치사 to와 완벽 구별)
        val toInfMatch = Regex("\\bto\\s+([a-z]+)\\b", RegexOption.IGNORE_CASE).find(fullText)
        if (toInfMatch != null) {
            val nextWord = toInfMatch.groupValues[1].lowercase()
            val notVerbs = setOf("you", "me", "him", "her", "us", "them", "the", "a", "this", "that", "korea", "my", "our", "your", "his", "their", "school", "home", "bed")
            if (!notVerbs.contains(nextWord)) {
                points.add(
                    GrammarPoint(
                        title = "단어 앞에 'to'는 왜 붙은 건가요?",
                        explanation = "to부정사는 동사를 목적(~하기 위해), 명사(~하는 것), 형용사(~할)로 자유롭게 변신시킵니다.",
                        easyExplanation = "'to'는 손가락으로 가리키는 **방향 화살표(➡️)**예요!\n\n• to eat ➔ 먹으러 (➡️ 먹기 위해)\n• to learn ➔ 배우러 (➡️ 배우기 위해)\n\n앞 문장에서 '왜?', '뭐 하러?'의 답을 손가락으로 콕 짚어 알려주는 거예요!",
                        whyUsed = "'~하기 위해서'라는 진짜 목적을 담기 위해 썼어요.",
                        targetPhrase = toInfMatch.value,
                        category = "변신문법"
                    )
                )
            }
        }

        return points
    }

    private fun generatePreciseKoreanContrastTip(
        structure: ParsedSentenceStructure,
        sentenceType: String
    ): String {
        return when {
            sentenceType.contains("명령") || sentenceType.contains("권유") ->
                "🇰🇷 한국어: 뒤에서부터 읽어야 뜻을 알죠? (예: ~을 해라)\n" +
                "🇺🇸 영어: 맨 앞부터 바로 뜻이 나와요! (예: Do ~!)\n\n" +
                "💡 영어는 '행동부터 말하고 ➔ 나머지를 덧붙이는' 순서예요!\n앞에서부터 순서대로 읽어보세요! 🙂"
            sentenceType.contains("질문") ->
                "🇰🇷 한국어: 문장 끝에 '~야?'를 붙이면 질문이 되죠?\n" +
                "🇺🇸 영어: 맨 앞 단어 순서를 바꿔서 질문 신호를 보내요!\n\n" +
                "💡 영어 질문은 맨 앞 2단어만 보면 '아, 물어보는 거구나!' 바로 알 수 있어요! 🙂"
            else ->
                "🇰🇷 한국어: '누가 ➔ 무엇을 ➔ 했다' (동작이 맨 끝!)\n" +
                "🇺🇸 영어: '누가 ➔ 했다 ➔ 무엇을' (동작이 바로 두 번째!)\n\n" +
                "💡 영어는 결론(행동)을 참지 못하고 바로 말해요!\n뒤에서부터 해석하지 말고, 앞에서부터 '누구? ➔ 뭐해? ➔ 뭐를?' 순서로 읽어보세요! 🙂"
        }
    }

    /**
     * 청크 내 주요 단어들에 대한 왕초보 꿀팁 추출 (정밀 품사 + 연상 팁)
     */
    private fun extractWordTipsForChunk(chunkText: String): List<WordTip> {
        val words = chunkText.split(Regex("[^a-zA-Z]+")).filter { it.length >= 2 }
        val tips = mutableListOf<WordTip>()

        for (w in words.take(2)) {
            val clean = w.lowercase()
            if (setOf("the", "a", "an", "is", "are", "am", "was", "were", "to", "in", "on", "at", "of", "and", "or", "it", "they", "we", "he", "she").contains(clean)) continue

            val detail = KoreanWordDictionary.lookup(clean)
            if (detail != null) {
                val primaryMeaning = detail.meaning.split(Regex("[,;/]")).firstOrNull()?.trim() ?: detail.meaning
                val pos = when {
                    clean == "oh" || clean == "wow" || clean == "ah" || clean == "hey" || clean == "hello" -> "감탄사"
                    clean.endsWith("ly") -> "부사"
                    clean.endsWith("tion") || clean.endsWith("ment") || clean.endsWith("ness") || clean.endsWith("ty") -> "명사"
                    clean.endsWith("ful") || clean.endsWith("able") || clean.endsWith("ive") || clean.endsWith("ous") -> "형용사"
                    clean.endsWith("ing") -> "동명사/진행"
                    clean.endsWith("ed") -> "동사(과거)"
                    else -> "핵심단어"
                }
                val hint = when {
                    clean == "oh" -> "아/오! 자연스러운 감탄과 추임새"
                    clean.endsWith("ing") -> "생생한 진행형 동작!"
                    clean.endsWith("ed") -> "과거에 완료된 일!"
                    clean.length >= 8 -> "자주 쓰이는 고급 표현"
                    else -> "꼭 기억할 알짜 단어"
                }
                tips.add(WordTip(word = w, meaning = primaryMeaning, pos = pos, hint = hint))
            }
        }
        return tips
    }


    private fun translateSubjectToKorean(subject: String): String {
        val clean = subject.trim().lowercase().replace(Regex("[,.?!]"), "")
        val subjectMap = mapOf(
            "i" to "나는 (제가)",
            "you" to "당신은 (너는)",
            "we" to "우리는",
            "they" to "그들은",
            "he" to "그는",
            "she" to "그녀는",
            "it" to "그것은",
            "this" to "이것은",
            "that" to "그것은 (저것은)",
            "everyone" to "여러분 모두는",
            "consistency" to "꾸준함은",
            "every step" to "모든 발걸음은",
            "i'm" to "나는 ~이다",
            "you're" to "당신은 ~이다",
            "that's" to "그것은 ~이다",
            "it's" to "그것은 ~이다"
        )
        subjectMap[clean]?.let { return it }
        val phrase = translateSimplePhrase(subject)
        return if (phrase.endsWith("은") || phrase.endsWith("는") || phrase.endsWith("이") || phrase.endsWith("가")) {
            phrase
        } else {
            "$phrase (은/는)"
        }
    }

    /**
     * 직독직해 한국어 번역 도출
     */
    private fun translateChunkToKorean(chunk: String, fullTranslation: String, index: Int, total: Int): String {
        val trimmed = chunk.trim()
        val lower = trimmed.lowercase().replace(Regex("[,.?!;:]"), "").trim()

        if (total <= 1 && fullTranslation.isNotBlank()) {
            return fullTranslation
        }

        // 자주 쓰이는 핵심 관용구/숙어 및 구문 매핑
        val idiomMap = mapOf(
            "oh" to "아/오,",
            "ah" to "아하/아,",
            "wow" to "와/우와!",
            "well" to "음/글쎄,",
            "yeah" to "응/그래,",
            "yes" to "네/맞아요,",
            "no" to "아니요/아니,",
            "hey" to "이봐/안녕,",
            "hi" to "안녕하세요,",
            "hello" to "안녕하세요,",
            "okay" to "좋아/알겠어,",
            "ok" to "오케이/알겠어,",
            "sure" to "물론이지,",
            "look" to "저기 봐,",
            "listen" to "잘 들어봐,",
            "i see" to "알겠어요 / 이해했어요",
            "finally figured out" to "드디어 알아냈어요",
            "figured out" to "알아냈어요 (풀었어요)",
            "how to solve" to "어떻게 해결하는지 (푸는 방법을)",
            "how to solve this tricky problem" to "이 까다로운 문제를 해결하는 방법을",
            "this tricky problem" to "이 까다로운 문제를",
            "turned out to be" to "알고 보니 ~이었어요",
            "turned out" to "알고 보니 ~로 밝혀졌어요",
            "much easier" to "훨씬 더 쉬운",
            "than i expected" to "내가 예상했던 것보다",
            "need to come up with" to "생각해내야 해요",
            "come up with" to "생각해내다 (떠올리다)",
            "a creative solution" to "창의적인 해결책을",
            "right away" to "지금 당장 (즉시)",
            "really looking forward to" to "정말 손꼽아 기대하고 있어요",
            "looking forward to" to "무척 기대하고 있어요",
            "meeting you in person" to "당신을 직접 만나는 것을",
            "in person" to "직접 (실제로 만나서)",
            "never give up" to "절대 포기하지 마세요",
            "give up on" to "~을 포기하다",
            "give up" to "포기하다",
            "welcome to" to "~에 오신 것을 환영해요",
            "keep practicing" to "계속 연습하세요",
            "keep going" to "계속 나아가세요",
            "keep" to "계속 ~하다",
            "every day" to "매일매일",
            "every single day" to "하루도 빠짐없이 매일",
            "every step" to "모든 작은 발걸음이",
            "is the key" to "핵심 비결이에요",
            "is always the key" to "언제나 핵심 열쇠예요",
            "is the secret" to "진짜 비결이에요",
            "closer to success" to "성공에 더 가깝게",
            "closer to" to "~에 더 가까이",
            "you are doing great" to "정말 잘하고 계세요",
            "i want to" to "나는 ~하고 싶어요",
            "you can" to "당신은 ~할 수 있어요",
            "take your time" to "천천히 여유를 가지세요",
            "have a good time" to "좋은 시간 보내세요",
            "thank you" to "감사합니다",
            "in the morning" to "아침에",
            "at night" to "밤에",
            "all the time" to "언제나 항상",
            "i need to" to "나는 ~해야 해요",
            "let's go" to "우리 같이 가요",
            "what do you mean" to "무슨 뜻인가요?",
            "how are you" to "어떻게 지내세요?"
        )

        idiomMap[lower]?.let { return it }
        for ((en, ko) in idiomMap) {
            if (lower == en) return ko
        }

        // 접속사 및 전치사구 패턴 번역
        if (lower.startsWith("because ")) {
            val rest = trimmed.substring(7).trim()
            val restKo = translateSimplePhrase(rest)
            return "$restKo 때문에"
        }
        if (lower.startsWith("to ")) {
            val rest = trimmed.substring(2).trim()
            val restKo = translateSimplePhrase(rest)
            return "$restKo (을)를 향해"
        }
        if (lower.startsWith("and ")) {
            val rest = trimmed.substring(3).trim()
            val restKo = translateSimplePhrase(rest)
            return "그리고 $restKo"
        }
        if (lower.startsWith("with ")) {
            val rest = trimmed.substring(4).trim()
            val restKo = translateSimplePhrase(rest)
            return "$restKo (와)과 함께"
        }

        // 사전 결합 직독직해
        val result = translateSimplePhrase(trimmed)
        return if (result.isNotBlank()) result else trimmed
    }

    private fun translateSimplePhrase(phrase: String): String {
        val words = phrase.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return phrase

        val meanings = words.mapNotNull { w ->
            val clean = w.lowercase().replace(Regex("[^a-z]"), "")
            if (clean.isBlank()) null
            else {
                val detail = KoreanWordDictionary.lookup(clean)
                detail?.meaning?.split(Regex("[,;/]"))?.firstOrNull()?.trim()
            }
        }

        if (meanings.isNotEmpty()) {
            return meanings.joinToString(" ")
        }

        return phrase
    }

    private fun generateAutoEasySummary(text: String, translation: String, sentenceType: String): String {
        val transSnippet = if (translation.isNotBlank()) " ➔ 『${translation}』" else ""
        return when {
            sentenceType.contains("명령") || sentenceType.contains("권유") -> "💬 '이거 해!'라고 행동을 권하는 문장이에요$transSnippet"
            sentenceType.contains("질문") -> "💬 궁금한 게 있어서 물어보는 문장이에요$transSnippet"
            sentenceType.contains("감탄") -> "💬 감정이 팍 터져 나오는 문장이에요$transSnippet"
            else -> if (translation.isNotBlank()) "💬 『$translation』" else "💬 무언가를 설명하는 문장이에요"
        }
    }

    private fun generateOrderFlows(sentenceType: String, chunks: List<SentenceChunk>): Pair<String, String> {
        val engOrder = chunks.joinToString(" ➔ ") { it.easyRole.ifBlank { it.role } }
        val korOrder = if (sentenceType.contains("명령")) {
            "세부내용 ➔ 행동(결론)"
        } else {
            "주인공(누가) ➔ 대상/세부내용 ➔ 행동(결론)"
        }
        return Pair(engOrder, korOrder)
    }

    private fun startsWithImperative(text: String): Boolean {
        val firstWord = text.trim().split(Regex("[\\s,]+")).firstOrNull()?.lowercase() ?: return false
        val imperativeVerbs = setOf(
            "keep", "remember", "never", "always", "don't", "dont", "let", "lets", "let's",
            "listen", "speak", "practice", "take", "make", "give", "look", "watch",
            "try", "focus", "check", "enjoy", "come", "go", "stop", "start", "please"
        )
        return imperativeVerbs.contains(firstWord)
    }

    data class Quadruple(
        val pattern: String,
        val summary: String,
        val formula: String,
        val easySummary: String
    )

    /**
     * 큐레이션된 문장들의 초보자 맞춤형 해설 데이터베이스
     */
    val curatedGrammarMap: Map<String, SentenceGrammar> = mapOf(
        // 1. Hello, welcome to your daily English conversation practice.
        "welcome to your daily english" to SentenceGrammar(
            sentenceType = "다정한 환영 인사말",
            sentencePattern = "환영 공식 (Welcome to + 장소/행사)",
            patternSummary = "'Welcome to + 명사'로 상대방을 반갑게 맞이하는 표현입니다.",
            easySummary = "💡 『여기에 오신 것을 환영해요!』라고 다정하게 문을 열어주는 인사예요.",
            easyFormula = "『환영해요(Welcome to) 🎉』 ➔ 『어디에?(영어 회화 연습에) 🎯』",
            coreSkeleton = "🎉 Welcome to ... (환영해요!)",
            skeletonExplanation = "문장은 길어 보여도 알맹이는 딱 하나, 'Welcome to (환영합니다)'라는 따뜻한 한마디예요!",
            nativeMindset = "🧠 [원어민의 뇌구조]\n원어민은 반가운 마음(Welcome)을 1초도 참지 않고 맨 처음에 바로 외친 뒤, 어디에 온 걸 환영하는지(to ...) 방향을 콕 짚어줘요!",
            speakingCheatKey = "🗝️ 『Welcome to + [장소/모임]!』 ➔ [장소]에 오신 걸 환영해요!",
            legoBlocks = listOf(
                LegoBlock("인사", "👋", "Hello,", "안녕하세요,", "cyan"),
                LegoBlock("환영 행동", "🎉", "welcome to", "~에 오신 것을 환영해요", "red"),
                LegoBlock("환영 대상", "🎯", "your daily English conversation practice.", "매일 영어 회화 연습에", "green")
            ),
            chunks = listOf(
                SentenceChunk(
                    chunk = "Hello,",
                    role = "인사말",
                    meaning = "안녕하세요,",
                    explanation = "친근하게 대화를 여는 감탄사",
                    easyRole = "👋 반가운 인사",
                    wordTips = listOf(WordTip("Hello", "안녕", "감탄사", "가장 친근한 기본 인사!"))
                ),
                SentenceChunk(
                    chunk = "welcome to",
                    role = "환영 동사구 (V)",
                    meaning = "~에 오신 것을 환영합니다",
                    explanation = "Welcome to + 환영 대상",
                    easyRole = "🎉 환영해요!",
                    wordTips = listOf(WordTip("welcome", "환영하다", "동사", "공항 간판에서 자주 보던 그 단어!"))
                ),
                SentenceChunk(
                    chunk = "your daily English conversation practice.",
                    role = "목적어 (O) / 명사구",
                    meaning = "여러분의 매일 영어 회화 연습에",
                    explanation = "매일 연습하는 자리로 초대",
                    easyRole = "🎯 어디에?",
                    wordTips = listOf(
                        WordTip("daily", "매일의", "형용사", "하루하루 꾸준히!"),
                        WordTip("practice", "연습", "명사", "실력을 쑥쑥 키우는 연습!")
                    )
                )
            ),
            points = listOf(
                GrammarPoint(
                    title = "Welcome to + 명사",
                    explanation = "to 뒤에는 환영하는 장소나 이벤트가 옵니다.",
                    easyExplanation = "공항에서 'Welcome to Korea!' 보셨죠? to 뒤에 '환영하는 장소나 모임'만 쏙 집어넣으면 끝나는 아주 쉬운 공식이에요.",
                    whyUsed = "상대방이 편안하게 참여할 수 있도록 환대하기 위해 썼어요.",
                    targetPhrase = "welcome to",
                    category = "필수표현"
                ),
                GrammarPoint(
                    title = "daily vs every day 차이점",
                    explanation = "daily는 형용사로 명사를 꾸미고, every day는 부사로 문장 끝에 옵니다.",
                    easyExplanation = "'daily'는 '매일의'라는 뜻으로 practice(연습) 앞을 꾸며주고, 'every day'는 보통 문장 맨 뒤에서 '매일매일'하고 상황을 설명해요.",
                    whyUsed = "'매일 하는 연습'이라는 하나의 통째 명사를 만들기 위해 daily를 앞에 썼어요.",
                    targetPhrase = "daily English conversation practice",
                    category = "단어의역할"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "Welcome to [ 장소 / 모임 ]!",
                    patternMeaning = "[ 장소/모임 ]에 오신 것을 환영해요!",
                    variations = listOf(
                        PatternVariation("Welcome to Korea!", "한국에 오신 것을 환영합니다!", "Korea"),
                        PatternVariation("Welcome to my channel!", "제 채널에 오신 것을 환영해요!", "my channel"),
                        PatternVariation("Welcome to our class!", "우리 수업에 오신 걸 환영해요!", "our class")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "to 뒤에 왜 동사가 아니라 명사가 나오나요?",
                    answer = "여기서 to는 to부정사가 아니라 '어디로?'를 가리키는 방향 화살표 전치사예요! 그래서 도착지인 명사(Korea, our class 등)가 온답니다.",
                    iconEmoji = "📍"
                ),
                BeginnerFaq(
                    question = "Welcome 뒤에 to를 안 쓰면 안 되나요?",
                    answer = "'You're welcome(천만에요)'처럼 단독으로 쓰일 때도 있지만, '어디에' 온 걸 환영할 때는 목적지를 이어주는 징검다리 to가 꼭 필요해요!",
                    iconEmoji = "🌉"
                )
            ),
            koreanContrastTip = "💡 우리말은 '영어 회화 연습에[목적어] 오신 것을 환영합니다[동사]'라고 목적어를 먼저 말하지만, 영어는 '환영합니다(Welcome)'부터 먼저 외칩니다!",
            englishOrderFlow = "환영합니다(Welcome to) ➔ 어디에?(매일 영어 연습에)",
            koreanOrderFlow = "매일 영어 연습에 ➔ 오신 것을 환영합니다"
        ),

        // 2. Never give up on your dreams, because every step brings you closer to success.
        "never give up on your dreams" to SentenceGrammar(
            sentenceType = "힘을 주는 격언 (명령문 + 이유 설명)",
            sentencePattern = "부정 명령문 + 5형식 (S + V + O + OC)",
            patternSummary = "앞에서는 '절대 포기하지 마!'라고 외치고, 뒤에서는 '왜냐하면 한 발짝씩 성공에 가까워지니까!'라고 이유를 덧붙여줍니다.",
            easySummary = "💡 『절대 포기 금지!』 ➔ 『한 걸음마다 성공에 더 가까워지니까!』",
            easyFormula = "『절대로 포기 마라(Never give up) 🚫』 ➔ 『왜냐하면(because) ❓』 ➔ 『발걸음이 너를 성공에 이끄니까 ⚡』",
            coreSkeleton = "🚫 Never give up ! (절대 포기하지 마!)",
            skeletonExplanation = "문장은 길지만 핵심 뼈대는 딱 3단어, 'Never give up!(절대 포기하지 마!)'이라는 응원이에요!",
            nativeMindset = "🧠 [원어민의 뇌구조]\n원어민은 듣는 이의 가슴에 불을 지피기 위해 '절대 포기 마!(Never give up)'부터 쾅 때리고, 왜 그런지 이유(because)를 든든하게 받쳐줍니다.",
            speakingCheatKey = "🗝️ 『Never give up on [소중한 것]!』 ➔ [소중한 것]을 절대 포기하지 마!",
            legoBlocks = listOf(
                LegoBlock("금지 행동", "🚫", "Never give up on", "절대 포기하지 마라", "red"),
                LegoBlock("대상", "🎯", "your dreams,", "너의 꿈들을,", "green"),
                LegoBlock("이유 연결", "❓", "because", "왜냐하면", "cyan"),
                LegoBlock("주인공", "👤", "every step", "모든 발걸음이", "blue"),
                LegoBlock("행동+대상", "⚡", "brings you", "너를 데려가니까", "red"),
                LegoBlock("상태", "💡", "closer to success.", "성공에 더 가깝게!", "purple")
            ),
            chunks = listOf(
                SentenceChunk("Never", "강조 부사", "절대로 결코", "Don't보다 10배 강한 강조", "🚫 절대!", listOf(WordTip("Never", "절대로 결코 아니야", "부사", "강력한 결심의 단어!"))),
                SentenceChunk("give up on", "구동사 (V)", "포기하지 마라", "give up on + 꿈/목표", "⚡ 포기 금지", listOf(WordTip("give up", "포기하다", "동사구", "손을 들고 항복하는 느낌"))),
                SentenceChunk("your dreams,", "목적어 (O)", "당신의 소중한 꿈들을,", "포기하지 않을 대상", "🎯 무엇을?", listOf(WordTip("dreams", "꿈들", "명사", "우리의 소중한 목표"))),
                SentenceChunk("because", "접속사", "왜냐하면 ~이기 때문이야", "이유를 알려주는 연결 다리", "❓ 왜냐하면", listOf(WordTip("because", "왜냐하면", "접속사", "이유를 설명하는 마법 다리"))),
                SentenceChunk("every step", "주어 (S)", "모든 작은 발걸음이", "하나하나의 노력", "👤 누가?", listOf(WordTip("step", "발걸음", "명사", "한 걸음 한 걸음의 노력"))),
                SentenceChunk("brings you", "동사 + 목적어", "너를 이끌어주기 때문이야", "bring + 사람", "⚡ 데려간다 너를", listOf(WordTip("bring", "데려오다/이끌다", "동사", "손잡고 데려가는 그림"))),
                SentenceChunk("closer to success.", "보어 (상태 설명)", "성공에 한 걸음 더 가깝게!", "목적어의 상태가 더 가까워짐", "💡 어떤 상태로?", listOf(WordTip("success", "성공", "명사", "우리가 도달할 멋진 종착지!")))
            ),
            points = listOf(
                GrammarPoint(
                    title = "Don't 대신 Never를 쓴 이유?",
                    explanation = "일반 부정문 Don't보다 감정적 결의와 불변의 법칙을 강하게 나타냅니다.",
                    easyExplanation = "'Don't give up'은 그냥 '포기하지 마~' 정도라면, 'Never give up'은 '꿈에서도 절대 포기란 없다!'라고 주먹을 쥐고 외치는 격려예요.",
                    whyUsed = "학습자에게 가장 강력한 동기부여를 주기 위해 Never를 선택했어요.",
                    targetPhrase = "Never give up",
                    category = "원어민뉘앙스"
                ),
                GrammarPoint(
                    title = "every step 뒤에 왜 brings(-s)가 붙을까요?",
                    explanation = "every는 단수 취급하므로 3인칭 단수 동사 (-s)를 씁니다.",
                    easyExplanation = "'every'는 뜻은 '모든'이지만, 발걸음을 '하나, 둘, 셋...' 하고 낱개로 세어주는 현미경 단어예요! 그래서 동사 뒤에 단수의 짝꿍인 '-s'를 붙여주는 거랍니다.",
                    whyUsed = "모든 발걸음 하나하나가 다 소중하다는 걸 문법적으로 보여줍니다.",
                    targetPhrase = "every step brings",
                    category = "수일치비법"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "Never give up on [ 꿈 / 목표 ]!",
                    patternMeaning = "[ 꿈/목표 ]을 절대 포기하지 마세요!",
                    variations = listOf(
                        PatternVariation("Never give up on your dreams!", "너의 꿈을 절대 포기하지 마!", "your dreams"),
                        PatternVariation("Never give up on English!", "영어를 절대 포기하지 마!", "English"),
                        PatternVariation("Don't give up on yourself!", "너 자신을 포기하지 마!", "yourself")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "give up 뒤에 on은 왜 붙나요?",
                    answer = "그냥 give up만 쓰면 '포기하다'이지만, '어떤 대상(꿈, 사람, 일)'을 믿고 매달리던 손을 놓는다고 할 때는 'on + 대상'을 꼭 붙여줘요.",
                    iconEmoji = "🤝"
                ),
                BeginnerFaq(
                    question = "because는 언제 쓰나요?",
                    answer = "말을 하다가 '왜냐하면 말이지~' 하고 내 말의 이유를 상대방에게 친절하게 설명해주고 싶을 때 붙이는 든든한 연결 다리예요.",
                    iconEmoji = "🌉"
                )
            ),
            koreanContrastTip = "💡 한국어는 '성공에 더 가깝게(closer to success)'를 먼저 말하지만, 영어는 '데려다준다(brings) 너를(you)'을 먼저 뱉고 나서 상태를 뒤에 붙입니다!",
            englishOrderFlow = "포기 마라 ➔ 꿈을 ➔ 왜냐하면 ➔ 발걸음이 데려다주니까 ➔ 너를 ➔ 더 가깝게",
            koreanOrderFlow = "모든 발걸음이 너를 성공에 더 가깝게 이끄니까 ➔ 절대 꿈을 포기하지 마라"
        ),

        // 3. Listening and speaking every day is the secret to true fluency.
        "listening and speaking every day is the secret" to SentenceGrammar(
            sentenceType = "진리를 알려주는 문장 (A = B)",
            sentencePattern = "2형식 (A는 곧 B다 공식)",
            patternSummary = "주어(듣고 말하기)와 보어(비결)가 완벽한 한 쌍(A = B)을 이루는 구조입니다.",
            easySummary = "💡 『매일 듣고 말하는 것』 = 『진짜 실력자가 되는 특급 비밀』",
            easyFormula = "『듣고 말하기(A) 👤』 ➔ 『~이다(is) ⚡』 ➔ 『비결(B) 💡』 ➔ 『유창함으로 가는 🎯』",
            coreSkeleton = "🗣️ Listening and speaking  is  🔑 the secret",
            skeletonExplanation = "문장의 뼈대는 등호(=)예요! '듣고 말하기(A) = 바로 비결(B)'이라는 단순한 등식입니다.",
            nativeMindset = "🧠 [원어민의 뇌구조]\n원어민은 복잡한 논리를 펼칠 때 'A는 곧 B다(A is B)'라는 가장 명쾌한 등호 공식을 꺼내 듭니다.",
            speakingCheatKey = "🗝️ 『[행동-ing] is the secret to [목표]!』 ➔ [행동]하는 것이 [목표]의 비결이야!",
            legoBlocks = listOf(
                LegoBlock("주인공", "👤", "Listening and speaking", "듣고 말하는 것은", "blue"),
                LegoBlock("시간", "⏰", "every day", "매일매일", "yellow"),
                LegoBlock("동사(=)", "⚡", "is", "~이다", "red"),
                LegoBlock("정체(보어)", "💡", "the secret", "진짜 비결", "purple"),
                LegoBlock("방향", "🎯", "to true fluency.", "진정한 유창함으로 가는", "green")
            ),
            chunks = listOf(
                SentenceChunk(
                    chunk = "Listening and speaking",
                    role = "동명사 주어",
                    meaning = "듣고 말하는 것은",
                    explanation = "동사 뒤에 -ing를 붙여 만든 주어",
                    easyRole = "👤 무엇이? (A)",
                    wordTips = listOf(WordTip("listening", "듣기", "동명사", "귀를 쫑긋 세우는 것!"), WordTip("speaking", "말하기", "동명사", "입을 뻥긋 여는 것!"))
                ),
                SentenceChunk(
                    chunk = "every day",
                    role = "시간 부사",
                    meaning = "매일매일 꾸준히",
                    explanation = "수식어구",
                    easyRole = "⏰ 언제?",
                    wordTips = listOf(WordTip("every day", "매일", "부사구", "하루도 거르지 않고"))
                ),
                SentenceChunk(
                    chunk = "is",
                    role = "동사 (be동사)",
                    meaning = "~이다 (=)",
                    explanation = "A와 B를 이어주는 등호 기호",
                    easyRole = "⚡ ~이다",
                    wordTips = listOf(WordTip("is", "~이다", "동사", "수학의 등호(=) 마크"))
                ),
                SentenceChunk(
                    chunk = "the secret",
                    role = "보어 (정체 설명)",
                    meaning = "진짜 비결이다",
                    explanation = "주어의 정체를 밝히는 명사",
                    easyRole = "💡 바로 비결! (B)",
                    wordTips = listOf(WordTip("secret", "비밀/비결", "명사", "나만 알고 싶은 특급 열쇠"))
                ),
                SentenceChunk(
                    chunk = "to true fluency.",
                    role = "전치사구",
                    meaning = "진정한 유창함으로 가는 길의",
                    explanation = "to + 명사",
                    easyRole = "🎯 어디로 가는?",
                    wordTips = listOf(WordTip("fluency", "유창함", "명사", "술술 막힘없이 말하는 실력"))
                )
            ),
            points = listOf(
                GrammarPoint(
                    title = "왜 Listen 대신 Listening(-ing)일까요?",
                    explanation = "동사를 주어 자리(~하는 것은)에 앉히기 위해 동명사로 변신시켰습니다.",
                    easyExplanation = "'듣다'는 문장의 주인공(주어)이 될 수 없어요. 그래서 뒤에 '-ing' 옷을 입혀서 '듣는 것'이라는 명사 이름표로 변신시켜 주인공 자리에 앉힌 거예요!",
                    whyUsed = "동작을 하나의 학습 테마로 묶어서 말하기 위해서예요.",
                    targetPhrase = "Listening and speaking",
                    category = "변신문법"
                ),
                GrammarPoint(
                    title = "and로 두 개인데 왜 are가 아니라 is일까요?",
                    explanation = "듣기와 말하기를 하나의 유기적인 세트 학습으로 보아 단수 취급했습니다.",
                    easyExplanation = "짜장면과 단무지처럼! '듣기와 말하기'를 따로따로 2개가 아니라, '회화 학습'이라는 **하나의 세트 묶음**으로 보았기 때문에 단수 'is'를 썼어요.",
                    whyUsed = "둘을 떼어놓을 수 없는 한 몸으로 강조하기 위해서예요.",
                    targetPhrase = "Listening and speaking every day is",
                    category = "수일치꿀팁"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "[ 행동-ing ] is the secret to [ 목표 ]",
                    patternMeaning = "[ 행동하는 것 ]이 바로 [ 목표 ]의 비결이에요!",
                    variations = listOf(
                        PatternVariation("Practicing every day is the secret to success.", "매일 연습하는 것이 성공의 비결이에요.", "Practicing every day"),
                        PatternVariation("Smiling is the secret to happiness.", "웃는 것이 행복의 비결이에요.", "Smiling"),
                        PatternVariation("Reading books is the secret to wisdom.", "책을 읽는 것이 지혜의 비결이에요.", "Reading books")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "동명사(-ing)는 언제 만드나요?",
                    answer = "문장의 주인공(주어) 자리나 목적어 자리에 동사를 앉히고 싶을 때, 동사 뒤에 '-ing'만 톡 붙여주면 바로 명사로 변신해요!",
                    iconEmoji = "🎩"
                ),
                BeginnerFaq(
                    question = "the secret to 뒤의 to는 to부정사인가요?",
                    answer = "아니에요! '어디로 향하는 비밀'이라는 뜻의 방향 화살표(전치사)라서 뒤에 진짜 목적지인 명사(fluency)가 온답니다.",
                    iconEmoji = "🎯"
                )
            ),
            koreanContrastTip = "💡 'A is B'는 세상에서 가장 강력한 문장 공식입니다! '매일 연습(A) = 비결(B)'이라고 머릿속에 등호(=)를 그리며 읽어보세요.",
            englishOrderFlow = "매일 듣고 말하는 것은 ➔ 이다 ➔ 비결 ➔ 유창함으로 가는",
            koreanOrderFlow = "매일 듣고 말하는 것이 ➔ 진정한 유창함으로 가는 ➔ 비결이다"
        ),

        // 4. Consistency is always the key to mastering English with confidence.
        "consistency is always the key" to SentenceGrammar(
            sentenceType = "핵심 원칙을 말하는 문장",
            sentencePattern = "2형식 (A는 항상 B다)",
            patternSummary = "꾸준함(Consistency)이 곧 열쇠(the key)라는 명쾌한 진리를 설명합니다.",
            easySummary = "💡 『꾸준함이 최고의 마법 열쇠다!』 자신감 있게 영어를 마스터하는 비결!",
            easyFormula = "『꾸준함(Consistency) 👤』 ➔ 『언제나 이다(is always) ⚡』 ➔ 『열쇠(the key) 💡』 ➔ 『마스터하는 데 🎯』",
            coreSkeleton = "🌱 Consistency  is  🔑 the key",
            skeletonExplanation = "뼈대는 아주 명확해요! '꾸준함(Consistency) = 열쇠(the key)'라는 2단어 등식이에요!",
            nativeMindset = "🧠 [원어민의 뇌구조]\n원어민은 '꾸준함(Consistency)'이라는 가장 강력한 가치를 주어로 내세우고, '언제나(always)'라는 부사를 be동사 바로 뒤에 배치해 리듬감을 살립니다.",
            speakingCheatKey = "🗝️ 『[가치] is always the key!』 ➔ [가치]가 언제나 최고의 열쇠야!",
            legoBlocks = listOf(
                LegoBlock("주인공", "👤", "Consistency", "꾸준함은", "blue"),
                LegoBlock("빈도+동사", "⚡", "is always", "언제나 항상 ~이다", "red"),
                LegoBlock("열쇠(보어)", "💡", "the key", "핵심 열쇠", "purple"),
                LegoBlock("목표", "🎯", "to mastering English", "영어를 마스터하는 데 있어", "green"),
                LegoBlock("상태", "💪", "with confidence.", "자신감을 갖고!", "yellow")
            ),
            chunks = listOf(
                SentenceChunk("Consistency", "주어 (S)", "꾸준함과 일관성은", "포기하지 않는 태도", "👤 무엇이? (A)", listOf(WordTip("consistency", "꾸준함", "명사", "하루하루 쌓여가는 힘"))),
                SentenceChunk("is always", "동사 + 빈도부사", "언제나 항상 ~이다", "예외 없는 규칙", "⚡ 언제나 ~이다", listOf(WordTip("always", "언제나 항상", "부사", "100% 한결같은"))),
                SentenceChunk("the key", "보어 (C)", "핵심 열쇠이다", "가장 중요한 열쇠", "💡 바로 열쇠! (B)", listOf(WordTip("the key", "열쇠/비결", "명사구", "자물쇠를 여는 마스터키"))),
                SentenceChunk("to mastering English", "수식어구", "영어를 마스터하는 데 있어", "전치사 to + 동명사", "🎯 어떤 열쇠?", listOf(WordTip("master", "정복하다", "동사", "완벽하게 내 것으로 만들기"))),
                SentenceChunk("with confidence.", "부사구", "자신감을 장착하고!", "자신감 있게", "💪 어떤 모습으로?", listOf(WordTip("confidence", "자신감", "명사", "당당하고 멋진 마음가짐")))
            ),
            points = listOf(
                GrammarPoint(
                    title = "always(항상)는 왜 is 뒤에 들어갔을까요?",
                    explanation = "빈도부사는 be동사 뒤, 일반동사 앞에 위치합니다.",
                    easyExplanation = "'비조뒤 일앞' 노래를 기억하세요! always 같은 빈도부사는 be동사(is) 뒤에 쏙 들어가는 것이 영어의 자연스러운 리듬이에요.",
                    whyUsed = "언제나 그렇다는 사실을 강조하기 위해 be동사 바로 뒤에 붙였어요.",
                    targetPhrase = "is always",
                    category = "단어위치"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "[ 핵심 요소 ] is always the key.",
                    patternMeaning = "[ 핵심 요소 ]가 언제나 최고의 열쇠예요.",
                    variations = listOf(
                        PatternVariation("Consistency is always the key.", "꾸준함이 언제나 핵심 열쇠예요.", "Consistency"),
                        PatternVariation("Confidence is always the key.", "자신감이 언제나 가장 중요해요.", "Confidence"),
                        PatternVariation("Patience is always the key.", "인내심이 언제나 성공의 열쇠예요.", "Patience")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "the key to 뒤에 왜 master가 아니라 mastering인가요?",
                    answer = "'~로 가는 열쇠'에서 to는 전치사(화살표)예요. 영어 전치사 뒤에는 동사가 올 수 없어서 -ing 모자를 씌워 mastering으로 쓴 거예요!",
                    iconEmoji = "🔑"
                )
            ),
            koreanContrastTip = "💡 'with confidence'는 직역하면 '자신감과 함께'지만, '자신감 있게!(당당하게!)'로 한 단어처럼 바로 이해하세요.",
            englishOrderFlow = "꾸준함은 ➔ 언제나 열쇠다 ➔ 영어를 마스터하는 ➔ 자신감을 갖고",
            koreanOrderFlow = "자신감을 갖고 영어를 마스터하는 핵심은 ➔ 언제나 꾸준함이다"
        ),

        // 5. You are doing great. Keep practicing and enjoy your learning journey.
        "you are doing great. keep practicing" to SentenceGrammar(
            sentenceType = "따뜻한 격려와 응원",
            sentencePattern = "진행형 칭찬 문장 + 두 개의 응원 명령문",
            patternSummary = "지금 잘하고 있다는 칭찬과 함께, 계속 연습하고 즐기라는 멋진 조언을 건넵니다.",
            easySummary = "💡 『지금 너무 잘하고 계세요! 계속 연습하면서 배움을 즐겨보세요!』",
            easyFormula = "『당신은 잘하고 있어요 👏』 ➔ 『계속 연습하세요(Keep) ⚡』 ➔ 『그리고 즐기세요(enjoy) 🎉』",
            coreSkeleton = "👏 You are doing great & ⚡ Keep practicing!",
            skeletonExplanation = "핵심 뼈대는 'You are doing great(너 잘하고 있어)' + 'Keep practicing(계속 연습해)' 두 개의 따뜻한 응원이에요!",
            nativeMindset = "🧠 [원어민의 뇌구조]\n원어민은 칭찬으로 마음을 열고(You are doing great), 이어서 멈추지 말고 킵고잉 하라는 힘찬 격려(Keep practicing)를 덧붙입니다.",
            speakingCheatKey = "🗝️ 『You are doing great!』 ➔ 너 지금 아주 잘하고 있어!",
            legoBlocks = listOf(
                LegoBlock("칭찬 문장", "👏", "You are doing great.", "당신은 지금 정말 잘하고 있어요!", "blue"),
                LegoBlock("응원 행동", "⚡", "Keep practicing", "계속해서 연습하세요", "red"),
                LegoBlock("연결+행동", "🎉", "and enjoy", "그리고 즐기세요", "purple"),
                LegoBlock("대상", "🎒", "your learning journey.", "배움의 여정을!", "green")
            ),
            chunks = listOf(
                SentenceChunk("You are doing great.", "문장 1 (칭찬)", "당신은 정말 훌륭하게 잘하고 계십니다!", "현재진행형 칭찬", "👏 멋져요!", listOf(WordTip("great", "훌륭한/멋진", "형용사", "엄지 척!"))),
                SentenceChunk("Keep practicing", "명령문 1", "계속해서 연습하세요", "Keep + -ing", "⚡ 킵 고잉!", listOf(WordTip("keep", "계속 유지하다", "동사", "끈기 있게 지속하기"))),
                SentenceChunk("and enjoy", "명령문 2", "그리고 신나게 즐기세요", "and로 동사원형 병렬 연결", "🎉 즐겨요!", listOf(WordTip("enjoy", "즐기다", "동사", "마음껏 누리기"))),
                SentenceChunk("your learning journey.", "목적어", "여러분의 배움의 여행길을!", "공부 과정을 여행에 비유", "🎒 무엇을?", listOf(WordTip("journey", "여정/여행", "명사", "설레는 모험길")))
            ),
            points = listOf(
                GrammarPoint(
                    title = "Keep + -ing (멈추지 말고 계속해!)",
                    explanation = "동사 keep은 뒤에 -ing를 목적어로 취해 동작의 끈기 있는 지속을 나타냅니다.",
                    easyExplanation = "포기하고 싶을 때 원어민들이 가장 많이 쓰는 마법의 주문! 'Keep going(계속 가!)', 'Keep trying(계속 해봐!)'처럼 Keep 뒤에 -ing만 붙이면 '계속 ~해!'가 돼요.",
                    whyUsed = "연습을 멈추지 말라고 힘을 북돋워주기 위해 썼어요.",
                    targetPhrase = "Keep practicing",
                    category = "실전회화"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "Keep [ 동사-ing ]!",
                    patternMeaning = "멈추지 말고 계속 [ 행동 ]하세요!",
                    variations = listOf(
                        PatternVariation("Keep practicing!", "계속 연습하세요!", "practicing"),
                        PatternVariation("Keep learning!", "계속 배워나가세요!", "learning"),
                        PatternVariation("Keep going, you can do it!", "계속 가세요, 넌 할 수 있어요!", "going")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "You do great와 You are doing great는 어떻게 다른가요?",
                    answer = "'You do great'는 평소에 늘 잘한다는 뜻이고, 'are doing great'는 '지금 이 순간 아주 잘 해내고 있는 생생한 모습'을 칭찬하는 거예요!",
                    iconEmoji = "🌟"
                )
            ),
            koreanContrastTip = "💡 영어를 공부(study)라고 딱딱하게 부르지 않고 'learning journey(배움의 여정/여행)'이라고 표현한 원어민의 따뜻한 감성을 느껴보세요!",
            englishOrderFlow = "잘하고 있어요 ➔ 계속 연습하세요 ➔ 그리고 즐기세요 ➔ 배움의 여정을",
            koreanOrderFlow = "정말 잘하고 계십니다 ➔ 배움의 여정을 즐기며 계속 연습하세요"
        ),

        // 6. It turned out to be much easier than I expected.
        "turned out to be much easier" to SentenceGrammar(
            sentenceType = "반전 결과를 알려주는 문장",
            sentencePattern = "It turned out to be + 상태 (알고 보니 ~였다)",
            patternSummary = "처음에 걱정하거나 생각했던 것과 달리 '막상 해보니 훨씬 쉬웠다!'라고 결과를 말해주는 표현이에요.",
            easySummary = "💡 『막상 해보니 내 생각보다 훨씬 쉬웠어요!』라고 안심하며 말하는 문장이에요.",
            easyFormula = "『알고 보니 ~였어요(It turned out to be) 🎁』 ➔ 『훨씬 더 쉬운(much easier) 😊』 ➔ 『내 생각보다(than I expected) 💭』",
            coreSkeleton = "🎁 It turned out to be  ➔  😊 much easier",
            skeletonExplanation = "핵심은 'It turned out to be easier(알고 보니 더 쉬웠다!)'예요.",
            nativeMindset = "💡 **[초등학생도 아는 영어 순서]**\n우리말은 '생각했던 것보다 쉬웠어'라고 하지만, 영어는 **'알고 보니 훨씬 쉬웠어!(It turned out to be much easier)'**라고 결론부터 먼저 말하고 나서 **'내 생각보다(than I expected)'**를 뒤에 붙여요!",
            speakingCheatKey = "🗝️ 『It turned out to be + [어땠는지]』 ➔ 알고 보니 [~]였어요!",
            legoBlocks = listOf(
                LegoBlock("1단계: 알고 보니", "🎁", "It turned out to be", "알고 보니 ~이었어요", "red"),
                LegoBlock("2단계: 어땠어?", "😊", "much easier", "훨씬 더 쉬웠어요", "purple"),
                LegoBlock("3단계: 무엇보다?", "💭", "than I expected.", "내가 생각했던 것보다요!", "yellow")
            ),
            chunks = listOf(
                SentenceChunk(
                    chunk = "It turned out to be",
                    role = "핵심 표현 (주어+구동사)",
                    meaning = "알고 보니 ~이었어요 (막상 해보니 ~로 밝혀졌어요)",
                    explanation = "상자 뚜껑을 열어보니 이런 결과였다는 뜻이에요.",
                    easyRole = "🎁 1단계: 알고 보니",
                    wordTips = listOf(WordTip("turn out", "밝혀지다 / 알고 보니 ~이다", "숙어", "선물 상자를 열어 결과를 확인하는 느낌!"))
                ),
                SentenceChunk(
                    chunk = "much easier",
                    role = "상태 설명 (비교급)",
                    meaning = "훨씬 더 쉬웠어요",
                    explanation = "easier(더 쉬운) 앞에 much를 붙여 '훨씬 더!'라고 강조했어요.",
                    easyRole = "😊 2단계: 어땠어?",
                    wordTips = listOf(
                        WordTip("much", "훨씬", "부사", "'더 쉬운'을 10배 강조해주는 말!"),
                        WordTip("easier", "더 쉬운", "형용사", "easy(쉬운) ➔ easier(더 쉬운)")
                    )
                ),
                SentenceChunk(
                    chunk = "than I expected.",
                    role = "비교 대상",
                    meaning = "내가 예상했던 것보다요",
                    explanation = "than(~보다) 뒤에 내가 생각했던 기준을 덧붙였어요.",
                    easyRole = "💭 3단계: 무엇보다?",
                    wordTips = listOf(
                        WordTip("than", "~보다", "접속사", "두 가지를 비교할 때 쓰는 저울 단어!"),
                        WordTip("expected", "예상했다", "동사(과거)", "미리 머릿속으로 생각했다는 뜻")
                    )
                )
            ),
            points = listOf(
                GrammarPoint(
                    title = "'turn out'은 무슨 뜻인가요?",
                    explanation = "어떤 일의 결과가 마침내 드러날 때 '알고 보니 ~이다'라는 뜻으로 씁니다.",
                    easyExplanation = "마술 모자에서 토끼가 뿅! 하고 나오는 것처럼, **'막상 결과를 열어보니 ~였어!'**라고 말할 때 `It turned out to be ~`를 써요. 🎩🐇",
                    whyUsed = "걱정했던 것보다 결과가 좋아서 기쁜 마음을 표현하려고 썼어요.",
                    targetPhrase = "turned out to be",
                    category = "초등필수숙어"
                ),
                GrammarPoint(
                    title = "'더 쉬운(easier)' 앞에 왜 'very' 대신 'much'를 썼나요?",
                    explanation = "비교급(더 ~한) 앞에서는 very 대신 much, even, a lot 등을 써서 '훨씬'이라는 뜻을 나타냅니다.",
                    easyExplanation = "`easy(쉬운)` 앞에는 `very easy(매우 쉬운)`를 쓰지만, **`easier(더 쉬운)`처럼 비교하는 말 앞에는 `much`를 붙여서 '훨씬 더 쉬운!'**이라고 말해요! ⭐",
                    whyUsed = "'조금 쉬운' 게 아니라 '훨씬 쉬웠다'고 강조하기 위해서예요.",
                    targetPhrase = "much easier",
                    category = "쉬운문법비결"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "It turned out to be [ 어땠는지 ]!",
                    patternMeaning = "알고 보니 [ ~ ]였어요!",
                    variations = listOf(
                        PatternVariation("It turned out to be really fun!", "막상 해보니 정말 재미있었어요!", "really fun"),
                        PatternVariation("It turned out to be a great idea!", "알고 보니 정말 좋은 생각이었어요!", "a great idea"),
                        PatternVariation("It turned out to be true!", "알고 보니 진짜 사실이었어요!", "true")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "'than I expected'는 언제 쓰나요?",
                    answer = "'내 생각보다 / 내가 예상했던 것보다'라는 뜻이에요! 음식 맛이 생각보다 맛있을 때도 'better than I expected!'라고 바로 쓸 수 있어요.",
                    iconEmoji = "🍯"
                )
            ),
            koreanContrastTip = "💡 영어는 '결과(알고 보니 훨씬 쉬웠어!)'를 먼저 말하고, '비교 기준(내 생각보다)'을 맨 뒤에 붙입니다!",
            englishOrderFlow = "알고 보니 ~였어요 ➔ 훨씬 더 쉬웠어요 ➔ 내 생각보다",
            koreanOrderFlow = "내가 생각했던 것보다 ➔ 알고 보니 훨씬 더 쉬웠어요"
        ),

        // 7. We need to come up with a creative solution right away.
        "come up with a creative solution" to SentenceGrammar(
            sentenceType = "해야 할 일을 말하는 문장",
            sentencePattern = "We need to + 행동 (우리는 ~해야 해요)",
            patternSummary = "'아이디어를 떠올리다(come up with)'를 사용해 지금 바로 좋은 해결책을 생각해보자고 말하는 문장이에요.",
            easySummary = "💡 『우리 지금 당장 기발한 해결책을 생각해내야 해요!』라는 뜻이에요.",
            easyFormula = "『우리는 해야 해요(We need to) 👤』 ➔ 『생각해내다(come up with) 💡』 ➔ 『창의적인 해결책을(a creative solution) 🎯』 ➔ 『지금 당장(right away) ⏰』",
            coreSkeleton = "👤 We need to come up with  ➔  🎯 a creative solution",
            skeletonExplanation = "핵심은 '우리가 해결책을 떠올려야 한다!'는 내용이에요.",
            nativeMindset = "💡 **[초등학생도 아는 영어 순서]**\n**'누가(We) ➔ 해야 해(need to) ➔ 떠올리다(come up with) ➔ 무엇을(해결책을) ➔ 언제(지금 당장)'** 순서대로 차근차근 블록을 이어 붙였어요!",
            speakingCheatKey = "🗝️ 『come up with + [아이디어/답]』 ➔ [아이디어/답]을 번뜩 생각해내다!",
            legoBlocks = listOf(
                LegoBlock("1단계: 누가+해야 해", "👤", "We need to", "우리는 ~해야 해요", "blue"),
                LegoBlock("2단계: 무슨 행동?", "💡", "come up with", "번뜩 생각해내다", "red"),
                LegoBlock("3단계: 무엇을?", "🎯", "a creative solution", "창의적인 해결책을", "green"),
                LegoBlock("4단계: 언제?", "⏰", "right away.", "지금 당장 바로!", "yellow")
            ),
            chunks = listOf(
                SentenceChunk(
                    chunk = "We need to",
                    role = "주어 + 조동사구",
                    meaning = "우리는 ~할 필요가 있어요 (~해야 해요)",
                    explanation = "우리가 꼭 해야 하는 일을 말할 때 써요.",
                    easyRole = "👤 1단계: 누가?",
                    wordTips = listOf(WordTip("need to", "~해야 한다", "필수표현", "꼭 필요한 행동을 말할 때!"))
                ),
                SentenceChunk(
                    chunk = "come up with",
                    role = "핵심 구동사 (동사)",
                    meaning = "(아이디어·해결책을) 생각해내다, 떠올리다",
                    explanation = "머릿속에서 좋은 생각이 퐁! 하고 떠오르는 모습이에요.",
                    easyRole = "💡 2단계: 뭐해야 해?",
                    wordTips = listOf(WordTip("come up with", "생각해내다", "구동사", "머릿속 전구가 반짝! 켜지는 모습 💡"))
                ),
                SentenceChunk(
                    chunk = "a creative solution",
                    role = "목적어 (대상)",
                    meaning = "창의적인(기발한) 해결책을",
                    explanation = "우리가 생각해내야 할 대상이에요.",
                    easyRole = "🎯 3단계: 무엇을?",
                    wordTips = listOf(
                        WordTip("creative", "창의적인/기발한", "형용사", "남들과 다른 새로운 생각!"),
                        WordTip("solution", "해결책/정답", "명사", "문제를 풀어주는 열쇠")
                    )
                ),
                SentenceChunk(
                    chunk = "right away.",
                    role = "시간 표현",
                    meaning = "지금 당장, 즉시",
                    explanation = "미루지 않고 바로 지금이라는 뜻이에요.",
                    easyRole = "⏰ 4단계: 언제?",
                    wordTips = listOf(WordTip("right away", "지금 당장/즉시", "숙어", "1초도 망설이지 않고 바로!"))
                )
            ),
            points = listOf(
                GrammarPoint(
                    title = "'come up with'는 왜 '생각해내다'라는 뜻이 되나요?",
                    explanation = "물속 깊은 곳에서 수면 위로(up) 무언가를 가지고(with) 올라오다(come)라는 그림에서 나온 표현입니다.",
                    easyExplanation = "잠수부가 바닷속에서 보물을 가지고(with) 물 위로 쏙 올라오는(come up) 모습을 상상해 보세요! 🤿\n머릿속 깊은 곳에서 **좋은 아이디어를 건져 올릴 때 `come up with`**라고 말해요!",
                    whyUsed = "단순히 생각하는(think) 것을 넘어 '멋진 답을 찾아내다'라는 느낌을 주려고 썼어요.",
                    targetPhrase = "come up with",
                    category = "초등필수숙어"
                ),
                GrammarPoint(
                    title = "'right away'는 무슨 뜻인가요?",
                    explanation = "바로 즉시(immediately, right now)라는 뜻의 일상 회화 필수 표현입니다.",
                    easyExplanation = "**'지금 바로! 당장!'**이라는 뜻이에요. 엄마가 '방 정리해!' 하실 때 **'I'll do it right away!(지금 바로 할게요!)'**라고 대답하면 칭찬받는 표현이랍니다! 😄",
                    whyUsed = "시간을 지체하지 않고 바로 해결책을 찾자고 강조하기 위해 썼어요.",
                    targetPhrase = "right away",
                    category = "알짜회화표현"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "We need to come up with [ 좋은 생각 ]!",
                    patternMeaning = "우리는 [ 좋은 생각 ]을 떠올려야 해요!",
                    variations = listOf(
                        PatternVariation("We need to come up with a good plan.", "우리는 좋은 계획을 생각해내야 해요.", "a good plan"),
                        PatternVariation("Can you come up with a new idea?", "새로운 아이디어를 떠올려 볼 수 있니?", "a new idea"),
                        PatternVariation("I came up with a great answer!", "내가 멋진 정답을 생각해냈어!", "a great answer")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "'need'와 'need to'는 어떻게 다른가요?",
                    answer = "'I need water(나는 물이 필요해)'처럼 물건 앞에는 need만 쓰고, '공부하다/생각하다'처럼 행동(동사)을 붙일 때는 징검다리 'to'를 넣어서 'need to + 행동'으로 써요!",
                    iconEmoji = "🌉"
                )
            ),
            koreanContrastTip = "💡 한국어는 '지금 당장'을 문장 앞쪽에 말하지만, 영어는 시간 표현(right away)을 문장 맨 끝에 깔끔하게 붙여요!",
            englishOrderFlow = "우리는 해야 해요 ➔ 생각해내야 해요 ➔ 창의적인 해결책을 ➔ 지금 당장",
            koreanOrderFlow = "우리는 지금 당장 ➔ 창의적인 해결책을 ➔ 생각해내야 해요"
        ),

        // 8. I finally figured out how to solve this tricky problem.
        "figured out how to solve this tricky problem" to SentenceGrammar(
            sentenceType = "문제 해결의 기쁨을 말하는 문장",
            sentencePattern = "주어 + 구동사(figured out) + how to 동사 (~하는 방법)",
            patternSummary = "'드디어 알아냈다(finally figured out)'와 '해결하는 방법(how to solve)'을 연결한 알짜 문장이에요.",
            easySummary = "💡 『드디어 이 까다로운 문제를 푸는 방법을 알아냈어요!』라고 기뻐하는 말이에요.",
            easyFormula = "『나는(I) 👤』 ➔ 『드디어 알아냈어요(finally figured out) 💡』 ➔ 『푸는 방법을(how to solve) 🔑』 ➔ 『이 까다로운 문제를(this tricky problem) 🎯』",
            coreSkeleton = "👤 I  ➔  💡 figured out  ➔  🔑 how to solve it",
            skeletonExplanation = "핵심 뼈대는 '내가(I) 알아냈다(figured out) 푸는 방법을(how to solve)!'이에요.",
            nativeMindset = "💡 **[초등학생도 아는 영어 순서]**\n1️⃣ **누가?** `I (나는)`\n2️⃣ **뭐했어?** `finally figured out (드디어 알아냈어!)`\n3️⃣ **무엇을?** `how to solve (어떻게 푸는지 방법을)`\n4️⃣ **어떤 걸?** `this tricky problem (이 까다로운 문제를)`\n앞에서부터 궁금증을 하나씩 풀어주듯 순서대로 말하면 돼요!",
            speakingCheatKey = "🗝️ 『I figured out how to + [행동]!』 ➔ 나 어떻게 [행동]하는지 방법 알아냈어!",
            legoBlocks = listOf(
                LegoBlock("1단계: 누가?", "👤", "I", "나는", "blue"),
                LegoBlock("2단계: 뭐했어?", "💡", "finally figured out", "드디어 알아냈어요!", "red"),
                LegoBlock("3단계: 무엇을?", "🔑", "how to solve", "어떻게 푸는지(해결 방법을)", "green"),
                LegoBlock("4단계: 어떤 문제?", "🧩", "this tricky problem.", "이 까다로운 문제를요!", "purple")
            ),
            chunks = listOf(
                SentenceChunk(
                    chunk = "I",
                    role = "주어 (주인공)",
                    meaning = "나는 (제가)",
                    explanation = "이 문장의 주인공인 '나'예요.",
                    easyRole = "👤 1단계: 누가?",
                    wordTips = listOf(WordTip("I", "나, 내가", "대명사", "문장의 주인공!"))
                ),
                SentenceChunk(
                    chunk = "finally figured out",
                    role = "부사 + 구동사 (행동)",
                    meaning = "드디어(마침내) 알아냈어요!",
                    explanation = "오래 고민하다가 마침내 답을 찾아냈다는 뜻이에요.",
                    easyRole = "💡 2단계: 뭐했어?",
                    wordTips = listOf(
                        WordTip("finally", "드디어, 마침내", "부사", "오래 기다리던 끝에 드디어!"),
                        WordTip("figure out", "알아내다, 이해하다", "구동사", "곰곰이 생각해서 답을 찾아내다!")
                    )
                ),
                SentenceChunk(
                    chunk = "how to solve",
                    role = "목적어구 (방법)",
                    meaning = "어떻게 푸는지 (해결하는 방법을)",
                    explanation = "how to + 동사원형 = '~하는 방법'이라는 뜻이에요.",
                    easyRole = "🔑 3단계: 무엇을?",
                    wordTips = listOf(
                        WordTip("how to", "~하는 방법", "핵심공식", "how to + 행동 = 그 행동 하는 법!"),
                        WordTip("solve", "풀다, 해결하다", "동사", "수학 문제나 퀴즈를 풀다!")
                    )
                ),
                SentenceChunk(
                    chunk = "this tricky problem.",
                    role = "solve의 대상",
                    meaning = "이 까다로운(만만치 않은) 문제를",
                    explanation = "풀어야 할 문제가 어떤 문제인지 설명해 줘요.",
                    easyRole = "🧩 4단계: 어떤 문제?",
                    wordTips = listOf(
                        WordTip("tricky", "까다로운, 헷갈리는", "형용사", "속임수(trick)가 있는 것처럼 쉽지 않은!"),
                        WordTip("problem", "문제", "명사", "해결해야 할 문제나 숙제")
                    )
                )
            ),
            points = listOf(
                GrammarPoint(
                    title = "'figure out'은 언제 쓰는 말인가요?",
                    explanation = "모르거나 복잡한 것을 생각해서 '이해하다, 알아내다, 풀다'라는 뜻으로 쓰는 원어민 1순위 표현입니다.",
                    easyExplanation = "어려운 퍼즐이나 수수께끼를 보면서 곰곰이 생각하다가 **'유레카! 아하, 어떻게 하는지 알겠다!'** 하고 답을 찾아냈을 때 **`figure out`**을 써요! 🧩✨",
                    whyUsed = "어려운 문제를 스스로 고민해서 해결법을 찾아냈다는 기쁨을 표현하려고 썼어요.",
                    targetPhrase = "figured out",
                    category = "초등필수숙어"
                ),
                GrammarPoint(
                    title = "'how to + 동사' (~하는 방법) 마법 공식!",
                    explanation = "의문사 how 뒤에 to부정사를 붙이면 '어떻게 ~할지, ~하는 방법'이라는 하나의 명사 덩어리가 됩니다.",
                    easyExplanation = "`how(어떻게)` 뒤에 `to + 행동`만 붙이면 **'~하는 방법'**이 돼요! 초등학생도 3초면 만들 수 있어요:\n\n• **how to swim** ➔ 수영하는 방법 🏊\n• **how to make** ➔ 만드는 방법 🛠️\n• **how to solve** ➔ 문제를 푸는 방법 ✏️",
                    whyUsed = "'문제를 푸는 방법'을 간단하고 명확하게 표현하기 위해 썼어요.",
                    targetPhrase = "how to solve",
                    category = "3초마법공식"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "I figured out how to [ 행동 ]!",
                    patternMeaning = "나는 [ 행동 ]하는 방법을 알아냈어요!",
                    variations = listOf(
                        PatternVariation("I figured out how to use this app!", "이 앱을 사용하는 방법을 알아냈어요!", "use this app"),
                        PatternVariation("I figured out how to make pancakes!", "팬케이크 만드는 법을 알아냈어요!", "make pancakes"),
                        PatternVariation("We figured out how to fix it!", "우리는 그걸 고치는 방법을 알아냈어요!", "fix it")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "'tricky'는 'difficult(어려운)'랑 어떻게 다른가요?",
                    answer = "'difficult'는 그냥 어려운 거라면, 'tricky'는 마술 속임수(trick)처럼 '은근히 헷갈리고 까다로운, 요령이 필요한'이라는 재미있는 뜻이에요!",
                    iconEmoji = "🎩"
                )
            ),
            koreanContrastTip = "💡 우리말은 '이 까다로운 문제를 해결하는 방법을 드디어 알아냈어요'라고 거꾸로 말하지만, 영어는 '나는 ➔ 드디어 알아냈어요 ➔ 푸는 방법을 ➔ 이 까다로운 문제를' 순서로 말해요!",
            englishOrderFlow = "나는(I) ➔ 드디어 알아냈어요(finally figured out) ➔ 푸는 방법을(how to solve) ➔ 이 까다로운 문제를(this tricky problem)",
            koreanOrderFlow = "이 까다로운 문제를 ➔ 해결하는 방법을 ➔ 드디어 알아냈어요"
        ),

        // 9. I'm really looking forward to meeting you in person.
        "looking forward to meeting you" to SentenceGrammar(
            sentenceType = "설레는 기대감을 전하는 문장",
            sentencePattern = "look forward to + 동사-ing (~하기를 손꼽아 기대하다)",
            patternSummary = "누군가를 직접 만나게 될 날을 설레는 마음으로 기다릴 때 쓰는 따뜻한 표현이에요.",
            easySummary = "💡 『당신을 실제로 직접 만나게 될 날을 정말 손꼽아 기다리고 있어요!』라는 뜻이에요.",
            easyFormula = "『나는 정말 기대 중이에요(I'm really looking forward to) 💓』 ➔ 『당신을 만나는 것을(meeting you) 🤝』 ➔ 『직접 실제로(in person) ✨』",
            coreSkeleton = "💓 I'm looking forward to  ➔  🤝 meeting you",
            skeletonExplanation = "핵심은 '당신을 만나는 것이 정말 기대된다!'는 반가운 인사예요.",
            nativeMindset = "💡 **[초등학생도 아는 영어 순서]**\n소풍 전날 밤처럼 설레는 마음으로 **'나 엄청 기대하고 있어!(I'm really looking forward to)'**를 먼저 말하고, **'무엇을 기대하는지(meeting you in person)'**를 뒤에 붙여요!",
            speakingCheatKey = "🗝️ 『I'm looking forward to + [명사/동사-ing]』 ➔ [~]가 정말 기대돼요!",
            legoBlocks = listOf(
                LegoBlock("1단계: 누가+마음", "💓", "I'm really looking forward to", "나는 정말 손꼽아 기대하고 있어요", "red"),
                LegoBlock("2단계: 무엇을?", "🤝", "meeting you", "당신을 만나는 것을", "green"),
                LegoBlock("3단계: 어떻게?", "✨", "in person.", "화면이 아닌 실제로 직접!", "yellow")
            ),
            chunks = listOf(
                SentenceChunk(
                    chunk = "I'm really looking forward to",
                    role = "주어 + 진행형 구동사",
                    meaning = "나는 정말 목을 빼고 손꼽아 기다리고 있어요",
                    explanation = "앞쪽(forward)을 바라보며(looking) 설레는 마음으로 기다리는 모습이에요.",
                    easyRole = "💓 1단계: 내 마음은?",
                    wordTips = listOf(
                        WordTip("look forward to", "~를 손꼽아 기대하다", "구동사", "소풍날을 기다리듯 앞(forward)을 쳐다보는 모습!"),
                        WordTip("really", "정말로, 진짜", "부사", "기대되는 마음을 가득 담아 강조!")
                    )
                ),
                SentenceChunk(
                    chunk = "meeting you",
                    role = "전치사 to의 대상 (동명사)",
                    meaning = "당신을 만나는 것을",
                    explanation = "여기서 to는 방향 화살표(전치사)라서 뒤에 동명사 meeting(-ing)이 왔어요.",
                    easyRole = "🤝 2단계: 무엇을?",
                    wordTips = listOf(WordTip("meeting", "만나는 것", "동명사", "meet(만나다) + ing(~하는 것)"))
                ),
                SentenceChunk(
                    chunk = "in person.",
                    role = "방법 수식어",
                    meaning = "직접, 실제로 얼굴을 맞대고",
                    explanation = "전화나 문자가 아니라 실제로 직접 만나는 것을 뜻해요.",
                    easyRole = "✨ 3단계: 어떻게?",
                    wordTips = listOf(WordTip("in person", "직접, 실제로", "필수표현", "전화·온라인이 아니라 진짜 사람 대 사람으로!"))
                )
            ),
            points = listOf(
                GrammarPoint(
                    title = "왜 'to meet'이 아니라 'to meeting(-ing)'일까요?",
                    explanation = "look forward to의 to는 전치사(~를 향해)이므로 뒤에 명사나 동명사(-ing)가 와야 합니다.",
                    easyExplanation = "학교 시험에도 단골로 나오는 초특급 비결이에요! ⭐\n`look forward to`에서 `to`는 `'~쪽을 향해서'`라는 방향 화살표예요. 화살표 끝에는 이름표(명사)가 와야 해서, `meet(만나다)`에 **`-ing` 옷을 입혀 `meeting(만나는 것)`**으로 써야 해요!",
                    whyUsed = "'만나는 그 순간'을 손꼽아 기다린다는 뜻으로 쓰였어요.",
                    targetPhrase = "looking forward to meeting",
                    category = "별표다섯개문법"
                ),
                GrammarPoint(
                    title = "'in person'은 무슨 뜻인가요?",
                    explanation = "온라인이나 전화 통화가 아닌, 실제로 만나서(직접, 실물로)라는 뜻입니다.",
                    easyExplanation = "영상통화나 채팅으로만 보다가 **'실제로 직접 얼굴 보고 만나서!'**라고 할 때 **`in person`**이라고 해요! 유명한 연예인을 실물로 봤을 때도 *'I saw him in person!'*이라고 한답니다. 🤩",
                    whyUsed = "직접 얼굴을 보고 만나는 설렘을 전하기 위해 썼어요.",
                    targetPhrase = "in person",
                    category = "알짜회화표현"
                )
            ),
            patternPractices = listOf(
                PatternPractice(
                    template = "I'm looking forward to [ 기대되는 일 ]!",
                    patternMeaning = "나는 [ ~ ]가 정말 기대돼요!",
                    variations = listOf(
                        PatternVariation("I'm looking forward to the weekend!", "주말이 정말 기다려져요!", "the weekend"),
                        PatternVariation("I'm looking forward to seeing you again!", "당신을 다시 만나게 될 날이 기대돼요!", "seeing you again"),
                        PatternVariation("I'm looking forward to our trip!", "우리의 여행이 정말 기대돼요!", "our trip")
                    )
                )
            ),
            beginnerFaqs = listOf(
                BeginnerFaq(
                    question = "'I'm'은 무엇의 줄임말인가요?",
                    answer = "'I am(나는 ~이다)'을 빠르게 말하기 위해 합친 줄임말이에요! 지금 내 마음이 한창 설레는 중이라 'I am looking ~' 진행형을 썼답니다.",
                    iconEmoji = "😊"
                )
            ),
            koreanContrastTip = "💡 영어에서는 '기대하고 있어요(looking forward to)'를 먼저 말하고, 무엇을 기대하는지(meeting you in person)를 뒤에 붙여요!",
            englishOrderFlow = "나는 정말 기대 중이에요 ➔ 당신을 만나는 것을 ➔ 직접 실제로",
            koreanOrderFlow = "당신을 직접 만나게 되기를 ➔ 정말 기대하고 있어요"
        )
    )
}
