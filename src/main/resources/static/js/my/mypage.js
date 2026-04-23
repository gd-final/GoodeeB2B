/**
 * mypage.js
 * GoodeeB2B 마이페이지 — 회원 정보 관리
 *
 * 기능:
 *  1. 아코디언 (계좌/배송지/비번/자식계정)
 *  2. 계좌 등록/삭제
 *  3. 배송지 등록/삭제
 *  4. 비밀번호 변경 (3-스텝: 입력 → 2중 인증 → 완료)
 *  5. 자식 계정 (리다이렉트)
 *  6. 퀵메뉴 최상단 버튼
 */

'use strict';

/* ==============================================
   상태
   ============================================== */
const mpState = {
    banks: [],
    addrs: [],
    hasAccount: false,   // 계좌 등록 여부 (계좌 변경 confirm 제어)
    addrLimit: IS_PARENT ? 1 : 4,  // 부모 1개, 자식 최대 4개 (부모 1 + 자식 3)
    subAccounts: [
        { id: 's1', name: '구매팀 담당자 A', userId: 'koreaoffice_buy01', email: 'buy01@koreaoffice.co.kr', active: true  },
        { id: 's2', name: '총무팀 담당자 B', userId: 'koreaoffice_gen01', email: 'general@koreaoffice.co.kr', active: false },
    ],
    pw: {
        step: 1,
        phoneDone: false,
        emailDone: false,
        newPassword: null,
        phoneTimerInterval: null,
        phoneTimerSec: 300,
        emailTimerInterval: null,
        emailTimerSec: 300,
    },
    deleteTarget: null,  // { type: 'bank'|'addr'|'sub', id }
    addrEditMode: false,
    quickMenu: { showTop: false },
};

const SUB_MAX = 5;

// 1.은행 코드 명단
const bankData = [
    { code: "002", name: "KDB산업은행" }, { code: "003", name: "IBK기업은행" },
    { code: "004", name: "KB국민은행" }, { code: "005", name: "KEB하나은행" },
    { code: "007", name: "수협은행" }, { code: "011", name: "NH농협은행" },
    { code: "020", name: "우리은행" }, { code: "023", name: "SC은행" },
    { code: "027", name: "씨티은행" }, { code: "031", name: "대구은행" },
    { code: "032", name: "부산은행" }, { code: "034", name: "광주은행" },
    { code: "035", name: "제주은행" }, { code: "037", name: "전북은행" },
    { code: "039", name: "경남은행" }, { code: "045", name: "MG새마을금고" },
    { code: "048", name: "신협" }, { code: "050", name: "저축은행" },
    { code: "064", name: "산림조합" }, { code: "071", name: "우체국" },
    { code: "081", name: "하나은행" }, { code: "088", name: "신한은행" },
    { code: "089", name: "케이뱅크" }, { code: "090", name: "카카오뱅크" },
    { code: "092", name: "토스뱅크" }, { code: "103", name: "SBI저축은행" },
    { code: "218", name: "KB증권" }, { code: "230", name: "미래에셋증권" },
    { code: "238", name: "미래에셋증권" }, { code: "240", name: "삼성증권" },
    { code: "243", name: "한국투자증권" }, { code: "247", name: "NH투자증권" },
    { code: "261", name: "교보증권" }, { code: "262", name: "하이투자증권" },
    { code: "263", name: "현대차투자증권" }, { code: "264", name: "키움증권" },
    { code: "265", name: "이베스트증권" }, { code: "266", name: "SK증권" },
    { code: "267", name: "대신증권" }, { code: "269", name: "한화투자증권" },
    { code: "270", name: "하나증권" }, { code: "271", name: "토스증권" },
    { code: "278", name: "신한투자증권" }, { code: "279", name: "DB금융투자" },
    { code: "280", name: "유진투자" }, { code: "287", name: "메리츠증권" },
    { code: "888", name: "토스머니" }, { code: "889", name: "토스포인트" }
];

/* ─────────────────────────────────────────────
   이력 데이터 매핑 가이드 (사용자 정의)
   ───────────────────────────────────────────── */
const TARGET_LABEL = {
    managerName: '담당자명',
    managerPhone: '담당자 연락처',
    password: '비밀번호',
    email: '이메일',
    authority: '권한',
    memberStatus: '상태',
    status: '상태',
    destination: '배송지',
    member: '계정'
};

const PROPOSE_LABEL = {
    AUTO_SUCCESSED: '자동 승인',
    APPLIED: '신청',
    PENDING_APPLIED: '대기',
    REJECTED_APPLIED: '거절됨',
    GRANTED: '승인됨'
};

/* ==============================================
   아코디언
   ============================================== */
function initAccordions() {
    document.querySelectorAll('.mp-accordion__trigger').forEach((btn) => {
        btn.addEventListener('click', () => {
            const isOpen = btn.getAttribute('aria-expanded') === 'true';
            const bodyId = btn.getAttribute('aria-controls');
            const body   = document.getElementById(bodyId);
            if (!body) return;

            btn.setAttribute('aria-expanded', String(!isOpen));
            body.hidden = isOpen;
        });
    });
}




/* ==============================================
   계좌 관리
   ============================================== */
function initBankSelect(){
    const bankSelect = document.getElementById('bankSelect');
    if (!bankSelect) return;

    // 초기화 (기본 옵션 제외하고 삭제)
    bankSelect.innerHTML = '<option value="">은행을 선택하세요</option>';

    bankData.forEach(bank => {
        const option = document.createElement('option');
        option.value = bank.code;      // 서버 전송 값 (예: "088")
        option.textContent = bank.name; // 화면 표시 값 (예: "신한은행")
        bankSelect.appendChild(option);
    });
}

function initBank() {
    const addToggle = document.getElementById('bankAddToggle');
    const addForm   = document.getElementById('bankAddForm');
    const addSubmit = document.getElementById('bankAddSubmit');
    const addCancel = document.getElementById('bankAddCancel');

    // 편집 버튼은 계좌 1개 구조에서 사용하지 않음 — 숨김 처리
    const editBtn = document.getElementById('bankEditToggle');
    if (editBtn) editBtn.style.display = 'none';

    addToggle?.addEventListener('click', () => {
        const isHidden = addForm.hidden;
        addForm.hidden = !isHidden;
        addToggle.style.display = isHidden ? 'none' : '';
        if (!isHidden) resetBankForm();
    });

    addCancel?.addEventListener('click', () => {
        addForm.hidden = true;
        if (addToggle) addToggle.style.display = '';
        resetBankForm();
        loadAccounts();
    });

    // 계좌 변경 확인 모달 초기화
    document.getElementById('bankChangeModalClose')?.addEventListener('click', () => {
        document.getElementById('bankChangeModal').hidden = true;
    });
    document.getElementById('bankChangeModalCancel')?.addEventListener('click', () => {
        document.getElementById('bankChangeModal').hidden = true;
    });
    document.getElementById('bankChangeModal')?.addEventListener('click', (e) => {
        if (e.target === e.currentTarget) document.getElementById('bankChangeModal').hidden = true;
    });

    addSubmit?.addEventListener('click', async () => {
        const selectElement = document.getElementById('bankSelect');
        const bankName = selectElement.options[selectElement.selectedIndex].text;
        const bankCode = selectElement.value;
        const accountNumber = document.getElementById('bankNumber')?.value.trim();
        const ownerName     = document.getElementById('bankHolder')?.value.trim();
        if (!bankCode) { alert('은행을 선택해 주세요.'); return; }
        if (!accountNumber) { alert('계좌번호를 입력해 주세요.'); return; }
        const numReg = /^[0-9]+$/;
        if (!numReg.test(accountNumber)) { alert('계좌번호는 숫자만 입력해주세요.'); return; }
        if (!ownerName) { alert('예금주명을 입력해 주세요.'); return; }

        // 이미 계좌가 있으면 confirm 모달 먼저
        if (mpState.hasAccount) {
            const modal = document.getElementById('bankChangeModal');
            modal.hidden = false;
            document.getElementById('bankChangeModalConfirm').onclick = () => {
                modal.hidden = true;
                submitBankForm({ bankName, bankCode, accountNumber, ownerName });
            };
            return;
        }

        submitBankForm({ bankName, bankCode, accountNumber, ownerName });
    });
}

