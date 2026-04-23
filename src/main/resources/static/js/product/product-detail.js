'use strict';

const VAT_RATE = 0.1;
const RECENT_PRODUCTS_KEY = 'goodee_recent_products';
const RECENT_PRODUCTS_LIMIT = 10;

const DEFAULT_PRICE_TIERS = [
  { min: 1, max: Infinity, basePrice: 0 },
];
const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

let pendingWishProductId = null;
let pendingWishBtn       = null;
let pendingIsWished      = false;

const state = {
  qty:                 1,
  optionAddPrice:      0,
  selectedCombination: null,
  selectedItems:       [],
  discountRate:        0,
  isWished:            false,
  carouselIndex:       0,
  carouselVisible:     4,
  carouselTotal:       0,
  priceTiers:          DEFAULT_PRICE_TIERS,
  isOption:            false,
  minQty:              1,
};

/* ─── 유틸 ─────────────────────────────────── */

function fmt(num) {
  return '₩' + Number(num || 0).toLocaleString('ko-KR');
}

function escHtml(str) {
  return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
}

function debounce(fn, delay) {
  let t;
  return (...args) => {
    clearTimeout(t);
    t = setTimeout(() => fn(...args), delay);
  };
}

function normalizeWishMessage(message) {
  return String(message || '')
      .replaceAll('찜', '관심상품')
      .replaceAll('폴더', '그룹');
}

function getRecentProducts() {
  try {
    const parsed = JSON.parse(localStorage.getItem(RECENT_PRODUCTS_KEY) || '[]');
    return Array.isArray(parsed) ? parsed : [];
  } catch (e) {
    return [];
  }
}

function saveRecentProduct() {
  const root = document.querySelector('.page-content');
  if (!root) return;

  const productId = Number(root.dataset.productId);
  if (!productId) return;

  const mainImg = document.getElementById('galleryMainImg');
  const mainImgPath = mainImg?.getAttribute('src') || '';
  const recentProduct = {
    productId,
    mainImgPath,
    uri: `/products/${productId}`,
  };

  const recentProducts = getRecentProducts()
      .filter((item) => Number(item?.productId) !== productId);

  recentProducts.unshift(recentProduct);

  try {
    localStorage.setItem(
        RECENT_PRODUCTS_KEY,
        JSON.stringify(recentProducts.slice(0, RECENT_PRODUCTS_LIMIT))
    );
    // 저장 직후 quick.js가 최신 최근 본 상품 목록으로 다시 렌더링할 수 있게 알린다.
    window.dispatchEvent(new CustomEvent('goodeeRecentProductSaved'));
  } catch (e) {
  }
}

/* ─── 수량 / 티어 ────────────────────────────── */

function parseQtyRange(text) {
  const normalized = String(text || '').replace(/\s+/g, '');
  const numbers = (normalized.match(/\d+/g) || []).map(Number);

  if (!numbers.length) return { min: 1, max: Infinity };
  if (normalized.includes('이상') || normalized.includes('+')) return { min: numbers[0], max: Infinity };
  if (numbers.length >= 2) return { min: numbers[0], max: numbers[1] };
  return { min: numbers[0], max: numbers[0] };
}

function isQtyInTier(qty, tier) {
  return qty >= tier.min && qty <= tier.max;
}

function getCurrentTier() {
  const matched = state.priceTiers.find((tier) => isQtyInTier(state.qty, tier));
  if (matched) return matched;

  if (state.qty < state.priceTiers[0].min) return state.priceTiers[0];
  return state.priceTiers[state.priceTiers.length - 1];
}

function syncQty(input) {
  const min = state.minQty;
  const raw = parseInt(input.value, 10);
  const safe = isNaN(raw) || raw < min ? min : raw;
  state.qty = safe;
  input.value = safe;
}

function parseTiersFromProductData(basePrice, minQty) {
  const dto = window.__PRODUCT_DETAIL__ || {};
  let raw = dto.quantityPriceTiers;

  if (typeof raw === 'string') {
    try {
      raw = JSON.parse(raw);
    } catch (e) {
      raw = null;
    }
  }

  const result = [];

  function normalize(item) {
    if (!item || typeof item !== 'object') return null;

    const price = item.unitPrice != null ? Number(item.unitPrice)
        : item.price != null ? Number(item.price)
        : item.salePrice != null ? Number(item.salePrice)
        : NaN;

    if (!isFinite(price) || price <= 0) return null;

    const min = item.minQty != null ? Number(item.minQty)
        : item.min != null ? Number(item.min)
        : item.from != null ? Number(item.from)
        : 1;

    const max = (item.maxQty != null && item.maxQty !== '') ? Number(item.maxQty)
        : (item.max != null && item.max !== '') ? Number(item.max)
        : (item.to != null && item.to !== '') ? Number(item.to)
        : Infinity;

    return { min, max: isFinite(max) ? max : Infinity, basePrice: price };
  }

  if (Array.isArray(raw)) {
    raw.forEach((item) => {
      const t = normalize(item);
      if (t) result.push(t);
    });
  } else if (raw && typeof raw === 'object') {
    if (Array.isArray(raw.tiers)) {
      raw.tiers.forEach((item) => {
        const t = normalize(item);
        if (t) result.push(t);
      });
    } else {
      Object.keys(raw).forEach((key) => {
        const val = raw[key];
        const range = parseQtyRange(key);

        if (typeof val === 'number') {
          result.push({ min: range.min, max: range.max, basePrice: val });
        } else {
          const t = normalize(val);
          if (t) {
            if (!isFinite(t.min)) t.min = range.min;
            if (!isFinite(t.max)) t.max = range.max;
            result.push(t);
          }
        }
      });
    }
  }

  const filtered = result
      .filter((t) => isFinite(t.basePrice) && t.basePrice > 0)
      .sort((a, b) => a.min - b.min);

  return filtered.length ? filtered : [{ min: minQty, max: Infinity, basePrice }];
}

/* ─── 렌더 ──────────────────────────────────── */

function render() {
  renderPriceCalc();
  renderQtyButtons();
  renderActivePriceTier();
  renderWishBtn();
  renderCarouselNav();
}

