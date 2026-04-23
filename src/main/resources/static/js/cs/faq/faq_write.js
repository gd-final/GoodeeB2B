'use strict';

/* 상태 */
const state = {
  questionLength: 0,
  answerLength: 0
};

/* 렌더 */
function render() {
  const questionCounter = document.querySelector('[data-question-counter]');
  const answerCounter = document.querySelector('[data-answer-counter]');

  if (questionCounter) {
    questionCounter.textContent = `${state.questionLength} / 120`;
  }

  if (answerCounter) {
    answerCounter.textContent = `${state.answerLength} / 2000`;
  }
}

/* 이벤트 바인딩 */
function bindEvents() {
  const questionInput = document.querySelector('[data-question-input]');
  const answerInput = document.querySelector('[data-answer-input]');

  if (questionInput) {
    questionInput.addEventListener('input', (event) => {
      state.questionLength = event.target.value.length;
      render();
    });
  }

  if (answerInput) {
    answerInput.addEventListener('input', (event) => {
      state.answerLength = event.target.value.length;
      render();
    });
  }
}

/* 초기화 */
function init() {
  const questionInput = document.querySelector('[data-question-input]');
  const answerInput = document.querySelector('[data-answer-input]');

  state.questionLength = questionInput ? questionInput.value.length : 0;
  state.answerLength = answerInput ? answerInput.value.length : 0;

  bindEvents();
  render();
}

document.addEventListener('DOMContentLoaded', init);
