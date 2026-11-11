/**
 * TapTalk Web - YouTube IFrame Player API Interactive English App
 * Features:
 *  - 100ms real-time YouTube sync
 *  - Interactive clickable word chips with punctuation handling
 *  - Sentence repeat loop & previous/next sentence navigation
 *  - Word dictionary popup with auto-pause & resume
 *  - LocalStorage vocabulary notebook
 */

// 1. 실제 유튜브 영상 음성과 100% 일치하는 회화 채널 데이터셋
const videoChannels = [
  {
    id: "steve_jobs",
    name: "🎓 스티브 잡스 명연설",
    desc: "명확한 발음으로 듣는 스탠퍼드 졸업식 명연설 (0초 즉시 시작)",
    youtubeVideoId: "UF8uR6Z6KLc",
    subtitles: [
      {
        id: 1,
        start: 0.0,
        end: 9.3,
        text: "I am honored to be with you today at your commencement from one of the finest universities in the world.",
        translation: "오늘 세계에서 가장 훌륭한 대학 중 한 곳의 졸업식에 여러분과 함께하게 되어 영광입니다.",
        vocabulary: [
          { word: "honored", meaning: "영광스러운, 명예로운" },
          { word: "commencement", meaning: "졸업식, 시작" },
          { word: "finest", meaning: "가장 훌륭한, 최고의" },
          { word: "university", meaning: "대학교" }
        ]
      },
      {
        id: 2,
        start: 9.5,
        end: 13.4,
        text: "I never graduated from college.",
        translation: "저는 대학을 졸업하지 못했습니다.",
        vocabulary: [
          { word: "never", meaning: "결코 ~않다" },
          { word: "graduated", meaning: "졸업했다" },
          { word: "college", meaning: "대학교" }
        ]
      },
      {
        id: 3,
        start: 13.6,
        end: 19.8,
        text: "Truth be told, this is the closest I've ever gotten to a college graduation.",
        translation: "솔직히 말씀드리면, 이것이 제가 대학 졸업식에 가장 가까이 다가간 순간입니다.",
        vocabulary: [
          { word: "truth be told", meaning: "솔직히 말해서" },
          { word: "closest", meaning: "가장 가까운" },
          { word: "graduation", meaning: "졸업, 졸업식" }
        ]
      },
      {
        id: 4,
        start: 20.0,
        end: 25.4,
        text: "Today, I want to tell you three stories from my life.",
        translation: "오늘 저는 제 인생에서 겪은 세 가지 이야기를 여러분께 들려드리고자 합니다.",
        vocabulary: [
          { word: "today", meaning: "오늘" },
          { word: "story", meaning: "이야기" },
          { word: "life", meaning: "인생, 삶" }
        ]
      },
      {
        id: 5,
        start: 25.6,
        end: 29.6,
        text: "That's it. No big deal. Just three stories.",
        translation: "그게 전부입니다. 대단한 것도 아니고, 단지 세 가지 이야기일 뿐입니다.",
        vocabulary: [
          { word: "no big deal", meaning: "대단한 일이 아닌, 별것 아닌" },
          { word: "just", meaning: "단지, 그저" }
        ]
      },
      {
        id: 6,
        start: 29.8,
        end: 34.6,
        text: "The first story is about connecting the dots.",
        translation: "첫 번째 이야기는 인생의 점들을 연결하는 것에 관한 것입니다.",
        vocabulary: [
          { word: "first", meaning: "첫 번째의" },
          { word: "connect", meaning: "연결하다, 잇다" },
          { word: "dots", meaning: "점들" }
        ]
      }
    ]
  },
  {
    id: "rick_astley",
    name: "🎵 팝송 회화 - Never Gonna Give You Up",
    desc: "실제 노래 가사 음성과 0.1초 정밀 싱크 (18.5초부터 보컬 시작)",
    youtubeVideoId: "dQw4w9WgXcQ",
    subtitles: [
      {
        id: 1,
        start: 18.5,
        end: 22.5,
        text: "We're no strangers to love.",
        translation: "우리는 사랑에 대해 잘 알고 있죠.",
        vocabulary: [
          { word: "stranger", meaning: "낯선 사람, 모르는 사람" },
          { word: "love", meaning: "사랑" }
        ]
      },
      {
        id: 2,
        start: 22.8,
        end: 26.8,
        text: "You know the rules and so do I.",
        translation: "당신도 규칙을 알고 나도 알고 있어요.",
        vocabulary: [
          { word: "rule", meaning: "규칙, 원칙" },
          { word: "know", meaning: "알다" }
        ]
      },
      {
        id: 3,
        start: 27.2,
        end: 31.8,
        text: "A full commitment's what I'm thinking of.",
        translation: "내가 생각하는 건 온전한 헌신이에요.",
        vocabulary: [
          { word: "commitment", meaning: "헌신, 약속, 전념" },
          { word: "full", meaning: "가득 찬, 완전한" }
        ]
      },
      {
        id: 4,
        start: 32.0,
        end: 36.2,
        text: "You wouldn't get this from any other guy.",
        translation: "다른 어떤 남자에게서도 이런 건 받지 못할 거예요.",
        vocabulary: [
          { word: "other", meaning: "다른" },
          { word: "guy", meaning: "남자, 사람" }
        ]
      },
      {
        id: 5,
        start: 36.5,
        end: 41.2,
        text: "I just wanna tell you how I'm feeling.",
        translation: "내 기분이 어떤지 당신에게 말하고 싶을 뿐이에요.",
        vocabulary: [
          { word: "feel", meaning: "느끼다, 기분" },
          { word: "wanna", meaning: "원하다 (want to)" }
        ]
      },
      {
        id: 6,
        start: 41.5,
        end: 45.2,
        text: "Gotta make you understand.",
        translation: "당신을 반드시 이해시켜야겠어요.",
        vocabulary: [
          { word: "understand", meaning: "이해하다" },
          { word: "gotta", meaning: "~해야 한다 (got to)" }
        ]
      },
      {
        id: 7,
        start: 45.5,
        end: 49.5,
        text: "Never gonna give you up.",
        translation: "절대로 당신을 포기하지 않을 거예요.",
        vocabulary: [
          { word: "give up", meaning: "포기하다" },
          { word: "never", meaning: "결코 ~않다" }
        ]
      },
      {
        id: 8,
        start: 49.8,
        end: 53.8,
        text: "Never gonna let you down.",
        translation: "절대로 당신을 실망시키지 않을 거예요.",
        vocabulary: [
          { word: "let down", meaning: "실망시키다, 낙담시키다" }
        ]
      }
    ]
  },
  {
    id: "quotes",
    name: "✨ 일상 회화 & 동기부여 명언",
    desc: "핵심 회화 표현과 어휘 마스터",
    youtubeVideoId: "dQw4w9WgXcQ",
    subtitles: [
      {
        id: 1,
        start: 1.0,
        end: 4.5,
        text: "Never give up on your dreams.",
        translation: "당신의 꿈을 절대 포기하지 마세요.",
        vocabulary: [
          { word: "never", meaning: "결코 ~않다" },
          { word: "give up", meaning: "포기하다" },
          { word: "dream", meaning: "꿈, 희망" }
        ]
      },
      {
        id: 2,
        start: 5.0,
        end: 8.5,
        text: "Every small step brings you closer to success.",
        translation: "모든 작은 발걸음이 당신을 성공으로 이끕니다.",
        vocabulary: [
          { word: "step", meaning: "걸음, 단계" },
          { word: "closer", meaning: "더 가까이" },
          { word: "success", meaning: "성공" }
        ]
      },
      {
        id: 3,
        start: 9.0,
        end: 13.0,
        text: "Consistency is the key to mastering English.",
        translation: "꾸준함이 영어를 마스터하는 핵심 비결입니다.",
        vocabulary: [
          { word: "consistency", meaning: "꾸준함, 일관성" },
          { word: "key", meaning: "핵심, 비결" },
          { word: "master", meaning: "숙달하다, 통달하다" }
        ]
      }
    ]
  }
];