function renderPriceCalc() {
  const tier      = getCurrentTier();
  const gradeRate = Number(state.discountRate) || 0;
  const base      = Math.round(Number(tier.basePrice) * (1 - gradeRate / 100));

  const formulaEl = document.getElementById('pdCalcFormula');
  const totalEl   = document.getElementById('totalDisplay');
  const heroEl    = document.getElementById('heroMemberPrice');

  let subtotal    = 0;
  let formulaHtml = '';

  if (!state.isOption) {
    const unitPrice = base + state.optionAddPrice;
    subtotal = unitPrice * state.qty;

    const productName = document.querySelector('.pd-info__name')?.textContent?.trim() || '상품';

    formulaHtml =
        `<div class="pd-calc__row">
           <span>${escHtml(productName)} × ${state.qty}개 <small>(구매단가: ${fmt(unitPrice)}원)</small></span>
           <strong>${fmt(subtotal)}원</strong>
         </div>
         <div class="pd-calc__row pd-calc__row--subtotal">
           <span>소계 (VAT 별도)</span>
           <strong>${fmt(subtotal)}원</strong>
         </div>`;
  } else {
    if (state.selectedItems.length === 0) {
      formulaHtml = `<div class="pd-calc__row"><span>옵션을 선택해주세요.</span><strong>₩0</strong></div>`;
    } else {
      const totalQty     = state.selectedItems.reduce((s, i) => s + i.qty, 0);
      const baseSubtotal = base * totalQty;
      subtotal = baseSubtotal;

      const productName = document.querySelector('.pd-info__name')?.textContent?.trim() || '상품';
      formulaHtml +=
          `<div class="pd-calc__row">
             <span>${escHtml(productName)} × ${totalQty}개 <small>(구매단가: ${fmt(base)}원)</small></span>
             <strong>${fmt(baseSubtotal)}원</strong>
           </div>`;

      state.selectedItems.forEach((item) => {
        const addPrice = item.addPrice || 0;
        const addTotal = addPrice * item.qty;
        subtotal += addTotal;

        const addPricePart = addPrice > 0
            ? ` <small style="color:var(--p-red);">(+₩${Number(addPrice).toLocaleString('ko-KR')})</small>`
            : '';

        formulaHtml +=
            `<div class="pd-calc__row pd-calc__row--option">
               <span>- ${escHtml(item.label)}${addPricePart} × ${item.qty}개</span>
               <strong>${fmt(addTotal)}원</strong>
             </div>`;
      });

      formulaHtml +=
          `<div class="pd-calc__row pd-calc__row--subtotal">
             <span>소계 (VAT 별도)</span>
             <strong>${fmt(subtotal)}원</strong>
           </div>`;
    }
  }

  const total = Math.round(subtotal * (1 + VAT_RATE));

  if (formulaEl) formulaEl.innerHTML = formulaHtml;
  if (totalEl) totalEl.textContent = fmt(total) + '원';
  if (heroEl) heroEl.textContent = fmt(base);
}

function renderTierTable(tiers) {
  const thead = document.getElementById('pdTierHead');
  const tbody = document.getElementById('pdTierBody');
  if (!thead || !tbody) return;

  const gradeDiscountRate = Number(state.discountRate) || 0;
  const memberPriceLabel  = gradeDiscountRate > 0 ? `회원 할인가 ${gradeDiscountRate}%` : '회원 할인가';

  thead.innerHTML =
      '<tr>' +
      '<th class="pd-price-table__row-label" scope="col">수량</th>' +
      tiers.map((t) => `<th class="pd-price-table__qty-col">${t.min}개 이상</th>`).join('') +
      '</tr>';

  const basePriceRow =
      '<tr class="pd-price-table__base-row">' +
      '<td class="pd-price-table__row-label">정상가</td>' +
      tiers.map((t) =>
          `<td class="pd-price-table__price">${Number(t.basePrice).toLocaleString('ko-KR')}</td>`
      ).join('') +
      '</tr>';

  const saleRow =
      '<tr class="pd-price-table__sale-row">' +
      `<td class="pd-price-table__row-label pd-price-table__row-label--member">${memberPriceLabel}</td>` +
      tiers.map((t, i) => {
        const memberPrice = Math.round(Number(t.basePrice) * (1 - gradeDiscountRate / 100));
        return `<td class="pd-price-table__price pd-price-table__price--member" data-tier-index="${i}">${Number(memberPrice).toLocaleString('ko-KR')}</td>`;
      }).join('') +
      '</tr>';

  tbody.innerHTML = basePriceRow + saleRow;
}

function renderQtyButtons() {
  const minusBtn = document.getElementById('qtyMinus');
  const input    = document.getElementById('qtyInput');
  if (!input || !minusBtn) return;

  if (state.isOption) {
    minusBtn.disabled = true;
    const plusBtn = document.getElementById('qtyPlus');
    if (plusBtn) plusBtn.disabled = true;
    return;
  }

  minusBtn.disabled = state.qty <= state.minQty;
}

function renderActivePriceTier() {
  const activeIdx = state.priceTiers.findIndex((t) => isQtyInTier(state.qty, t));
  const idx       = activeIdx >= 0 ? activeIdx : state.priceTiers.length - 1;

  document.querySelectorAll('#pdTierHead th.pd-price-table__qty-col').forEach((th, i) => {
    th.classList.toggle('is-active', i === idx);
  });

  document.querySelectorAll('#pdTierBody .pd-price-table__price--member').forEach((td) => {
    td.classList.toggle('is-active', Number(td.dataset.tierIndex) === idx);
  });
}

function renderWishBtn() {
  const btn = document.getElementById('wishBtn');
  if (!btn) return;

  const icon = btn.querySelector('i');
  btn.classList.toggle('is-wished', state.isWished);
  btn.setAttribute('aria-pressed', String(state.isWished));
  btn.setAttribute('aria-label', state.isWished ? '관심 상품 해제' : '관심 상품 등록');

  if (icon) icon.className = state.isWished ? 'fas fa-heart' : 'far fa-heart';
}

function renderCarouselNav() {
  const prevBtn = document.getElementById('carouselPrev');
  const nextBtn = document.getElementById('carouselNext');
  if (!prevBtn || !nextBtn) return;

  prevBtn.disabled = state.carouselIndex === 0;
  nextBtn.disabled = state.carouselIndex >= state.carouselTotal - state.carouselVisible;
}

function updateTopQtyDisplay() {
  if (!state.isOption) return;

  const input = document.getElementById('qtyInput');
  if (!input) return;

  const total = state.selectedItems.reduce((sum, item) => sum + item.qty, 0);
  input.value = total > 0 ? total : state.minQty;
  state.qty   = Number(input.value);
}

/* ─── 이벤트 바인딩 ─────────────────────────── */

function bindEvents() {
  bindQty();
  bindOption();
  bindWish();
  bindRelatedWish();

  document.getElementById('wishModalCloseBtn')?.addEventListener('click', closeFolderModal);

  const wishFolderModal = document.getElementById('wishFolderModal');
  if (wishFolderModal) {
    document.addEventListener('click', (e) => {
      if (!wishFolderModal.classList.contains('is-open')) return;
      if (e.target.closest('.wish-modal__dialog')) return;
      closeFolderModal();
    });
  }

  document.getElementById('wishFolderNewBtn')?.addEventListener('click', () => {
    document.getElementById('wishFolderCreate').style.display = 'flex';
    document.getElementById('wishFolderNewBtn').style.display = 'none';
    document.getElementById('wishFolderNameInput').focus();
  });

  document.getElementById('wishFolderCreateCancel')?.addEventListener('click', resetFolderCreateUI);

  document.getElementById('wishFolderCreateConfirm')?.addEventListener('click', (e) => {
    e.preventDefault();
    submitNewFolderWithToast();
  });

  document.getElementById('wishFolderNameInput')?.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') submitNewFolderWithToast();
    if (e.key === 'Escape') resetFolderCreateUI();
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') closeFolderModal();
  });

  bindCta();
  bindCarousel();
  bindGallery();
}

