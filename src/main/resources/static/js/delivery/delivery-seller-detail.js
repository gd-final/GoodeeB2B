/* delivery-seller-detail.js */

let selectedType = null;  // 선택된 운송장 등록 방식
let maxAmount = 0;

/* ── 등록 방식 선택 ── */
function selectType(type) {
    selectedType = type;
    document.getElementById('btnSelf').classList.toggle('is-active', type === 'SELF');
    document.getElementById('btnPlatform').classList.toggle('is-active', type === 'PLATFORM');

    const prepareBtn = document.getElementById('prepareBtn');
    if (prepareBtn) prepareBtn.disabled = false;
}

/* ── 상품 준비완료 (deliveryType 포함) ── */
async function prepareDelivery() {
    if (!selectedType) {
        showToast('운송장 등록 방식을 선택해주세요.', true);
        return;
    }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch(
            `/api/seller/delivery/${DELIVERY_ID}/prepare?deliveryType=${selectedType}`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken }
            });
        if (!res.ok) throw new Error(await res.text());
        showToast('상품 준비완료 처리되었습니다.');
        setTimeout(() => location.reload(), 1000);
    } catch (e) {
        showToast(e.message || '오류가 발생했습니다.', true);
    }
}

/* ── 우체국 운송장 유효성 검사 ── */
async function validatePostTracking(trackingNo) {
    const hint = document.getElementById('trackingHint');
    hint.textContent = '운송장 번호 확인 중...';
    hint.style.color = 'var(--p-muted)';

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch(
            `/api/seller/delivery/tracking/validate?rgist=${trackingNo}`, {
                headers: { [csrfHeader]: csrfToken }
            });
        if (res.ok) {
            hint.textContent = '✓ 유효한 운송장 번호입니다.';
            hint.style.color = 'var(--p-green)';
            return true;
        } else {
            const msg = await res.text();
            hint.textContent = '✗ ' + (msg || '유효하지 않은 운송장 번호입니다.');
            hint.style.color = '#e53e3e';
            return false;
        }
    } catch (e) {
        hint.textContent = '✗ 운송장 확인 중 오류가 발생했습니다.';
        hint.style.color = '#e53e3e';
        return false;
    }
}

/* ── 운송장 등록 (SELF) ── */
async function registerTracking() {
    const carrier  = document.getElementById('shipCarrier')?.value;
    const tracking = document.getElementById('shipTrackingNo')?.value?.trim();

    if (!carrier)  { showToast('택배사를 선택하세요.', true); return; }
    if (!tracking) { showToast('운송장 번호를 입력하세요.', true); return; }

    if (carrier === '우체국택배') {
        const valid = await validatePostTracking(tracking);
        if (!valid) return;
    } else {
        if (!/^\d{10,13}$/.test(tracking)) {
            const hint = document.getElementById('trackingHint');
            if (hint) {
                hint.textContent = '✗ 운송장 번호를 확인해주세요. (숫자 10~13자리)';
                hint.style.color = '#e53e3e';
            }
            showToast('운송장 번호를 확인해주세요.', true);
            return;
        }
    }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch('/api/seller/delivery/tracking', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken },
            body: JSON.stringify({ deliveryId: DELIVERY_ID, trackingNumber: tracking, carrier })
        });
        if (!res.ok) throw new Error(await res.text());
        showToast('출고 처리되었습니다.');
        setTimeout(() => location.reload(), 1000);
    } catch (e) {
        showToast(e.message || '오류가 발생했습니다.', true);
    }
}

/* ── 회수 운송장 등록 ── */
async function registerRefundTracking() {
    const refundId = document.getElementById('refundId')?.value;
    const carrier  = document.getElementById('refundCarrier')?.value;
    const tracking = document.getElementById('refundTrackingNo')?.value?.trim();

    if (!carrier)  { showToast('택배사를 선택하세요.', true); return; }
    if (!tracking) { showToast('회수 운송장 번호를 입력하세요.', true); return; }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch('/api/seller/delivery/refund/tracking', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken },
            body: JSON.stringify({ refundId, trackingNumber: tracking, carrier })
        });
        if (!res.ok) throw new Error(await res.text());
        showToast('회수 운송장이 등록되었습니다.');
        setTimeout(() => location.reload(), 1000);
    } catch (e) {
        showToast(e.message || '오류가 발생했습니다.', true);
    }
}

