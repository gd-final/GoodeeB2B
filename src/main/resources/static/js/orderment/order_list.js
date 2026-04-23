'use strict';

/* 상태 */
const state = {
  selectedYear: '6m',
  keyword: '',
  startDate: '',
  endDate: '',
  currentPage: 1,
  pageSize: 3
};

function parseDate(value) {
  if (!value) {
    return null;
  }

  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime()) ? null : parsed;
}

function getPresetRange(yearKey) {
  const today = new Date('2026-03-23T00:00:00');

  if (yearKey === '6m') {
    const start = new Date(today);
    start.setMonth(start.getMonth() - 6);
    return {
      startDate: start.toISOString().slice(0, 10),
      endDate: today.toISOString().slice(0, 10)
    };
  }

  if (yearKey === 'all') {
    return {
      startDate: '',
      endDate: ''
    };
  }

  return {
    startDate: `${yearKey}-01-01`,
    endDate: `${yearKey}-12-31`
  };
}

function syncRangeInputs() {
  const startInput = document.querySelector('[data-order-date-start]');
  const endInput = document.querySelector('[data-order-date-end]');

  if (startInput) {
    startInput.value = state.startDate;
  }

  if (endInput) {
    endInput.value = state.endDate;
  }
}

function renderPagination(totalCount) {
  const pagination = document.querySelector('[data-order-pagination]');
  const numbers = document.querySelector('[data-page-numbers]');
  const prevButton = document.querySelector('[data-page-move="prev"]');
  const nextButton = document.querySelector('[data-page-move="next"]');
  const totalPages = Math.max(1, Math.ceil(totalCount / state.pageSize));

  if (state.currentPage > totalPages) {
    state.currentPage = totalPages;
  }

  if (!pagination || !numbers || !prevButton || !nextButton) {
    return;
  }

  numbers.innerHTML = '';

  for (let page = 1; page <= totalPages; page += 1) {
    const button = document.createElement('button');
    const isActive = page === state.currentPage;

    button.type = 'button';
    button.className = `order-pagination__number${isActive ? ' is-active' : ''}`;
    button.dataset.pageNumber = String(page);
    button.textContent = String(page);
    button.setAttribute('aria-label', `${page}페이지`);
    button.setAttribute('aria-current', isActive ? 'page' : 'false');
    numbers.appendChild(button);
  }

  prevButton.disabled = state.currentPage === 1 || totalCount === 0;
  nextButton.disabled = state.currentPage === totalPages || totalCount === 0;
  pagination.hidden = totalCount === 0;
}

/* 렌더 */
function render() {
  const yearButtons = document.querySelectorAll('[data-order-year]');
  const searchInput = document.querySelector('[data-order-search-input]');
  const cards = document.querySelectorAll('[data-order-date]');
  const emptyState = document.querySelector('[data-order-empty]');
  const start = parseDate(state.startDate);
  const end = parseDate(state.endDate);
  const matchedCards = [];

  yearButtons.forEach((button) => {
    const isActive = button.dataset.orderYear === state.selectedYear;
    button.classList.toggle('is-active', isActive);
  });

  if (searchInput) {
    searchInput.value = state.keyword;
  }

  syncRangeInputs();

  cards.forEach((card) => {
    const orderDate = parseDate(card.dataset.orderDate || '');
    const haystack = (card.dataset.orderSearch || '').toLowerCase();
    const matchesKeyword = !state.keyword || haystack.includes(state.keyword.toLowerCase());
    const matchesStart = !start || (orderDate && orderDate >= start);
    const matchesEnd = !end || (orderDate && orderDate <= end);
    const isMatched = matchesKeyword && matchesStart && matchesEnd;

    if (isMatched) {
      matchedCards.push(card);
    }
  });

  const totalCount = matchedCards.length;
  const totalPages = Math.max(1, Math.ceil(totalCount / state.pageSize));
  const startIndex = (state.currentPage - 1) * state.pageSize;
  const endIndex = startIndex + state.pageSize;

  cards.forEach((card, index) => {
    const isMatched = matchedCards.includes(card);
    const pageIndex = matchedCards.indexOf(card);
    const isVisible = isMatched && pageIndex >= startIndex && pageIndex < endIndex;

    card.hidden = !isVisible;
  });

  if (emptyState) {
    emptyState.hidden = totalCount > 0;
  }

  if (state.currentPage > totalPages) {
    state.currentPage = totalPages;
  }

  renderPagination(totalCount);
}

function applyPresetRange(yearKey) {
  const range = getPresetRange(yearKey);
  state.selectedYear = yearKey;
  state.startDate = range.startDate;
  state.endDate = range.endDate;
  state.currentPage = 1;
  render();
}

function handleManualDateChange() {
  const yearButtons = document.querySelectorAll('[data-order-year]');
  const startInput = document.querySelector('[data-order-date-start]');
  const endInput = document.querySelector('[data-order-date-end]');

  state.selectedYear = '';
  state.startDate = startInput ? startInput.value : '';
  state.endDate = endInput ? endInput.value : '';
  state.currentPage = 1;

  yearButtons.forEach((button) => {
    button.classList.remove('is-active');
  });

  render();
}

/* 이벤트 바인딩 */
function bindEvents() {
  const yearButtons = document.querySelectorAll('[data-order-year]');
  const searchInput = document.querySelector('[data-order-search-input]');
  const startInput = document.querySelector('[data-order-date-start]');
  const endInput = document.querySelector('[data-order-date-end]');
  const resetButton = document.querySelector('[data-order-range-reset]');
  const pagination = document.querySelector('[data-order-pagination]');

  yearButtons.forEach((button) => {
    button.addEventListener('click', () => {
      applyPresetRange(button.dataset.orderYear || '6m');
    });
  });

  if (searchInput) {
    searchInput.addEventListener('input', (event) => {
      state.keyword = event.target.value.trim();
      state.currentPage = 1;
      render();
    });
  }

  if (startInput) {
    startInput.addEventListener('change', handleManualDateChange);
  }

  if (endInput) {
    endInput.addEventListener('change', handleManualDateChange);
  }

  if (resetButton) {
    resetButton.addEventListener('click', () => {
      applyPresetRange('6m');
    });
  }

  if (pagination) {
    pagination.addEventListener('click', (event) => {
      const moveButton = event.target.closest('[data-page-move]');
      const numberButton = event.target.closest('[data-page-number]');

      if (moveButton) {
        const direction = moveButton.dataset.pageMove;
        state.currentPage += direction === 'prev' ? -1 : 1;
        render();
      }

      if (numberButton) {
        state.currentPage = Number(numberButton.dataset.pageNumber || '1');
        render();
      }
    });
  }
}

/* 초기화 */
function init() {
  const searchInput = document.querySelector('[data-order-search-input]');

  state.keyword = searchInput ? searchInput.value.trim() : '';
  applyPresetRange('6m');
  bindEvents();
  render();
}

document.addEventListener('DOMContentLoaded', init);