function bindQty() {
  const minusBtn = document.getElementById('qtyMinus');
  const plusBtn  = document.getElementById('qtyPlus');
  const input    = document.getElementById('qtyInput');
  if (!input) return;

  const min = state.minQty;

  if (state.isOption) {
    input.readOnly = true;
    input.setAttribute('tabindex', '-1');
    input.setAttribute('aria-label', '선택된 옵션 수량 합계 (자동)');

    if (minusBtn) {
      minusBtn.disabled = true;
      minusBtn.setAttribute('aria-disabled', 'true');
    }

    if (plusBtn) {
      plusBtn.disabled = true;
      plusBtn.setAttribute('aria-disabled', 'true');
    }
    return;
  }

  minusBtn?.addEventListener('click', () => {
    if (state.qty > min) {
      state.qty -= 1;
      input.value = state.qty;
      render();
    }
  });

  plusBtn?.addEventListener('click', () => {
    state.qty += 1;
    input.value = state.qty;
    render();
  });

  input.addEventListener('change', () => {
    syncQty(input);
    render();
  });

  input.addEventListener('input', () => {
    const raw = parseInt(input.value, 10);
    if (isNaN(raw)) return;
    state.qty = raw < min ? min : raw;
    renderPriceCalc();
    renderQtyButtons();
    renderActivePriceTier();
  });

  input.addEventListener('keydown', (e) => {
    if (e.key === 'ArrowUp') {
      state.qty += 1;
      input.value = state.qty;
      render();
    }

    if (e.key === 'ArrowDown' && state.qty > min) {
      state.qty -= 1;
      input.value = state.qty;
      render();
    }
  });
}

function bindOption() {
  const wrap = document.getElementById('optionSelectsWrap');
  if (!wrap) return;

  const dto                = window.__PRODUCT_DETAIL__ || {};
  const optionGroups       = dto.optionGroups || [];
  const optionCombinations = dto.optionCombinations || [];

  if (!optionGroups.length) return;

  wrap.innerHTML =
      optionGroups.map(group => `
        <div class="pd-option-row">
          <span class="pd-option-label">${escHtml(group.groupName)}</span>
          <div class="pd-print-select-wrap">
            <select class="pd-print-select pd-option-select"
                    data-group-id="${group.groupId}"
                    aria-label="${escHtml(group.groupName)} 선택">
              <option value="">선택하세요</option>
              ${group.values.map(v => `
                <option value="${v.valueId}" data-add-price="${v.addPrice || 0}">
                  ${escHtml(v.value)}${v.addPrice > 0 ? ` (+₩${Number(v.addPrice).toLocaleString('ko-KR')})` : ''}
                </option>
              `).join('')}
            </select>
          </div>
        </div>
      `).join('') +
      `<p id="optionCombinationInfo" class="pd-option-info" style="display:none;"></p>
       <div id="selectedItemsList"></div>`;

  wrap.querySelectorAll('.pd-option-select').forEach(select => {
    select.addEventListener('change', () => matchCombination(optionGroups, optionCombinations));
  });
}

function matchCombination(optionGroups, optionCombinations) {
  const wrap    = document.getElementById('optionSelectsWrap');
  const infoEl  = document.getElementById('optionCombinationInfo');
  const selects = wrap.querySelectorAll('.pd-option-select');

  const selectedValueIds = [];
  let allSelected = true;

  selects.forEach(select => {
    if (!select.value) {
      allSelected = false;
      return;
    }
    selectedValueIds.push(Number(select.value));
  });

  if (!allSelected) {
    if (infoEl) infoEl.style.display = 'none';
    renderPriceCalc();
    return;
  }

  const matched = optionCombinations.find(combo => {
    const ids = combo.optionValueIds || [];
    if (ids.length !== selectedValueIds.length) return false;
    return selectedValueIds.every(id => ids.includes(id));
  });

  if (matched) {
    if (infoEl) infoEl.style.display = 'none';

    const existing = state.selectedItems.find(item => item.combinationId === matched.combinationId);

    if (existing) {
      existing.qty += 1;
    } else {
      const label = selectedValueIds.map(valueId => {
        for (const group of optionGroups) {
          const found = group.values.find(v => v.valueId === valueId);
          if (found) return found.value;
        }
        return '';
      }).filter(Boolean).join(' / ');

      state.selectedItems.push({
        combinationId: matched.combinationId,
        addPrice: matched.addPrice || 0,
        label,
        qty: 1,
      });
    }

    selects.forEach(select => {
      select.value = '';
    });

    renderSelectedItems();
    updateTopQtyDisplay();
    renderPriceCalc();
  } else {
    if (infoEl) {
      infoEl.textContent = '선택하신 조합은 현재 구매할 수 없습니다.';
      infoEl.style.display = '';
    }
    renderPriceCalc();
  }
}

function renderSelectedItems() {
  const listEl = document.getElementById('selectedItemsList');
  if (!listEl) return;

  if (!state.selectedItems.length) {
    listEl.innerHTML = '';
    updateTopQtyDisplay();
    renderPriceCalc();
    return;
  }

  listEl.innerHTML = state.selectedItems.map((item, idx) => {
    const addPriceText = item.addPrice > 0
        ? ` <span class="pd-selected-item__add-price">(+₩${Number(item.addPrice).toLocaleString('ko-KR')})</span>`
        : '';

    return `
      <div class="pd-selected-item" data-idx="${idx}">
        <div class="pd-selected-item__info">
          <span class="pd-selected-item__label">${escHtml(item.label)}</span>
          ${addPriceText}
        </div>
        <div class="pd-selected-item__controls">
          <button type="button" class="pd-qty-btn pd-selected-item__minus"
                  data-idx="${idx}" aria-label="수량 줄이기"
                  ${item.qty <= 1 ? 'disabled' : ''}>
            <i class="fas fa-minus"></i>
          </button>
          <input type="number"
                 class="pd-qty-input pd-selected-item__qty-input"
                 data-idx="${idx}"
                 value="${item.qty}"
                 min="1"
                 step="1"
                 aria-label="수량 입력">
          <button type="button" class="pd-qty-btn pd-selected-item__plus"
                  data-idx="${idx}" aria-label="수량 늘리기">
            <i class="fas fa-plus"></i>
          </button>
        </div>
        <button type="button" class="pd-selected-item__remove" data-idx="${idx}" aria-label="삭제">
          <i class="fas fa-times"></i>
        </button>
      </div>
    `;
  }).join('');

  listEl.querySelectorAll('.pd-selected-item__qty-input').forEach(input => {
    input.addEventListener('change', () => {
      const idx = Number(input.dataset.idx);
      const raw = parseInt(input.value, 10);

      if (isNaN(raw) || raw < 1) {
        input.value = state.selectedItems[idx].qty;
        return;
      }

      state.selectedItems[idx].qty = raw;
      renderSelectedItems();
      updateTopQtyDisplay();
      renderPriceCalc();
    });

    input.addEventListener('input', () => {
      const idx = Number(input.dataset.idx);
      const raw = parseInt(input.value, 10);

      if (!isNaN(raw) && raw >= 1) {
        state.selectedItems[idx].qty = raw;
        updateTopQtyDisplay();
        renderPriceCalc();
      }
    });
  });

  listEl.querySelectorAll('.pd-selected-item__minus').forEach(btn => {
    btn.addEventListener('click', () => {
      const idx = Number(btn.dataset.idx);

      if (state.selectedItems[idx].qty > 1) {
        state.selectedItems[idx].qty -= 1;
      } else {
        state.selectedItems.splice(idx, 1);
      }

      renderSelectedItems();
      updateTopQtyDisplay();
      renderPriceCalc();
    });
  });

  listEl.querySelectorAll('.pd-selected-item__plus').forEach(btn => {
    btn.addEventListener('click', () => {
      state.selectedItems[Number(btn.dataset.idx)].qty += 1;
      renderSelectedItems();
      updateTopQtyDisplay();
      renderPriceCalc();
    });
  });

  listEl.querySelectorAll('.pd-selected-item__remove').forEach(btn => {
    btn.addEventListener('click', () => {
      state.selectedItems.splice(Number(btn.dataset.idx), 1);
      renderSelectedItems();
      updateTopQtyDisplay();
      renderPriceCalc();
    });
  });
}

