'use strict';

/* 상태 */
const state = {
  selectedTag: 'all',
  selectedStatus: 'all'
};

const TEXT = {
  all: '\uC804\uCCB4',
  done: '\uB2F5\uBCC0\uC644\uB8CC',
  waiting: '\uB300\uAE30',
  delivery: '\uBC30\uC1A1',
  payment: '\uACB0\uC81C',
  account: '\uACC4\uC815',
  writerJung: '\uC815\uD558\uB298',
  title1: '\uCD9C\uACE0 \uAC00\uB2A5 \uC77C\uC815 \uD655\uC778 \uBD80\uD0C1\uB4DC\uB9BD\uB2C8\uB2E4.',
  title2: '\uC138\uAE08\uACC4\uC0B0\uC11C \uBC1C\uD589 \uC2DC\uC810\uC774 \uAD81\uAE08\uD569\uB2C8\uB2E4.',
  title3: '\uB2F4\uB2F9\uC790 \uBCC0\uACBD \uD6C4 \uB85C\uADF8\uC778 \uAD8C\uD55C \uC774\uC804 \uBB38\uC758',
  title4: '\uBB36\uC74C\uBC30\uC1A1 \uC694\uCCAD \uAC74 \uB2F5\uBCC0 \uBD80\uD0C1\uB4DC\uB9BD\uB2C8\uB2E4.',
  title5: '\uCE74\uB4DC \uACB0\uC81C \uC2B9\uC778 \uCDE8\uC18C \uBC18\uC601 \uC2DC\uAC04 \uBB38\uC758',
  title6: '\uB2F9\uC77C \uCD9C\uACE0 \uAC00\uB2A5 \uC2DC\uAC04 \uD655\uC778 \uC694\uCCAD',
  title7: '\uBB34\uD1B5\uC7A5 \uC785\uAE08 \uD655\uC778 \uC9C0\uC5F0 \uBB38\uC758',
  title8: '\uD68C\uC6D0 \uC815\uBCF4 \uC218\uC815 \uAD8C\uD55C \uCD94\uAC00 \uC694\uCCAD',
  title9: '\uBC30\uC1A1\uC9C0 \uBCC0\uACBD \uAC00\uB2A5 \uC5EC\uBD80 \uBB38\uC758',
  placeholderAll: '\uB0B4\uAC00 \uC791\uC131\uD55C \uBB38\uC758 \uC81C\uBAA9\uC744 \uAC80\uC0C9\uD558\uC138\uC694',
  placeholderDone: '\uB2F5\uBCC0 \uC644\uB8CC\uB41C \uBB38\uC758 \uC81C\uBAA9\uC744 \uAC80\uC0C9\uD558\uC138\uC694',
  placeholderWaiting: '\uB2F5\uBCC0 \uB300\uAE30\uC911\uC778 \uBB38\uC758 \uC81C\uBAA9\uC744 \uAC80\uC0C9\uD558\uC138\uC694'
};

const demoInquiryList = [
  { no: '9', categoryCode: 'delivery', categoryLabel: TEXT.delivery, writerName: TEXT.writerJung, title: TEXT.title6, status: 'waiting' },
  { no: '8', categoryCode: 'payment', categoryLabel: TEXT.payment, writerName: TEXT.writerJung, title: TEXT.title7, status: 'done' },
  { no: '7', categoryCode: 'account', categoryLabel: TEXT.account, writerName: TEXT.writerJung, title: TEXT.title8, status: 'waiting' },
  { no: '6', categoryCode: 'delivery', categoryLabel: TEXT.delivery, writerName: TEXT.writerJung, title: TEXT.title9, status: 'done' },
  { no: '5', categoryCode: 'delivery', categoryLabel: TEXT.delivery, writerName: TEXT.writerJung, title: TEXT.title1, status: 'done' },
  { no: '4', categoryCode: 'payment', categoryLabel: TEXT.payment, writerName: TEXT.writerJung, title: TEXT.title2, status: 'waiting' },
  { no: '3', categoryCode: 'account', categoryLabel: TEXT.account, writerName: TEXT.writerJung, title: TEXT.title3, status: 'done' },
  { no: '2', categoryCode: 'delivery', categoryLabel: TEXT.delivery, writerName: TEXT.writerJung, title: TEXT.title4, status: 'waiting' },
  { no: '1', categoryCode: 'payment', categoryLabel: TEXT.payment, writerName: TEXT.writerJung, title: TEXT.title5, status: 'done' }
];

function getTagSelect() {
  return document.querySelector('#userQnaTag');
}

function getSearchInput() {
  return document.querySelector('#userQnaKeyword');
}

function getStatusButtons() {
  return document.querySelectorAll('[data-status]');
}

function getDataRows() {
  return document.querySelectorAll('.qnau-table a.qnau-table__row');
}

function getEmptyState() {
  return document.querySelector('.qnau-empty');
}

function ensureDemoRows() {
  const table = document.querySelector('.qnau-table');
  const headerRow = table?.querySelector('.qnau-table__row--head');
  const existingRows = getDataRows();

  if (!table || !headerRow || existingRows.length > 0) {
    return;
  }

  const markup = demoInquiryList.map((item) => `
    <a href="./qna_answer_detail.html" class="qnau-table__row">
      <div class="qnau-table__cell qnau-table__cell--no">${item.no}</div>
      <div class="qnau-table__cell">${item.categoryLabel}</div>
      <div class="qnau-table__cell qnau-table__cell--user">${item.writerName}</div>
      <div class="qnau-table__cell"><strong class="qnau-table__title">${item.title}</strong></div>
      <div class="qnau-table__cell">
        <span class="badge ${item.status === 'done' ? 'qnau-badge--done' : 'qnau-badge--waiting'}">${item.status === 'done' ? TEXT.done : TEXT.waiting}</span>
      </div>
    </a>
  `).join('');

  headerRow.insertAdjacentHTML('afterend', markup);
}

function normalizeStatusButtons() {
  getStatusButtons().forEach((button) => {
    const status = button.dataset.status || 'all';
    if (status === 'done') {
      button.textContent = TEXT.done;
    } else if (status === 'waiting') {
      button.textContent = TEXT.waiting;
    } else {
      button.textContent = TEXT.all;
    }
  });
}

function normalizeRows() {
  getDataRows().forEach((row) => {
    const cells = row.querySelectorAll('.qnau-table__cell');
    const badge = row.querySelector('.badge');
    const categoryCell = cells[1];

    if (categoryCell) {
      const categoryText = categoryCell.textContent.trim();
      if (categoryText === TEXT.delivery) {
        row.dataset.qnaTag = 'delivery';
      } else if (categoryText === TEXT.payment) {
        row.dataset.qnaTag = 'payment';
      } else if (categoryText === TEXT.account) {
        row.dataset.qnaTag = 'account';
      } else {
        row.dataset.qnaTag = 'all';
      }
    }

    if (badge) {
      const isDone = badge.classList.contains('qnau-badge--done');
      row.dataset.qnaStatus = isDone ? 'done' : 'waiting';
      badge.textContent = isDone ? TEXT.done : TEXT.waiting;
    }
  });
}

/* 렌더 */
function render() {
  const tagSelect = getTagSelect();
  const statusButtons = getStatusButtons();
  const searchInput = getSearchInput();
  const rows = getDataRows();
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
      all: TEXT.placeholderAll,
      done: TEXT.placeholderDone,
      waiting: TEXT.placeholderWaiting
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

/* 이벤트 바인딩 */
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

/* 초기화 */
function init() {
  ensureDemoRows();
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