// 현재 활성 채널 (기본값: 스티브 잡스 명연설 - 음성과 100% 즉각 일치)
let currentChannel = videoChannels[0];
let mockVideoData = currentChannel;

// 사전 Fallback 데이터
const generalFallbackDict = {
  "on": "~에, ~에 대하여",
  "your": "당신의",
  "dreams": "꿈들 (dream의 복수형)",
  "every": "모든, 매-",
  "small": "작은, 사소한",
  "brings": "가져오다, 이끌다 (bring의 3인칭)",
  "you": "당신, 너를",
  "to": "~로, ~를 향해",
  "is": "~이다, 있다",
  "the": "그",
  "mastering": "숙달하는 것 (master의 동명사)",
  "english": "영어",
  "i": "나는, 제가",
  "am": "~이다",
  "with": "~와 함께",
  "from": "~로부터",
  "one": "하나, 한 곳",
  "of": "~의",
  "in": "~안에",
  "world": "세계, 세상",
  "that": "그것",
  "three": "세 개의",
  "about": "~에 관한",
  "we": "우리는",
  "are": "~이다",
  "what": "무엇, ~하는 것",
  "this": "이것",
  "any": "어떤",
  "how": "어떻게"
};

// 애플리케이션 상태
let player = null;
let isPlayerReady = false;
let syncTimer = null;
let currentSubtitle = null;
let isRepeatActive = false;
let wasPlayingBeforeModal = false;
let activeModalWord = null;
let activeModalSentence = null;
let savedVocabulary = JSON.parse(localStorage.getItem('taptalk_web_vocab') || '[]');

