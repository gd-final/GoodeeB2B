'use strict';

/* ══════════════════════════════════════════
   유틸
   ══════════════════════════════════════════ */
function escHtml(str) {
    return String(str ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

function showToast(message, type = 'success') {
    const toast = document.createElement('div');
    toast.className = `flash-msg flash-msg--${type}`;
    toast.innerHTML = `
        <i class="fas ${type === 'success' ? 'fa-check-circle' : 'fa-exclamation-circle'}"></i>
        <span>${escHtml(message)}</span>
    `;
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 3000);
}

/* ══════════════════════════════════════════
   모달 (hidden 속성 방식)
   ══════════════════════════════════════════ */
function openModal(id)  { const el = document.getElementById(id); if (el) el.hidden = false; }
function closeModal(id) { const el = document.getElementById(id); if (el) el.hidden = true;  }

function bindModalClose() {
    document.querySelectorAll('.modal-backdrop').forEach((el) => {
        el.addEventListener('click', (e) => { if (e.target === el) el.hidden = true; });
    });
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            document.querySelectorAll('.modal-backdrop').forEach((m) => { m.hidden = true; });
        }
    });
}

/* ══════════════════════════════════════════
   라이트박스
   ══════════════════════════════════════════ */
function openLightbox(src) {
    document.getElementById('lightboxImg').src = src;
    document.getElementById('lightbox').hidden = false;
}
function closeLightbox() {
    document.getElementById('lightbox').hidden = true;
}

/* ══════════════════════════════════════════
   변경 이력 상세 모달
   ══════════════════════════════════════════ */
function openHistoryModal(idx) {
    const h = (window.PRODUCT_HISTORIES || [])[idx];
    if (!h) return;

    document.getElementById('hModalDate').textContent =
        h.created ? h.created.replace('T', ' ').substring(0, 19) : '-';
    document.getElementById('hModalBy').textContent = h.changedBy || '-';

    const reasonEl  = document.getElementById('hModalReason');
    const reasonTxt = document.getElementById('hModalReasonText');
    if (h.reason) {
        reasonTxt.textContent = h.reason;
        reasonEl.classList.add('is-show');
    } else {
        reasonEl.classList.remove('is-show');
    }

    const itemsEl = document.getElementById('hModalItems');
    if (!h.items || h.items.length === 0) {
        itemsEl.innerHTML = '<p style="color:var(--p-muted);font-size:13px;">변경 내용이 없습니다.</p>';
    } else {
        itemsEl.innerHTML = h.items.map((ch) => `
            <div class="history-detail-item">
                <div class="history-detail-col">${escHtml(ch.targetColumn ?? '-')}</div>
                <div class="history-detail-values">
                    <span class="history-detail-before">${escHtml(ch.valueBefore ?? '(없음)')}</span>
                    <i class="fas fa-arrow-right history-detail-arrow"></i>
                    <span class="history-detail-after">${escHtml(ch.valueAfter ?? '(없음)')}</span>
                </div>
            </div>
        `).join('');
    }

    openModal('historyModal');
}

/* ══════════════════════════════════════════
   옵션 그룹 렌더링
   ══════════════════════════════════════════ */
