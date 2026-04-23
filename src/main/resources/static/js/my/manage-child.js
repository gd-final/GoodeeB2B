'use strict';

// 자식 계정 목록 배열 초기화
const CHILD_ACCOUNTS = [];

/* ── 역할 정의 (세부 권한 없음) ── */
const ROLES = {
  buyer:  { label: '구매자', icon: 'fa-shopping-cart', badgeClass: 'badge--blue',   avatarClass: 'ra-card-avatar--buyer'  },
  seller: { label: '판매자', icon: 'fa-store',         badgeClass: 'badge--green',  avatarClass: 'ra-card-avatar--seller' },
};

/* ── MemberStatus 한글 레이블 ── */
const STATUS_LABEL = {
  ACTIVE:           { text: '활성',       dotClass: 'ra-status-dot--active'    },
  SUSPENDED:        { text: '정지',       dotClass: 'ra-status-dot--suspended' },
  PENDING_EMAIL:    { text: '이메일 미인증', dotClass: 'ra-status-dot--suspended' },
  PENDING_APPROVAL: { text: '승인 대기',   dotClass: 'ra-status-dot--suspended' },
  LOCKED:           { text: '잠금',       dotClass: 'ra-status-dot--suspended' },
};

/* ── 이력 액션 배지 ── */
const ACTION_BADGE = {
  '계정 생성': 'badge--green', '역할 변경': 'badge--blue',
  '상태 변경': 'badge--amber', '계정 삭제': 'badge--gray',
  '권한 변경': 'badge--purple',
};

/* ── 이력 컬럼 한글화 ── */
const TARGET_LABEL = {
  managerName: '담당자명',
  managerPhone: '담당자 연락처',
  password: '비밀번호',
  email: '이메일',
  authority: '권한',
  status: '상태',
  memberStatus: '상태',
  destination: '배송지',
  member: '계정'
};

/* ── 승인 컬럼 한글화 ── */
const PROPOSE_LABEL ={
    AUTO_SUCCESSED: '자동 승인',
    APPLIED: '신청',
    PENDING_APPLIED: '대기',
    REJECTED_APPLIED: '거절됨',
    GRANTED: '승인됨'
}
let userIdChecked = false;
let _manageTargetEmail = null;
let _deleteTargetEmail = null;
let _addrTargetEmail   = null;

function $id(id)  { return document.getElementById(id); }

function clearError(fieldId) {
  const el = $id(fieldId + '-error');
  const input = $id(fieldId);
  if (el) { el.textContent = ''; el.hidden = true; el.classList.remove('field__error'); }
  if (input) input.classList.remove('is-error');
}

