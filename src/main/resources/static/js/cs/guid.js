'use strict';

/* 상태 */
const state = {
  faqFilter: 'all',
  openFaqIndex: null
};

/* 렌더 */
function render() {
  const filterButtons = document.querySelectorAll('[data-faq-filter]');
  const faqItems = document.querySelectorAll('[data-faq-category]');
  const faqQuestions = document.querySelectorAll('[data-faq-index]');

  filterButtons.forEach((button) => {
    const isActive = button.dataset.faqFilter === state.faqFilter;
    button.classList.toggle('is-active', isActive);
    button.setAttribute('aria-selected', String(isActive));
  });

  faqItems.forEach((item) => {
    const matches = state.faqFilter === 'all' || item.dataset.faqCategory === state.faqFilter;
    item.classList.toggle('is-hidden', !matches);
  });

  faqQuestions.forEach((button) => {
    const isOpen = Number(button.dataset.faqIndex) === state.openFaqIndex;
    const answer = button.nextElementSibling;

    button.setAttribute('aria-expanded', String(isOpen));
    if (answer) {
      answer.hidden = !isOpen;
    }
  });
}

/* 이벤트 바인딩 */
function bindEvents() {
  const filterButtons = document.querySelectorAll('[data-faq-filter]');
  const faqQuestions = document.querySelectorAll('[data-faq-index]');
  const anchorButtons = document.querySelectorAll('[data-guid-anchor]');

  filterButtons.forEach((button) => {
    button.addEventListener('click', () => {
      state.faqFilter = button.dataset.faqFilter || 'all';
      state.openFaqIndex = null;
      render();
    });
  });

  faqQuestions.forEach((button) => {
    button.addEventListener('click', () => {
      const nextIndex = Number(button.dataset.faqIndex);
      state.openFaqIndex = state.openFaqIndex === nextIndex ? null : nextIndex;
      render();
    });
  });

  anchorButtons.forEach((button) => {
    button.addEventListener('click', (event) => {
      const targetId = button.dataset.guidAnchor;
      const target = targetId ? document.getElementById(targetId) : null;

      if (!target) {
        return;
      }

      event.preventDefault();
      target.scrollIntoView({ behavior: 'smooth', block: 'start' });
    });
  });
}

/* 초기화 */
function init() {
  bindEvents();
  render();
}

document.addEventListener('DOMContentLoaded', init);
