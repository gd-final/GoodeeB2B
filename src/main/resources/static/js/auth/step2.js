'use strict';

/* =====================================================
   step2.js — 사업자 정보 진위 확인
   의존: common.js, business_api.js (apiVerifyBizInfo)
   ===================================================== */

function validateStep2Fields() {
  let valid = true;
  const fields = [
    { id: 'companyName', msg: '회사명을 입력해 주세요.' },
    { id: 'ceoName',     msg: '대표자명을 입력해 주세요.' },
    { id: 'openDate',    msg: '개업일자를 입력해 주세요. (YYYY-MM-DD)' },
    { id: 'bizType',     msg: '업태/업종을 입력해 주세요.' },
  ];
  fields.forEach(f => {
    const el = $id(f.id);
    if (!el || !el.value.trim()) { showError(f.id, f.msg); valid = false; }
    else clearError(f.id);
  });
  const od = $id('openDate');
  if (od && od.value && !/^\d{4}-\d{2}-\d{2}$/.test(od.value)) {
    showError('openDate', 'YYYY-MM-DD 형식으로 입력해 주세요. (예: 2015-03-22)');
    valid = false;
  }
  return valid;
}

async function handleVerifyBizInfo() {
  if (!validateStep2Fields()) return;

  const btn = $id('btn-step2-verify');
  setButtonLoading(btn, true);

  const data = {
    b_no:     state.bizNo.replaceAll('-', ''),
    b_nm:     $id('companyName').value.trim(),
    p_nm:     $id('ceoName').value.trim(),
    start_dt: $id('openDate').value.trim().replaceAll('-', ''),
    b_sector: $id('bizType').value.trim(),
  };

  try {
    const result = await apiVerifyBizInfo(data);
    const resultBox = $id('bizinfo-result');
    if (result.status === 200 && result.data.success) {
      state.bizInfoVerified = true;
      Object.assign(state.formData, {
        name: data.b_nm,
        bizName: data.b_nm,
        bizSector: data.b_sector,
        bizCeo: data.p_nm,
      });
      resultBox.querySelector('.reg-result__icon').className = 'fas fa-building reg-result__icon';
      resultBox.querySelector('.reg-result__title').textContent = '사업자 정보가 확인되었습니다';
      resultBox.querySelector('.reg-result__sub').textContent = '입력하신 정보가 국세청 등록 정보와 일치합니다.';
      resultBox.hidden = false;
      resultBox.classList.remove('reg-result--error');
      btn.hidden = true;
      const nextBtn = $id('btn-step2-next');
      nextBtn.hidden = false;
      nextBtn.disabled = false;
      nextBtn.removeAttribute('aria-disabled');
      setButtonLoading(btn, false, '<i class="fas fa-shield-alt"></i> 확인 완료');
      btn.disabled = true;
    } else {
      resultBox.hidden = false;
      resultBox.classList.add('reg-result--error');
      resultBox.querySelector('.reg-result__title').textContent = '정보 불일치';
      resultBox.querySelector('.reg-result__sub').textContent = result.message;
      resultBox.querySelector('.reg-result__icon').className = 'fas fa-times-circle reg-result__icon';
      setButtonLoading(btn, false, '<i class="fas fa-shield-alt"></i> 다시 확인');
    }
  } catch {
    showError('companyName', '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
    setButtonLoading(btn, false, '<i class="fas fa-shield-alt"></i> 진위 확인');
  }
}

function handleStep2Next() {
  if (!state.bizInfoVerified) return;
  state.currentStep = 3;
  renderStep();
}

function bindStep2Events() {
  const openDateInput = $id('openDate');
  if (openDateInput) {
    openDateInput.addEventListener('input', e => { e.target.value = formatDateInput(e.target.value); });
  }
  $id('btn-step2-verify')?.addEventListener('click', handleVerifyBizInfo);
  $id('btn-step2-next')?.addEventListener('click', handleStep2Next);
}
