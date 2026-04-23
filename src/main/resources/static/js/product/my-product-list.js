'use strict';

function fetchFilter(page, statusOverride) {
  const params = new URLSearchParams();

  const searchType    = document.getElementById('searchType')?.value;
  const keyword       = document.getElementById('keyword')?.value.trim();
  const createdAtFrom = document.getElementById('createdAtFrom')?.value;
  const createdAtTo   = document.getElementById('createdAtTo')?.value;

  // statusOverride 없으면 현재 URL에서 유지
  const currentStatus = new URLSearchParams(window.location.search).get('productStatus') || '';
  const productStatus = statusOverride !== undefined ? statusOverride : currentStatus;

  if (keyword && searchType) params.append(searchType, keyword);
  if (productStatus)         params.append('productStatus', productStatus);
  if (createdAtFrom)         params.append('createdAtFrom', createdAtFrom);
  if (createdAtTo)           params.append('createdAtTo', createdAtTo);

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
  document.getElementById('searchBtn')?.addEventListener('click', () => fetchFilter(0));
  document.getElementById('keyword')?.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      fetchFilter(0);
    }
  });

  const flashMsg = sessionStorage.getItem('flashMessage');
  if (flashMsg) {
    sessionStorage.removeItem('flashMessage');
    setTimeout(() => showToast(flashMsg, 'success'), 100);
  }

  document.getElementById('resetBtn')?.addEventListener('click', resetFilter);
});