'use strict';

/* 상태 */
const state = {
  currentTag: 'all'
};

/* 렌더 */
function render() {
  const tabs = document.querySelectorAll('[data-notice-detail-tab]');

  tabs.forEach((tab) => {
    const isActive = tab.dataset.noticeDetailTab === state.currentTag;
    tab.classList.toggle('is-active', isActive);
    tab.setAttribute('aria-selected', String(isActive));
  });
}

/* 이벤트 바인딩 */
function bindEvents() {
  const tabs = document.querySelectorAll('[data-notice-detail-tab]');

  tabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      state.currentTag = tab.dataset.noticeDetailTab || 'all';
      render();

      const href = tab.dataset.noticeDetailHref;
      if (href) {
        window.location.href = href;
      }
    });
  });
}

/* 초기화 */
function init() {
  const page = document.querySelector('[data-notice-current-tag]');
  state.currentTag = page?.dataset.noticeCurrentTag || 'all';

  bindEvents();
  render();
}

document.addEventListener('DOMContentLoaded', init);
