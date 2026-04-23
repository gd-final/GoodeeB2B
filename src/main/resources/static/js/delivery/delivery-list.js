/* delivery-list.js */

// 현재 필터 상태
let currentPage   = 0;
let currentStatus = '';

/* ──────────────────────────────────────────
   초기화
────────────────────────────────────────── */
document.addEventListener('DOMContentLoaded', () => {
    // URL 파라미터에서 현재 상태 복원
    const params = new URLSearchParams(window.location.search);
    currentPage   = parseInt(params.get('page') || '0');
    currentStatus = params.get('status') || '';

    // 페이지네이션 이벤트 위임
    document.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-page]');
        if (btn) {
            e.preventDefault();
            fetchFilter(parseInt(btn.dataset.page), currentStatus);
        }
    });

    // 검색 엔터키
    document.getElementById('keyword')?.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') fetchFilter(0);
    });
});

/* ──────────────────────────────────────────
   필터 조회
────────────────────────────────────────── */
function fetchFilter(page = 0, status = currentStatus) {
    currentPage   = page;
    currentStatus = status;

    const searchType   = document.getElementById('searchType')?.value || '';
    const keyword      = document.getElementById('keyword')?.value?.trim() || '';
    const fromDate     = document.getElementById('createdFrom')?.value || '';
    const toDate       = document.getElementById('createdTo')?.value || '';

    const currentParams = new URLSearchParams(window.location.search);
    const deliveryType  = currentParams.get('deliveryType');

    const params = new URLSearchParams();

    if (keyword)      params.set(searchType,   keyword);
    if (fromDate)     params.set('createdFrom', fromDate);
    if (toDate)       params.set('createdTo',   toDate);
    if (status)       params.set('statusGroup', status);
    if (deliveryType) params.set('deliveryType', deliveryType);

    params.set('page', page);

    window.location.href = `${window.location.pathname}?${params.toString()}`;
}

/* ──────────────────────────────────────────
   필터 초기화
────────────────────────────────────────── */
function resetFilter() {
    const searchType = document.getElementById('searchType');
    const keyword    = document.getElementById('keyword');
    const fromDate   = document.getElementById('createdFrom');
    const toDate     = document.getElementById('createdTo');

    if (searchType) searchType.selectedIndex = 0;
    if (keyword)    keyword.value    = '';
    if (fromDate)   fromDate.value   = '';
    if (toDate)     toDate.value     = '';

    currentStatus = '';
    currentPage   = 0;

    window.location.href = window.location.pathname;
}

/* ──────────────────────────────────────────
   토스트
────────────────────────────────────────── */
function showToast(msg, isError = false) {
    const toast   = document.getElementById('listToast');
    const msgEl   = document.getElementById('listToastMsg');
    const iconEl  = toast?.querySelector('i');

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

/* ──────────────────────────────────────────
   URL 파라미터 → 토스트 메시지 처리
   (상세 → 목록 리다이렉트 시 메시지 전달용)
────────────────────────────────────────── */
(() => {
    const params = new URLSearchParams(window.location.search);
    const msg    = params.get('msg');
    const error  = params.get('error');

    if (msg)   showToast(decodeURIComponent(msg), false);
    if (error) showToast(decodeURIComponent(error), true);

    // 메시지 파라미터 URL에서 제거
    if (msg || error) {
        params.delete('msg');
        params.delete('error');
        const newUrl = params.toString()
            ? `${window.location.pathname}?${params.toString()}`
            : window.location.pathname;
        window.history.replaceState(null, '', newUrl);
    }
})();



function switchRole(role) {
    const params = new URLSearchParams(window.location.search);
    if (role) params.set('role', role);
    else params.delete('role');
    params.delete('page'); // 탭 전환 시 1페이지로
    window.location.search = params.toString();
}

function switchDeliveryType(type) {
    const params = new URLSearchParams(window.location.search);
    if (type) params.set('deliveryType', type);
    else params.delete('deliveryType');
    params.delete('page');
    window.location.search = params.toString();
}