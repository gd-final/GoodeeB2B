'use strict';

/* ==========================================================
   withdraw.js — TradeHub Supply 회원 탈퇴
   패턴: state + render + bindEvents + init
   공통 유틸($id, showError, clearError, setButtonLoading)은
   signup_common.js 에서 제공한다고 가정.
   ========================================================== */

/* ────────────────────────────────────────────
   상태
   ──────────────────────────────────────────── */
const state = {
  currentStep: 1,       // 1~4
  allAgreed: false,     // Step 1 전체 동의 여부
  reason: null,         // Step 2 선택 사유 value
  reasonEtc: '',        // 기타 사유 텍스트
  pwVerified: false,    // Step 3 비밀번호 검증 완료
  pwVisible: false,     // 비밀번호 표시 여부
  loading: false,       // API 호출 중
  // 완료 화면용 메타
  completeEmail: '',
  graceFinalDate: '',
};

/* ────────────────────────────────────────────
   DOM 참조
   ──────────────────────────────────────────── */
let els = {};

/* ────────────────────────────────────────────
   유틸 — 공통 함수 없는 환경 대비 폴백
   ──────────────────────────────────────────── */
const $id = (id) => document.getElementById(id);

function _showError(fieldId, msg) {
  if (typeof showError === 'function') { showError(fieldId, msg); return; }
  const el = $id(`${fieldId}-error`) || $id(fieldId)?.nextElementSibling;
  if (!el) return;
  el.textContent = msg;
  el.hidden = false;
  $id(fieldId)?.classList.add('is-error');
}

function _clearError(fieldId) {
  if (typeof clearError === 'function') { clearError(fieldId); return; }
  const el = $id(`${fieldId}-error`) || $id(fieldId)?.nextElementSibling;
  if (!el) return;
  el.textContent = '';
  el.hidden = true;
  $id(fieldId)?.classList.remove('is-error');
}

function _setButtonLoading(btn, isLoading) {
  if (!btn) return;
  if (typeof setButtonLoading === 'function') { setButtonLoading(btn, isLoading); return; }
  btn.disabled = isLoading;
  if (isLoading) {
    btn.dataset.originalText = btn.textContent;
    btn.innerHTML = '<i class="fas fa-circle-notch fa-spin"></i> 처리 중...';
  } else if (btn.dataset.originalText) {
    btn.innerHTML = btn.dataset.originalText;
  }
}

/* ────────────────────────────────────────────
   API
   ──────────────────────────────────────────── */
const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';

function apiVerifyPassword(password) {
  return axios
    .post('/api/member/withdraw/verify-password',
      { password },
      { headers: { 'X-CSRF-TOKEN': csrfToken } }
    )
    .catch(err => err.response);
}

function apiRequestWithdraw(payload) {
  return axios
    .post('/api/member/withdraw',
      payload,
      { headers: { 'X-CSRF-TOKEN': csrfToken } }
    )
    .catch(err => err.response);
}

function isOkResponse(res) {
  return !!res && res.status === 200 &&
    (res.data?.success === true || res.data?.status === 'OK');
}

function responseMessage(res, fallback) {
  const d = res?.data;
  if (typeof d === 'string' && d.trim()) return d;
  if (d?.message?.trim()) return d.message;
  return fallback;
}

/* ────────────────────────────────────────────
   스텝 & 스테퍼 렌더
   ──────────────────────────────────────────── */
const STEP_IDS = ['step-1', 'step-2', 'step-3', 'step-4'];
const TOTAL_STEPS = 4;

function renderStep() {
  STEP_IDS.forEach((id, idx) => {
    const panel = $id(id);
    if (!panel) return;
    const isVisible = idx + 1 === state.currentStep;
    panel.hidden = !isVisible;
    panel.setAttribute('aria-hidden', String(!isVisible));
    if (isVisible) {
      // 포커스를 패널 첫 번째 heading으로
      const heading = panel.querySelector('h2');
      if (heading) setTimeout(() => heading.focus(), 50);
    }
  });
}

