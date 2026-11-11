import json
import re
import urllib.request
import urllib.parse
import time

def translate_gtx(text):
    if not text.strip():
        return ""
    encoded = urllib.parse.quote(text.strip())
    url = f"https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ko&dt=t&q={encoded}"
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    try:
        with urllib.request.urlopen(req, timeout=4) as resp:
            data = json.loads(resp.read().decode('utf-8'))
            parts = [part[0] for part in data[0] if part[0]]
            return "".join(parts).strip()
    except Exception as e:
        return ""

def clean_script_text(raw_html):
    match = re.search(r'<div class="full-script">(.*?)</div>', raw_html, re.DOTALL)
    if not match:
        return []
    
    script_body = match.group(1)
    # 태그 정리
    text = script_body.replace('<br>', '\n').replace('<br/>', '\n')
    text = re.sub(r'\[.*?\]', '', text) # [CAR HORNS HONKING] 등 제거
    text = re.sub(r'^[A-Z\s&]+:', '', text, flags=re.MULTILINE) # 화자 이름 제거
    
    # 문장 단위로 묶기
    blocks = [b.strip() for b in text.split('\n\n') if b.strip()]
    lines = []
    for b in blocks:
        sublines = [s.strip() for s in b.split('\n') if s.strip()]
        full = " ".join(sublines)
        full = re.sub(r'\s+', ' ', full).strip()
        if full and len(full) > 1:
            lines.append(full)
            
    return list(dict.fromkeys(lines)) # 중복 제거

