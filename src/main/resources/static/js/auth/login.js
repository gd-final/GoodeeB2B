'use strict';

/* ==========================================================
   login.js — TradeHub Supply 로그인 페이지
   패턴: state + render + bindEvents + init
   ========================================================== */

/* ────────────────────────────────────────────
   상태
   ──────────────────────────────────────────── */
const state = {
  step: 'login',          // 'login' | 'mfa'
  email: '',              // 로그인 시도한 이메일
  mfaLoading: false,      // MFA 인증 버튼 로딩
  timerSeconds: 300,      // MFA 타이머 (초) — 5분
  timerInterval: null,    // setInterval 핸들
  resendCooldown: 30,     // 재발송 쿨다운 (초)
  resendInterval: null,   // 쿨다운 interval 핸들
  pwVisible: false,       // 비밀번호 표시 여부
};

/* ────────────────────────────────────────────
   DOM 참조 (init 내부에서 할당)
   ──────────────────────────────────────────── */
let els = {};

/* ────────────────────────────────────────────
   렌더
   ──────────────────────────────────────────── */
function render() {
  // 스텝 전환
  if (state.step === 'login') {
    els.stepLogin.hidden = false;
    els.stepMfa.hidden   = true;
  } else {
    els.stepLogin.hidden = true;
    els.stepMfa.hidden   = false;
    els.mfaEmailDisplay.textContent = state.email;
    els.mfaEmailInput.value = state.email;
  }

  // MFA 버튼 로딩
  els.mfaBtnText.textContent = state.mfaLoading ? '확인 중...' : '인증 확인';
  els.mfaSpinner.hidden = !state.mfaLoading;
  els.mfaSubmitBtn.disabled = state.mfaLoading;

  // 비밀번호 토글 아이콘
  if (state.pwVisible) {
    els.pwInput.type = 'text';
    els.pwToggleIcon.classList.replace('fa-eye', 'fa-eye-slash');
  } else {
    els.pwInput.type = 'password';
    els.pwToggleIcon.classList.replace('fa-eye-slash', 'fa-eye');
  }
}

/* ────────────────────────────────────────────
   타이머
   ──────────────────────────────────────────── */
function startMfaTimer() {
  state.timerSeconds = 300;
  clearInterval(state.timerInterval);
  updateTimerDisplay();

  state.timerInterval = setInterval(() => {
    state.timerSeconds--;
    updateTimerDisplay();

    // 1분 이하 긴박감 표시
    const timerEl = document.getElementById('mfaTimer');
    if (state.timerSeconds <= 60) {
      timerEl.classList.add('is-urgent');
    }

    if (state.timerSeconds <= 0) {
      clearInterval(state.timerInterval);
      showMfaError('인증 코드가 만료되었습니다. 코드를 재발송해 주세요.');
      els.mfaSubmitBtn.disabled = true;
    }
  }, 1000);
}

function updateTimerDisplay() {
  const m = String(Math.floor(state.timerSeconds / 60)).padStart(2, '0');
  const s = String(state.timerSeconds % 60).padStart(2, '0');
  els.mfaTimerDisplay.textContent = `${m}:${s}`;
}

/* ────────────────────────────────────────────
   재발송 쿨다운
   ──────────────────────────────────────────── */
function startResendCooldown() {
  state.resendCooldown = 30;
  els.mfaResendBtn.disabled = true;
  updateResendCooldown();

  clearInterval(state.resendInterval);
  state.resendInterval = setInterval(() => {
    state.resendCooldown--;
    updateResendCooldown();
    if (state.resendCooldown <= 0) {
      clearInterval(state.resendInterval);
      els.mfaResendBtn.disabled = false;
      els.mfaResendCooldown.textContent = '';
    }
  }, 1000);
}

function updateResendCooldown() {
  if (state.resendCooldown > 0) {
    els.mfaResendCooldown.textContent = `(${state.resendCooldown}초 후 가능)`;
  }
}

/* ────────────────────────────────────────────
   유효성 검사
   ──────────────────────────────────────────── */
function validateEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
}

function showLoginError(msg) {
  els.loginErrorMsg.textContent = msg;
  els.loginError.hidden = false;
}
function hideLoginError() {
  els.loginError.hidden = true;
}

function showMfaError(msg) {
  els.mfaErrorMsg.textContent = msg;
  els.mfaError.hidden = false;
  els.mfaSentAlert.hidden = true;
}
function hideMfaError() {
  els.mfaError.hidden = true;
  els.mfaSentAlert.hidden = false;
}

