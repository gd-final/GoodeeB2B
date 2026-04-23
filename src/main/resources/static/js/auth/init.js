'use strict';

/* =====================================================
   init.js — 진입점: 모든 step*.js 로드 후 실행
   ===================================================== */

function init() {
  bindStep1Events();
  bindStep2Events();
  bindStep3Events();
  renderStep();
  renderStepper();
  renderPasswordStrength('');
}

document.addEventListener('DOMContentLoaded', init);