async function submitBankForm(newBank) {
    const addToggle = document.getElementById('bankAddToggle');
    const addForm   = document.getElementById('bankAddForm');

    try {
        const response = await axios.post('/api/member/account', newBank, {
            headers: { "X-CSRF-TOKEN": csrfToken }
        });
        if (response.status === 200) {
            showToast(response.data.message);
        }
    } catch(error) {
        if (error.response) {
            showToast(error.response.data?.message || '서버 에러가 발생했습니다.');
        } else {
            console.error('Error', error.message);
        }
    } finally {
        loadAccounts();
    }
    addForm.hidden = true;
    if (addToggle) addToggle.style.display = '';
    resetBankForm();
}

async function loadAccounts(){
    try{
        const getList = await axios.get('/api/member/account');
        if(getList.status === 200) {
            const accounts = getList.data
            renderBankList(accounts);
            updateBankCount(accounts.length);
        }
    }
    catch(error){
        console.log("계좌 목록 로드 실패:", error);
    }
}

function resetBankForm() {
    const sel = document.getElementById('bankSelect');
    if (sel) sel.value = '';
    ['bankNumber', 'bankHolder'].forEach((id) => {
        const el = document.getElementById(id);
        if (el) el.value = '';
    });
}

function renderBankList(accounts) {
    const list = document.getElementById('bankList');
    if (!list || !accounts) return;

    if (accounts.length === 0) {
        list.innerHTML = '';
        return;
    }

    // 계좌는 1개만 유지되므로 단순 표시만 (삭제/기본설정 버튼 없음)
    list.innerHTML = accounts.map((bank) => `
    <div class="mp-payment-item" data-bank-id="${esc(bank.id)}" role="listitem">
      <div class="mp-payment-item__main">
        <span class="mp-payment-item__brand-icon mp-payment-item__brand-icon--bank"
              aria-hidden="true">
              ${esc(bank.bankName)}
        </span>

        <div class="mp-payment-item__info">
          <span class="mp-payment-item__sub">
                ${esc(bank.accountNumber)}
          </span>
        </div>

        <div class="mp-payment-item__info">
          <span class="mp-payment-item__sub">
                소유주: ${esc(bank.ownerName)}
          </span>
        </div>

      </div>
      <div class="mp-payment-item__actions">
        <span class="badge badge--green">정산 계좌</span>
      </div>
    </div>
  `).join('');
}

function updateBankCount(count) {
    const el = document.getElementById('bankCount');
    if (!el) return;

    // 편집 버튼은 계좌 1개 구조에서 불필요 — 항상 숨김
    const editBtn = document.getElementById('bankEditToggle');
    if (editBtn) editBtn.style.display = 'none';

    // 계좌 유무 상태 저장
    mpState.hasAccount = count > 0;

    // 계좌 등록/변경 토글 버튼 텍스트 변경
    const addToggle = document.getElementById('bankAddToggle');
    if (addToggle) {
        addToggle.innerHTML = mpState.hasAccount
            ? '<i class="fas fa-sync-alt"></i> 계좌 변경'
            : '<i class="fas fa-plus"></i> 계좌 등록';
    }

    // 폼 내부 제목 및 submit 버튼 텍스트 변경
    const formTitle = document.querySelector('#bankAddForm .mp-payment-form__title');
    if (formTitle) {
        formTitle.innerHTML = mpState.hasAccount
            ? '<i class="fas fa-sync-alt" aria-hidden="true"></i> 정산 계좌 변경'
            : '<i class="fas fa-plus-circle" aria-hidden="true"></i> 정산 계좌 등록';
    }
    const submitBtn = document.getElementById('bankAddSubmit');
    if (submitBtn) submitBtn.textContent = mpState.hasAccount ? '변경' : '등록';

    if (count > 0) {
        el.textContent = '1개 등록됨';
        el.classList.remove('is-empty');
    } else {
        el.textContent = '등록된 계좌가 없습니다.';
        el.classList.add('is-empty');
    }
}


/* ==============================================
   비밀번호 변경 — 멀티 스텝
   ============================================== */