/* ─── 관심상품 ──────────────────────────────── */

function bindWish() {
  const btn = document.getElementById('wishBtn');
  if (!btn) return;

  btn.addEventListener('click', () => {
    if (state.isWished) {
      sendWishRequestWithToast(btn.dataset.id, null, btn, true);
    } else {
      openFolderModalWithToast(btn.dataset.id, btn, false);
    }
  });
}

function renderRelatedWishBtn(btn, wished) {
  if (!btn) return;

  btn.classList.toggle('is-active', wished);
  btn.setAttribute('aria-label', wished ? '관심 상품 해제' : '관심 상품 등록');

  const icon = btn.querySelector('i');
  if (!icon) return;

  icon.classList.toggle('fas', wished);
  icon.classList.toggle('far', !wished);
}

function bindRelatedWish() {
  const track = document.getElementById('carouselTrack');
  if (!track) return;

  track.addEventListener('click', (e) => {
    const wishBtn = e.target.closest('.pd-rel-card__wish-btn');
    if (!wishBtn) return;

    e.preventDefault();
    e.stopPropagation();

    const productId = wishBtn.dataset.id;
    if (!productId) return;

    const isWished = wishBtn.classList.contains('is-active');

    if (isWished) {
      sendWishRequestWithToast(productId, null, wishBtn, true);
    } else {
      openFolderModalWithToast(productId, wishBtn, false);
    }
  });
}

function openFolderModal(productId, wishBtn, isWished) {
  pendingWishProductId = productId;
  pendingWishBtn       = wishBtn;
  pendingIsWished      = isWished;

  fetch('/api/wishlists/folders', {
    headers: { Accept: 'application/json' }
  })
      .then(res => {
        if (res.status === 401 || res.status === 403) {
          showToast('로그인이 필요합니다.', false);
          throw new Error('인증');
        }
        if (!res.ok) throw new Error('요청 실패');
        return res.json();
      })
      .then(folders => {
        renderFolderModal(folders);
        document.getElementById('wishFolderModal').classList.add('is-open');
      })
      .catch(err => {
        if (err.message !== '인증') showToast('그룹을 불러오지 못했습니다.', false);
      });
}

function renderFolderModal(folders) {
  const list = document.getElementById('wishFolderList');
  if (!list) return;

  const modalTitle = document.getElementById('wishModalTitle');
  if (modalTitle) {
    modalTitle.textContent = pendingIsWished ? '관심상품 해제할 그룹 선택' : '관심상품 그룹 선택';
  }

  list.innerHTML = folders.map(f =>
      `<button type="button" class="wish-folder-item" data-folder-id="${f.folderId}">
         <i class="fas fa-folder${f.defaultFolder ? '-open' : ''}"></i>
         <span>${escHtml(f.folderName)}</span>
         ${f.defaultFolder ? '<span class="wish-folder-default">기본</span>' : ''}
       </button>`
  ).join('');

  list.querySelectorAll('.wish-folder-item').forEach(item => {
    item.addEventListener('click', () => {
      const folderId = item.dataset.folderId;
      closeFolderModal();
      sendWishRequestWithToast(pendingWishProductId, folderId, pendingWishBtn, pendingIsWished);
    });
  });
}

function closeFolderModal() {
  document.getElementById('wishFolderModal')?.classList.remove('is-open');
  resetFolderCreateUI();
}

function resetFolderCreateUI() {
  const input      = document.getElementById('wishFolderNameInput');
  const createArea = document.getElementById('wishFolderCreate');
  const newBtn     = document.getElementById('wishFolderNewBtn');

  if (input) input.value = '';
  if (createArea) createArea.style.display = 'none';
  if (newBtn) newBtn.style.display = 'flex';
}

function submitNewFolder() {
  const input      = document.getElementById('wishFolderNameInput');
  const folderName = input ? input.value.trim() : '';

  if (!folderName) {
    showToast('그룹 이름을 입력해주세요.', false);
    return;
  }

  fetch('/api/wishlists/folders', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      [csrfHeader]: csrfToken,
    },
    body: JSON.stringify({ folderName }),
  })
      .then(async res => {
        if (res.status === 401 || res.status === 403) {
          showToast('로그인이 필요합니다.', false);
          throw new Error('인증');
        }
        const data = await res.json().catch(() => ({}));
        if (!res.ok) throw new Error(data.message || '오류');
        return data;
      })
      .then(data => {
        showToast(normalizeWishMessage(data.message || '그룹이 생성되었습니다.'), false);
        resetFolderCreateUI();

        return fetch('/api/wishlists/folders', {
          headers: { Accept: 'application/json' }
        })
            .then(r => r.json())
            .then(folders => renderFolderModal(folders));
      })
      .catch(err => {
        if (err.message !== '인증') {
          showToast(normalizeWishMessage(err.message || '그룹 생성에 실패했습니다.'), false);
        }
      });
}

function sendWishRequest(productId, folderId, wishBtn, isWished) {
  let url = '/api/wishlists/products/' + productId;
  if (folderId != null) url += '?folderId=' + folderId;

  fetch(url, {
    method: isWished ? 'DELETE' : 'POST',
    headers: { [csrfHeader]: csrfToken }
  })
      .then(res => {
        if (res.status === 401 || res.status === 403) {
          showToast('로그인이 필요합니다.', false);
          throw new Error('인증');
        }
        if (!res.ok) throw new Error('요청 실패');
        return res.json();
      })
      .then(data => {
        if (wishBtn?.id === 'wishBtn') {
          state.isWished = data.wished;
          renderWishBtn();
        } else {
          renderRelatedWishBtn(wishBtn, data.wished);
        }
        showToast(normalizeWishMessage(data.message), false);
      })
      .catch(err => {
        if (err.message !== '인증') showToast('오류가 발생했습니다.', false);
      });
}

/* ─── CTA / 카루젤 / 갤러리 ─────────────────── */

function loadWishFoldersWithToast(openModal) {
  return fetch('/api/wishlists/folders', {
    headers: { Accept: 'application/json' }
  })
      .then(response => {
        if (response.status === 401 || response.status === 403) {
          showToast('로그인이 필요합니다.', false, 'warning');
          throw createHandledError('AUTH_REQUIRED');
        }
        if (!response.ok) {
          showToast('그룹을 불러오지 못했습니다.', false, 'error');
          throw createHandledError('FAILED_TO_LOAD_FOLDERS');
        }
        return response.json();
      })
      .then(folders => {
        renderFolderModal(folders);
        if (openModal) {
          document.getElementById('wishFolderModal')?.classList.add('is-open');
        }
        return folders;
      });
}

function openFolderModalWithToast(productId, wishBtn, isWished) {
  pendingWishProductId = productId;
  pendingWishBtn = wishBtn;
  pendingIsWished = isWished;

  loadWishFoldersWithToast(true).catch(error => {
    if (!error.handled) {
      showToast('그룹을 불러오지 못했습니다.', false, 'error');
    }
  });
}

