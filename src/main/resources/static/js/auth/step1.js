'use strict';

/* =====================================================
   step1.js — 사업자번호 유효성 확인
   의존: common.js, business_api.js (apiCheckBizNo)
   ===================================================== */

function handleBizNoInput(e) {
  e.target.value = formatBizNo(e.target.value);
  state.bizNo = e.target.value;
  state.bizNoVerified = false;
  clearError('bizNo');
  $id('bizno-result').hidden = true;
  const btn = $id('btn-step1-next');
  btn.disabled = true;
  btn.setAttribute('aria-disabled', 'true');
}

async function handleCheckBizNo() {
  clearError('bizNo');
  const bizNo = $id('bizNo').value.trim();
  if (!bizNo) { showError('bizNo', '사업자번호를 입력해 주세요.'); return; }
  if (bizNo.replace(/\D/g, '').length !== 10) {
    showError('bizNo', '사업자번호 10자리를 모두 입력해 주세요.');
    return;
  }

  const btn = $id('btn-check-bizno');
  setButtonLoading(btn, true);

  try {
    const result = await apiCheckBizNo(bizNo);
    if (result.status === 200) {
      console.log(result);
      state.bizNoVerified = true;
      state.bizNo = bizNo;
      state.formData.bizNo = bizNo.replaceAll('-','');
      markSuccess('bizNo');
      const resultBox = $id('bizno-result');
      resultBox.hidden = false;
      resultBox.classList.remove('reg-result--error');
      $id('bizno-result-text').textContent = result.message;
      const nextBtn = $id('btn-step1-next');
      nextBtn.disabled = false;
      nextBtn.removeAttribute('aria-disabled');
    } else {
      showError('bizNo', result.data.message);
      $id('bizno-result').hidden = true;
    }
  } catch {
    showError('bizNo', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
  } finally {
    setButtonLoading(btn, false, '확인');
  }
}

function handleStep1Next() {
  if (!state.bizNoVerified) return;
  state.currentStep = 2;
  const display = $id('bizNoDisplay');
  if (display) display.value = state.bizNo;
  renderStep();
}

function bindStep1Events() {
  const bizNoInput = $id('bizNo');
  if (bizNoInput) {
    bizNoInput.addEventListener('input', handleBizNoInput);
    bizNoInput.addEventListener('keydown', e => { if (e.key === 'Enter') handleCheckBizNo(); });
  }
  $id('btn-check-bizno')?.addEventListener('click', handleCheckBizNo);
  $id('btn-step1-next')?.addEventListener('click', handleStep1Next);
}