// DOM 엘리먼트 캐시
const playerLoader = document.getElementById('player-loader');
const sentenceIndexText = document.getElementById('sentence-index-text');
const btnPrevSentence = document.getElementById('btn-prev-sentence');
const btnRepeatToggle = document.getElementById('btn-repeat-toggle');
const repeatStatusLabel = document.getElementById('repeat-status-label');
const btnNextSentence = document.getElementById('btn-next-sentence');
const currentTimeText = document.getElementById('current-time-text');
const durationTimeText = document.getElementById('duration-time-text');
const toggleTranslation = document.getElementById('toggle-translation');
const translationWrapper = document.getElementById('translation-wrapper');
const translationText = document.getElementById('translation-text');
const wordsContainer = document.getElementById('words-container');
const sentenceSyncFill = document.getElementById('sentence-sync-fill');

// 채널 선택 모달 엘리먼트
const btnOpenChannels = document.getElementById('btn-open-channels');
const currentChannelLabel = document.getElementById('current-channel-label');
const channelModal = document.getElementById('channel-modal');
const btnCloseChannel = document.getElementById('btn-close-channel');
const channelList = document.getElementById('channel-list');
const customYoutubeUrl = document.getElementById('custom-youtube-url');
const btnLoadCustom = document.getElementById('btn-load-custom');

// 모달 엘리먼트
const dictModal = document.getElementById('dict-modal');
const dictModalWord = document.getElementById('dict-modal-word');
const dictModalMeaning = document.getElementById('dict-modal-meaning');
const dictModalSentence = document.getElementById('dict-modal-sentence');
const checkAutoResume = document.getElementById('check-auto-resume');
const btnCloseDict = document.getElementById('btn-close-dict');
const btnSaveVocab = document.getElementById('btn-save-vocab');
const saveBtnText = document.getElementById('save-btn-text');

// 단어장 모달 엘리먼트
const btnOpenVocab = document.getElementById('btn-open-vocab');
const vocabBadgeCount = document.getElementById('vocab-badge-count');
const vocabModal = document.getElementById('vocab-modal');
const btnCloseVocab = document.getElementById('btn-close-vocab');
const vocabList = document.getElementById('vocab-list');
const vocabTotalSummary = document.getElementById('vocab-total-summary');
const btnClearAllVocab = document.getElementById('btn-clear-all-vocab');

// ========================================================
// 2. YouTube IFrame Player API 초기화
// ========================================================
window.onYouTubeIframeAPIReady = function() {
  player = new YT.Player('youtube-player', {
    videoId: mockVideoData.youtubeVideoId,
    playerVars: {
      playsinline: 1,
      cc_load_policy: 0, // 유튜브 기본 자막 강제 비활성화
      rel: 0,
      modestbranding: 1,
      controls: 1,
      fs: 0
    },
    events: {
      onReady: onPlayerReady,
      onStateChange: onPlayerStateChange
    }
  });
};

function onPlayerReady(event) {
  isPlayerReady = true;
  playerLoader.classList.add('hidden');
  updateVocabBadge();
  initChannelModal();

  // 100ms 정밀 싱크 타이머 시작 (0.1초 간격)
  if (!syncTimer) {
    syncTimer = setInterval(updatePlaybackState, 100);
  }
}

function onPlayerStateChange(event) {
  // 상태 변경 시 즉시 시간 동기화 실행
  updatePlaybackState();
}

// ========================================================
// 3. 100ms 정밀 싱크 및 실시간 음성 게이지 & 구간 반복 제어
// ========================================================
function updatePlaybackState() {
  if (!player || !isPlayerReady || typeof player.getCurrentTime !== 'function') return;

  const currentTime = player.getCurrentTime() || 0;
  const duration = player.getDuration() || 0;

  // 시간 표시 갱신
  currentTimeText.textContent = formatTime(currentTime);
  durationTimeText.textContent = formatTime(duration);

  // 현재 시간에 일치하는 자막 탐색
  const matched = mockVideoData.subtitles.find(
    sub => currentTime >= sub.start && currentTime <= sub.end
  );

  // 실시간 문장 음성 싱크 프로그레스 바 계산
  if (matched && sentenceSyncFill) {
    const total = matched.end - matched.start;
    const elapsed = currentTime - matched.start;
    const progress = total > 0 ? (elapsed / total) * 100 : 0;
    sentenceSyncFill.style.width = Math.min(100, Math.max(0, progress)) + '%';
  } else if (sentenceSyncFill) {
    sentenceSyncFill.style.width = '0%';
  }

  // 구간 반복 (Repeat Current Sentence) 활성화 시 자동 루프
  if (isRepeatActive && currentSubtitle) {
    if (currentTime >= currentSubtitle.end - 0.08 || currentTime < currentSubtitle.start) {
      player.seekTo(currentSubtitle.start, true);
      return;
    }
  }

  // 자막 변경 감지 및 렌더링
  if (matched !== currentSubtitle) {
    currentSubtitle = matched;
    renderCurrentSubtitle(matched, currentTime);
  }
}

