'use strict';

const state = {
  selectedTag: 'all',
  selectedStatus: 'all'
};

function getTagSelect() {
  return document.querySelector('#adminQnaTag');
}

function getSearchInput() {
  return document.querySelector('#adminQnaKeyword');
}

function getStatusButtons() {
  return document.querySelectorAll('[data-status]');
}

function getRows() {
  return document.querySelectorAll('.qnaa-table a.qnaa-table__row');
}

function getEmptyState() {
  return document.querySelector('.qnaa-empty');
}

function normalizeRows() {
  getRows().forEach((row) => {
    const cells = row.querySelectorAll('.qnaa-table__cell');
    const badge = row.querySelector('.badge');
    const categoryCell = cells[1];

    if (categoryCell) {
      const categoryText = categoryCell.textContent.trim();
      if (categoryText === '배송') {
        row.dataset.qnaTag = 'delivery';
      } else if (categoryText === '결제') {
        row.dataset.qnaTag = 'payment';
      } else if (categoryText === '계정') {
        row.dataset.qnaTag = 'account';
      } else {
        row.dataset.qnaTag = 'all';
      }
    }

    if (badge) {
      const isDone = badge.classList.contains('qnaa-badge--done');
      row.dataset.qnaStatus = isDone ? 'done' : 'waiting';
      badge.textContent = isDone ? '답변완료' : '대기';
    }
  });
}

function normalizeStatusButtons() {
  getStatusButtons().forEach((button) => {
    const status = button.dataset.status || 'all';
    if (status === 'done') {
      button.textContent = '답변완료';
    } else if (status === 'waiting') {
      button.textContent = '대기';
    } else {
      button.textContent = '전체';
    }
  });
}

function render() {
  const tagSelect = getTagSelect();
  const statusButtons = getStatusButtons();
  const searchInput = getSearchInput();
  const rows = getRows();
  const emptyState = getEmptyState();
  let visibleCount = 0;

  if (tagSelect) {
    tagSelect.value = state.selectedTag === 'all' ? '' : state.selectedTag;
  }

  statusButtons.forEach((button) => {
    const isActive = (button.dataset.status || 'all') === state.selectedStatus;
    button.classList.toggle('is-active', isActive);
  });

  if (searchInput) {
    const placeholderMap = {
      all: '문의자명 또는 제목으로 검색하세요.',
      done: '답변완료된 문의를 검색하세요.',
      waiting: '답변 대기 문의를 검색하세요.'
    };
    searchInput.placeholder = placeholderMap[state.selectedStatus] || placeholderMap.all;
  }

  rows.forEach((row) => {
    const matchesTag = state.selectedTag === 'all' || row.dataset.qnaTag === state.selectedTag;
    const matchesStatus = state.selectedStatus === 'all' || row.dataset.qnaStatus === state.selectedStatus;
    const isVisible = matchesTag && matchesStatus;
    row.hidden = !isVisible;
    if (isVisible) {
      visibleCount += 1;
    }
  });

  if (emptyState) {
    emptyState.hidden = visibleCount > 0;
  }
}

function bindEvents() {
  const tagSelect = getTagSelect();
  const statusButtons = getStatusButtons();

  if (tagSelect) {
    tagSelect.addEventListener('change', (event) => {
      state.selectedTag = event.target.value || 'all';
      render();
    });
  }

  statusButtons.forEach((button) => {
    button.addEventListener('click', () => {
      state.selectedStatus = button.dataset.status || 'all';
      render();
    });
  });
}

function init() {
  normalizeStatusButtons();
  normalizeRows();

  const tagSelect = getTagSelect();
  const activeStatus = document.querySelector('[data-status].is-active');

  state.selectedTag = tagSelect ? tagSelect.value || 'all' : 'all';
  state.selectedStatus = activeStatus ? activeStatus.dataset.status || 'all' : 'all';

  bindEvents();
  render();
}

document.addEventListener('DOMContentLoaded', init);