function showError(fieldId, msg) {
  const el = $id(fieldId + '-error');
  const input = $id(fieldId);
  if (el) { el.textContent = msg; el.hidden = false; el.classList.add('field__error'); }
  if (input) input.classList.add('is-error');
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

function markSuccess(fieldId) {
  const input = $id(fieldId);
  if (input) { input.classList.remove('is-error'); input.classList.add('is-success'); }
}

/* ════════════════════════════
   초기 렌더
   ════════════════════════════ */
function renderParentInfo() {
  const nameEl  = document.getElementById('rootName');
  const emailEl = document.getElementById('rootEmail');
  const metaEl  = document.getElementById('rootMeta');
  if (!nameEl) return;

  const roles = [
    PARENT_INFO.isBuyer  ? '구매자' : null,
    PARENT_INFO.isSeller ? '판매자' : null,
  ].filter(Boolean).join(' · ');

  nameEl.innerHTML  = `${esc(PARENT_INFO.name)} <span class="badge badge--purple">부모 계정</span>`;
  emailEl.textContent = PARENT_INFO.email;
  metaEl.innerHTML  = `${esc(PARENT_INFO.bizName)}${roles ? ` &nbsp;·&nbsp; 보유 권한: ${roles}` : ''}`;
}

function getAccountRoles(acc) {
  const roles = [];
  if (acc?.buyer) roles.push('buyer');
  if (acc?.seller) roles.push('seller');
  return roles;
}

function getRoleLabel(key) {
  return ROLES[key]?.label || key;
}

function renderRoleBadges(acc) {
  const roles = getAccountRoles(acc);

  if (!roles.length) {
    return '<span class="badge badge--gray">권한 없음</span>';
  }

  return roles.map(roleKey => {
    const info = ROLES[roleKey];
    return `
      <span class="badge ${info.badgeClass}">
        <i class="fas ${info.icon}"></i> ${info.label}
      </span>
    `;
  }).join('');
}

function renderRoleSummary(containerId, acc) {
  const el = document.getElementById(containerId);
  if (!el) return;

  const roles = getAccountRoles(acc);
  el.innerHTML = roles.length
    ? `
      <div class="ra-current-roles__label">현재 부여된 권한</div>
      <div class="ra-current-roles__chips">
        ${roles.map(roleKey => {
          const info = ROLES[roleKey];
          return `
            <span class="badge ${info.badgeClass}">
              <i class="fas ${info.icon}"></i> ${info.label}
            </span>
          `;
        }).join('')}
      </div>
    `
    : `
      <div class="ra-current-roles__label">현재 부여된 권한</div>
      <div class="ra-current-roles__empty">권한 없음</div>
    `;
}

function getSelectedRolesFromSelector(containerId) {
  return Array.from(
    document.querySelectorAll(`#${containerId} input[type="checkbox"]:checked`)
  ).map(input => input.value);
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

function isValidEmail(email) {
  if (typeof email !== 'string') return false;

  const value = email.trim();

  // 너무 느슨하지도, 과하게 빡세지도 않은 실무용 패턴
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  return emailRegex.test(value);
}
/* ════════════════════════════
   자식 계정 슬롯 그리드
   ════════════════════════════ */
function renderSlots() {
  const grid = document.getElementById('slotGrid');
  if (!grid) return;

  const used = CHILD_ACCOUNTS.length;

  if (used === 0) {
    grid.innerHTML = `
      <div class="mc-empty-state">
        <i class="fas fa-user-plus"></i>
        <p>등록된 자식 계정이 없습니다.</p>
        <small>계정 추가 버튼으로 자식 계정을 생성하세요.</small>
      </div>`;
    updateSlotInfo();
    return;
  }

  grid.innerHTML = CHILD_ACCOUNTS.map((acc, i) => {
    const roles = getAccountRoles(acc);
    const primaryRole = roles[0] || null;
    const roleInfo = primaryRole ? ROLES[primaryRole] : null;
    const statusInfo = STATUS_LABEL[acc.status] || { text: acc.status, dotClass: '' };
    const initial   = (acc.managerName || acc.email || '?').charAt(0);
    const isSuspended = acc.status === 'SUSPENDED';

    return `
    <div class="ra-slot-card${isSuspended ? ' ra-slot-card--suspended' : ''}" data-email="${esc(acc.email)}">
      <span class="ra-slot-card__num">${i + 1} / ${MAX_SLOTS}</span>

      <div class="ra-card-top">
        <div class="ra-card-avatar ${roleInfo ? roleInfo.avatarClass : 'ra-card-avatar--buyer'}">${esc(initial)}</div>
        <div class="ra-card-info">
          <p class="ra-card-name">${esc(acc.managerName || '-')}</p>
          <p class="ra-card-email">${esc(acc.email)}</p>
        </div>
      </div>

      <div class="ra-card-status">
        <span class="ra-status-dot ${statusInfo.dotClass}"></span>
        <span class="ra-status-text">${statusInfo.text}</span>
        ${renderRoleBadges(acc)}
      </div>

      <div class="ra-card-meta">
        <span>생성일: ${esc(acc.created ? acc.created.slice(0, 10) : '-')}</span>
      </div>

      <div class="ra-card-actions">
        <button class="btn-ghost btn-sm" onclick="openManageModal('${esc(acc.email)}')">
          <i class="fas fa-sliders-h"></i> 상태·권한
        </button>
        <button class="btn-ghost btn-sm" onclick="openAddrModal('${esc(acc.email)}')">
          <i class="fas fa-map-marker-alt"></i> 배송지
        </button>
        <button class="btn-danger btn-sm" onclick="openDeleteModal('${esc(acc.email)}')">
          <i class="fas fa-trash"></i> 삭제
        </button>
      </div>
    </div>`;
  }).join('');

  updateSlotInfo();
}

function updateSlotInfo() {
  const used = CHILD_ACCOUNTS.length;
  const el   = document.getElementById('slotUsed');
  const bar  = document.getElementById('slotGaugeBar');
  const badge = document.getElementById('childCountBadge');
  const remain = document.getElementById('remainSlotCount');
  const createBtn = document.getElementById('openCreateBtn');

  if (el)     el.textContent = used;
  if (bar)    bar.style.width = `${(used / MAX_SLOTS) * 100}%`;
  if (badge)  badge.textContent = `${used} / ${MAX_SLOTS}`;
  if (remain) remain.textContent = MAX_SLOTS - used;
  if (createBtn) {
    createBtn.disabled = used >= MAX_SLOTS;
    createBtn.title    = used >= MAX_SLOTS ? '최대 5개까지 생성 가능합니다.' : '';
  }
}

/* ════════════════════════════
   역할 선택 렌더 (부모 권한 외 disable)
   ════════════════════════════ */
function renderRoleSelector(containerId, selectedRoles = []) {
  const el = document.getElementById(containerId);
  if (!el) return;

  el.innerHTML = Object.entries(ROLES).map(([key, info]) => {
    const hasParentPerm = key === 'buyer' ? PARENT_INFO.isBuyer : PARENT_INFO.isSeller;
    const isChecked = selectedRoles.includes(key);
    const disabledAttr = hasParentPerm ? '' : 'disabled';
    const disabledClass = hasParentPerm ? '' : 'ra-role-card--disabled';
    const disabledTip = hasParentPerm
      ? ''
      : `title="부모 계정에 ${info.label} 권한이 없어 선택할 수 없습니다."`;

    return `
      <label class="ra-role-card ${disabledClass}" ${disabledTip}>
        <input
          type="checkbox"
          name="${containerId}_roles"
          value="${key}"
          ${isChecked ? 'checked' : ''}
          ${disabledAttr}
        />
        <div class="ra-role-card__inner">
          <i class="fas ${info.icon}"></i>
          <strong>${info.label}</strong>
          <small>
            ${hasParentPerm ? '선택 가능' : '부모 권한 없음'}
          </small>
        </div>
      </label>
    `;
  }).join('');
}

/* ════════════════════════════
   모달: 계정 생성
   ════════════════════════════ */

function openCreateModal() {
  if (CHILD_ACCOUNTS.length >= MAX_SLOTS) {
    showToast('자식 계정은 최대 5개까지 생성 가능합니다.', 'warn');
    return;
  }
  ['newName', 'userId', 'newPw', 'newPhone'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.value = '';
  });
  renderRoleSelector('createRoleSelector', []);
  const hint = $id('userId-hint');
  if (hint) { hint.textContent = '영문 소문자로 시작하는 이메일 형식 아이디'; hint.style.color = ''; }
  openModal('modalCreate');
  document.getElementById('newPhone')?.addEventListener('input', e => {
  e.target.value = formatPhone(e.target.value);
  });

  $id('userId').addEventListener('keydown', e => {

     if (e.key === 'Enter') handleCheckUserId();
     else {
        const btn = $id('btn-check-id');
        btn.disabled = false;
        btn.innerHTML = '중복 확인';
        userIdChecked = false;
     }
   });
}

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
  console.log('handleCheckUserId 진입');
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
      markSuccess('userId');
      const hint = $id('userId-hint');
      if (hint) { hint.textContent = '사용 가능한 아이디입니다.'; hint.style.color = 'var(--p-teal)'; }
      setButtonLoading(btn, false, '확인 완료');
      btn.disabled = true;
    } else {
      userIdChecked = false;
      showError('userId', result?.data.message || '이미 사용 중인 아이디입니다.');
      setButtonLoading(btn, false, '중복확인');
    }
  } catch (error){
    showError('userId', '서버 오류가 발생했습니다.');
    setButtonLoading(btn, false, '중복확인');
  }
}