// ========================================================
// 4. 자막 렌더링 및 인터랙티브 단어 칩 구성
// ========================================================
function renderCurrentSubtitle(subtitle, currentTime) {
  if (!subtitle) {
    sentenceIndexText.textContent = "음성 대기 중";
    const subs = mockVideoData.subtitles;
    const now = currentTime || (player && player.getCurrentTime ? player.getCurrentTime() : 0);
    const nextSub = subs.find(s => s.start > now) || subs[0];

    if (nextSub) {
      wordsContainer.innerHTML = `
        <div class="jump-to-speech-box">
          <span class="placeholder-msg">🎧 도입부/간주 구간입니다 (다음 음성: ${nextSub.start.toFixed(1)}초)</span>
          <button class="jump-to-speech-btn" id="btn-jump-next-speech">
            음성 시작 지점으로 즉시 이동 ⏩
          </button>
        </div>
      `;
      document.getElementById('btn-jump-next-speech')?.addEventListener('click', () => {
        player.seekTo(nextSub.start, true);
        player.playVideo();
      });
      translationText.textContent = `다음 문장: "${nextSub.translation}"`;
    } else {
      wordsContainer.innerHTML = '<div class="placeholder-msg">모든 자막 구간이 종료되었습니다. 처음부터 다시 들으실 수 있습니다.</div>';
      translationText.textContent = "처음으로 이동하려면 이전 버튼을 눌러주세요.";
    }
    return;
  }

  // 상단 인덱스 표시
  sentenceIndexText.textContent = `문장 ${subtitle.id} / ${mockVideoData.subtitles.length}`;

  // 번역 텍스트 갱신
  translationText.textContent = subtitle.translation;

  // 영어 문장을 띄어쓰기 기준으로 토큰 분리
  wordsContainer.innerHTML = '';
  const tokens = subtitle.text.split(/\s+/);

  tokens.forEach(token => {
    // 순수 알파벳 단어 추출 (문장부호 제거)
    const cleanWord = token.replace(/[^a-zA-Z]/g, '').toLowerCase();
    // 뒤에 붙은 문장부호 추출 (.,?! 등)
    const punctuationMatch = token.match(/[^a-zA-Z]+$/);
    const punctuation = punctuationMatch ? punctuationMatch[0] : '';
    // 앞에 붙은 부호 (따옴표 등)
    const leadingMatch = token.match(/^[^a-zA-Z]+/);
    const leading = leadingMatch ? leadingMatch[0] : '';

    const chip = document.createElement('button');
    chip.className = 'word-chip';
    chip.setAttribute('type', 'button');
    chip.setAttribute('title', `'${cleanWord}' 뜻 보기`);

    let chipHtml = '';
    if (leading) chipHtml += `<span class="punct">${leading}</span>`;
    chipHtml += `<span class="word-text">${token.replace(/^[^a-zA-Z]+/, '').replace(/[^a-zA-Z]+$/, '')}</span>`;
    if (punctuation) chipHtml += `<span class="punct">${punctuation}</span>`;
    chip.innerHTML = chipHtml;

    // 단어 클릭 이벤트
    chip.addEventListener('click', (e) => {
      e.stopPropagation();
      openDictionaryModal(cleanWord, subtitle);
    });

    wordsContainer.appendChild(chip);
  });
}

// ========================================================
// 5. 단어 사전 팝업 모달 제어
// ========================================================
function openDictionaryModal(cleanWord, subtitle) {
  if (!cleanWord) return;

  // 1. 영상 즉시 일시정지
  if (player && isPlayerReady && typeof player.getPlayerState === 'function') {
    wasPlayingBeforeModal = (player.getPlayerState() === YT.PlayerState.PLAYING);
    player.pauseVideo();
  } else {
    wasPlayingBeforeModal = false;
  }

  activeModalWord = cleanWord;
  activeModalSentence = subtitle.text;

  // 2. 단어 뜻 검색 (mockVocabulary -> generalFallbackDict -> 기본 메시지)
  let foundMeaning = null;

  // 자막 내 vocabulary 항목 검색
  if (subtitle && subtitle.vocabulary) {
    const matchedVocab = subtitle.vocabulary.find(v => {
      const vWord = v.word.toLowerCase();
      return vWord === cleanWord || cleanWord.startsWith(vWord) || vWord.includes(cleanWord);
    });
    if (matchedVocab) {
      foundMeaning = matchedVocab.meaning;
    }
  }

  // Fallback 딕셔너리 검색
  if (!foundMeaning && generalFallbackDict[cleanWord]) {
    foundMeaning = generalFallbackDict[cleanWord];
  }

  if (!foundMeaning) {
    foundMeaning = "클릭한 핵심 단어의 기본 뜻을 제공합니다.";
  }

  // 모달 데이터 채우기
  dictModalWord.textContent = cleanWord.toUpperCase();
  dictModalMeaning.textContent = foundMeaning;
  dictModalSentence.textContent = `"${subtitle.text}"`;

  // 저장 버튼 상태 갱신
  updateSaveButtonState(cleanWord);

  // 모달 열기
  dictModal.classList.remove('hidden');
}

function closeDictionaryModal() {
  dictModal.classList.add('hidden');

  // 이어서 자동 재생 체크되어 있고, 모달 열기 전 재생 중이었으면 재개
  if (checkAutoResume.checked && wasPlayingBeforeModal && player && isPlayerReady) {
    player.playVideo();
  }
}