function setFieldError(fieldId, errorId, msg) {
  const field = document.getElementById(fieldId);
  const error = document.getElementById(errorId);
  const input = field.querySelector('.field__input, .mfa-code-input');
  if (msg) {
    error.textContent = msg;
    input && input.classList.add('is-error');
  } else {
    error.textContent = '';
    input && input.classList.remove('is-error');
  }
}

/* ────────────────────────────────────────────
   로그인 폼 제출 — Spring Security form submit
   클라이언트 유효성 검사 후 네이티브 submit
   ──────────────────────────────────────────── */
function handleLoginSubmit(e) {
  hideLoginError();
  setFieldError('fieldEmail', 'emailError', '');
  setFieldError('fieldPw', 'pwError', '');

  const email    = els.emailInput.value.trim();
  const password = els.pwInput.value;

  // 클라이언트 유효성 검사
  let valid = true;
  if (!email) {
    setFieldError('fieldEmail', 'emailError', '이메일을 입력해 주세요.');
    valid = false;
  } else if (!validateEmail(email)) {
    setFieldError('fieldEmail', 'emailError', '올바른 이메일 형식이 아닙니다.');
    valid = false;
  }
  if (!password) {
    setFieldError('fieldPw', 'pwError', '비밀번호를 입력해 주세요.');
    valid = false;
  }

  if (!valid) {
    e.preventDefault(); // 유효성 실패 시에만 submit 차단
    return;
  }

  // 이메일 저장 처리 (submit 전에 실행)
  if (els.rememberMe.checked) {
    localStorage.setItem('ths_saved_email', email);
  } else {
    localStorage.removeItem('ths_saved_email');
  }

  // 이후 네이티브 form submit → Spring Security가 처리
}

/* ────────────────────────────────────────────
   URL 파라미터로 로그인 실패 에러 표시
   핸들러: ?error=bad_credentials&cnt=N
   ──────────────────────────────────────────── */
function handleLoginErrorFromUrl() {
  const params = new URLSearchParams(window.location.search);
  const error  = params.get('error');
  const cnt    = parseInt(params.get('cnt'), 10);

  const messages = {
    bad_credentials: `아이디, 비밀번호가 일치하지 않습니다. (${cnt}/5)`,
    locked:          '비밀번호를 5회 이상 틀려 계정이 잠겼습니다. 관리자에게 문의해 주세요.',
    disabled:        '사용이 정지된 계정입니다. 관리자에게 문의해 주세요.',
    unknown:         '로그인 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.',
    dormant:         '부모 계정에 의해 삭제 된 계정입니다. 귀사 내 계정 관리자에게 문의해 주세요.'
  };

  const msg = messages[error];
  if (msg) showLoginError(msg);
}

/* ────────────────────────────────────────────
   MFA 스텝 전환
   ──────────────────────────────────────────── */
function switchToMfa() {
  state.step = 'mfa';
  render();
  startMfaTimer();
  startResendCooldown();
  setTimeout(() => els.mfaCodeInput.focus(), 100);
}

/* ────────────────────────────────────────────
   MFA 코드 검증
   ──────────────────────────────────────────── */
function handleMfaSubmit(e) {
  e.preventDefault();
  hideMfaError();
  setFieldError('fieldMfa', 'mfaCodeError', '');

  const code = els.mfaCodeInput.value.trim();

  if (!code) {
    setFieldError('fieldMfa', 'mfaCodeError', '인증 코드를 입력해 주세요.');
    return;
  }
  if (!/^\d{6}$/.test(code)) {
    setFieldError('fieldMfa', 'mfaCodeError', '6자리 숫자를 입력해 주세요.');
    return;
  }

  state.mfaLoading = true;
  render();

  // 유효성 통과 → 네이티브 form submit
  els.mfaForm.submit();
}

/* ────────────────────────────────────────────
   MFA 재발송
   ──────────────────────────────────────────── */
function handleMfaResend() {
  hideMfaError();
  els.mfaCodeInput.value = '';
  els.mfaCodeInput.classList.remove('is-error');
  setFieldError('fieldMfa', 'mfaCodeError', '');

  /* TODO: 서버에 재발송 요청 */
  startMfaTimer();
  startResendCooldown();
  els.mfaSubmitBtn.disabled = false;

  const sentAlert = document.getElementById('mfaSentAlert');
  sentAlert.hidden = false;
  sentAlert.querySelector('span').textContent = '인증 코드를 재발송했습니다. 이메일을 확인해 주세요.';
  els.mfaCodeInput.focus();
}

