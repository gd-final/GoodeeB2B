/* ════════════════════════════════════════
   admin-common.js — Goodee B2B 공통 스크립트
   각 페이지 JS에서 필요한 함수를 호출
   ════════════════════════════════════════ */
'use strict';

/* ── 토스트 ── */
function showToast(msg, type) {
  let toast = document.getElementById('commonToast');
  if (!toast) {
    toast = document.createElement('div');
    toast.id = 'commonToast';
    toast.className = 'toast';
    toast.setAttribute('role', 'alert');
    toast.innerHTML = `<i class="fas fa-check-circle"></i><span id="commonToastMsg"></span>`;
    document.body.appendChild(toast);
  }
  const icon = toast.querySelector('i');
  const msgEl = document.getElementById('commonToastMsg');
  if (msgEl) msgEl.textContent = msg;
  if (icon) icon.className = type === 'warn' ? 'fas fa-exclamation-circle' : type === 'error' ? 'fas fa-times-circle' : 'fas fa-check-circle';
  toast.classList.toggle('toast--warn', type === 'warn' || type === 'error');
  toast.classList.add('is-show');
  clearTimeout(toast._t);
  toast._t = setTimeout(() => toast.classList.remove('is-show'), 2800);
}

/* ── 모달 ── */
function openModal(id) {
  const el = document.getElementById(id);
  if (el) { el.classList.add('is-open'); document.body.style.overflow = 'hidden'; }
}
function closeModal(id) {
  const el = document.getElementById(id);
  if (el) { el.classList.remove('is-open'); document.body.style.overflow = ''; }
}
function bindModalClose() {
  document.querySelectorAll('.modal__close, [data-modal-close]').forEach(btn => {
    btn.addEventListener('click', () => {
      const modal = btn.closest('.modal-overlay');
      if (modal) { modal.classList.remove('is-open'); document.body.style.overflow = ''; }
    });
  });
  document.querySelectorAll('.modal-overlay').forEach(overlay => {
    overlay.addEventListener('click', e => {
      if (e.target === overlay) { overlay.classList.remove('is-open'); document.body.style.overflow = ''; }
    });
  });
  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.modal-overlay.is-open').forEach(m => {
        m.classList.remove('is-open'); document.body.style.overflow = '';
      });
    }
  });
}

/* ── 사이드바 아코디언 ── */
function bindSidebarAccordion() {
  document.querySelectorAll('.nav-group__toggle').forEach(toggle => {
    toggle.addEventListener('click', () => {
      const group = toggle.closest('.nav-group');
      const isOpen = group.classList.toggle('is-open');
      toggle.setAttribute('aria-expanded', isOpen);
    });
  });
}

/* ── 퀵메뉴 ── */
function bindQuickTop() {
  const btn = document.getElementById('quickTopBtn');
  if (btn) btn.addEventListener('click', () => window.scrollTo({ top: 0, behavior: 'smooth' }));
}

/* ── 카테고리 패널 ── */
function bindCatAll() {
  const btn = document.querySelector('.cat-all__btn');
  const panel = document.getElementById('v3CatPanel');
  if (!btn || !panel) return;
  btn.addEventListener('click', e => {
    e.stopPropagation();
    const open = panel.classList.toggle('is-open');
    btn.setAttribute('aria-expanded', open);
    panel.setAttribute('aria-hidden', !open);
  });
  document.addEventListener('click', e => {
    if (!btn.contains(e.target) && !panel.contains(e.target)) {
      panel.classList.remove('is-open');
      btn.setAttribute('aria-expanded', false);
    }
  });
}

/* ── 검색 레이어 ── */
function bindSearchLayer() {
  const input = document.querySelector('.gh__search-input');
  const layer = document.getElementById('ghSearchLayer');
  if (!input || !layer) return;
  input.addEventListener('focus', () => layer.classList.add('is-open'));
  document.addEventListener('click', e => {
    if (!layer.contains(e.target) && !input.contains(e.target)) layer.classList.remove('is-open');
  });
  const clearBtn = document.getElementById('ghRecentClearBtn');
  if (clearBtn) clearBtn.addEventListener('click', () => {
    const list = document.getElementById('ghRecentList');
    if (list) list.innerHTML = '';
    const empty = document.getElementById('ghRecentEmpty');
    if (empty) empty.hidden = false;
  });
}