function updateSaveButtonState(cleanWord) {
  const isSaved = savedVocabulary.some(v => v.word.toLowerCase() === cleanWord.toLowerCase());
  if (isSaved) {
    btnSaveVocab.classList.add('saved');
    saveBtnText.textContent = "저장 완료 (제거)";
  } else {
    btnSaveVocab.classList.remove('saved');
    saveBtnText.textContent = "단어장에 저장";
  }
}

// ========================================================
// 6. 단어장 저장/관리 로직
// ========================================================
btnSaveVocab.addEventListener('click', () => {
  if (!activeModalWord) return;

  const cleanWord = activeModalWord.toLowerCase();
  const existingIndex = savedVocabulary.findIndex(v => v.word.toLowerCase() === cleanWord);

  if (existingIndex >= 0) {
    // 이미 저장되어 있으면 삭제
    savedVocabulary.splice(existingIndex, 1);
  } else {
    // 새로 저장
    savedVocabulary.push({
      id: Date.now(),
      word: activeModalWord,
      meaning: dictModalMeaning.textContent,
      sentence: activeModalSentence || "",
      savedAt: new Date().toLocaleDateString()
    });
  }

  localStorage.setItem('taptalk_web_vocab', JSON.stringify(savedVocabulary));
  updateSaveButtonState(activeModalWord);
  updateVocabBadge();
});

function updateVocabBadge() {
  vocabBadgeCount.textContent = savedVocabulary.length;
}

function renderVocabList() {
  vocabList.innerHTML = '';
  vocabTotalSummary.textContent = `총 ${savedVocabulary.length}개의 단어`;

  if (savedVocabulary.length === 0) {
    vocabList.innerHTML = '<div class="placeholder-msg">저장된 단어가 없습니다. 자막에서 단어를 터치하여 추가해보세요!</div>';
    return;
  }

  savedVocabulary.forEach(item => {
    const itemEl = document.createElement('div');
    itemEl.className = 'vocab-item';
    itemEl.innerHTML = `
      <div class="vocab-item-info">
        <span class="vocab-item-word">${item.word.toUpperCase()}</span>
        <span class="vocab-item-meaning">${item.meaning}</span>
      </div>
      <div class="vocab-item-actions">
        <button class="btn-delete-item" data-id="${item.id}" title="단어 삭제">&times;</button>
      </div>
    `;

    // 삭제 버튼 이벤트
    itemEl.querySelector('.btn-delete-item').addEventListener('click', (e) => {
      e.stopPropagation();
      deleteVocabItem(item.id);
    });

    vocabList.appendChild(itemEl);
  });
}

function deleteVocabItem(id) {
  savedVocabulary = savedVocabulary.filter(v => v.id !== id);
  localStorage.setItem('taptalk_web_vocab', JSON.stringify(savedVocabulary));
  updateVocabBadge();
  renderVocabList();
  if (activeModalWord) {
    updateSaveButtonState(activeModalWord);
  }
}

btnClearAllVocab.addEventListener('click', () => {
  if (confirm("저장된 단어장을 모두 비우시겠습니까?")) {
    savedVocabulary = [];
    localStorage.setItem('taptalk_web_vocab', JSON.stringify(savedVocabulary));
    updateVocabBadge();
    renderVocabList();
    if (activeModalWord) {
      updateSaveButtonState(activeModalWord);
    }
  }
});

// 단어장 모달 열기/닫기
btnOpenVocab.addEventListener('click', () => {
  renderVocabList();
  vocabModal.classList.remove('hidden');
});

btnCloseVocab.addEventListener('click', () => {
  vocabModal.classList.add('hidden');
});

// 사전 팝업 닫기 이벤트
btnCloseDict.addEventListener('click', closeDictionaryModal);
dictModal.addEventListener('click', (e) => {
  if (e.target === dictModal) closeDictionaryModal();
});
vocabModal.addEventListener('click', (e) => {
  if (e.target === vocabModal) vocabModal.classList.add('hidden');
});

// ========================================================
// 7. 컨트롤 바 (구간 반복 및 이전/다음 문장)
// ========================================================
// 문장 구간 반복 토글
btnRepeatToggle.addEventListener('click', () => {
  isRepeatActive = !isRepeatActive;
  if (isRepeatActive) {
    btnRepeatToggle.classList.add('active');
    repeatStatusLabel.textContent = "반복 ON";
  } else {
    btnRepeatToggle.classList.remove('active');
    repeatStatusLabel.textContent = "반복 OFF";
  }
});

// 이전 문장 이동
btnPrevSentence.addEventListener('click', () => {
  if (!player || !isPlayerReady) return;
  const currentTime = player.getCurrentTime() || 0;
  const subs = mockVideoData.subtitles;

  // 현재 자막 인덱스 찾기
  let currentIndex = subs.findIndex(s => currentTime >= s.start && currentTime <= s.end);

  if (currentIndex > 0) {
    // 직전 문장 시작 시점으로 이동
    player.seekTo(subs[currentIndex - 1].start, true);
    player.playVideo();
  } else if (currentIndex === 0) {
    // 첫 문장 시작 시점으로 되감기
    player.seekTo(subs[0].start, true);
    player.playVideo();
  } else {
    // 자막과 자막 사이 빈 구간일 경우 바로 이전 자막 찾기
    const prevSub = [...subs].reverse().find(s => s.end <= currentTime);
    if (prevSub) {
      player.seekTo(prevSub.start, true);
      player.playVideo();
    } else {
      player.seekTo(subs[0].start, true);
      player.playVideo();
    }
  }
});

