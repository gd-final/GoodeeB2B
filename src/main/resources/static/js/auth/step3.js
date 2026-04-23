'use strict';

/* step3.js - account info, manager phone auth, address, docs, terms, submit */

const FILE_CONFIG = {
  fileBizReg: { dropId: 'drop-biz-reg', previewId: 'preview-biz-reg', nameId: 'preview-biz-reg-name', sizeId: 'preview-biz-reg-size' },
  fileCorpSeal: { dropId: 'drop-corp-seal', previewId: 'preview-corp-seal', nameId: 'preview-corp-seal-name', sizeId: 'preview-corp-seal-size' },
};
const ALLOWED_TYPES = ['application/pdf', 'image/jpeg', 'image/png'];
const MAX_FILE_SIZE = 10 * 1024 * 1024;

let phoneAuthCode = '';
let phoneAuthTimer = null;
let phoneAuthRemain = 600;
let userIdChecked = false;
const files = { fileBizReg: null, fileCorpSeal: null };

function formatAuthTimer(seconds) {
  const m = String(Math.floor(seconds / 60)).padStart(2, '0');
  const s = String(seconds % 60).padStart(2, '0');
  return `${m}:${s}`;
}

function clearPhoneAuthTimer() {
  if (phoneAuthTimer) {
    clearInterval(phoneAuthTimer);
    phoneAuthTimer = null;
  }
}

function removePhoneAuthSection() {
  clearPhoneAuthTimer();
  $id('manager-phone-auth-section')?.remove();
  state.phoneAuthVerified = false;
  phoneAuthCode = '';
  checkStep3Complete();
}

function ensurePhoneAuthSection() {
  if ($id('manager-phone-auth-section')) return;
  const anchor = $id('managerPhone')?.closest('.field');
  if (!anchor) return;

  const section = document.createElement('div');
  section.className = 'reg-auth-code';
  section.id = 'manager-phone-auth-section';
  section.innerHTML = `
    <div class="reg-auth-code__notice" role="status" aria-live="polite">
      <i class="fas fa-paper-plane reg-auth-code__icon" aria-hidden="true"></i>
      <div class="reg-auth-code__body">
        <p class="reg-auth-code__title">sms 인증 요청이 전송되었습니다</p>
        <p class="reg-auth-code__desc">
          문자 메세지로 전달된 <strong>4자리 인증번호</strong>를 입력해 주세요.<br>
          인증 유효 시간: <strong id="manager-phone-auth-timer">10:00</strong>
        </p>
      </div>
    </div>
    <div class="field">
      <label class="field__label" for="managerPhoneAuthCode">
        인증번호 (4자리) <span class="reg-required" aria-hidden="true">*</span>
      </label>
      <div class="reg-input-group">
        <input type="text" id="managerPhoneAuthCode" name="managerPhoneAuthCode" class="field__input"
               placeholder="4자리 숫자" maxlength="4" inputmode="numeric" autocomplete="one-time-code"
               aria-required="true" aria-describedby="managerPhoneAuthCode-hint managerPhoneAuthCode-error">
        <button type="button" class="btn-primary" id="btn-verify-manager-phone-auth">인증 확인</button>
      </div>
      <span class="field__hint" id="managerPhoneAuthCode-hint">인증번호를 정확히 입력해 주세요.</span>
      <span id="managerPhoneAuthCode-error" role="alert" aria-live="polite" hidden></span>
    </div>
  `;
  anchor.insertAdjacentElement('afterend', section);

  const authInput = $id('managerPhoneAuthCode');
  const verifyBtn = $id('btn-verify-manager-phone-auth');
  const timerEl = $id('manager-phone-auth-timer');

  authInput?.addEventListener('input', e => {
    e.target.value = e.target.value.replace(/\D/g, '').slice(0, 4);
    clearError('managerPhoneAuthCode');
  });
  authInput?.addEventListener('keydown', e => {
    if (e.key === 'Enter') verifyBtn?.click();
  });

  verifyBtn?.addEventListener('click', async () => {
    const code = authInput?.value.trim() || '';
    if (!/^\d{4}$/.test(code)) {
      showError('managerPhoneAuthCode', '숫자 4자리를 입력해 주세요.');
      return;
    }

    const phone = $id('managerPhone')?.value.trim();
    const managerName = $id('managerName')?.value.trim();

//    if (code !== phoneAuthCode) {
//      showError('managerPhoneAuthCode', '인증번호가 일치하지 않습니다.');
//      return;
//    }

    try{
        const response = await axios.get('/api/auth/verify/phone', {
            params: {
                phone,
                name: managerName,
                code
            }
        })
        if(response.status === 200){
            state.phoneAuthVerified = true;
            clearPhoneAuthTimer();
            clearError('managerPhoneAuthCode');
            markSuccess('managerPhone');
            markSuccess('managerPhoneAuthCode');
            if (timerEl) timerEl.textContent = '인증 완료';
            if (authInput) {
              authInput.readOnly = true;
              authInput.classList.add('is-readonly');
            }
            if (verifyBtn) {
              verifyBtn.disabled = true;
              verifyBtn.setAttribute('aria-disabled', 'true');
            }
            const hint = $id('managerPhone-hint');
            if (hint) hint.textContent = '담당자 전화번호 인증이 완료되었습니다.';
            checkStep3Complete();
        }
    }
    catch(error){
        console.log(error.response);
        showError('managerPhoneAuthCode', error.response?.data.message || '인증번호가 일치하지 않습니다.');
        return;
    }
  });
}

