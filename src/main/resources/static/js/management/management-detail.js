/* management-detail.js — 회원 상세 페이지 (제재 해제 + 계정별 필터링) */

const CSRF_TOKEN  = document.querySelector('meta[name="_csrf"]')?.content;
const CSRF_HEADER = document.querySelector('meta[name="_csrf_header"]')?.content;

function defaultHeaders(extra = {}) {
    const h = { 'Content-Type': 'application/json', ...extra };
    if (CSRF_TOKEN && CSRF_HEADER) h[CSRF_HEADER] = CSRF_TOKEN;
    return h;
}

// ════════════════════════════════════════════════════════════════════
// 토스트
// ════════════════════════════════════════════════════════════════════
function showToast(msg, type = 'success') {
    const t = document.getElementById('detailToast');
    const m = document.getElementById('detailToastMsg');
    if (!t || !m) return;
    m.textContent = msg;
    t.classList.toggle('error', type === 'error');
    t.classList.add('is-show');
    setTimeout(() => t.classList.remove('is-show'), 2200);
}

// ════════════════════════════════════════════════════════════════════
// 제재 이력 필터링 (계정별)
// ════════════════════════════════════════════════════════════════════
function filterSanctionByMember() {
    const selectedId = document.getElementById('sanctionMemberFilter').value;

    // 1) 이력 리스트 필터링
    const items = document.querySelectorAll('#sanctionHistoryList .history-item');
    let visibleCount = 0;

    items.forEach(item => {
        const memberId = item.dataset.memberId;
        const show = !selectedId || memberId === selectedId;
        item.style.display = show ? '' : 'none';
        if (show) visibleCount++;
    });

    const label = document.getElementById('sanctionCountLabel');
    if (label) label.textContent = visibleCount + '건';

    // 2) 제재 현황 카운트 업데이트
    updateSanctionStats(selectedId);
}

// ════════════════════════════════════════════════════════════════════
// 제재 현황 카운트 업데이트
// ════════════════════════════════════════════════════════════════════
function updateSanctionStats(memberId) {
    const data = window.SANCTION_COUNT_BY_MEMBER || {};

    let warning = 0, suspend = 0, buyerF = 0, sellerF = 0;

    if (memberId) {
        // 특정 계정
        const c = data[memberId] || {};
        warning = c.warningCount ?? 0;
        suspend = c.suspendDays ?? 0;
        buyerF  = c.buyerFault ?? 0;
        sellerF = c.sellerFault ?? 0;
    } else {
        // 전체 합산
        Object.values(data).forEach(c => {
            warning += c.warningCount ?? 0;
            suspend += c.suspendDays ?? 0;
            buyerF  += c.buyerFault ?? 0;
            sellerF += c.sellerFault ?? 0;
        });
    }

    setText('statWarning',     warning);
    setText('statSuspend',     suspend + '일');
    setText('statBuyerFault',  buyerF);
    setText('statSellerFault', sellerF);
}

function setText(id, value) {
    const el = document.getElementById(id);
    if (el) el.textContent = value;
}

// ════════════════════════════════════════════════════════════════════
// 제재 해제
// ════════════════════════════════════════════════════════════════════
function confirmRelease(btn) {
    const historyId  = btn.dataset.historyId;
    const memberName = btn.dataset.memberName ?? '회원';
    releaseSanction(historyId, memberName);
}

async function releaseSanction(historyId, memberName) {
    if (!confirm(`${memberName}님의 이 제재를 해제하시겠습니까?`)) return;

    try {
        const res = await fetch(`/admin/member/sanction/release/${historyId}`, {
            method: 'POST',
            headers: defaultHeaders(),
        });

        const data = await res.json().catch(() => ({}));

        if (!res.ok || data.success === false) {
            throw new Error(data.message || ('HTTP ' + res.status));
        }

        showToast(data.message || '제재가 해제되었습니다.');
        setTimeout(() => window.location.reload(), 600);
    } catch (e) {
        console.error(e);
        showToast('해제 실패: ' + e.message, 'error');
    }
}