/* ════════════════════════════
   모달: 계정 생성 완료
   ════════════════════════════ */

function showCreateSuccessModal({ name, email, roles }) {
  const roleText = roles.length
    ? roles.map(r => ROLES[r]?.label).join(', ')
    : '권한 없음';

  const msg = `
    <strong>${esc(name)}</strong> 계정이 생성되었습니다.<br><br>
    <span style="color:var(--p-sub);font-size:13px;">
      이메일: ${esc(email)}<br>
      권한: ${esc(roleText)}
    </span>
  `;

  document.getElementById('createSuccessMsg').innerHTML = msg;
  openModal('modalCreateSuccess');
}

/* ════════════════════════════
   모달: 상태·권한 관리
   ════════════════════════════ */
 // 로딩 전 빈 상태 방지용으로 open 계열 버튼만 잠깐 막는 보조 처리
 function hasChildData() {
   return CHILD_ACCOUNTS.length > 0;
 }

function openManageModal(email) {
  if (isLoading) {
    showToast('자식 계정 정보를 불러오는 중입니다.', 'warn');
    return;
  }

  const acc = CHILD_ACCOUNTS.find(a => a.email === email);
  if (!acc) return;

  _manageTargetEmail = email;

  const roles = getAccountRoles(acc);
  const primaryRole = roles[0] || null;
  const roleInfo = primaryRole ? ROLES[primaryRole] : null;
  const initial = (acc.managerName || acc.email || '?').charAt(0);

  document.getElementById('manageTargetInfo').innerHTML = `
    <div class="ra-edit-target-avatar ${roleInfo ? roleInfo.avatarClass : 'ra-card-avatar--buyer'}">${esc(initial)}</div>
    <div>
      <p class="ra-edit-target-name">${esc(acc.managerName || '-')}</p>
      <p class="ra-edit-target-email">${esc(acc.email)}</p>
    </div>`;

  document.querySelectorAll('input[name="manageStatus"]').forEach(r => {
    r.checked = r.value === acc.status;
  });

  renderRoleSummary('manageCurrentRoles', acc);
  renderRoleSelector('manageRoleSelector', roles);

  openModal('modalManage');
}

