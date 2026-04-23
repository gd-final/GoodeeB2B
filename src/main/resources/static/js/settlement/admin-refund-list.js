// admin-refund-list.js

let currentRefundState = '';

document.addEventListener('DOMContentLoaded', () => {
    const params = new URLSearchParams(window.location.search);
    currentRefundState = params.get('refundState') || '';

    // 검색어 엔터키
    document.getElementById('searchKeyword')?.addEventListener('keydown', e => {
        if (e.key === 'Enter') fetchFilter(0);
    });

    // URL 파라미터 → 토스트
    const msg   = params.get('msg');
    const error = params.get('error');
    if (msg)   showToast(decodeURIComponent(msg), false);
    if (error) showToast(decodeURIComponent(error), true);
    if (msg || error) {
        params.delete('msg');
        params.delete('error');
        const newUrl = params.toString()
            ? `${window.location.pathname}?${params.toString()}`
            : window.location.pathname;
        window.history.replaceState(null, '', newUrl);
    }
});

function fetchFilter(page = 0, refundState) {
    if (refundState !== undefined) currentRefundState = refundState;

    const searchType    = document.getElementById('searchType')?.value || 'productName';
    const searchKeyword = document.getElementById('searchKeyword')?.value.trim() || '';
    const startDate     = document.getElementById('startDate')?.value || '';
    const endDate       = document.getElementById('endDate')?.value || '';

    const params = new URLSearchParams();
    params.set('page', page);
    params.set('size', 10);

    if (searchKeyword) params.set(searchType, searchKeyword);
    if (startDate)     params.set('startDate', startDate);
    if (endDate)       params.set('endDate', endDate);
    if (currentRefundState) params.set('refundState', currentRefundState);

    window.location.href = `${window.location.pathname}?${params.toString()}`;
}

function completeRefund(refundId) {
    if (!confirm('환불 처리하시겠습니까?')) return;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
    const headers = {};

    if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
    }

    fetch(`/admin/refund/${refundId}/complete`, {
        method: 'POST',
        headers
    })
        .then(async res => {
            const contentType = res.headers.get('content-type') || '';

            if (contentType.includes('application/json')) {
                return res.json();
            }

            const message = await res.text();
            return {
                success: false,
                message: message || `요청 실패 (${res.status})`
            };
        })
        .then(data => {
            if (data.success) {
                showToast('환불 처리가 완료되었습니다.');
                setTimeout(() => window.location.reload(), 1000);
            } else {
                showToast(data.message || '처리 실패', true);
            }
        })
        .catch(() => showToast('서버 오류가 발생했습니다.', true));
}

function resetFilter() {
    currentRefundState = '';
    window.location.href = window.location.pathname;
}

function showToast(msg, isError = false) {
    const toast  = document.getElementById('listToast');
    const msgEl  = document.getElementById('listToastMsg');
    const iconEl = toast?.querySelector('i');

    if (!toast || !msgEl) return;

    msgEl.textContent = msg;
    if (iconEl) {
        iconEl.className = isError
            ? 'fas fa-exclamation-circle'
            : 'fas fa-check-circle';
    }

    toast.classList.add('is-show');
    setTimeout(() => toast.classList.remove('is-show'), 3000);
}
