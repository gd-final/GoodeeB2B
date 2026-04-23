'use strict';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

let emailAuthTimer = null;
let emailAuthRemain = 0;

function apiCheckEmailExists(email) {
  return axios
    .post('/api/auth/find/email', { email }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
    .catch(err => err.response);
}

function apiCheckBizNoMatch(email, bizNo) {
  return axios
    .post('/api/auth/email/biz/match', { email, b_no: bizNo.replace(/\D/g, '') }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
    .catch(err => err.response);
}

function apiSendEmailAuthCode(email) {
  return axios
    .post('/api/auth/email/code', { email }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
    .catch(err => err.response);
}

function apiVerifyEmailAuthCode(email, code) {
  return axios
    .post('/api/auth/email/verify/code', { email, code }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
    .catch(err => err.response);
}

function apiChangePassword(email, newPassword) {
  return axios
    .post('/api/auth/change/password', { email, newPassword }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
    .catch(err => err.response);
}

function isOkResponse(res) {
  return !!res && res.status === 200 && (res.status === 'OK' || res.data?.success === true || res.data?.status === 'OK');
}

function responseMessage(res, fallback) {
  const data = res?.data;
  if (typeof data === 'string' && data.trim()) return data;
  if (data && typeof data.message === 'string' && data.message.trim()) return data.message;
  if (data && typeof data.msg === 'string' && data.msg.trim()) return data.msg;
  return fallback;
}

function setResultBox(boxId, options = {}) {
  const box = $id(boxId);
  if (!box) return;

  if (typeof options.hidden === 'boolean') box.hidden = options.hidden;
  box.classList.toggle('reg-result--error', !!options.error);

  const icon = box.querySelector('.reg-result__icon');
  if (icon && options.iconClass) icon.className = options.iconClass;

  const title = box.querySelector('.reg-result__title');
  if (title && options.title != null) title.textContent = options.title;

  const sub = box.querySelector('.reg-result__sub');
  if (sub && options.sub != null) sub.textContent = options.sub;
}

function showStep3VerifyState() {
  const verifyBtn = $id('btn-step3-verify');
  const nextBtn = $id('btn-step3-next');
  if (verifyBtn) verifyBtn.hidden = false;
  if (nextBtn) {
    nextBtn.hidden = true;
    nextBtn.disabled = true;
    nextBtn.setAttribute('aria-disabled', 'true');
  }
}

function showStep3NextState() {
  const verifyBtn = $id('btn-step3-verify');
  const nextBtn = $id('btn-step3-next');
  if (verifyBtn) verifyBtn.hidden = true;
  if (nextBtn) {
    nextBtn.hidden = false;
    nextBtn.disabled = false;
    nextBtn.removeAttribute('aria-disabled');
  }
}

function syncVerifiedEmailField() {
  const field = $id('verifiedEmail');
  if (field) field.value = state.formData.email || '';
}

function clearEmailAuthTimer() {
  if (emailAuthTimer) {
    clearInterval(emailAuthTimer);
    emailAuthTimer = null;
  }
}

function formatAuthTimer(seconds) {
  const m = String(Math.floor(seconds / 60)).padStart(2, '0');
  const s = String(seconds % 60).padStart(2, '0');
  return `${m}:${s}`;
}

function startEmailAuthTimer() {
  clearEmailAuthTimer();
  emailAuthRemain = 600;

  const timerEl = $id('auth-timer');
  if (timerEl) {
    timerEl.classList.remove('is-urgent');
    timerEl.textContent = formatAuthTimer(emailAuthRemain);
  }

  emailAuthTimer = setInterval(() => {
    emailAuthRemain -= 1;

    if (timerEl) {
      timerEl.textContent = formatAuthTimer(Math.max(emailAuthRemain, 0));
      timerEl.classList.toggle('is-urgent', emailAuthRemain <= 60 && emailAuthRemain > 0);
    }

    if (emailAuthRemain <= 0) {
      clearEmailAuthTimer();
      state.emailAuthVerified = false;
      const verifyBtn = $id('btn-verify-email-auth');
      if (verifyBtn) {
        verifyBtn.disabled = true;
        verifyBtn.setAttribute('aria-disabled', 'true');
      }
      const changeBtn = $id('btn-change-password');
      if (changeBtn) {
        changeBtn.disabled = true;
        changeBtn.setAttribute('aria-disabled', 'true');
      }
      showError('emailAuthCode', '인증 유효 시간이 만료되었습니다. 다시 인증번호를 요청해 주세요.');
    }
  }, 1000);
}

function validateEmailStep() {
  clearError('userEmail');
  const email = $id('userEmail')?.value.trim() || '';

  if (!email) {
    showError('userEmail', '이메일 주소를 입력해 주세요.');
    return null;
  }
  if (!EMAIL_RE.test(email)) {
    showError('userEmail', '올바른 이메일 형식으로 입력해 주세요.');
    return null;
  }
  return email;
}

async function handleCheckEmail() {
  const email = validateEmailStep();
  if (!email) return;

  const btn = $id('btn-check-email');
  setButtonLoading(btn, true);

  try {
    const res = await apiCheckEmailExists(email);
    if (isOkResponse(res)) {
      state.emailVerified = true;
      state.formData.email = email;

      const input = $id('userEmail');
      if (input) {
        input.readOnly = true;
        input.classList.add('is-readonly');
      }
      markSuccess('userEmail');
      const resultBox = $id('email-result');
      if (resultBox) resultBox.hidden = false;

      const nextBtn = $id('btn-step1-next');
      if (nextBtn) {
        nextBtn.disabled = false;
        nextBtn.removeAttribute('aria-disabled');
      }
    } else {
      state.emailVerified = false;
      showError('userEmail', responseMessage(res, '가입된 이메일 주소를 찾을 수 없습니다.'));
      const resultBox = $id('email-result');
      if (resultBox) resultBox.hidden = true;
    }
  } catch {
    showError('userEmail', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false);
  }
}

function handleEmailStep1Next() {
  if (!state.emailVerified) return;
  state.currentStep = 2;
  renderStep();
  renderStepper();
}

function handleBizNoInput(e) {
  const formatted = formatBizNo(e.target.value);
  e.target.value = formatted;
  state.bizNo = formatted;
  state.bizNoVerified = false;
  clearError('bizNo');
  const resultBox = $id('bizno-result');
  if (resultBox) resultBox.hidden = true;
  const nextBtn = $id('btn-step2-next');
  if (nextBtn) {
    nextBtn.disabled = true;
    nextBtn.setAttribute('aria-disabled', 'true');
  }
}

function validateBizNoStep() {
  clearError('bizNo');
  const bizNo = $id('bizNo')?.value.trim() || '';
  const digits = bizNo.replace(/\D/g, '');

  if (!bizNo) {
    showError('bizNo', '사업자등록번호를 입력해 주세요.');
    return null;
  }
  if (digits.length !== 10) {
    showError('bizNo', '사업자등록번호는 10자리 숫자로 입력해 주세요.');
    return null;
  }
  return bizNo;
}

async function handleCheckBizNo() {
  if (!state.emailVerified) {
    showError('bizNo', '이메일 인증을 먼저 완료해 주세요.');
    return;
  }

  const bizNo = validateBizNoStep();
  if (!bizNo) return;

  const btn = $id('btn-check-bizno');
  setButtonLoading(btn, true);

  try {
    const res = await apiCheckBizNoMatch(state.formData.email, bizNo);
    if (isOkResponse(res)) {
      state.bizNoVerified = true;
      state.bizNo = formatBizNo(bizNo);
      state.formData.bizNo = bizNo.replace(/\D/g, '');

      const input = $id('bizNo');
      if (input) {
        input.readOnly = true;
        input.classList.add('is-readonly');
      }
      markSuccess('bizNo');

      const resultBox = $id('bizno-result');
      if (resultBox) {
        resultBox.hidden = false;
        setResultBox('bizno-result', {
          error: false,
          iconClass: 'fas fa-check-circle reg-result__icon',
          title: responseMessage(res, '사업자등록번호가 확인되었습니다'),
          sub: '입력하신 사업자등록번호가 가입 정보와 일치합니다.',
        });
      }

      const nextBtn = $id('btn-step2-next');
      if (nextBtn) {
        nextBtn.disabled = false;
        nextBtn.removeAttribute('aria-disabled');
      }
    } else {
      state.bizNoVerified = false;
      const resultBox = $id('bizno-result');
      if (resultBox) resultBox.hidden = true;
      showError('bizNo', responseMessage(res, '해당 계정의 사업자등록번호와 일치하지 않습니다.'));
    }
  } catch {
    showError('bizNo', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false);
  }
}

function handleBizNoStepNext() {
  if (!state.bizNoVerified) return;
  const display = $id('bizNoDisplay');
  if (display) display.value = state.bizNo || formatBizNo($id('bizNo')?.value || '');
  state.currentStep = 3;
  renderStep();
  renderStepper();
}

function isValidCalendarDate(value) {
  if (!DATE_RE.test(value)) return false;
  const [year, month, day] = value.split('-').map(Number);
  const date = new Date(year, month - 1, day);
  return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day;
}

function handleBizInfoInput() {
  state.bizInfoVerified = false;
  clearError('companyName');
  clearError('ceoName');
  clearError('openDate');
  clearError('bizType');
  const resultBox = $id('bizinfo-result');
  if (resultBox) resultBox.hidden = true;
  showStep3VerifyState();
}

function validateBizInfoStep() {
  let valid = true;

  const companyName = $id('companyName')?.value.trim() || '';
  const ceoName = $id('ceoName')?.value.trim() || '';
  const openDate = $id('openDate')?.value.trim() || '';
  const bizType = $id('bizType')?.value.trim() || '';

  if (!companyName) {
    showError('companyName', '회사명을 입력해 주세요.');
    valid = false;
  } else {
    clearError('companyName');
  }

  if (!ceoName) {
    showError('ceoName', '대표자명을 입력해 주세요.');
    valid = false;
  } else {
    clearError('ceoName');
  }

  if (!openDate) {
    showError('openDate', '개업일자를 입력해 주세요.');
    valid = false;
  } else if (!isValidCalendarDate(openDate)) {
    showError('openDate', 'YYYY-MM-DD 형식의 올바른 날짜를 입력해 주세요.');
    valid = false;
  } else {
    clearError('openDate');
  }

  if (!bizType) {
    showError('bizType', '업태를 입력해 주세요.');
    valid = false;
  } else {
    clearError('bizType');
  }

  return valid;
}

async function handleVerifyBizInfo() {
  if (!state.bizNoVerified) {
    showError('companyName', '사업자등록번호 확인을 먼저 완료해 주세요.');
    return;
  }
  if (!validateBizInfoStep()) return;

  const btn = $id('btn-step3-verify');
  setButtonLoading(btn, true);

  const payload = {
    b_no: state.formData.bizNo || (state.bizNo || '').replace(/\D/g, ''),
    b_nm: $id('companyName')?.value.trim() || '',
    p_nm: $id('ceoName')?.value.trim() || '',
    start_dt: ($id('openDate')?.value.trim() || '').replace(/-/g, ''),
    b_sector: $id('bizType')?.value.trim() || '',
  };

  try {
    const res = await apiVerifyBizInfo(payload);
    if (isOkResponse(res)) {
      state.bizInfoVerified = true;
      Object.assign(state.formData, {
        bizName: payload.b_nm,
        bizCeo: payload.p_nm,
        bizSector: payload.b_sector,
      });

      setResultBox('bizinfo-result', {
        hidden: false,
        error: false,
        iconClass: 'fas fa-building reg-result__icon',
        title: '사업자 정보가 확인되었습니다',
        sub: '입력하신 정보가 사업자등록정보와 일치합니다.',
      });
      showStep3NextState();
    } else {
      state.bizInfoVerified = false;
      setResultBox('bizinfo-result', {
        hidden: false,
        error: true,
        iconClass: 'fas fa-times-circle reg-result__icon',
        title: '사업자 정보가 일치하지 않습니다',
        sub: responseMessage(res, '입력하신 정보와 사업자등록정보를 다시 확인해 주세요.'),
      });
      showStep3VerifyState();
    }
  } catch {
    setResultBox('bizinfo-result', {
      hidden: false,
      error: true,
      iconClass: 'fas fa-times-circle reg-result__icon',
      title: '서버 오류가 발생했습니다',
      sub: '잠시 후 다시 시도해 주세요.',
    });
    showStep3VerifyState();
  } finally {
    setButtonLoading(btn, false);
  }
}

function handleBizInfoStepNext() {
  if (!state.bizInfoVerified) return;
  syncVerifiedEmailField();
  state.currentStep = 4;
  renderStep();
  renderStepper();
}

function validatePasswords() {
  const pw = $id('newPassword')?.value || '';
  const pw2 = $id('newPasswordConfirm')?.value || '';
  let valid = true;

  if (!pw) {
    showError('newPassword', '새 비밀번호를 입력해 주세요.');
    valid = false;
  } else if (evaluatePasswordStrength(pw) < 2) {
    showError('newPassword', '영문, 숫자, 특수문자 조합의 8자 이상 비밀번호를 사용해 주세요.');
    valid = false;
  } else {
    clearError('newPassword');
  }

  if (!pw2) {
    showError('newPasswordConfirm', '비밀번호 확인을 입력해 주세요.');
    valid = false;
  } else if (pw && pw !== pw2) {
    showError('newPasswordConfirm', '비밀번호가 일치하지 않습니다.');
    valid = false;
  } else {
    clearError('newPasswordConfirm');
  }

  return valid;
}

function handlePasswordInput() {
  const pw = $id('newPassword')?.value || '';
  renderPasswordStrength(pw);
  clearError('newPassword');

  const confirm = $id('newPasswordConfirm')?.value || '';
  if (!confirm) {
    clearError('newPasswordConfirm');
    return;
  }

  if (pw && pw !== confirm) {
    showError('newPasswordConfirm', '비밀번호가 일치하지 않습니다.');
  } else {
    clearError('newPasswordConfirm');
  }
}

function handlePasswordConfirmInput() {
  const pw = $id('newPassword')?.value || '';
  const confirm = $id('newPasswordConfirm')?.value || '';
  if (!confirm) {
    clearError('newPasswordConfirm');
    return;
  }

  if (pw && pw !== confirm) {
    showError('newPasswordConfirm', '비밀번호가 일치하지 않습니다.');
  } else {
    clearError('newPasswordConfirm');
  }
}

async function handleSendEmailAuth() {
  syncVerifiedEmailField();
  if (!validatePasswords()) return;

  const btn = $id('btn-send-email-auth');
  setButtonLoading(btn, true);

  try {
    const res = await `apiSendEmailAuthCode`(state.formData.email);
    if (isOkResponse(res)) {
      const section = $id('email-auth-section');
      if (section) {
        section.hidden = false;
        section.setAttribute('aria-hidden', 'false');
      }

      const targetEl = $id('auth-target-email');
      if (targetEl) targetEl.textContent = state.formData.email;

      state.emailAuthVerified = false;
      const authResult = $id('email-auth-result');
      if (authResult) authResult.hidden = true;

      const codeInput = $id('emailAuthCode');
      if (codeInput) {
        codeInput.value = '';
        codeInput.readOnly = false;
        codeInput.classList.remove('is-readonly', 'is-error');
      }

      const verifyBtn = $id('btn-verify-email-auth');
      if (verifyBtn) {
        verifyBtn.disabled = false;
        verifyBtn.removeAttribute('aria-disabled');
      }

      const changeBtn = $id('btn-change-password');
      if (changeBtn) {
        changeBtn.disabled = true;
        changeBtn.setAttribute('aria-disabled', 'true');
      }

      clearError('verifiedEmail');
      startEmailAuthTimer();
    } else {
      showError('verifiedEmail', responseMessage(res, '인증번호 발송에 실패했습니다. 잠시 후 다시 시도해 주세요.'));
    }
  } catch {
    showError('verifiedEmail', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false);
  }
}

async function handleVerifyEmailAuth() {
  clearError('emailAuthCode');
  const code = $id('emailAuthCode')?.value.trim() || '';

  if (!code) {
    showError('emailAuthCode', '인증번호를 입력해 주세요.');
    return;
  }
  if (!/^\d{6}$/.test(code)) {
    showError('emailAuthCode', '숫자 6자리를 입력해 주세요.');
    return;
  }

  const btn = $id('btn-verify-email-auth');
  setButtonLoading(btn, true);

  try {
    const res = await apiVerifyEmailAuthCode(state.formData.email, code);
    if (isOkResponse(res)) {
      clearEmailAuthTimer();
      state.emailAuthVerified = true;

      const codeInput = $id('emailAuthCode');
      if (codeInput) {
        codeInput.readOnly = true;
        codeInput.classList.add('is-readonly');
      }
      if (btn) {
        btn.disabled = true;
        btn.setAttribute('aria-disabled', 'true');
      }

      setResultBox('email-auth-result', {
        hidden: false,
        error: false,
        iconClass: 'fas fa-check-circle reg-result__icon',
        title: responseMessage(res, '인증 되었습니다.'),
        sub: '비밀번호 변경 버튼을 눌러 절차를 완료해 주세요.',
      });

      const changeBtn = $id('btn-change-password');
      if (changeBtn) {
        changeBtn.disabled = false;
        changeBtn.removeAttribute('aria-disabled');
      }
    } else {
      state.emailAuthVerified = false;
      showError('emailAuthCode', responseMessage(res, '인증번호가 일치하지 않습니다.'));
    }
  } catch {
    showError('emailAuthCode', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false);
  }
}

async function handleChangePassword() {
  if (!state.emailAuthVerified) {
    showError('emailAuthCode', '이메일 인증을 먼저 완료해 주세요.');
    return;
  }
  if (!validatePasswords()) return;

  const btn = $id('btn-change-password');
  setButtonLoading(btn, true);

  try {
    const newPassword = $id('newPassword')?.value || '';
    const res = await apiChangePassword(state.formData.email, newPassword);
    if (isOkResponse(res)) {
      clearEmailAuthTimer();
      const completeEmail = $id('complete-email');
      if (completeEmail) completeEmail.textContent = state.formData.email || '';
      state.currentStep = 5;
      renderStep();
      renderStepper();
    } else {
      showError('newPassword', responseMessage(res, '비밀번호 변경에 실패했습니다. 다시 시도해 주세요.'));
    }
  } catch {
    showError('newPassword', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false);
  }
}

function bindFindPwEvents() {
  const emailInput = $id('userEmail');
  if (emailInput) {
    emailInput.addEventListener('input', () => {
      state.emailVerified = false;
      clearError('userEmail');
      const resultBox = $id('email-result');
      if (resultBox) resultBox.hidden = true;
      const nextBtn = $id('btn-step1-next');
      if (nextBtn) {
        nextBtn.disabled = true;
        nextBtn.setAttribute('aria-disabled', 'true');
      }
    });
    emailInput.addEventListener('keydown', e => {
      if (e.key === 'Enter') handleCheckEmail();
    });
  }
  $id('btn-check-email')?.addEventListener('click', handleCheckEmail);
  $id('btn-step1-next')?.addEventListener('click', handleEmailStep1Next);

  const bizNoInput = $id('bizNo');
  if (bizNoInput) {
    bizNoInput.addEventListener('input', handleBizNoInput);
    bizNoInput.addEventListener('keydown', e => {
      if (e.key === 'Enter') handleCheckBizNo();
    });
  }
  $id('btn-check-bizno')?.addEventListener('click', handleCheckBizNo);
  $id('btn-step2-next')?.addEventListener('click', handleBizNoStepNext);

  ['companyName', 'ceoName', 'openDate', 'bizType'].forEach(id => {
    const el = $id(id);
    if (!el) return;
    if (id === 'openDate') {
      el.addEventListener('input', e => {
        e.target.value = formatDateInput(e.target.value);
        handleBizInfoInput();
      });
      el.addEventListener('keydown', e => {
        if (e.key === 'Enter') handleVerifyBizInfo();
      });
      return;
    }
    el.addEventListener('input', handleBizInfoInput);
    el.addEventListener('keydown', e => {
      if (e.key === 'Enter') handleVerifyBizInfo();
    });
  });
  $id('btn-step3-verify')?.addEventListener('click', handleVerifyBizInfo);
  $id('btn-step3-next')?.addEventListener('click', handleBizInfoStepNext);

  const newPw = $id('newPassword');
  if (newPw) {
    newPw.addEventListener('input', handlePasswordInput);
    newPw.addEventListener('keydown', e => {
      if (e.key === 'Enter') handleSendEmailAuth();
    });
  }

  const newPwConfirm = $id('newPasswordConfirm');
  if (newPwConfirm) {
    newPwConfirm.addEventListener('input', handlePasswordConfirmInput);
    newPwConfirm.addEventListener('keydown', e => {
      if (e.key === 'Enter') handleSendEmailAuth();
    });
  }

  document.querySelectorAll('.reg-pw-toggle').forEach(btn => {
    btn.addEventListener('click', () => {
      const input = $id(btn.dataset.target);
      if (!input) return;
      const isText = input.type === 'text';
      input.type = isText ? 'password' : 'text';
      const icon = btn.querySelector('i');
      if (icon) icon.className = isText ? 'fas fa-eye' : 'fas fa-eye-slash';
    });
  });

  $id('btn-send-email-auth')?.addEventListener('click', handleSendEmailAuth);

  const codeInput = $id('emailAuthCode');
  if (codeInput) {
    codeInput.addEventListener('input', e => {
      e.target.value = e.target.value.replace(/\D/g, '').slice(0, 6);
      clearError('emailAuthCode');
    });
    codeInput.addEventListener('keydown', e => {
      if (e.key === 'Enter') handleVerifyEmailAuth();
    });
  }

  $id('btn-verify-email-auth')?.addEventListener('click', handleVerifyEmailAuth);
  $id('btn-change-password')?.addEventListener('click', handleChangePassword);
}

function init() {
  syncVerifiedEmailField();
  bindFindPwEvents();
  renderStep();
  renderStepper();
}

document.addEventListener('DOMContentLoaded', init);
window.addEventListener('beforeunload', clearEmailAuthTimer);
