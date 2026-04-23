// settlement-detail-parent.js
const table = document.getElementById('settlementItemTable');
const parentSellerId = table.dataset.parentSellerId;
const yearMonth = table.dataset.yearMonth;
let currentPage = 0;
const pageSize = 10;
let currentDisputeSettlementId = null;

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

    fetch(`/mypage/settlement/parent/items?${params}`)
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
   이의신청 모달
   ══════════════════════════════════════════ */
function openDisputeModal(settlementId) {
    currentDisputeSettlementId = settlementId;
    const draftKey = `settlementDraft_${settlementId}`;
    const textarea = document.getElementById('disputeReason');
    const draftNotice = document.getElementById('draftNotice');
    const saved = localStorage.getItem(draftKey);

    if (saved) {
        textarea.value = saved;
        document.getElementById('reasonLength').textContent = saved.length;
        draftNotice.style.display = 'block';
    } else {
        textarea.value = '';
        document.getElementById('reasonLength').textContent = '0';
        draftNotice.style.display = 'none';
    }

    // textarea input 이벤트
    textarea.oninput = () => {
        document.getElementById('reasonLength').textContent = textarea.value.length;
        localStorage.setItem(draftKey, textarea.value);
    };

    document.getElementById('disputeModal').classList.add('is-open');
    document.getElementById('disputeBackdrop').classList.add('is-open');
}

function closeDisputeModal() {
    document.getElementById('disputeModal').classList.remove('is-open');
    document.getElementById('disputeBackdrop').classList.remove('is-open');
    currentDisputeSettlementId = null;
}

function submitDispute() {
    const reason = document.getElementById('disputeReason').value.trim();
    if (!reason) { showToast('이의신청 사유를 입력해 주세요.'); return; }
    if (reason.length < 10) { showToast('사유를 10자 이상 입력해 주세요.'); return; }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    fetch(`/mypage/settlement/${currentDisputeSettlementId}/dispute`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
            [csrfHeader]: csrfToken
        },
        body: new URLSearchParams({ reason })
    })
        .then(res => res.json())
        .then(res => {
            if (res.success) localStorage.removeItem(`settlementDraft_${currentDisputeSettlementId}`);
            closeDisputeModal();
            showToast(res.message);
            if (res.success) setTimeout(() => location.reload(), 1500);
        })
        .catch(() => showToast('이의신청 중 오류가 발생했습니다.'));
}

/* ══════════════════════════════════════════
   이의신청 내역 모달
   ══════════════════════════════════════════ */
function openHistoryModal(settlementId) {
    fetch(`/mypage/settlement/${settlementId}/disputes`)
        .then(res => res.json())
        .then(res => {
            if (!res.success || !res.data.length) {
                showToast('이의신청 내역이 없습니다.');
                return;
            }
            const statusMap = {
                REQUESTED: ['stl-status stl-disputed',   '신청됨'],
                REVIEWING: ['stl-status stl-processing', '검토중'],
                APPLIED:   ['stl-status stl-completed',  '적용됨'],
                REJECTED:  ['stl-status stl-pending',    '거절됨'],
            };
            document.getElementById('historyList').innerHTML = res.data.map(d => {
                const [cls, label] = statusMap[d.disputeStatus] ?? ['stl-status', d.disputeStatus];
                return `
                <div style="padding:12px 0; border-bottom:0.5px solid var(--p-border, #e2e8f0);">
                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:6px;">
                        <span style="font-size:11px; color:var(--p-muted, #94a3b8);">
                            ${d.createdAt ? d.createdAt.substring(0, 10) : '—'}
                        </span>
                        <span class="${cls}">${label}</span>
                    </div>
                    <p style="font-size:13px; color:var(--p-text, #1e293b); margin:0 0 4px;">${d.disputeReason ?? '—'}</p>
                    ${d.adminMemo ? `<p style="font-size:12px; color:var(--p-sub, #64748b); margin:0;">
                        <i class="fas fa-reply" style="margin-right:4px;"></i>${d.adminMemo}
                    </p>` : ''}
                </div>`;
            }).join('');

            document.getElementById('historyModal').classList.add('is-open');
            document.getElementById('historyBackdrop').classList.add('is-open');
        })
        .catch(() => showToast('이의신청 내역 조회 중 오류가 발생했습니다.'));
}

function closeHistoryModal() {
    document.getElementById('historyModal').classList.remove('is-open');
    document.getElementById('historyBackdrop').classList.remove('is-open');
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