function startPhoneAuthTimer() {
  phoneAuthRemain = 300;
  clearPhoneAuthTimer();
  const timerEl = $id('manager-phone-auth-timer');
  if (timerEl) timerEl.textContent = formatAuthTimer(phoneAuthRemain);
  phoneAuthTimer = setInterval(() => {
    phoneAuthRemain -= 1;
    if (timerEl) timerEl.textContent = formatAuthTimer(Math.max(phoneAuthRemain, 0));
    if (phoneAuthRemain <= 0) {
      clearPhoneAuthTimer();
      const authInput = $id('managerPhoneAuthCode');
      const verifyBtn = $id('btn-verify-manager-phone-auth');
      if (authInput) authInput.readOnly = true;
      if (verifyBtn) verifyBtn.disabled = true;
      showError('managerPhoneAuthCode', '인증 유효 시간이 만료되었습니다. 다시 인증해 주세요.');
    }
  }, 1000);
}

function handleFileSelect(fileInputId, file) {
  clearError(fileInputId);
  if (!ALLOWED_TYPES.includes(file.type)) {
    showError(fileInputId, 'PDF, JPG, PNG 파일만 업로드 가능합니다.');
    return;
  }
  if (file.size > MAX_FILE_SIZE) {
    showError(fileInputId, `파일 크기가 너무 큽니다. 현재: ${formatFileSize(file.size)}`);
    return;
  }

  files[fileInputId] = file;
  state.files[fileInputId] = file;
  const cfg = FILE_CONFIG[fileInputId];
  $id(cfg.dropId)?.classList.add('has-file');
  const preview = $id(cfg.previewId);
  if (preview) preview.hidden = false;
  const nameEl = $id(cfg.nameId);
  const sizeEl = $id(cfg.sizeId);
  if (nameEl) nameEl.textContent = file.name;
  if (sizeEl) sizeEl.textContent = formatFileSize(file.size);
  checkStep3Complete();
}

function handleFileRemove(fileInputId) {
  files[fileInputId] = null;
  state.files[fileInputId] = null;
  const cfg = FILE_CONFIG[fileInputId];
  const fileInput = $id(fileInputId);
  if (fileInput) fileInput.value = '';
  $id(cfg.dropId)?.classList.remove('has-file');
  $id(cfg.previewId)?.setAttribute('hidden', 'true');
  clearError(fileInputId);
  checkStep3Complete();
}

function bindFileUpload(fileInputId) {
  const input = $id(fileInputId);
  const cfg = FILE_CONFIG[fileInputId];
  const drop = $id(cfg.dropId);
  if (!input || !drop) return;

  drop.addEventListener('click', () => {
    if (!files[fileInputId]) input.click();
  });
  drop.addEventListener('keydown', e => {
    if ((e.key === 'Enter' || e.key === ' ') && !files[fileInputId]) {
      e.preventDefault();
      input.click();
    }
  });
  input.addEventListener('change', e => {
    const file = e.target.files?.[0];
    if (file) handleFileSelect(fileInputId, file);
  });
  drop.addEventListener('dragover', e => {
    e.preventDefault();
    drop.classList.add('is-dragover');
  });
  drop.addEventListener('dragleave', () => drop.classList.remove('is-dragover'));
  drop.addEventListener('drop', e => {
    e.preventDefault();
    drop.classList.remove('is-dragover');
    const file = e.dataTransfer.files?.[0];
    if (file) handleFileSelect(fileInputId, file);
  });
}