function submitNewFolderWithToast() {
  const input = document.getElementById('wishFolderNameInput');
  const folderName = input ? input.value.trim() : '';

  if (!folderName) {
    showToast('그룹 이름을 입력해주세요.', false, 'warning');
    return;
  }

  fetch('/api/wishlists/folders', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      [csrfHeader]: csrfToken,
    },
    body: JSON.stringify({ folderName }),
  })
      .then(response => {
        if (response.status === 401 || response.status === 403) {
          showToast('로그인이 필요합니다.', false, 'warning');
          throw createHandledError('AUTH_REQUIRED');
        }

        return parseJsonResponse(response).then(data => {
          const toastType = getToastTypeFromPayload(data, response.ok ? 'success' : 'error');
          if (!response.ok || toastType === 'error') {
            showToast(normalizeWishMessage(data.message || '그룹 생성에 실패했습니다.'), false, toastType);
            throw createHandledError('CREATE_FOLDER_FAILED');
          }
          return data;
        });
      })
      .then(data => {
        showToast(
          normalizeWishMessage(data.message || '그룹이 생성되었습니다.'),
          false,
          getToastTypeFromPayload(data, 'success')
        );
        resetFolderCreateUI();
        return loadWishFoldersWithToast(false);
      })
      .catch(error => {
        if (!error.handled) {
          showToast(normalizeWishMessage(error.message || '그룹 생성에 실패했습니다.'), false, 'error');
        }
      });
}

function sendWishRequestWithToast(productId, folderId, wishBtn, isWished) {
  let url = '/api/wishlists/products/' + productId;
  if (folderId != null) url += '?folderId=' + folderId;

  fetch(url, {
    method: isWished ? 'DELETE' : 'POST',
    headers: { [csrfHeader]: csrfToken }
  })
      .then(response => {
        if (response.status === 401 || response.status === 403) {
          showToast('로그인이 필요합니다.', false, 'warning');
          throw createHandledError('AUTH_REQUIRED');
        }

        return parseJsonResponse(response).then(data => {
          const toastType = getToastTypeFromPayload(data, response.ok ? 'success' : 'error');
          if (!response.ok || toastType === 'error') {
            showToast(
              normalizeWishMessage(data.message || '요청 처리 중 오류가 발생했습니다.'),
              false,
              toastType
            );
            throw createHandledError('WISH_REQUEST_FAILED');
          }
          return data;
        });
      })
      .then(data => {
        if (wishBtn?.id === 'wishBtn') {
          state.isWished = data.wished;
          renderWishBtn();
        } else {
          renderRelatedWishBtn(wishBtn, data.wished);
        }
        showToast(
          normalizeWishMessage(data.message || '처리가 완료되었습니다.'),
          false,
          getToastTypeFromPayload(data, 'success')
        );
      })
      .catch(error => {
        if (!error.handled) showToast('오류가 발생했습니다.', false, 'error');
      });
}

function bindCta() {
  document.getElementById('addCartBtn')?.addEventListener('click', addToCart);
  document.getElementById('quoteBtn')?.addEventListener('click', openQuoteModal);
}

async function addToCart() {
  const productId = Number(document.querySelector('.page-content')?.dataset.productId);
  if (!productId) {
    showToast('상품 정보를 불러올 수 없습니다.', false);
    return;
  }

  if (state.isOption && state.selectedItems.length === 0) {
    showToast('옵션을 선택해주세요.', false);
    return;
  }

  const totalQty = state.isOption
      ? state.selectedItems.reduce((sum, item) => sum + item.qty, 0)
      : state.qty;

  if (totalQty < state.minQty) {
    showToast(`최소 주문 수량은 ${state.minQty}개 이상입니다.`, false);
    return;
  }

  const requests = state.isOption
      ? state.selectedItems.map(item => ({
        productId,
        productOptionId: item.combinationId,
        quantity: item.qty,
      }))
      : [{ productId, productOptionId: null, quantity: state.qty }];

  const btn = document.getElementById('addCartBtn');
  if (btn) btn.disabled = true;

  try {
    let lastData = null;

    for (const body of requests) {
      const res = await fetch('/api/cart/items', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          [csrfHeader]: csrfToken,
        },
        body: JSON.stringify(body),
      });

      if (res.status === 401 || res.status === 403) {
        showToast('로그인이 필요합니다.', false, 'warning');
        return;
      }

      lastData = await res.json();

      if (!lastData.success) {
        showToast(lastData.message ?? '이미 담긴 상품입니다.', false, 'error');
        return;
      }
    }

    if (lastData?.data != null) setCartBadge(lastData.data);
    showToast('장바구니에 담았습니다.', true, 'success');
  } catch {
    showToast('오류가 발생했습니다.', false, 'error');
  } finally {
    if (btn) btn.disabled = false;
  }
}

function bindCarousel() {
  const track   = document.getElementById('carouselTrack');
  const prevBtn = document.getElementById('carouselPrev');
  const nextBtn = document.getElementById('carouselNext');
  if (!track) return;

  state.carouselTotal = track.querySelectorAll('.pd-rel-card').length;
  if (state.carouselTotal === 0) return;

  const updateVisible = () => {
    const w = window.innerWidth;
    state.carouselVisible = w <= 480 ? 1 : w <= 768 ? 2 : w <= 1100 ? 3 : 5;
    const maxIdx = Math.max(0, state.carouselTotal - state.carouselVisible);

    if (state.carouselIndex > maxIdx) state.carouselIndex = maxIdx;

    slideCarousel(track);
    renderCarouselNav();
  };

  prevBtn?.addEventListener('click', () => {
    if (state.carouselIndex > 0) {
      state.carouselIndex -= 1;
      slideCarousel(track);
      renderCarouselNav();
    }
  });

  nextBtn?.addEventListener('click', () => {
    if (state.carouselIndex < state.carouselTotal - state.carouselVisible) {
      state.carouselIndex += 1;
      slideCarousel(track);
      renderCarouselNav();
    }
  });

  let touchStartX = 0;

  track.addEventListener('touchstart', (e) => {
    touchStartX = e.touches[0].clientX;
  }, { passive: true });

  track.addEventListener('touchend', (e) => {
    const diff = touchStartX - e.changedTouches[0].clientX;
    if (Math.abs(diff) < 40) return;
    if (diff > 0) nextBtn?.click();
    else prevBtn?.click();
  });

  updateVisible();
  window.addEventListener('resize', debounce(updateVisible, 200));
}

function slideCarousel(track) {
  const cards = track.querySelectorAll('.pd-rel-card');
  if (!cards.length) return;

  const cardWidth = cards[0].offsetWidth + 16;
  track.style.transform = `translateX(-${state.carouselIndex * cardWidth}px)`;
}

function bindGallery() {
  const thumbsWrap = document.getElementById('galleryThumbs');
  const mainImg    = document.getElementById('galleryMainImg');
  if (!thumbsWrap || !mainImg) return;

  thumbsWrap.addEventListener('click', (e) => {
    const btn = e.target.closest('.pd-gallery__thumb-btn');
    if (!btn || !btn.dataset.imageSrc) return;

    mainImg.src = btn.dataset.imageSrc;
    thumbsWrap.querySelectorAll('.pd-gallery__thumb-btn').forEach(b => {
      b.classList.toggle('is-active', b === btn);
    });
  });
}

/* ─── 토스트 / 뱃지 ─────────────────────────── */

let toastTimer = null;

function resolveToastType(type) {
  return type === 'error' || type === 'warning' ? type : 'success';
}