function renderOptions() {
    const container = document.getElementById('optionGroupContainer');
    const groups    = window.PRODUCT_OPTION_GROUPS || [];
    const options   = window.PRODUCT_OPTIONS || [];
    if (!container || groups.length === 0) return;

    // option_value id → value 맵
    const valueMap = {};
    groups.forEach(g => {
        g.values?.forEach(v => {
            valueMap[v.id] = { value: v.value, groupName: g.groupName };
        });
    });

    function combinationLabel(optionValueIds) {
        return (optionValueIds || [])
            .map(id => {
                const v = valueMap[id];
                return v ? `${escHtml(v.groupName)}: ${escHtml(v.value)}` : id;
            })
            .join(' / ');
    }

    // 그룹 렌더링 (읽기 전용)
    const groupHtml = groups.map(g => `
        <div class="option-group-box">
            <div class="option-group-box__title">
                <i class="fas fa-tag" style="margin-right:6px;"></i>
                ${escHtml(g.groupName)}
                ${g.isAvailable
        ? '<span style="color:var(--p-teal);font-size:12px;margin-left:8px;"><i class="fas fa-check"></i> 활성</span>'
        : '<span style="color:var(--p-muted);font-size:12px;margin-left:8px;"><i class="fas fa-times"></i> 비활성</span>'
    }
            </div>
            <div class="option-group-box__values">
                <table class="detail-table">
                    <thead>
                        <tr><th>옵션값</th><th>사용 여부</th></tr>
                    </thead>
                    <tbody>
                        ${(g.values || []).map(v => `
                            <tr>
                                <td>${escHtml(v.value)}</td>
                                <td>${v.isAvailable
        ? '<span style="color:var(--p-teal);font-weight:700;"><i class=\'fas fa-check\'></i> 사용</span>'
        : '<span style="color:var(--p-muted);"><i class=\'fas fa-times\'></i> 미사용</span>'
    }</td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            </div>
        </div>
    `).join('');

    // 조합 테이블 (읽기 전용)
    const combinationHtml = `
        <div class="option-group-box" style="margin-top:16px;">
            <div class="option-group-box__title">
                <i class="fas fa-layer-group" style="margin-right:6px;"></i> 옵션 조합
            </div>
            <div class="option-group-box__values">
                <table class="detail-table">
                    <thead>
                        <tr><th>조합</th><th>추가금액 (원)</th><th>사용 여부</th></tr>
                    </thead>
                    <tbody>
                        ${options.map(o => `
                            <tr>
                                <td>${combinationLabel(o.optionValueIds)}</td>
                                <td>${o.addPrice > 0
        ? '+' + Number(o.addPrice).toLocaleString('ko-KR') + ' 원'
        : '<span style="color:var(--p-muted)">-</span>'
    }</td>
                                <td>${o.isAvailable
        ? '<span style="color:var(--p-teal);font-weight:700;"><i class=\'fas fa-check\'></i> 사용</span>'
        : '<span style="color:var(--p-muted);"><i class=\'fas fa-times\'></i> 미사용</span>'
    }</td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            </div>
        </div>
    `;

    container.innerHTML = groupHtml + combinationHtml;
}

/* ══════════════════════════════════════════
   form submit 유틸
   ══════════════════════════════════════════ */
function makeForm(action, params) {
    const form = document.createElement('form');
    form.method = 'post';
    form.action = action;

    const csrf = document.createElement('input');
    csrf.type = 'hidden'; csrf.name = '_csrf'; csrf.value = csrfToken;
    form.appendChild(csrf);

    Object.entries(params).forEach(([key, value]) => {
        const input = document.createElement('input');
        input.type = 'hidden'; input.name = key; input.value = value;
        form.appendChild(input);
    });
    return form;
}

function requireReason(textareaId, alertMsg) {
    const reason = document.getElementById(textareaId)?.value?.trim();
    if (!reason) { window.alert(alertMsg); return null; }
    return reason;
}

/* ══════════════════════════════════════════
   초기화
   ══════════════════════════════════════════ */
document.addEventListener('DOMContentLoaded', () => {
    const productId = document.querySelector('.action-bar')?.dataset.productId;

    bindModalClose();
    renderOptions();

    // ── 승인 ──
    document.getElementById('approveBtn')?.addEventListener('click', () => {
        if (!window.confirm('이 상품을 승인하시겠습니까?')) return;
        const form = makeForm(`/admin/products/${productId}/approve`, {});
        document.body.appendChild(form); form.submit();
    });

    // ── 반려 확정 ──
    document.getElementById('rejectConfirmBtn')?.addEventListener('click', () => {
        const reason = requireReason('rejectReason', '반려 사유를 입력해주세요.');
        if (!reason) return;
        closeModal('rejectModal');
        const form = makeForm(`/admin/products/${productId}/reject`, { reason });
        document.body.appendChild(form); form.submit();
    });

    // ── 강제 중지 확정 ──
    document.getElementById('forceSuspendConfirmBtn')?.addEventListener('click', () => {
        const reason = requireReason('forceSuspendReason', '강제 중지 사유를 입력해주세요.');
        if (!reason) return;
        closeModal('forceSuspendModal');
        const form = makeForm(`/admin/products/${productId}/suspend`, { reason });
        document.body.appendChild(form); form.submit();
    });

    // ── 강제 중지 해제 ──
    document.getElementById('forceResumeBtn')?.addEventListener('click', () => {
        if (!window.confirm('강제 중지를 해제하고 승인 상태로 변경하시겠습니까?')) return;
        const form = makeForm(`/admin/products/${productId}/resume`, {});
        document.body.appendChild(form); form.submit();
    });

    // ── 삭제 확정 ──
    document.getElementById('forceDeleteConfirmBtn')?.addEventListener('click', () => {
        const reason = requireReason('forceDeleteReason', '삭제 사유를 입력해주세요.');
        if (!reason) return;
        if (!window.confirm('정말 삭제하시겠습니까? 이 작업은 되돌릴 수 없습니다.')) return;
        closeModal('forceDeleteModal');
        const form = makeForm(`/admin/products/${productId}/delete`, { reason });
        document.body.appendChild(form); form.submit();
    });
});