function initPw() {
    /* ── 비밀번호 표시/숨김 토글 ── */
    document.querySelectorAll('.mp-pw-toggle').forEach((btn) => {
        btn.addEventListener('click', () => {
            const input = document.getElementById(btn.dataset.target);
            if (!input) return;
            const isText = input.type === 'text';
            input.type = isText ? 'password' : 'text';
            btn.querySelector('i').className = isText ? 'fas fa-eye' : 'fas fa-eye-slash';
        });
    });

    /* ── 강도 측정 ── */
    document.getElementById('pwNew')?.addEventListener('input', (e) => {
        updatePwStrength(e.target.value);
        checkPwMatch();
    });
    document.getElementById('pwConfirm')?.addEventListener('input', checkPwMatch);

    /* ── STEP 1 → STEP 2 ── */
    document.getElementById('pwStep1Next')?.addEventListener('click', async() => {
        const cur  = document.getElementById('pwCurrent')?.value;
        const nw   = document.getElementById('pwNew')?.value;
        const conf = document.getElementById('pwConfirm')?.value;

        if (!cur)  { alert('현재 비밀번호를 입력해 주세요.'); return; }
        if (!nw || nw.length < 8) { alert('새 비밀번호는 8자 이상 입력해 주세요.'); return; }
        if (nw !== conf) {
            document.getElementById('pwMatchError').innerHTML = '비밀번호가 일치하지 않습니다.';
            document.getElementById('pwMatchError').hidden = false;
            return;
        }


        document.getElementById('originMatchError').hidden = true;
        document.getElementById('pwMatchError').hidden = true;
        try{
            try{
                const origin = await axios.post('api/member/password/valid',
                    { "password" : cur },
                    { headers: { "X-CSRF-TOKEN": csrfToken } }
                );
                document.getElementById('originMatchError').innerHTML = '비밀번호가 일치하지 않습니다.';
                document.getElementById('originMatchError').hidden = false;
                return;
            }
            catch(error){
                // 여기선 정상 통과
            }

            const response = await axios.post('api/member/password/valid',
                { "password" : nw },
                { headers: { "X-CSRF-TOKEN": csrfToken } }
            );
            if(response.data.success){
                mpState.pw.newPassword = nw;
                goToPwStep(2);
            }
        }
        catch(error){
            console.log(error.data?.error);
            document.getElementById('pwMatchError').innerHTML = '현재 비밀번호를 변경 대상 비밀번호로 설정할 수 없습니다.';
            document.getElementById('pwMatchError').hidden = false;
            return;
        }

    });

    /* ── 담당자 휴대폰 SMS 전송 ── */
    document.getElementById('phoneSendBtn')?.addEventListener('click', async () => {
        const btn = document.getElementById('phoneSendBtn');
        btn.disabled = true;
        btn.textContent = '전송 중...';
        const phone = document.getElementById('managerValidPhone').value.trim();
        const managerName = document.getElementById('manager-name').textContent.trim();
        // SMS 전송 API 호출 (실제 구현 연결 지점)
        // 테스트 완료
        try{
            const response = await axios.post('/api/auth/valid/message', {phone, managerName},
                {
                    headers: {
                        "X-CSRF-TOKEN": csrfToken,
                    }
                }
            );
            // 성공 UI
            setTimeout(() => {
                const codeField = document.getElementById('phoneCodeField');
                const timerEl = document.getElementById('phoneTimer');
                if (codeField) codeField.hidden = false;
                if (timerEl) timerEl.hidden = false;
                btn.textContent = '재전송';
                btn.disabled = false;
                startPhoneTimer();
                showToast('인증번호가 담당자 휴대폰으로 발송되었습니다.');
            }, 800);
        }
        catch(error){
            showToast(error.response?.data.message || '인증번호 발송에 실패했습니다.');
        }
    });

    document.getElementById('phoneCodeConfirm')?.addEventListener('click', async () => {
        const code = document.getElementById('phoneCode')?.value.trim();
        const errEl = document.getElementById('phoneError');
        if (code.length !== 4) {
            if (errEl) errEl.hidden = false;
            return;
        }
        const phone = document.getElementById('managerValidPhone').value.trim();
        const managerName = document.getElementById('manager-name').textContent.trim();
        // 인증번호 확인 API 호출 (실제 구현 연결 지점)
        try{
            const response = await axios.get('/api/auth/verify/phone', {
                params: {
                    phone,
                    name: managerName,
                    code
                }
            })
            if(response.status === 200){
                // 성공 UI
                clearPhoneTimer();
                mpState.pw.phoneDone = true;
                document.getElementById('phoneStatus').innerHTML = '<span class="badge badge--green">인증완료</span>';
                document.getElementById('authPhone').classList.add('is-done');
                document.getElementById('phoneAuthBody').hidden = true;
                if (errEl) errEl.hidden = true;
                checkAllAuthDone();
                showToast('휴대폰 인증이 완료되었습니다.');
            }
        }
        catch(error){
            showToast(error.response?.data.message || 'SMS 인증에 실패했습니다.');
        }
    });

    /* ── 이메일 코드 발송 ── */
    document.getElementById('emailSendBtn')?.addEventListener('click', async() => {
        const btn = document.getElementById('emailSendBtn');
        btn.disabled = true;
        btn.textContent = '발송 중...';

        const email = document.getElementById('validEmail').value.trim();
        try{
            const response = await axios.post('/api/auth/email/code', {email},
                {
                    headers: {
                        "X-CSRF-TOKEN": csrfToken,
                    }
                }
            );
            setTimeout(() => {
                document.getElementById('emailCodeField').hidden = false;
                btn.textContent = '재발송';
                btn.disabled = false;
                startEmailTimer();
                showToast('이메일로 인증 코드를 발송했습니다.');
            }, 800);
        }
        catch(error){
            // 실패 로직 (4xx, 5xx 에러 시 실행)
            console.error("메일 전송 오류: ", error.response?.data );

            setTimeout(() => {
                btn.textContent = '재발송';
                btn.disabled = false;
                const errorMsg = error.response?.data?.message || '이메일 발송에 실패했습니다.';
                showToast(errorMsg);
            }, 800);
        }
    });

    document.getElementById('emailCodeConfirm')?.addEventListener('click', async () => {
        const code = document.getElementById('emailCode')?.value.trim();
        try{
            const response = await axios.get('/api/auth/email/verify/code', {
                params: {
                    code
                }
            })
            clearEmailTimer();
            mpState.pw.emailDone = true;
            document.getElementById('emailStatus').innerHTML = '<span class="badge badge--green">인증완료</span>';
            document.getElementById('authEmail').classList.add('is-done');
            document.getElementById('emailAuthBody').hidden = true;
            document.getElementById('emailError').hidden = true;
            checkAllAuthDone();
            showToast('이메일 인증이 완료되었습니다.');
        }
        catch(error){
            const errorMsg = error.response?.data?.message || '이메일 발송에 실패했습니다.';
            showToast(errorMsg);
        }
    });

    /* ── STEP 2 → STEP 3 (확정) ── */
    document.getElementById('pwStep2Confirm')?.addEventListener('click', async() => {
        if (!mpState.pw.phoneDone || !mpState.pw.emailDone) return;
        const email = document.getElementById('validEmail').value.trim();
        const newPassword = mpState.pw.newPassword;
        if(!email || !newPassword) return;
        try{
            const response = await axios.post('/api/auth/change/password',
                { email, newPassword },
                { headers: { "X-CSRF-TOKEN": csrfToken } }
            );
            if(response.status === 200){
                goToPwStep(3);
                showToast('비밀번호가 성공적으로 변경되었습니다.');
                setTimeout(() => {
                    location.href = '/auth/login';
                },1000);
            }
        }
        catch(error){
            console.log("passwordChangeFailed: ", error);
            console.log(error.response.data);
            showToast('비밀번호 변경에 실패했습니다. 다시 시도해주세요.');
            return;
        }
    });

    /* ── STEP 2 → STEP 1 (이전) ── */
    document.getElementById('pwStep2Back')?.addEventListener('click', () => {
        goToPwStep(1);
    });

}

function goToPwStep(step) {
    mpState.pw.step = step;

    // 스텝 패널 표시
    [1, 2, 3].forEach((n) => {
        const el = document.getElementById('pwStep' + n);
        if (el) el.hidden = n !== step;
    });

    // 스텝 바 업데이트
    document.querySelectorAll('.mp-step[data-step]').forEach((dot) => {
        const n = Number(dot.dataset.step);
        dot.classList.toggle('is-active', n === step);
        dot.classList.toggle('is-done',   n < step);
    });
}

function checkPwMatch() {
    const nw   = document.getElementById('pwNew')?.value;
    const conf = document.getElementById('pwConfirm')?.value;
    const err  = document.getElementById('pwMatchError');
    if (err) err.hidden = !conf || nw === conf;
}

function updatePwStrength(val) {
    const fill  = document.getElementById('pwStrengthFill');
    const label = document.getElementById('pwStrengthLabel');
    if (!fill || !label) return;

    let score = 0;
    if (val.length >= 8)            score++;
    if (/[A-Z]/.test(val))          score++;
    if (/[0-9]/.test(val))          score++;
    if (/[^A-Za-z0-9]/.test(val))   score++;

    const levels = [
        { pct: 0,   color: '',                label: '',       cls: '' },
        { pct: 25,  color: 'var(--p-red)',    label: '취약',   cls: '' },
        { pct: 50,  color: '#f59e0b',         label: '보통',   cls: '' },
        { pct: 75,  color: '#3b82f6',         label: '강함',   cls: '' },
        { pct: 100, color: 'var(--p-teal)',   label: '매우 강함', cls: '' },
    ];

    const lv = levels[Math.min(score, 4)];
    fill.style.width      = lv.pct + '%';
    fill.style.background = lv.color;
    label.textContent     = lv.label;
    label.style.color     = lv.color;
}

function checkAllAuthDone() {
    const btn = document.getElementById('pwStep2Confirm');
    if (!btn) return;
    const allDone = mpState.pw.phoneDone && mpState.pw.emailDone;
    btn.disabled = !allDone;
}

function startPhoneTimer() {
    clearPhoneTimer();
    mpState.pw.phoneTimerSec = 300;
    updatePhoneTimerDisplay();
    mpState.pw.phoneTimerInterval = setInterval(() => {
        mpState.pw.phoneTimerSec--;
        updatePhoneTimerDisplay();
        if (mpState.pw.phoneTimerSec <= 0) {
            clearPhoneTimer();
            const timerEl = document.getElementById('phoneTimer');
            if (timerEl) timerEl.textContent = '만료';
        }
    }, 1000);
}

function clearPhoneTimer() {
    clearInterval(mpState.pw.phoneTimerInterval);
    mpState.pw.phoneTimerInterval = null;
}

function updatePhoneTimerDisplay() {
    const el = document.getElementById('phoneTimer');
    if (!el) return;
    const m = String(Math.floor(mpState.pw.phoneTimerSec / 60)).padStart(2, '0');
    const s = String(mpState.pw.phoneTimerSec % 60).padStart(2, '0');
    el.textContent = m + ':' + s;
}

function startEmailTimer() {
    clearEmailTimer();
    mpState.pw.emailTimerSec = 300;
    updateEmailTimerDisplay();
    mpState.pw.emailTimerInterval = setInterval(() => {
        mpState.pw.emailTimerSec--;
        updateEmailTimerDisplay();
        if (mpState.pw.emailTimerSec <= 0) {
            clearEmailTimer();
            const timerEl = document.getElementById('emailTimer');
            if (timerEl) timerEl.textContent = '만료';
        }
    }, 1000);
}

function clearEmailTimer() {
    clearInterval(mpState.pw.emailTimerInterval);
    mpState.pw.emailTimerInterval = null;
}