$id('btn-addr-search')?.addEventListener('click', () => {
    openAddressSearch('addrZip', 'addrMain', 'addrDetail');
});

async function apiCheckUserId(userId) {
    try{
      const response = await axios.get(`/api/auth/valid/id?id=${userId}`, {
          headers: { "X-CSRF-TOKEN": csrfToken }
      });

      return response;
    }
    catch(error){
    console.error(error);
        return error.response;
    }
}

async function handleCheckUserId() {
  clearError('userId');
  const userId = $id('userId').value.trim();
  if (!userId) { showError('userId', '아이디를 입력해 주세요.'); return; }
  if (userId.length > 50) { showError('userId', '아이디는 최대 50자까지 입력할 수 있습니다.'); return; }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(userId)) { showError('userId', '이메일 형식으로 입력해 주세요.'); return; }

  const btn = $id('btn-check-id');
  setButtonLoading(btn, true);
  try {
    const result = await apiCheckUserId(userId);
    if (result && result.status === 200) {
      userIdChecked = true;
      state.formData.email = userId;
      markSuccess('userId');
      const hint = $id('userId-hint');
      if (hint) { hint.textContent = '사용 가능한 아이디입니다.'; hint.style.color = 'var(--p-teal)'; }
      setButtonLoading(btn, false, '확인 완료');
      btn.disabled = true;
      checkStep3Complete();
    } else {
      userIdChecked = false;
      showError('userId', result?.data || '이미 사용 중인 아이디입니다.');
      setButtonLoading(btn, false, '중복확인');
    }
  } catch {
    showError('userId', '서버 오류가 발생했습니다.');
    setButtonLoading(btn, false, '중복확인');
  }
}

function handlePasswordInput() {
  const pw = $id('password').value;
  renderPasswordStrength(pw);
  clearError('password');
  checkStep3Complete();
  const confirm = $id('passwordConfirm').value;
  if (confirm) {
    if (pw !== confirm) showError('passwordConfirm', '비밀번호가 일치하지 않습니다.');
    else clearError('passwordConfirm');
  }
}

function handlePasswordConfirmInput() {
  const pw = $id('password').value;
  const confirm = $id('passwordConfirm').value;
  if (confirm && pw !== confirm) showError('passwordConfirm', '비밀번호가 일치하지 않습니다.');
  else clearError('passwordConfirm');
  checkStep3Complete();
}

function handleTogglePassword(btn) {
  const input = $id(btn.dataset.target);
  if (!input) return;
  const isText = input.type === 'text';
  input.type = isText ? 'password' : 'text';
  btn.querySelector('i').className = isText ? 'fas fa-eye' : 'fas fa-eye-slash';
  btn.setAttribute('aria-label', isText ? '비밀번호 표시' : '비밀번호 숨기기');
}

function handleAgreeAll(e) {
  const checked = e.target.checked;
  ['agreeService', 'agreePrivacy', 'agreeMarketing'].forEach(id => {
    const el = $id(id);
    if (el) el.checked = checked;
  });
  checkStep3Complete();
}

function handleAgreeSingle() {
  const service = $id('agreeService')?.checked;
  const privacy = $id('agreePrivacy')?.checked;
  const marketing = $id('agreeMarketing')?.checked;
  const agreeAll = $id('agreeAll');
  if (agreeAll) agreeAll.checked = !!(service && privacy && marketing);
  checkStep3Complete();
}

function checkStep3Complete() {
  const pw = $id('password')?.value;
  const pwConf = $id('passwordConfirm')?.value;
  const service = $id('agreeService')?.checked;
  const privacy = $id('agreePrivacy')?.checked;
  const managerName = $id('managerName')?.value.trim();
  const managerPhone = $id('managerPhone')?.value.trim();
  const addrZip = $id('addrZip')?.value.trim();
  const addrMain = $id('addrMain')?.value.trim();
  const ok = userIdChecked &&
    pw && pw.length >= 8 &&
    pw === pwConf && bizTel &&
    managerName && managerPhone && state.phoneAuthVerified &&
    addrZip && addrMain &&
    state.files.fileBizReg &&
    state.files.fileCorpSeal &&
    service && privacy;

  const btn = $id('btn-submit');
  if (btn) {
    btn.disabled = !ok;
    btn.setAttribute('aria-disabled', ok ? 'false' : 'true');
  }
}