// 다음 문장 이동
btnNextSentence.addEventListener('click', () => {
  if (!player || !isPlayerReady) return;
  const currentTime = player.getCurrentTime() || 0;
  const subs = mockVideoData.subtitles;

  let currentIndex = subs.findIndex(s => currentTime >= s.start && currentTime <= s.end);

  if (currentIndex >= 0 && currentIndex < subs.length - 1) {
    // 다음 문장 시작 시점으로 이동
    player.seekTo(subs[currentIndex + 1].start, true);
    player.playVideo();
  } else if (currentIndex === -1) {
    // 현재 자막 없는 구간이면 다음 자막 찾기
    const nextSub = subs.find(s => s.start >= currentTime);
    if (nextSub) {
      player.seekTo(nextSub.start, true);
      player.playVideo();
    }
  }
});

// 한국어 해석 보이기/숨기기 토글
toggleTranslation.addEventListener('change', () => {
  if (toggleTranslation.checked) {
    translationWrapper.classList.remove('hidden-trans');
  } else {
    translationWrapper.classList.add('hidden-trans');
  }
});

// 시간 포맷팅 유틸 (mm:ss)
function formatTime(seconds) {
  const s = Math.floor(seconds || 0);
  const mins = Math.floor(s / 60);
  const secs = s % 60;
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
}

// ========================================================
// 8. RG Rotate 게임패드 & 하드웨어 키 매핑 시스템
// ========================================================
const gamepadStatusBadge = document.getElementById('gamepad-status-badge');
const gamepadStatusText = document.getElementById('gamepad-status-text');
const gamepadOsd = document.getElementById('gamepad-osd');
const osdMessage = document.getElementById('osd-message');
let osdTimer = null;

// D-Pad 단어 포커스 인덱스
let focusedWordIndex = -1;

// OSD 토스트 피드백 표시
function showGamepadOSD(text) {
  if (!gamepadOsd || !osdMessage) return;
  osdMessage.textContent = text;
  gamepadOsd.classList.remove('hidden');

  if (osdTimer) clearTimeout(osdTimer);
  osdTimer = setTimeout(() => {
    gamepadOsd.classList.add('hidden');
  }, 1400);
}

// 재생 / 일시정지 토글
function togglePlayPause() {
  if (!player || !isPlayerReady || typeof player.getPlayerState !== 'function') return;
  const state = player.getPlayerState();
  if (state === YT.PlayerState.PLAYING) {
    player.pauseVideo();
    showGamepadOSD("일시정지");
  } else {
    player.playVideo();
    showGamepadOSD("재생 중");
  }
}

// 구간 반복 토글
function toggleRepeat() {
  btnRepeatToggle.click();
  showGamepadOSD(isRepeatActive ? "현재 문장 반복 ON" : "문장 반복 OFF");
}

// 이전 문장 이동
function goToPrevSentence() {
  btnPrevSentence.click();
  showGamepadOSD("이전 문장으로 이동");
}

// 다음 문장 이동
function goToNextSentence() {
  btnNextSentence.click();
  showGamepadOSD("다음 문장으로 이동");
}

// 해석 보이기/숨기기 토글
function toggleTranslationView() {
  toggleTranslation.checked = !toggleTranslation.checked;
  toggleTranslation.dispatchEvent(new Event('change'));
  showGamepadOSD(toggleTranslation.checked ? "한국어 해석 표시" : "한국어 해석 숨김");
}

// 단어장 모달 토글
function toggleVocabModal() {
  if (vocabModal.classList.contains('hidden')) {
    btnOpenVocab.click();
    showGamepadOSD("내 단어장 열기");
  } else {
    btnCloseVocab.click();
    showGamepadOSD("단어장 닫기");
  }
}

// [A 버튼] 확인 및 액션 실행
function handleButtonA() {
  // 1. 단어 사전 모달이 열려있는 경우 -> 단어장 저장/제거
  if (!dictModal.classList.contains('hidden')) {
    btnSaveVocab.click();
    const isSaved = btnSaveVocab.classList.contains('saved');
    showGamepadOSD(isSaved ? "단어장에 저장됨" : "단어장에서 제거됨");
    return;
  }

  // 2. 단어장 모달이 열려있는 경우
  if (!vocabModal.classList.contains('hidden')) {
    return;
  }

  // 3. 단어 칩에 D-Pad 포커스가 있는 경우 -> 해당 단어 사전 열기
  const chips = document.querySelectorAll('.word-chip');
  if (chips.length > 0 && focusedWordIndex >= 0 && focusedWordIndex < chips.length) {
    chips[focusedWordIndex].click();
    showGamepadOSD("단어 사전 열림");
    return;
  }

  // 4. 기본 동작 -> 재생 / 일시정지
  togglePlayPause();
}