function updateEmailTimerDisplay() {
    const el = document.getElementById('emailTimer');
    if (!el) return;
    const m = String(Math.floor(mpState.pw.emailTimerSec / 60)).padStart(2, '0');
    const s = String(mpState.pw.emailTimerSec % 60).padStart(2, '0');
    el.textContent = m + ':' + s;
}

function resetPwSteps() {
    mpState.pw.step       = 1;
    mpState.pw.phoneDone  = false;
    mpState.pw.emailDone  = false;
    clearPhoneTimer();
    clearEmailTimer();

    // 각 인증 블록 초기화
    ['phone', 'email'].forEach((key) => {
        const block = document.getElementById('auth' + key.charAt(0).toUpperCase() + key.slice(1));
        if (block) block.classList.remove('is-done');
        const body = document.getElementById(key + 'AuthBody');
        if (body) body.hidden = false;
        const status = document.getElementById(key + 'Status');
        if (status) status.innerHTML = '<span class="badge badge--gray">미인증</span>';
    });

    document.getElementById('phoneCodeField') && (document.getElementById('phoneCodeField').hidden = true);
    document.getElementById('phoneTimer') && (document.getElementById('phoneTimer').hidden = true);
    document.getElementById('emailCodeField') && (document.getElementById('emailCodeField').hidden = true);
    document.getElementById('pwStep2Confirm') && (document.getElementById('pwStep2Confirm').disabled = true);

    ['pwCurrent', 'pwNew', 'pwConfirm', 'phoneCode', 'emailCode'].forEach((id) => {
        const el = document.getElementById(id);
        if (el) el.value = '';
    });

    goToPwStep(1);
    updatePwStrength('');
}


/* ==============================================
   자식 계정 관리 (리다이렉트)
   ============================================== */
function initSubAccounts() {
    const addToggle = document.getElementById('subAddToggle');

    // 편집 버튼 — 리다이렉트
    document.getElementById('subAccountList')?.addEventListener('click', (e) => {
        const editBtn   = e.target.closest('.mp-sub-edit-btn');
        const deleteBtn = e.target.closest('.mp-sub-delete-btn');

        if (editBtn) {
            const subId = editBtn.dataset.sub;
            window.location.href = `/my/child-account/edit?id=${encodeURIComponent(subId)}`;
        }
        if (deleteBtn) {
            const subId = deleteBtn.dataset.sub;
            openDeleteModal('sub', subId);
        }
    });

    // 추가 버튼 — 리다이렉트
    addToggle?.addEventListener('click', () => {
        if (mpState.subAccounts.length >= SUB_MAX) return;
        window.location.href = '/my/child-account/add';
    });
}

function updateSubCount() {
    const el = document.getElementById('subCount');
    if (el) el.textContent = mpState.subAccounts.length + ' / ' + SUB_MAX + '개 사용 중';
}


/* ==============================================
   배송지 관리
   ============================================== */
function initAddr() {
    const addToggle    = document.getElementById('addrAddToggle');
    const changeToggle = document.getElementById('addrChangeToggle');
    const editBtn      = document.getElementById('addrEditToggle');
    const addForm      = document.getElementById('addrAddForm');
    const addSubmit    = document.getElementById('addrAddSubmit');
    const addCancel    = document.getElementById('addrAddCancel');
    const searchAddBtn = document.getElementById('btn-addr-search');

    searchAddBtn?.addEventListener('click', () => {
        openAddressSearch('addrZip', 'addrMain', 'addrDetail');
    });

    editBtn?.addEventListener('click', () => {
        mpState.addrEditMode = !mpState.addrEditMode;
        const list = document.getElementById('addrList');
        if (list) {
            list.querySelectorAll('.mp-payment-item__remove-btn').forEach((btn) => {
                if (btn.dataset.primary !== 'true') {
                    btn.hidden = !mpState.addrEditMode;
                }
            });
            list.querySelectorAll('.mp-addr-primary-btn').forEach((btn) => {
                btn.hidden = !mpState.addrEditMode;
            });
        }
        editBtn.innerHTML = mpState.addrEditMode
            ? '<i class="fas fa-check" aria-hidden="true"></i> 완료'
            : '<i class="fas fa-pen" aria-hidden="true"></i> 편집';

        // 부모: 편집 모드일 때만 '배송지 변경' 버튼 표시
        if (IS_PARENT && changeToggle) {
            changeToggle.hidden = !mpState.addrEditMode;
        }
    });

    // 부모용 배송지 변경 버튼 — 폼만 오픈 (삭제는 submit 시점에)
    changeToggle?.addEventListener('click', () => {
        mpState.addrEditMode = false;
        editBtn.innerHTML = '<i class="fas fa-pen" aria-hidden="true"></i> 편집';
        changeToggle.hidden = true;
        addForm.hidden = false;
        if (editBtn) editBtn.style.display = 'none';
    });

    addToggle?.addEventListener('click', () => {
        const isHidden = addForm.hidden;
        addForm.hidden = !isHidden;
        addToggle.style.display = isHidden ? 'none' : '';
        if (editBtn) editBtn.style.display = isHidden ? 'none' : 'flex';
        if (!isHidden) resetAddrForm();
    });

    addCancel?.addEventListener('click', () => {
        addForm.hidden = true;
        if (editBtn) editBtn.style.display = mpState.addrs.length > 0 ? 'flex' : 'none';
        resetAddrForm();
        loadAddresses();
        // 부모: 폼 취소 시 addToggle 대신 editBtn으로 복귀
        if (!IS_PARENT && addToggle) addToggle.style.display = '';
    });

    addSubmit?.addEventListener('click', async () => {
        const label  = document.getElementById('addrLabel')?.value.trim();
        const zip    = document.getElementById('addrZip')?.value.trim();
        const main   = document.getElementById('addrMain')?.value.trim();
        const detail = document.getElementById('addrDetail')?.value.trim();

        if (!label) { alert('배송지명을 입력해 주세요.'); return; }
        if (!main)  { alert('주소를 검색해 주세요.'); return; }

        const payload = {
            id: (IS_PARENT && mpState.addrs[0]) ? Number(mpState.addrs[0].id) : null,
            title: label,
            zipCode: zip,
            address: main,
            addressDetail: detail
        };

        // 부모: 기존 배송지 업데이트
        if (IS_PARENT && mpState.addrs[0]) {
            try {
                await axios.post('/api/member/address/replace', payload,
                    { headers: { "X-CSRF-TOKEN": csrfToken } }
                );
            } catch(error) {
                showToast(error.response?.data?.message || '배송지 변경에 실패했습니다.');
            } finally {
                loadAddresses();
            }
        }
        else{
            try {
                const response = await axios.post('/api/member/address', payload, {
                    headers: { "X-CSRF-TOKEN": csrfToken }
                });
                if (response.status === 200) {
                    showToast(response.data.message);
                }
            } catch(error) {
                if (error.response) {
                    showToast(error.response.data?.message || '서버 에러가 발생했습니다.');
                } else {
                    console.error('Error', error.message);
                }
            } finally {
                loadAddresses();
            }
        }
        addForm.hidden = true;
        if (!IS_PARENT && addToggle) addToggle.style.display = '';
        if (editBtn) editBtn.style.display = 'flex';
        resetAddrForm();
    });
}

async function loadAddresses() {
    try {
        const res = await axios.get('/api/member/address');
        if (res.status === 200) {
            const addrs = res.data.data;
            mpState.addrs = addrs;   // 상태 저장 (부모 변경 시 기존 id 참조용)
            renderAddrList(addrs);
            updateAddrCount(addrs.length);
        }
    } catch(error) {
        console.log('배송지 목록 로드 실패:', error);
        showToast(error.response?.data?.message || '배송지 목록 불러오기 실패');
    }
}

