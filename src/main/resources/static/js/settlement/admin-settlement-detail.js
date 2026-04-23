// admin-settlement-detail.js
const table = document.getElementById('settlementItemTable');
const parentSellerId = table.dataset.parentSellerId;
const yearMonth = table.dataset.yearMonth;
let currentPage = 0;
const pageSize = 10;
let currentDisputeId = null;
let currentSettlementId = null;

document.addEventListener('DOMContentLoaded', () => {
    fetchItems(0);
});

/* ══════════════════════════════════════════
   주문 내역
   ══════════════════════════════════════════ */
function fetchItems(page) {
    currentPage = page;

    const sellerId      = document.getElementById('filterSellerId')?.value ?? '';
    const productName   = document.getElementById('filterProductName')?.value ?? '';
    const confirmedFrom = document.getElementById('filterConfirmedFrom')?.value ?? '';
    const confirmedTo   = document.getElementById('filterConfirmedTo')?.value ?? '';
    const refundedEl    = document.querySelector('input[name="filterRefunded"]:checked');
    const refunded      = refundedEl ? refundedEl.value : '';

    const params = new URLSearchParams({ page, size: pageSize, yearMonth });
    if (sellerId)        params.append('sellerId', sellerId);
    if (productName)     params.append('productName', productName);
    if (confirmedFrom)   params.append('confirmedFrom', confirmedFrom);
    if (confirmedTo)     params.append('confirmedTo', confirmedTo);
    if (refunded !== '') params.append('refunded', refunded);

    fetch(`/admin/settlement/${parentSellerId}/items?${params}`)
        .then(res => res.json())
        .then(res => {
            if (!res.success) { showToast(res.message || '조회 실패'); return; }
            renderTable(res.data.content);
            renderPagination(res.data);
            document.getElementById('itemCount').textContent = res.data.totalElements;
        })
        .catch(() => showToast('주문 내역 조회 중 오류가 발생했습니다.'));
}

function resetFilter() {
    document.getElementById('filterSellerId').value = '';
    document.getElementById('filterProductName').value = '';
    document.getElementById('filterConfirmedFrom').value = '';
    document.getElementById('filterConfirmedTo').value = '';
    document.querySelector('input[name="filterRefunded"][value=""]').checked = true;
    fetchItems(0);
}