async function apiSubmitRegister(data) {

    const formData = new FormData();
    formData.append("requestDto",
        new Blob([JSON.stringify(data)], { type: "application/json" })
    );

    // 파일 여러 개 넣기
    if (state.files.fileBizReg instanceof File) {
        formData.append("files", state.files.fileBizReg);
    }
    if (state.files.fileCorpSeal instanceof File) {
        formData.append("files", state.files.fileCorpSeal);
    }

    try{
        const response = await axios.post('/api/auth/signup', formData,
            {
                headers: {
                    "X-CSRF-TOKEN": csrfToken
                }
            }
        );

        return response;
    }
    catch(error){
        console.error("error =", error);
        console.error("status =", error.response?.status);
        console.error("data =", error.response?.data);
        console.error("headers =", error.response?.headers);
        return error.response;
    }
}

async function handleSubmit() {
  const password = $id('password').value;
  const passwordConfirm = $id('passwordConfirm').value;
  if (!userIdChecked) { showError('userId', '아이디 중복확인을 완료해 주세요.'); return; }
  if (evaluatePasswordStrength(password) < 2) { showError('password', '더 강한 비밀번호를 사용해 주세요.'); return; }
  if (password !== passwordConfirm) { showError('passwordConfirm', '비밀번호가 일치하지 않습니다.'); return; }

  const main = $id('addrMain')?.value?.trim() || "";
  const detail = $id('addrDetail')?.value?.trim() || "";
  const bizAddress = [main, detail].filter(Boolean).join(' ');
  const managerName = $id('managerName')?.value.trim();
  const managerPhone = $id('managerPhone')?.value.trim();
  const bizTel       = $id('bizTel')?.value.trim();

  if (!bizTel)       { showError('bizTel', '회사 전화번호를 입력해 주세요.'); return; }
  if (!managerName) { showError('managerName', '담당자 이름을 입력해 주세요.'); return; }
  if (!managerPhone) { showError('managerPhone', '담당자 전화번호를 입력해 주세요.'); return; }
  if (!state.phoneAuthVerified) { showError('managerPhoneAuthCode', '전화번호 인증을 완료해 주세요.'); return; }
  if (!$id('addrZip')?.value.trim()) { showError('addrZip', '주소를 입력해 주세요.'); return; }
  if (!state.files.fileBizReg) { showError('fileBizReg', '사업자등록증을 첨부해 주세요.'); return; }
  if (!state.files.fileCorpSeal) { showError('fileCorpSeal', '인감증명서를 첨부해 주세요.'); return; }
  if (!$id('agreeService').checked) { showError('terms', '서비스 이용약관에 동의해 주세요.'); return; }
  if (!$id('agreePrivacy').checked) { showError('terms', '개인정보 수집 및 이용에 동의해 주세요.'); return; }
  clearError('terms');

  const zipCode = $id('addrZip')?.value.trim();
  const address = $id('addrMain')?.value?.trim() || "";
  const addressDetail = $id('addrDetail')?.value?.trim() || "";
  Object.assign(state.formData, {
    password,
    passwordConfirm,
    managerName,
    managerPhone,
    bizAddress,
    bizTel,
    zipCode,
    address,
    addressDetail
  });

  const btn = $id('btn-submit');
  setButtonLoading(btn, true);
  try {
    const result = await apiSubmitRegister(state.formData);
    console.log("result= ", result);
    if (result && result.status === 200) {
      state.currentStep = 5;
      $id('complete-userid').textContent = state.formData.email;
      $id('complete-date').textContent = getNowString();
      renderStep();
    } else {
      showError('terms', '가입 신청 중 오류가 발생했습니다.');
      setButtonLoading(btn, false);
    }
  } catch {
    showError('terms', '서버 오류가 발생했습니다.');
    setButtonLoading(btn, false);
  }
}

