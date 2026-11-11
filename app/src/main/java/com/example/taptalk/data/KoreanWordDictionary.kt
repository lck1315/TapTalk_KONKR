package com.example.taptalk.data

import com.example.taptalk.model.WordDetail
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 오프라인 상태에서도 100% 정확한 한국어 뜻을 제공하는 종합 영한 사전 데이터베이스
 */
object KoreanWordDictionary {

    private val dictionary: Map<String, WordDetail> = mapOf(
        // 인칭 대명사 및 지시대명사
        "i" to WordDetail("I", "/aɪ/", "대명사", "나, 저, 내가", "I am studying English."),
        "you" to WordDetail("you", "/juː/", "대명사", "너, 당신, 여러분", "You can do it!"),
        "he" to WordDetail("he", "/hiː/", "대명사", "그, 그 사람", "He is a good friend."),
        "she" to WordDetail("she", "/ʃiː/", "대명사", "그녀, 그 여자", "She speaks English well."),
        "it" to WordDetail("it", "/ɪt/", "대명사", "그것, 저것", "It is very interesting."),
        "we" to WordDetail("we", "/wiː/", "대명사", "우리, 저희", "We are learning together."),
        "they" to WordDetail("they", "/ðeɪ/", "대명사", "그들, 그것들", "They are ready to start."),
        "my" to WordDetail("my", "/maɪ/", "한정사", "나의, 내", "This is my dream."),
        "your" to WordDetail("your", "/jʊr/", "한정사", "너의, 당신의", "Follow your passion."),
        "his" to WordDetail("his", "/hɪz/", "한정사/대명사", "그의, 그의 것", "His answer was correct."),
        "her" to WordDetail("her", "/hɜːr/", "한정사/대명사", "그녀의, 그녀를", "Her pronunciation is clear."),
        "our" to WordDetail("our", "/aʊr/", "한정사", "우리의, 저희의", "Our goal is fluency."),
        "their" to WordDetail("their", "/ðer/", "한정사", "그들의", "Their effort paid off."),
        "me" to WordDetail("me", "/miː/", "대명사", "나를, 나에게", "Give me a moment, please."),
        "him" to WordDetail("him", "/hɪm/", "대명사", "그를, 그에게", "Tell him the news."),
        "us" to WordDetail("us", "/ʌs/", "대명사", "우리를, 우리에게", "Join us for practice."),
        "them" to WordDetail("them", "/ðem/", "대명사", "그들을, 그들에게", "Help them practice."),
        "this" to WordDetail("this", "/ðɪs/", "지시대명사", "이것, 이", "This is a great idea."),
        "that" to WordDetail("that", "/ðæt/", "지시대명사/접속사", "저것, 그, ~라는 것", "That sounds wonderful."),
        "these" to WordDetail("these", "/ðiːz/", "지시대명사", "이것들, 이", "These words are useful."),
        "those" to WordDetail("those", "/ðoʊz/", "지시대명사", "저것들, 저", "Those were the days."),

        // Be동사 및 조동사
        "am" to WordDetail("am", "/æm/", "동사(be)", "~이다, 있다", "I am ready."),
        "is" to WordDetail("is", "/ɪz/", "동사(be)", "~이다, 있다, 존재하다", "Practice is the key."),
        "are" to WordDetail("are", "/ɑːr/", "동사(be)", "~이다, 있다", "You are doing great."),
        "was" to WordDetail("was", "/wʌz/", "동사(be과거)", "~이었다, 있었다", "It was a wonderful lesson."),
        "were" to WordDetail("were", "/wɜːr/", "동사(be과거)", "~이었다, 있었다", "We were very happy."),
        "be" to WordDetail("be", "/biː/", "동사", "~이 되다, 존재하다, 있다", "Be confident."),
        "been" to WordDetail("been", "/bɪn/", "동사(be과거분사)", "~이었다, 있어왔다", "I have been practicing."),
        "can" to WordDetail("can", "/kæn/", "조동사", "~할 수 있다, 해도 된다", "Can I get a coffee, please?"),
        "could" to WordDetail("could", "/kʊd/", "조동사", "~할 수 있었다, ~해주시겠어요", "Could you help me?"),
        "will" to WordDetail("will", "/wɪl/", "조동사/명사", "~할 것이다, 의지", "Success will come to you."),
        "would" to WordDetail("would", "/wʊd/", "조동사", "~하겠다, ~할 텐데, ~하시겠어요", "Would you like some coffee?"),
        "do" to WordDetail("do", "/duː/", "동사/조동사", "하다, 행하다", "Do your best every day."),
        "does" to WordDetail("does", "/dʌz/", "동사/조동사", "하다 (3인칭)", "He does practice daily."),
        "did" to WordDetail("did", "/dɪd/", "동사(do과거)", "했다", "You did a fantastic job."),
        "have" to WordDetail("have", "/hæv/", "동사/조동사", "가지다, 먹다, ~해왔다", "Have a great day!"),
        "has" to WordDetail("has", "/hæz/", "동사", "가지고 있다 (3인칭)", "She has a nice accent."),
        "had" to WordDetail("had", "/hæd/", "동사(have과거)", "가졌다, 먹었다", "I had an iced latte."),
        "may" to WordDetail("may", "/meɪ/", "조동사", "~일지도 모른다, ~해도 좋다", "May I take your order?"),
        "might" to WordDetail("might", "/maɪt/", "조동사", "~일지도 모른다", "It might be helpful."),
        "must" to WordDetail("must", "/mʌst/", "조동사", "~해야만 한다, ~임에 틀림없다", "You must keep practicing."),
        "should" to WordDetail("should", "/ʃʊd/", "조동사", "~해야 한다, ~하는 것이 좋다", "You should take notes."),

        // 전치사 및 접속사
        "to" to WordDetail("to", "/tuː/", "전치사/부정사", "~에게, ~로, ~하기 위해", "Welcome to our class."),
        "for" to WordDetail("for", "/fɔːr/", "전치사", "~을 위해, ~동안, ~에 대해", "Is this order for here?"),
        "in" to WordDetail("in", "/ɪn/", "전치사/부사", "~안에, ~에서, 안으로", "Believe in yourself."),
        "on" to WordDetail("on", "/ɑːn/", "전치사/부사", "~위에, ~에 대해, 켜져 있는", "Never give up on your dreams."),
        "at" to WordDetail("at", "/æt/", "전치사", "~에, ~에서(장소/시간)", "Meet me at the cafe."),
        "with" to WordDetail("with", "/wɪð/", "전치사", "~와 함께, ~을 가지고, ~이 들어간", "Coffee with oat milk, please."),
        "without" to WordDetail("without", "/wɪˈðaʊt/", "전치사", "~없이", "I drink coffee without sugar."),
        "of" to WordDetail("of", "/ʌv/", "전치사", "~의, ~중에서, ~에 대한", "A cup of coffee."),
        "by" to WordDetail("by", "/baɪ/", "전치사/부사", "~에 의해, ~옆에, ~까지", "Step by step."),
        "from" to WordDetail("from", "/frʌm/", "전치사", "~로부터, ~에서", "Where are you from?"),
        "about" to WordDetail("about", "/əˈbaʊt/", "전치사/부사", "~에 대하여, 대략", "What about you?"),
        "and" to WordDetail("and", "/ænd/", "접속사", "그리고, 와/과", "Listening and speaking."),
        "but" to WordDetail("but", "/bʌt/", "접속사", "하지만, 그러나", "Difficult, but rewarding."),
        "or" to WordDetail("or", "/ɔːr/", "접속사", "또는, 아니면", "For here or to go?"),
        "because" to WordDetail("because", "/bɪˈkɔːz/", "접속사", "~때문에, 왜냐하면", "Because every step counts."),
        "if" to WordDetail("if", "/ɪf/", "접속사", "만약 ~라면", "If you practice, you will improve."),
        "as" to WordDetail("as", "/æz/", "접속사/전치사", "~처럼, ~로서, ~할 때", "As you know."),
        "so" to WordDetail("so", "/soʊ/", "부사/접속사", "그래서, 너무, 매우", "Thank you so much."),

        // 의문사 및 기타 기능어
        "what" to WordDetail("what", "/wɑːt/", "의문대명사", "무엇, 무슨", "What would you like?"),
        "where" to WordDetail("where", "/wer/", "의문부사", "어디, 어디에", "Where is the boarding gate?"),
        "when" to WordDetail("when", "/wen/", "의문부사/접속사", "언제, ~할 때", "When does the flight depart?"),
        "why" to WordDetail("why", "/waɪ/", "의문부사", "왜, 어째서", "Why is practice important?"),
        "who" to WordDetail("who", "/huː/", "의문대명사", "누구, 누가", "Who is speaking?"),
        "how" to WordDetail("how", "/haʊ/", "의문부사", "어떻게, 얼마나", "How can I help you?"),
        "a" to WordDetail("a", "/ə/", "관사", "하나의, 어떤 (부정관사)", "A medium iced Americano."),
        "an" to WordDetail("an", "/æn/", "관사", "하나의 (모음 앞)", "An extra espresso shot."),
        "the" to WordDetail("the", "/ðə/", "관사", "그 (정관사)", "The secret to fluency."),
        "all" to WordDetail("all", "/ɔːl/", "형용사/대명사", "모든, 전부", "All your efforts matter."),
        "every" to WordDetail("every", "/ˈev.ri/", "형용사", "모든, 매~", "Every single day."),
        "some" to WordDetail("some", "/sʌm/", "형용사/대명사", "몇몇의, 약간의", "Would you like some tea?"),
        "any" to WordDetail("any", "/ˈen.i/", "형용사/대명사", "어떤, 조금의", "Do you have any questions?"),
        "someone" to WordDetail("someone", "/ˈsʌm.wʌn/", "대명사", "누군가, 어떤 사람", "Someone is calling you."),
        "somebody" to WordDetail("somebody", "/ˈsʌm.bɑː.di/", "대명사", "누군가, 어떤 사람", "Somebody helped me."),
        "anyone" to WordDetail("anyone", "/ˈen.i.wʌn/", "대명사", "누구든지, 아무도", "Does anyone know?"),
        "anybody" to WordDetail("anybody", "/ˈen.i.bɑː.di/", "대명사", "누구든지, 아무도", "Is anybody home?"),
        "everyone" to WordDetail("everyone", "/ˈev.ri.wʌn/", "대명사", "모두, 모든 사람", "Everyone is welcome."),
        "everybody" to WordDetail("everybody", "/ˈev.ri.bɑː.di/", "대명사", "모두, 모든 사람", "Everybody loves it."),
        "something" to WordDetail("something", "/ˈsʌm.θɪŋ/", "대명사", "무언가, 어떤 것", "I found something good."),
        "anything" to WordDetail("anything", "/ˈen.i.θɪŋ/", "대명사", "무엇이든, 아무것도", "Tell me anything."),
        "everything" to WordDetail("everything", "/ˈev.ri.θɪŋ/", "대명사", "모든 것, 전부", "Everything will be fine."),
        "nothing" to WordDetail("nothing", "/ˈnʌθ.ɪŋ/", "대명사", "아무것도 ~아니다", "Nothing is impossible."),
        "no" to WordDetail("no", "/noʊ/", "감탄사/형용사", "아니요, 전혀 없는", "No thanks, I am fine."),
        "not" to WordDetail("not", "/nɑːt/", "부사", "~이 아니다, 않다", "Do not give up."),
        "yeah" to WordDetail("yeah", "/jeə/", "감탄사", "응, 그래, 네 (친근한 대답)", "Yeah, I totally agree."),
        "yes" to WordDetail("yes", "/jes/", "감탄사", "네, 예, 그래요", "Yes, that's right."),
        "yep" to WordDetail("yep", "/jep/", "감탄사", "응, 맞아 (가벼운 긍정)", "Yep, I'm ready."),
        "nope" to WordDetail("nope", "/noʊp/", "감탄사", "아니, 전혀 (가벼운 부정)", "Nope, not yet."),
        "okay" to WordDetail("okay", "/oʊˈkeɪ/", "감탄사/형용사", "좋아, 괜찮은, 알겠어", "Everything will be okay."),
        "ok" to WordDetail("OK", "/oʊˈkeɪ/", "감탄사/형용사", "좋아, 알겠어, 괜찮은", "OK, let's start."),
        "ridiculous" to WordDetail("ridiculous", "/rɪˈdɪk.jə.ləs/", "형용사", "말도 안 되는, 우스꽝스러운", "That's ridiculous!"),
        "weird" to WordDetail("weird", "/wɪrd/", "형용사", "이상한, 기묘한, 엉뚱한", "That feels a little weird."),
        "actually" to WordDetail("actually", "/ˈæk.tʃu.ə.li/", "부사", "사실은, 실제로는", "Actually, I prefer tea."),
        "probably" to WordDetail("probably", "/ˈprɑː.bə.bli/", "부사", "아마도, 십중팔구", "He is probably right."),
        "definitely" to WordDetail("definitely", "/ˈdef.ən.ət.li/", "부사", "분명히, 확실히, 꼭", "I will definitely be there."),
        "totally" to WordDetail("totally", "/ˈtoʊ.t̬əl.i/", "부사", "완전히, 전적으로", "I totally understand."),
        "seriously" to WordDetail("seriously", "/ˈsɪr.i.əs.li/", "부사", "진지하게, 정말로", "Are you seriously going?"),
        "instead" to WordDetail("instead", "/ɪnˈsted/", "부사", "대신에, 그 대신", "Let's walk instead."),
        "department" to WordDetail("department", "/dɪˈpɑːrt.mənt/", "명사", "백화점(department store), 부서", "A big department store."),
        "standing" to WordDetail("standing", "/ˈstæn.dɪŋ/", "동사/형용사", "서 있는, 서 있다 (stand)", "I was standing there."),
        "thumb" to WordDetail("thumb", "/θʌm/", "명사", "엄지손가락", "She found a thumb!"),
        "bucks" to WordDetail("bucks", "/bʌks/", "명사(구어)", "달러(돈을 친근하게 부르는 말)", "Five hundred bucks!"),
        "bank" to WordDetail("bank", "/bæŋk/", "명사", "은행", "The bank gave me money."),
        "cushion" to WordDetail("cushion", "/ˈkʊʃ.ən/", "명사", "쿠션, 방석", "The cushions are the essence."),
        "cushions" to WordDetail("cushions", "/ˈkʊʃ.ənz/", "명사(복수)", "쿠션들, 방석들", "The cushions are the essence."),
        "essence" to WordDetail("essence", "/ˈes.əns/", "명사", "핵심, 본질, 정수", "The essence of the chair."),
        "chair" to WordDetail("chair", "/tʃer/", "명사", "의자", "Sit on the chair."),

        // 1번 추천 회화 채널 단어들
        "hello" to WordDetail("hello", "/həˈloʊ/", "감탄사", "안녕하세요, 여보세요", "Hello, welcome to our class."),
        "welcome" to WordDetail("welcome", "/ˈwel.kəm/", "동사/감탄사", "환영하다, 환영", "Welcome to daily English."),
        "daily" to WordDetail("daily", "/ˈdeɪ.li/", "형용사/부사", "매일의, 날마다의", "Daily practice is crucial."),
        "english" to WordDetail("English", "/ˈɪŋ.ɡlɪʃ/", "명사/형용사", "영어, 영국의", "Learning English is exciting."),
        "conversation" to WordDetail("conversation", "/ˌkɑːn.vɚˈseɪ.ʃən/", "명사", "대화, 회화", "Have a great conversation."),
        "practice" to WordDetail("practice", "/ˈpræk.tɪs/", "명사/동사", "연습, 실천하다", "Practice makes perfect."),
        "never" to WordDetail("never", "/ˈnev.ɚ/", "부사", "결코 ~않다, 전혀", "Never lose faith in yourself."),
        "give" to WordDetail("give", "/ɡɪv/", "동사", "주다, 바치다", "Give it your best shot."),
        "up" to WordDetail("up", "/ʌp/", "부사/전치사", "위로, 완전히 (give up: 포기하다)", "Stand up and try again."),
        "dreams" to WordDetail("dreams", "/driːmz/", "명사(복수)", "꿈, 포부, 목표", "Follow your dreams."),
        "dream" to WordDetail("dream", "/driːm/", "명사/동사", "꿈, 꿈꾸다", "Dare to dream big."),
        "step" to WordDetail("step", "/step/", "명사/동사", "발걸음, 단계, 걷다", "Take the first step today."),
        "brings" to WordDetail("brings", "/brɪŋz/", "동사", "가져오다, 이끌다", "Effort brings good results."),
        "bring" to WordDetail("bring", "/brɪŋ/", "동사", "가져오다, 데려오다", "Bring your notebook."),
        "closer" to WordDetail("closer", "/ˈkloʊ.sɚ/", "형용사/부사", "더 가까운, 더 가까이", "You are getting closer."),
        "close" to WordDetail("close", "/kloʊs/", "형용사/동사", "가까운, 닫다", "We are close friends."),
        "success" to WordDetail("success", "/səkˈses/", "명사", "성공, 성취", "Consistency leads to success."),
        "listening" to WordDetail("listening", "/ˈlɪs.ən.ɪŋ/", "명사", "듣기, 경청", "Listening is half of speaking."),
        "listen" to WordDetail("listen", "/ˈlɪs.ən/", "동사", "듣다, 귀 기울이다", "Listen carefully."),
        "speaking" to WordDetail("speaking", "/ˈspiː.kɪŋ/", "명사", "말하기, 회화", "Speaking practice every day."),
        "speak" to WordDetail("speak", "/spiːk/", "동사", "말하다, 이야기하다", "Speak up confidently."),
        "secret" to WordDetail("secret", "/ˈsiː.krət/", "명사/형용사", "비결, 비밀", "The secret to fluency is habit."),
        "true" to WordDetail("true", "/truː/", "형용사", "진정한, 진실한", "Discover your true potential."),
        "fluency" to WordDetail("fluency", "/ˈfluː.ən.si/", "명사", "유창함, 달변", "Achieve English fluency."),
        "fluent" to WordDetail("fluent", "/ˈfluː.ənt/", "형용사", "유창한, 능숙한", "She is fluent in English."),
        "doing" to WordDetail("doing", "/ˈduː.ɪŋ/", "동사(현재분사)", "하고 있는", "You are doing great!"),
        "great" to WordDetail("great", "/ɡreɪt/", "형용사", "훌륭한, 대단한, 큰", "Great job today!"),
        "keep" to WordDetail("keep", "/kiːp/", "동사", "계속하다, 유지하다", "Keep going forward."),
        "practicing" to WordDetail("practicing", "/ˈpræk.tɪs.ɪŋ/", "동사(현재분사)", "연습하는 것, 실천 중인", "Keep practicing every day."),
        "enjoy" to WordDetail("enjoy", "/ɪnˈdʒɔɪ/", "동사", "즐기다, 누리다", "Enjoy the learning process."),
        "learning" to WordDetail("learning", "/ˈlɝː.nɪŋ/", "명사", "학습, 배움", "Learning is lifelong."),
        "learn" to WordDetail("learn", "/lɝːn/", "동사", "배우다, 익히다", "Learn new expressions daily."),
        "journey" to WordDetail("journey", "/ˈdʒɝː.ni/", "명사", "여정, 여행, 과정", "Enjoy your learning journey."),

        // 2번 카페 & 매장 주문 채널 단어들
        "hi" to WordDetail("hi", "/haɪ/", "감탄사", "안녕, 안녕하세요", "Hi, how can I help you?"),
        "there" to WordDetail("there", "/ðer/", "부사/감탄사", "거기, 저기 (Hi there: 안녕하세요)", "Hi there! Welcome."),
        "get" to WordDetail("get", "/ɡet/", "동사", "받다, 얻다, 주문하다", "Can I get an iced Americano?"),
        "medium" to WordDetail("medium", "/ˈmiː.di.əm/", "형용사/명사", "중간 크기의, 보통의", "A medium latte, please."),
        "iced" to WordDetail("iced", "/aɪst/", "형용사", "얼음을 넣은, 차가운, 아이스", "Iced coffee is so refreshing."),
        "americano" to WordDetail("Americano", "/əˌmer.ɪˈkɑː.noʊ/", "명사", "아메리카노 (에스프레소에 물을 탄 커피)", "One hot Americano, please."),
        "coffee" to WordDetail("coffee", "/ˈkɑː.fi/", "명사", "커피", "I love morning coffee."),
        "oat" to WordDetail("oat", "/oʊt/", "명사", "귀리 (oat milk: 귀리 우유)", "Oat milk tastes creamy."),
        "milk" to WordDetail("milk", "/mɪlk/", "명사", "우유", "Add a splash of milk."),
        "please" to WordDetail("please", "/pliːz/", "부사/감탄사", "부탁합니다, 제발", "Two coffees, please."),
        "sure" to WordDetail("sure", "/ʃʊr/", "형용사/부사", "확신하는, 물론", "Sure thing! Right away."),
        "thing" to WordDetail("thing", "/θɪŋ/", "명사", "것, 물건, 일", "One more thing, please."),
        "like" to WordDetail("like", "/laɪk/", "동사/전치사", "좋아하다, ~처럼, 원하다", "Would you like some water?"),
        "add" to WordDetail("add", "/æd/", "동사", "추가하다, 더하다", "Can you add an extra shot?"),
        "extra" to WordDetail("extra", "/ˈek.strə/", "형용사/부사", "추가의, 여분의", "Extra napkins, please."),
        "espresso" to WordDetail("espresso", "/eˈspres.oʊ/", "명사", "에스프레소 (진한 커피 원액)", "A double espresso."),
        "shot" to WordDetail("shot", "/ʃɑːt/", "명사", "샷(커피 추출 단위), 한 잔", "Add one shot of vanilla."),
        "thanks" to WordDetail("thanks", "/θæŋks/", "감탄사/명사", "감사합니다, 고마워요", "Thanks for your help!"),
        "reusable" to WordDetail("reusable", "/ˌriːˈjuː.zə.bəl/", "형용사", "재사용할 수 있는, 다회용의", "Use a reusable cup."),
        "personal" to WordDetail("personal", "/ˈpɝː.sən.əl/", "형용사", "개인의, 사적인", "My personal tumbler."),
        "tumbler" to WordDetail("tumbler", "/ˈtʌm.blɚ/", "명사", "텀블러, 보온병, 잔", "Fill my tumbler, please."),
        "certainly" to WordDetail("certainly", "/ˈsɝː.tən.li/", "부사", "물론입니다, 확실히", "Certainly, I will prepare that."),
        "order" to WordDetail("order", "/ˈɔːr.dɚ/", "명사/동사", "주문, 순서, 주문하다", "Take your order."),
        "here" to WordDetail("here", "/hɪr/", "부사", "여기, 이곳에 (for here: 매장 식사용)", "Is this for here?"),
        "go" to WordDetail("go", "/ɡoʊ/", "동사", "가다, 진행하다 (to go: 포장)", "To go, please."),
        "today" to WordDetail("today", "/təˈdeɪ/", "명사/부사", "오늘, 요즈음", "How are you today?"),

        // 명언 및 유튜브 쇼츠 채널 단어들
        "believe" to WordDetail("believe", "/bɪˈliːv/", "동사", "믿다, 신뢰하다", "Believe in your dreams."),
        "yourself" to WordDetail("yourself", "/jʊrˈself/", "대명사", "너 자신, 당신 스스로", "Trust in yourself."),
        "already" to WordDetail("already", "/ɑːlˈred.i/", "부사", "이미, 벌써", "You are already halfway there."),
        "halfway" to WordDetail("halfway", "/ˌhæfˈweɪ/", "부사/형용사", "중간에, 절반쯤", "We are halfway done."),
        "start" to WordDetail("start", "/stɑːrt/", "동사/명사", "시작하다, 출발", "Start where you are."),
        "use" to WordDetail("use", "/juːz/", "동사/명사", "사용하다, 이용", "Use what you have."),

        // 필수 구동사 & 쉐도잉 채널 단어들
        "finally" to WordDetail("finally", "/ˈfaɪ.nəl.i/", "부사", "마침내, 드디어, 결국", "I finally figured out the answer."),
        "figured" to WordDetail("figured", "/ˈfɪɡ.jɚd/", "동사(과거)", "알아냈다 (figure out: 풀다, 이해하다)", "I finally figured out how to solve it."),
        "figure" to WordDetail("figure", "/ˈfɪɡ.jɚ/", "동사/명사", "생각하다, 알아내다 (figure out: 해결하다)", "Let's figure out the best way."),
        "out" to WordDetail("out", "/aʊt/", "부사/전치사", "밖으로, 완전히 (figure out: 알아내다 / turn out: 밝혀지다)", "It turned out to be easy."),
        "solve" to WordDetail("solve", "/sɑːlv/", "동사", "(문제·퍼즐을) 풀다, 해결하다", "How can we solve this problem?"),
        "tricky" to WordDetail("tricky", "/ˈtrɪk.i/", "형용사", "까다로운, 만만치 않은, 헷갈리는", "This is a tricky question."),
        "problem" to WordDetail("problem", "/ˈprɑː.bləm/", "명사", "문제, 골칫거리", "No problem at all!"),
        "turned" to WordDetail("turned", "/tɝːnd/", "동사(과거)", "바뀌었다, 밝혀졌다 (turn out: 알고 보니 ~이다)", "It turned out to be much easier."),
        "turn" to WordDetail("turn", "/tɝːn/", "동사/명사", "돌다, 바꾸다, 차례", "It is your turn now."),
        "much" to WordDetail("much", "/mʌtʃ/", "부사/형용사", "훨씬(비교급 강조), 많은", "It is much easier than before."),
        "easier" to WordDetail("easier", "/ˈiː.zi.ɚ/", "형용사(비교급)", "더 쉬운, 한결 수월한", "Practice makes it easier."),
        "easy" to WordDetail("easy", "/ˈiː.zi/", "형용사", "쉬운, 편안한", "This game is very easy."),
        "than" to WordDetail("than", "/ðæn/", "접속사/전치사", "~보다 (비교할 때 쓰는 말)", "Better late than never."),
        "expected" to WordDetail("expected", "/ɪkˈspek.tɪd/", "동사(과거)/형용사", "예상했다, 기대했던", "It was better than I expected."),
        "expect" to WordDetail("expect", "/ɪkˈspekt/", "동사", "예상하다, 기대하다", "I expect good news."),
        "need" to WordDetail("need", "/niːd/", "동사/명사", "필요로 하다, ~해야 한다 (need to)", "We need to work together."),
        "come" to WordDetail("come", "/kʌm/", "동사", "오다 (come up with: 아이디어를 떠올리다)", "Come up with a good idea."),
        "creative" to WordDetail("creative", "/kriˈeɪ.tɪv/", "형용사", "창의적인, 기발한", "She has a creative mind."),
        "solution" to WordDetail("solution", "/səˈluː.ʃən/", "명사", "해결책, 정답", "We found a great solution."),
        "right" to WordDetail("right", "/raɪt/", "부사/형용사", "바로, 즉시 (right away: 당장), 맞는", "I will do it right away."),
        "away" to WordDetail("away", "/əˈweɪ/", "부사", "떨어져, 곧바로 (right away: 즉시, 당장)", "Let's start right away."),
        "really" to WordDetail("really", "/ˈriː.ə.li/", "부사", "정말로, 진짜로, 아주", "I am really happy today."),
        "looking" to WordDetail("looking", "/ˈlʊk.ɪŋ/", "동사(분사)", "보고 있는 (look forward to: ~를 기대하다)", "I'm looking forward to the trip."),
        "look" to WordDetail("look", "/lʊk/", "동사/명사", "보다, ~해 보이다", "Look at the screen."),
        "forward" to WordDetail("forward", "/ˈfɔːr.wɚd/", "부사", "앞으로 (look forward to: 손꼽아 기다리다)", "Looking forward to seeing you."),
        "meeting" to WordDetail("meeting", "/ˈmiː.tɪŋ/", "명사/동명사", "만나는 것, 만남, 회의", "Nice meeting you!"),
        "meet" to WordDetail("meet", "/miːt/", "동사", "만나다", "Nice to meet you."),
        "person" to WordDetail("person", "/ˈpɝː.sən/", "명사", "사람 (in person: 직접, 실제로 만나서)", "I want to meet you in person."),

        // 스몰토크 & 여행 & 비즈니스 & 미드 채널 핵심 단어들
        "week" to WordDetail("week", "/wiːk/", "명사", "일주일, 주", "Have a great week!"),
        "going" to WordDetail("going", "/ˈɡoʊ.ɪŋ/", "동사(분사)", "가고 있는, 진행되는", "How is your week going?"),
        "far" to WordDetail("far", "/fɑːr/", "부사/형용사", "멀리 (so far: 지금까지)", "So far, everything is good."),
        "anything" to WordDetail("anything", "/ˈen.i.θɪŋ/", "대명사", "무엇이든, 어떤 것", "Did anything exciting happen?"),
        "exciting" to WordDetail("exciting", "/ɪkˈsaɪ.tɪŋ/", "형용사", "신나는, 흥미진진한", "That is an exciting story!"),
        "happened" to WordDetail("happened", "/ˈhæp.ənd/", "동사(과거)", "일어났다, 생겼다", "What happened to you?"),
        "happen" to WordDetail("happen", "/ˈhæp.ən/", "동사", "(일이) 일어나다, 발생하다", "Good things will happen."),
        "sounds" to WordDetail("sounds", "/saʊndz/", "동사", "~처럼 들리다, ~인 것 같다", "That sounds amazing!"),
        "sound" to WordDetail("sound", "/saʊnd/", "동사/명사", "소리가 나다, ~처럼 들리다", "That sounds like fun."),
        "amazing" to WordDetail("amazing", "/əˈmeɪ.zɪŋ/", "형용사", "놀라운, 정말 멋진, 굉장한", "You did an amazing job!"),
        "thrilled" to WordDetail("thrilled", "/θrɪld/", "형용사", "너무 신난, 가슴 벅찬, 기쁜", "I am thrilled to hear that."),
        "morning" to WordDetail("morning", "/ˈmɔːr.nɪŋ/", "명사", "아침, 오전", "Good morning!"),
        "catching" to WordDetail("catching", "/ˈkætʃ.ɪŋ/", "동명사", "잡기 (catch up with: 밀린 안부를 나누다)", "Great catching up with you."),
        "grab" to WordDetail("grab", "/ɡræb/", "동사", "잡다, (음식·커피를) 간단히 먹다", "Let's grab a cup of coffee."),
        "cup" to WordDetail("cup", "/kʌp/", "명사", "컵, 한 잔", "A cup of hot tea."),
        "sometime" to WordDetail("sometime", "/ˈsʌm.taɪm/", "부사", "언젠가, 다음에 시간 날 때", "Let's meet sometime next week."),
        "next" to WordDetail("next", "/nekst/", "형용사/부사", "다음의, 다음번", "See you next time!"),
        "reservation" to WordDetail("reservation", "/ˌrez.ɚˈveɪ.ʃən/", "명사", "(호텔·식당) 예약", "I have a reservation."),
        "under" to WordDetail("under", "/ˈʌn.dɚ/", "전치사", "~아래에, (이름·규칙)하에", "Under the name of Kim."),
        "name" to WordDetail("name", "/neɪm/", "명사", "이름, 성함", "What is your name?"),
        "two" to WordDetail("two", "/tuː/", "수사", "둘, 2", "A table for two, please."),
        "nights" to WordDetail("nights", "/naɪts/", "명사(복수)", "밤, 숙박 일수(박)", "For two nights (2박 동안)."),
        "table" to WordDetail("table", "/ˈteɪ.bəl/", "명사", "식탁, 테이블", "Could we get a table?"),
        "window" to WordDetail("window", "/ˈwɪn.doʊ/", "명사", "창문 (by the window: 창가 쪽에)", "A seat by the window."),
        "nice" to WordDetail("nice", "/naɪs/", "형용사", "좋은, 멋진, 친절한", "Have a nice day!"),
        "view" to WordDetail("view", "/vjuː/", "명사", "전망, 경치, 시야", "A room with a nice view."),
        "check" to WordDetail("check", "/tʃek/", "명사/동사", "계산서, 확인하다", "Could you bring us the check?"),
        "split" to WordDetail("split", "/splɪt/", "동사", "나누다 (split the bill: 더치페이하다)", "Let's split the bill."),
        "bill" to WordDetail("bill", "/bɪl/", "명사", "계산서, 청구서, 지폐", "Can I have the bill, please?"),
        "towels" to WordDetail("towels", "/ˈtaʊ.əlz/", "명사(복수)", "수건들", "Could I get some extra towels?"),
        "sent" to WordDetail("sent", "/sent/", "동사(과거분사)", "보내진 (send의 과거·분사)", "Have it sent up to my room."),
        "room" to WordDetail("room", "/ruːm/", "명사", "방, 객실, 공간", "My hotel room number."),
        "shuttle" to WordDetail("shuttle", "/ˈʃʌt.əl/", "명사", "셔틀버스, 왕복 교통수단", "Take the airport shuttle."),
        "service" to WordDetail("service", "/ˈsɝː.vɪs/", "명사", "서비스, 운행", "Room service is available."),
        "hotel" to WordDetail("hotel", "/hoʊˈtel/", "명사", "호텔, 숙소", "Stay at a nice hotel."),
        "airport" to WordDetail("airport", "/ˈer.pɔːrt/", "명사", "공항", "How do I get to the airport?"),
        "thank" to WordDetail("thank", "/θæŋk/", "동사", "감사하다, 고마워하다", "Thank you very much!"),
        "everyone" to WordDetail("everyone", "/ˈev.ri.wʌn/", "대명사", "여러분 모두, 모든 사람", "Hello, everyone!"),
        "joining" to WordDetail("joining", "/ˈdʒɔɪ.nɪŋ/", "동명사", "함께하는 것, 참석하는 것", "Thank you for joining us."),
        "project" to WordDetail("project", "/ˈprɑː.dʒekt/", "명사", "프로젝트, 계획 과제", "Start a new project."),
        "kickoff" to WordDetail("kickoff", "/ˈkɪk.ɑːf/", "명사", "첫 시작, 출발 모임(킥오프)", "The kickoff meeting starts at 10."),
        "first" to WordDetail("first", "/fɝːst/", "부사/형용사", "먼저, 첫 번째로", "Let's eat lunch first."),
        "review" to WordDetail("review", "/rɪˈvjuː/", "동사/명사", "다시 살펴보다, 점검하다, 복습", "Let's review today's lesson."),
        "core" to WordDetail("core", "/kɔːr/", "형용사/명사", "핵심의, 가장 중요한 중심", "Our core goal is simple."),
        "objectives" to WordDetail("objectives", "/əbˈdʒek.tɪvz/", "명사(복수)", "목표들, 달성할 과제", "Set clear objectives."),
        "timeline" to WordDetail("timeline", "/ˈtaɪm.laɪn/", "명사", "시간표, 진행 일정", "Check the project timeline."),
        "quarter" to WordDetail("quarter", "/ˈkwɔːr.tɚ/", "명사", "4분의 1, 분기(3개월 단위)", "Sales grew this quarter."),
        "optimize" to WordDetail("optimize", "/ˈɑːp.tə.maɪz/", "동사", "가장 좋게 맞추다, 최적화하다", "Optimize the screen size."),
        "user" to WordDetail("user", "/ˈjuː.zɚ/", "명사", "사용자, 이용자", "Friendly to every user."),
        "experience" to WordDetail("experience", "/ɪkˈspɪr.i.əns/", "명사/동사", "경험, 체험하다", "It was a great experience."),
        "boost" to WordDetail("boost", "/buːst/", "동사/명사", "쑥 끌어올리다, 북돋우다", "Boost your confidence!"),
        "engagement" to WordDetail("engagement", "/ɪnˈɡeɪdʒ.mənt/", "명사", "참여도, 몰입, 약속", "Increase student engagement."),
        "completely" to WordDetail("completely", "/kəmˈpliːt.li/", "부사", "완전히, 전적으로, 100%", "I completely agree with you."),
        "agree" to WordDetail("agree", "/əˈɡriː/", "동사", "동의하다, 생각이 같다", "I agree with your idea."),
        "collaborating" to WordDetail("collaborating", "/kəˈlæb.ə.reɪ.tɪŋ/", "동명사", "힘을 합쳐 일하는 것 (협업)", "Collaborating makes us stronger."),
        "across" to WordDetail("across", "/əˈkrɔːs/", "전치사/부사", "~전반에 걸쳐, 가로질러", "Walk across the street."),
        "teams" to WordDetail("teams", "/tiːmz/", "명사(복수)", "팀들, 모둠들", "Work together across teams."),
        "essential" to WordDetail("essential", "/ɪˈsen.ʃəl/", "형용사", "꼭 필요한, 필수적인", "Water is essential for life."),
        "wrap" to WordDetail("wrap", "/ræp/", "동사", "감싸다 (wrap up: 깔끔하게 마무리하다)", "Let's wrap up for today."),
        "session" to WordDetail("session", "/ˈseʃ.ən/", "명사", "시간, 수업, 모임", "Enjoy today's study session."),
        "schedule" to WordDetail("schedule", "/ˈskedʒ.uːl/", "동사/명사", "일정을 잡다, 스케줄", "What is your schedule today?"),
        "milestone" to WordDetail("milestone", "/ˈmaɪl.stoʊn/", "명사", "중요한 단계, 이정표", "We reached a big milestone."),
        "kidding" to WordDetail("kidding", "/ˈkɪd.ɪŋ/", "동사(분사)", "장난하는, 농담하는 (Are you kidding?: 장난해?)", "I am just kidding!"),
        "question" to WordDetail("question", "/ˈkwes.tʃən/", "명사", "질문, 문제 (out of the question: 말도 안 되는)", "Can I ask a question?"),
        "worry" to WordDetail("worry", "/ˈwɝː.i/", "동사/명사", "걱정하다, 고민하다", "Don't worry, be happy!"),
        "got" to WordDetail("got", "/ɡɑːt/", "동사(과거)", "가졌다, 얻었다 (got your back: 네 편이야)", "I've got a good idea."),
        "back" to WordDetail("back", "/bæk/", "명사/부사", "등, 뒤 (got your back: 뒤를 든든히 봐주다)", "I will be right back."),
        "matter" to WordDetail("matter", "/ˈmæt.ɚ/", "명사/동사", "일, 문제, 중요하다 (no matter what: 무슨 일이 있어도)", "It doesn't matter."),
        "happens" to WordDetail("happens", "/ˈhæp.ənz/", "동사", "일어나다, 생기다", "Whatever happens, stay calm."),
        "mean" to WordDetail("mean", "/miːn/", "동사/형용사", "의미하다, 의도하다 (didn't mean to: 일부러 그런 건 아니야)", "What does this word mean?"),
        "hurt" to WordDetail("hurt", "/hɝːt/", "동사/형용사", "다치게 하다, 상처 주다, 아픈", "I didn't mean to hurt you."),
        "feelings" to WordDetail("feelings", "/ˈfiː.lɪŋz/", "명사(복수)", "감정, 기분, 마음", "Be kind to others' feelings."),
        "just" to WordDetail("just", "/dʒʌst/", "부사", "그저, 단지, 방금", "It was just a joke."),
        "misunderstanding" to WordDetail("misunderstanding", "/ˌmɪs.ʌn.dɚˈstæn.dɪŋ/", "명사", "오해, 잘못 이해한 것", "It was a small misunderstanding."),
        "makes" to WordDetail("makes", "/meɪks/", "동사", "만들다 (make sense: 말이 되다, 이해가 되다)", "That makes total sense!"),
        "sense" to WordDetail("sense", "/sens/", "명사", "의미, 감각 (make sense: 이치에 맞다, 이해되다)", "Does that make sense?"),
        "total" to WordDetail("total", "/ˈtoʊ.təl/", "형용사/명사", "완전한, 전체의", "That makes total sense."),
        "now" to WordDetail("now", "/naʊ/", "부사", "지금, 이제", "I understand it now."),
        "clearing" to WordDetail("clearing", "/ˈklɪr.ɪŋ/", "동명사", "깨끗이 하기 (clear up: 오해·궁금증을 시원하게 풀다)", "Thanks for clearing that up."),
        "good" to WordDetail("good", "/ɡʊd/", "형용사", "좋은, 훌륭한", "Keep up the good work!"),
        "work" to WordDetail("work", "/wɝːk/", "명사/동사", "일, 노력, 공부, 일하다", "Hard work pays off."),
        "making" to WordDetail("making", "/ˈmeɪ.kɪŋ/", "동사(분사)", "만들고 있는, 해내고 있는", "You are making great progress."),
        "incredible" to WordDetail("incredible", "/ɪnˈkred.ə.bəl/", "형용사", "믿기 힘들 만큼 대단한, 놀라운", "What an incredible view!"),
        "progress" to WordDetail("progress", "/ˈprɑː.ɡres/", "명사", "발전, 실력이 느는 것", "You are making fast progress."),
        "hesitate" to WordDetail("hesitate", "/ˈhez.ə.teɪt/", "동사", "망설이다, 주저하다", "Don't hesitate to ask me."),
        "reach" to WordDetail("reach", "/riːtʃ/", "동사", "닿다, 도착하다 (reach out: 연락하다, 손을 내밀다)", "Reach out if you need help."),
        "help" to WordDetail("help", "/help/", "명사/동사", "도움, 도와주다", "Thank you for your help."),
        "destination" to WordDetail("destination", "/ˌdes.təˈneɪ.ʃən/", "명사", "목적지, 도착할 곳", "We arrived at our destination."),
        "consistency" to WordDetail("consistency", "/kənˈsɪs.tən.si/", "명사", "꾸준함, 한결같음", "Consistency is the key."),
        "key" to WordDetail("key", "/kiː/", "명사/형용사", "열쇠, 가장 중요한 비결", "Practice is the key to success."),
        "mastering" to WordDetail("mastering", "/ˈmæs.tɚ.ɪŋ/", "동명사", "완전히 내 것으로 만드는 것(마스터하기)", "Mastering English is fun."),
        "confidence" to WordDetail("confidence", "/ˈkɑːn.fə.dəns/", "명사", "자신감, 당당함", "Speak out loud with confidence.")
    )

