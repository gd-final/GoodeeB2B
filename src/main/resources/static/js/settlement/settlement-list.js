// settlement-list.js

let currentStatus = '';

document.addEventListener('DOMContentLoaded', () => {
    const params = new URLSearchParams(window.location.search);
    currentStatus = params.get('status') || '';

    toggleAmountInputs();

    ['startDate', 'endDate', 'amountMin', 'amountMax', 'sellerName'].forEach(id => {
        const el = document.getElementById(id);
        if (el) el.addEventListener('keydown', e => { if (e.key === 'Enter') fetchFilter(0); });
    });
    ['amountMin', 'amountMax', 'sellerName'].forEach(id => {
        const el = document.getElementById(id);
        if (el) el.addEventListener('click', () => { el.value = ''; });
    });

    const msg = sessionStorage.getItem('toastMsg');
    if (msg) { showToast(msg); sessionStorage.removeItem('toastMsg'); }
});

function fetchFilter(page = 0, status) {
    if (status !== undefined) currentStatus = status;

    const params = new URLSearchParams();
    params.set('page', page);
    params.set('size', 20);

    if (currentStatus) params.set('status', currentStatus);

    const startMonth = document.getElementById('startDate')?.value;
    const endMonth   = document.getElementById('endDate')?.value;
    const amountType = document.getElementById('amountType')?.value;
    const amountMin  = document.getElementById('amountMin')?.value;
    const amountMax  = document.getElementById('amountMax')?.value;
    const seller     = document.getElementById('sellerName')?.value;

    if (startMonth) params.set('startDate', startMonth + '-01T00:00:00');
    if (endMonth) {
        const d = new Date(endMonth + '-01');
        d.setMonth(d.getMonth() + 1);
        d.setDate(0);
        const endDay = d.getDate().toString().padStart(2, '0');
        params.set('endDate', endMonth + `-${endDay}T23:59:59`);
    }
    if (amountType === 'sale') {
        if (amountMin) params.set('minSaleAmount', amountMin);
        if (amountMax) params.set('maxSaleAmount', amountMax);
    } else if (amountType === 'settlement') {
        if (amountMin) params.set('minSettlementAmount', amountMin);
        if (amountMax) params.set('maxSettlementAmount', amountMax);
    }
    if (seller) params.set('sellerName', seller);

    window.location.href = `${window.location.pathname}?${params.toString()}`;
}

function toggleAmountInputs() {
    const type = document.getElementById('amountType')?.value;
    const min  = document.getElementById('amountMin');
    const max  = document.getElementById('amountMax');
    const sep  = document.getElementById('amountSep');
    const show = type !== '';
    if (min) min.style.display = show ? '' : 'none';
    if (max) max.style.display = show ? '' : 'none';
    if (sep) sep.style.display = show ? '' : 'none';
    if (!show && min) min.value = '';
    if (!show && max) max.value = '';
}

function resetFilter() {
    window.location.href = window.location.pathname;
}

function showToast(msg) {
    const toast = document.getElementById('listToast');
    const msgEl = document.getElementById('listToastMsg');
    if (!toast || !msgEl) return;
    msgEl.textContent = msg;
    toast.classList.add('is-show');
    setTimeout(() => toast.classList.remove('is-show'), 3000);
}