/* ════════════════════════════
   모달: 배송지 관리
   ════════════════════════════ */
function openAddrModal(email) {
  if (!hasChildData()) {
    showToast('자식 계정 정보를 불러오는 중입니다.', 'warn');
    return;
  }

  const acc = CHILD_ACCOUNTS.find(a => a.email === email);
  if (!acc) return;
  console.log("acc", acc)
  _addrTargetEmail = email;

  const roles = getAccountRoles(acc);
  const primaryRole = roles[0] || null;
  const roleInfo = primaryRole ? ROLES[primaryRole] : null;
  const initial = (acc.managerName || acc.email || '?').charAt(0);

  const parentsLen = acc.addresses.filter(addr =>
      addr.destinationOwnerEmail === acc.parentsEmail
  ).length;

  document.getElementById('addrTargetInfo').innerHTML = `
    <div class="ra-edit-target-avatar ${roleInfo ? roleInfo.avatarClass : 'ra-card-avatar--buyer'}">${esc(initial)}</div>
    <div>
      <p class="ra-edit-target-name">${esc(acc.managerName || '-')}</p>
      <p class="ra-edit-target-email">${esc(acc.email)}</p>
    </div>`;

  renderAddrList(acc.addresses || [], parentsLen);
  openModal('modalAddr');
}

function renderAddrList(addresses, parentsLen = 0) {
  const wrap = document.getElementById('addrListWrap');
  if (!wrap) return;

  const MAX_ADDR = 3;
  const childLen = addresses.length - parentsLen;
  const canAdd = childLen < MAX_ADDR;

  const addBtnHtml = canAdd ? `
    <div style="margin-top:12px;display:flex;justify-content:flex-end;">
      <button class="btn-ghost btn-sm" onclick="openAddAddrForm()">
        <i class="fas fa-plus"></i> 배송지 추가 (${childLen}/${MAX_ADDR})
      </button>
    </div>` : '';

  if (!addresses.length) {
    wrap.innerHTML = `
      <div style="text-align:center;padding:24px;color:var(--p-muted);">
        <i class="fas fa-map-marker-alt" style="font-size:28px;margin-bottom:8px;display:block;"></i>
        등록된 배송지가 없습니다.
      </div>
      ${addBtnHtml}`;
    return;
  }

  wrap.innerHTML = `
    <table class="data-table">
      <thead><tr><th>배송지명</th><th>주소</th><th>상태</th><th>관리</th></tr></thead>
      <tbody>
        ${addresses.map(addr => `
          <tr>
            <td style="font-weight:700;">${esc(addr.title)}</td>
            <td style="font-size:13px;">${esc(addr.zipCode || '')} ${esc(addr.address || '')}<br>
              <span style="color:var(--p-muted);font-size:12px;">${esc(addr.detail || '')}</span>
            </td>
            <td>
              ${addr.primary
                ? '<span class="badge badge--green">기본 배송지</span>'
                : '<span class="badge badge--gray">일반</span>'
              }
            </td>
            <td>
              <div style="display:flex;gap:6px;">
                ${!addr.primary ? `
                  <button class="btn-ghost btn-sm" onclick="setPrimaryAddr('${esc(String(addr.id))}')">
                    기본 설정
                  </button>` : ''
                }
                <button class="btn-danger btn-sm" onclick="deleteAddr('${esc(String(addr.id))}')">
                  <i class="fas fa-trash"></i>
                </button>
              </div>
            </td>
          </tr>`).join('')}
      </tbody>
    </table>
    ${addBtnHtml}`;
}