function renderAddrList(addrs) {
    const list = document.getElementById('addrList');
    if (!list || !addrs) return;

    list.innerHTML = addrs.map((addr) => `
    <div class="mp-payment-item" data-addr-id="${esc(addr.id)}" role="listitem">
      <div class="mp-payment-item__main">
        <span class="mp-payment-item__brand-icon mp-payment-item__brand-icon--bank"
              aria-hidden="true"
              style="font-size:18px; background:#eff6ff; color:var(--p-blue); min-width:46px;">
          <i class="fas fa-map-marker-alt"></i>
        </span>
        <div class="mp-payment-item__info">
          <strong class="mp-payment-item__name">${esc(addr.title)}</strong>
          <span class="mp-payment-item__sub">
            ${esc(addr.zipCode)} ${esc(addr.address)}, ${esc(addr.detail)}
          </span>
        </div>
        ${addr.primary
        ? '<span class="badge badge--green">기본 배송지</span>'
        : ''
    }

      </div>
      <div class="mp-payment-item__actions">

        ${!addr.primary ? `
          <button type="button"
                  class="btn-primary-outline mp-addr-primary-btn"
                  data-target="${esc(addr.id)}"
                  aria-label="기본 배송지 설정"
                  ${mpState.addrEditMode ? '' : 'hidden'}>
            기본 배송지 설정
          </button>
          <button type="button"
                  class="btn-danger mp-payment-item__remove-btn addr-remove-btn"
                  data-target="${esc(addr.id)}"
                  data-primary="false"
                  aria-label="배송지 삭제"
                  ${mpState.addrEditMode ? '' : 'hidden'}>
            삭제
          </button>
        ` : ''}

      </div>
    </div>
  `).join('');

    list.querySelectorAll('.addr-remove-btn').forEach((btn) => {
        btn.addEventListener('click', () => openDeleteModal('addr', btn.dataset.target, true));
    });
    list.querySelectorAll('.mp-addr-primary-btn').forEach((btn) => {
        btn.addEventListener('click', () => openDeleteModal('addr', btn.dataset.target, false));
    });
}

function updateAddrCount(count) {
    const el           = document.getElementById('addrCount');
    const editBtn      = document.getElementById('addrEditToggle');
    const addToggle    = document.getElementById('addrAddToggle');
    const changeToggle = document.getElementById('addrChangeToggle');
    const limit        = mpState.addrLimit;

    if (!el) return;

    // 카운트 텍스트
    if (count > 0) {
        el.textContent = `${count} / ${limit}개 등록됨`;
        el.classList.remove('is-empty');
    } else {
        el.textContent = IS_PARENT ? '등록된 배송지가 없습니다. (최대 1개)' : '등록된 배송지가 없습니다. (최대 4개)';
        el.classList.add('is-empty');
    }

    // 버튼 가시성 — 한 곳에서 명시적으로 확정
    if (IS_PARENT) {
        // 부모: 배송지 없으면 추가만, 있으면 편집만 (변경은 편집 모드 진입 후)
        addToggle && (addToggle.style.display    = count === 0 ? ''     : 'none');
        editBtn   && (editBtn.style.display      = count  > 0  ? 'flex' : 'none');
        changeToggle && (changeToggle.hidden     = true);  // 항상 숨김 (편집 모드 진입 시 editBtn이 노출)
    } else {
        // 자식: 한도 미달이면 추가, 편집은 배송지 있을 때만
        addToggle && (addToggle.style.display    = count < limit ? ''     : 'none');
        editBtn   && (editBtn.style.display      = count  > 0   ? 'flex' : 'none');
        changeToggle && (changeToggle.hidden     = true);  // 자식은 변경 버튼 없음
    }
}

function resetAddrForm() {
    ['addrLabel', 'addrZip', 'addrMain', 'addrDetail'].forEach((id) => {
        const el = document.getElementById(id);
        if (el) el.value = '';
    });
    const cb = document.getElementById('addrSetPrimary');
    if (cb) cb.checked = false;
}


/* ==============================================
   삭제 확인 모달
   ============================================== */
function openDeleteModal(type, target, isDel = true) {
    const msgMap = {
        bank: isDel ?
            `계좌번호: ${target}<br>해당 계좌를 삭제하시겠습니까?<br>기본 계좌로 등록된 경우 삭제가 불가합니다.` :
            `계좌번호: ${target}<br>해당 계좌를 기본 계좌로 설정하시겠습니까?<br>기존에 등록 된 기본 계좌는 해제됩니다.`,
        addr: isDel ?
            `해당 배송지를 삭제하시겠습니까?<br>기본 배송지는 삭제가 불가합니다.` :
            `해당 배송지를 기본 배송지로 설정하시겠습니까?<br>기존에 등록된 기본 배송지는 해제됩니다.`,
        sub:  '해당 자식 계정을 삭제하시겠습니까?<br>삭제된 계정은 복구할 수 없습니다.',
    };
    document.getElementById('deleteModalTitle').innerHTML = isDel ? "삭제 확인" : "편집 확인";
    document.getElementById('deleteModalMsg').innerHTML = msgMap[type] || '삭제하시겠습니까?';
    document.getElementById('deleteModalConfirm').innerHTML = isDel ? "삭제" : "확인";

    const onConfirm = () => {
        deleteHandlers[type]?.(target, isDel);
        closeDeleteModal();
    };

    // 기존 이벤트 제거 후 새로 바인딩
    const confirmBtn = document.getElementById('deleteModalConfirm');
    confirmBtn.onclick = onConfirm;

    document.getElementById('deleteModal').hidden = false;
}

function closeDeleteModal() {
    document.getElementById('deleteModal').hidden = true;
    mpState.deleteTarget = null;
}

function initDeleteModal() {
    document.getElementById('deleteModalClose')
        ?.addEventListener('click', closeDeleteModal);

    document.getElementById('deleteModalCancel')
        ?.addEventListener('click', closeDeleteModal);

    document.getElementById('deleteModal')
        ?.addEventListener('click', (e) => {
            if (e.target === e.currentTarget) closeDeleteModal();
        });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape' && !document.getElementById('deleteModal').hidden) {
            closeDeleteModal();
        }
    });
}

// Delete 분기
const deleteHandlers = {
    // 계좌는 1개 유지 구조로 삭제/기본설정 동작 없음 (등록 시 자동 교체)
    bank: async () => {
        showToast('계좌는 새 계좌 등록으로 교체됩니다.');
    },

    addr: async (target, isDel) => {
        try {
            if (isDel) {
                const response = await axios.post('/api/member/address/delete',
                    { "id": target },
                    { headers: { "X-CSRF-TOKEN": csrfToken } }
                );
                if (response.status === 200) {
                    showToast(response.data.message || '배송지가 삭제되었습니다.');
                    loadAddresses();
                } else {
                    showToast(response.data.message || '삭제에 실패했습니다.');
                }
            } else {
                const response = await axios.post('/api/member/address/primary',
                    { "id": target },
                    { headers: { "X-CSRF-TOKEN": csrfToken } }
                );
                if (response.data.success) {
                    showToast(response.data.message || '기본 배송지가 변경되었습니다.');
                    loadAddresses();
                } else {
                    showToast(response.data.message || '변경에 실패했습니다.');
                }
            }
        } catch(error) {
            if (error.response) {
                const data = error.response.data;
                showToast(data?.message || '요청 처리 중 오류가 발생했습니다.');
                console.error('배송지 처리 실패:', error.response);
            } else {
                showToast('서버와 통신할 수 없습니다.');
                console.error('네트워크 오류:', error);
            }
        }
    },

    sub: (id) => {
        // 자식 계정 삭제 API 호출 (실제 구현 연결 지점)
        showToast('자식 계정이 삭제되었습니다.');
        // 삭제 후 페이지 새로고침 또는 목록 갱신
        window.location.reload();
    },
};

/* ==============================================
   판매자 권한 신청 (NEW)
   ============================================== */

