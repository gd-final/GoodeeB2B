'use strict';

(function () {

  const root           = document.getElementById('cartGroupList');
  const checkAllEl     = document.getElementById('cartCheckAll');
  const delSelBtn      = document.getElementById('cartDeleteSelectedBtn');
  const osProductPrice = document.getElementById('osProductPrice');
  const osTotal        = document.getElementById('osTotal');
  const osCount        = document.getElementById('osCount');
  const orderBtn       = document.getElementById('cartOrderBtn');
  const toast          = document.getElementById('cartToast');

  if (!root) return;

  const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content ?? '';
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content ?? 'X-CSRF-TOKEN';

  function jsonHeaders() {
    return {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      [csrfHeader]: csrfToken,
    };
  }

  function csrfOnlyHeaders() {
    return { [csrfHeader]: csrfToken };
  }

  function fmt(n) {
    return '₩' + Number(n || 0).toLocaleString('ko-KR') + '원';
  }

  function parseWon(text) {
    return parseInt((text ?? '0').replace(/[^0-9]/g, ''), 10) || 0;
  }

  function escapeHtml(v) {
    return String(v)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }

  function normalizeWishMsg(msg) {
    return String(msg || '')
      .replaceAll('찜', '관심상품')
      .replaceAll('폴더', '그룹');
  }

  /* ── 전체 선택 ── */
  function getProductChecks() {
    return [...root.querySelectorAll('.cart-product-check')];
  }

  function syncCheckAll() {
    const checks = getProductChecks();
    const cnt = checks.filter(c => c.checked).length;

    if (checkAllEl) {
      checkAllEl.checked = checks.length > 0 && cnt === checks.length;
      checkAllEl.indeterminate = cnt > 0 && cnt < checks.length;
    }
    if (delSelBtn) delSelBtn.disabled = cnt === 0;

    recalcSummary();
  }

  checkAllEl?.addEventListener('change', () => {
    getProductChecks().forEach(c => { c.checked = checkAllEl.checked; });
    syncCheckAll();
  });

  root.addEventListener('change', e => {
    if (e.target.matches('.cart-product-check')) {
      syncCheckAll();
    }
  });
  const qtyDebounceMap = new Map();
  const qtyPendingMap = new Map();

function debounce(callback, delay) {
  let timer = null;

  function debounced(...args) {
    clearTimeout(timer);
    timer = setTimeout(() => callback.apply(this, args), delay);
  }

  debounced.cancel = function () {
    clearTimeout(timer);
  };

  return debounced;
}

  function getQtyDebounce(cartItemId) {
    if (!qtyDebounceMap.has(cartItemId)) {
      qtyDebounceMap.set(
        cartItemId,
        debounce((ctrl, quantity) => {
          patchCartItemQuantity(ctrl, quantity);
        }, 1000)
      );
    }
    return qtyDebounceMap.get(cartItemId);
  }

    function normalizeQuantity(value) {
      const qty = parseInt(value, 10);
      if (isNaN(qty) || qty < 1) return 1;
      if (qty > 300000) return 300000;
      return qty;
    }

  function getCartItemIdFromCtrl(ctrl) {
    const row = ctrl?.closest('.cart-detail-table__option');
    return Number(row?.dataset.cartItemId || 0);
  }

  async function patchCartItemQuantity(ctrl, quantity) {
    const cartItemId = getCartItemIdFromCtrl(ctrl);
    if (!cartItemId) {
      showToast('장바구니 항목 정보를 찾을 수 없습니다.');
      return;
    }

    const key = String(cartItemId);
    const prevRequestId = qtyPendingMap.get(key) || 0;
    const requestId = prevRequestId + 1;
    qtyPendingMap.set(key, requestId);

    try {
      const res = await fetch('/api/cart/items', {
        method: 'PATCH',
        headers: jsonHeaders(),
        body: JSON.stringify({
          cartItemId: cartItemId,
          quantity: quantity
        })
      });

      if (!res.ok) {
        throw new Error('수량 변경 실패');
      }

      // 가장 마지막 요청만 유효 처리
      if (qtyPendingMap.get(key) !== requestId) return;

    } catch (e) {
      showToast('수량 변경에 실패했습니다.');
    }
  }


  /* ── 주문 예상 금액 패널 재계산 ── */
function recalcSummary() {
  let subtotal = 0;
  let total = 0;
  let count = 0;

  root.querySelectorAll('.cart-group').forEach(group => {
    const check = group.querySelector('.cart-product-check');
    if (!check?.checked) return;

    count++;

    const subtotalEl = group.querySelector('.cart-detail-table__foot-subtotal .cart-detail-table__foot-val');
    const totalEl    = group.querySelector('.cart-detail-table__foot-total .cart-detail-table__foot-val');

    subtotal += parseWon(subtotalEl?.textContent);
    total    += parseWon(totalEl?.textContent);
  });

  if (osProductPrice) osProductPrice.textContent = fmt(subtotal);
  if (osTotal)        osTotal.textContent        = fmt(total);
  if (osCount)        osCount.textContent        = count;
  if (orderBtn)       orderBtn.disabled          = count === 0;
}

  /* ── 견적서 wizard ── */
  const quoteModal             = document.getElementById('quoteModal');
  const quoteModalCloseBtn     = document.getElementById('quoteModalClose');
  const quoteNavPrevBtn        = document.getElementById('quoteNavPrev');
  const quoteNavNextBtn        = document.getElementById('quoteNavNext');
  const quotePageInfoEl        = document.getElementById('cartQuotePageInfo');
  const quoteProductNameEl     = document.getElementById('cartQuoteProductName');
  const quoteConfirmWrap       = document.getElementById('cartQuoteConfirm');
  const quoteEmailBtn          = document.getElementById('qmEmailBtn');
  const quotePdfBtn            = document.getElementById('qmPdfBtn');
  const quotePrintBtn          = document.getElementById('qmPrintBtn');
  const quoteSubmitBtn         = document.getElementById('qmOrderBtn');
  const quoteDiscountRateEl    = document.getElementById('qmDiscountRate');
  const quoteCompanyInput      = document.getElementById('qmCompany');
  const quoteContactInput      = document.getElementById('qmContact');
  const quoteEmailInput        = document.getElementById('qmEmail');
  const quoteTel1Input         = document.getElementById('qmTel1');
  const quoteTel2Input         = document.getElementById('qmTel2');
  const quoteTel3Input         = document.getElementById('qmTel3');
  const quoteDeliveryDateInput = document.getElementById('qmDeliveryDate');
  const quoteRequestInput      = document.getElementById('qmRequest');
  const quoteMultiDelivery     = document.getElementById('multiDelivery');

  const quoteWizardState = {
    isOpen: false,
    isSubmitting: false,
    currentIndex: 0,
    groups: [],
    commonDraft: {
      companyName: '',
      managerName: '',
      email: '',
      phone1: '',
      phone2: '',
      phone3: ''
    }
  };

  function initCommonDraftFromRenderedValues() {
    quoteWizardState.commonDraft.companyName = quoteCompanyInput?.value?.trim() ?? '';
    quoteWizardState.commonDraft.managerName = quoteContactInput?.value?.trim() ?? '';
    quoteWizardState.commonDraft.email = quoteEmailInput?.value?.trim() ?? '';
    quoteWizardState.commonDraft.phone1 = quoteTel1Input?.value?.trim() ?? '';
    quoteWizardState.commonDraft.phone2 = quoteTel2Input?.value?.trim() ?? '';
    quoteWizardState.commonDraft.phone3 = quoteTel3Input?.value?.trim() ?? '';
  }

  function delay(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  function getCurrentWizardGroup() {
    return quoteWizardState.groups[quoteWizardState.currentIndex] ?? null;
  }

  function splitOptionSnapshot(label) {
    return String(label || '')
      .split(/\s*\/\s*/)
      .map(value => value.trim())
      .filter(Boolean);
  }

  function buildPhoneNumberFromDraft(commonDraft) {
    return [commonDraft.phone1, commonDraft.phone2, commonDraft.phone3].join('-');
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
      if (isWeekendDate(date)) continue;
      passedBusinessDays += 1;
    }

    do {
      date.setDate(date.getDate() + 1);
    } while (isWeekendDate(date));

    return date;
  }

  function setupEstimateDeliveryDate() {
    if (!quoteDeliveryDateInput) return;

    const minDate = getMinEstimateDeliveryDate();
    quoteDeliveryDateInput.min = formatDateValue(minDate);

    const selectedDate = parseDateValue(quoteDeliveryDateInput.value);
    if (!selectedDate) return;

    if (isWeekendDate(selectedDate) || selectedDate < minDate) {
      quoteDeliveryDateInput.value = '';
    }
  }

  function isValidDeliveryDateValue(value) {
    const selectedDate = parseDateValue(value);
    if (!selectedDate) return false;
    if (isWeekendDate(selectedDate)) return false;
    return selectedDate >= getMinEstimateDeliveryDate();
  }

  function focusEstimateField(element) {
    if (!element) return;
    element.scrollIntoView({ behavior: 'smooth', block: 'center' });
    setTimeout(() => element.focus(), 80);
  }

  function validateEstimateDeliveryDateInput() {
    if (!quoteDeliveryDateInput) return false;

    const selectedDate = parseDateValue(quoteDeliveryDateInput.value);
    const minDate = getMinEstimateDeliveryDate();

    if (!selectedDate) {
      showToast('사용 예정일을 다시 선택해주세요.');
      quoteDeliveryDateInput.value = '';
      focusEstimateField(quoteDeliveryDateInput);
      return false;
    }

    if (isWeekendDate(selectedDate)) {
      showToast('주말은 선택할 수 없습니다.');
      quoteDeliveryDateInput.value = '';
      focusEstimateField(quoteDeliveryDateInput);
      return false;
    }

    if (selectedDate < minDate) {
      showToast(`사용 예정일은 ${formatDateValue(minDate)}부터 선택 가능합니다.`);
      quoteDeliveryDateInput.value = '';
      focusEstimateField(quoteDeliveryDateInput);
      return false;
    }

    return true;
  }

  function getCurrentTierBasePrice(group, totalQty) {
    const rows = [...group.querySelectorAll('.cart-tier-table tbody tr')];
    if (!rows.length) return Number(group.dataset.price || 0);

    let tierPrice = null;
    for (const row of rows) {
      const cells = row.querySelectorAll('td');
      const min = parseInt(cells[0]?.textContent ?? '0', 10);
      const price = parseWon(cells[1]?.textContent);
      if (totalQty >= min) tierPrice = price;
    }

    if (tierPrice == null) return Number(group.dataset.price || 0);
    return tierPrice;
  }

  function getGroupTotalQuantity(group) {
    return [...group.querySelectorAll('.cart-qty-ctrl__input')]
      .reduce((sum, input) => sum + (parseInt(input.value, 10) || 0), 0);
  }

  function parseProductOptionId(row) {
    const value = row.dataset.productOptionId;
    if (value == null || value === '') return null;
    const num = Number(value);
    return Number.isFinite(num) ? num : null;
  }

  function parseTierRange(text) {
    const normalized = String(text || '').replace(/\s+/g, '');
    const numbers = (normalized.match(/\d+/g) || []).map(Number);

    if (!numbers.length) return { min: 1, max: Infinity };
    if (normalized.includes('이상')) return { min: numbers[0], max: Infinity };
    if (numbers.length >= 2) return { min: numbers[0], max: numbers[1] };
    return { min: numbers[0], max: numbers[0] };
  }

  function getAppliedTierPrice(group, totalQty) {
    const rows = [...group.querySelectorAll('.cart-tier-table tbody tr')];
    if (!rows.length) return Number(group.dataset.price || 0);

    const tiers = rows.map(row => {
      const cells = row.querySelectorAll('td');
      const range = parseTierRange(cells[0]?.textContent ?? '');
      return {
        min: range.min,
        max: range.max,
        price: parseWon(cells[1]?.textContent),
      };
    });

    const matchedTier = tiers.find(tier => totalQty >= tier.min && totalQty <= tier.max);
    if (matchedTier) return matchedTier.price;

    return Number(group.dataset.price || 0);
  }

  function getGroupOptionState(group) {
    return [...group.querySelectorAll('.cart-detail-table__option')].map(row => {
      const quantity = normalizeQuantity(row.querySelector('.cart-qty-ctrl__input')?.value);
      const optionAddPrice = Number(row.dataset.optionAddPrice || 0);
      const optionLabel = (row.dataset.optionLabel || row.querySelector('.cart-opt-row__name span')?.textContent || '기본').trim();

      return {
        row,
        cartItemId: Number(row.dataset.cartItemId || 0),
        productOptionId: parseProductOptionId(row),
        optionLabel,
        optionSnapshot: splitOptionSnapshot(optionLabel),
        optionAddPrice,
        quantity,
        optionTotalPrice: optionAddPrice * quantity,
      };
    });
  }

  function calculateGroupPricing(group) {
    const options = getGroupOptionState(group);
    const totalQuantity = options.reduce((sum, option) => sum + option.quantity, 0);
    const unitPrice = getAppliedTierPrice(group, totalQuantity);
    const salePercent = Number(group.dataset.discountRate || 0);
    const salePrice = Math.round(unitPrice * (1 - (salePercent / 100)));
    const optionSum = options.reduce((sum, option) => sum + option.optionTotalPrice, 0);
    const supplyPrice = (salePrice * totalQuantity) + optionSum;
    const totalPrice = Math.round(supplyPrice * 1.1);

    return {
      unitPrice,
      salePercent,
      salePrice,
      totalQuantity,
      optionSum,
      supplyPrice,
      totalPrice,
      options,
    };
  }

  function buildGroupSnapshot(group) {
    const pricing = calculateGroupPricing(group);

    return {
      productId: Number(group.dataset.productId || 0),
      productName: (group.dataset.productName || group.querySelector('.cart-card__name')?.textContent || '').trim(),
      unitPrice: pricing.unitPrice,
      salePercent: pricing.salePercent,
      salePrice: pricing.salePrice,
      totalQuantity: pricing.totalQuantity,
      supplyPrice: pricing.supplyPrice,
      totalPrice: pricing.totalPrice,
      options: pricing.options,
      draft: {
        scheduleAt: '',
        requestNote: '',
        multiDelivery: false,
        completed: false,
        confirmed: false,
      }
    };
  }

  function buildSelectedGroupSnapshots() {
    return getProductChecks()
      .filter(check => check.checked)
      .map(check => check.closest('.cart-group'))
      .filter(Boolean)
      .map(buildGroupSnapshot);
  }

  function getSelectedGroups() {
    return getProductChecks()
      .filter(check => check.checked)
      .map(check => check.closest('.cart-group'))
      .filter(Boolean);
  }

  function hasMinQuantityViolation(group) {
    const moq = parseInt(group?.dataset.moq ?? '0', 10);
    if (!(moq > 0)) return false;
    return calculateGroupPricing(group).totalQuantity < moq;
  }

  function renderQuoteTodayDate() {
    const dateEl = document.getElementById('qmDate');
    if (!dateEl) return;
    const now = new Date();
    const text = `${now.getFullYear()}년 ${String(now.getMonth() + 1).padStart(2, '0')}월 ${String(now.getDate()).padStart(2, '0')}일`;
    dateEl.textContent = text;
  }

  function isCommonDraftValid() {
    const common = quoteWizardState.commonDraft;
    return Boolean(
      common.companyName.trim() &&
      common.managerName.trim() &&
      common.email.trim() &&
      common.phone1.trim() &&
      common.phone2.trim() &&
      common.phone3.trim()
    );
  }

  function isGroupDraftCompleted(groupSnapshot) {
    return isCommonDraftValid() && isValidDeliveryDateValue(groupSnapshot.draft.scheduleAt);
  }

  function recomputeAllDraftCompletion() {
    quoteWizardState.groups.forEach(groupSnapshot => {
      groupSnapshot.draft.completed = isGroupDraftCompleted(groupSnapshot);
    });
  }

  function isAllDraftCompleted() {
    return quoteWizardState.groups.length > 0
      && quoteWizardState.groups.every(groupSnapshot => groupSnapshot.draft.completed === true);
  }

  function isAllConfirmed() {
    return quoteWizardState.groups.length > 0
      && quoteWizardState.groups.every(groupSnapshot => groupSnapshot.draft.confirmed === true);
  }

  function updateWizardButtons() {
    const total = quoteWizardState.groups.length;
    if (total === 0) {
      if (quoteNavPrevBtn) quoteNavPrevBtn.disabled = true;
      if (quoteNavNextBtn) quoteNavNextBtn.disabled = true;
      if (quoteEmailBtn) quoteEmailBtn.disabled = true;
      if (quotePdfBtn) quotePdfBtn.disabled = true;
      if (quotePrintBtn) quotePrintBtn.disabled = true;
      if (quoteSubmitBtn) quoteSubmitBtn.disabled = true;
      return;
    }

    const isFirst = quoteWizardState.currentIndex === 0;
    const isLast = quoteWizardState.currentIndex === total - 1;
    const canSubmit = !quoteWizardState.isSubmitting;

    if (quoteNavPrevBtn) {
      quoteNavPrevBtn.disabled = isFirst || quoteWizardState.isSubmitting;
    }
    if (quoteNavNextBtn) {
      quoteNavNextBtn.disabled = isLast || quoteWizardState.isSubmitting;
    }
    if (quoteEmailBtn) quoteEmailBtn.disabled = quoteWizardState.isSubmitting;
    if (quotePdfBtn) quotePdfBtn.disabled = quoteWizardState.isSubmitting;
    if (quotePrintBtn) quotePrintBtn.disabled = quoteWizardState.isSubmitting;
    if (quoteSubmitBtn) {
      quoteSubmitBtn.disabled = !canSubmit;
    }
  }

  function renderConfirmationMatrix() {
    if (!quoteConfirmWrap) return;
    const total = quoteWizardState.groups.length;
    const currentIndex = quoteWizardState.currentIndex;
    const currentGroup = quoteWizardState.groups[currentIndex];
    if (total === 0) {
      quoteConfirmWrap.innerHTML = '';
      return;
    }

    if (!currentGroup) {
      quoteConfirmWrap.innerHTML = '';
      return;
    }

    const checked = currentGroup.draft.confirmed ? 'checked' : '';
    quoteConfirmWrap.innerHTML = `
      <div class="cart-quote-confirm__item">
        <div class="cart-quote-confirm__name-text">본 상품의 견적 내용을 확인했습니다.</div>
        <div class="cart-quote-confirm__check-row">
          <label class="cart-quote-confirm__check is-active">
            <input type="checkbox" data-quote-confirm-index="${currentIndex}" ${checked}>
            <span>${currentIndex + 1}/${total}</span>
          </label>
          <span class="tooltip-wrap cart-quote-confirm__hint">
            <i class="fas fa-info-circle tooltip-icon"></i>
            <span class="tooltip-box tooltip-box--sm tooltip-box--right">
              <strong>안내</strong>
              모든 선택된 상품의 견적서가 작성완료되어야 접수가능합니다.
            </span>
          </span>
        </div>
      </div>
    `;
  }

  function fmtKr(n) {
    return Number(n || 0).toLocaleString('ko-KR') + '원';
  }

  function buildQuoteRowsForGroup(groupSnapshot) {
    const rows = [];
    const baseSupply = groupSnapshot.salePrice * groupSnapshot.totalQuantity;

    rows.push({
      name: groupSnapshot.productName,
      qty: groupSnapshot.totalQuantity,
      unitPrice: groupSnapshot.salePrice,
      supply: baseSupply,
    });

    groupSnapshot.options
      .filter(option => option.productOptionId !== null)
      .forEach(option => {
        rows.push({
          name: option.optionLabel || '옵션',
          qty: option.quantity,
          unitPrice: option.optionAddPrice,
          supply: option.optionTotalPrice,
        });
      });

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

  function renderQuoteRows(groupSnapshot) {
    const rows = buildQuoteRowsForGroup(groupSnapshot);
    const tbody = document.getElementById('qmTableBody');
    if (tbody) {
      tbody.innerHTML = rows.map(row => `
        <tr>
          <td>${escapeHtml(row.name)}</td>
          <td>${row.qty.toLocaleString('ko-KR')}개</td>
          <td>${fmtKr(row.unitPrice)}</td>
          <td>${fmtKr(row.supply)}</td>
          <td>${fmtKr(row.vat)}</td>
          <td>${fmtKr(row.total)}</td>
        </tr>
      `).join('');
    }

    const totalSupply = rows.reduce((sum, row) => sum + row.supply, 0);
    const totalVat = rows.reduce((sum, row) => sum + row.vat, 0);
    const totalAmount = rows.reduce((sum, row) => sum + row.total, 0);

    const qmFootSupply = document.getElementById('qmFootSupply');
    const qmFootVat = document.getElementById('qmFootVat');
    const qmFootTotal = document.getElementById('qmFootTotal');
    const qmTotalVal = document.getElementById('qmTotalVal');

    if (qmFootSupply) qmFootSupply.textContent = fmtKr(totalSupply);
    if (qmFootVat) qmFootVat.textContent = fmtKr(totalVat);
    if (qmFootTotal) qmFootTotal.textContent = fmtKr(totalAmount);
    if (qmTotalVal) qmTotalVal.textContent = '₩' + totalAmount.toLocaleString('ko-KR');
  }

  function renderWizardPage() {
    const currentGroup = getCurrentWizardGroup();
    if (!currentGroup) return;

    if (quotePageInfoEl) {
      quotePageInfoEl.textContent = `${quoteWizardState.currentIndex + 1}/${quoteWizardState.groups.length}`;
    }
    if (quoteProductNameEl) {
      quoteProductNameEl.textContent = currentGroup.productName;
    }
    if (quoteDiscountRateEl) {
      quoteDiscountRateEl.textContent = `${currentGroup.salePercent}%`;
    }

    if (quoteCompanyInput) quoteCompanyInput.value = quoteWizardState.commonDraft.companyName;
    if (quoteContactInput) quoteContactInput.value = quoteWizardState.commonDraft.managerName;
    if (quoteEmailInput) quoteEmailInput.value = quoteWizardState.commonDraft.email;
    if (quoteTel1Input) quoteTel1Input.value = quoteWizardState.commonDraft.phone1;
    if (quoteTel2Input) quoteTel2Input.value = quoteWizardState.commonDraft.phone2;
    if (quoteTel3Input) quoteTel3Input.value = quoteWizardState.commonDraft.phone3;

    if (quoteDeliveryDateInput) quoteDeliveryDateInput.value = currentGroup.draft.scheduleAt;
    if (quoteRequestInput) quoteRequestInput.value = currentGroup.draft.requestNote;
    if (quoteMultiDelivery) quoteMultiDelivery.checked = currentGroup.draft.multiDelivery;

    renderQuoteTodayDate();
    setupEstimateDeliveryDate();

    if (quoteDeliveryDateInput) {
      currentGroup.draft.scheduleAt = quoteDeliveryDateInput.value;
    }

    renderQuoteRows(currentGroup);
    recomputeAllDraftCompletion();
    renderConfirmationMatrix();
    updateWizardButtons();
  }

  function syncCommonDraftFromInputs() {
    quoteWizardState.commonDraft.companyName = quoteCompanyInput?.value?.trim() ?? '';
    quoteWizardState.commonDraft.managerName = quoteContactInput?.value?.trim() ?? '';
    quoteWizardState.commonDraft.email = quoteEmailInput?.value?.trim() ?? '';
    quoteWizardState.commonDraft.phone1 = quoteTel1Input?.value?.trim() ?? '';
    quoteWizardState.commonDraft.phone2 = quoteTel2Input?.value?.trim() ?? '';
    quoteWizardState.commonDraft.phone3 = quoteTel3Input?.value?.trim() ?? '';
    recomputeAllDraftCompletion();
    renderConfirmationMatrix();
    updateWizardButtons();
  }

  function syncCurrentDraftFromInputs() {
    const currentGroup = getCurrentWizardGroup();
    if (!currentGroup) return;

    currentGroup.draft.scheduleAt = quoteDeliveryDateInput?.value ?? '';
    currentGroup.draft.requestNote = quoteRequestInput?.value?.trim() ?? '';
    currentGroup.draft.multiDelivery = quoteMultiDelivery?.checked ?? false;
    currentGroup.draft.completed = isGroupDraftCompleted(currentGroup);
    renderConfirmationMatrix();
    updateWizardButtons();
  }

  function getFirstMissingFieldInfo(targetIndex = quoteWizardState.currentIndex) {
    const common = quoteWizardState.commonDraft;
    const currentGroup = quoteWizardState.groups[targetIndex];
    if (!currentGroup) return null;

    if (!common.companyName.trim()) return { element: quoteCompanyInput, message: '기업명을 입력해주세요.' };
    if (!common.managerName.trim()) return { element: quoteContactInput, message: '담당자명을 입력해주세요.' };
    if (!common.email.trim()) return { element: quoteEmailInput, message: '이메일을 입력해주세요.' };
    if (!common.phone1.trim()) return { element: quoteTel1Input, message: '연락처를 입력해주세요.' };
    if (!common.phone2.trim()) return { element: quoteTel2Input, message: '연락처를 입력해주세요.' };
    if (!common.phone3.trim()) return { element: quoteTel3Input, message: '연락처를 입력해주세요.' };
    if (!currentGroup.draft.scheduleAt) return { element: quoteDeliveryDateInput, message: '사용 예정일을 선택해주세요.' };
    if (!isValidDeliveryDateValue(currentGroup.draft.scheduleAt)) {
      return { element: quoteDeliveryDateInput, message: '사용 예정일을 다시 확인해주세요.' };
    }
    return null;
  }

  function focusFirstMissingField(targetIndex = quoteWizardState.currentIndex) {
    const missing = getFirstMissingFieldInfo(targetIndex);
    if (!missing) return;
    focusEstimateField(missing.element);
  }

  function normalizePhoneInput(inputEl) {
    if (!inputEl) return;
    inputEl.value = String(inputEl.value || '').replace(/[^0-9]/g, '').slice(0, 4);
  }

  function openQuoteWizardModal() {
    if (!quoteModal) return;
    if (quoteWizardState.isOpen) return;
    if (quoteWizardState.isSubmitting) return;

    const selectedGroups = getSelectedGroups();
    if (selectedGroups.length === 0) {
      showToast('견적서를 작성할 상품을 선택해주세요.');
      return;
    }

    if (selectedGroups.some(hasMinQuantityViolation)) {
      showToast('최소 수량을 만족하지 않습니다.');
      return;
    }

    const snapshots = selectedGroups.map(buildGroupSnapshot);

    quoteWizardState.groups = snapshots;
    quoteWizardState.currentIndex = 0;
    quoteWizardState.isOpen = true;
    quoteWizardState.isSubmitting = false;

    initCommonDraftFromRenderedValues();
    recomputeAllDraftCompletion();
    renderWizardPage();

    quoteModal.classList.add('is-open');
    quoteModal.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
  }

  function closeQuoteWizardModal(force = false) {
    if (!quoteModal) return;
    if (!quoteWizardState.isOpen) return;
    if (quoteWizardState.isSubmitting && !force) return;

    quoteModal.classList.remove('is-open');
    quoteModal.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';

    quoteWizardState.isOpen = false;
    quoteWizardState.currentIndex = 0;
    quoteWizardState.groups = [];
    if (quoteConfirmWrap) quoteConfirmWrap.innerHTML = '';
  }

  function goToWizardPage(index, options = {}) {
    if (index < 0 || index >= quoteWizardState.groups.length) return;
    if (quoteWizardState.isSubmitting && !options.force) return;
    if (!options.skipSync) {
      syncCurrentDraftFromInputs();
    }
    quoteWizardState.currentIndex = index;
    renderWizardPage();
  }

  function buildEstimatePayloadForGroup(groupSnapshot) {
    const common = quoteWizardState.commonDraft;
    const saleUnitPrice = Math.round(groupSnapshot.unitPrice * (1 - groupSnapshot.salePercent / 100));
    const totalDiscountPrice = (groupSnapshot.unitPrice - saleUnitPrice) * groupSnapshot.totalQuantity;

    return {
      companyName: common.companyName,
      managerName: common.managerName,
      email: common.email,
      phone: buildPhoneNumberFromDraft(common),
      scheduleAt: groupSnapshot.draft.scheduleAt,
      requestNote: groupSnapshot.draft.requestNote,
      multiDelivery: groupSnapshot.draft.multiDelivery,
      product: {
        productId: groupSnapshot.productId,
        productName: groupSnapshot.productName,
        unitPrice: groupSnapshot.unitPrice,
        salePercent: groupSnapshot.salePercent,
        salePrice: totalDiscountPrice,
        totalQuantity: groupSnapshot.totalQuantity,
        supplyPrice: groupSnapshot.supplyPrice,
        totalPrice: groupSnapshot.totalPrice,
        finalTotalPrice: groupSnapshot.totalPrice,
        options: groupSnapshot.options
          .filter(option => option.productOptionId !== null)
          .map(option => ({
            productOptionId: option.productOptionId,
            optionSnapshot: option.optionSnapshot,
            optionAddPrice: option.optionAddPrice,
            quantity: option.quantity,
            optionTotalPrice: option.optionTotalPrice,
          }))
      }
    };
  }

  function buildEstimatePdfPayloadForGroup(groupSnapshot) {
    const common = quoteWizardState.commonDraft;
    const rows = buildQuoteRowsForGroup(groupSnapshot);
    const totalSupplyPrice = rows.reduce((sum, row) => sum + row.supply, 0);
    const totalVatPrice = rows.reduce((sum, row) => sum + row.vat, 0);
    const totalPrice = rows.reduce((sum, row) => sum + row.total, 0);

    return {
      companyName: common.companyName,
      managerName: common.managerName,
      email: common.email,
      phone: buildPhoneNumberFromDraft(common),
      quoteDate: formatDateValue(new Date()),
      scheduleAt: groupSnapshot.draft.scheduleAt,
      requestNote: groupSnapshot.draft.requestNote,
      multiDelivery: groupSnapshot.draft.multiDelivery,
      discountRate: groupSnapshot.salePercent,
      totalSupplyPrice,
      totalVatPrice,
      totalPrice,
      finalTotalPrice: totalPrice,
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

  function buildEstimatePdfFilename(groupSnapshot, payload) {
    const safeProductName = sanitizeFilenameSegment(groupSnapshot?.productName);
    const datePart = String(payload?.quoteDate || formatDateValue(new Date())).replace(/-/g, '');
    return `GoodeeB2B_${safeProductName}_${datePart}.pdf`;
  }

  function isHtmlLikeResponse(text) {
    const normalized = String(text || '').trim().toLowerCase();
    return normalized.startsWith('<!doctype html')
      || normalized.startsWith('<html')
      || normalized.includes('<body')
      || normalized.includes('<form');
  }

  async function parseJsonSafe(response) {
    try {
      return await response.json();
    } catch {
      return null;
    }
  }

  async function parseTextSafe(response) {
    try {
      return await response.text();
    } catch {
      return '';
    }
  }

  function extractMessageFromJson(data, fallbackMessage) {
    if (data == null) return fallbackMessage;
    if (typeof data === 'string' && data.trim()) return data;
    if (typeof data === 'number') return '';
    if (typeof data === 'object') {
      if (typeof data.message === 'string' && data.message.trim()) return data.message;
      if (data.error && typeof data.error === 'string' && data.error.trim()) return data.error;
    }
    return fallbackMessage;
  }

  async function submitSingleEstimate(payload) {
    const response = await fetch('/api/quote/request', {
      method: 'POST',
      headers: jsonHeaders(),
      body: JSON.stringify(payload)
    });

    const responseUrl = String(response.url || '').toLowerCase();
    const contentType = String(response.headers.get('content-type') || '').toLowerCase();
    const isJson = contentType.includes('application/json');
    const redirectedToLogin = response.redirected && responseUrl.includes('/login');

    if (response.status === 401 || response.status === 403 || redirectedToLogin) {
      if (isJson) {
        const data = await parseJsonSafe(response);
        throw new Error(extractMessageFromJson(data, '로그인이 필요합니다.'));
      }
      throw new Error('로그인이 필요합니다.');
    }

    if (!response.ok) {
      if (isJson) {
        const data = await parseJsonSafe(response);
        throw new Error(extractMessageFromJson(data, '견적서 접수 중 오류가 발생했습니다.'));
      }

      const text = await parseTextSafe(response);
      if (isHtmlLikeResponse(text)) {
        throw new Error('로그인 페이지로 이동되어 요청이 실패했습니다.');
      }
      throw new Error(text.trim() || '견적서 접수 중 오류가 발생했습니다.');
    }

    if (!isJson) {
      const text = await parseTextSafe(response);
      if (isHtmlLikeResponse(text) || responseUrl.includes('/login')) {
        throw new Error('로그인 페이지 응답이 반환되어 요청이 실패했습니다.');
      }
      throw new Error('JSON 응답이 아니어서 요청을 실패로 처리했습니다.');
    }

    const data = await parseJsonSafe(response);
    if (data == null) {
      throw new Error('JSON 응답 파싱에 실패했습니다.');
    }
    if (typeof data === 'object' && data.success === false) {
      throw new Error(extractMessageFromJson(data, '견적서 접수에 실패했습니다.'));
    }
  }

  async function downloadSingleEstimatePdf(groupSnapshot) {
    const payload = buildEstimatePdfPayloadForGroup(groupSnapshot);
    const response = await fetch('/api/estimate/pageload/pdf', {
      method: 'POST',
      headers: jsonHeaders(),
      body: JSON.stringify(payload)
    });

    const responseUrl = String(response.url || '').toLowerCase();
    const contentType = String(response.headers.get('content-type') || '').toLowerCase();
    const redirectedToLogin = response.redirected && responseUrl.includes('/login');

    if (response.status === 401 || response.status === 403 || redirectedToLogin) {
      throw new Error('로그인이 필요합니다.');
    }

    if (!response.ok) {
      if (contentType.includes('application/json')) {
        const data = await parseJsonSafe(response);
        throw new Error(extractMessageFromJson(data, 'PDF 다운로드 중 오류가 발생했습니다.'));
      }

      const text = await parseTextSafe(response);
      if (isHtmlLikeResponse(text)) {
        throw new Error('로그인 페이지로 이동되어 요청이 실패했습니다.');
      }
      throw new Error(text.trim() || 'PDF 다운로드 중 오류가 발생했습니다.');
    }

    const blob = await response.blob();
    const downloadUrl = window.URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = downloadUrl;
    anchor.download = buildEstimatePdfFilename(groupSnapshot, payload);
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    window.URL.revokeObjectURL(downloadUrl);
  }

  function ensureReadyForBatch(actionLabel, options = {}) {
    const requireConfirm = options.requireConfirm === true;
    syncCommonDraftFromInputs();
    syncCurrentDraftFromInputs();
    recomputeAllDraftCompletion();

    if (!isAllDraftCompleted()) {
      const firstIncompleteIndex = quoteWizardState.groups.findIndex(groupSnapshot => !groupSnapshot.draft.completed);
      if (firstIncompleteIndex >= 0) {
        goToWizardPage(firstIncompleteIndex, { skipSync: true });
        showToast(`${firstIncompleteIndex + 1}/${quoteWizardState.groups.length} 페이지의 필수값을 확인해주세요.`);
        focusFirstMissingField(firstIncompleteIndex);
        return false;
      }
    }

    if (requireConfirm && !isAllConfirmed()) {
      const firstUnchecked = quoteWizardState.groups.findIndex(groupSnapshot => !groupSnapshot.draft.confirmed);
      if (firstUnchecked >= 0) {
        goToWizardPage(firstUnchecked, { skipSync: true });
        showToast(`하단 확인 체크박스를 모두 체크해주세요. (${firstUnchecked + 1}/${quoteWizardState.groups.length})`);
        return false;
      }
    }

    if (!quoteWizardState.commonDraft.email) {
      showToast(`${actionLabel} 전에 이메일을 입력해주세요.`);
      focusEstimateField(quoteEmailInput);
      return false;
    }

    return true;
  }

  async function runBatchAction(actionLabel, actionRunner, options = {}) {
    if (quoteWizardState.isSubmitting) return;
    if (!ensureReadyForBatch(actionLabel, options)) return false;

    const restoreIndex = quoteWizardState.currentIndex;
    quoteWizardState.isSubmitting = true;
    updateWizardButtons();

    let success = false;
    try {
      const total = quoteWizardState.groups.length;
      for (let index = 0; index < total; index += 1) {
        const groupSnapshot = quoteWizardState.groups[index];
        goToWizardPage(index, { skipSync: true, force: true });
        await delay(40);

        try {
          await actionRunner(groupSnapshot, index, total);
        } catch (error) {
          const failure = new Error(`${index + 1}/${total} (productId: ${groupSnapshot.productId}) ${actionLabel} 실패 - ${error.message}`);
          failure.failedIndex = index;
          throw failure;
        }
      }
      showToast(`선택한 ${quoteWizardState.groups.length}개 상품 ${actionLabel}이 완료되었습니다.`);
      success = true;
    } catch (error) {
      if (Number.isInteger(error.failedIndex)) {
        goToWizardPage(error.failedIndex, { skipSync: true, force: true });
      }
      showToast(error.message || `${actionLabel} 중 오류가 발생했습니다.`);
    } finally {
      quoteWizardState.isSubmitting = false;
      if (quoteWizardState.groups.length > 0) {
        const safeIndex = Math.min(restoreIndex, quoteWizardState.groups.length - 1);
        quoteWizardState.currentIndex = safeIndex;
        renderWizardPage();
      } else {
        updateWizardButtons();
      }
    }

    return success;
  }

  async function submitWizardEstimates() {
    const success = await runBatchAction('견적서 접수', async (groupSnapshot) => {
      const payload = buildEstimatePayloadForGroup(groupSnapshot);
      await submitSingleEstimate(payload);
    }, { requireConfirm: true });

    if (success) {
      const submittedGroups = [...quoteWizardState.groups];
      closeQuoteWizardModal(true);
      queueDeleteQuotedCartItems(submittedGroups);
    }
  }

  function queueDeleteQuotedCartItems(groupSnapshots) {
    if (!Array.isArray(groupSnapshots) || groupSnapshots.length === 0) return;

    const cartItemIds = groupSnapshots
      .flatMap(groupSnapshot => groupSnapshot.options || [])
      .map(option => Number(option.cartItemId || 0))
      .filter(id => Number.isFinite(id) && id > 0);

    if (cartItemIds.length === 0) return;

    const groupsToRemove = groupSnapshots
      .map(groupSnapshot => root.querySelector(`.cart-group[data-product-id="${groupSnapshot.productId}"]`))
      .filter(Boolean);

    if (groupsToRemove.length === 0) return;

    deleteCartItems(
      cartItemIds,
      groupsToRemove,
      '견적서 요청 상품이 장바구니에서 삭제되었습니다.',
      { showSuccessToast: false }
    ).catch(() => {
      showToast('견적서 요청 후 장바구니 정리 중 오류가 발생했습니다.');
    });
  }

  function buildMailBody(groupSnapshot, index, total) {
    const rows = buildQuoteRowsForGroup(groupSnapshot);
    const totalAmount = rows.reduce((sum, row) => sum + row.total, 0);
    return encodeURIComponent(
      `견적서 ${index + 1}/${total}\n` +
      `상품명: ${groupSnapshot.productName}\n` +
      `수량: ${groupSnapshot.totalQuantity}개\n` +
      `총 금액: ₩${totalAmount.toLocaleString('ko-KR')}\n` +
      `사용 예정일: ${groupSnapshot.draft.scheduleAt}\n` +
      `${groupSnapshot.draft.requestNote ? `요구사항: ${groupSnapshot.draft.requestNote}\n` : ''}`
    );
  }

  async function runEmailBatch() {
    await runBatchAction('이메일 발송', async (groupSnapshot, index, total) => {
      const recipient = quoteWizardState.commonDraft.email;
      const subject = encodeURIComponent(`[Goodee B2B] 견적서 ${index + 1}/${total} - ${groupSnapshot.productName}`);
      const body = buildMailBody(groupSnapshot, index, total);
      const popup = window.open(`mailto:${recipient}?subject=${subject}&body=${body}`, '_blank');
      if (!popup) {
        throw new Error('브라우저에서 팝업이 차단되어 이메일 창을 열지 못했습니다.');
      }
      await delay(120);
    });
  }

  async function runPrintBatch(modeLabel) {
    const originTitle = document.title;
    await runBatchAction(modeLabel, async (groupSnapshot, index, total) => {
      document.title = `견적서_${index + 1}_${total}_${groupSnapshot.productId}`;
      window.print();
      await delay(80);
    });
    document.title = originTitle;
  }

  async function runPdfBatch() {
    await runBatchAction('PDF 다운로드', async (groupSnapshot) => {
      await downloadSingleEstimatePdf(groupSnapshot);
      await delay(120);
    });
  }

  orderBtn?.addEventListener('click', openQuoteWizardModal);

  quoteModalCloseBtn?.addEventListener('click', closeQuoteWizardModal);

  quoteModal?.addEventListener('click', e => {
    if (e.target === quoteModal) {
      closeQuoteWizardModal();
    }
  });

  document.addEventListener('keydown', e => {
    if (e.key === 'Escape' && quoteWizardState.isOpen) {
      closeQuoteWizardModal();
    }
  });

  quoteNavPrevBtn?.addEventListener('click', () => {
    goToWizardPage(quoteWizardState.currentIndex - 1);
  });

  quoteNavNextBtn?.addEventListener('click', () => {
    goToWizardPage(quoteWizardState.currentIndex + 1);
  });

  quoteConfirmWrap?.addEventListener('change', e => {
    const checkbox = e.target.closest('input[type="checkbox"][data-quote-confirm-index]');
    if (!checkbox) return;
    const index = Number(checkbox.dataset.quoteConfirmIndex);
    if (!Number.isFinite(index) || !quoteWizardState.groups[index]) return;

    if (checkbox.checked) {
      syncCommonDraftFromInputs();
      syncCurrentDraftFromInputs();
      const missing = getFirstMissingFieldInfo(index);
      if (missing) {
        checkbox.checked = false;
        quoteWizardState.groups[index].draft.confirmed = false;
        renderConfirmationMatrix();
        updateWizardButtons();
        showToast(missing.message);
        focusEstimateField(missing.element);
        return;
      }
    }

    quoteWizardState.groups[index].draft.confirmed = checkbox.checked;
    renderConfirmationMatrix();
    updateWizardButtons();
  });

  quoteSubmitBtn?.addEventListener('click', submitWizardEstimates);
  quoteEmailBtn?.addEventListener('click', runEmailBatch);
  quotePdfBtn?.addEventListener('click', runPdfBatch);
  quotePrintBtn?.addEventListener('click', () => runPrintBatch('인쇄'));

  [quoteCompanyInput, quoteContactInput, quoteEmailInput].forEach(input => {
    input?.addEventListener('input', syncCommonDraftFromInputs);
  });

  [quoteTel1Input, quoteTel2Input, quoteTel3Input].forEach(input => {
    input?.addEventListener('input', () => {
      normalizePhoneInput(input);
      syncCommonDraftFromInputs();
    });
  });

  quoteDeliveryDateInput?.addEventListener('change', () => {
    if (quoteDeliveryDateInput.value) {
      validateEstimateDeliveryDateInput();
    }
    syncCurrentDraftFromInputs();
  });

  quoteRequestInput?.addEventListener('input', syncCurrentDraftFromInputs);
  quoteMultiDelivery?.addEventListener('change', syncCurrentDraftFromInputs);

/* ── 수량 조절 ── */
root.addEventListener('click', e => {
  const btn = e.target.closest('[data-role="qty-minus"], [data-role="qty-plus"]');
  if (!btn) return;

  const ctrl  = btn.closest('.cart-qty-ctrl');
  const input = ctrl?.querySelector('.cart-qty-ctrl__input');
  if (!ctrl || !input) return;

  let val = normalizeQuantity(input.value);

  val = btn.dataset.role === 'qty-minus'
    ? Math.max(1, val - 1)
    : val + 1;

  input.value = val;

  // 화면 즉시 반영
  onQuantityChange(ctrl, val);

  // 1초 debounce 후 서버 저장
  const cartItemId = getCartItemIdFromCtrl(ctrl);
  if (!cartItemId) return;

  getQtyDebounce(cartItemId)(ctrl, val);
});

/* 직접 입력 중: 숫자만 허용, 저장은 안 함 */
root.addEventListener('input', e => {
  if (!e.target.matches('.cart-qty-ctrl__input')) return;
  // 입력 포커스중 -+ 버튼 클릭 시 무시
    if (e.relatedTarget?.closest('[data-role="qty-minus"], [data-role="qty-plus"]')) {
    return;
  }

  e.target.value = e.target.value.replace(/[^0-9]/g, '');
});

/* 다른 영역 클릭해서 포커스 빠질 때 저장 */
root.addEventListener('blur', e => {
  if (!e.target.matches('.cart-qty-ctrl__input')) return;

  const ctrl = e.target.closest('.cart-qty-ctrl');
  if (!ctrl) return;

  const val = normalizeQuantity(e.target.value);
  e.target.value = val;

  // 화면 반영
  onQuantityChange(ctrl, val);

  const cartItemId = getCartItemIdFromCtrl(ctrl);
  if (cartItemId && qtyDebounceMap.has(cartItemId)) {
    qtyDebounceMap.get(cartItemId).cancel();
  }

  // 즉시 저장
  patchCartItemQuantity(ctrl, val);

    // MOQ 체크는 여기서
    const group = ctrl.closest('.cart-group');
    const moq = parseInt(group?.dataset.moq ?? '0', 10);
    const totalQty = [...group.querySelectorAll('.cart-qty-ctrl__input')]
      .reduce((sum, inp) => sum + (parseInt(inp.value, 10) || 0), 0);
    if (moq > 0 && totalQty < moq) {
      showToast(`최소 주문 수량은 ${moq}개입니다. (현재 ${totalQty}개)`);
    }
}, true);

/* 엔터 누르면 blur 유도 → blur에서 저장 */
root.addEventListener('keydown', e => {
  if (!e.target.matches('.cart-qty-ctrl__input')) return;

  if (e.key === 'Enter') {
    e.preventDefault();
    e.target.blur();
  }
});

  function onQuantityChange(ctrl, quantity) {
    recalcGroupTotals(ctrl.closest('.cart-group'));
    recalcSummary();
  }

function recalcGroupTotals(group) {
  const pricing = calculateGroupPricing(group);
  const baseSubtotal = pricing.salePrice * pricing.totalQuantity;

  const unitPriceEl = group.querySelector('[data-role="unit-price"]');
  if (unitPriceEl) unitPriceEl.textContent = fmt(pricing.salePrice);

  const cardPriceEl = group.querySelector('.cart-prod-meta__price');
  if (cardPriceEl) cardPriceEl.textContent = fmt(pricing.salePrice);

  const cardOriginEl = group.querySelector('.cart-prod-meta__origin');
  if (cardOriginEl) cardOriginEl.textContent = fmt(pricing.unitPrice);

  const baseSubCell = group.querySelector('.cart-detail-table__base-sub');
  if (baseSubCell) baseSubCell.textContent = fmt(baseSubtotal);

  pricing.options.forEach(option => {
    const span = option.row.querySelector('.cart-detail-table__row-sub span');
    if (span) span.textContent = fmt(option.optionTotalPrice);
  });

  const subtotalEl = group.querySelector('.cart-detail-table__foot-subtotal .cart-detail-table__foot-val');
  const totalEl    = group.querySelector('.cart-detail-table__foot-total .cart-detail-table__foot-val');
  const optTotalEl = group.querySelector('.cart-opt-total-val');
  const totalQtyEl = group.querySelector('.cart-card__total-qty');
  const baseQtyEl  = group.querySelector('.cart-detail-table__base .cart-detail-table__qty');

  if (subtotalEl) subtotalEl.textContent = fmt(pricing.supplyPrice);
  if (totalEl)    totalEl.textContent    = fmt(pricing.totalPrice);
  if (optTotalEl) optTotalEl.textContent = fmt(pricing.optionSum);
  if (totalQtyEl) totalQtyEl.textContent = pricing.totalQuantity + '개';
  if (baseQtyEl)  baseQtyEl.textContent  = pricing.totalQuantity + '개';
}

/* ── 상품 삭제 ── */
root.addEventListener('click', e => {
  const btn = e.target.closest('[data-role="delete-product"]');
  if (!btn) return;

  const group = btn.closest('.cart-group');
  if (!group) return;

  const cartItemIds = [...group.querySelectorAll('.cart-detail-table__option[data-cart-item-id]')]
    .map(row => Number(row.dataset.cartItemId));

  deleteCartItems(cartItemIds, group, '상품이 삭제되었습니다.');
});

/* ── 선택 삭제 ── */
delSelBtn?.addEventListener('click', () => {
  const checkedGroups = getProductChecks()
    .filter(c => c.checked)
    .map(c => c.closest('.cart-group'));

  if (checkedGroups.length === 0) return;

  const cartItemIds = checkedGroups.flatMap(group =>
    [...group.querySelectorAll('.cart-detail-table__option[data-cart-item-id]')]
      .map(row => Number(row.dataset.cartItemId))
  );

  deleteCartItems(cartItemIds, checkedGroups, '선택 상품이 삭제되었습니다.');
});

/* ── 공통 삭제 요청 ── */
async function deleteCartItems(cartItemIds, groupOrGroups, successMsg, options = {}) {
  const showSuccessToast = options.showSuccessToast !== false;
  try {
    const res = await fetch('/api/cart/items', {
      method: 'DELETE',
      headers: jsonHeaders(),
      body: JSON.stringify({ cartItemIds }),
    });

    const data = await res.json().catch(() => ({}));

    if (!res.ok || !data.success) {
      showToast(data.message || '삭제에 실패했습니다.');
      return;
    }

    await refreshCartBadge();

    const groups = Array.isArray(groupOrGroups) ? groupOrGroups : [groupOrGroups];
    groups.forEach(g => g.remove());

    if (root.querySelectorAll('.cart-group').length === 0) {
      const fallback = document.getElementById('cartEmptyFallback');
      if (fallback) {
        fallback.classList.add('is-visible');
        requestAnimationFrame(() => {
          requestAnimationFrame(() => {
            fallback.classList.add('is-animated');
          });
        });
      }

      const carousel = document.getElementById('adCarouselSection');
      if (carousel) carousel.classList.add('is-hidden');

      if (orderBtn)       orderBtn.disabled          = true;
      if (osCount)        osCount.textContent        = '0';
      if (osProductPrice) osProductPrice.textContent = fmt(0);
      if (osTotal)        osTotal.textContent        = fmt(0);
      return;
    }

    syncCheckAll();
    if (showSuccessToast && successMsg) {
      showToast(successMsg, 'success');
    }
  } catch {
    showToast('오류가 발생했습니다.');
  }
}

async function refreshCartBadge() {
  const badge = document.querySelector('.gh__cart-badge');
  if (!badge || badge.dataset.auth !== 'true') return;

  try {
    const res = await fetch('/api/cart/count');
    if (!res.ok) return;

    const count = await res.json();
    if (count > 0) {
      badge.textContent = count;
      badge.style.display = '';
    } else {
      badge.textContent = '';
      badge.style.display = 'none';
    }
  } catch (_) {
  }
}

  /* ── 토스트 ── */
  let toastTimer;

  function resolveToastType(type) {
    return type === 'error' || type === 'warning' ? type : 'success';
  }

  function inferToastTypeFromMessage(msg) {
    const text = String(msg || '');
    if (/생성되었|변경되었|삭제했|이동했|담았|해제되었|접수되었|완료되었|처리되었/.test(text)) return 'success';
    if (/입력|선택|로그인|필수|필요|최소|주말|다시|가능|확인해|체크/.test(text)) return 'warning';
    if (/오류|실패|못했|없습니다|없습|않습니다|아닙니다|차단|불러오지|찾을 수 없습니다/.test(text)) return 'error';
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

  function createHandledError(code) {
    const error = new Error(code || 'HANDLED_ERROR');
    error.handled = true;
    return error;
  }

  function showToast(msg, type) {
    if (!toast) return;

    const msgEl = toast.querySelector('.cart-toast__msg');
    const iconEl = toast.querySelector('i');
    const toastType = resolveToastType(type || inferToastTypeFromMessage(msg));
    if (msgEl) msgEl.textContent = msg;
    if (iconEl) {
      iconEl.classList.remove('fa-check-circle', 'fa-times-circle', 'fa-exclamation-circle');
      iconEl.classList.add(
        toastType === 'error'
          ? 'fa-times-circle'
          : (toastType === 'warning' ? 'fa-exclamation-circle' : 'fa-check-circle')
      );
    }

    toast.classList.remove('is-success', 'is-error', 'is-warning');
    toast.classList.add('is-' + toastType);
    toast.dataset.state = toastType;
    toast.classList.add('is-visible');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toast.classList.remove('is-visible');
    }, 2800);
  }

  recalcSummary();

  /* ══════════════════════════════════════════
     광고 캐러셀
  ══════════════════════════════════════════ */
  const adTrack = document.getElementById('adCarouselTrack');
  const adPrev  = document.getElementById('adCarouselPrev');
  const adNext  = document.getElementById('adCarouselNext');

  if (adTrack && adPrev && adNext) {
    const CARD_W = adTrack.querySelector('.ad-card')?.offsetWidth + 16 || 220;
    const STEP   = 4;

    function updateAdArrows() {
      adPrev.disabled = adTrack.scrollLeft <= 0;
      adNext.disabled = adTrack.scrollLeft + adTrack.clientWidth >= adTrack.scrollWidth - 1;
    }

    adPrev.addEventListener('click', () => {
      adTrack.scrollLeft -= CARD_W * STEP;
      setTimeout(updateAdArrows, 320);
    });

    adNext.addEventListener('click', () => {
      adTrack.scrollLeft += CARD_W * STEP;
      setTimeout(updateAdArrows, 320);
    });

    adTrack.addEventListener('scroll', updateAdArrows);
    updateAdArrows();

    adTrack.addEventListener('click', e => {
      const wishBtn = e.target.closest('.ad-card__wish-btn');
      if (!wishBtn) return;

      // 현재 cart.html 구조상 button이 a 안에 들어가 있으므로 유지
      e.preventDefault();

      const card = wishBtn.closest('.ad-card');
      const productId = card?.dataset.id;
      if (!productId) return;

      const isWished = wishBtn.classList.contains('is-active');

      if (isWished) {
        sendAdWishRequest(productId, null, wishBtn, true);
      } else {
        openAdFolderModal(productId, wishBtn);
      }
    });
  }

  /* ══════════════════════════════════════════
     찜 폴더 모달 (캐러셀 전용)
  ══════════════════════════════════════════ */
  let adPendingProductId = null;
  let adPendingWishBtn   = null;

  async function fetchAdFolders() {
    const res = await fetch('/api/wishlists/folders', {
      headers: { Accept: 'application/json' },
    });

    if (res.status === 401) {
      showToast('로그인이 필요합니다.', 'warning');
      throw new Error('auth');
    }

    if (res.status === 403) {
      showToast('요청이 차단되었습니다. 권한 또는 CSRF 설정을 확인해주세요.', 'warning');
      throw new Error('forbidden');
    }

    if (!res.ok) {
      throw new Error('fail');
    }

    return res.json();
  }

  function openAdFolderModal(productId, wishBtn) {
    adPendingProductId = productId;
    adPendingWishBtn   = wishBtn;

    fetchAdFolders()
      .then(folders => {
        renderAdFolderModal(folders);
        document.getElementById('adWishFolderModal')?.classList.add('is-open');
      })
      .catch(err => {
        if (err.message !== 'auth' && err.message !== 'forbidden') {
          showToast('그룹을 불러오지 못했습니다.', 'error');
        }
      });
  }

  function renderAdFolderModal(folders) {
    const list = document.getElementById('adWishFolderList');
    if (!list) return;

    list.innerHTML = (folders || []).map(f =>
      `<button type="button" class="wish-folder-item" data-folder-id="${f.folderId}">
        <i class="fas fa-folder${f.defaultFolder ? '-open' : ''}"></i>
        <span>${escapeHtml(f.folderName)}</span>
        ${f.defaultFolder ? '<span class="wish-folder-default">기본</span>' : ''}
      </button>`
    ).join('');

    list.querySelectorAll('.wish-folder-item').forEach(btn => {
      btn.addEventListener('click', () => {
        const folderId  = btn.dataset.folderId;
        const productId = adPendingProductId;
        const wishBtnEl = adPendingWishBtn;

        closeAdFolderModal();
        sendAdWishRequest(productId, folderId, wishBtnEl, false);
      });
    });
  }

  function closeAdFolderModal() {
    document.getElementById('adWishFolderModal')?.classList.remove('is-open');
    resetAdFolderCreate();
    adPendingProductId = null;
    adPendingWishBtn   = null;
  }

  function resetAdFolderCreate() {
    const input      = document.getElementById('adWishFolderNameInput');
    const createArea = document.getElementById('adWishFolderCreate');
    const newBtn     = document.getElementById('adWishFolderNewBtn');

    if (input) input.value = '';
    if (createArea) createArea.style.display = 'none';
    if (newBtn) newBtn.style.display = 'flex';
  }

  function submitAdNewFolder() {
    const input = document.getElementById('adWishFolderNameInput');
    const name  = input?.value.trim() ?? '';

    if (!name) {
      showToast('그룹 이름을 입력해주세요.', 'warning');
      return;
    }

    fetch('/api/wishlists/folders', {
      method: 'POST',
      headers: jsonHeaders(),
      body: JSON.stringify({ folderName: name }),
    })
      .then(res => {
        if (res.status === 401) {
          showToast('로그인이 필요합니다.', 'warning');
          throw createHandledError('auth');
        }

        if (res.status === 403) {
          showToast('요청이 차단되었습니다. CSRF 토큰을 확인해주세요.', 'warning');
          throw createHandledError('forbidden');
        }

        return parseJsonResponse(res).then(data => {
          const toastType = getToastTypeFromPayload(data, res.ok ? 'success' : 'error');
          if (!res.ok || toastType === 'error') {
            showToast(normalizeWishMsg(data.message || '그룹 생성에 실패했습니다.'), toastType);
            throw createHandledError('CREATE_FOLDER_FAILED');
          }
          return data;
        });
      })
      .then(data => {
        showToast(
          normalizeWishMsg(data.message || '그룹이 생성되었습니다.'),
          getToastTypeFromPayload(data, 'success')
        );
        resetAdFolderCreate();
        return fetchAdFolders();
      })
      .then(folders => {
        renderAdFolderModal(folders);
      })
      .catch(err => {
        if (!err.handled && err.message !== 'auth' && err.message !== 'forbidden') {
          showToast(normalizeWishMsg(err.message || '그룹 생성에 실패했습니다.'), 'error');
        }
      });
  }

  async function sendAdWishRequest(productId, folderId, wishBtn, isWished) {
    if (!productId) {
      showToast('상품 정보를 찾을 수 없습니다.', 'warning');
      return;
    }

    if (!wishBtn) {
      showToast('찜 버튼 상태를 갱신할 수 없습니다.', 'warning');
      return;
    }

    let url = `/api/wishlists/products/${productId}`;
    if (folderId) url += `?folderId=${folderId}`;

    try {
      const res = await fetch(url, {
        method: isWished ? 'DELETE' : 'POST',
        headers: csrfOnlyHeaders(),
      });

      if (res.status === 401) {
        showToast('로그인이 필요합니다.', 'warning');
        return;
      }

      if (res.status === 403) {
        showToast('요청이 차단되었습니다. CSRF 토큰을 확인해주세요.', 'warning');
        return;
      }

      const data = await parseJsonResponse(res);
      const toastType = getToastTypeFromPayload(data, res.ok ? 'success' : 'error');
      if (!res.ok || toastType === 'error') {
        showToast(
          normalizeWishMsg(data.message || '요청 처리 중 오류가 발생했습니다.'),
          toastType
        );
        throw createHandledError('WISH_REQUEST_FAILED');
      }

      wishBtn.classList.toggle('is-active', data.wished);

      const icon = wishBtn.querySelector('i');
      if (icon) {
        icon.classList.toggle('fas', data.wished);
        icon.classList.toggle('far', !data.wished);
      }

      showToast(
        normalizeWishMsg(
          data.message ?? (data.wished
            ? '관심상품에 추가했습니다.'
            : '관심상품에서 제거했습니다.')
        ),
        getToastTypeFromPayload(data, 'success')
      );
    } catch (error) {
      if (!error.handled) {
        showToast('오류가 발생했습니다.', 'error');
      }
    }
  }

  /* ── 모달 이벤트 바인딩 ── */
  document.getElementById('adWishModalCloseBtn')?.addEventListener('click', closeAdFolderModal);

  document.addEventListener('click', e => {
    const modal = document.getElementById('adWishFolderModal');
    if (!modal?.classList.contains('is-open')) return;
    if (e.target.closest('.wish-modal__dialog')) return;
    closeAdFolderModal();
  });

  document.getElementById('adWishFolderNewBtn')?.addEventListener('click', () => {
    const createArea = document.getElementById('adWishFolderCreate');
    const newBtn     = document.getElementById('adWishFolderNewBtn');
    const input      = document.getElementById('adWishFolderNameInput');

    if (createArea) createArea.style.display = 'flex';
    if (newBtn) newBtn.style.display = 'none';
    input?.focus();
  });

  document.getElementById('adWishFolderCreateCancel')?.addEventListener('click', resetAdFolderCreate);

  document.getElementById('adWishFolderCreateConfirm')?.addEventListener('click', e => {
    e.stopPropagation();
    submitAdNewFolder();
  });

  document.getElementById('adWishFolderNameInput')?.addEventListener('keydown', e => {
    if (e.key === 'Enter') submitAdNewFolder();
    if (e.key === 'Escape') resetAdFolderCreate();
  });

  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') closeAdFolderModal();
  });

})();