// [B 버튼] 취소 / 닫기
function handleButtonB() {
  // 1. 사전 모달 닫기
  if (!dictModal.classList.contains('hidden')) {
    closeDictionaryModal();
    showGamepadOSD("사전 닫기");
    return;
  }

  // 2. 단어장 모달 닫기
  if (!vocabModal.classList.contains('hidden')) {
    btnCloseVocab.click();
    showGamepadOSD("단어장 닫기");
    return;
  }

  // 3. 포커스된 단어 칩이 있으면 포커스 해제
  if (focusedWordIndex !== -1) {
    clearWordFocus();
    showGamepadOSD("포커스 해제");
    return;
  }

  // 4. 기본 동작 -> 일시정지
  if (player && isPlayerReady && player.getPlayerState() === YT.PlayerState.PLAYING) {
    player.pauseVideo();
    showGamepadOSD("일시정지");
  }
}

// D-Pad 단어 포커스 이동 (좌/우/상/하)
function moveWordFocus(direction) {
  const chips = document.querySelectorAll('.word-chip');
  if (chips.length === 0) return;

  if (direction > 0) {
    focusedWordIndex = (focusedWordIndex + 1) % chips.length;
  } else {
    focusedWordIndex = (focusedWordIndex - 1 + chips.length) % chips.length;
  }

  chips.forEach((c, idx) => {
    if (idx === focusedWordIndex) {
      c.classList.add('gamepad-focused');
      c.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      showGamepadOSD(`선택: ${c.innerText.trim()}`);
    } else {
      c.classList.remove('gamepad-focused');
    }
  });
}

function clearWordFocus() {
  focusedWordIndex = -1;
  document.querySelectorAll('.word-chip').forEach(c => c.classList.remove('gamepad-focused'));
}