function renderTable(items) {
    const tbody = document.getElementById('itemTableBody');
    if (!items || items.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="empty-row">주문 내역이 없습니다.</td></tr>`;
        return;
    }
    tbody.innerHTML = items.map(item => {
        const refundCell = item.refunded
            ? `<span class="stl-status stl-disputed">환불 ${Number(item.refundAmount).toLocaleString()}원</span>`
            : `<span style="color:var(--p-muted, #94a3b8);">—</span>`;
        return `
            <tr>
                <td>${item.ordermentId ?? '-'}</td>
                <td>${item.productDisplayName ?? item.productName ?? '-'}</td>
                <td>${Number(item.totalSaleAmount).toLocaleString()}원</td>
                <td>${item.createdAt ? item.createdAt.substring(0, 10) : '-'}</td>
                <td>${refundCell}</td>
            </tr>
        `;
    }).join('');
}

function renderPagination(pageData) {
    const wrap = document.getElementById('itemPagination');
    if (pageData.totalPages <= 1) { wrap.innerHTML = ''; return; }

    const current = pageData.number;
    const total = pageData.totalPages;
    const blockStart = Math.floor(current / 5) * 5;
    const blockEnd = Math.min(blockStart + 4, total - 1);

    let html = '<nav><ul class="pagination">';
    html += `<li class="page-item ${current === 0 ? 'disabled' : ''}">
        <a class="page-link" href="#" onclick="event.preventDefault(); fetchItems(${current - 1})">&laquo;</a>
    </li>`;
    for (let i = blockStart; i <= blockEnd; i++) {
        html += `<li class="page-item ${i === current ? 'active' : ''}">
            <a class="page-link" href="#" onclick="event.preventDefault(); fetchItems(${i})">${i + 1}</a>
        </li>`;
    }
    html += `<li class="page-item ${current === total - 1 ? 'disabled' : ''}">
        <a class="page-link" href="#" onclick="event.preventDefault(); fetchItems(${current + 1})">&raquo;</a>
    </li>`;
    html += '</ul></nav>';
    wrap.innerHTML = html;
}

/* ══════════════════════════════════════════
   이의신청 처리 모달
   ══════════════════════════════════════════ */
function openDisputeModal(settlementId) {
    currentSettlementId = settlementId;

    fetch(`/admin/settlement/api/dispute/${settlementId}`)
        .then(res => res.json())
        .then(res => {
            if (!res.success || !res.data || res.data.length === 0) {
                showToast('이의신청 정보를 불러올 수 없습니다.');
                return;
            }

            const disputes = res.data;
            const d = disputes[0]; // 최신 1건
            currentDisputeId = d.disputeId;

            // REQUESTED면 모달 열자마자 REVIEWING으로 전환
            if (d.disputeStatus === 'REQUESTED') {
                const csrf = getCsrf();
                fetch(`/admin/settlement/api/dispute/${d.disputeId}/review`, {
                    method: 'PATCH',
                    headers: { [csrf.header]: csrf.token }
                });
                d.disputeStatus = 'REVIEWING';
            }

            const statusMap = {
                REQUESTED: ['stl-status stl-disputed',   '신청됨'],
                REVIEWING: ['stl-status stl-processing', '검토중'],
                APPLIED:   ['stl-status stl-completed',  '적용됨'],
                REJECTED:  ['stl-status stl-pending',    '거절됨'],
            };
            const [cls, label] = statusMap[d.disputeStatus] ?? ['stl-status', d.disputeStatus];
            const statusEl = document.getElementById('modalDisputeStatus');
            statusEl.className = cls;
            statusEl.textContent = label;

            document.getElementById('modalDisputeReason').textContent = d.disputeReason ?? '—';
            document.getElementById('modalDisputeDate').textContent =
                d.createdAt ? d.createdAt.substring(0, 10) : '—';

            // 폼/버튼 초기화
            document.getElementById('approveForm').style.display = 'none';
            document.getElementById('rejectForm').style.display = 'none';
            document.getElementById('resolvedInfo').style.display = 'none';
            document.getElementById('adjustmentAmount').value = '';
            document.getElementById('adjustmentMemo').value = '';
            document.getElementById('rejectReason').value = '';
            document.getElementById('btnReject').style.display = 'none';
            document.getElementById('btnApprove').style.display = 'none';
            document.getElementById('btnRejectConfirm').style.display = 'none';

            if (d.disputeStatus === 'REVIEWING') {
                document.getElementById('approveForm').style.display = 'block';
                document.getElementById('btnReject').style.display = 'inline-flex';
                document.getElementById('btnApprove').style.display = 'inline-flex';
            } else {
                document.getElementById('resolvedInfo').style.display = 'block';
                document.getElementById('modalAdminMemo').textContent = d.adminMemo ?? '—';
                document.getElementById('modalResolvedAt').textContent =
                    d.resolvedAt ? d.resolvedAt.substring(0, 16).replace('T', ' ') : '—';
            }

            // 이전 내역 렌더링 (2건 이상일 때만)
            const historyWrap = document.getElementById('disputeHistory');
            const historyToggle = document.getElementById('disputeHistoryToggle');
            const historyList = document.getElementById('disputeHistoryList');

            if (disputes.length > 1) {
                historyToggle.style.display = 'flex';
                historyToggle.textContent = `▼ 이전 처리 내역 ${disputes.length - 1}건 보기`;
                historyToggle.dataset.open = 'false';

                historyList.innerHTML = disputes.slice(1).map(h => {
                    const [hCls, hLabel] = statusMap[h.disputeStatus] ?? ['stl-status', h.disputeStatus];
                    return `
                    <div style="padding:10px 0; border-bottom:0.5px solid var(--p-border, #e2e8f0);">
                        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:4px;">
                            <span style="font-size:11px; color:var(--p-muted, #94a3b8);">
                                ${h.createdAt ? h.createdAt.substring(0, 10) : '—'}
                            </span>
                            <span class="${hCls}">${hLabel}</span>
                        </div>
                        <p style="font-size:12px; color:var(--p-text, #1e293b); margin:0 0 4px;">${h.disputeReason ?? '—'}</p>
                        ${h.adminMemo ? `<p style="font-size:11px; color:var(--p-sub, #64748b); margin:0;">
                            <i class="fas fa-reply" style="margin-right:4px;"></i>${h.adminMemo}
                        </p>` : ''}
                    </div>`;
                }).join('');
            } else {
                historyToggle.style.display = 'none';
                historyList.style.display = 'none';
            }

            document.getElementById('disputeModal').classList.add('is-open');
            document.getElementById('disputeBackdrop').classList.add('is-open');
        })
        .catch(() => showToast('이의신청 정보 조회 중 오류가 발생했습니다.'));
}

function toggleDisputeHistory() {
    const toggle = document.getElementById('disputeHistoryToggle');
    const list   = document.getElementById('disputeHistoryList');
    const isOpen = toggle.dataset.open === 'true';

    if (isOpen) {
        list.style.display = 'none';
        toggle.dataset.open = 'false';
        toggle.textContent = toggle.textContent.replace('▲', '▼');
    } else {
        list.style.display = 'block';
        toggle.dataset.open = 'true';
        toggle.textContent = toggle.textContent.replace('▼', '▲');
    }
}

function closeDisputeModal() {
    document.getElementById('disputeModal').classList.remove('is-open');
    document.getElementById('disputeBackdrop').classList.remove('is-open');
    currentDisputeId = null;
    currentSettlementId = null;
}

function showRejectForm() {
    document.getElementById('approveForm').style.display = 'none';
    document.getElementById('rejectForm').style.display = 'block';
    document.getElementById('btnReject').style.display = 'none';
    document.getElementById('btnApprove').style.display = 'none';
    document.getElementById('btnRejectConfirm').style.display = 'inline-flex';
}

function submitApprove() {
    const amount = document.getElementById('adjustmentAmount').value.trim();
    const memo   = document.getElementById('adjustmentMemo').value.trim();
    if (!amount) { showToast('조정 금액을 입력해 주세요.'); return; }
    if (!memo)   { showToast('조정 사유를 입력해 주세요.'); return; }

    // 음수 조정금액이 합산 정산금보다 클 경우 차단
    const adjustNum = Number(amount);
    if (adjustNum < 0) {
        const settlementAmount = Number(table.dataset.settlementAmount ?? 0);
        if (Math.abs(adjustNum) > settlementAmount) {
            showToast('조정 금액이 합산 정산금보다 클 수 없습니다.');
            return;
        }
    }

    const csrf = getCsrf();
    fetch('/admin/settlement/api/dispute/approve', {
        method: 'PATCH',
        headers: {
            'Content-Type': 'application/json',
            [csrf.header]: csrf.token
        },
        body: JSON.stringify({
            disputeId: currentDisputeId,
            settlementId: currentSettlementId,
            adjustmentAmount: Number(amount),
            adjustmentMemo: memo
        })
    })
        .then(res => res.json())
        .then(res => {
            showToast(res.message);
            if (res.success) { closeDisputeModal(); setTimeout(() => location.reload(), 1500); }
        })
        .catch(() => showToast('오류가 발생했습니다.'));
}

function submitReject() {
    const reason = document.getElementById('rejectReason').value.trim();
    if (!reason) { showToast('거절 사유를 입력해 주세요.'); return; }

    const csrf = getCsrf();
    fetch('/admin/settlement/api/dispute/reject', {
        method: 'PATCH',
        headers: {
            'Content-Type': 'application/json',
            [csrf.header]: csrf.token
        },
        body: JSON.stringify({
            disputeId: currentDisputeId,
            settlementId: currentSettlementId,
            rejectReason: reason
        })
    })
        .then(res => res.json())
        .then(res => {
            showToast(res.message);
            if (res.success) { closeDisputeModal(); setTimeout(() => location.reload(), 1500); }
        })
        .catch(() => showToast('오류가 발생했습니다.'));
}

function getCsrf() {
    return {
        token:  document.querySelector('meta[name="_csrf"]')?.content,
        header: document.querySelector('meta[name="_csrf_header"]')?.content
    };
}

/* ══════════════════════════════════════════
   토스트
   ══════════════════════════════════════════ */
function showToast(msg) {
    const toast = document.getElementById('detailToast');
    document.getElementById('detailToastMsg').textContent = msg;
    toast.classList.add('is-show');
    setTimeout(() => toast.classList.remove('is-show'), 3000);
}