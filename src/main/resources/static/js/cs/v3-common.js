'use strict';

(() => {
  const state = {
    search: {
      open: false,
      showAllPopular: false,
      recentTerms: ['복사용지', '텀블러', '택배 박스', '종이컵'],
      popularTerms: [
        { keyword: 'A4 복사용지', trend: 'up', count: 2 },
        { keyword: '기업 텀블러', trend: 'same', count: 0 },
        { keyword: '택배 박스', trend: 'up', count: 1 },
        { keyword: '종이컵', trend: 'down', count: 1 },
        { keyword: '회의용 의자', trend: 'same', count: 0 },
        { keyword: '캡슐 커피머신', trend: 'up', count: 3 },
        { keyword: '핸드워시', trend: 'down', count: 2 },
        { keyword: '멀티탭', trend: 'same', count: 0 },
        { keyword: '쇼핑백', trend: 'up', count: 1 },
        { keyword: '명함 케이스', trend: 'down', count: 1 }
      ]
    },
    hot: {
      currentIndex: 9,
      open: false,
      timer: null,
      DELAY: 5000
    }
  };

  function escapeHtml(value) {
    return String(value)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }

  function renderTrendMarkup(term) {
    if (term.trend === 'up') return `▲${term.count}`;
    if (term.trend === 'down') return `▼${term.count}`;
    return '-';
  }

  function addRecentTerm(keyword) {
    const trimmedKeyword = String(keyword || '').trim();
    if (!trimmedKeyword) return;

    state.search.recentTerms = [
      trimmedKeyword,
      ...state.search.recentTerms.filter((term) => term !== trimmedKeyword)
    ].slice(0, 8);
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

    recentList.innerHTML = state.search.recentTerms.map((term) => `
      <li class="gh-search-layer__recent-item">
        <button type="button" class="gh-search-layer__term-btn" data-search-term="${escapeHtml(term)}">${escapeHtml(term)}</button>
        <button type="button" class="gh-search-layer__delete" data-delete-term="${escapeHtml(term)}" aria-label="${escapeHtml(term)} 삭제">
          <i class="fas fa-times" aria-hidden="true"></i>
        </button>
      </li>
    `).join('');

    recentEmpty.hidden = state.search.recentTerms.length > 0;

    const visiblePopular = state.search.popularTerms.slice(0, state.search.showAllPopular ? 10 : 5);
    popularList.innerHTML = visiblePopular.map((term, index) => `
      <li class="gh-search-layer__popular-item">
        <button type="button" class="gh-search-layer__popular-btn" data-search-term="${escapeHtml(term.keyword)}">
          <span class="gh-search-layer__rank">${index + 1}</span>
          <span class="gh-search-layer__keyword">${escapeHtml(term.keyword)}</span>
          <span class="gh-search-layer__trend gh-search-layer__trend--${term.trend}">
            ${renderTrendMarkup(term)}
          </span>
        </button>
      </li>
    `).join('');

    popularToggleBtn.textContent = state.search.showAllPopular ? '접기' : '더보기';
    popularToggleBtn.setAttribute('aria-expanded', String(state.search.showAllPopular));
  }

  function renderHotWidget() {
    const widget = document.getElementById('ghHotWidget');
    const panel = document.getElementById('ghHotPanel');
    const triggerBtn = document.getElementById('ghHotTriggerBtn');
    const current = document.getElementById('ghHotCurrent');
    const list = document.getElementById('ghHotList');

    if (!widget || !panel || !triggerBtn || !current || !list) return;

    const currentTerm = state.search.popularTerms[state.hot.currentIndex];
    const rankEl = current.querySelector('.gh-hot__rank');
    const keywordEl = current.querySelector('.gh-hot__keyword');

    if (currentTerm && rankEl && keywordEl) {
      rankEl.textContent = `${state.hot.currentIndex + 1}위`;
      keywordEl.textContent = currentTerm.keyword;
    }

    widget.classList.toggle('is-open', state.hot.open);
    panel.setAttribute('aria-hidden', String(!state.hot.open));
    triggerBtn.setAttribute('aria-expanded', String(state.hot.open));

    list.innerHTML = state.search.popularTerms.map((item, index) => `
      <li class="gh-hot__list-item">
        <button type="button" class="gh-hot__list-btn" data-hot-term="${escapeHtml(item.keyword)}">
          <span class="gh-hot__list-rank">${index + 1}위</span>
          <span class="gh-hot__list-keyword">${escapeHtml(item.keyword)}</span>
        </button>
      </li>
    `).join('');
  }

  function render() {
    renderSearchLayer();
    renderHotWidget();
  }

  function closeSearchLayer() {
    state.search.open = false;
    renderSearchLayer();
  }

  function closeHotWidget() {
    state.hot.open = false;
    renderHotWidget();
  }

  function startHotRotation() {
    if (!document.getElementById('ghHotWidget')) return;

    clearInterval(state.hot.timer);
    state.hot.timer = setInterval(() => {
      state.hot.currentIndex = state.hot.currentIndex <= 0
        ? state.search.popularTerms.length - 1
        : state.hot.currentIndex - 1;
      renderHotWidget();
    }, state.hot.DELAY);
  }

  function bindEvents() {
    const searchForm = document.querySelector('.gh__search');
    const searchInput = document.querySelector('.gh__search-input');
    const searchSelect = document.querySelector('.gh__search-select');
    const hotWidget = document.getElementById('ghHotWidget');

    if (!searchForm || !searchInput || !searchSelect) return;

    searchInput.addEventListener('focus', () => {
      state.search.open = true;
      renderSearchLayer();
    });

    searchInput.addEventListener('click', () => {
      state.search.open = true;
      renderSearchLayer();
    });

    searchSelect.addEventListener('focus', () => {
      state.search.open = true;
      renderSearchLayer();
    });

    searchSelect.addEventListener('click', () => {
      state.search.open = true;
      renderSearchLayer();
    });

    searchForm.addEventListener('submit', (event) => {
      const keyword = searchInput.value.trim();
      if (!keyword) return;

      event.preventDefault();
      addRecentTerm(keyword);
      state.search.open = true;
      renderSearchLayer();
    });

    searchForm.addEventListener('click', (event) => {
      event.stopPropagation();

      const deleteBtn = event.target.closest('[data-delete-term]');
      if (deleteBtn) {
        state.search.recentTerms = state.search.recentTerms.filter((term) => term !== deleteBtn.dataset.deleteTerm);
        renderSearchLayer();
        return;
      }

      const termBtn = event.target.closest('[data-search-term]');
      if (termBtn) {
        searchInput.value = termBtn.dataset.searchTerm || '';
        addRecentTerm(termBtn.dataset.searchTerm);
        renderSearchLayer();
        return;
      }

      if (event.target.closest('#ghRecentClearBtn')) {
        state.search.recentTerms = [];
        renderSearchLayer();
        return;
      }

      if (event.target.closest('#ghPopularToggleBtn')) {
        state.search.showAllPopular = !state.search.showAllPopular;
        renderSearchLayer();
      }
    });

    hotWidget?.addEventListener('click', (event) => {
      event.stopPropagation();

      if (event.target.closest('#ghHotCloseBtn')) {
        closeHotWidget();
        return;
      }

      if (event.target.closest('#ghHotTriggerBtn')) {
        state.hot.open = !state.hot.open;
        renderHotWidget();
        return;
      }

      const termBtn = event.target.closest('[data-hot-term]');
      if (termBtn) {
        const keyword = termBtn.dataset.hotTerm || '';
        searchInput.value = keyword;
        addRecentTerm(keyword);
        closeHotWidget();
        renderSearchLayer();
      }
    });

    document.addEventListener('click', () => {
      closeSearchLayer();
      closeHotWidget();
    });

    document.getElementById('ghSearchLayer')?.addEventListener('click', (event) => {
      event.stopPropagation();
    });

    document.addEventListener('keydown', (event) => {
      if (event.key !== 'Escape') return;
      closeSearchLayer();
      closeHotWidget();
    });
  }

  function init() {
    bindEvents();
    render();
    startHotRotation();
  }

  document.addEventListener('DOMContentLoaded', init);
})();