function bindStep3Events() {
  const userIdInput = $id('userId');
  if (userIdInput) {
    userIdInput.addEventListener('input', () => {
      userIdChecked = false;
      clearError('userId');
      const hint = $id('userId-hint');
      if (hint) { hint.textContent = '영문 소문자로 시작하는 이메일 형식 아이디를 사용합니다.'; hint.style.color = ''; }
      const btn = $id('btn-check-id');
      if (btn) { btn.disabled = false; btn.textContent = '중복확인'; }
      checkStep3Complete();
    });
    userIdInput.addEventListener('keydown', e => { if (e.key === 'Enter') handleCheckUserId(); });
  }
  $id('btn-check-id')?.addEventListener('click', handleCheckUserId);

  $id('password')?.addEventListener('input', handlePasswordInput);
  $id('passwordConfirm')?.addEventListener('input', handlePasswordConfirmInput);
  document.querySelectorAll('.reg-pw-toggle').forEach(btn => {
    btn.addEventListener('click', () => handleTogglePassword(btn));
  });

  /* 회사 전화번호 */
  const bizTelInput = $id('bizTel');
  if (bizTelInput) {
    bizTelInput.addEventListener('input', e => {
      e.target.value = formatPhone(e.target.value);
      clearError('bizTel');
      checkStep3Complete();
    });
  }

  $id('managerName')?.addEventListener('input', () => { clearError('managerName'); checkStep3Complete(); });
  const managerPhoneInput = $id('managerPhone');
  if (managerPhoneInput) {
    managerPhoneInput.addEventListener('input', e => {
      e.target.value = formatPhone(e.target.value);
      clearError('managerPhone');
      state.phoneAuthVerified = false;
      phoneAuthCode = '';
      removePhoneAuthSection();
      const btn = $id('btn-manager-phone-auth');
      if (btn) {
        btn.disabled = false;
        btn.setAttribute('aria-disabled', 'false');
        btn.textContent = '인증하기';
      }
      checkStep3Complete();
    });
  }
  $id('btn-manager-phone-auth')?.addEventListener('click', async (e) => {
    e.preventDefault(); // 기본 동작 방지
    e.stopPropagation(); // 이벤트 버블링 방지
    const phone = $id('managerPhone')?.value.trim();
    const managerName = $id('managerName')?.value.trim();
    if (!phone) {
      showError('managerPhone', '담당자 전화번호를 입력해 주세요.');
      return;
    }

    clearError('managerPhone');
    markSuccess('managerPhone');
    const btn = $id('btn-manager-phone-auth');
    if (btn) {
      btn.disabled = true;
      btn.setAttribute('aria-disabled', 'true');
      btn.innerHTML = '<i class="fas fa-paper-plane" aria-hidden="true"></i> 전송 중';
    }
    console.log("메세지 전송 API 호출 시작")
    try{
        // 테스트 완료
        const response = await axios.post('/api/auth/valid/message', {phone, managerName},
          {
              headers: {
                  "X-CSRF-TOKEN": csrfToken,
              }
          }
        );
//        console.log("문자 API 응답: ", response.data);
        setTimeout(() => {
          state.phoneAuthVerified = false;
//          phoneAuthCode = String(response.data.code);
          phoneAuthCode = '1234';
          ensurePhoneAuthSection();
          startPhoneAuthTimer();
          if (btn) btn.innerHTML = '<i class="fas fa-check" aria-hidden="true"></i> 전송됨';
        }, 700);
    }
    catch(error){
        console.error("발송 실패:", error.response?.data || error.message);
        alert("메시지 발송에 실패했습니다.");
    }
  });

  $id('addrDetail')?.addEventListener('input', () => checkStep3Complete());

  bindFileUpload('fileBizReg');
  bindFileUpload('fileCorpSeal');
  document.querySelectorAll('.reg-file-preview__remove').forEach(btn => {
    btn.addEventListener('click', () => handleFileRemove(btn.dataset.target));
  });

  $id('agreeAll')?.addEventListener('change', handleAgreeAll);
  ['agreeService', 'agreePrivacy', 'agreeMarketing'].forEach(id => {
    $id(id)?.addEventListener('change', handleAgreeSingle);
  });

  $id('btn-submit')?.addEventListener('click', handleSubmit);
}

function init() {
  checkStep3Complete();
}

document.addEventListener('DOMContentLoaded', init);
