/* delivery-buyer-detail.js */

/* ── 모달 ── */
function openConfirmModal()  { document.getElementById('modalConfirm').classList.add('is-open'); }
function closeConfirmModal() { document.getElementById('modalConfirm').classList.remove('is-open'); }
function openReturnModal()   { document.getElementById('modalReturn').classList.add('is-open'); }
function closeReturnModal()  {
    document.getElementById('modalReturn').classList.remove('is-open');
    // 모달 닫을 때 초기화
    document.querySelector('input[name="returnType"][value="FULL"]').checked = true;
    document.getElementById('partialQtyField').style.display = 'none';
    document.getElementById('returnQuantity').value = '';
    document.getElementById('refundAmountDisplay').textContent =
        ITEM_TOTAL_PRICE.toLocaleString('ko-KR') + '원';
}

/* ── 구매 확정 ── */
async function confirmPurchase() {
    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch(`/api/delivery/${DELIVERY_ID}/confirm`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken }
        });
        if (!res.ok) throw new Error(await res.text());
        closeConfirmModal();
        showToast('구매 확정이 완료되었습니다.');
        setTimeout(() => location.reload(), 1000);
    } catch (e) {
        showToast(e.message || '오류가 발생했습니다.', true);
    }
}

/* ── 반품 유형 변경 ── */
function onReturnTypeChange(radio) {
    const partialField = document.getElementById('partialQtyField');
    if (radio.value === 'PARTIAL') {
        partialField.style.display = 'block';
        document.getElementById('returnQuantity').value = '';
        document.getElementById('refundAmountDisplay').textContent = '-';
    } else {
        partialField.style.display = 'none';
        document.getElementById('refundAmountDisplay').textContent =
            ITEM_TOTAL_PRICE.toLocaleString('ko-KR') + '원';
    }
}

/* ── 부분 반품 금액 계산 ── */
function updateRefundAmount() {
    const qty     = parseInt(document.getElementById('returnQuantity')?.value) || 0;
    const display = document.getElementById('refundAmountDisplay');
    if (!display) return;

    if (qty <= 0 || qty > ITEM_QUANTITY) {
        display.textContent = '-';
        return;
    }
    const unitPrice   = Math.round(ITEM_TOTAL_PRICE / ITEM_QUANTITY);
    const refundTotal = unitPrice * qty;
    display.textContent = refundTotal.toLocaleString('ko-KR') + '원';
}

/* ── 반품 신청 ── */
async function submitReturn() {
    const reason = document.getElementById('returnReason').value;
    const memo   = document.getElementById('returnMemo').value?.trim();
    const type   = document.querySelector('input[name="returnType"]:checked')?.value;

    if (!reason) {
        showToast('반품 사유를 선택하세요.', true);
        return;
    }

    let refundQty = ITEM_QUANTITY; // 전체 반품
    if (type === 'PARTIAL') {
        refundQty = parseInt(document.getElementById('returnQuantity')?.value);
        if (!refundQty || refundQty <= 0 || refundQty > ITEM_QUANTITY) {
            showToast('올바른 반품 수량을 입력하세요.', true);
            return;
        }
    }

    if (!DELIVERY_ITEM_ID) {
        showToast('배송 항목 정보를 찾을 수 없습니다.', true);
        return;
    }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
    const fullReason = memo ? `${reason} - ${memo}` : reason;

    try {
        const res = await fetch('/api/refund', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken },
            body: JSON.stringify({
                deliveryId:     DELIVERY_ID,
                deliveryItemId: DELIVERY_ITEM_ID,
                deliveryType:   DELIVERY_TYPE,
                reason:         fullReason,
                refundQuantity: refundQty
            })
        });
        if (!res.ok) throw new Error(await res.text());
        closeReturnModal();
        showToast('반품 신청이 접수되었습니다.');
        setTimeout(() => location.reload(), 1000);
    } catch (e) {
        showToast(e.message || '오류가 발생했습니다.', true);
    }
}


/* ── 배송 추적 ── */
async function loadTracking() {
    if (!TRACKING_NO) return;
    const wrap = document.getElementById('trackingTimeline');
    if (!wrap) return;

    try {
        const res  = await fetch(`/api/delivery/${DELIVERY_ID}`);
        if (!res.ok) throw new Error();
        const data = await res.json();

        const histories = data.histories || [];
        if (histories.length === 0) {
            wrap.innerHTML = emptyTrackingHtml();
            return;
        }

        wrap.innerHTML = histories.map((h, i) => `
            <div class="tracking-event ${i === 0 ? 'is-current' : ''}">
                <div class="tracking-event__dot"></div>
                <div class="tracking-event__body">
                    <p class="tracking-event__time">${h.created ?? '-'}</p>
                    <p class="tracking-event__desc">${h.location ?? '-'}</p>
                </div>
            </div>
        `).join('');

    } catch {
        wrap.innerHTML = errorTrackingHtml();
    }
}

/* ── 회수 추적 ── */
async function loadRefundTracking() {
    const refundIdEl = document.getElementById('refundTrackingId');
    if (!refundIdEl) return;
    const refundId = refundIdEl.value;
    const wrap = document.getElementById('refundTrackingTimeline');
    if (!wrap) return;

    try {
        const res = await fetch(`/api/refund/${refundId}/tracking`);
        if (!res.ok) throw new Error();
        const list = await res.json();

        if (list.length === 0) { wrap.innerHTML = emptyTrackingHtml(); return; }

        const sorted = list.slice().reverse();
        wrap.innerHTML = sorted.map((h, i) => `
            <div class="tracking-event ${i === 0 ? 'is-current' : ''}">
                <div class="tracking-event__dot"></div>
                <div class="tracking-event__body">
                    <p class="tracking-event__time">${h.date} ${h.time}</p>
                    <p class="tracking-event__desc">${h.status?.trim() ?? '-'} · ${h.location ?? '-'}</p>
                </div>
            </div>
        `).join('');
    } catch {
        wrap.innerHTML = errorTrackingHtml();
    }
}


/* ── 토스트 ── */
function showToast(msg, isError = false) {
    const toast  = document.getElementById('listToast');
    const msgEl  = document.getElementById('listToastMsg');
    const iconEl = toast?.querySelector('i');
    if (!toast || !msgEl) return;
    msgEl.textContent = msg;
    if (iconEl) iconEl.className = isError ? 'fas fa-exclamation-circle' : 'fas fa-check-circle';
    toast.classList.add('is-show');
    setTimeout(() => toast.classList.remove('is-show'), 3000);
}

/* ── 공통 HTML 헬퍼 ── */
function emptyTrackingHtml() {
    return `<div class="tracking-event">
        <div class="tracking-event__dot"></div>
        <div class="tracking-event__body">
            <p class="tracking-event__desc">배송 추적 정보가 없습니다.</p>
        </div>
    </div>`;
}

function errorTrackingHtml() {
    return `<div class="tracking-event">
        <div class="tracking-event__dot"></div>
        <div class="tracking-event__body">
            <p class="tracking-event__desc">추적 정보를 불러올 수 없습니다.</p>
        </div>
    </div>`;
}

/* ── 초기화 ── */
document.addEventListener('DOMContentLoaded', () => {
    if (typeof TRACKING_NO !== 'undefined' && TRACKING_NO) {
        loadTracking();
    }

    // 회수 추적
    if (document.getElementById('refundTrackingId')) {
        loadRefundTracking();
    }
});