function inferToastTypeFromMessage(msg, showLink) {
  const text = String(msg || '');
  if (showLink) return 'success';
  if (/생성되었|수정되었|삭제했|이동했|담았|해제되었|접수되었|완료되었|처리되었/.test(text)) return 'success';
  if (/입력|선택|로그인|필요|최소|주말|다시|가능|확인해|체크/.test(text)) return 'warning';
  if (/오류|실패|못했|없습니다|없습|않습니다|아닙니다|차단|이미|불러오지|찾을 수 없습니다/.test(text)) return 'error';
  return 'warning';
}

function getToastTypeFromPayload(payload, fallbackType) {
  if (payload && typeof payload.success === 'boolean') {
    return payload.success ? 'success' : 'error';
  }
  if (payload && typeof payload.wished === 'boolean') {
    return 'success';
  }
  return resolveToastType(fallbackType);
}

function createHandledError(code) {
  const error = new Error(code || 'HANDLED_ERROR');
  error.handled = true;
  return error;
}

function parseJsonResponse(response) {
  return response.text().then(text => {
    if (!text) return {};
    try {
      return JSON.parse(text);
    } catch (_) {
      return {};
    }
  });
}

function showToast(msg, showLink, type) {
  const toast = document.getElementById('pdToast');
  if (!toast) return;

  const toastType = resolveToastType(type || inferToastTypeFromMessage(msg, showLink));
  toast.querySelector('.pd-toast__msg').textContent = msg;
  const icon = toast.querySelector('i');
  const link = toast.querySelector('.pd-toast__link');
  if (icon) {
    icon.classList.remove('fa-check-circle', 'fa-times-circle', 'fa-exclamation-circle');
    icon.classList.add(
      toastType === 'error'
        ? 'fa-times-circle'
        : (toastType === 'warning' ? 'fa-exclamation-circle' : 'fa-check-circle')
    );
  }
  if (link) link.style.display = showLink ? '' : 'none';

  toast.classList.remove('is-success', 'is-error', 'is-warning');
  toast.classList.add('is-' + toastType);
  toast.dataset.state = toastType;
  toast.classList.add('is-visible');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove('is-visible'), 3000);
}

function setCartBadge(count) {
  const badge = document.querySelector('.gh__cart-badge');
  if (!badge) return;

  if (count > 0) {
    badge.textContent = count;
    badge.style.display = '';
  } else {
    badge.style.display = 'none';
  }
}

/* ─── 견적서 모달 ─────────────────────────── */

function openQuoteModal() {
  if (state.isOption && state.selectedItems.length === 0) {
    showToast('옵션을 선택해주세요.', false);
    return;
  }

  const totalQty = state.isOption
      ? state.selectedItems.reduce((s, i) => s + i.qty, 0)
      : state.qty;

  if (totalQty < state.minQty) {
    showToast(`최소 주문 수량은 ${state.minQty}개 이상입니다.`, false);
    return;
  }

  setupEstimateDeliveryDate();
  renderQuoteContent();
  document.getElementById('quoteModal')?.classList.add('is-open');
  document.body.style.overflow = 'hidden';
}

function closeQuoteModal() {
  document.getElementById('quoteModal')?.classList.remove('is-open');
  document.body.style.overflow = '';
}

function fmtKr(n) {
  return Number(n || 0).toLocaleString('ko-KR') + '원';
}

function isWeekendDate(date) {
  const day = date.getDay();
  return day === 0 || day === 6;
}

function parseDateValue(value) {
  if (!value) return null;

  const [year, month, day] = value.split('-').map(Number);
  if (!year || !month || !day) return null;

  const date = new Date(year, month - 1, day);
  date.setHours(0, 0, 0, 0);
  return date;
}