/* ────────────────────────────────────────────
   이메일 저장 (localStorage)
   ──────────────────────────────────────────── */
function loadSavedEmail() {
  const saved = localStorage.getItem('ths_saved_email');
  if (saved) {
    els.emailInput.value = saved;
    els.rememberMe.checked = true;
  }
}

/* ────────────────────────────────────────────
   이벤트 바인딩
   ──────────────────────────────────────────── */
function bindEvents() {
  // 로그인 폼 제출 (유효성 검사만, 통과 시 native submit)
  els.loginForm.addEventListener('submit', handleLoginSubmit);

  // MFA 폼 제출
  els.mfaForm.addEventListener('submit', handleMfaSubmit);

  // MFA 뒤로가기
  els.mfaBackBtn.addEventListener('click', () => {
    clearInterval(state.timerInterval);
    clearInterval(state.resendInterval);
    state.step = 'login';
    render();
    els.emailInput.focus();
  });

  // MFA 재발송
  els.mfaResendBtn.addEventListener('click', handleMfaResend);

  // 비밀번호 표시 토글
  els.pwToggle.addEventListener('click', () => {
    state.pwVisible = !state.pwVisible;
    render();
  });

  // MFA 코드 입력: 숫자만, 6자리 자동 포커스
  els.mfaCodeInput.addEventListener('input', (e) => {
    e.target.value = e.target.value.replace(/\D/g, '').slice(0, 6);
    if (e.target.value.length === 6) {
      els.mfaSubmitBtn.focus();
    }
  });

  // 로그인 입력 필드 포커스 시 에러 초기화
  els.emailInput.addEventListener('focus', () => {
    setFieldError('fieldEmail', 'emailError', '');
    hideLoginError();
  });
  els.pwInput.addEventListener('focus', () => {
    setFieldError('fieldPw', 'pwError', '');
    hideLoginError();
  });
  els.mfaCodeInput.addEventListener('focus', () => {
    setFieldError('fieldMfa', 'mfaCodeError', '');
    els.mfaCodeInput.classList.remove('is-error');
  });
}

/* ────────────────────────────────────────────
   초기화
   ──────────────────────────────────────────── */
function init() {
  els = {
    stepLogin:         document.getElementById('stepLogin'),
    stepMfa:           document.getElementById('stepMfa'),
    loginForm:         document.getElementById('loginForm'),
    mfaForm:           document.getElementById('mfaForm'),
    emailInput:        document.getElementById('email'),
    pwInput:           document.getElementById('password'),
    pwToggle:          document.getElementById('pwToggle'),
    pwToggleIcon:      document.getElementById('pwToggleIcon'),
    rememberMe:        document.getElementById('rememberMe'),
    loginSubmitBtn:    document.getElementById('loginSubmitBtn'),
    loginBtnText:      document.getElementById('loginBtnText'),
    loginSpinner:      document.getElementById('loginSpinner'),
    loginError:        document.getElementById('loginError'),
    loginErrorMsg:     document.getElementById('loginErrorMsg'),
    mfaBackBtn:        document.getElementById('mfaBackBtn'),
    mfaEmailDisplay:   document.getElementById('mfaEmailDisplay'),
    mfaEmailInput:     document.getElementById('mfaEmailInput'),
    mfaCodeInput:      document.getElementById('mfaCode'),
    mfaSubmitBtn:      document.getElementById('mfaSubmitBtn'),
    mfaBtnText:        document.getElementById('mfaBtnText'),
    mfaSpinner:        document.getElementById('mfaSpinner'),
    mfaError:          document.getElementById('mfaError'),
    mfaErrorMsg:       document.getElementById('mfaErrorMsg'),
    mfaSentAlert:      document.getElementById('mfaSentAlert'),
    mfaTimerDisplay:   document.getElementById('mfaTimerDisplay'),
    mfaResendBtn:      document.getElementById('mfaResendBtn'),
    mfaResendCooldown: document.getElementById('mfaResendCooldown'),
  };

  loadSavedEmail();
  bindEvents();
  render();

  // URL 파라미터로 넘어온 로그인 에러 처리
  handleLoginErrorFromUrl();
}

document.addEventListener('DOMContentLoaded', init);