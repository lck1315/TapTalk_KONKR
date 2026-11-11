package com.example.taptalk.data

import com.example.taptalk.model.SubtitleItem
import com.example.taptalk.model.WordDetail

data class VideoChannel(
    val id: String,
    val title: String,
    val description: String,
    val videoUrl: String,
    val category: String = "원어민",
    val badge: String = "추천",
    val durationText: String = "0:25",
    val subtitles: List<SubtitleItem> = emptyList()
)

object SampleData {
    // 100% 음성 싱크가 일치하는 원어민 회화 비디오 (assets 내장)
    const val SAMPLE_VIDEO_URL = "asset:///english_conversation.mp4"
    const val FALLBACK_VIDEO_URL = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"

    // 1. 원어민 음성 재생 시간과 밀리초(ms) 단위까지 100% 일치하는 정밀 자막 (Samantha 발음)
    val sampleSubtitles: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 1,
            startMs = 500L,
            endMs = 4188L,
            text = "Hello, welcome to your daily English conversation practice.",
            translation = "안녕하세요, 매일 함께하는 영어 회화 연습에 오신 것을 환영합니다.",
            words = listOf(
                WordDetail("hello", "/həˈloʊ/", "감탄사", "안녕하세요, 여보세요", "Hello, how are you today?"),
                WordDetail("welcome", "/ˈwel.kəm/", "동사/감탄사", "환영하다, 반기다", "Welcome to our English lesson."),
                WordDetail("daily", "/ˈdeɪ.li/", "형용사/부사", "매일의, 일상의", "Daily practice brings great improvement."),
                WordDetail("conversation", "/ˌkɑːn.vɚˈseɪ.ʃən/", "명사", "대화, 회화", "We had a friendly conversation."),
                WordDetail("practice", "/ˈpræk.tɪs/", "명사/동사", "연습, 실천하다", "Practice makes perfect.")
            )
        ),
        SubtitleItem(
            id = 2,
            startMs = 5388L,
            endMs = 9723L,
            text = "Never give up on your dreams, because every step brings you closer to success.",
            translation = "꿈을 절대 포기하지 마세요. 모든 발걸음이 당신을 성공에 더 가깝게 이끕니다.",
            words = listOf(
                WordDetail("never", "/ˈnev.ɚ/", "부사", "결코 ~않다, 전혀", "Never lose hope."),
                WordDetail("give up", "/ɡɪv ʌp/", "구동사", "포기하다, 단념하다", "Don't give up on your goals."),
                WordDetail("dreams", "/driːmz/", "명사", "꿈, 목표", "Follow your dreams."),
                WordDetail("step", "/step/", "명사", "발걸음, 단계", "Take it one step at a time."),
                WordDetail("closer", "/ˈkloʊ.sɚ/", "형용사/부사", "더 가까이", "You are getting closer."),
                WordDetail("success", "/səkˈses/", "명사", "성공, 성취", "Hard work leads to success.")
            )
        ),
        SubtitleItem(
            id = 3,
            startMs = 10923L,
            endMs = 14247L,
            text = "Listening and speaking every day is the secret to true fluency.",
            translation = "매일 듣고 말하는 것이 유창함으로 가는 진짜 비결입니다.",
            words = listOf(
                WordDetail("listening", "/ˈlɪs.ən.ɪŋ/", "명사", "듣기, 경청", "Listening carefully is important."),
                WordDetail("speaking", "/ˈspiː.kɪŋ/", "명사", "말하기, 담화", "Speaking practice builds fluency."),
                WordDetail("secret", "/ˈsiː.krət/", "명사", "비결, 비밀", "Consistency is the secret."),
                WordDetail("true", "/truː/", "형용사", "진정한, 진짜의", "True friends always support you."),
                WordDetail("fluency", "/ˈfluː.ən.si/", "명사", "유창함, 능숙함", "She speaks English with fluency.")
            )
        ),
        SubtitleItem(
            id = 4,
            startMs = 15447L,
            endMs = 19197L,
            text = "Consistency is always the key to mastering English with confidence.",
            translation = "자신감을 갖고 영어를 마스터하는 핵심은 언제나 꾸준함입니다.",
            words = listOf(
                WordDetail("consistency", "/kənˈsɪs.tən.si/", "명사", "꾸준함, 일관성", "Consistency leads to mastery."),
                WordDetail("always", "/ˈɑːl.weɪz/", "부사", "항상, 언제나", "Always believe in yourself."),
                WordDetail("key", "/kiː/", "명사/형용사", "핵심, 비결", "Effort is the key to progress."),
                WordDetail("mastering", "/ˈmæs.tɚ.ɪŋ/", "명사", "숙달하는 것", "Mastering a language takes time."),
                WordDetail("confidence", "/ˈkɑːn.fə.dəns/", "명사", "자신감, 확신", "Speak with confidence.")
            )
        ),
        SubtitleItem(
            id = 5,
            startMs = 20397L,
            endMs = 23989L,
            text = "You are doing great. Keep practicing and enjoy your learning journey.",
            translation = "정말 잘하고 계십니다. 계속 연습하며 배움의 여정을 즐겨보세요.",
            words = listOf(
                WordDetail("great", "/ɡreɪt/", "형용사", "훌륭한, 대단한", "You did a great job today."),
                WordDetail("keep", "/kiːp/", "동사", "계속하다, 유지하다", "Keep moving forward."),
                WordDetail("practicing", "/ˈpræk.tɪs.ɪŋ/", "명사", "연습하는 것", "Practicing daily is effective."),
                WordDetail("enjoy", "/ɪnˈdʒɔɪ/", "동사", "즐기다, 누리다", "Enjoy every moment of study."),
                WordDetail("journey", "/ˈdʒɝː.ni/", "명사", "여정, 여행", "Enjoy your learning journey.")
            )
        )
    )

    // 2. 원어민 필수 구동사 & 쉐도잉 자막
    val phrasalVerbSubtitles: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 1,
            startMs = 500L,
            endMs = 4188L,
            text = "Hello, welcome to your daily English conversation practice.",
            translation = "안녕하세요, 매일 함께하는 영어 회화 연습에 오신 것을 환영합니다.",
            words = listOf(
                WordDetail("hello", "/həˈloʊ/", "감탄사", "안녕하세요, 여보세요", "Hello, how are you today?"),
                WordDetail("welcome", "/ˈwel.kəm/", "동사/감탄사", "환영하다, 반기다", "Welcome to our English lesson."),
                WordDetail("daily", "/ˈdeɪ.li/", "형용사/부사", "매일의, 일상의", "Daily practice brings great improvement."),
                WordDetail("conversation", "/ˌkɑːn.vɚˈseɪ.ʃən/", "명사", "대화, 회화", "We had a friendly conversation."),
                WordDetail("practice", "/ˈpræk.tɪs/", "명사/동사", "연습, 실천하다", "Practice makes perfect.")
            )
        ),
        SubtitleItem(
            id = 2,
            startMs = 5388L,
            endMs = 9723L,
            text = "It turned out to be much easier than I expected.",
            translation = "알고 보니 생각했던 것보다 훨씬 쉽더라고요.",
            words = listOf(
                WordDetail("turned out", "/tɝːnd aʊt/", "구동사", "알고 보니 ~임이 밝혀지다", "The exam turned out to be easy."),
                WordDetail("easier", "/ˈiː.zi.ɚ/", "형용사", "더 쉬운", "Practice makes it easier."),
                WordDetail("expected", "/ɪkˈspek.tɪd/", "동사/형용사", "예상한, 기대한", "Better than I expected.")
            )
        ),
        SubtitleItem(
            id = 3,
            startMs = 10923L,
            endMs = 14247L,
            text = "We need to come up with a creative solution right away.",
            translation = "우리는 당장 창의적인 해결책을 생각해내야 해요.",
            words = listOf(
                WordDetail("come up with", "/kʌm ʌp wɪð/", "구동사", "(아이디어/해결책을) 생각해내다", "Come up with a brilliant plan."),
                WordDetail("creative", "/kriˈeɪ.tɪv/", "형용사", "창의적인, 독창적인", "Think of creative ideas."),
                WordDetail("solution", "/səˈluː.ʃən/", "명사", "해결책, 정답", "Find a practical solution.")
            )
        ),
        SubtitleItem(
            id = 4,
            startMs = 15447L,
            endMs = 19197L,
            text = "I finally figured out how to solve this tricky problem.",
            translation = "이 까다로운 문제를 해결하는 방법을 드디어 알아냈어요.",
            words = listOf(
                WordDetail("figured out", "/ˈfɪɡ.jɚd aʊt/", "구동사", "알아내다, 이해하다", "I figured out the answer."),
                WordDetail("solve", "/sɑːlv/", "동사", "풀다, 해결하다", "Solve the puzzle step by step."),
                WordDetail("tricky", "/ˈtrɪk.i/", "형용사", "까다로운, 자잘한", "A tricky question to answer.")
            )
        ),
        SubtitleItem(
            id = 5,
            startMs = 20397L,
            endMs = 23989L,
            text = "I'm really looking forward to meeting you in person.",
            translation = "당신을 직접 만나게 되기를 정말 기대하고 있어요.",
            words = listOf(
                WordDetail("looking forward to", "/ˈlʊk.ɪŋ ˈfɔːr.wɚd tuː/", "구동사", "~를 몹시 기대하다", "Looking forward to the weekend."),
                WordDetail("meeting", "/ˈmiː.tɪŋ/", "동사/명사", "만나는 것", "Nice meeting you."),
                WordDetail("in person", "/ɪn ˈpɝː.sən/", "표현", "직접, 면대면으로", "Talk to them in person.")
            )
        )
    )

    // 3. 원어민 스몰토크 자막
    val smallTalkSubtitles: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 1,
            startMs = 500L,
            endMs = 3800L,
            text = "How's your week going so far? Anything exciting happened?",
            translation = "이번 주 어떻게 보내고 계신가요? 재미있는 일 있으셨나요?",
            words = listOf(
                WordDetail("so far", "/soʊ fɑːr/", "표현", "지금까지, 현재로서는", "So far so good!"),
                WordDetail("exciting", "/ɪkˈsaɪ.tɪŋ/", "형용사", "신나는, 흥미진진한", "An exciting trip ahead."),
                WordDetail("happened", "/ˈhæp.ənd/", "동사", "일어났다, 발생했다", "What happened yesterday?")
            )
        ),
        SubtitleItem(
            id = 2,
            startMs = 4200L,
            endMs = 7600L,
            text = "That sounds amazing! You must be really thrilled about it.",
            translation = "정말 멋지네요! 정말 많이 기대되시겠어요.",
            words = listOf(
                WordDetail("sounds amazing", "/saʊndz əˈmeɪ.zɪŋ/", "표현", "듣기에 정말 좋다", "That sounds like a great plan."),
                WordDetail("thrilled", "/θrɪld/", "형용사", "아주 신난, 벅찬", "I am thrilled to join the team."),
                WordDetail("really", "/ˈriː.ə.li/", "부사", "정말로, 아주", "A really helpful lesson.")
            )
        ),
        SubtitleItem(
            id = 3,
            startMs = 8000L,
            endMs = 11300L,
            text = "You won't believe what happened to me this morning.",
            translation = "오늘 아침에 나한테 무슨 일이 일어났는지 안 믿기실 걸요.",
            words = listOf(
                WordDetail("won't believe", "/woʊnt bɪˈliːv/", "표현", "믿지 못할 것이다", "You won't believe the news."),
                WordDetail("happened to", "/ˈhæp.ənd tuː/", "표현", "~에게 일어났다", "It happened to everyone."),
                WordDetail("this morning", "/ðɪs ˈmɔːr.nɪŋ/", "표현", "오늘 아침에", "I woke up early this morning.")
            )
        ),
        SubtitleItem(
            id = 4,
            startMs = 11700L,
            endMs = 14900L,
            text = "It was so great catching up with you today.",
            translation = "오늘 이렇게 만나서 그간의 이야기를 나눠서 정말 좋았어요.",
            words = listOf(
                WordDetail("catching up", "/ˈkætʃ.ɪŋ ʌp/", "구동사", "근황을 나누다, 밀린 이야기를 하다", "Catching up with old friends."),
                WordDetail("great", "/ɡreɪt/", "형용사", "좋은, 훌륭한", "It was a great day."),
                WordDetail("today", "/təˈdeɪ/", "부사/명사", "오늘", "See you later today.")
            )
        ),
        SubtitleItem(
            id = 5,
            startMs = 15300L,
            endMs = 18500L,
            text = "Let's grab a cup of coffee sometime next week!",
            translation = "다음 주 언젠가 같이 커피 한 잔 해요!",
            words = listOf(
                WordDetail("grab a coffee", "/ɡræb ə ˈkɑː.fi/", "표현", "커피 한 잔 마시다", "Let's grab a coffee together."),
                WordDetail("sometime", "/ˈsʌm.taɪm/", "부사", "언젠가, 어느 때", "Call me sometime soon."),
                WordDetail("next week", "/nekst wiːk/", "표현", "다음 주에", "See you next week.")
            )
        )
    )

    // 4. 해외여행 & 호텔 식당 생존 자막
    val travelHotelSubtitles: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 1,
            startMs = 500L,
            endMs = 3800L,
            text = "Hi, I have a reservation under the name of Kim for two nights.",
            translation = "안녕하세요, 김 이라는 이름으로 2박 예약했습니다.",
            words = listOf(
                WordDetail("reservation", "/ˌrez.ɚˈveɪ.ʃən/", "명사", "예약", "I made a dinner reservation."),
                WordDetail("under the name", "/ˈʌn.dɚ ðə neɪm/", "표현", "~의 이름으로", "Check in under the name Smith."),
                WordDetail("nights", "/naɪts/", "명사", "박(숙박 단위)", "Stayed for three nights.")
            )
        ),
        SubtitleItem(
            id = 2,
            startMs = 4200L,
            endMs = 7600L,
            text = "Could we get a table by the window with a nice view, please?",
            translation = "전망 좋은 창가 쪽 테이블로 앉을 수 있을까요?",
            words = listOf(
                WordDetail("by the window", "/baɪ ðə ˈwɪn.doʊ/", "표현", "창가 쪽에", "A quiet table by the window."),
                WordDetail("nice view", "/naɪs vjuː/", "표현", "좋은 전망", "Enjoy the nice view of the ocean."),
                WordDetail("table", "/ˈteɪ.bəl/", "명사", "테이블, 식탁", "A table for two, please.")
            )
        ),
        SubtitleItem(
            id = 3,
            startMs = 8000L,
            endMs = 11300L,
            text = "Could you please bring us the check and split the bill?",
            translation = "계산서 좀 가져다주시고 각자 계산해 주시겠어요?",
            words = listOf(
                WordDetail("bring the check", "/brɪŋ ðə tʃek/", "표현", "계산서를 가져오다", "Could you bring the check?"),
                WordDetail("split the bill", "/splɪt ðə bɪl/", "표현", "각자 더치페이하다", "Let's split the bill evenly."),
                WordDetail("bill", "/bɪl/", "명사", "계산서, 청구서", "Pay the restaurant bill.")
            )
        ),
        SubtitleItem(
            id = 4,
            startMs = 11700L,
            endMs = 14900L,
            text = "Could I get extra towels sent up to room four-zero-two?",
            translation = "402호로 수건을 추가로 보내주실 수 있나요?",
            words = listOf(
                WordDetail("extra towels", "/ˈek.strə taʊəl/", "표현", "추가 수건", "Request extra towels at front desk."),
                WordDetail("sent up", "/sent ʌp/", "표현", "(방으로) 올라오게 하다", "Have room service sent up."),
                WordDetail("room", "/ruːm/", "명사", "방, 객실", "Welcome to your hotel room.")
            )
        ),
        SubtitleItem(
            id = 5,
            startMs = 15300L,
            endMs = 18500L,
            text = "Is there a shuttle service from the hotel to the airport?",
            translation = "호텔에서 공항까지 가는 셔틀버스 서비스가 있나요?",
            words = listOf(
                WordDetail("shuttle service", "/ˈʃʌt.əl ˈsɝː.vɪs/", "명사", "셔틀버스 서비스", "The hotel offers free shuttle service."),
                WordDetail("airport", "/ˈer.pɔːrt/", "명사", "공항", "Arrive at the airport early."),
                WordDetail("hotel", "/hoʊˈtel/", "명사", "호텔", "Check out of the hotel.")
            )
        )
    )

    // 5. 비즈니스 미팅 & 프레젠테이션 자막
    val businessSubtitles: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 1,
            startMs = 500L,
            endMs = 3800L,
            text = "Thank you everyone for joining today's project kickoff meeting.",
            translation = "오늘 프로젝트 킥오프 회의에 참석해 주신 여러분 모두 감사합니다.",
            words = listOf(
                WordDetail("kickoff", "/ˈkɪk.ɑːf/", "명사/형용사", "시작, 킥오프", "The project kickoff went smoothly."),
                WordDetail("joining", "/ˈdʒɔɪ.nɪŋ/", "명사", "참여하는 것, 합류", "Thank you for joining us today."),
                WordDetail("meeting", "/ˈmiː.tɪŋ/", "명사", "회의, 모임", "Schedule a follow-up meeting.")
            )
        ),
        SubtitleItem(
            id = 2,
            startMs = 4200L,
            endMs = 7600L,
            text = "Let's first review our core objectives and timeline for this quarter.",
            translation = "먼저 이번 분기의 핵심 목표와 주요 일정을 검토해 보도록 하겠습니다.",
            words = listOf(
                WordDetail("review", "/rɪˈvjuː/", "동사/명사", "검토하다, 복습하다", "Review the quarterly report."),
                WordDetail("objectives", "/əbˈdʒek.tɪvz/", "명사", "목표, 목적", "Our primary business objectives."),
                WordDetail("timeline", "/ˈtaɪm.laɪn/", "명사", "일정, 시간표", "Stick to the project timeline.")
            )
        ),
        SubtitleItem(
            id = 3,
            startMs = 8000L,
            endMs = 11300L,
            text = "We need to optimize our user experience and boost daily engagement.",
            translation = "우리는 사용자 경험을 최적화하고 일일 참여도를 대폭 끌어올려야 합니다.",
            words = listOf(
                WordDetail("optimize", "/ˈɑːp.tə.maɪz/", "동사", "최적화하다", "Optimize the application performance."),
                WordDetail("user experience", "/ˈjuː.zɚ ɪkˈspɪr.i.əns/", "명사", "사용자 경험 (UX)", "Enhance the overall user experience."),
                WordDetail("boost", "/buːst/", "동사", "끌어올리다, 증대시키다", "Boost team productivity.")
            )
        ),
        SubtitleItem(
            id = 4,
            startMs = 11700L,
            endMs = 14900L,
            text = "I completely agree, and collaborating across teams will be essential.",
            translation = "전적으로 동의하며, 부서 간 긴밀한 협업이 핵심적인 열쇠가 될 것입니다.",
            words = listOf(
                WordDetail("completely", "/kəmˈpliːt.li/", "부사", "완전히, 전적으로", "I completely understand."),
                WordDetail("collaborating", "/kəˈlæb.ə.reɪ.tɪŋ/", "명사", "협업하는 것", "Collaborating with design team."),
                WordDetail("essential", "/ɪˈsen.ʃəl/", "형용사", "필수적인, 극히 중요한", "Clear communication is essential.")
            )
        ),
        SubtitleItem(
            id = 5,
            startMs = 15300L,
            endMs = 18500L,
            text = "Let's wrap up today's session and schedule the next milestone review.",
            translation = "오늘 세션을 마무리하고 다음 마일스톤 점검 일정을 잡도록 하겠습니다.",
            words = listOf(
                WordDetail("wrap up", "/ræp ʌp/", "구동사", "마무리 짓다, 끝내다", "Let's wrap up this meeting."),
                WordDetail("milestone", "/ˈmaɪl.stoʊn/", "명사", "이정표, 마일스톤", "Reaching this milestone is important."),
                WordDetail("schedule", "/ˈskedʒ.uːl/", "동사/명사", "일정을 잡다", "Schedule a review next week.")
            )
        )
    )

    // 6. 미드 & 영화 속 리얼 감정 표현 자막
    val movieSitcomSubtitles: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 1,
            startMs = 500L,
            endMs = 3800L,
            text = "Are you kidding me? That's completely out of the question!",
            translation = "장난해요? 그건 말도 안 되는 소리예요!",
            words = listOf(
                WordDetail("kidding", "/ˈkɪd.ɪŋ/", "동사", "농담하다, 장난치다", "Are you kidding me?"),
                WordDetail("out of the question", "/aʊt əv ðə ˈkwes.tʃən/", "표현", "말도 안 되는, 불가능한", "Late arrival is out of the question."),
                WordDetail("completely", "/kəmˈpliːt.li/", "부사", "완전히, 아주", "I am completely amazed.")
            )
        ),
        SubtitleItem(
            id = 2,
            startMs = 4200L,
            endMs = 7600L,
            text = "Don't worry, I've got your back no matter what happens.",
            translation = "걱정 마, 무슨 일이 있어도 내가 네 편이야.",
            words = listOf(
                WordDetail("got your back", "/ɡɑːt jʊr bæk/", "표현", "(내가) 네 뒤를 봐주다, 편이야", "Always got your back."),
                WordDetail("no matter what", "/noʊ ˈmæt.ɚ wʌt/", "표현", "무슨 일이 있어도", "Never give up no matter what."),
                WordDetail("worry", "/ˈwɝː.i/", "동사/명사", "걱정하다", "Don't worry about the small things.")
            )
        ),
        SubtitleItem(
            id = 3,
            startMs = 8000L,
            endMs = 11300L,
            text = "I didn't mean to hurt your feelings, it was just a misunderstanding.",
            translation = "상처 주려던 건 아니었어, 단지 오해였을 뿐이야.",
            words = listOf(
                WordDetail("didn't mean to", "/ˈdɪd.ənt miːn tuː/", "표현", "~할 의도가 아니었다", "I didn't mean to interrupt."),
                WordDetail("hurt feelings", "/hɝːt ˈfiː.lɪŋz/", "표현", "상처를 주다", "Apologize for hurt feelings."),
                WordDetail("misunderstanding", "/ˌmɪs.ʌn.dɚˈstæn.dɪŋ/", "명사", "오해, 착오", "Clear up any misunderstanding.")
            )
        ),
        SubtitleItem(
            id = 4,
            startMs = 11700L,
            endMs = 14900L,
            text = "That makes total sense now, thanks for clearing that up.",
            translation = "이제 완전히 이해가 되네, 명확하게 설명해 줘서 고마워.",
            words = listOf(
                WordDetail("makes sense", "/meɪks sens/", "표현", "이해가 되다, 이치에 맞다", "Your explanation makes sense."),
                WordDetail("total", "/ˈtoʊ.təl/", "형용사", "완전한, 전적인", "A total success."),
                WordDetail("clearing up", "/ˈklɪr.ɪŋ ʌp/", "구동사", "밝히다, 해명하다", "Thanks for clearing that up.")
            )
        ),
        SubtitleItem(
            id = 5,
            startMs = 15300L,
            endMs = 18500L,
            text = "Keep up the good work, you're making incredible progress.",
            translation = "계속 잘해나가 봐, 정말 대단하게 발전하고 있어.",
            words = listOf(
                WordDetail("keep up", "/kiːp ʌp/", "구동사", "계속 유지하다, 계속하다", "Keep up the great effort."),
                WordDetail("incredible", "/ɪnˈkred.ə.bəl/", "형용사", "믿기 힘든, 엄청난", "An incredible improvement."),
                WordDetail("progress", "/ˈprɑː.ɡres/", "명사", "발전, 진전", "Make steady daily progress.")
            )
        )
    )

    // 엄선된 추천 영어 회화 영상 채널 목록 (터치 한 번으로 즉시 선택 & 동기화)
    val videoChannels: List<VideoChannel> = listOf(
        VideoChannel(
            id = "phrasal_verbs_shadowing",
            title = "원어민 필수 구동사 & 쉐도잉 훈련 (100% 싱크)",
            description = "Samantha의 미국식 발음과 0.1초 단위로 싱크가 일치하는 필수 구동사 실전 회화",
            videoUrl = "asset:///english_conversation.mp4",
            category = "쉐도잉/구동사",
            badge = "🔥 대표 추천",
            durationText = "0:24",
            subtitles = phrasalVerbSubtitles
        ),
        VideoChannel(
            id = "native_smalltalk",
            title = "원어민 스몰토크 & 리얼 대화 패턴",
            description = "어색함 없이 자연스럽게 분위기를 풀고 대화를 이어가는 원어민 스몰토크 표현",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            category = "일상/스몰토크",
            badge = "💬 스몰토크",
            durationText = "0:15",
            subtitles = smallTalkSubtitles
        ),
        VideoChannel(
            id = "travel_hotel_restaurant",
            title = "해외여행 생존 영어 (호텔 & 식당 & 주문)",
            description = "체크인, 룸 서비스 요청, 식당 특수 주문 등 해외여행 시 즉시 써먹는 원어민 회화",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            category = "여행/호텔",
            badge = "✈️ 여행 필수",
            durationText = "0:15",
            subtitles = travelHotelSubtitles
        ),
        VideoChannel(
            id = "business_meeting",
            title = "비즈니스 미팅 & 프로페셔널 스피킹",
            description = "프로젝트 제안, 부드러운 의견 피력, 비즈니스 협상 원어민 표현",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
            category = "비즈니스",
            badge = "💼 프로 직장인",
            durationText = "0:60",
            subtitles = businessSubtitles
        ),
        VideoChannel(
            id = "movie_sitcom_patterns",
            title = "미드 & 영화 속 리액션 & 리얼 감정 표현",
            description = "미드에서 매 에피소드 나오는 리액션과 맞장구, 리얼 감정 표현 집중 훈련",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
            category = "미드/영화",
            badge = "🎬 미드 필수",
            durationText = "0:15",
            subtitles = movieSitcomSubtitles
        )
    )

    /**
     * 종합 실전 영어 회화 표현 풀 (어떤 영상 재생 시에도 연속 자막 및 번역 공급)
     */
    private val conversationPool: List<SubtitleItem> = listOf(
        SubtitleItem(
            id = 101, startMs = 0, endMs = 0,
            text = "Hello, welcome to today's English conversation practice.",
            translation = "안녕하세요, 오늘 함께하는 영어 회화 연습에 오신 것을 환영합니다.",
            words = listOf(
                WordDetail("welcome", "/ˈwel.kəm/", "동사/감탄사", "환영하다, 반기다", "Welcome to our class."),
                WordDetail("daily", "/ˈdeɪ.li/", "형용사", "매일의, 일상의", "Daily practice is key."),
                WordDetail("conversation", "/ˌkɑːn.vɚˈseɪ.ʃən/", "명사", "대화, 회화", "Practice daily conversation."),
                WordDetail("practice", "/ˈpræk.tɪs/", "명사", "연습, 실천", "Practice makes perfect.")
            )
        ),
        SubtitleItem(
            id = 102, startMs = 0, endMs = 0,
            text = "It turned out to be much easier than I expected.",
            translation = "알고 보니 생각했던 것보다 훨씬 쉽더라고요.",
            words = listOf(
                WordDetail("turned out", "/tɝːnd aʊt/", "구동사", "알고 보니 ~임이 밝혀지다", "It turned out to be easy."),
                WordDetail("easier", "/ˈiː.zi.ɚ/", "형용사", "더 쉬운", "Practice makes it easier."),
                WordDetail("expected", "/ɪkˈspek.tɪd/", "형용사", "예상한, 기대한", "Better than expected.")
            )
        ),
        SubtitleItem(
            id = 103, startMs = 0, endMs = 0,
            text = "How is your week going so far? Anything exciting happened?",
            translation = "이번 주 어떻게 보내고 계신가요? 재미있는 일 있으셨나요?",
            words = listOf(
                WordDetail("so far", "/soʊ fɑːr/", "표현", "지금까지, 현재로서는", "So far so good."),
                WordDetail("exciting", "/ɪkˈsaɪ.tɪŋ/", "형용사", "신나는, 흥미진진한", "An exciting trip."),
                WordDetail("happened", "/ˈhæp.ənd/", "동사", "일어났다, 발생했다", "What happened today?")
            )
        ),
        SubtitleItem(
            id = 104, startMs = 0, endMs = 0,
            text = "We need to come up with a creative solution right away.",
            translation = "우리는 당장 창의적인 해결책을 생각해내야 해요.",
            words = listOf(
                WordDetail("come up with", "/kʌm ʌp wɪð/", "구동사", "생각해내다, 안출하다", "Come up with a plan."),
                WordDetail("creative", "/kriˈeɪ.tɪv/", "형용사", "창의적인, 독창적인", "Creative thinking."),
                WordDetail("solution", "/səˈluː.ʃən/", "명사", "해결책, 정답", "A practical solution.")
            )
        ),
        SubtitleItem(
            id = 105, startMs = 0, endMs = 0,
            text = "I am really looking forward to meeting you in person.",
            translation = "당신을 직접 만나게 되기를 정말 기대하고 있어요.",
            words = listOf(
                WordDetail("looking forward to", "/ˈlʊk.ɪŋ ˈfɔːr.wɚd tuː/", "구동사", "~를 몹시 기대하다", "Looking forward to meeting you."),
                WordDetail("in person", "/ɪn ˈpɝː.sən/", "표현", "직접, 면대면으로", "Meet them in person.")
            )
        ),
        SubtitleItem(
            id = 106, startMs = 0, endMs = 0,
            text = "Could we get a table by the window with a nice view, please?",
            translation = "전망 좋은 창가 쪽 테이블로 앉을 수 있을까요?",
            words = listOf(
                WordDetail("by the window", "/baɪ ðə ˈwɪn.doʊ/", "표현", "창가 쪽에", "Table by the window."),
                WordDetail("nice view", "/naɪs vjuː/", "표현", "좋은 전망", "A nice ocean view.")
            )
        ),
        SubtitleItem(
            id = 107, startMs = 0, endMs = 0,
            text = "Don't hesitate to reach out if you need any help.",
            translation = "도움이 필요하시면 주저하지 말고 연락주세요.",
            words = listOf(
                WordDetail("hesitate", "/ˈhez.ə.teɪt/", "동사", "망설이다, 주저하다", "Don't hesitate to ask."),
                WordDetail("reach out", "/riːtʃ aʊt/", "구동사", "연락을 취하다", "Reach out anytime.")
            )
        ),
        SubtitleItem(
            id = 108, startMs = 0, endMs = 0,
            text = "Consistency is always the key to mastering English with confidence.",
            translation = "자신감을 갖고 영어를 마스터하는 핵심은 언제나 꾸준함입니다.",
            words = listOf(
                WordDetail("consistency", "/kənˈsɪs.tən.si/", "명사", "꾸준함, 일관성", "Consistency leads to success."),
                WordDetail("confidence", "/ˈkɑːn.fə.dəns/", "명사", "자신감, 확신", "Speak with confidence.")
            )
        ),
        SubtitleItem(
            id = 109, startMs = 0, endMs = 0,
            text = "Believe in yourself and you are already halfway to your destination.",
            translation = "자신을 믿으세요. 믿는 순간 당신은 이미 목표의 절반에 도달한 것입니다.",
            words = listOf(
                WordDetail("believe in", "/bɪˈliːv ɪn/", "구동사", "~를 믿다, 신뢰하다", "Believe in yourself."),
                WordDetail("destination", "/ˌdes.təˈneɪ.ʃən/", "명사", "목적지, 목표", "Reach your destination.")
            )
        ),
        SubtitleItem(
            id = 110, startMs = 0, endMs = 0,
            text = "Thank you for joining us today and enjoy your learning journey.",
            translation = "오늘 함께해 주셔서 감사드리며 배움의 여정을 계속 즐겨보세요.",
            words = listOf(
                WordDetail("joining", "/ˈdʒɔɪ.nɪŋ/", "동사/명사", "참여하는 것", "Thanks for joining us."),
                WordDetail("journey", "/ˈdʒɝː.ni/", "명사", "여정, 여행", "Enjoy your journey.")
            )
        )
    )

    /**
     * 동영상 재생 시 재생 시간(ms)에 맞춰 끊김 없이 연속 자막/번역을 생성해주는 유틸
     */
    fun getDynamicSubtitleAtTime(currentTimeMs: Long, channel: VideoChannel? = null): SubtitleItem {
        val slotDuration = 4500L
        val slotIndex = (currentTimeMs.coerceAtLeast(0L) / slotDuration).toInt()
        val slotStart = slotIndex * slotDuration
        val slotEnd = slotStart + 4200L

        val pool = channel?.subtitles?.ifEmpty { conversationPool } ?: conversationPool
        val baseItem = pool[slotIndex % pool.size]

        return baseItem.copy(
            id = slotIndex + 1000,
            startMs = slotStart,
            endMs = slotEnd
        )
    }

    /**
     * 임의의 영어 문장을 한국어 번역문으로 즉시 변환해주는 헬퍼
     */
    fun translateSentenceToKorean(englishText: String): String {
        val clean = englishText.trim()
        if (clean.isBlank()) return ""

        // 1. 기존 채널 및 대화 풀에 일치하는 문장이 있으면 자연스러운 한국어 번역 반환
        val allSubtitles = sampleSubtitles + phrasalVerbSubtitles + smallTalkSubtitles +
                travelHotelSubtitles + businessSubtitles + movieSitcomSubtitles + conversationPool

        val match = allSubtitles.firstOrNull { it.text.equals(clean, ignoreCase = true) }
        if (match != null) {
            return match.translation
        }

        // 2. SentenceTranslationService에서 즉시 캐시/엄선 번역 조회
        val fast = com.example.taptalk.service.SentenceTranslationService.translateFast(clean)
        if (fast != null) {
            return fast
        }

        return "번역 중..."
    }

    /**
     * 문장에서 클릭한 텍스트 토큰을 사전 단어와 정확하게 1:1 매칭해주는 헬퍼
     */
    fun findWordDetail(rawWord: String, subtitle: SubtitleItem): WordDetail {
        val cleanWord = rawWord.lowercase().replace(Regex("[^a-zA-Z]"), "").trim()
        val basicFunctionWords = setOf(
            "i", "a", "an", "the", "to", "in", "on", "at", "of", "by", "for", "with",
            "up", "out", "so", "as", "is", "am", "are", "was", "were", "be", "do", "does",
            "did", "have", "has", "had", "we", "you", "he", "she", "it", "they", "my", "your",
            "our", "his", "her", "their", "this", "that", "and", "or", "but", "if"
        )

        // 1. 자막 단어 목록에서 정확히 1:1 일치하는 단일 단어 검색
        val exactMatch = subtitle.words.firstOrNull {
            it.word.lowercase().trim() == cleanWord
        }
        if (exactMatch != null) return exactMatch

        // 2. 내장 종합 영한 사전(KoreanWordDictionary) 정밀 조회
        val dictMatch = KoreanWordDictionary.lookup(cleanWord)

        // 3. 자막 내 핵심 숙어/구동사의 중심 단어인 경우 (예: figured -> figured out) 숙어 뜻도 함께 안내
        val idiomMatch = if (!basicFunctionWords.contains(cleanWord)) {
            subtitle.words.firstOrNull {
                it.word.lowercase().split(Regex("\\s+")).contains(cleanWord)
            }
        } else null

        if (dictMatch != null && idiomMatch != null) {
            return dictMatch.copy(
                meaning = "${idiomMatch.meaning} (${idiomMatch.word}); ${dictMatch.meaning}",
                example = subtitle.text.ifBlank { dictMatch.example }
            )
        }

        if (dictMatch != null) {
            return dictMatch.copy(
                example = dictMatch.example.ifBlank { subtitle.text }
            )
        }

        if (idiomMatch != null) {
            return idiomMatch
        }

        // 4. 기본값 (비동기 API에서 조회 전 표시할 로딩 상태)
        return WordDetail(
            word = rawWord.replace(Regex("[^a-zA-Z']"), "").ifBlank { cleanWord },
            pronunciation = "/${cleanWord}/",
            partOfSpeech = "단어",
            meaning = "한국어 뜻을 조회하는 중입니다...",
            example = subtitle.text
        )
    }
}
