/**
 * header.js
 * 의미:
 * - header fragment 동작(카테고리 드롭다운, 검색 레이어, 인기검색어, 알림 모달)을 제어합니다.
 *
 * 경로 메모:
 * - 폴더 구조를 바꾸면 아래 HTML 스크립트 경로를 함께 수정해야 합니다.
 *   <script src="js/header.js"></script>
 */
'use strict';

(() => {
  if (window.__goodeeHeaderInitialized) return;
  window.__goodeeHeaderInitialized = true;

  window.csrfToken = document.querySelector("meta[name='_csrf']")?.content;
  const hasHeaderUI = document.querySelector('.gh') || document.querySelector('.cat-strip');
  if (!hasHeaderUI) return;

  const RECENT_SEARCHES_KEY = 'goodee_recent_search_terms';
  const RECENT_SEARCHES_LIMIT = 5;
  const RECENT_SEARCHES_LABEL_LIMIT = 8;

  const state = {
    catDropdown: {
      open: false,
      activeKey: 'all',
      activeGroupIndex: 0,
      activeSubIndex: 0,
    },
    search: {
      open: false,
      showAllPopular: false,
      recentTerms: [],
      // 실시간 인기 검색어
      realtimeTerms: [],
      pollTimer: null,
      POLL_DELAY: 10000,
      lastRealtimeHash: '',
    },
    hot: {
      // 주간 인기 검색어
      weeklyTerms: [],
      currentIndex: 9,
      open: false,
      timer: null,
      DELAY: 5000,
    },
    notify: {
      open: false,
      count: 0,
      items: [], // 1. 더미 데이터 삭제 (빈 배열로 시작)
      page: 0,
      size: 10,
      hasMore : true,
      isLoading: false,
    },
  };

  // 페이지 로드 시 장바구니 배지 초기화
  function initCartBadge() {
    const badge = document.querySelector('.gh__cart-badge');
    if (!badge) return;

    // 비로그인이면 요청 안 함
    if (badge.dataset.auth !== 'true') return;

    fetch('/api/cart/count')
        .then(res => res.ok ? res.json() : null)
        .then(count => {
          if (count != null && count > 0) {
            badge.textContent = count;
            badge.style.display = '';
          }
        })
        .catch(() => {});
  }

  // 하드코딩 카테고리
  const CATEGORY_TREE = {
    all: {
      title: '전체 카테고리',
      url: '/products',
      groups: [
        {
          major: 'USB/디지털/가전',
          icon: 'fas fa-bolt',
          url: '/products?categoryCode=10',
          items: [
            { label: 'USB',     url: '/products?categoryCode=1010' },
            { label: '보조배터리', url: '/products?categoryCode=1020' },
            { label: '선풍기',  url: '/products?categoryCode=1030' },
            { label: '가습기',  url: '/products?categoryCode=1040' },
          ],
        },
        {
          major: '가방/의류',
          icon: 'fas fa-shopping-bag',
          url: '/products?categoryCode=20',
          items: [
            { label: '가방', url: '/products?categoryCode=2010' },
            { label: '지갑', url: '/products?categoryCode=2020' },
            { label: '모자', url: '/products?categoryCode=2030' },
          ],
        },
        {
          major: '가정/생활용품',
          icon: 'fas fa-couch',
          url: '/products?categoryCode=30',
          items: [
            { label: '우산', url: '/products?categoryCode=3010' },
            { label: '시계', url: '/products?categoryCode=3020' },
            { label: '담요', url: '/products?categoryCode=3030' },
          ],
        },
        {
          major: '텀블러/주방용품',
          icon: 'fas fa-mug-hot',
          url: '/products?categoryCode=40',
          items: [
            { label: '텀블러',  url: '/products?categoryCode=4010' },
            { label: '종이컵',  url: '/products?categoryCode=4020' },
            { label: '보관용기', url: '/products?categoryCode=4030' },
            { label: '수저세트', url: '/products?categoryCode=4040' },
          ],
        },
        {
          major: '사무용품',
          icon: 'fas fa-pencil-alt',
          url: '/products?categoryCode=50',
          items: [
            { label: '볼펜',    url: '/products?categoryCode=5010' },
            { label: '포스트잇', url: '/products?categoryCode=5020' },
            { label: '다이어리', url: '/products?categoryCode=5030' },
          ],
        },
      ],
    },
  };

  function clamp(val, min, max) {
    return Math.max(min, Math.min(max, val));
  }

  function escapeHtml(value) {
    return String(value)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }

  function escapeAttr(value) {
    return escapeHtml(value);
  }

  // recent-search최근 검색어 전용 로직
  function loadRecentSearches() {
    try {
      const parsed = JSON.parse(localStorage.getItem(RECENT_SEARCHES_KEY) || '[]');
      return Array.isArray(parsed)
        ? parsed.filter((term) => typeof term === 'string' && term.trim() !== '')
        : [];
    } catch (error) {
      return [];
    }
  }

  function saveRecentSearches(terms) {
    try {
      localStorage.setItem(RECENT_SEARCHES_KEY, JSON.stringify(terms));
    } catch (error) {
    }
  }

  function clearRecentSearches() {
    state.search.recentTerms = [];
    try {
      localStorage.removeItem(RECENT_SEARCHES_KEY);
    } catch (error) {
    }
  }

  function removeRecentSearch(termToRemove) {
    state.search.recentTerms = state.search.recentTerms.filter((term) => term !== termToRemove);
    saveRecentSearches(state.search.recentTerms);
  }

  function formatRecentSearchLabel(term) {
    const chars = Array.from(String(term || ''));
    if (chars.length <= RECENT_SEARCHES_LABEL_LIMIT) return term;
    return chars.slice(0, RECENT_SEARCHES_LABEL_LIMIT).join('') + '...';
  }

  function addRecentSearch(keyword) {
    const normalized = String(keyword || '').trim();
    if (!normalized) return;

    state.search.recentTerms = [
      normalized,
      ...state.search.recentTerms.filter((term) => term !== normalized),
    ].slice(0, RECENT_SEARCHES_LIMIT);

    saveRecentSearches(state.search.recentTerms);
    renderSearchLayer();
  }

  // 날짜, 시간 표기
  function formatDate(dateString) {
      if (!dateString) return "";

      const d = new Date(dateString);

      // 연도, 월, 일, 시, 분 추출
      const year = d.getFullYear(); // 2026
      const month = String(d.getMonth() + 1).padStart(2, '0');
      const day = String(d.getDate()).padStart(2, '0');
      const hours = String(d.getHours()).padStart(2, '0');
      const minutes = String(d.getMinutes()).padStart(2, '0');

      // 형식: 2026-04-06 15:06
      return `${year}-${month}-${day} ${hours}:${minutes}`;
  }

  // 상대 날짜, 시간 표기
  function formatRelativeDate(dateString) {
      if (!dateString) return "";

      const referenceDate = new Date(dateString);
      const now = new Date();

      // 두 시간의 차이 (밀리초 단위)
      const diff = now - referenceDate;

      // 시간 단위 정의 (초, 분, 시, 일, 월)
      const seconds = Math.floor(diff / 1000);
      const minutes = Math.floor(seconds / 60);
      const hours = Math.floor(minutes / 60);
      const days = Math.floor(hours / 24);
      const months = Math.floor(days / 30);

      // 1. 방금 전 (1분 미만)
      if (seconds < 60) {
          return "방금 전";
      }
      // 2. n분 전 (1시간 미만)
      if (minutes < 60) {
          return `${minutes}분 전`;
      }
      // 3. n시간 전 (24시간 미만)
      if (hours < 24) {
          return `${hours}시간 전`;
      }
      // 4. n일 전 (7일 미만)
      if (days < 7) {
          return `${days}일 전`;
      }
      // 5. n주 전 (1달 미만)
      if (days < 30) {
          const weeks = Math.floor(days / 7);
          return `${weeks}주일 전`;
      }
      // 6. 1달 전 (2달 미만)
      if (months === 1) {
          return "한달 전";
      }
      // 7. 2달 이상 -> 날짜 풀 포맷 출력 (또는 "오래 전")
      if (months >= 2) {
          // 이전에 만든 년-월-일 포맷 재사용
          return formatDate(dateString);
          // 만약 단순하게 하고 싶다면 return "오래 전";
//          return '오래 전';
      }

      return dateString;
  }

  function renderTrendMarkup(term) {
    if (term.trend === 'new') return 'NEW';
    if (term.trend === 'up') return `▲ ${term.count}`;
    if (term.trend === 'down') return `▼ ${term.count}`;
    return '-';
  }

  function formatPopularKeywordLabel(keyword) {
    const chars = Array.from(String(keyword || ''));
    if (chars.length <= 10) return keyword;
    return chars.slice(0, 10).join('') + '...';
  }

  function formatHotKeywordLabel(keyword) {
    const chars = Array.from(String(keyword || ''));
    if (chars.length <= 8) return keyword;
    return chars.slice(0, 8).join('') + '...';
  }

  // 실시간 인기 검색어
  function normalizeRealtimeTerms(items) {
    if (!Array.isArray(items)) return [];

    return items
      .filter((item) => item && item.keyword)
      .map((item) => ({
        keyword: String(item.keyword || '').trim(),
        trend: ['new', 'up', 'down', 'same'].includes(item.trend) ? item.trend : 'same',
        count: Number(item.count) || 0,
        searchCount: Number(item.searchCount) || 0,
      }))
      .filter((item) => item.keyword !== '');
  }

  // 주간 인기 검색어
  function normalizeWeeklyTerms(items) {
    if (!Array.isArray(items)) return [];

    return items
      .map((item) => String(item || '').trim())
      .filter((item) => item !== '')
      .map((keyword) => ({
        keyword,
        trend: 'same',
        count: 0,
      }));
  }

  // 실시간 인기 검색어
  async function fetchRealtimePopularTerms() {
    try {
      const response = await axios.get('/api/search/popular/realtime');
      const items = normalizeRealtimeTerms(response.data?.data);
      const nextHash = JSON.stringify(items);

      if (nextHash === state.search.lastRealtimeHash) return;

      state.search.lastRealtimeHash = nextHash;
      state.search.realtimeTerms = items;
      renderSearchLayer();
    } catch (error) {
      console.error('실시간 인기 검색어 조회 실패', error);
    }
  }

  // 주간 인기 검색어
  async function fetchWeeklyPopularTerms(retryCount = 0) {
    try {
      const response = await axios.get('/api/search/popular/weekly');
      const items = normalizeWeeklyTerms(response.data?.data);

      if (!items.length && retryCount < 2) {
        setTimeout(() => {
          fetchWeeklyPopularTerms(retryCount + 1);
        }, 500);
        return;
      }

      state.hot.weeklyTerms = items;
      state.hot.currentIndex = 0;
      renderHotWidget();
    } catch (error) {
      if (retryCount < 2) {
        setTimeout(() => {
          fetchWeeklyPopularTerms(retryCount + 1);
        }, 500);
        return;
      }

      console.error('주간 인기 검색어 조회 실패', error);
    }
  }

  // 실시간 인기 검색어
  function startRealtimePopularPolling() {
    if (state.search.pollTimer) return;

    fetchRealtimePopularTerms();
    state.search.pollTimer = setInterval(() => {
      fetchRealtimePopularTerms();
    }, state.search.POLL_DELAY);
  }

  // 실시간 인기 검색어
  function stopRealtimePopularPolling() {
    if (!state.search.pollTimer) return;

    clearInterval(state.search.pollTimer);
    state.search.pollTimer = null;
  }

  function renderCatDropdown() {
    const panel = document.getElementById('v3CatMega');
    const tree = document.getElementById('v3CatMegaTree');
    if (!panel || !tree) return;

    const data = CATEGORY_TREE[state.catDropdown.activeKey] || CATEGORY_TREE.all;
    const groups = Array.isArray(data.groups) ? data.groups : [];
    const safeGroupIdx = clamp(state.catDropdown.activeGroupIndex, 0, Math.max(groups.length - 1, 0));
    state.catDropdown.activeGroupIndex = safeGroupIdx;

    const activeGroup = groups[safeGroupIdx] || { items: [] };
    const activeItems = Array.isArray(activeGroup.items) ? activeGroup.items : [];
    const safeSubIdx = clamp(state.catDropdown.activeSubIndex, 0, Math.max(activeItems.length - 1, 0));
    state.catDropdown.activeSubIndex = safeSubIdx;

    panel.classList.toggle('is-open', state.catDropdown.open);
    panel.setAttribute('aria-hidden', String(!state.catDropdown.open));

    document.querySelectorAll('.cat-trigger').forEach((trigger) => {
      const isActive = state.catDropdown.open && trigger.dataset.catKey === state.catDropdown.activeKey;
      trigger.classList.toggle('is-open', isActive);
      trigger.setAttribute('aria-expanded', String(isActive));
    });

    tree.innerHTML = `
      <div class="cat-tree-root">
        <a href="${escapeAttr(data.url)}" class="cat-tree-root__link">
          <span class="cat-tree-root__label">${escapeHtml(data.title)}</span>
        </a>
        <div class="cat-tree-root__quick" aria-label="메인 상품 바로가기">
          <a href="#v3BestCatalogGrid" class="cat-tree-root__quick-item">BEST 100</a>
          <a href="#v3CatalogGrid" class="cat-tree-root__quick-item">추천 상품</a>
        </div>
      </div>
      <div class="cat-tree-browser">
        <div class="cat-tree-majors">
          ${groups.map((group, idx) => `
            <a
              href="${escapeAttr(group.url)}"
              class="cat-tree-row__major ${idx === state.catDropdown.activeGroupIndex ? 'is-active' : ''}"
              data-cat-group="${idx}"
            >
              <i class="${escapeAttr(group.icon || 'fas fa-folder')}" aria-hidden="true"></i>
              <span>${escapeHtml(group.major)}</span>
            </a>
          `).join('')}
        </div>
        <section class="cat-tree-detail">
          <div class="cat-tree-row__subs">
            ${activeItems.map((item, idx) => `
              <a href="${escapeAttr(item.url)}" class="cat-tree-row__sub ${idx === state.catDropdown.activeSubIndex ? 'is-active' : ''}" data-cat-sub="${idx}">${escapeHtml(item.label)}</a>
            `).join('')}
          </div>
        </section>
      </div>
    `;
  }

  function renderSearchLayer() {
    const layer = document.getElementById('ghSearchLayer');
    const recentList = document.getElementById('ghRecentList');
    const recentEmpty = document.getElementById('ghRecentEmpty');
    const popularList = document.getElementById('ghPopularList');
    const popularToggleBtn = document.getElementById('ghPopularToggleBtn');
    if (!layer || !recentList || !recentEmpty || !popularList || !popularToggleBtn) return;

    layer.classList.toggle('is-open', state.search.open);
    layer.setAttribute('aria-hidden', String(!state.search.open));

    // recent-search 최근 검색어는 저장값 원문 유지, 표시만 말줄임 처리
    recentList.innerHTML = state.search.recentTerms.map((term) => `
      <li class="gh-search-layer__recent-item">
        <button type="button" class="gh-search-layer__term-btn" data-search-term="${escapeAttr(term)}">${escapeHtml(formatRecentSearchLabel(term))}</button>
        <button type="button" class="gh-search-layer__delete" data-delete-term="${escapeAttr(term)}" aria-label="${escapeAttr(term)} 삭제">
          <i class="fas fa-times" aria-hidden="true"></i>
        </button>
      </li>
    `).join('');


    recentEmpty.hidden = state.search.recentTerms.length > 0;

    // 접힌 상태는 5개, 펼친 상태는 10개 슬롯
    const visibleCount = state.search.showAllPopular ? 10 : 5;
    const popularSlots = Array.from({ length: visibleCount }, (_, idx) => state.search.realtimeTerms[idx] ?? null);
    popularList.innerHTML = popularSlots.map((term, idx) => {
      if (!term) {
        return `
      <li class="gh-search-layer__popular-item">
        <div class="gh-search-layer__popular-btn is-empty" aria-hidden="true">
          <span class="gh-search-layer__rank">${idx + 1}</span>
          <span class="gh-search-layer__keyword">-</span>
          <span class="gh-search-layer__trend gh-search-layer__trend--same">-</span>
        </div>
      </li>
    `;
      }

      return `
      <li class="gh-search-layer__popular-item">
        <button type="button" class="gh-search-layer__popular-btn" data-search-term="${escapeAttr(term.keyword)}">
          <span class="gh-search-layer__rank">${idx + 1}</span>
          <span class="gh-search-layer__keyword">${escapeHtml(formatPopularKeywordLabel(term.keyword))}</span>
          <span class="gh-search-layer__trend gh-search-layer__trend--${escapeAttr(term.trend)}">
            ${renderTrendMarkup(term)}
          </span>
        </button>
      </li>
    `;
    }).join('');

    popularToggleBtn.hidden = false;
    popularToggleBtn.removeAttribute('aria-hidden');
    popularToggleBtn.textContent = state.search.showAllPopular ? '접기' : '더보기';
    popularToggleBtn.setAttribute('aria-expanded', String(state.search.showAllPopular));
  }

  // 주간 인기 검색어
  function renderHotWidget() {
    const widget = document.getElementById('ghHotWidget');
    const panel = document.getElementById('ghHotPanel');
    const triggerBtn = document.getElementById('ghHotTriggerBtn');
    const current = document.getElementById('ghHotCurrent');
    const list = document.getElementById('ghHotList');
    if (!widget || !panel || !triggerBtn || !current || !list) return;

    // 주간 인기 검색어
    const weeklyTerms = state.hot.weeklyTerms;
    const term = weeklyTerms[state.hot.currentIndex];
    const rankEl = current.querySelector('.gh-hot__rank');
    const keywordEl = current.querySelector('.gh-hot__keyword');

    if (rankEl && keywordEl) {
      rankEl.textContent = term ? `${state.hot.currentIndex + 1}위` : '1위';
      keywordEl.textContent = term ? formatHotKeywordLabel(term.keyword) : '-';
    }

    widget.classList.toggle('is-open', state.hot.open);
    panel.setAttribute('aria-hidden', String(!state.hot.open));
    triggerBtn.setAttribute('aria-expanded', String(state.hot.open));

    list.innerHTML = weeklyTerms.map((item, idx) => `
      <li class="gh-hot__list-item">
        <button type="button" class="gh-hot__list-btn" data-hot-term="${escapeAttr(item.keyword)}">
          <span class="gh-hot__list-rank">${idx + 1}위</span>
          <span class="gh-hot__list-keyword">${escapeHtml(formatHotKeywordLabel(item.keyword))}</span>
        </button>
      </li>
    `).join('');
  }

  function renderNotifyModal() {
    const modal = document.getElementById('ghNotifyModal');
    const trigger = document.getElementById('ghNotifyBtn');
    const actions = document.getElementById('ghNotifyActions');
    if (!modal || !trigger) return;

    modal.classList.toggle('is-open', state.notify.open);
    modal.setAttribute('aria-hidden', String(!state.notify.open));
    trigger.setAttribute('aria-expanded', String(state.notify.open));

    const isLoggedIn = document.getElementById('isLoggedIn')?.value === 'true';

    if (!state.notify.open) return; // 닫힐 때는 데이터 패치 안 함

    if (!isLoggedIn) {
      const list = document.getElementById('ghNotifyList');
      if(list) list.innerHTML = `<p class="gh-notify-empty">로그인 후 확인해주세요.</p>`;
      return;
    }

    if (actions) {
        actions.hidden = !(state.notify.items.length > 0 && state.notify.count > 0);
    }

    // 모달을 열 때 1페이지부터 새롭게 데이터를 로드합니다.
    loadNotifyItems(true);
  }

  function renderNotifyBadge() {
    const btn = document.getElementById('ghNotifyBtn');
    if (!btn) return;

    let badge = btn.querySelector('.gh__notify-badge');

    if (state.notify.count > 0) {
      const notifyCount = state.notify.count;
      if (!badge) {
        badge = document.createElement('em');
        badge.className = 'gh__notify-badge';
        btn.appendChild(badge);
      }
      badge.textContent = notifyCount > 99 ? '99+' : notifyCount;
    } else {
      badge?.remove();
    }
  }

  function setCategoryOpen(open) {
    state.catDropdown.open = open;
    renderCatDropdown();
  }

  function openCategory(key) {
    state.catDropdown.open = true;
    state.catDropdown.activeKey = key || 'all';
    state.catDropdown.activeGroupIndex = 0;
    state.catDropdown.activeSubIndex = 0;
    renderCatDropdown();
  }

  function closeCategory() {
    state.catDropdown.open = false;
    renderCatDropdown();
  }

  function setSearchOpen(open) {
    state.search.open = open;
    renderSearchLayer();
    if (open) {
      startRealtimePopularPolling();
    } else {
      stopRealtimePopularPolling();
    }
  }

  function setHotOpen(open) {
    state.hot.open = open;
    renderHotWidget();
  }

  // 알림

  async function loadNotifyItems(isReset = false) {
    // 이미 로딩 중이거나 더 이상 불러올 데이터가 없으면 중단
    if (state.notify.isLoading || (!isReset && !state.notify.hasMore)) return;

    if (isReset) {
      state.notify.page = 0;
      state.notify.hasMore = true;
      // 부드러운 UI를 위해 기존 데이터를 당장 비우지 않아도 좋습니다.
    }

    state.notify.isLoading = true;
    try {
      const response = await axios.get(`/api/notice/my/list?page=${state.notify.page}&size=${state.notify.size}`);

      if (response.status === 200) {
        const { content, hasNext } = response.data.data; // 백엔드에서 변경한 구조
        if (isReset) {
          state.notify.items = content;
        } else {
          // 기존 목록에 새 데이터 이어붙이기
          state.notify.items = [...state.notify.items, ...content];
        }

        state.notify.hasMore = hasNext;
        state.notify.page += 1;

        renderNotifyListInner(); // 실제 DOM을 그리는 함수 호출
      }
    } catch (error) {
      console.error("알림 목록 로드 실패", error);
      console.error("서비스 에러인가? ", error.response?.data.message);
    } finally {
      state.notify.isLoading = false;
    }
  }

  function renderNotifyListInner() {
    const list = document.getElementById('ghNotifyList');
    if (!list) return;

    if (state.notify.items.length === 0) {
      list.innerHTML = `<p class="gh-notify-empty">알림이 없습니다.</p>`;
      return;
    }

    // 기존 map -> join('') 로직 그대로 사용
    list.innerHTML = state.notify.items.map((item) => {
      const inner = `
        <div class="gh-notify-item__body">
          <div class="gh-notify-item__top">
            <span class="gh-notify-item__badge">${escapeHtml(item.type)}</span>
            ${item.important ? '<span class="gh-notify-item__important" aria-label="중요">🔴</span>' : ''}
            <span class="gh-notify-item__time">${escapeHtml(formatRelativeDate(item.created))}</span>
            <button class="gh-notify-item__delete" aria-label="삭제" onclick="event.preventDefault()">✕</button>
          </div>
          <div class="gh-notify-item__title-row">
            <p class="gh-notify-item__title">${escapeHtml(item.title)}</p>
            ${!item.read ? '<span class="gh-notify-item__unread" aria-label="읽지 않음"></span>' : ''}
          </div>
          <p class="gh-notify-item__desc">${escapeHtml(item.content)}</p>
        </div>
      `;

      const commonAttrs = item.recipientId != null ? `class="gh-notify-item" data-id="${escapeAttr(item.recipientId)}"` : '';

      return item.linkUrl
        ? `<a href="${escapeAttr(item.linkUrl)}" class="gh-notify-item" ${commonAttrs}>${inner}</a>`
        : `<article class="gh-notify-item" ${commonAttrs}>${inner}</article>`;
    }).join('');
  }

  function setNotifyOpen(open) {
    state.notify.open = open;
    renderNotifyModal();
  }

  function addNotification(data) {
      const newItem = {
        recipientId: data.recipientId || null,
        type: data.type || '알림',
        created: data.created || '오래 전',
        title: data.title,
        content: data.content,
        linkUrl: data.linkUrl,
        read: data.read,
        important: data.important
      };

      // 최신 알림이 위로 오도록 배열 앞에 추가
      state.notify.items.unshift(newItem);

      // 알림 개수 배지 업데이트 (선택 사항: UI에 배지 엘리먼트가 있다면)
      const badge = document.getElementById('ghNotifyBadge');
      if (badge) {
        badge.textContent = state.notify.items.length;
        badge.hidden = state.notify.items.length === 0;
      }

      // 열려있는 상태라면 화면 즉시 갱신
      if(state.notify.open) {
          renderNotifyListInner();
      }
  }
  window.HeaderNotify = {
      add: addNotification
  };

  async function notificationRead(id){
    // 1. ISO 형식의 문자열 생성 (예: 2026-04-06T08:48:33.123Z)
    const now = new Date().toISOString();
    const data = {
        recipientId: id,
        read: true,
        readAt: now,
    }
    try{
        const response = await axios.post('/api/notice/read/target', data, {
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        })
        if(response.status === 200){
            const target = state.notify.items.find(item => item.recipientId === id);
            if(target && !target.read){
                target.read = true;
                target.readAt = now;

                if(state.notify.count > 0) state.notify.count -= 1;
            }
            renderNotifyBadge();
            renderNotifyModal();
        }
    }
    catch(error){
        console.error("알림 읽음 처리 실패: ", error.response?.data);
    }
  }

  async function notificationDelete(id){
    // 1. ISO 형식의 문자열 생성 (예: 2026-04-06T08:48:33.123Z)
    const now = new Date().toISOString();
    const data = {
        recipientId: id,
        deleted: true,
        deletedAt: now,
    }
    try{
        const response = await axios.post('/api/notice/delete/target', data, {
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });
        if(response.status === 200){
            const target = state.notify.items.find(item => item.recipientId === id);
            if(target && !target.read && state.notify.count > 0){
                state.notify.count -= 1;
            }
            state.notify.items = state.notify.items.filter(item => item.recipientId !== id);
            renderNotifyBadge();
            renderNotifyModal();
        }
    }
    catch(error){
        console.error("알림 삭제 처리 실패: ", error);
        console.error("알림 삭제 처리 실패: ", error.response);
    }
  }

  function bindCategoryEvents() {
    const megaPanel = document.getElementById('v3CatMega');
    const catStrip = document.querySelector('.cat-strip');
    let catCloseTimer = null;

    function scheduleCategoryClose() {
      clearTimeout(catCloseTimer);
      catCloseTimer = setTimeout(() => {
        if (window.innerWidth > 768) closeCategory();
      }, 120);
    }

    function cancelCategoryClose() {
      clearTimeout(catCloseTimer);
    }

    document.querySelectorAll('.cat-trigger').forEach((trigger) => {
      const hasKey = !!trigger.dataset.catKey; // data-cat-key 없으면 단순 링크

      trigger.addEventListener('mouseenter', () => {
        if (window.innerWidth > 768) {
          cancelCategoryClose();
          if (hasKey) openCategory(trigger.dataset.catKey);
          // cat-chip은 hover 시 드롭다운 열지 않음
        }
      });

      trigger.addEventListener('focus', () => {
        if (hasKey) openCategory(trigger.dataset.catKey);
      });

      trigger.addEventListener('click', (e) => {
        if (!hasKey) return; // ← cat-chip은 그냥 링크 이동

        const key = trigger.dataset.catKey;
        if (window.innerWidth > 768) return;

        if (state.catDropdown.open && state.catDropdown.activeKey === key) {
          e.preventDefault();
          closeCategory();
          return;
        }
        e.preventDefault();
        openCategory(key);
      });
    });

    catStrip?.addEventListener('mouseleave', () => {
      if (window.innerWidth > 768) scheduleCategoryClose();
    });
    catStrip?.addEventListener('mouseenter', () => cancelCategoryClose());

    megaPanel?.addEventListener('click', (e) => e.stopPropagation());

    megaPanel?.addEventListener('mouseover', (e) => {
      if (window.innerWidth <= 768) return;
      let changed = false;

      const major = e.target.closest('[data-cat-group]');
      if (major) {
        const idx = Number(major.dataset.catGroup) || 0;
        if (idx !== state.catDropdown.activeGroupIndex) {
          state.catDropdown.activeGroupIndex = idx;
          state.catDropdown.activeSubIndex = 0;
          changed = true;
        }
      }

      const sub = e.target.closest('[data-cat-sub]');
      if (sub) {
        const idx = Number(sub.dataset.catSub) || 0;
        if (idx !== state.catDropdown.activeSubIndex) {
          state.catDropdown.activeSubIndex = idx;
          changed = true;
        }
      }

      if (changed) renderCatDropdown();
    });

    megaPanel?.addEventListener('focusin', (e) => {
      let changed = false;

      const major = e.target.closest('[data-cat-group]');
      if (major) {
        const idx = Number(major.dataset.catGroup) || 0;
        if (idx !== state.catDropdown.activeGroupIndex) {
          state.catDropdown.activeGroupIndex = idx;
          state.catDropdown.activeSubIndex = 0;
          changed = true;
        }
      }

      const sub = e.target.closest('[data-cat-sub]');
      if (sub) {
        const idx = Number(sub.dataset.catSub) || 0;
        if (idx !== state.catDropdown.activeSubIndex) {
          state.catDropdown.activeSubIndex = idx;
          changed = true;
        }
      }

      if (changed) renderCatDropdown();
    });
  }

  function bindSearchEvents() {
    const searchForm = document.querySelector('.gh__search');
    const searchInput = document.querySelector('.gh__search-input');
    const searchSelect = document.querySelector('.gh__search-select');

    searchInput?.addEventListener('focus', () => setSearchOpen(true));
    searchInput?.addEventListener('click', () => setSearchOpen(true));
    searchSelect?.addEventListener('focus', () => setSearchOpen(true));
    searchSelect?.addEventListener('click', () => setSearchOpen(true));

    searchForm?.addEventListener('submit', (e) => {
      const keyword = searchInput?.value.trim() || '';
      if (keyword) addRecentSearch(keyword);
      setSearchOpen(false);
    });

    document.getElementById('ghSearchLayer')?.addEventListener('click', (e) => {
      e.stopPropagation();

      const deleteBtn = e.target.closest('[data-delete-term]');
      if (deleteBtn) {
        // recent-search  개별 삭제 시 localStorage 동기화
        removeRecentSearch(deleteBtn.dataset.deleteTerm);
        renderSearchLayer();
        return;
      }

      const termBtn = e.target.closest('[data-search-term]');
      if (termBtn) {
        const selected = termBtn.dataset.searchTerm || '';
        if (searchInput) searchInput.value = selected;
        addRecentSearch(selected);
        return;
      }

      if (e.target.closest('#ghRecentClearBtn')) {
        // recent-search  전체 삭제 시 localStorage 동기화
        clearRecentSearches();
        renderSearchLayer();
        return;
      }

      if (e.target.closest('#ghPopularToggleBtn')) {
        state.search.showAllPopular = !state.search.showAllPopular;
        renderSearchLayer();
      }
    });
  }

  // 주간 인기 검색어
  function bindHotEvents() {
    const hotWidget = document.getElementById('ghHotWidget');
    const searchInput = document.querySelector('.gh__search-input');

    hotWidget?.addEventListener('click', (e) => {
      e.stopPropagation();

      if (e.target.closest('#ghHotCloseBtn')) {
        setHotOpen(false);
        return;
      }

      if (e.target.closest('#ghHotTriggerBtn')) {
        setHotOpen(!state.hot.open);
        return;
      }

      const termBtn = e.target.closest('[data-hot-term]');
      if (termBtn) {
        const term = termBtn.dataset.hotTerm || '';
        if (searchInput) searchInput.value = term;
        addRecentSearch(term);
        setHotOpen(false);
      }
    });

    clearInterval(state.hot.timer);
    state.hot.timer = setInterval(() => {
      const weeklyTerms = state.hot.weeklyTerms;
      if (!weeklyTerms.length) return;

      state.hot.currentIndex = state.hot.currentIndex <= 0
        ? weeklyTerms.length - 1
        : state.hot.currentIndex - 1;
      renderHotWidget();
    }, state.hot.DELAY);
  }

  function bindNotifyEvents() {
    const notifyBtn = document.getElementById('ghNotifyBtn');
    const notifyModal = document.getElementById('ghNotifyModal');

    notifyBtn?.addEventListener('click', (e) => {
      e.preventDefault();
      e.stopPropagation();
      setNotifyOpen(!state.notify.open);
    });

    notifyModal?.addEventListener('click', (e) => {
      if (e.target.closest('#ghNotifyCloseBtn') || e.target.classList.contains('gh-notify-modal__backdrop')) {
        setNotifyOpen(false);
        return;
      }

      if (e.target.closest('.gh-notify-modal__dialog')) {
        e.stopPropagation();
      }
    });

    // 알림 무한 스크롤 이벤트 추가
      const notifyListEl = document.getElementById('ghNotifyList');
      notifyListEl?.addEventListener('scroll', () => {
        // scrollTop(스크롤된 위치) + clientHeight(보이는 영역)이
        // scrollHeight(전체 콘텐츠 높이)에 거의 도달했을 때 페치 (버퍼 10px 둠)
        if (notifyListEl.scrollTop + notifyListEl.clientHeight >= notifyListEl.scrollHeight - 10) {
          loadNotifyItems(); // isReset = false
        }
      });

    document.getElementById('ghNotifyReadAllBtn')?.addEventListener('click', async () => {
      const recipientIds = state.notify.items.map((item) => item.recipientId);
      const now = new Date().toISOString();
      const data = {
        recipientIds,
        read: true,
        readAt: now
      };

      try{
          const response = await axios.post('/api/notice/read/all', data, {
              headers: {
                  "X-CSRF-TOKEN": csrfToken
              }
          });

          if(response.status === 200){
              state.notify.items = state.notify.items.map((item) => ({
                  ...item,
                  read: true,
              }));
              state.notify.count = 0;
              renderNotifyBadge();
              renderNotifyModal();
          }
      }
      catch(error){
        console.log(error);
        console.log(error.response);
      }
    });

    document.getElementById('ghNotifyClearAllBtn')?.addEventListener('click', async () => {
        const recipientIds = state.notify.items.map((item) => item.recipientId);
        const now = new Date().toISOString();
        const data = {
          recipientIds,
          deleted: true,
          deletedAt: now
        };

        try{
            const response = await axios.post('/api/notice/delete/all', data, {
                headers: {
                    "X-CSRF-TOKEN": csrfToken
                }
            });

            if(response.status === 200){
                state.notify.items = [];
                state.notify.count = 0;
                renderNotifyBadge();
                renderNotifyModal();
            }
        }
        catch(error){
          console.log(error);
          console.log(error.response);
        }
    });

    document.getElementById('ghNotifyList')?.addEventListener('click', async (e) => {
        // 클릭된 요소의 가장 가까운 .gh-notify-item 조상을 찾음
        const itemEl = e.target.closest('.gh-notify-item');
        if (!itemEl) return;

        const itemId = itemEl.dataset.id;

        // UI 처리는 호출 메서드에서 이어서 함
        // 삭제 버튼 처리
        const isDeleteBtn = e.target.closest('.gh-notify-item__delete');
        if (isDeleteBtn) {
            // a 태그일 경우 링크 이동 방지
            if (itemEl.tagName === 'A') e.preventDefault();

            try {
                await notificationDelete(itemId); // 삭제 API
                await notificationRead(itemId);   // 읽음 처리 API (버블링 활용 대신 명시적 호출)
            } catch (error) {
                console.error('삭제 처리 실패:', error);
            }
            return; // 아래 읽음 처리 중복 방지
        }

        // 일반 클릭 시 읽음 처리
        try {
            await notificationRead(itemId);
        } catch (error) {
            console.error('읽음 처리 실패:', error);
        }
    });
  }

  function bindGlobalEvents() {
    document.addEventListener('click', (e) => {
      const clickedCategoryTrigger = e.target.closest('.cat-trigger');
      const clickedCategoryPanel = e.target.closest('#v3CatMega');
      if (!clickedCategoryTrigger && !clickedCategoryPanel && state.catDropdown.open) {
        closeCategory();
      }

      if (!e.target.closest('.gh__search') && state.search.open) {
        setSearchOpen(false);
      }

      if (!e.target.closest('#ghHotWidget') && state.hot.open) {
        setHotOpen(false);
      }

      if (!e.target.closest('#ghNotifyBtn') && !e.target.closest('#ghNotifyModal') && state.notify.open) {
        setNotifyOpen(false);
      }
    });

    document.addEventListener('keydown', (e) => {
      if (e.key !== 'Escape') return;
      if (state.catDropdown.open) closeCategory();
      if (state.search.open) setSearchOpen(false);
      if (state.hot.open) setHotOpen(false);
      if (state.notify.open) setNotifyOpen(false);
    });

    window.addEventListener('resize', () => {
      if (window.innerWidth <= 768 && state.catDropdown.open) {
        setCategoryOpen(false);
      }
    });
  }

  function initHeader() {
    // recent-search  초기 렌더 전에 최근 검색어 로드
    state.search.recentTerms = loadRecentSearches();
    renderCatDropdown();
    renderSearchLayer();
    renderHotWidget();
    renderNotifyModal();

    bindCategoryEvents();
    bindSearchEvents();
    bindHotEvents();
    bindNotifyEvents();
    bindGlobalEvents();

    initCartBadge();
    fetchRealtimePopularTerms();
    fetchWeeklyPopularTerms();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initHeader, { once: true });
  } else {
    initHeader();
  }

  // 전역 이벤트 리스너
  // 알림 업데이트 이벤트를 감시
  window.addEventListener('updateNotificationCount', async (e) => {
      const payload = e.detail.count;

      if (payload === 'increment') {
          // 실시간 알림이 왔을 때 기존 카운트 + 1
          state.notify.count++;
          try{
              const response = await axios.post('/api/notice/my/count', {}, {
                  headers: {
                      "X-CSRF-TOKEN": csrfToken
                  }
              });
          }
          catch(error){
            console.log(error);
            console.log(error.response?.data.message);
          }
      } else if (typeof payload === 'number') {
          // 초기 로딩 시 서버에서 가져온 전체 카운트로 설정
          state.notify.count = payload;
      }
      // 여기서 UI 갱신 로직 실행 (예: red dot 표시)
      renderNotifyBadge();
  });

  window.addEventListener('updateNotificationList', (e) => {
    const data = e.detail.list;
    state.notify.items = data;
  })
})();