function openAddAddrForm() {
  const wrap = document.getElementById('addrListWrap');
  if (!wrap) return;

  // 이미 폼이 열려있으면 중복 방지
  if (document.getElementById('addAddrForm')) return;

  const formHtml = `
    <div id="addAddrForm" class="mc-addr-form">
      <p class="mc-addr-form__title"><i class="fas fa-map-marker-alt"></i> 배송지 추가</p>
      <div class="mc-addr-form__fields">
        <div class="mc-addr-form__field mc-addr-form__field--full">
          <label class="mc-addr-form__label">배송지명 <span class="mc-addr-form__req">*</span></label>
          <input id="addAddrTitle" class="field__input" placeholder="예: 회사, 집" />
        </div>
        <div class="mc-addr-form__field mc-addr-form__field--full">
          <label class="mc-addr-form__label">주소 <span class="mc-addr-form__req">*</span></label>
          <div class="mc-addr-search-row">
            <input id="addrZip" class="field__input mc-addr-zip" placeholder="우편번호" readonly />
            <button class="btn-secondary btn-sm" id="searchAddBtn" type="button">
              <i class="fas fa-search"></i> 주소 검색
            </button>
          </div>
          <input id="addrMain" class="field__input" placeholder="도로명 또는 지번 주소" readonly />
        </div>
        <div class="mc-addr-form__field mc-addr-form__field--full">
          <label class="mc-addr-form__label">상세주소</label>
          <input id="addrDetail" class="field__input" placeholder="동·호수 등" />
        </div>
      </div>
      <div class="mc-addr-form__footer">
        <button class="btn-ghost btn-sm" onclick="closeAddAddrForm()">취소</button>
        <button class="btn-primary btn-sm" onclick="submitAddAddr()"><i class="fas fa-plus"></i> 추가</button>
      </div>
    </div>`;

  wrap.insertAdjacentHTML('beforeend', formHtml);

  document.getElementById('searchAddBtn')?.addEventListener('click', () => {
    openAddressSearch('addrZip', 'addrMain', 'addrDetail');
  });
}

function closeAddAddrForm() {
  document.getElementById('addAddrForm')?.remove();
}

async function submitAddAddr() {
  const title   = document.getElementById('addAddrTitle')?.value.trim();
  const zipCode = document.getElementById('addrZip')?.value.trim();
  const address = document.getElementById('addrMain')?.value.trim();
  const detail  = document.getElementById('addrDetail')?.value.trim();

  if (!title || !zipCode || !address) {
    showToast('배송지명, 우편번호, 주소는 필수입니다.', 'warn');
    return;
  }

  const data = {
    title,
    zipCode,
    address,
    addressDetail: detail,
    targetEmail: _addrTargetEmail,
    controllerEmail: PARENT_INFO.email
  };

  try {
    const res = await axios.post('/api/member/address', data,
      { headers: { 'X-CSRF-TOKEN': csrfToken } }
    );
    showToast(res.data.message || '배송지가 추가되었습니다.');
    closeAddAddrForm();
    await reloadChildAccounts();
    const acc = CHILD_ACCOUNTS.find(a => a.email === _addrTargetEmail);
    const parentsLen = acc.addresses.filter(addr =>
          addr.destinationOwnerEmail === acc.parentsEmail
      ).length;
    if (acc) renderAddrList(acc.addresses || [], parentsLen);
    await loadLogs();
  } catch(e) {
    showToast(e.response?.data?.message || '배송지 추가 실패', 'error');
  }
}

async function setPrimaryAddr(addrId) {
  const data = {
    id: addrId,
    targetEmail: _addrTargetEmail,
    controllerEmail: PARENT_INFO.email
  };
  try {
    const res = await axios.post('/api/member/address/primary', data,
      { headers: { 'X-CSRF-TOKEN': csrfToken } }
    );
    showToast(res.data.message || '기본 배송지가 변경되었습니다.');
    await reloadChildAccounts();
    // 모달 내 배송지 목록 갱신
    const acc = CHILD_ACCOUNTS.find(a => a.email === _addrTargetEmail);
    const parentsLen = acc.addresses.filter(addr =>
          addr.destinationOwnerEmail === acc.parentsEmail
      ).length;
    if (acc) renderAddrList(acc.addresses || [], parentsLen);
    await loadLogs();
  } catch(e) {
    showToast(e.response?.data?.message || '기본 배송지 변경 실패', 'error');
  }
}

async function deleteAddr(addrId) {
    const data = {
        id: addrId,
        targetEmail: _addrTargetEmail,
        controllerEmail: PARENT_INFO.email
      };
  try {
    const res = await axios.post('/api/member/address/delete', data,
      { headers: { 'X-CSRF-TOKEN': csrfToken } }
    );
    showToast(res.data.message || '배송지가 삭제되었습니다.');
    await reloadChildAccounts();
    const acc = CHILD_ACCOUNTS.find(a => a.email === _addrTargetEmail);
    const parentsLen = acc.addresses.filter(addr =>
          addr.destinationOwnerEmail === acc.parentsEmail
      ).length;
    if (acc) renderAddrList(acc.addresses || [], parentsLen);
    await loadLogs();
  } catch(e) {
    showToast(e.response?.data?.message || '배송지 삭제 실패', 'error');
  }
}