/* 판매자 신청 상태 뱃지 렌더링 */
function renderSellerStatusBadge(status) {
    const box = document.getElementById('sellerApplyStatusBadge');
    if (!box) return;

    const map = {
        PENDING:  { cls: 'badge--amber', icon: 'fa-clock',        text: '심사중' },
        APPROVED: { cls: 'badge--green', icon: 'fa-check-circle', text: '승인' },
        REJECTED: { cls: 'badge--gray',  icon: 'fa-times-circle', text: '거절' },
        OWNED:    { cls: 'badge--red',   icon: 'fa-check-circle', text: '판매자 권한 보유' },
    };
    const info = map[status];
    if (!info) { box.innerHTML = ''; return; }

    box.innerHTML = `
        <span class="badge ${info.cls}">
            <i class="fas ${info.icon}" aria-hidden="true" style="margin-right:4px;"></i>
            ${info.text}
        </span>
    `;
}

function initSellerAuth() {

    // 오버레이 상태 제어 로직 시작
    const overlay = document.getElementById('sellerAuthOverlay');
    const overlayMsg = document.getElementById('sellerAuthOverlayMsg');
    const overlayReason = document.getElementById('sellerAuthOverlayReason');
    const btnReapply = document.getElementById('btnSellerReapply');
    const icon = document.querySelector('.mp-seller-overlay__icon');


    if (typeof IS_SELLER !== 'undefined' && IS_SELLER) {
        const sellerTrigger = document.getElementById('accordionSellerAuthTitle');
        const sellerBody = document.getElementById('accordionSellerAuthBody');

        if (sellerTrigger) {
            // 아코디언 강제로 닫기
            sellerTrigger.setAttribute('aria-expanded', 'false');
            if (sellerBody) sellerBody.hidden = true;

            // 시각적으로 비활성화 표현
            sellerTrigger.style.cursor = 'not-allowed';

            // 클릭 이벤트 차단 (capture 단계에서 선점하여 initAccordions의 핸들러보다 먼저 실행)
            sellerTrigger.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopImmediatePropagation();
                showToast('이미 판매자 권한을 보유하고 있습니다.');
            }, true);
        }

        return;
    }


    if (typeof IS_SELLER_APPLIED !== 'undefined' && IS_SELLER_APPLIED) {
        overlay.hidden = false; // 오버레이 띄우기

        if (typeof MY_APPLY !== 'undefined' && MY_APPLY) {
            if (MY_APPLY.result === 'APPROVED') {
                icon.className = 'fas fa-check-circle mp-seller-overlay__icon';
                icon.style.color = 'var(--p-teal)'; // 성공 색상 (초록계열)
                overlayMsg.textContent = '이미 판매자 권한을 보유중입니다.';
            }
            else if (MY_APPLY.result === 'REJECTED') {
                icon.className = 'fas fa-times-circle mp-seller-overlay__icon';
                icon.style.color = 'var(--p-red)'; // 실패 색상 (빨강계열)
                overlayMsg.textContent = '판매자 권한 신청이 거절되었습니다.';

                if (MY_APPLY.reason) {
                    overlayReason.textContent = `거절 사유: ${MY_APPLY.reason}`;
                    overlayReason.hidden = false;
                }
                btnReapply.hidden = false; // 다시 신청하기 버튼 노출
            }
            else {
                overlayMsg.textContent = '판매자 권한을 이미 신청하셨습니다. (심사 대기 중)';
            }
        } else {
            overlayMsg.textContent = '판매자 권한을 이미 신청하셨습니다.';
        }
    }

    // '다시 신청하기' 버튼 클릭 시 오버레이 숨김 처리
    btnReapply?.addEventListener('click', () => {
        overlay.hidden = true;
    });

    const btnHistory = document.getElementById('btnSellerHistory');
    btnHistory?.addEventListener('click', openSellerHistoryModal);

    const catSelect = document.getElementById('sellerCategory');
    const catOther = document.getElementById('sellerCategoryOther');
    const btnApply = document.getElementById('btnSellerApply');

    // 파일 업로드 관련 노드 (새로운 클래스명 적용)
    const dropZone = document.getElementById('sellerImageDropZone');
    const fileInput = document.getElementById('sellerImages');
    const previewContainer = document.getElementById('sellerImagePreviewContainer');

    const MAX_FILE_COUNT = 5; // 최대 파일 개수 제한
    const MAX_FILE_SIZE_MB = 10;       // 개별 파일 최대 10MB
    const MAX_TOTAL_SIZE_MB = 100;     // 전체 용량 최대 100MB
    let selectedFiles = [];           // 파일 목록 관리 배열

    if (!catSelect || !dropZone) return;

    // 1. 카테고리 '기타' 선택 이벤트
    catSelect.addEventListener('change', (e) => {
        if (e.target.value === 'other') {
            catOther.disabled = false;
            catOther.focus();
        } else {
            catOther.disabled = true;
            catOther.value = '';
        }
    });

    // 2. 드래그 앤 드롭 및 파일 선택 이벤트
    dropZone.addEventListener('dragover', (e) => {
        e.preventDefault();
        dropZone.classList.add('is-dragover');
    });
    dropZone.addEventListener('dragleave', (e) => {
        e.preventDefault();
        dropZone.classList.remove('is-dragover');
    });
    dropZone.addEventListener('drop', (e) => {
        e.preventDefault();
        dropZone.classList.remove('is-dragover');
        handleFiles(e.dataTransfer.files);
    });
    fileInput.addEventListener('change', (e) => {
        handleFiles(e.target.files);
    });

    // 파일 처리 로직
    function handleFiles(files) {
        const newFiles = Array.from(files);
        let totalSize = selectedFiles.reduce((acc, f) => acc + f.size, 0);

        for (const file of newFiles) {
            // 0. 개수 제한 검증
            if (selectedFiles.length >= MAX_FILE_COUNT) {
                alert(`최대 ${MAX_FILE_COUNT}개까지만 업로드 가능합니다.`);
                break;
            }

            // 1. 개별 용량 제한 검증 (MB 변환)
            if (file.size > MAX_FILE_SIZE_MB * 1024 * 1024) {
                alert(`개별 파일은 ${MAX_FILE_SIZE_MB}MB를 초과할 수 없습니다: ${file.name}`);
                continue;
            }

            // 2. 전체 용량 제한 검증
            if (totalSize + file.size > MAX_TOTAL_SIZE_MB * 1024 * 1024) {
                alert(`전체 파일 용량은 ${MAX_TOTAL_SIZE_MB}MB를 초과할 수 없습니다.`);
                break; // 더 이상 추가 안 됨
            }

            // 3. 중복 파일 방지 (선택 사항)
            if (selectedFiles.find(f => f.name === file.name && f.size === file.size)) continue;

            selectedFiles.push(file);
            totalSize += file.size;
        }

        renderPreviews();
    }

    // 프리뷰 렌더링
    function renderPreviews() {
        // 1. 개수 제한 도달 여부 확인
        const isFull = selectedFiles.length >= MAX_FILE_COUNT;

        // 드롭존 상태 제어 (이제 숨기지 않고 스타일만 변경)
        if (isFull) {
            dropZone.classList.add('is-full'); // CSS로 색상/커서 변경 필요
            dropZone.style.opacity = "0.5";
            dropZone.style.cursor = "not-allowed";
        } else {
            dropZone.classList.remove('is-full');
            dropZone.style.opacity = "1";
            dropZone.style.cursor = "pointer";
        }

        // 2. 파일 리스트가 있을 때만 컨테이너 표시
        previewContainer.hidden = selectedFiles.length === 0;

        // 파일 용량 포맷팅 유틸
        const formatBytes = (bytes) => {
            if (bytes === 0) return '0 Bytes';
            const k = 1024, dm = 1, sizes = ['Bytes', 'KB', 'MB', 'GB'];
            const i = Math.floor(Math.log(bytes) / Math.log(k));
            return parseFloat((bytes / Math.pow(k, i)).toFixed(dm)) + ' ' + sizes[i];
        };

        previewContainer.innerHTML = `
        <div style="margin-bottom: 8px; font-size: 12px; color: var(--p-sub); text-align: right;">
          현재 첨부: ${selectedFiles.length} / ${MAX_FILE_COUNT}
        </div>
        ${selectedFiles.map((file, index) => `
          <div class="mp-file-preview">
            <i class="fas fa-image mp-file-preview__icon" aria-hidden="true"></i>
            <span class="mp-file-preview__name">${esc(file.name)}</span>
            <span class="mp-file-preview__size">${formatBytes(file.size)}</span>
            <button type="button" class="mp-file-preview__remove" data-index="${index}" aria-label="파일 삭제">
              <i class="fas fa-times" aria-hidden="true"></i>
            </button>
          </div>
        `).join('')}
    `;

        // 개별 삭제 이벤트 바인딩
        previewContainer.querySelectorAll('.mp-file-preview__remove').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const idx = Number(e.currentTarget.dataset.index);
                selectedFiles.splice(idx, 1); // 배열에서 제거
                fileInput.value = ''; // input 초기화
                renderPreviews();
            });
        });
    }

    // 3. 신청하기 버튼 클릭
    btnApply?.addEventListener('click', async () => {
        if(!mpState.hasAccount){ alert('계좌번호를 먼저 등록하세요'); return; }
        const category = catSelect.value;
        const otherValue = catOther.value.trim();

        if (!category) { alert('판매 상품 카테고리를 선택해주세요.'); return; }
        if (category === 'other' && !otherValue) { alert('기타 카테고리를 입력해주세요.'); return; }
        if (selectedFiles.length === 0) { alert('판매 상품 사진을 1장 이상 첨부해주세요.'); return; }

        const requestDto = category === 'other' ? otherValue : category;
        const formData = new FormData();
        const jsonBlob = new Blob([JSON.stringify(requestDto)], { type: "application/json" });
        formData.append("requestDto", jsonBlob);
        selectedFiles.forEach(file => {
            formData.append('images', file);
        });

        try {
            const res = await axios.post('/api/member/seller', formData, {
                headers: {
                    'X-CSRF-TOKEN': typeof csrfToken !== 'undefined' ? csrfToken : ''
                }
            });

            showToast(res.data.message || '판매자 권한 신청이 완료되었습니다.');

            // ▼▼▼ 추가: 헤더 뱃지 & 오버레이를 '심사중' 상태로 즉시 갱신 ▼▼▼
            renderSellerStatusBadge('PENDING');

            // 오버레이를 '심사중'으로 갱신
            icon.className = 'fas fa-info-circle mp-seller-overlay__icon';
            icon.style.color = ''; // 기존 색상 초기화
            overlayMsg.textContent = '판매자 권한을 이미 신청하셨습니다. (심사 대기 중)';
            overlayReason.hidden = true;
            overlayReason.textContent = '';
            if (btnReapply) btnReapply.hidden = true;
            overlay.hidden = false;
            // ▲▲▲ 추가 끝 ▲▲▲

            // 폼 초기화
            catSelect.value = '';
            catOther.value = '';
            catOther.disabled = true;
            selectedFiles = [];
            fileInput.value = '';
            renderPreviews();

            // 이력 리스트 갱신
            if (typeof loadStatusHistory === 'function') loadStatusHistory(1);
        } catch (error) {
            console.error('error message: ', error.response?.data?.message);
            showToast(error.response?.data?.message || '판매자 권한 신청 중 오류가 발생했습니다.');
        }
    });
}

