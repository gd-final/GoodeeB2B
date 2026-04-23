'use strict';

let els = {};

function setFindIdResult(result) {
  state.foundEmail = result?.email || null;
  state.foundJoinDate = result?.created || null;
  state.foundCompany = result?.bizName || null;
}

function renderFindIdResult() {
  if (!els.findIdCard || !els.findIdEmpty) return;

  if (state.foundEmail) {
    els.findIdCard.hidden = false;
    els.findIdEmpty.hidden = true;
    els.resultEmail.textContent = state.foundEmail;
    els.resultJoinDate.textContent = state.foundJoinDate || '-';
    els.resultCompany.textContent = state.foundCompany || '-';
  } else {
    els.findIdCard.hidden = true;
    els.findIdEmpty.hidden = false;
  }
}

async function handleCheckBizNo() {
  clearError('bizNo');

  const input = $id('bizNo');
  const bizNo = input?.value.trim() || '';
  const digits = bizNo.replace(/\D/g, '');

  if (!bizNo) {
    showError('bizNo', '사업자등록번호를 입력해 주세요.');
    return;
  }
  if (digits.length !== 10) {
    showError('bizNo', '사업자등록번호 10자리를 모두 입력해 주세요.');
    return;
  }

  const btn = $id('btn-check-bizno');
  setButtonLoading(btn, true);

  try {
    const result = await apiCheckBizNoInDb(bizNo);
    if (result && result.status === 200) {
      state.bizNoVerified = true;
      state.bizNo = formatBizNo(bizNo);
      state.formData.bizNo = digits;
      markSuccess('bizNo');
      const resultBox = $id('bizno-result');
      if (resultBox) {
        resultBox.hidden = false;
        resultBox.classList.remove('reg-result--error');
      }
      const title = document.querySelector('#bizno-result .reg-result__title');
      const sub = document.querySelector('#bizno-result .reg-result__sub');
      if (title) title.textContent = result.data.message;
      if (sub) sub.textContent = '사업자번호가 확인되었습니다.';
      if (input) {
        input.readOnly = true;
        input.classList.add('is-readonly');
      }
      const nextBtn = $id('btn-step1-next');
      if (nextBtn) {
        nextBtn.disabled = false;
        nextBtn.removeAttribute('aria-disabled');
      }
    } else {
      state.bizNoVerified = false;
      if ($id('bizno-result')) $id('bizno-result').hidden = true;
      showError('bizNo', result?.data.message || '가입된 사업자번호가 아닙니다.');
    }
  } catch {
    showError('bizNo', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false);
  }
}

function handleBizNoInput(e) {
  e.target.value = formatBizNo(e.target.value);
  state.bizNo = e.target.value;
  state.bizNoVerified = false;
  clearError('bizNo');
  const resultBox = $id('bizno-result');
  if (resultBox) resultBox.hidden = true;
  const nextBtn = $id('btn-step1-next');
  if (nextBtn) {
    nextBtn.disabled = true;
    nextBtn.setAttribute('aria-disabled', 'true');
  }
}

function handleStep1Next() {
  if (!state.bizNoVerified) return;
  const display = $id('bizNoDisplay');
  if (display) display.value = state.bizNo;
  state.currentStep = 2;
  renderStep();
}

async function fetchFindIdResult() {
  const payload = {
    b_no: state.formData.bizNo || state.bizNo.replace(/\D/g, ''),
    b_nm: $id('companyName')?.value.trim(),
    p_nm: $id('ceoName')?.value.trim(),
    b_sector: $id('bizType')?.value.trim(),
    start_dt: $id('openDate')?.value.trim().replace(/-/g, ''),
  };

  const response = await apiFindId(payload);
  if (response && response.status === 200 && response.data?.success) {
    setFindIdResult(response.data.data);
    return true;
  }

  setFindIdResult(null);
  return false;
}

async function handleStep2NextForFindId(event) {
  event.preventDefault();
  event.stopImmediatePropagation();

  if (!state.bizInfoVerified) return;

  const btn = $id('btn-step2-next');
  setButtonLoading(btn, true);

  try {
    await fetchFindIdResult();
  } finally {
    setButtonLoading(btn, false);
    state.currentStep = 3;
    renderStep();
    renderFindIdResult();
  }
}

function bindFindIdEvents() {
  $id('bizNo')?.addEventListener('input', handleBizNoInput);
  $id('btn-check-bizno')?.addEventListener('click', handleCheckBizNo);
  $id('bizNo')?.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') handleCheckBizNo();
  });
  $id('btn-step1-next')?.addEventListener('click', handleStep1Next);
  $id('btn-step2-next')?.addEventListener('click', handleStep2NextForFindId, true);
}

function init() {
  els = {
    findIdCard: $id('find-id-card'),
    findIdEmpty: $id('find-id-empty'),
    resultEmail: $id('result-email'),
    resultJoinDate: $id('result-join-date'),
    resultCompany: $id('result-company'),
  };

  bindStep2Events();
  bindFindIdEvents();
  renderStep();
  renderStepper();
  renderFindIdResult();
}

document.addEventListener('DOMContentLoaded', init);