/* ════════════════════════════
   모달: 계정 삭제
   ════════════════════════════ */
function openDeleteModal(email) {

  if (!hasChildData()) {
    showToast('자식 계정 정보를 불러오는 중입니다.', 'warn');
    return;
  }

  const acc = CHILD_ACCOUNTS.find(a => a.email === email);
  if (!acc) return;
  _deleteTargetEmail = email;
  document.getElementById('deleteTargetName').textContent = acc.managerName || acc.email;
  document.getElementById('deleteConfirmInput').value = '';
  openModal('modalDelete');
}

/* ════════════════════════════
   판매자 등록 현황
   ════════════════════════════ */
const SELLER_APPROVAL_LABEL = { approved: '승인 완료', pending: '승인 대기중', rejected: '승인 반려' };
const SELLER_APPROVAL_ICON  = { approved: 'fa-check-circle', pending: 'fa-clock', rejected: 'fa-times-circle' };

function renderSellerStatus() {
  const panel   = document.getElementById('sellerStatusPanel');
  if (!panel) return;

  const sellers = CHILD_ACCOUNTS.filter(a => a.seller);

  if (!sellers.length) {
    panel.innerHTML = `
      <div class="ra-seller-empty">
        <i class="fas fa-store-slash"></i>
        <p>판매자 권한이 부여된 자식 계정이 없습니다.</p>
      </div>`;
    return;
  }

  const cnt = { approved: 0, pending: 0, rejected: 0, none: 0 };
  sellers.forEach(s => {
//    const ap = s.sellerGrade?.id > 1 ? 'approved' : 'none';
    const ap = 'approved';
    cnt[ap]++;
  });

  const kpiHtml = `
    <div class="ra-seller-kpi">
      <div class="ra-seller-kpi-card ra-seller-kpi-card--green">
        <i class="fas fa-check-circle"></i>
        <div><p class="ra-seller-kpi-label">승인 완료</p><p class="ra-seller-kpi-value">${cnt.approved}</p></div>
      </div>
      <div class="ra-seller-kpi-card ra-seller-kpi-card--orange">
        <i class="fas fa-clock"></i>
        <div><p class="ra-seller-kpi-label">승인 대기중</p><p class="ra-seller-kpi-value">${cnt.pending}</p></div>
      </div>
      <div class="ra-seller-kpi-card ra-seller-kpi-card--red">
        <i class="fas fa-times-circle"></i>
        <div><p class="ra-seller-kpi-label">승인 반려</p><p class="ra-seller-kpi-value">${cnt.rejected}</p></div>
      </div>
      <div class="ra-seller-kpi-card ra-seller-kpi-card--gray">
        <i class="fas fa-user-slash"></i>
        <div><p class="ra-seller-kpi-label">미등록</p><p class="ra-seller-kpi-value">${cnt.none}</p></div>
      </div>
    </div>`;

  const rowsHtml = sellers.map(s => {
//    const ap    = s.sellerGrade?.id > 1 ? 'approved' : 'none';
    const ap    = 'approved';
    const label = ap === 'none' ? '미등록' : SELLER_APPROVAL_LABEL[ap];
    const icon  = ap === 'none' ? 'fa-minus-circle' : SELLER_APPROVAL_ICON[ap];
    const statusInfo = STATUS_LABEL[s.status] || { text: s.status, dotClass: '' };
    const initial = (s.managerName || s.email || '?').charAt(0);
    return `
      <tr>
        <td>
          <div style="display:flex;align-items:center;gap:10px;">
            <div class="ra-card-avatar ra-card-avatar--seller" style="width:32px;height:32px;font-size:13px;">${esc(initial)}</div>
            <div>
              <p style="font-weight:700;font-size:14px;color:var(--p-ink);">${esc(s.managerName || '-')}</p>
              <p style="font-size:12px;color:var(--p-sub);">${esc(s.email)}</p>
            </div>
          </div>
        </td>
        <td>
          <span class="ra-status-dot ${statusInfo.dotClass}" style="display:inline-block;margin-right:4px;"></span>
          ${statusInfo.text}
        </td>
        <td>
          <span class="ra-seller-approval ra-seller-approval--${ap}">
            <i class="fas ${icon}"></i> ${label}
          </span>
        </td>
        <td style="font-size:12px;color:var(--p-muted);">${esc(s.created ? s.created.slice(0, 10) : '-')}</td>
      </tr>`;
  }).join('');

  panel.innerHTML = kpiHtml + `
    <div class="data-table-wrap" style="margin-top:12px;">
      <table class="data-table">
        <thead><tr><th>계정</th><th>계정 상태</th><th>판매자 등록 상태</th><th>등록일</th></tr></thead>
        <tbody>${rowsHtml}</tbody>
      </table>
    </div>`;
}