/* ==============================================
   판매자 권한 신청 내역 모달
   ============================================== */
async function openSellerHistoryModal() {
    const modal = document.getElementById('sellerHistoryModal');
    const listEl = document.getElementById('sellerHistoryList');
    const countEl = document.getElementById('sellerHistoryCount');
    if (!modal) return;

    // 모달 오픈 + 로딩 상태
    modal.hidden = false;
    countEl.textContent = '로딩 중...';
    listEl.innerHTML = '';

    try {
        const res = await axios.get('/api/member/seller/history');

        // ApiResponseDto 구조에 맞춰 접근
        if (res.data.success) {
            const list = res.data.data || [];
            renderSellerHistoryList(list);
        } else {
            throw new Error(res.data.message || '데이터 조회에 실패했습니다.');
        }
    } catch (error) {
        console.error('신청 내역 조회 실패:', error);
        countEl.textContent = '';
        listEl.innerHTML = '<p class="mp-seller-history__empty">신청 내역을 불러오지 못했습니다.</p>';
    }
}

function closeSellerHistoryModal() {
    const modal = document.getElementById('sellerHistoryModal');
    if (modal) modal.hidden = true;
}

function renderSellerHistoryList(list) {
    const listEl = document.getElementById('sellerHistoryList');
    const countEl = document.getElementById('sellerHistoryCount');

    if (!Array.isArray(list) || list.length === 0) {
        countEl.textContent = '';
        listEl.innerHTML = '<p class="mp-seller-history__empty">신청 내역이 없습니다.</p>';
        return;
    }

    countEl.textContent = `총 ${list.length}건의 신청 이력`;

    listEl.innerHTML = list.map(item => {
        const isRejected = item.result === 'REJECTED';

        // 날짜 포맷
        const fmtDate = (dateStr) => {
            if (!dateStr) return '-';
            const date = new Date(dateStr);
            return date.toLocaleString('ko-KR', {
                year: 'numeric', month: '2-digit', day: '2-digit',
                hour: '2-digit', minute: '2-digit'
            }).replace(/\. /g, '-').replace(/\./g, '');
        };

        // 상태 뱃지
        const getBadgeClass = (result) => {
            switch (result) {
                case 'PENDING': return 'badge--amber';
                case 'APPROVED': return 'badge--green';
                case 'REJECTED': return 'badge--gray';
                default: return 'badge--gray';
            }
        };

        const getBadgeText = (result) => {
            switch (result) {
                case 'PENDING': return '심사중';
                case 'APPROVED': return '승인';
                case 'REJECTED': return '반려';
                default: return '알 수 없음';
            }
        };

        // 파일 링크 리스트
        const files = Array.isArray(item.attachments) && item.attachments.length > 0
            ? `<ul class="mp-seller-history-card__files">
                 ${item.attachments.map(file => `
                   <li class="mp-seller-history-card__file-item">
                     <span class="mp-file-name">${esc(file.originalName)}</span>
                     <div class="mp-file-actions">
                       <a href="/files/${esc(file.uuidName)}" 
                           class="mp-file-link mp-file-link--view" 
                           target="_blank"
                           title="새 탭에서 보기">
                           <i class="fas fa-eye"></i>
                        </a>
                     </div>
                   </li>
                 `).join('')}
               </ul>`
            : '<span style="color:var(--p-sub);">첨부 파일 없음</span>';

        return `
        <div class="mp-seller-history-card ${isRejected ? 'mp-seller-history-card--rejected' : ''}">
          <div class="mp-seller-history-card__head">
            <span class="mp-seller-history-card__date">
              <i class="far fa-clock"></i> ${fmtDate(item.appliedAt)}
            </span>
            <span class="badge ${getBadgeClass(item.result)}">
              ${getBadgeText(item.result)}
            </span>
          </div>

          <div class="mp-seller-history-card__row">
            <span class="mp-seller-history-card__label">카테고리</span>
            <span class="mp-seller-history-card__val">${esc(item.saleCategory || '-')}</span>
          </div>

          <div class="mp-seller-history-card__row">
            <span class="mp-seller-history-card__label">첨부 파일</span>
            <span class="mp-seller-history-card__val">${files}</span>
          </div>

          ${item.processedAt && item.result !== 'PENDING' ? `
          <div class="mp-seller-history-card__row">
            <span class="mp-seller-history-card__label">처리일시</span>
            <span class="mp-seller-history-card__val">${fmtDate(item.processedAt)}</span>
          </div>
          ` : ''}

          ${item.deciderName ? `
          <div class="mp-seller-history-card__row">
            <span class="mp-seller-history-card__label">처리자</span>
            <span class="mp-seller-history-card__val">${esc(item.deciderName)}</span>
          </div>
          ` : ''}

          ${isRejected && item.reason ? `
          <div class="mp-seller-history-card__row">
            <span class="mp-seller-history-card__label">반려 사유</span>
            <span class="mp-seller-history-card__val mp-seller-history-card__reason">
              ${esc(item.reason)}
            </span>
          </div>
          ` : ''}
        </div>
        `;
    }).join('');
}