function formatDateValue(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function getMinEstimateDeliveryDate() {
  const date = new Date();
  date.setHours(0, 0, 0, 0);

  let passedBusinessDays = 0;

  while (passedBusinessDays < 3) {
    date.setDate(date.getDate() + 1);

    if (isWeekendDate(date)) {
      continue;
    }

    passedBusinessDays += 1;
  }

  do {
    date.setDate(date.getDate() + 1);
  } while (isWeekendDate(date));

  return date;
}

function setupEstimateDeliveryDate() {
  const input = document.getElementById('qmDeliveryDate');
  if (!input) return;

  const minDate = getMinEstimateDeliveryDate();
  input.min = formatDateValue(minDate);

  const selectedDate = parseDateValue(input.value);
  if (!selectedDate) return;

  if (isWeekendDate(selectedDate) || selectedDate < minDate) {
    input.value = '';
  }
}

function validateEstimateDeliveryDateInput() {
  const input = document.getElementById('qmDeliveryDate');
  if (!input) return false;

  const selectedDate = parseDateValue(input.value);
  const minDate = getMinEstimateDeliveryDate();

  if (!selectedDate) {
    showToast('사용 예정일을 다시 선택해주세요.', false);
    input.value = '';
    focusEstimateField(input);
    return false;
  }

  if (isWeekendDate(selectedDate)) {
    showToast('주말은 선택할 수 없습니다.', false);
    input.value = '';
    focusEstimateField(input);
    return false;
  }

  if (selectedDate < minDate) {
    showToast(`사용 예정일은 ${formatDateValue(minDate)}부터 선택 가능합니다.`, false);
    input.value = '';
    focusEstimateField(input);
    return false;
  }

  return true;
}

function splitOptionSnapshot(label) {
  return String(label || '')
      .split(/\s*\/\s*/)
      .map(value => value.trim())
      .filter(Boolean);
}

function buildPhoneNumber() {
  const tel1 = document.getElementById('qmTel1')?.value?.trim() ?? '';
  const tel2 = document.getElementById('qmTel2')?.value?.trim() ?? '';
  const tel3 = document.getElementById('qmTel3')?.value?.trim() ?? '';

  return [tel1, tel2, tel3].join('-');
}

function normalizePhoneInput(inputEl) {
  if (!inputEl) return;
  inputEl.value = String(inputEl.value || '').replace(/[^0-9]/g, '');
}

function focusEstimateField(element) {
  if (!element) return;

  element.scrollIntoView({
    behavior: 'smooth',
    block: 'center'
  });

  setTimeout(() => {
    element.focus();
  }, 80);
}

function validateEstimateForm() {
  const qmCompany      = document.getElementById('qmCompany');
  const qmContact      = document.getElementById('qmContact');
  const qmEmail        = document.getElementById('qmEmail');
  const qmTel1         = document.getElementById('qmTel1');
  const qmTel2         = document.getElementById('qmTel2');
  const qmTel3         = document.getElementById('qmTel3');
  const qmDeliveryDate = document.getElementById('qmDeliveryDate');

  if (!qmCompany?.value?.trim()) {
    showToast('기업명을 입력해주세요.', false);
    focusEstimateField(qmCompany);
    return false;
  }

  if (!qmContact?.value?.trim()) {
    showToast('담당자명을 입력해주세요.', false);
    focusEstimateField(qmContact);
    return false;
  }

  if (!qmEmail?.value?.trim()) {
    showToast('이메일을 입력해주세요.', false);
    focusEstimateField(qmEmail);
    return false;
  }

  if (!qmTel1?.value?.trim()) {
    showToast('연락처를 입력해주세요.', false);
    focusEstimateField(qmTel1);
    return false;
  }

  if (!qmTel2?.value?.trim()) {
    showToast('연락처를 입력해주세요.', false);
    focusEstimateField(qmTel2);
    return false;
  }

  if (!qmTel3?.value?.trim()) {
    showToast('연락처를 입력해주세요.', false);
    focusEstimateField(qmTel3);
    return false;
  }

  if (!qmDeliveryDate?.value) {
    showToast('사용 예정일을 선택해주세요.', false);
    focusEstimateField(qmDeliveryDate);
    return false;
  }
  if (!validateEstimateDeliveryDateInput()) {
      return false;
    }

  return true;
}

function buildEstimatePayload() {
  const root = document.querySelector('.page-content');
  const tier = getCurrentTier();

  const unitPrice   = Number(tier?.basePrice) || 0;
  const salePercent = Number(state.discountRate) || 0;
  const totalQuantity = state.isOption
      ? state.selectedItems.reduce((sum, item) => sum + item.qty, 0)
      : state.qty;
  const saleUnitPrice = Math.round(unitPrice * (1 - salePercent / 100));
  const salePrice = (unitPrice - saleUnitPrice) * totalQuantity;

  const rows = buildQuoteRows();
  const supplyPrice = rows.reduce((sum, row) => sum + row.supply, 0);
  const totalPrice  = rows.reduce((sum, row) => sum + row.total, 0);

  const multiDelivery = document.getElementById('multiDelivery')?.checked ?? false;

  return {
    companyName: document.getElementById('qmCompany')?.value?.trim() ?? '',
    managerName: document.getElementById('qmContact')?.value?.trim() ?? '',
    email: document.getElementById('qmEmail')?.value?.trim() ?? '',
    phone: buildPhoneNumber(),
    scheduleAt: document.getElementById('qmDeliveryDate')?.value ?? '',
    requestNote: document.getElementById('qmRequest')?.value?.trim() ?? '',
    multiDelivery: multiDelivery,
    product: {
      productId: Number(root?.dataset.productId) || 0,
      productName: document.querySelector('.pd-info__name')?.textContent?.trim() ?? '',
      unitPrice,
      salePercent,
      salePrice,
      totalQuantity,
      supplyPrice,
      totalPrice,
      options: state.isOption
          ? state.selectedItems.map(item => ({
            productOptionId: item.combinationId,
            optionSnapshot: splitOptionSnapshot(item.label),
            optionAddPrice: Number(item.addPrice) || 0,
            quantity: Number(item.qty) || 0,
            optionTotalPrice: (Number(item.addPrice) || 0) * (Number(item.qty) || 0),
          }))
          : []
    }
  };
}

function buildEstimatePdfPayload() {
  const rows = buildQuoteRows();
  const totalSupplyPrice = rows.reduce((sum, row) => sum + row.supply, 0);
  const totalVatPrice = rows.reduce((sum, row) => sum + row.vat, 0);
  const totalPrice = rows.reduce((sum, row) => sum + row.total, 0);

  return {
    companyName: document.getElementById('qmCompany')?.value?.trim() ?? '',
    managerName: document.getElementById('qmContact')?.value?.trim() ?? '',
    email: document.getElementById('qmEmail')?.value?.trim() ?? '',
    phone: buildPhoneNumber(),
    quoteDate: formatDateValue(new Date()),
    scheduleAt: document.getElementById('qmDeliveryDate')?.value ?? '',
    requestNote: document.getElementById('qmRequest')?.value?.trim() ?? '',
    multiDelivery: document.getElementById('multiDelivery')?.checked ?? false,
    discountRate: Number(state.discountRate) || 0,
    totalSupplyPrice,
    totalVatPrice,
    totalPrice,
    rows: rows.map((row) => ({
      name: row.name,
      quantity: Number(row.qty) || 0,
      unitPrice: Number(row.unitPrice) || 0,
      optionAddPrice: 0,
      supplyPrice: Number(row.supply) || 0,
      vatPrice: Number(row.vat) || 0,
      totalPrice: Number(row.total) || 0,
    }))
  };
}

function sanitizeFilenameSegment(value, fallback = '상품') {
  const sanitized = String(value || '')
    .trim()
    .replace(/[\\/:*?"<>|]/g, '')
    .replace(/\s+/g, '_');

  return sanitized || fallback;
}

function buildEstimatePdfFilename(payload) {
  const productName = document.querySelector('.pd-info__name')?.textContent?.trim() ?? '';
  const safeProductName = sanitizeFilenameSegment(productName);
  const datePart = String(payload?.quoteDate || formatDateValue(new Date())).replace(/-/g, '');
  return `GoodeeB2B_${safeProductName}_${datePart}.pdf`;
}

async function downloadEstimatePdf() {
  const payload = buildEstimatePdfPayload();
  const response = await fetch('/api/estimate/pageload/pdf', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(csrfHeader && csrfToken ? { [csrfHeader]: csrfToken } : {})
    },
    body: JSON.stringify(payload)
  });

  if (!response.ok) {
    let errorMessage = 'PDF 다운로드 중 오류가 발생했습니다.';

    try {
      const contentType = response.headers.get('content-type') || '';
      if (contentType.includes('application/json')) {
        const errorData = await response.json();
        errorMessage = errorData.message || errorMessage;
      } else {
        const errorText = await response.text();
        if (errorText && errorText.trim()) {
          errorMessage = errorText;
        }
      }
    } catch (e) {
    }

    throw new Error(errorMessage);
  }

  const blob = await response.blob();
  const downloadUrl = window.URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = downloadUrl;
  anchor.download = buildEstimatePdfFilename(payload);
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.URL.revokeObjectURL(downloadUrl);
}

function buildQuoteRows() {
  const tier       = getCurrentTier();
  const gradeRate  = Number(state.discountRate) || 0;
  const baseUnit   = Math.round(Number(tier.basePrice) * (1 - gradeRate / 100));
  const productName = document.querySelector('.pd-info__name')?.textContent?.trim() || '상품';
  const rows = [];

  if (!state.isOption) {
    const qty    = state.qty;
    const supply = baseUnit * qty;

    rows.push({
      name: productName,
      qty,
      unitPrice: baseUnit,
      supply,
    });
  } else {
    const totalQty   = state.selectedItems.reduce((s, i) => s + i.qty, 0);
    const baseSupply = baseUnit * totalQty;

    rows.push({
      name: productName,
      qty: totalQty,
      unitPrice: baseUnit,
      supply: baseSupply,
    });

    state.selectedItems.forEach(item => {
      const addPrice  = item.addPrice || 0;
      const addSupply = addPrice * item.qty;

      rows.push({
        name: item.label,
        qty: item.qty,
        unitPrice: addPrice,
        supply: addSupply,
      });
    });
  }

  const totalSupply = rows.reduce((sum, row) => sum + row.supply, 0);
  const totalVat = Math.round(totalSupply * 0.1);
  const vatSeeds = rows.map((row, index) => {
    const exactVat = row.supply * 0.1;
    const baseVat = Math.floor(exactVat);
    return {
      index,
      baseVat,
      fraction: exactVat - baseVat,
    };
  });
  const seededVat = vatSeeds.reduce((sum, seed) => sum + seed.baseVat, 0);
  let extraVatUnits = Math.max(0, totalVat - seededVat);
  const bonusIndexes = new Set(
    vatSeeds
      .filter(seed => seed.fraction > 0)
      .sort((a, b) => {
        if (b.fraction !== a.fraction) return b.fraction - a.fraction;
        return a.index - b.index;
      })
      .slice(0, extraVatUnits)
      .map(seed => seed.index)
  );

  rows.forEach((row, index) => {
    const baseVat = vatSeeds[index].baseVat;
    const rowVat = baseVat + (bonusIndexes.has(index) ? 1 : 0);
    row.vat = rowVat;
    row.total = row.supply + rowVat;
  });

  return rows;
}

function renderQuoteContent() {
  const now = new Date();
  const dateStr = `${now.getFullYear()}년 ${String(now.getMonth() + 1).padStart(2, '0')}월 ${String(now.getDate()).padStart(2, '0')}일`;

  const dateEl = document.getElementById('qmDate');
  if (dateEl) dateEl.textContent = dateStr;

  const rows  = buildQuoteRows();
  const tbody = document.getElementById('qmTableBody');

  if (tbody) {
    tbody.innerHTML = rows.map(r => `
      <tr>
        <td>${escHtml(r.name)}</td>
        <td>${r.qty.toLocaleString('ko-KR')}개</td>
        <td>${fmtKr(r.unitPrice)}</td>
        <td>${fmtKr(r.supply)}</td>
        <td>${fmtKr(r.vat)}</td>
        <td>${fmtKr(r.total)}</td>
      </tr>
    `).join('');
  }

  const totalSupply = rows.reduce((s, r) => s + r.supply, 0);
  const totalVat    = rows.reduce((s, r) => s + r.vat, 0);
  const totalAmount = rows.reduce((s, r) => s + r.total, 0);

  const qmFootSupply = document.getElementById('qmFootSupply');
  const qmFootVat    = document.getElementById('qmFootVat');
  const qmFootTotal  = document.getElementById('qmFootTotal');
  const qmTotalVal   = document.getElementById('qmTotalVal');
  const qmDiscountRate = document.getElementById('qmDiscountRate');

  if (qmFootSupply) qmFootSupply.textContent = fmtKr(totalSupply);
  if (qmFootVat) qmFootVat.textContent = fmtKr(totalVat);
  if (qmFootTotal) qmFootTotal.textContent = fmtKr(totalAmount);
  if (qmTotalVal) qmTotalVal.textContent = '₩' + totalAmount.toLocaleString('ko-KR');
  if (qmDiscountRate) qmDiscountRate.textContent = `${Number(state.discountRate) || 0}%`;
}

function bindQuoteModal() {
  const quoteModal = document.getElementById('quoteModal');
  const qmDeliveryDate = document.getElementById('qmDeliveryDate');
  const phoneInputs = [
    document.getElementById('qmTel1'),
    document.getElementById('qmTel2'),
    document.getElementById('qmTel3'),
  ];

  document.getElementById('quoteModalClose')?.addEventListener('click', closeQuoteModal);

  quoteModal?.addEventListener('click', e => {
    if (e.target === quoteModal) closeQuoteModal();
  });

  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') closeQuoteModal();
  });

  qmDeliveryDate?.addEventListener('change', () => {
    if (!qmDeliveryDate.value) return;
    validateEstimateDeliveryDateInput();
  });

  phoneInputs.forEach((input) => {
    input?.addEventListener('input', () => {
      normalizePhoneInput(input);
    });
  });

  document.getElementById('qmPrintBtn')?.addEventListener('click', () => {
    window.print();
  });

  document.getElementById('qmPdfBtn')?.addEventListener('click', async () => {
    if (!validateEstimateForm()) {
      return;
    }

    const pdfBtn = document.getElementById('qmPdfBtn');
    if (pdfBtn) pdfBtn.disabled = true;

    try {
      await downloadEstimatePdf();
    } catch (error) {
      showToast(error.message || 'PDF 다운로드 중 오류가 발생했습니다.', false);
    } finally {
      if (pdfBtn) pdfBtn.disabled = false;
    }
  });

  document.getElementById('qmEmailBtn')?.addEventListener('click', () => {
    const emailEl = document.getElementById('qmEmail');
    const email = emailEl?.value?.trim() ?? '';
    const company = document.getElementById('qmCompany')?.value?.trim() ?? '';
    const rows = buildQuoteRows();
    const total = rows.reduce((s, r) => s + r.total, 0);
    const subject = encodeURIComponent('[Goodee B2B] 견적서');
    const body = encodeURIComponent(
      `안녕하세요, ${company || '고객'}님\n\n최종 견적금액: ₩${total.toLocaleString('ko-KR')}\n\n자세한 내용은 첨부 견적서를 확인해주세요.`
    );

    if (!email) {
      showToast('이메일 주소를 먼저 입력해주세요.', false);
      focusEstimateField(emailEl);
      return;
    }

    window.location.href = `mailto:${email}?subject=${subject}&body=${body}`;
  });

  document.getElementById('qmOrderBtn')?.addEventListener('click', async () => {
    if (!validateEstimateForm()) {
      return;
    }

    const orderBtn = document.getElementById('qmOrderBtn');
    if (orderBtn) orderBtn.disabled = true;

    try {
      const payload = buildEstimatePayload();

      const response = await fetch('/api/quote/request', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(csrfHeader && csrfToken ? { [csrfHeader]: csrfToken } : {})
        },
        body: JSON.stringify(payload)
      });

      const contentType = response.headers.get('content-type') || '';
      const isJson = contentType.includes('application/json');
      let responseData = null;

      if (isJson) {
        try {
          responseData = await response.json();
        } catch (e) {
        }
      }

      if (response.status === 401 || response.status === 403) {
        showToast(responseData?.message || '로그인이 필요합니다.', false);
        return;
      }

      if (!response.ok || responseData?.success === false) {
        let errorMessage = responseData?.message || '견적서 접수 중 오류가 발생했습니다.';

        if (!isJson) {
          try {
            const errorText = await response.text();
            if (errorText && errorText.trim()) {
              errorMessage = errorText;
            }
          } catch (e) {
          }
        }

        throw new Error(errorMessage);
      }

      showToast(responseData?.message || '견적서가 접수되었습니다.', false);
      closeQuoteModal();
    } catch (error) {
      showToast(error.message || '견적서 접수 중 오류가 발생했습니다.', false);
    } finally {
      if (orderBtn) orderBtn.disabled = false;
    }
  });
}