# 수동으로 다듬은 완벽한 프렌즈 명대사 매핑 (직역보다 훨씬 자연스러운 구어체 대사)
CURATED = {
    "There's nothing to tell. It's just some guy I work with.": "말할 것도 없어. 그냥 같이 일하는 사람일 뿐이야.",
    "There's nothing to tell! He's just some guy I work with!": "말할 것도 없어! 그냥 같이 일하는 사람일 뿐이야!",
    "Come on. You're going out with a guy.": "에이, 남자랑 데이트하러 가는 거잖아.",
    "There's gotta be something wrong with him.": "분명 그 사람 어딘가 이상한 구석이 있을 거야.",
    "So does he have a hump and a hair piece?": "혹이라도 달렸어? 혹에 가발이라도 썼냐고?",
    "Wait. Does he eat chalk?": "잠깐. 분필이라도 먹는 사람이야?",
    "I don't want her to go through what I went through with Carl. Oh.": "그냥 내가 칼이랑 겪었던 그런 일을 안 겪었으면 해서 그래.",
    "Okay, everybody relax. This is not even a date.": "자자 다들 진정해. 이건 데이트도 아니야.",
    "It's just two people going out to dinner and not having sex.": "그냥 둘이 저녁 한 끼 먹는 거고, 잠자리는 없는 거야.",
    "Sounds like a date to me.": "내가 보기엔 완전 데이트 같은데.",
    "I'm back in high school, in the middle of the cafeteria...": "고등학교 시절로 돌아가서 식당 한가운데에 서 있는데...",
    "...and I realize I'm totally naked.": "...알고 보니 내가 완전히 발가벗고 있는 거야.",
    "Then I look down and I realize there is a phone...": "그리곤 아래를 내려다봤는데 전화기가 있는 거야...",
    "...there.": "...거기에.",
    "All of a sudden, the phone starts to ring.": "갑자기 전화가 울리기 시작하더니,",
    "And it turns out it's my mother.": "알고 보니 우리 엄마인 거야.",
    "Which is very, very weird because she never calls me.": "엄마는 나한테 절대 전화 안 하니까 진짜 이상했지.",
    "Hi.": "안녕...",
    "This guy says \"hello,\" I wanna kill myself.": "이 사람은 인사만 해도 내가 다 죽고 싶어지네.",
    "Are you okay, sweetie?": "괜찮아, 자기야?",
    "I feel like someone grabbed my small intestine, pulled it out of my mouth...": "누가 내 목구멍에 손을 집어넣어 창자를 끄집어낸 다음...",
    "...and tied it around my neck. - Cookie?": "...그리고 내 목에 묶어놓은 기분이야. - 쿠키 먹을래?",
    "-...and tied it around my neck. -Cookie?": "...그리고 내 목에 묶어놓은 기분이야. - 쿠키 먹을래?",
    "...and tied it around my neck.": "...그리고 내 목에 묶어놓은 기분이야.",
    "Cookie?": "쿠키 먹을래?",
    "- Cookie?": "- 쿠키 먹을래?",
    "-Cookie?": "- 쿠키 먹을래?",
    "Carol moved her stuff out today.": "캐롤이 오늘 짐을 다 뺐어.",
    "Let me get you some coffee.": "커피 한 잔 가져다줄게.",
    "Thanks.": "고마워.",
    "No. No, don't! Stop cleansing my aura.": "아니야, 하지 마! 내 아우라 정화하지 말라고.",
    "Just leave my aura alone, okay?": "내 아우라 좀 그냥 내버려 둬, 알았지?",
    "I'll be fine. All right? Really. I hope she'll be very happy.": "난 괜찮을 거야, 알았지? 진짜로. 그 사람이 정말 행복하길 바라.",
    "No, you don't.": "전혀 안 그렇잖아.",
    "To hell with her. She left me!": "그래 안 그래, 젠장 지옥에나 가라지, 날 버리고 떠났는데!",
    "And you never knew she was a lesbian.": "그 여자가 레즈비언인 걸 진짜 몰랐어?",
    "No! Okay?": "몰랐다고!! 됐어?!",
    "Why does everyone keep fixating on that?": "왜 다들 그것만 물고 늘어지는 거야?",
    "She didn't know. How should I know?": "본인도 몰랐는데 내가 어떻게 알았겠어?",
    "Sometimes I wish I was a lesbian.": "가끔은 나도 레즈비언이었으면 좋겠어...",
    "Did I say that out loud?": "내가 그걸 입 밖으로 소리 내서 말했나?",
    "Strip joints!": "스트립 클럽 가자!",
    "Come on, you're single. Have some hormones.": "야, 너 이제 솔로잖아. 혈기 좀 내봐.",
    "I just wanna be married again.": "난 그냥 다시 결혼하고 싶어.",
    "And I just want a million dollars!": "그럼 난 100만 달러 갖고 싶다!",
    "Ooh, I just pulled out four eyelashes. That can't be good.": "어, 속눈썹을 네 개나 뽑아버렸네. 이거 안 좋은 징조인데.",
    "So, Rachel, what are you up to tonight?": "레이첼, 오늘 밤에 뭐 해?",
    "Well, I was supposed to be headed for Aruba on my honeymoon... so, nothing.": "원래는 아루바로 신혼여행 가고 있어야 했는데... 아무 계획도 없어.",
    "Welcome to the real world. It sucks. You're gonna love it.": "현실 세계에 온 걸 환영해. 엉망진창이지만 아주 마음에 들 거야.",
    "Welcome to the real world! It sucks. You're gonna love it.": "현실 세계에 온 걸 환영해! 엉망진창이지만 아주 마음에 들 거야.",
    "I just grabbed a spoon.": "나 방금 용기 내서 숟가락 집어 들었어."
}

def main():
    transcript_path = '/Users/cg/.gemini/antigravity-ide/brain/1a156cd4-e085-4e29-940e-a1330302d348/.system_generated/steps/3448/content.md'
    with open(transcript_path, 'r', encoding='utf-8') as f:
        html = f.read()

    lines = clean_script_text(html)
    print(f"Extracted {len(lines)} dialogue lines from Friends S01E01.")

    translations = {}
    # 1. 수동 엄선 대사 우선 등록
    for k, v in CURATED.items():
        translations[k] = v

    # 2. 나머지 대사 온라인 번역 (자동)
    count = 0
    for line in lines:
        if line in translations:
            continue
        
        # 번역 시도
        t = translate_gtx(line)
        if t:
            translations[line] = t
            count += 1
            if count % 20 == 0:
                print(f"Translated {count} lines...")
                time.sleep(0.5)

    out_path = 'app/src/main/assets/friends_s01e01.json'
    with open(out_path, 'w', encoding='utf-8') as f:
        json.dump(translations, f, ensure_ascii=False, indent=2)

    print(f"Total {len(translations)} natural dialogue translations saved to {out_path}!")

if __name__ == '__main__':
    main()