function initSellerHistoryModal() {
    document.getElementById('sellerHistoryModalClose')
        ?.addEventListener('click', closeSellerHistoryModal);
    document.getElementById('sellerHistoryModalCancel')
        ?.addEventListener('click', closeSellerHistoryModal);
    document.getElementById('sellerHistoryModal')
        ?.addEventListener('click', (e) => {
            if (e.target === e.currentTarget) closeSellerHistoryModal();
        });
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape' && !document.getElementById('sellerHistoryModal').hidden) {
            closeSellerHistoryModal();
        }
    });
}


/* ==============================================
   사용자 상태 변경 이력
   ============================================== */
function initStatusHistory() {
    // 아코디언이 열릴 때 최초 로딩하게 하거나, 페이지 로딩 시 로딩할 수 있습니다.
    // 여기서는 페이지 로딩 시 첫 페이지를 불러옵니다.
    if(document.getElementById('accordionStatusHistory')) {
        loadStatusHistory(1);
    }
}

async function loadStatusHistory(page) {
    try {
        // API 호출 (Spring PageRequest는 0-index)
        const res = await axios.get('/api/member/logs', {
            params: { page: page - 1, size: 3 }
        });

        const responseDto = res.data; // ApiResponseDto

        if (responseDto.success && responseDto.data) {
            const springPage = responseDto.data; // Page<MemberHistoryResponseDto>
            renderHistoryList(springPage.content || []);
            renderHistoryPagination(springPage.totalPages || 1, page);
        }
    } catch (error) {
        console.error('이력 로드 중 오류:', error);
        console.error('오류메세지 출력:', error.response.data.message);
        document.getElementById('historyList').innerHTML = '<p class="mp-empty-msg">데이터를 불러오지 못했습니다.</p>';
    }
}

function renderHistoryList(list) {
    const container = document.getElementById('historyList');
    if (!container) return;

    if (list.length === 0) {
        container.innerHTML = '<p class="mp-empty-msg">사용자 상태 변경 이력이 없습니다.</p>';
        return;
    }

    container.innerHTML = list.map(item => {
        // 1. 한글화 매핑 적용
        const displayTarget = TARGET_LABEL[item.target] || item.target;
        const displayPropose = PROPOSE_LABEL[item.propose] || item.propose;

        // 2. Propose 상태별 뱃지 색상 정의
        let badgeClass = 'badge--gray';
        if (item.propose === 'GRANTED' || item.propose === 'AUTO_SUCCESSED') {
            badgeClass = 'badge--green';
        } else if (item.propose === 'REJECTED_APPLIED') {
            badgeClass = 'badge--red';
        } else if (item.propose === 'APPLIED') {
            badgeClass = 'badge--blue';
        }

        // 3. 날짜 포맷팅
        const createdDate = item.created ? item.created.replace('T', ' ').substring(0, 16) : '-';

        return `
      <div class="mp-history-item">
        <div class="mp-history-item__head">
          <span class="mp-history-item__date"><i class="far fa-clock"></i> ${esc(createdDate)}</span>
          <span class="badge ${badgeClass}">${esc(displayPropose)}</span>
        </div>
        <div class="mp-history-item__body">
          <div class="mp-history-item__row">
            <span class="mp-history-item__label">변경 항목</span>
            <span class="mp-history-item__val" style="font-weight: 700;">${esc(displayTarget)}</span>
          </div>

          <div class="mp-history-item__row">
            <span class="mp-history-item__label">변경 내용</span>
            <span class="mp-history-item__val">
              ${item.beforeValue ? `<span style="text-decoration: line-through; color: var(--p-muted); font-size: 13px;">${esc(item.beforeValue)}</span> <i class="fas fa-arrow-right" style="margin: 0 4px; color: var(--p-border-h); font-size: 11px;"></i>` : ''}
              <span style="font-weight: 700; color: var(--p-blue);">${esc(item.afterValue)}</span>
            </span>
          </div>

          ${item.description ? `
          <div class="mp-history-item__row">
            <span class="mp-history-item__label">비고/사유</span>
            <span class="mp-history-item__val" style="color: var(--p-sub);">${esc(item.description)}</span>
          </div>
          ` : ''}
        </div>
      </div>
    `;
    }).join('');
}

function renderHistoryPagination(totalPages, currentPage) {
    const container = document.getElementById('historyPagination');
    if (!container) return;

    if (totalPages <= 1) {
        container.hidden = true;
        return;
    }

    container.hidden = false;
    let html = '';
    for (let i = 1; i <= totalPages; i++) {
        html += `<button type="button" class="mp-page-btn ${i === currentPage ? 'is-active' : ''}" data-page="${i}">${i}</button>`;
    }
    container.innerHTML = html;

    // 기존에 바인딩된 이벤트가 중복되지 않도록 주의
    // 단순화를 위해 HTML 재할당 방식으로 이벤트 위임을 사용할 수도 있습니다.
    container.querySelectorAll('.mp-page-btn').forEach(btn => {
        btn.addEventListener('click', (e) => {
            const p = Number(e.target.dataset.page);
            loadStatusHistory(p);
        });
    });
}

/* ==============================================
   토스트 알림
   ============================================== */
function showToast(msg) {
    let wrap = document.getElementById('mpToastWrap');
    if (!wrap) {
        wrap = document.createElement('div');
        wrap.id = 'mpToastWrap';
        Object.assign(wrap.style, {
            position: 'fixed', bottom: '28px', left: '50%', transform: 'translateX(-50%)',
            zIndex: '9999', display: 'flex', flexDirection: 'column', gap: '8px', alignItems: 'center',
            pointerEvents: 'none',
        });
        document.body.appendChild(wrap);
    }

    const toast = document.createElement('div');
    toast.textContent = msg;
    Object.assign(toast.style, {
        background: 'rgba(28,61,90,0.92)', color: '#fff', padding: '10px 20px',
        borderRadius: '6px', fontSize: '13.5px', fontWeight: '600',
        boxShadow: '0 4px 16px rgba(0,0,0,0.18)', opacity: '0',
        transition: 'opacity 0.2s ease, transform 0.2s ease', transform: 'translateY(8px)',
        whiteSpace: 'nowrap',
    });
    wrap.appendChild(toast);
    requestAnimationFrame(() => {
        toast.style.opacity = '1';
        toast.style.transform = 'translateY(0)';
    });
    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateY(8px)';
        setTimeout(() => toast.remove(), 220);
    }, 2500);
}


/* ==============================================
   퀵메뉴 최상단 버튼
   ============================================== */
function initQuickTop() {
    const btn = document.getElementById('quickTopBtn');
    if (!btn) return;

    btn.addEventListener('click', () => window.scrollTo({ top: 0, behavior: 'smooth' }));

    window.addEventListener('scroll', () => {
        const show = window.scrollY > 360;
        if (show !== mpState.quickMenu.showTop) {
            mpState.quickMenu.showTop = show;
            btn.classList.toggle('is-visible', show);
        }
    }, { passive: true });
}


/* ==============================================
   유틸
   ============================================== */
function esc(v) {
    return String(v ?? '')
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function formatBusinessNumber(value) {
    const str = String(value).replace(/[^0-9]/g, ''); // 숫자만 남김
    if (str.length !== 10) return value; // 10자리가 아니면 원본 반환

    return str.replace(/(\d{3})(\d{2})(\d{5})/, '$1-$2-$3');
}

/* ==============================================
   초기화
   ============================================== */
function mpInit() {
    // 사업자 번호 표시
    const bizNumElement = document.getElementById('biz-no');
    bizNumElement.textContent = formatBusinessNumber(bizNumElement.textContent);

    initAccordions();
    loadAccounts();
    initBankSelect();
    initBank();
    initAddr();
    loadAddresses();
    initPw();
    initSubAccounts();
    initDeleteModal();
    initQuickTop();
    // 새로 추가된 기능 초기화 호출
    initSellerAuth();
    initSellerHistoryModal();
    initStatusHistory();
}

document.addEventListener('DOMContentLoaded', mpInit);