// settlement-detail.js
const table = document.getElementById('settlementItemTable');
const settlementId = table.dataset.settlementId;
const isProcessing = table.dataset.isProcessing === 'true';
let currentPage = 0;
const pageSize = 10;
const draftKey = `settlementDraft_${settlementId}`;

document.addEventListener('DOMContentLoaded', () => {
    fetchItems(0);
    fetchDisputes();

    const textarea = document.getElementById('disputeReason');
    if (textarea) {
        const saved = localStorage.getItem(draftKey);
        if (saved) {
            textarea.value = saved;
            document.getElementById('reasonLength').textContent = saved.length;
        }
        textarea.addEventListener('input', () => {
            document.getElementById('reasonLength').textContent = textarea.value.length;
            localStorage.setItem(draftKey, textarea.value);
        });
    }
});

/* ══════════════════════════════════════════
   주문 내역
   ══════════════════════════════════════════ */
function fetchItems(page) {
    currentPage = page;

    const productName   = document.getElementById('filterProductName')?.value ?? '';
    const confirmedFrom = document.getElementById('filterConfirmedFrom')?.value ?? '';
    const confirmedTo   = document.getElementById('filterConfirmedTo')?.value ?? '';
    const refundedEl    = document.querySelector('input[name="filterRefunded"]:checked');
    const refunded      = refundedEl ? refundedEl.value : '';

    const params = new URLSearchParams({ page, size: pageSize });
    if (productName)     params.append('productName', productName);
    if (confirmedFrom)   params.append('confirmedFrom', confirmedFrom);
    if (confirmedTo)     params.append('confirmedTo', confirmedTo);
    if (refunded !== '') params.append('refunded', refunded);

    fetch(`/mypage/settlement/${settlementId}/items?${params}`)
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
                <td>${item.productDisplayName ?? '-'}</td>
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
function openDisputeModal() {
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

    document.getElementById('disputeModal').classList.add('is-open');
    document.getElementById('disputeBackdrop').classList.add('is-open');
}

function closeDisputeModal() {
    document.getElementById('disputeModal').classList.remove('is-open');
    document.getElementById('disputeBackdrop').classList.remove('is-open');
}

function submitDispute() {
    const reason = document.getElementById('disputeReason').value.trim();
    if (!reason) { showToast('이의신청 사유를 입력해 주세요.'); return; }
    if (reason.length < 10) { showToast('사유를 10자 이상 입력해 주세요.'); return; }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    fetch(`/mypage/settlement/${settlementId}/dispute`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
            [csrfHeader]: csrfToken
        },
        body: new URLSearchParams({ reason })
    })
        .then(res => res.json())
        .then(res => {
            if (res.success) localStorage.removeItem(draftKey);
            closeDisputeModal();
            showToast(res.message);
            if (res.success) setTimeout(() => location.reload(), 1500);
        })
        .catch(() => showToast('이의신청 중 오류가 발생했습니다.'));
}

/* ══════════════════════════════════════════
   이의신청 내역
   ══════════════════════════════════════════ */
function fetchDisputes() {
    fetch(`/mypage/settlement/${settlementId}/disputes`)
        .then(res => res.json())
        .then(res => {
            if (!res.success || !res.data.length) return;
            renderDisputeTable(res.data);
            document.getElementById('disputeSection').style.display = 'block';
            document.getElementById('disputeCount').textContent = res.data.length;
        })
        .catch(() => {});
}

function renderDisputeTable(disputes) {
    const tbody = document.getElementById('disputeTableBody');
    tbody.innerHTML = disputes.map(d => `
        <tr>
            <td class="stl-dispute-reason">${d.disputeReason ?? '-'}</td>
            <td>${renderDisputeBadge(d.disputeStatus)}</td>
            <td>${d.createdAt ? d.createdAt.substring(0, 10) : '-'}</td>
            <td>${d.adminMemo
        ? `<span style="font-size:12px; color:var(--p-sub, #64748b);">
                       <i class="fas fa-reply" style="margin-right:4px;"></i>${d.adminMemo}
                   </span>`
        : `<span style="color:var(--p-muted, #94a3b8);">—</span>`}
            </td>
        </tr>
    `).join('');
}

function renderDisputeBadge(status) {
    const map = {
        REQUESTED: ['stl-status stl-disputed',   '신청됨'],
        REVIEWING: ['stl-status stl-processing', '검토중'],
        APPLIED:   ['stl-status stl-completed',  '적용됨'],
        REJECTED:  ['stl-status stl-pending',    '거절됨'],
    };
    const [cls, label] = map[status] ?? ['stl-status', status];
    return `<span class="${cls}">${label}</span>`;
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