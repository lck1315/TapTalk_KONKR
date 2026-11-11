#!/usr/bin/env python3
import json
import re
import csv
import os
from collections import Counter

def main():
    assets_dir = "app/src/main/assets"
    friends_json = os.path.join(assets_dir, "friends_s01e01.json")
    dict_json = os.path.join(assets_dir, "dictionary.json")

    with open(friends_json, "r", encoding="utf-8") as f:
        subs = json.load(f)

    with open(dict_json, "r", encoding="utf-8") as f:
        dict_db = json.load(f)

    # Common English conversational stopwords to exclude
    STOPWORDS = {
        "a", "an", "the", "and", "or", "but", "so", "to", "of", "in", "for", "on", "with", "at", "by", "from",
        "i", "you", "he", "she", "it", "we", "they", "me", "him", "her", "us", "them", "my", "your", "his", "their", "our",
        "is", "am", "are", "was", "were", "be", "been", "being", "have", "has", "had", "do", "does", "did",
        "will", "would", "can", "could", "should", "might", "must",
        "this", "that", "these", "those", "what", "which", "who", "whom", "whose", "where", "when", "why", "how",
        "all", "any", "some", "no", "not", "just", "like", "well", "oh", "yeah", "ok", "okay", "hey", "uh", "um",
        "there", "here", "then", "now", "if", "than", "too", "very", "about", "up", "out", "off", "down", "over",
        "re", "ve", "ll", "d", "s", "t", "m", "don", "didn", "doesn", "won", "gonna", "gotta", "wanna",
        "see", "know", "think", "tell", "say", "said", "one", "two", "three", "four", "right", "back"
    }

    # Curated pronunciation lookup for common conversational words
    PRONUNCIATION_MAP = {
        "coffee": "/ˈkɔːfi/",
        "wedding": "/ˈwɛdɪŋ/",
        "dress": "/drɛs/",
        "shoes": "/ʃuːz/",
        "hair": "/hɛr/",
        "restaurant": "/ˈrɛstərənt/",
        "listen": "/ˈlɪsən/",
        "matter": "/ˈmætər/",
        "matters": "/ˈmætərz/",
        "stop": "/stɑːp/",
        "talk": "/tɔːk/",
        "talking": "/ˈtɔːkɪŋ/",
        "look": "/lʊk/",
        "looking": "/ˈlʊkɪŋ/",
        "lookin": "/ˈlʊkɪŋ/",
        "guy": "/ɡaɪ/",
        "guys": "/ɡaɪz/",
        "girl": "/ɡɜːrl/",
        "girls": "/ɡɜːrlz/",
        "friend": "/frɛnd/",
        "friends": "/frɛndz/",
        "work": "/wɜːrk/",
        "working": "/ˈwɜːrkɪŋ/",
        "live": "/lɪv/",
        "living": "/ˈlɪvɪŋ/",
        "feel": "/fiːl/",
        "feeling": "/ˈfiːlɪŋ/",
        "table": "/ˈteɪbəl/",
        "strip": "/strɪp/",
        "joint": "/dʒɔɪnt/",
        "hump": "/hʌmp/",
        "chalk": "/tʃɔːk/",
        "date": "/deɪt/",
        "stuff": "/stʌf/",
        "clean": "/kliːn/",
        "sweet": "/swiːt/",
        "cookie": "/ˈkʊki/",
        "cookies": "/ˈkʊkiz/",
        "eyelashes": "/ˈaɪlæʃɪz/",
        "neck": "/nɛk/",
        "tied": "/taɪd/",
        "leave": "/liːv/",
        "alone": "/əˈloʊn/",
        "wish": "/wɪʃ/",
        "married": "/ˈmærid/",
        "door": "/dɔːr/",
        "cappuccino": "/ˌkæpʊˈtʃiːnoʊ/",
        "gravy": "/ˈɡreɪvi/",
        "boat": "/boʊt/",
        "organ": "/ˈɔːrɡən/",
        "decapitated": "/dɪˈkæpɪteɪtɪd/",
        "metaphor": "/ˈmɛtəfɔːr/",
        "buzz": "/bʌz/",
        "furniture": "/ˈfɜːrnɪtʃər/",
        "bookcase": "/ˈbʊkkeɪs/",
        "glacier": "/ˈɡleɪʃər/",
        "hang": "/hæŋ/",
        "horny": "/ˈhɔːrni/",
        "screw": "/skruː/",
        "attach": "/əˈtætʃ/",
        "brackets": "/ˈbrækɪts/",
        "clueless": "/ˈkluːləs/",
        "survivor": "/sərˈvaɪvər/",
        "independent": "/ˌɪndɪˈpɛndənt/",
        "pursue": "/pərˈsuː/",
        "career": "/kəˈrɪər/"
    }

    word_data = {}
    for en_text, ko_text in subs.items():
        tokens = re.findall(r"[A-Za-z]+", en_text)
        for t in tokens:
            clean = t.lower()
            if len(clean) <= 2 or clean in STOPWORDS:
                continue
            if clean not in word_data:
                dict_val = dict_db.get(clean, "")
                pos = "단어"
                meaning = ""
                if "|" in dict_val:
                    parts = dict_val.split("|", 1)
                    pos = parts[0].strip()
                    meaning = parts[1].strip()
                elif clean in dict_db:
                    meaning = dict_db[clean].strip()

                # Clean up overly verbose or strange dictionary meanings
                meaning = meaning.replace("vi.", "자동사").replace("vt.", "타동사").replace("n.", "명사")

                pron = PRONUNCIATION_MAP.get(clean, f"/{clean}/")

                word_data[clean] = {
                    "word": t.capitalize() if t[0].isupper() and clean not in ["coffee", "table", "dress"] else clean,
                    "clean": clean,
                    "pronunciation": pron,
                    "pos": pos,
                    "meaning": meaning if meaning else "단어",
                    "count": 0,
                    "example_en": en_text.replace("\n", " "),
                    "example_ko": ko_text
                }
            word_data[clean]["count"] += 1

    sorted_words = sorted(word_data.values(), key=lambda x: (-x["count"], x["clean"]))

    # 1. Generate Markdown vocabulary file
    md_path = "TapTalk_Important_Words_Friends_S01E01.md"
    with open(md_path, "w", encoding="utf-8") as f:
        f.write("# 🎬 TapTalk 프렌즈(Friends S01E01) 핵심 중요 단어장\n\n")
        f.write("> **총 추출 중요 어휘**: {}개  \n".format(len(sorted_words)))
        f.write("> **특징**: 프렌즈 시즌 1 에피소드 1 대사에서 실제 빈출되는 핵심 단어, 발음기호, 품사, 정밀 한국어 뜻 및 실제 대사 예문 수록\n\n")
        f.write("---\n\n")

        # Top Frequent Words Section
        f.write("## ⭐️ 1. 핵심 빈출 중요 단어 (High-Frequency Keywords)\n\n")
        f.write("| 단어 (Word) | 발음 (Pronunciation) | 품사 | 한국어 뜻 | 빈도 | 영상 속 실제 대사 (Context) | 대사 한국어 해석 |\n")
        f.write("| :--- | :--- | :--- | :--- | :---: | :--- | :--- |\n")

        freq_words = [w for w in sorted_words if w["count"] >= 2]
        for w in freq_words:
            # Shorten meaning for clean table
            mean_short = w["meaning"][:35] + ("..." if len(w["meaning"]) > 35 else "")
            f.write(f"| **{w['word']}** | `{w['pronunciation']}` | {w['pos']} | {mean_short} | **{w['count']}회** | *\"{w['example_en']}\"* | {w['example_ko']} |\n")

        f.write("\n---\n\n")
        f.write("## 📖 2. 실전 회화 핵심 표현 및 주요 단어 (Key Vocabulary & Idioms)\n\n")
        f.write("| 단어 (Word) | 발음 | 품사 | 한국어 뜻 | 실제 프렌즈 대사 예문 | 한국어 해석 |\n")
        f.write("| :--- | :--- | :--- | :--- | :--- | :--- |\n")

        other_words = [w for w in sorted_words if w["count"] < 2 and len(w["meaning"]) > 2]
        for w in other_words:
            mean_short = w["meaning"][:40] + ("..." if len(w["meaning"]) > 40 else "")
            f.write(f"| **{w['word']}** | `{w['pronunciation']}` | {w['pos']} | {mean_short} | *\"{w['example_en']}\"* | {w['example_ko']} |\n")

    print(f"Created Markdown file: {md_path}")

    # 2. Generate CSV file (with UTF-8 BOM for Microsoft Excel compatibility)
    csv_path = "TapTalk_Important_Words_Friends_S01E01.csv"
    with open(csv_path, "w", encoding="utf-8-sig", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(["단어(Word)", "발음(Pronunciation)", "품사(Part of Speech)", "한국어 뜻(Meaning)", "등장 횟수(Count)", "영상 대사 예문(Example)", "대사 한국어 번역(Translation)"])
        for w in sorted_words:
            writer.writerow([
                w["word"],
                w["pronunciation"],
                w["pos"],
                w["meaning"],
                w["count"],
                w["example_en"],
                w["example_ko"]
            ])
    print(f"Created CSV file: {csv_path}")

    # 3. Generate Simple Study TXT file
    txt_path = "TapTalk_Important_Words_Friends_S01E01.txt"
    with open(txt_path, "w", encoding="utf-8") as f:
        f.write("=" * 60 + "\n")
        f.write("   TapTalk 프렌즈 1화 핵심 중요 단어장\n")
        f.write("=" * 60 + "\n\n")
        for i, w in enumerate(sorted_words, 1):
            f.write(f"[{i:03d}] {w['word']} {w['pronunciation']} ({w['pos']}) - {w['count']}회 등장\n")
            f.write(f"  ▶ 뜻: {w['meaning']}\n")
            f.write(f"  ▶ 예문: \"{w['example_en']}\"\n")
            f.write(f"  ▶ 해석: {w['example_ko']}\n\n")
    print(f"Created TXT file: {txt_path}")

if __name__ == "__main__":
    main()