function renderStepper() {
  for (let i = 1; i <= TOTAL_STEPS; i++) {
    const item  = $id(`step-indicator-${i}`);
    const line  = $id(`step-line-${i}`);

    if (!item) continue;
    item.classList.remove('is-active', 'is-done');

    if (i < state.currentStep) {
      item.classList.add('is-done');
    } else if (i === state.currentStep) {
      item.classList.add('is-active');
    }

    if (line) {
      line.classList.toggle('is-done', i < state.currentStep);
    }
  }
}

/* ────────────────────────────────────────────
   STEP 1: 동의 체크박스 처리
   ──────────────────────────────────────────── */

/**
 * 화면에 보이는(hidden이 아닌) 필수 체크박스 목록 반환.
 * 전체 동의 체크박스(agreeAll)는 제외.
 */
function getRequiredCheckboxes() {
  return Array.from(
    document.querySelectorAll('.withdraw-agree-item__check:not(.withdraw-agree-item__check--all)')
  ).filter(cb => {
    const item = cb.closest('.withdraw-agree-item');
    return item && !item.classList.contains('withdraw-agree-item--hidden') && cb.id !== 'agreeAll';
  });
}

function syncAgreeAll() {
  const required = getRequiredCheckboxes();
  if (!required.length) return;
  const allChecked = required.every(cb => cb.checked);

  if (els.agreeAll) els.agreeAll.checked = allChecked;
  state.allAgreed = allChecked;

  const nextBtn = els.step1Next;
  if (nextBtn) {
    nextBtn.disabled = !allChecked;
    nextBtn.setAttribute('aria-disabled', String(!allChecked));
  }
}

function handleAgreeAllChange() {
  const isChecked = els.agreeAll?.checked ?? false;
  getRequiredCheckboxes().forEach(cb => { cb.checked = isChecked; });
  state.allAgreed = isChecked;

  const nextBtn = els.step1Next;
  if (nextBtn) {
    nextBtn.disabled = !isChecked;
    nextBtn.setAttribute('aria-disabled', String(!isChecked));
  }
}

function handleIndividualCheckChange() {
  syncAgreeAll();
}

/* ────────────────────────────────────────────
   STEP 2: 탈퇴 사유
   ──────────────────────────────────────────── */
function handleReasonChange(e) {
  state.reason = e.target.value;

  const etcWrap = els.reasonEtcWrap;
  const isEtc = state.reason === 'etc';
  if (etcWrap) {
    etcWrap.hidden = !isEtc;
    etcWrap.setAttribute('aria-hidden', String(!isEtc));
  }
}

function handleEtcTextInput(e) {
  state.reasonEtc = e.target.value;
  const counter = $id('etcCharCount');
  if (counter) counter.textContent = state.reasonEtc.length;
}

/* ────────────────────────────────────────────
   STEP 3: 비밀번호 인증
   ──────────────────────────────────────────── */
function handlePasswordInput() {
  const pw = els.confirmPassword?.value || '';
  _clearError('confirmPassword');

  // 뭔가 입력되면 제출 버튼 활성화 가능 상태로 두되,
  // 실제 활성화는 인증 성공 후 → 인증 전에는 항상 비활성
  const submitBtn = els.submitWithdrawBtn;
  if (submitBtn) {
    const hasInput = pw.length > 0;
    submitBtn.disabled = !hasInput;
    submitBtn.setAttribute('aria-disabled', String(!hasInput));
  }
}

function togglePasswordVisibility() {
  state.pwVisible = !state.pwVisible;
  if (els.confirmPassword) {
    els.confirmPassword.type = state.pwVisible ? 'text' : 'password';
  }
  if (els.pwToggleIcon) {
    els.pwToggleIcon.className = state.pwVisible
      ? 'fas fa-eye-slash'
      : 'fas fa-eye';
  }
}

function showAuthError(msg) {
  if (els.authError) {
    els.authError.hidden = false;
    $id('authErrorMsg').textContent = msg;
  }
}

function hideAuthError() {
  if (els.authError) els.authError.hidden = true;
}

