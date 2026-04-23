'use strict';

/* =====================================================
   common.js — 공유 상태 · 유틸 · 렌더 함수
   모든 step*.js 보다 먼저 로드되어야 합니다.
   ===================================================== */


/* ── 전역 상태 ── */
const state = {
  currentStep: 1,
  bizNo: '',
  bizNoVerified: false,
  bizInfoVerified: false,
  userIdChecked: false,
  phoneAuthVerified: false,
  authTimerInterval: null,
  authTimerRemain: 600,
  formData: {
    name: '',
    email: '',
    password: '',
    passwordConfirm: '',
    bizNo: '',
    bizName: '',
    bizSector: '',
    bizCeo: '',
    bizAddress: '',
    bizTel: '',
    managerName: '',
    managerPhone: ''
  },
  files: {
    fileBizReg: null,
    fileCorpSeal: null,
  },
};

/* ── DOM 쿼리 헬퍼 ── */
function $id(id)  { return document.getElementById(id); }
function $qs(sel) { return document.querySelector(sel); }

/* ─────────────────────────────────────────
   유틸 함수
───────────────────────────────────────── */

function showError(fieldId, msg) {
  const el = $id(fieldId + '-error');
  const input = $id(fieldId);
  if (el) { el.textContent = msg; el.hidden = false; el.classList.add('field__error'); }
  if (input) input.classList.add('is-error');
}

function clearError(fieldId) {
  const el = $id(fieldId + '-error');
  const input = $id(fieldId);
  if (el) { el.textContent = ''; el.hidden = true; el.classList.remove('field__error'); }
  if (input) input.classList.remove('is-error');
}

function markSuccess(fieldId) {
  const input = $id(fieldId);
  if (input) { input.classList.remove('is-error'); input.classList.add('is-success'); }
}

function setButtonLoading(btn, loading, label) {
  if (!btn) return;
  btn.disabled = loading;
  btn.setAttribute('aria-disabled', loading ? 'true' : 'false');
  if (loading) {
    btn.dataset.origText = btn.innerHTML;
    btn.innerHTML = '<span class="reg-loading">처리 중</span>';
  } else if (label) {
    btn.innerHTML = label;
  } else if (btn.dataset.origText) {
    btn.innerHTML = btn.dataset.origText;
    delete btn.dataset.origText;
  }
}

function formatBizNo(raw) {
  const d = raw.replace(/\D/g, '');
  if (d.length <= 3) return d;
  if (d.length <= 5) return d.slice(0, 3) + '-' + d.slice(3);
  return d.slice(0, 3) + '-' + d.slice(3, 5) + '-' + d.slice(5, 10);
}

function formatDateInput(raw) {
  const d = raw.replace(/\D/g, '');
  if (d.length <= 4) return d;
  if (d.length <= 6) return d.slice(0, 4) + '-' + d.slice(4);
  return d.slice(0, 4) + '-' + d.slice(4, 6) + '-' + d.slice(6, 8);
}

function formatPhone(raw) {
  const d = raw.replace(/\D/g, '');
  if (d.length <= 3) return d;
  if (d.startsWith('02')) {
    if (d.length <= 5) return d.slice(0, 2) + '-' + d.slice(2);
    if (d.length <= 9) return d.slice(0, 2) + '-' + d.slice(2, 6) + '-' + d.slice(6);
    return d.slice(0, 2) + '-' + d.slice(2, 6) + '-' + d.slice(6, 10);
  }
  if (d.length <= 6) return d.slice(0, 3) + '-' + d.slice(3);
  if (d.length <= 10) return d.slice(0, 3) + '-' + d.slice(3, 6) + '-' + d.slice(6);
  return d.slice(0, 3) + '-' + d.slice(3, 7) + '-' + d.slice(7, 11);
}

function evaluatePasswordStrength(pw) {
  let score = 0;
  if (pw.length >= 8) score++;
  if (/[A-Z]/.test(pw) || /[a-z]/.test(pw)) score++;
  if (/[0-9]/.test(pw)) score++;
  if (/[^A-Za-z0-9]/.test(pw)) score++;
  return score;
}

const PW_LABELS = ['', '취약', '보통', '강함', '매우 강함'];

function getNowString() {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function formatFileSize(bytes) {
  if (bytes < 1024) return bytes + ' B';
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
}

/* ─────────────────────────────────────────
   렌더 함수
───────────────────────────────────────── */

function renderStepper() {
  for (let i = 1; i <= 4; i++) {
    const item  = $id('step-indicator-' + i);
    const check = $id('step-check-' + i);
    if (!item) continue;
    item.classList.remove('is-active', 'is-done');
    if (check) check.classList.remove('fa-check');
    if (i < state.currentStep)       {
      item.classList.add('is-done');
      if (check) check.classList.add('fa-check');
    }
    else if (i === state.currentStep)  item.classList.add('is-active');
  }
  document.querySelectorAll('.reg-stepper__line').forEach((line, idx) => {
    line.classList.toggle('is-done', idx + 1 < state.currentStep);
  });
}

function renderStep() {
  for (let i = 1; i <= 4; i++) {
    const panel = $id('step-' + i);
    if (!panel) continue;
    const active = (i === state.currentStep);
    panel.hidden = !active;
    panel.setAttribute('aria-hidden', active ? 'false' : 'true');
    if (active) panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
  const complete = $id('step-complete');
  if (complete) {
    const done = state.currentStep === 5;
    complete.hidden = !done;
    complete.setAttribute('aria-hidden', done ? 'false' : 'true');
  }
  renderStepper();
}

function renderPasswordStrength(pw) {
  const score = pw.length === 0 ? 0 : evaluatePasswordStrength(pw);
  document.querySelectorAll('.reg-pw-strength__seg').forEach((seg, idx) => {
    seg.classList.toggle('is-on', idx < score);
  });
  const label = $id('pw-strength-label');
  if (label) {
    label.textContent = score > 0 ? PW_LABELS[score] : '';
    label.style.color = ['', '#c0392b', '#b45309', '#0284c7', '#00875a'][score] || '';
  }
}

/* ─────────────────────────────────────────
   API 시뮬레이션 (서버 연동 전 더미 응답)
───────────────────────────────────────── */