    private val jsonDictionary: MutableMap<String, String> = java.util.concurrent.ConcurrentHashMap()
    @Volatile
    var isJsonLoaded = false

    /**
     * assets/dictionary.json (92,000+ 종합 영한 사전) 비동기 스트리밍 로드
     */
    fun init(context: android.content.Context) {
        if (isJsonLoaded) return
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                context.assets.open("dictionary.json").use { stream ->
                    val reader = android.util.JsonReader(java.io.InputStreamReader(stream, "UTF-8"))
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val key = reader.nextName()
                        val value = reader.nextString()
                        jsonDictionary[key.lowercase()] = value
                    }
                    reader.endObject()
                    reader.close()
                    isJsonLoaded = true
                    android.util.Log.d("KoreanWordDictionary", "Loaded ${jsonDictionary.size} words from dictionary.json")
                }
            } catch (e: Exception) {
                android.util.Log.e("KoreanWordDictionary", "Failed to load dictionary.json", e)
            }
        }
    }

    // 자주 쓰이는 축약어 및 구어체 사전
    private val contractions: Map<String, WordDetail> = mapOf(
        "gonna" to WordDetail("gonna", "/ˈɡən.ə/", "구어체", "~할 것이다 (going to)", "I'm gonna be there."),
        "wanna" to WordDetail("wanna", "/ˈwɑːn.ə/", "구어체", "~하고 싶다 (want to)", "I wanna learn English."),
        "gotta" to WordDetail("gotta", "/ˈɡɑːt.ə/", "구어체", "~해야 한다 (got to)", "I gotta go now."),
        "kinda" to WordDetail("kinda", "/ˈkaɪn.də/", "구어체", "다소, 약간 (kind of)", "It's kinda weird."),
        "sorta" to WordDetail("sorta", "/ˈsɔːr.tə/", "구어체", "다소, 약간 (sort of)", "I sorta like it."),
        "dunno" to WordDetail("dunno", "/dəˈnoʊ/", "구어체", "모르다 (don't know)", "I dunno what to say."),
        "theres" to WordDetail("there's", "/ðerz/", "구어체", "거기에 있다 (there is)", "There's a lot to learn."),
        "heres" to WordDetail("here's", "/hɪrz/", "구어체", "여기에 있다 (here is)", "Here's your coffee."),
        "whats" to WordDetail("what's", "/wʌts/", "구어체", "무엇인가 (what is)", "What's going on?"),
        "thats" to WordDetail("that's", "/ðæts/", "구어체", "그것은 ~이다 (that is)", "That's completely fine."),
        "its" to WordDetail("it's", "/ɪts/", "구어체", "그것은 ~이다 (it is)", "It's hard being on your own."),
        "dont" to WordDetail("don't", "/doʊnt/", "동사/조동사", "하지 않다 (do not)", "Don't worry about it."),
        "doesnt" to WordDetail("doesn't", "/ˈdʌz.ənt/", "동사/조동사", "하지 않다 (does not)", "He doesn't know."),
        "didnt" to WordDetail("didn't", "/ˈdɪd.ənt/", "동사/조동사", "하지 않았다 (did not)", "I didn't mean to."),
        "cant" to WordDetail("can't", "/kænt/", "조동사", "할 수 없다 (cannot)", "I can't believe it."),
        "couldnt" to WordDetail("couldn't", "/ˈkʊd.ənt/", "조동사", "할 수 없었다 (could not)", "I couldn't help it."),
        "wont" to WordDetail("won't", "/woʊnt/", "조동사", "하지 않을 것이다 (will not)", "I won't give up."),
        "wouldnt" to WordDetail("wouldn't", "/ˈwʊd.ənt/", "조동사", "하지 않았을 것이다 (would not)", "I wouldn't do that."),
        "shouldnt" to WordDetail("shouldn't", "/ˈʃʊd.ənt/", "조동사", "하지 말아야 한다 (should not)", "You shouldn't worry."),
        "im" to WordDetail("I'm", "/aɪm/", "대명사+동사", "나는 ~이다 (I am)", "I'm excited about it."),
        "youre" to WordDetail("you're", "/jʊr/", "대명사+동사", "너는 ~이다 (you are)", "You're doing great."),
        "theyre" to WordDetail("they're", "/ðer/", "대명사+동사", "그들은 ~이다 (they are)", "They're very kind."),
        "ive" to WordDetail("I've", "/aɪv/", "대명사+동사", "나는 ~해왔다 (I have)", "I've got your back."),
        "youve" to WordDetail("you've", "/juːv/", "대명사+동사", "너는 ~해왔다 (you have)", "You've done well."),
        "weve" to WordDetail("we've", "/wiːv/", "대명사+동사", "우리는 ~해왔다 (we have)", "We've made progress."),
        "theyve" to WordDetail("they've", "/ðeɪv/", "대명사+동사", "그들은 ~해왔다 (they have)", "They've arrived."),
        "ill" to WordDetail("I'll", "/aɪl/", "대명사+조동사", "나는 ~할 것이다 (I will)", "I'll see you later."),
        "youll" to WordDetail("you'll", "/juːl/", "대명사+조동사", "너는 ~할 것이다 (you will)", "You'll be fine."),
        "well" to WordDetail("we'll", "/wiːl/", "대명사+조동사", "우리는 ~할 것이다 (we will)", "We'll do our best."),
        "theyll" to WordDetail("they'll", "/ðeɪl/", "대명사+조동사", "그들은 ~할 것이다 (they will)", "They'll join us."),
        "lets" to WordDetail("let's", "/lets/", "표현", "우리 함께 ~하자! (let us)", "Let's practice together."),
        "hows" to WordDetail("how's", "/haʊz/", "의문사+동사", "어떻게 ~인가요? (how is)", "How's your week going?"),
        "todays" to WordDetail("today's", "/təˈdeɪz/", "명사(소유격)", "오늘의 (today + 's)", "Welcome to today's meeting."),
        "fourzerotwo" to WordDetail("402 (four-zero-two)", "/fɔːr ˈzɪr.oʊ tuː/", "숫자(호실)", "402호 (방 번호를 하나씩 읽는 표현)", "Room four-zero-two.")
    )

    /**
     * 단어의 한국어 상세 정보를 로컬 영한사전에서 조회합니다.
     */
    fun lookup(rawWord: String): WordDetail? {
        val clean = rawWord.lowercase().replace(Regex("[^a-zA-Z]"), "").trim()
        if (clean.isEmpty()) return null

        // 0. 축약어 테이블 매칭
        contractions[clean]?.let { return it }

        // 1. 하드코딩 정밀 사전 매칭
        dictionary[clean]?.let { return it }

        // 2. assets/dictionary.json 92,000단어 매칭
        jsonDictionary[clean]?.let { raw ->
            val parts = raw.split("|", limit = 2)
            val pos = if (parts.size > 1) parts[0].trim() else guessPartOfSpeech(clean)
            val meaning = if (parts.size > 1) parts[1].trim() else parts[0].trim()
            return WordDetail(
                word = rawWord.replace(Regex("[^a-zA-Z]"), "").ifBlank { clean },
                pronunciation = "/${clean}/",
                partOfSpeech = pos,
                meaning = meaning,
                definition = ""
            )
        }

        // 3. 어형 변화(Lemmatization) 복원 매칭
        findStemmedWord(clean)?.let { return it }

        return null
    }

    private fun findStemmedWord(clean: String): WordDetail? {
        // -ier / -er 비교급 복원 (easier -> easy)
        if (clean.endsWith("ier") && clean.length > 3) {
            tryWord(clean.removeSuffix("ier") + "y")?.let {
                return it.copy(word = clean, meaning = "더 " + it.meaning)
            }
        }
        if (clean.endsWith("er") && clean.length > 3) {
            val base = clean.removeSuffix("er")
            tryWord(base)?.let { return it.copy(word = clean, meaning = "더 " + it.meaning) }
            tryWord(base + "e")?.let { return it.copy(word = clean, meaning = "더 " + it.meaning) }
            if (base.length > 2 && base[base.length - 1] == base[base.length - 2]) {
                tryWord(base.dropLast(1))?.let { return it.copy(word = clean, meaning = "더 " + it.meaning) }
            }
        }

        // -iest / -est 최상급 복원 (easiest -> easy)
        if (clean.endsWith("iest") && clean.length > 4) {
            tryWord(clean.removeSuffix("iest") + "y")?.let {
                return it.copy(word = clean, meaning = "가장 " + it.meaning)
            }
        }
        if (clean.endsWith("est") && clean.length > 4) {
            val base = clean.removeSuffix("est")
            tryWord(base)?.let { return it.copy(word = clean, meaning = "가장 " + it.meaning) }
            tryWord(base + "e")?.let { return it.copy(word = clean, meaning = "가장 " + it.meaning) }
        }

        // -ing 진행형 복원 (making -> make, getting -> get, studying -> study)
        if (clean.endsWith("ing") && clean.length > 4) {
            val base = clean.removeSuffix("ing")
            tryWord(base)?.let { return it.copy(word = clean) }
            tryWord(base + "e")?.let { return it.copy(word = clean) }
            if (base.length > 2 && base[base.length - 1] == base[base.length - 2]) {
                tryWord(base.dropLast(1))?.let { return it.copy(word = clean) }
            }
        }

        // -ied / -ed 과거형 복원 (loved -> love, stopped -> stop, studied -> study)
        if (clean.endsWith("ied") && clean.length > 3) {
            tryWord(clean.removeSuffix("ied") + "y")?.let { return it.copy(word = clean) }
        }
        if (clean.endsWith("ed") && clean.length > 3) {
            val base = clean.removeSuffix("ed")
            tryWord(base)?.let { return it.copy(word = clean) }
            tryWord(base + "e")?.let { return it.copy(word = clean) }
            if (base.length > 2 && base[base.length - 1] == base[base.length - 2]) {
                tryWord(base.dropLast(1))?.let { return it.copy(word = clean) }
            }
        }

        // -ies / -es / -s 복수형 복원 (worries -> worry, watches -> watch, dates -> date)
        if (clean.endsWith("ies") && clean.length > 3) {
            tryWord(clean.removeSuffix("ies") + "y")?.let { return it.copy(word = clean) }
        }
        if (clean.endsWith("es") && clean.length > 3) {
            tryWord(clean.removeSuffix("es"))?.let { return it.copy(word = clean) }
        }
        if (clean.endsWith("s") && clean.length > 2) {
            tryWord(clean.removeSuffix("s"))?.let { return it.copy(word = clean) }
        }

        return null
    }

    private fun tryWord(w: String): WordDetail? {
        dictionary[w]?.let { return it }
        jsonDictionary[w]?.let { raw ->
            val parts = raw.split("|", limit = 2)
            val pos = if (parts.size > 1) parts[0].trim() else guessPartOfSpeech(w)
            val meaning = if (parts.size > 1) parts[1].trim() else parts[0].trim()
            return WordDetail(
                word = w,
                pronunciation = "/${w}/",
                partOfSpeech = pos,
                meaning = meaning,
                definition = ""
            )
        }
        return null
    }

    private fun guessPartOfSpeech(word: String): String {
        return when {
            word.endsWith("ly") -> "부사"
            word.endsWith("tion") || word.endsWith("sion") || word.endsWith("ment") || word.endsWith("ness") -> "명사"
            word.endsWith("ful") || word.endsWith("able") || word.endsWith("ible") || word.endsWith("ive") || word.endsWith("ous") -> "형용사"
            word.endsWith("ed") || word.endsWith("ing") -> "동사/형용사"
            else -> "단어"
        }
    }

    private val basicStopWords = setOf(
        "i", "you", "he", "she", "it", "we", "they", "me", "him", "her", "us", "them",
        "my", "your", "his", "our", "their", "a", "an", "the", "is", "am", "are", "was", "were",
        "be", "been", "to", "in", "on", "at", "of", "for", "with", "by", "from", "and", "or",
        "but", "so", "as", "if", "oh", "uh", "um", "yeah", "yes", "no", "not", "ok", "okay",
        "do", "does", "did", "have", "has", "had", "this", "that", "these", "those",
        "im", "youre", "hes", "shes", "its", "weve", "theyre", "thats", "theres", "dont", "didnt"
    )

    /**
     * 영단어에 대한 '진짜 한국어 번역 뜻'이 유효한지 검증하고 정제된 한국어 뜻을 반환합니다.
     * 1) 한국어(한글)가 전혀 없는 뜻 제외 (영어 단어가 그대로 들어간 경우 차단)
     * 2) 뜻이 영단어 자체와 같거나 음차만 있는 경우 제외
     * 3) 인명(남자이름, 여자이름, 성씨) 및 고유명사 제외
     * 4) 감탄사/추임새(uh, um, ah 등) 제외
     */
    fun getGenuineKoreanMeaning(rawWord: String): String? {
        val cleanWord = rawWord.lowercase().replace(Regex("[^a-z]"), "").trim()
        if (cleanWord.length < 2 && cleanWord != "i") return null

        // 대본 화자/인명 블랙리스트 (학습 단어가 아닌 사람 이름)
        val nameBlacklist = setOf(
            "ross", "monica", "rachel", "chandler", "joey", "phoebe",
            "geller", "bing", "tribbiani", "buffay", "green", "greene",
            "janice", "gunther", "carol", "susan", "ben", "emma", "mike",
            "marcel", "barry", "mindy", "richard", "tag", "paolo", "jack", "judy"
        )
        if (cleanWord in nameBlacklist) return null

        // 단순 추임새 / 감탄사 및 접사
        val fillerBlacklist = setOf(
            "uh", "um", "ah", "oh", "whoa", "mhm", "ooh", "ha", "huh", "shh",
            "yikes", "whew", "yeah", "yep", "nope", "okay", "ok", "er", "erm",
            "eh", "hm", "hmm", "mm", "mmm", "aw", "ew", "duh", "haha", "hahaha",
            "heh", "gosh", "jeez", "yay", "nah", "yup", "argh", "ouch", "oops", "whoops", "sh"
        )
        if (cleanWord in fillerBlacklist) return null

        val detail = lookup(rawWord) ?: lookup(cleanWord) ?: return null
        val rawMeaning = detail.meaning.trim()
        if (rawMeaning.isBlank()) return null

        // 1. 한국어(가-힣)가 최소 1자 이상 포함되어야 함
        val hasHangul = rawMeaning.any { it in '\uAC00'..'\uD7A3' }
        if (!hasHangul) return null

        // 2. 뜻이 단순히 영어 단어와 같으면 제외
        if (rawMeaning.equals(rawWord, ignoreCase = true) || rawMeaning.equals(cleanWord, ignoreCase = true)) return null

        // 3. 인명, 고유명사 및 접미사/접두사 라벨 필터링
        val lowerMeaning = rawMeaning.lowercase()
        val invalidLabels = listOf(
            "남자이름", "남자 이름", "여자이름", "여자 이름", "성씨", "인명", "사람 이름", "고유명사",
            "접두사", "접미사", "명사를 만듬", "형용사를 만듬", "부사를 만듬", "동사를 만듬"
        )
        if (invalidLabels.any { lowerMeaning.contains(it) }) return null

        // 4. 영어를 단순히 한글 발음으로만 표기한 음차 필터링
        val cleanMeaningParts = rawMeaning
            .replace(Regex("\\([^)]*\\)"), "") // 괄호 부연설명 제거
            .split(',', '·', ';', '/')
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("=") }

        if (cleanMeaningParts.isEmpty()) return null

        // 실질적인 한국어 번역 의미 선택
        val validPart = cleanMeaningParts.firstOrNull { part ->
            part.any { it in '\uAC00'..'\uD7A3' } && !invalidLabels.any { part.contains(it) }
        } ?: return null

        return validPart
    }

    /**
     * 현재 문장에서 학습 가치가 높은 핵심 영단어 또는 전체 영단어와 깔끔한 한국어 뜻을 자동으로 추출합니다.
     * @param maxCount -1 또는 50 이상일 경우 문장 내 추출된 모든 단어를 원문 순서대로 반환
     */
    fun extractKeyWordsForSentence(sentenceText: String, maxCount: Int = -1): List<WordDetail> {
        val rawTokens = sentenceText
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        data class Candidate(
            val index: Int,
            val detail: WordDetail,
            val isStopWord: Boolean,
            val score: Int
        )

        val seenKeys = mutableSetOf<String>()
        val candidates = mutableListOf<Candidate>()

        rawTokens.forEachIndexed { idx, token ->
            // 대본의 화자 표시(예: ALL:, ROSS:, MONICA:)는 단어 추출에서 제외
            if (token.endsWith(":")) return@forEachIndexed

            val displayClean = token
                .replace(Regex("^[^a-zA-Z0-9']+"), "")
                .replace(Regex("[^a-zA-Z0-9']+$"), "")
            val alphaOnly = displayClean.lowercase().replace(Regex("[^a-z]"), "")
            if (alphaOnly.isEmpty() || !seenKeys.add(alphaOnly)) return@forEachIndexed

            val detail = lookup(displayClean) ?: return@forEachIndexed
            val isStop = alphaOnly in basicStopWords
            val meaningParts = detail.meaning
                .replace(Regex("\\([^)]*\\)"), "")
                .split(",", "·", ";")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("=") }
            val twoJoined = meaningParts.take(2).joinToString(", ")
            val shortMeaning = when {
                meaningParts.isEmpty() -> detail.meaning
                displayClean.length <= 5 && twoJoined.length <= 8 -> twoJoined
                else -> meaningParts.first()
            }

            val score = (if (isStop) 0 else 100) + alphaOnly.length.coerceAtMost(12)
            candidates.add(
                Candidate(
                    index = idx,
                    detail = detail.copy(
                        word = displayClean,
                        meaning = shortMeaning
                    ),
                    isStopWord = isStop,
                    score = score
                )
            )
        }

        // maxCount가 -1(전체)이거나 50 이상이면 문장 속 추출된 모든 단어를 원문 순서 그대로 출력!
        if (maxCount < 0 || maxCount >= 50) {
            return candidates.sortedBy { it.index }.map { it.detail }
        }

        val nonStop = candidates.filter { !it.isStopWord }.sortedByDescending { it.score }
        val stopFallback = candidates.filter { it.isStopWord }.sortedByDescending { it.score }
        val combined = (nonStop + stopFallback).take(maxCount)

        return combined
            .sortedBy { it.index }
            .map { it.detail }
    }
}