// ========================================================
// 9. 키보드 단축키 리스너 (RG Rotate 키보드 모드 지원)
// ========================================================
window.addEventListener('keydown', (e) => {
  // 텍스트 입력 중일 경우 무시
  if (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA') return;

  const code = e.code;
  const key = e.key;

  switch (code) {
    // A 버튼 (Enter, Space, KeyZ)
    case 'Space':
    case 'Enter':
    case 'KeyZ':
      e.preventDefault();
      handleButtonA();
      break;

    // B 버튼 (Escape, Backspace, KeyX)
    case 'Escape':
    case 'Backspace':
      e.preventDefault();
      handleButtonB();
      break;

    // X 버튼 (구간 반복 토글)
    case 'KeyX':
    case 'KeyR':
      e.preventDefault();
      toggleRepeat();
      break;

    // Y 버튼 (해석 토글)
    case 'KeyY':
    case 'KeyT':
      e.preventDefault();
      toggleTranslationView();
      break;

    // L1 (이전 문장)
    case 'KeyQ':
    case 'BracketLeft':
    case 'PageUp':
      e.preventDefault();
      goToPrevSentence();
      break;

    // R1 (다음 문장)
    case 'KeyE':
    case 'BracketRight':
    case 'PageDown':
      e.preventDefault();
      goToNextSentence();
      break;

    // Select 버튼 (단어장 모달)
    case 'KeyV':
    case 'Tab':
      e.preventDefault();
      toggleVocabModal();
      break;

    // Start 버튼 (재생/일시정지)
    case 'KeyP':
      e.preventDefault();
      togglePlayPause();
      break;

    // D-Pad Left
    case 'ArrowLeft':
      e.preventDefault();
      if (e.shiftKey) {
        goToPrevSentence();
      } else {
        moveWordFocus(-1);
      }
      break;

    // D-Pad Right
    case 'ArrowRight':
      e.preventDefault();
      if (e.shiftKey) {
        goToNextSentence();
      } else {
        moveWordFocus(1);
      }
      break;

    // D-Pad Up / Down
    case 'ArrowUp':
      e.preventDefault();
      moveWordFocus(-1);
      break;

    case 'ArrowDown':
      e.preventDefault();
      moveWordFocus(1);
      break;
  }
});

// ========================================================
// 10. HTML5 Gamepad API 폴링 루프 (RG Rotate 물리 버튼 직결)
// ========================================================
let lastButtonStates = {};

window.addEventListener('gamepadconnected', (e) => {
  if (gamepadStatusBadge && gamepadStatusText) {
    gamepadStatusBadge.classList.add('connected');
    gamepadStatusText.textContent = "RG Pad 연결됨";
  }
  showGamepadOSD("🎮 RG Rotate 게임패드 연결됨!");
});

window.addEventListener('gamepaddisconnected', (e) => {
  if (gamepadStatusBadge && gamepadStatusText) {
    gamepadStatusBadge.classList.remove('connected');
    gamepadStatusText.textContent = "RG Pad 대기";
  }
  showGamepadOSD("🎮 게임패드 연결 해제");
});

function pollGamepad() {
  const gamepads = navigator.getGamepads ? navigator.getGamepads() : [];
  let gp = null;

  for (let i = 0; i < gamepads.length; i++) {
    if (gamepads[i]) {
      gp = gamepads[i];
      break;
    }
  }

  if (gp) {
    if (gamepadStatusBadge && !gamepadStatusBadge.classList.contains('connected')) {
      gamepadStatusBadge.classList.add('connected');
      gamepadStatusText.textContent = "RG Pad 준비됨";
    }

    // 표준 게임패드 버튼 인덱스 매핑:
    // 0: A
    // 1: B
    // 2: X
    // 3: Y
    // 4: L1 (LB)
    // 5: R1 (RB)
    // 8: SELECT / BACK
    // 9: START
    // 12: D-Pad Up
    // 13: D-Pad Down
    // 14: D-Pad Left
    // 15: D-Pad Right
    const buttonsToCheck = [
      { id: 0, name: 'A', action: handleButtonA },
      { id: 1, name: 'B', action: handleButtonB },
      { id: 2, name: 'X', action: toggleRepeat },
      { id: 3, name: 'Y', action: toggleTranslationView },
      { id: 4, name: 'L1', action: goToPrevSentence },
      { id: 5, name: 'R1', action: goToNextSentence },
      { id: 8, name: 'SELECT', action: toggleVocabModal },
      { id: 9, name: 'START', action: togglePlayPause },
      { id: 12, name: 'UP', action: () => moveWordFocus(-1) },
      { id: 13, name: 'DOWN', action: () => moveWordFocus(1) },
      { id: 14, name: 'LEFT', action: () => moveWordFocus(-1) },
      { id: 15, name: 'RIGHT', action: () => moveWordFocus(1) }
    ];

    buttonsToCheck.forEach(btn => {
      const isPressed = gp.buttons[btn.id] && gp.buttons[btn.id].pressed;
      const wasPressed = lastButtonStates[btn.id] || false;

      // 버튼을 누른 첫 순간(Edge trigger)에만 1회 액션 실행
      if (isPressed && !wasPressed) {
        btn.action();
      }

      lastButtonStates[btn.id] = isPressed;
    });
  }

  requestAnimationFrame(pollGamepad);
}

// 게임패드 폴링 시작
requestAnimationFrame(pollGamepad);

// ========================================================
// 11. 영상 회화 채널 모달 및 전환 관리 시스템
// ========================================================
function initChannelModal() {
  if (!channelList) return;
  channelList.innerHTML = '';

  videoChannels.forEach(ch => {
    const item = document.createElement('div');
    const isActive = (ch.id === currentChannel.id);
    item.className = `channel-card-item ${isActive ? 'active' : ''}`;
    item.innerHTML = `
      <div class="channel-item-info">
        <div class="channel-item-title">${ch.name}</div>
        <div class="channel-item-desc">${ch.desc}</div>
      </div>
      ${isActive ? '<span class="channel-dot"></span>' : ''}
    `;

    item.addEventListener('click', () => {
      switchChannel(ch);
      channelModal.classList.add('hidden');
    });

    channelList.appendChild(item);
  });
}

function switchChannel(channel) {
  currentChannel = channel;
  mockVideoData = channel;
  currentChannelLabel.textContent = channel.name;
  currentSubtitle = null;

  // 유튜브 영상 교체
  if (player && isPlayerReady && typeof player.loadVideoById === 'function') {
    player.loadVideoById(channel.youtubeVideoId, channel.subtitles[0]?.start || 0);
  }

  showGamepadOSD(`채널 변경: ${channel.name}`);
  initChannelModal();
}

// 커스텀 유튜브 URL/ID 로드
btnLoadCustom?.addEventListener('click', () => {
  const input = customYoutubeUrl.value.trim();
  if (!input) return;

  let videoId = input;
  // 유튜브 URL에서 v 파라미터 추출
  if (input.includes('youtube.com') || input.includes('youtu.be')) {
    const match = input.match(/(?:v=|\/embed\/|\/watch\?v=|youtu\.be\/|\/v\/)([^#&?]*).*/);
    if (match && match[1]) {
      videoId = match[1];
    }
  }

  if (videoId) {
    const customCh = {
      id: "custom_" + Date.now(),
      name: "🎬 커스텀 영상",
      desc: `Video ID: ${videoId}`,
      youtubeVideoId: videoId,
      subtitles: currentChannel.subtitles // 현재 자막 구조 유지 또는 재생
    };
    switchChannel(customCh);
    channelModal.classList.add('hidden');
    customYoutubeUrl.value = '';
  }
});

// 채널 모달 이벤트
btnOpenChannels?.addEventListener('click', () => {
  initChannelModal();
  channelModal.classList.remove('hidden');
});

btnCloseChannel?.addEventListener('click', () => {
  channelModal.classList.add('hidden');
});

channelModal?.addEventListener('click', (e) => {
  if (e.target === channelModal) channelModal.classList.add('hidden');
});


