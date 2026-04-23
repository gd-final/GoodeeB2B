'use strict';

function fetchFilter(page, statusOverride) {
    const params = new URLSearchParams();

    const searchType = document.getElementById('searchType')?.value;
    const keyword = document.getElementById('keyword')?.value.trim();

    // statusOverride 없으면 현재 URL 에서 유지
    const currentStatus = new URLSearchParams(window.location.search).get('status') || '';
    const status = statusOverride !== undefined ? statusOverride : currentStatus;

    if (keyword && searchType) params.append(searchType, keyword);
    if (status) params.append('status', status);

    params.append('page', page);
    params.append('size', 20);

    location.href = '?' + params.toString();
}

function resetFilter() {
    location.href = '?page=0&size=20';
}

function showToast(msg, type) {
    const toast = document.getElementById('listToast');
    const msgEl = document.getElementById('listToastMsg');
    if (!toast) return;
    if (msgEl) msgEl.textContent = msg;
    const icon = toast.querySelector('i');
    if (icon) icon.className = type === 'warn' ? 'fas fa-exclamation-circle' : 'fas fa-check-circle';
    toast.classList.add('is-show');
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => toast.classList.remove('is-show'), 3000);
}

document.addEventListener('DOMContentLoaded', () => {
    // 엔터로 검색
    document.getElementById('keyword')?.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            e.preventDefault();
            fetchFilter(0);
        }
    });

    // flash 메시지 (승인/반려 후 리다이렉트되면 여기서 토스트로 표시)
    const flashMsg = sessionStorage.getItem('flashMessage');
    const flashType = sessionStorage.getItem('flashType') || 'success';
    if (flashMsg) {
        sessionStorage.removeItem('flashMessage');
        sessionStorage.removeItem('flashType');
        setTimeout(() => showToast(flashMsg, flashType), 100);
    }
});