/* ── 주간 인기검색어 ── */
function bindHotWidget() {
  const trigger = document.getElementById('ghHotTriggerBtn');
  const panel = document.getElementById('ghHotPanel');
  const closeBtn = document.getElementById('ghHotCloseBtn');
  if (!trigger || !panel) return;
  const kws = ['A4 복사용지', '택배 박스', '손 소독제', '스테플러', '포스트잇', '에어캡 롤', '멀티탭', '사무용 의자'];
  let cur = 0;
  const rankEl = trigger.querySelector('.gh-hot__rank');
  const kwEl = trigger.querySelector('.gh-hot__keyword');
  function rotate() {
    if (rankEl) rankEl.textContent = `${cur + 1}위`;
    if (kwEl) kwEl.textContent = kws[cur];
    cur = (cur + 1) % kws.length;
  }
  rotate(); setInterval(rotate, 2500);
  const hotList = document.getElementById('ghHotList');
  if (hotList) hotList.innerHTML = kws.map((kw, i) => `<li style="padding:6px 0;font-size:13px;display:flex;gap:10px;align-items:center;"><span style="font-weight:800;color:var(--p-blue);min-width:20px;">${i+1}</span><a href="/search?q=${encodeURIComponent(kw)}" style="color:var(--p-text);">${kw}</a></li>`).join('');
  trigger.addEventListener('click', e => {
    e.stopPropagation();
    const open = panel.classList.toggle('is-open');
    trigger.setAttribute('aria-expanded', open);
  });
  if (closeBtn) closeBtn.addEventListener('click', () => { panel.classList.remove('is-open'); trigger.setAttribute('aria-expanded', false); });
  document.addEventListener('click', e => {
    if (!trigger.contains(e.target) && !panel.contains(e.target)) { panel.classList.remove('is-open'); trigger.setAttribute('aria-expanded', false); }
  });
}

/* ── 페이지네이션 렌더 ── */
function renderPagination(containerId, totalPages, currentPage, onPageChange) {
  const el = document.getElementById(containerId);
  if (!el) return;
  let html = `<button class="pag-btn" ${currentPage <= 1 ? 'disabled' : ''} data-page="${currentPage - 1}"><i class="fas fa-chevron-left"></i></button>`;
  for (let i = 1; i <= totalPages; i++) {
    html += `<button class="pag-btn ${i === currentPage ? 'is-active' : ''}" data-page="${i}">${i}</button>`;
  }
  html += `<button class="pag-btn" ${currentPage >= totalPages ? 'disabled' : ''} data-page="${currentPage + 1}"><i class="fas fa-chevron-right"></i></button>`;
  el.innerHTML = html;
  el.querySelectorAll('.pag-btn:not(:disabled)').forEach(btn => {
    btn.addEventListener('click', () => onPageChange(parseInt(btn.dataset.page)));
  });
}

/* ── 탭 바인딩 ── */
function bindTabs(containerSelector) {
  const container = document.querySelector(containerSelector || '.tabs');
  if (!container) return;
  container.querySelectorAll('.tab-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.dataset.tab;
      container.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('is-active'));
      btn.classList.add('is-active');
      document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('is-active'));
      const panel = document.getElementById(target);
      if (panel) panel.classList.add('is-active');
    });
  });
}

/* ── 숫자 포맷 ── */
function fmtNum(n) { return n.toLocaleString('ko-KR'); }
function fmtMoney(n) { return '₩' + n.toLocaleString('ko-KR'); }

/* ── 공통 초기화 ── */
function initCommon() {
  bindSidebarAccordion();
  bindQuickTop();
  bindCatAll();
  bindSearchLayer();
  bindHotWidget();
  bindModalClose();
  bindTabs();
}