/* ════════════════════════════
   이력 로드 (API 조회 전용)
   ════════════════════════════ */
async function loadLogs() {
  try {

    const res = await axios.get('/api/member/child/logs');
    renderLogTable(res.data?.data || []);
  } catch(e) {
    // API 미연결 상태에서는 빈 상태 표시
    renderLogTable([]);
  }
}

function getTargetLabel(target) {
  return TARGET_LABEL[target] || target || '-';
}

function getProposeLabel(propose){
    return PROPOSE_LABEL[propose] || propose || '-';
}

function renderLogTable(logs) {
  const tbody = document.getElementById('logTbody');
  const allTbody = document.getElementById('logAllTbody');

  const emptyRow = `
    <tr>
      <td colspan="5" style="text-align:center;padding:24px;color:var(--p-muted);">이력이 없습니다.</td>
    </tr>
  `;

  // logRow를 두 번 map하면 console.log도 2배로 찍히므로 rows를 먼저 한 번만 생성
  const allRowsHtml = logs.map(logRow);
  const previewRows = allRowsHtml.slice(0, 5).join('');
  const allRows     = allRowsHtml.join('');

  if (tbody) {
    tbody.innerHTML = logs.length ? previewRows : emptyRow;
  }

  if (allTbody) {
    allTbody.innerHTML = logs.length ? allRows : emptyRow;
  }
}

function logRow(l) {
  return `
    <tr>
      <td style="font-size:12px;color:var(--p-muted);">
        ${esc(formatDateTime(l.created))}
      </td>
      <td class="log-col--target">
        <span class="badge badge--gray">
          ${esc(getTargetLabel(l.target))}
        </span>
      </td>
      <td style="font-size:13px;">
        ${esc(l.memberEmail || '-')}
      </td>
      <td style="font-size:13px;color:var(--p-sub);">
        ${esc(buildLogDetail(l))}
      </td>
      <td style="font-size:13px;color:var(--p-sub);">
        ${esc(l.description || '-')}
      </td>
      <td style="font-size:13px;" class="log-col--target">
        ${esc(getProposeLabel(l.propose))}
      </td>
    </tr>
  `;
}

function buildLogDetail(l) {
  const parts = [];

  if (l.beforeValue != null && l.beforeValue !== '') {
    parts.push(`변경 전: ${l.beforeValue}`);
  }

  if (l.afterValue != null && l.afterValue !== '') {
    parts.push(`변경 후: ${l.afterValue}`);
  }

  return parts.length ? parts.join(' / ') : '-';
}

function formatDateTime(value) {
  if (!value) return '-';

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;

  const yyyy = date.getFullYear();
  const mm = String(date.getMonth() + 1).padStart(2, '0');
  const dd = String(date.getDate()).padStart(2, '0');
  const hh = String(date.getHours()).padStart(2, '0');
  const mi = String(date.getMinutes()).padStart(2, '0');
  const ss = String(date.getSeconds()).padStart(2, '0');

  return `${yyyy}-${mm}-${dd} ${hh}:${mi}:${ss}`;
}

/* ════════════════════════════
   자식 계정 목록 재조회
   ════════════════════════════ */
let isLoading = true;
async function reloadChildAccounts() {
  isLoading = true;
  try {
    const res = await axios.get('/api/mypage/child');
    if (res.data?.data) {
      console.log("자식계정 목록: ", res.data.data);
      CHILD_ACCOUNTS.length = 0;
      CHILD_ACCOUNTS.push(...res.data.data);
    }
  } catch(e) {
    console.error('자식 계정 목록 조회 실패:', e);
  }
  finally{
    isLoading = false;
    renderSlots();
    renderSellerStatus();
    updateSlotInfo();
  }
}

/* ════════════════════════════
   이벤트 바인딩
   ════════════════════════════ */