/* ─── 초기화 ────────────────────────────────── */

function init() {
  const root = document.querySelector('.page-content');
  if (!root) return;

  const wishBtn      = document.getElementById('wishBtn');
  const basePrice    = Number(root.dataset.basePrice) || 0;
  const discountRate = Number(root.dataset.discountRate);
  const minQty       = Number(root.dataset.moq) || 1;
  const isOption     = root.dataset.isOption === 'true';
  const dto          = window.__PRODUCT_DETAIL__ || {};

  state.isOption     = isOption;
  state.minQty       = minQty;
  state.discountRate = isFinite(discountRate) ? discountRate : 0;

  if (dto.wished !== undefined && dto.wished !== null) {
    state.isWished = dto.wished === true || String(dto.wished).toLowerCase() === 'true';
  } else {
    state.isWished = String(wishBtn?.dataset.wished || '').toLowerCase() === 'true';
  }

  const qtyInput = document.getElementById('qtyInput');
  if (qtyInput) state.qty = Number(qtyInput.value) || minQty;

  const tiers = parseTiersFromProductData(basePrice, minQty);
  state.priceTiers = tiers;
  renderTierTable(tiers);

  saveRecentProduct();
  setupEstimateDeliveryDate();
  bindEvents();
  render();
  bindQuoteModal();
}

document.addEventListener('DOMContentLoaded', init);