/* ────────────────────────────────────────────
   모달 제어
   ──────────────────────────────────────────── */
function openConfirmModal() {
  const modal = els.confirmModal;
  if (!modal) return;
  modal.hidden = false;
  modal.setAttribute('aria-hidden', 'false');
  document.body.style.overflow = 'hidden';
  // 포커스 트랩: 모달 확정 버튼에 포커스
  setTimeout(() => els.modalCancelBtn?.focus(), 50);
}

function closeConfirmModal() {
  const modal = els.confirmModal;
  if (!modal) return;
  modal.hidden = true;
  modal.setAttribute('aria-hidden', 'true');
  document.body.style.overflow = '';
  els.submitWithdrawBtn?.focus();
}

/* 모달 바깥 클릭 시 닫기 */
function handleModalBackdropClick(e) {
  if (e.target === els.confirmModal) closeConfirmModal();
}

/* ESC 키로 모달 닫기 */
function handleModalKeydown(e) {
  if (e.key === 'Escape' && !els.confirmModal?.hidden) {
    closeConfirmModal();
  }
}

/* ────────────────────────────────────────────
   탈퇴 신청 제출
   ──────────────────────────────────────────── */
async function handleWithdrawSubmit() {
  closeConfirmModal();
  hideAuthError();

  const password = els.confirmPassword?.value || '';
  if (!password) {
    _showError('confirmPassword', '비밀번호를 입력해 주세요.');
    return;
  }

  state.loading = true;
  renderLoadingState(true);

  try {
    /* Step 1: 비밀번호 검증 */
    const verifyRes = await apiVerifyPassword(password);
    if (!isOkResponse(verifyRes)) {
      showAuthError(responseMessage(verifyRes, '비밀번호가 올바르지 않습니다. 다시 확인해 주세요.'));
      return;
    }

    /* Step 2: 탈퇴 신청 */
    const payload = {
      reason: state.reason,
      reasonEtc: state.reason === 'etc' ? state.reasonEtc : null,
    };
    const withdrawRes = await apiRequestWithdraw(payload);
    if (!isOkResponse(withdrawRes)) {
      showAuthError(responseMessage(withdrawRes, '탈퇴 처리 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'));
      return;
    }

    /* 성공 → 완료 화면 */
    const data = withdrawRes.data?.data || {};
    state.completeEmail   = data.email   || els.authIdentityEmail?.textContent || '';
    state.graceFinalDate  = data.graceFinalDate || calcGraceDate(7);

    renderCompleteScreen();

    state.currentStep = 4;
    renderStep();
    renderStepper();

  } catch {
    showAuthError('서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    state.loading = false;
    renderLoadingState(false);
  }
}

function renderLoadingState(isLoading) {
  const btn = els.submitWithdrawBtn;
  if (!btn) return;
  const text    = $id('withdrawBtnText');
  const spinner = $id('withdrawSpinner');
  if (text)    text.textContent = isLoading ? '처리 중...' : '탈퇴 신청하기';
  if (spinner) spinner.hidden = !isLoading;
  btn.disabled = isLoading;
}

function calcGraceDate(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return `${d.getFullYear()}년 ${d.getMonth() + 1}월 ${d.getDate()}일`;
}

function renderCompleteScreen() {
  const emailEls = [$id('completeEmail'), $id('completeEmailRepeat')];
  emailEls.forEach(el => { if (el) el.textContent = state.completeEmail; });

  const graceDateEl = $id('graceFinalDate');
  if (graceDateEl) graceDateEl.textContent = state.graceFinalDate;

  /* 유예 기간 카운트다운 — 7일 고정 표시 (실제 구현은 서버 날짜 기준) */
  const graceDaysEl = $id('graceDays');
  if (graceDaysEl) graceDaysEl.textContent = '7';
}

/* ────────────────────────────────────────────
   스텝 네비게이션
   ──────────────────────────────────────────── */
function goToStep(n) {
  state.currentStep = n;
  renderStep();
  renderStepper();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

/* Step 1 → 2 */
function handleStep1Next() {
  if (!state.allAgreed) return;
  goToStep(2);
}

/* Step 2 → 3 */
function handleStep2Next() {
  goToStep(3);
  // 비밀번호 필드에 자동 포커스
  setTimeout(() => els.confirmPassword?.focus(), 150);
}

/* Step 3 → 모달 표시 (비밀번호 입력 여부 검사 후) */
function handleStep3SubmitClick() {
  hideAuthError();
  const pw = els.confirmPassword?.value || '';
  if (!pw) {
    _showError('confirmPassword', '비밀번호를 입력해 주세요.');
    els.confirmPassword?.focus();
    return;
  }
  openConfirmModal();
}

/* ────────────────────────────────────────────
   이벤트 바인딩
   ──────────────────────────────────────────── */
function bindEvents() {

  /* ── Step 1: 개별 체크박스 ── */
  document.querySelectorAll('.withdraw-agree-item__check:not(.withdraw-agree-item__check--all)')
    .forEach(cb => cb.addEventListener('change', handleIndividualCheckChange));

  /* 전체 동의 */
  els.agreeAll?.addEventListener('change', handleAgreeAllChange);

  /* Step 1 → 2 */
  els.step1Next?.addEventListener('click', handleStep1Next);

  /* ── Step 2: 사유 선택 ── */
  document.querySelectorAll('input[name="withdrawReason"]')
    .forEach(radio => radio.addEventListener('change', handleReasonChange));

  els.reasonEtcText?.addEventListener('input', handleEtcTextInput);

  /* Step 2 → 3 */
  els.step2Next?.addEventListener('click', handleStep2Next);

  /* Step 2 → 1 (뒤로) */
  els.step2Back?.addEventListener('click', () => goToStep(1));

  /* ── Step 3: 비밀번호 ── */
  els.confirmPassword?.addEventListener('input', handlePasswordInput);
  els.confirmPassword?.addEventListener('keydown', e => {
    if (e.key === 'Enter') handleStep3SubmitClick();
  });

  els.pwToggleBtn?.addEventListener('click', togglePasswordVisibility);

  /* 탈퇴 신청 버튼 → 모달 열기 */
  els.submitWithdrawBtn?.addEventListener('click', handleStep3SubmitClick);

  /* Step 3 → 2 (뒤로) */
  els.step3Back?.addEventListener('click', () => goToStep(2));

  /* ── 모달 ── */
  els.modalConfirmBtn?.addEventListener('click', handleWithdrawSubmit);
  els.modalCancelBtn?.addEventListener('click', closeConfirmModal);
  els.confirmModal?.addEventListener('click', handleModalBackdropClick);
  document.addEventListener('keydown', handleModalKeydown);
}

/* ────────────────────────────────────────────
   초기화
   ──────────────────────────────────────────── */
function init() {
  els = {
    /* Step 1 */
    agreeAll:          $id('agreeAll'),
    step1Next:         $id('btn-step1-next'),

    /* Step 2 */
    reasonEtcWrap:     $id('reasonEtcWrap'),
    reasonEtcText:     $id('reasonEtcText'),
    step2Next:         $id('btn-step2-next'),
    step2Back:         $id('btn-step2-back'),

    /* Step 3 */
    authError:         $id('authError'),
    confirmPassword:   $id('confirmPassword'),
    pwToggleBtn:       $id('pwToggleBtn'),
    pwToggleIcon:      $id('pwToggleIcon'),
    authIdentityEmail: $id('authIdentityEmail'),
    submitWithdrawBtn: $id('btn-submit-withdraw'),
    step3Back:         $id('btn-step3-back'),

    /* 모달 */
    confirmModal:      $id('confirmModal'),
    modalConfirmBtn:   $id('modalConfirmBtn'),
    modalCancelBtn:    $id('modalCancelBtn'),
  };

  /* 초기 상태 렌더 */
  renderStep();
  renderStepper();

  /* 조건부로 노출된 필수 체크박스가 하나도 없으면 동의 초기 상태 sync */
  syncAgreeAll();

  bindEvents();
}

document.addEventListener('DOMContentLoaded', init);