function bindEvents() {
  /* 계정 추가 버튼 */
  document.getElementById('openCreateBtn')?.addEventListener('click', openCreateModal);
  document.getElementById('btn-check-id')?.addEventListener('click', handleCheckUserId);

  /* 이력 전체 보기 */
  document.getElementById('logAllBtn')?.addEventListener('click', () => openModal('modalLog'));

  /* 계정 생성 submit */
  document.getElementById('createSubmitBtn')?.addEventListener('click', async () => {
    const name  = document.getElementById('newName')?.value.trim();
    const email = document.getElementById('userId')?.value.trim();
    const pw    = document.getElementById('newPw')?.value;
    const pwConfirm    = document.getElementById('newPwConfirm')?.value;
    const phone = document.getElementById('newPhone')?.value.trim();
    const roles = getSelectedRolesFromSelector('createRoleSelector');
    const emailConfirmBtn = $id('btn-check-id');

    if (!name || !email || !pw || !pwConfirm || !phone) {
      showToast('이름, 이메일, 비밀번호, 휴대전화 번호는 필수입니다.', 'warn');
      return;
    }
    if(!userIdChecked || !emailConfirmBtn || emailConfirmBtn.disabled == false){
      showToast('이메일 중복확인을 받으십시오.', 'warn');
      return;
    }
    if (pw !== pwConfirm) {
      showToast('비밀번호를 올바르게 2번 입력하십시오.', 'warn');
      return;
    }
    if (CHILD_ACCOUNTS.length >= MAX_SLOTS) {
      showToast('최대 5개까지 생성 가능합니다.', 'warn');
      return;
    }
    if(!isValidEmail(email)){
      showToast('올바른 이메일 형식이 아닙니다.', 'warn');
      return;
    }

    const payload = {
      managerName: name,
      email,
      password: pw,
      passwordConfirm: pwConfirm,
      managerPhone: phone,
      buyer: roles.includes('buyer'),
      seller: roles.includes('seller'),
      parentsEmail: PARENT_INFO.email
    };
    // role이 없으면 권한 미부여 상태로 생성됨을 서버에 그대로 전달
    try {

      const res = await axios.post('/api/member/child', payload, {
        headers: { 'X-CSRF-TOKEN': csrfToken }
      });
      showToast(res.data?.message || '계정이 생성되었습니다.');
      showCreateSuccessModal({ name, email, roles });
      closeModal('modalCreate');
      await reloadChildAccounts();
      await loadLogs();
    } catch(e) {
      showToast(e.response?.data?.message || '계정 생성에 실패했습니다.', 'error');
    }
  });




  /* 상태·권한 저장 */
  document.getElementById('manageSaveBtn')?.addEventListener('click', async () => {
    const status = document.querySelector('input[name="manageStatus"]:checked')?.value;
    const roles = getSelectedRolesFromSelector('manageRoleSelector');

    if (!status) {
      showToast('계정 상태를 선택하세요.', 'warn');
      return;
    }

    const payload = {
      email: _manageTargetEmail,
      status: status === 'ACTIVE',
      buyer: roles.includes('buyer'),
      seller: roles.includes('seller'),
      parentsEmail: PARENT_INFO.email
    };

    try {

      const res = await axios.post('/api/member/child/manage', payload, {
        headers: { 'X-CSRF-TOKEN': csrfToken }
      });
      showToast(res.data?.message || '변경되었습니다.');
      closeModal('modalManage');
      await reloadChildAccounts();
      await loadLogs();
    } catch(e) {
      showToast(e.response?.data?.message || '변경에 실패했습니다.', 'error');
    }
  });

  /* 계정 삭제 확인 */
  document.getElementById('confirmDeleteBtn')?.addEventListener('click', async () => {
    const input = document.getElementById('deleteConfirmInput')?.value.trim();
    if (input !== _deleteTargetEmail) {
      showToast('이메일이 일치하지 않습니다.', 'warn');
      return;
    }
    try {

      const res = await axios.post('/api/member/child/delete',
        { email: _deleteTargetEmail, parentsEmail: PARENT_INFO.email },
        { headers: { 'X-CSRF-TOKEN': csrfToken } }
      );
      showToast(res.data?.message || '계정이 삭제되었습니다.', 'warn');
      closeModal('modalDelete');
      await reloadChildAccounts();
      await loadLogs();
    } catch(e) {
      showToast(e.response?.data?.message || '삭제에 실패했습니다.', 'error');
    }
  });
}

/* ════════════════════════════
   유틸
   ════════════════════════════ */
function esc(v) {
  return String(v ?? '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

/* ════════════════════════════
   초기화
   ════════════════════════════ */
async function init() {
  initCommon();
  renderParentInfo();
  bindEvents();

  await reloadChildAccounts()
  await loadLogs();
}

document.addEventListener('DOMContentLoaded', () => {
  init();
});