/* ── 반품 승인 모달 ── */
function openApproveModal(refundId, refundQty) {
    document.getElementById('approveRefundId').value = refundId;

    // 수량 표시
    document.getElementById('approveRefundQty').textContent = refundQty + '개';

    // 계산된 환불액 = 단가 × 반품수량
    const unitPrice  = Math.round(ITEM_TOTAL_PRICE / ITEM_QUANTITY);
    const calcAmount = unitPrice * refundQty;
    maxAmount = calcAmount;

    document.getElementById('approveCalcAmount').textContent =
        calcAmount.toLocaleString('ko-KR') + '원';

    // 자동 입력
    document.getElementById('refundAmount').value = calcAmount;
    document.getElementById('refundAmount').max = calcAmount;

    document.getElementById('modalApprove').classList.add('is-open');
}

function closeApproveModal() {
    document.getElementById('modalApprove').classList.remove('is-open');
    document.getElementById('refundAmount').value = '';
}

async function approveRefund() {
    const refundId     = document.getElementById('approveRefundId')?.value;
    const refundAmount = document.getElementById('refundAmount')?.value;

    if (!refundAmount || refundAmount < 0) {
        showToast('환불 금액을 입력하세요.', true);
        return;
    }

    if (refundAmount > maxAmount) {
        showToast('환불 금액은 계산된 금액을 초과할 수 없습니다.', true);
        return;
    }


    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch(
            `/api/seller/delivery/refund/${refundId}/approve?refundAmount=${refundAmount}`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken }
            });
        if (!res.ok) throw new Error(await res.text());
        closeApproveModal();
        showToast('반품 승인이 완료되었습니다.');
        setTimeout(() => location.reload(), 1000);
    } catch (e) {
        showToast(e.message || '오류가 발생했습니다.', true);
    }
}

/* ── 회수 운송장 추적 ── */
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

/* ── 반품 반려 모달 ── */
function openRejectModal(refundId) {
    document.getElementById('rejectRefundId').value = refundId;
    document.getElementById('rejectReason').value = '';
    document.getElementById('modalReject').classList.add('is-open');
}

function closeRejectModal() {
    document.getElementById('modalReject').classList.remove('is-open');
}

async function rejectRefund() {
    const refundId     = document.getElementById('rejectRefundId')?.value;
    const rejectReason = document.getElementById('rejectReason')?.value?.trim();

    if (!rejectReason) {
        showToast('반려 사유를 입력하세요.', true);
        return;
    }

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    try {
        const res = await fetch(
            `/api/seller/delivery/refund/${refundId}/reject?rejectReason=${encodeURIComponent(rejectReason)}`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken }
            });
        if (!res.ok) throw new Error(await res.text());
        closeRejectModal();
        showToast('반품 반려 처리되었습니다.');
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
        const res = await fetch(`/api/seller/delivery/${DELIVERY_ID}/tracking`);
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
    const input = document.getElementById('shipTrackingNo');
    const btn   = document.getElementById('shipBtn');
    const hint  = document.getElementById('trackingHint');

    if (input && btn) {
        input.addEventListener('input', () => {
            const val     = input.value.trim();
            const carrier = document.getElementById('shipCarrier')?.value;
            let ok;
            if (carrier === '우체국택배') {
                ok = val.length >= 8;
            } else {
                ok = /^\d{10,13}$/.test(val);
            }
            btn.disabled = !ok;
            if (hint && val.length > 0 && !ok) {
                hint.textContent = carrier === '우체국택배'
                    ? '운송장 번호는 8자리 이상 입력하세요.'
                    : '운송장 번호를 확인해주세요. (숫자 10~13자리)';
                hint.style.color = '#e53e3e';
            } else if (hint) {
                hint.textContent = '';
            }
        });

        const carrierSelect = document.getElementById('shipCarrier');
        if (carrierSelect) {
            carrierSelect.addEventListener('change', () => {
                input.dispatchEvent(new Event('input'));
                if (hint) hint.textContent = '';
            });
        }
    }

    if (typeof TRACKING_NO !== 'undefined' && TRACKING_NO) {
        loadTracking();
    }

    const refundTrackingId = document.getElementById('refundTrackingId');
    if (refundTrackingId) {
        loadRefundTracking();
    }
});