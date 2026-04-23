'use strict';

function getBuyerOrderEstimateId() {
  const page = document.querySelector('[data-estimate-id]');
  return page?.dataset?.estimateId ?? '';
}

function formatBuyerOrderQuoteCurrency(value) {
  return `${Number(value ?? 0).toLocaleString('ko-KR')}원`;
}

function splitBuyerOrderQuotePhone(phone) {
  const parts = String(phone ?? '').split('-');
  return [parts[0] ?? '', parts[1] ?? '', parts[2] ?? ''];
}

function setBuyerOrderQuoteInputValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.value = value ?? '';
  }
}

function setBuyerOrderQuoteTextValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.textContent = value ?? '';
  }
}

function hasBuyerOrderQuoteTextValue(value) {
  return String(value ?? '').trim().length > 0;
}

function setBuyerOrderQuoteRequestWrapperVisible(textareaId, visible) {
  const textarea = document.getElementById(textareaId);
  const wrapper = textarea?.closest('.estimate-request-wrapper');
  if (wrapper) {
    wrapper.style.display = visible ? '' : 'none';
  }
}

function applyBuyerOrderQuoteReadonly() {
  document.querySelectorAll('#buyerOrderQuoteModal .est-input, #buyerOrderQuoteModal .estimate-request-textarea')
    .forEach((element) => {
      element.readOnly = true;
    });

  const deliveryDate = document.getElementById('boqmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.disabled = true;
  }

  const multiDelivery = document.getElementById('boqmMultiDelivery');
  if (multiDelivery) {
    multiDelivery.disabled = true;
  }
}

function ensureBuyerOrderSellerNoteField() {
  let sellerNote = document.getElementById('boqmSellerNote');
  if (sellerNote) {
    return sellerNote;
  }

  const requestWrapper = document.querySelector('#buyerOrderQuoteModal .estimate-request-wrapper');
  if (!requestWrapper || !requestWrapper.parentNode) {
    return null;
  }

  const wrapper = document.createElement('div');
  wrapper.className = 'estimate-request-wrapper';
  wrapper.id = 'boqmSellerNoteWrapper';

  const label = document.createElement('p');
  label.className = 'estimate-request-wrapper__label';
  label.textContent = '판매자 요구사항';

  sellerNote = document.createElement('textarea');
  sellerNote.className = 'estimate-request-textarea';
  sellerNote.id = 'boqmSellerNote';
  sellerNote.placeholder = '판매자 요구사항이 여기에 표시됩니다.';
  sellerNote.readOnly = true;

  wrapper.appendChild(label);
  wrapper.appendChild(sellerNote);
  requestWrapper.parentNode.insertBefore(wrapper, requestWrapper.nextSibling);

  return sellerNote;
}

function buildBuyerOrderQuoteRows(estimate) {
  const items = estimate?.items ?? [];
  const totalVat = Number(estimate?.vat ?? 0);
  const itemCount = items.length || 1;
  const baseVat = Math.floor(totalVat / itemCount);
  const remainderVat = totalVat % itemCount;

  return items.map((item, index) => {
    const optionSummary = item?.optionSummary ? ` (${item.optionSummary})` : '';
    const productName = `${item?.productName ?? ''}${optionSummary}`;
    const quantityValue = Number(item?.quantity ?? 0);
    const quantity = `${quantityValue.toLocaleString('ko-KR')}개`;
    const unitBasePrice = quantityValue > 0 ? Math.round(Number(item?.productTotalPrice ?? 0) / quantityValue) : 0;
    const unitPrice = unitBasePrice + Number(item?.optionAddPrice ?? 0);
    const supplyPrice = Number(item?.productTotalPrice ?? 0) + Number(item?.optionTotalPrice ?? 0);
    const vat = itemCount === 1 ? totalVat : baseVat + (index < remainderVat ? 1 : 0);
    const totalPrice = supplyPrice + vat;

    return `
      <tr>
        <td>${productName}</td>
        <td>${quantity}</td>
        <td>${formatBuyerOrderQuoteCurrency(unitPrice)}</td>
        <td>${formatBuyerOrderQuoteCurrency(supplyPrice)}</td>
        <td>${formatBuyerOrderQuoteCurrency(vat)}</td>
        <td>${formatBuyerOrderQuoteCurrency(totalPrice)}</td>
      </tr>
    `;
  }).join('');
}

function buildBuyerOrderQuoteRowsByProductDetail(estimate) {
  const items = estimate?.items ?? [];
  const totalVat = Number(estimate?.vat ?? 0);
  const totalQuantity = items.reduce((sum, item) => sum + Number(item?.quantity ?? 0), 0);
  const productSupply = items.reduce((sum, item) => sum + Number(item?.productTotalPrice ?? 0), 0);
  const productName = estimate?.productName ?? items[0]?.productName ?? '';
  const rows = [];

  if (totalQuantity > 0 || productSupply > 0) {
    rows.push({
      name: productName,
      quantity: totalQuantity,
      unitPrice: totalQuantity > 0 ? Math.round(productSupply / totalQuantity) : 0,
      supplyPrice: productSupply,
    });
  }

  items
    .filter(item => item?.optionSummary)
    .forEach(item => {
      rows.push({
        name: item.optionSummary,
        quantity: Number(item?.quantity ?? 0),
        unitPrice: Number(item?.optionAddPrice ?? 0),
        supplyPrice: Number(item?.optionTotalPrice ?? 0),
      });
    });

  const totalSupply = rows.reduce((sum, row) => sum + row.supplyPrice, 0);
  const vatSeeds = rows.map((row, index) => {
    const exactVat = totalSupply > 0 ? (row.supplyPrice / totalSupply) * totalVat : 0;
    const baseVat = Math.floor(exactVat);
    return { index, baseVat, fraction: exactVat - baseVat };
  });
  const seededVat = vatSeeds.reduce((sum, seed) => sum + seed.baseVat, 0);
  let extraVatUnits = Math.max(0, totalVat - seededVat);
  const bonusIndexes = new Set(vatSeeds
    .filter(seed => seed.fraction > 0)
    .sort((a, b) => (b.fraction !== a.fraction ? b.fraction - a.fraction : a.index - b.index))
    .slice(0, extraVatUnits)
    .map(seed => seed.index));

  return rows.map((row, index) => {
    const vat = vatSeeds[index].baseVat + (bonusIndexes.has(index) ? 1 : 0);
    const totalPrice = row.supplyPrice + vat;

    return `
      <tr>
        <td>${row.name}</td>
        <td>${Number(row.quantity ?? 0).toLocaleString('ko-KR')}개</td>
        <td>${formatBuyerOrderQuoteCurrency(row.unitPrice)}</td>
        <td>${formatBuyerOrderQuoteCurrency(row.supplyPrice)}</td>
        <td>${formatBuyerOrderQuoteCurrency(vat)}</td>
        <td>${formatBuyerOrderQuoteCurrency(totalPrice)}</td>
      </tr>
    `;
  }).join('');
}

function formatBuyerOrderQuotePdfDate(value) {
  if (!value) {
    return '';
  }

  const text = String(value);
  return text.length >= 10 ? text.substring(0, 10) : text;
}

function buildBuyerOrderQuotePdfRows(estimate) {
  const items = estimate?.items ?? [];
  const totalVat = Number(estimate?.vat ?? 0);
  const totalQuantity = items.reduce((sum, item) => sum + Number(item?.quantity ?? 0), 0);
  const productSupply = items.reduce((sum, item) => sum + Number(item?.productTotalPrice ?? 0), 0);
  const productName = estimate?.productName ?? items[0]?.productName ?? '';
  const rows = [];

  if (totalQuantity > 0 || productSupply > 0) {
    rows.push({
      name: productName,
      quantity: totalQuantity,
      unitPrice: totalQuantity > 0 ? Math.round(productSupply / totalQuantity) : 0,
      supplyPrice: productSupply
    });
  }

  items
    .filter(item => item?.optionSummary)
    .forEach(item => {
      rows.push({
        name: item.optionSummary,
        quantity: Number(item?.quantity ?? 0),
        unitPrice: Number(item?.optionAddPrice ?? 0),
        supplyPrice: Number(item?.optionTotalPrice ?? 0)
      });
    });

  const totalSupply = rows.reduce((sum, row) => sum + Number(row.supplyPrice ?? 0), 0);
  const vatSeeds = rows.map((row, index) => {
    const exactVat = totalSupply > 0 ? (Number(row.supplyPrice ?? 0) / totalSupply) * totalVat : 0;
    const baseVat = Math.floor(exactVat);
    return { index, baseVat, fraction: exactVat - baseVat };
  });
  const seededVat = vatSeeds.reduce((sum, seed) => sum + seed.baseVat, 0);
  const extraVatUnits = Math.max(0, totalVat - seededVat);
  const bonusIndexes = new Set(vatSeeds
    .filter(seed => seed.fraction > 0)
    .sort((a, b) => (b.fraction !== a.fraction ? b.fraction - a.fraction : a.index - b.index))
    .slice(0, extraVatUnits)
    .map(seed => seed.index));

  return rows.map((row, index) => {
    const vatPrice = (vatSeeds[index]?.baseVat ?? 0) + (bonusIndexes.has(index) ? 1 : 0);
    const supplyPrice = Number(row.supplyPrice ?? 0);

    return {
      name: row.name,
      quantity: Number(row.quantity ?? 0),
      unitPrice: Number(row.unitPrice ?? 0),
      optionAddPrice: 0,
      supplyPrice,
      vatPrice,
      totalPrice: supplyPrice + vatPrice
    };
  });
}

function buildBuyerOrderQuotePdfPayload(estimate) {
  const rows = buildBuyerOrderQuotePdfRows(estimate);

  return {
    companyName: estimate?.companyName ?? '',
    managerName: estimate?.managerName ?? '',
    email: estimate?.email ?? '',
    phone: estimate?.phone ?? '',
    quoteDate: formatBuyerOrderQuotePdfDate(estimate?.createdAt),
    scheduleAt: formatBuyerOrderQuotePdfDate(estimate?.scheduleAt),
    requestNote: estimate?.requestNote ?? '',
    multiDelivery: Boolean(estimate?.multiDelivery),
    discountRate: Number(estimate?.salePercent ?? 0),
    totalSupplyPrice: Number(estimate?.supplyPrice ?? 0),
    totalVatPrice: Number(estimate?.vat ?? 0),
    totalPrice: Number(estimate?.totalPrice ?? 0),
    finalTotalPrice: Number(estimate?.finalTotalPrice ?? estimate?.totalPrice ?? 0),
    rows
  };
}

function sanitizeBuyerOrderQuotePdfFilenameSegment(value, fallback = 'estimate') {
  const sanitized = String(value || '')
    .trim()
    .replace(/[\\/:*?"<>|]/g, '')
    .replace(/\s+/g, '_');

  return sanitized || fallback;
}

function buildBuyerOrderQuotePdfFilename(estimate, payload) {
  const productName = sanitizeBuyerOrderQuotePdfFilenameSegment(estimate?.productName);
  const datePart = String(payload?.quoteDate || formatBuyerOrderQuotePdfDate(new Date().toISOString()) || '')
    .replace(/-/g, '');
  return `GoodeeB2B_${productName}_${datePart}.pdf`;
}

async function downloadBuyerOrderQuotePdf(estimate) {
  if (!estimate) {
    throw new Error('PDF_DOWNLOAD_NO_ESTIMATE');
  }

  const payload = buildBuyerOrderQuotePdfPayload(estimate);
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
  const headers = {
    'Content-Type': 'application/json'
  };

  if (csrfToken && csrfHeader) {
    headers[csrfHeader] = csrfToken;
  }

  const response = await fetch('/api/estimate/pageload/pdf', {
    method: 'POST',
    headers,
    body: JSON.stringify(payload)
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(text.trim() || 'PDF_DOWNLOAD_FAILED');
  }

  const blob = await response.blob();
  const downloadUrl = window.URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = downloadUrl;
  anchor.download = buildBuyerOrderQuotePdfFilename(estimate, payload);
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.URL.revokeObjectURL(downloadUrl);
}

function bindBuyerOrderQuoteExportButtons(estimate) {
  const emailButton = document.getElementById('boqmEmailBtn');
  const pdfButton = document.getElementById('boqmPdfBtn');
  const printButton = document.getElementById('boqmPrintBtn');

  if (emailButton) {
    emailButton.onclick = () => {
      const email = String(estimate?.email ?? '').trim();
      if (!email) {
        window.alert('이메일 주소가 없습니다.');
        return;
      }

      const subject = encodeURIComponent('[Goodee B2B] 견적서');
      const total = formatBuyerOrderQuoteCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice);
      const body = encodeURIComponent(`최종 견적금액: ${total}`);
      window.location.href = `mailto:${email}?subject=${subject}&body=${body}`;
    };
  }

  if (pdfButton) {
    pdfButton.onclick = async () => {
      pdfButton.disabled = true;

      try {
        await downloadBuyerOrderQuotePdf(estimate);
      } catch (error) {
        console.error(error);
        window.alert('PDF \uB2E4\uC6B4\uB85C\uB4DC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
      } finally {
        pdfButton.disabled = false;
      }
    };
  }

  if (printButton) {
    printButton.onclick = () => {
      window.print();
    };
  }
}

function fillBuyerOrderQuoteModal(estimate) {
  const [tel1, tel2, tel3] = splitBuyerOrderQuotePhone(estimate?.phone);
  const sellerNoteField = ensureBuyerOrderSellerNoteField();
  const sellerNoteWrapper = document.getElementById('boqmSellerNoteWrapper');
  const showBuyerRequest = hasBuyerOrderQuoteTextValue(estimate?.requestNote);
  const showSellerNote = hasBuyerOrderQuoteTextValue(estimate?.sellerNote);

  setBuyerOrderQuoteInputValue('boqmCompany', estimate?.companyName);
  setBuyerOrderQuoteInputValue('boqmContact', estimate?.managerName);
  setBuyerOrderQuoteInputValue('boqmEmail', estimate?.email);
  setBuyerOrderQuoteInputValue('boqmTel1', tel1);
  setBuyerOrderQuoteInputValue('boqmTel2', tel2);
  setBuyerOrderQuoteInputValue('boqmTel3', tel3);
  setBuyerOrderQuoteInputValue('boqmRequest', showBuyerRequest ? estimate?.requestNote : '');
  setBuyerOrderQuoteRequestWrapperVisible('boqmRequest', showBuyerRequest);
  if (sellerNoteField) {
    sellerNoteField.value = showSellerNote ? (estimate?.sellerNote ?? '') : '';
  }
  if (sellerNoteWrapper) {
    sellerNoteWrapper.style.display = showSellerNote ? '' : 'none';
  }
  setBuyerOrderQuoteTextValue('boqmDate', estimate?.createdAt ? String(estimate.createdAt).substring(0, 10) : '');

  const deliveryDate = document.getElementById('boqmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.value = estimate?.scheduleAt ? String(estimate.scheduleAt).substring(0, 10) : '';
  }

  const multiDelivery = document.getElementById('boqmMultiDelivery');
  if (multiDelivery) {
    multiDelivery.checked = !!estimate?.multiDelivery;
  }

  setBuyerOrderQuoteTextValue('boqmTotalVal', formatBuyerOrderQuoteCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice));
  setBuyerOrderQuoteTextValue('boqmFootSupply', formatBuyerOrderQuoteCurrency(estimate?.supplyPrice));
  setBuyerOrderQuoteTextValue('boqmFootVat', formatBuyerOrderQuoteCurrency(estimate?.vat));
  setBuyerOrderQuoteTextValue('boqmFootTotal', formatBuyerOrderQuoteCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice));
  setBuyerOrderQuoteTextValue('boqmDiscountRate', `${Number(estimate?.salePercent ?? 0)}%`);
  const sellerExtraDiscount = Number(estimate?.sellerSalePrice ?? 0);
  setBuyerOrderQuoteTextValue('boqmFootDiscount', `- ${formatBuyerOrderQuoteCurrency(sellerExtraDiscount)}`);

  const discountRow = document.getElementById('boqmDiscountRow');
  if (discountRow) {
    discountRow.hidden = sellerExtraDiscount <= 0;
  }

  const tbody = document.getElementById('boqmTableBody');
  if (tbody) {
    tbody.innerHTML = buildBuyerOrderQuoteRowsByProductDetail(estimate);
  }

  applyBuyerOrderQuoteReadonly();
  bindBuyerOrderQuoteExportButtons(estimate);
}

function initBuyerOrderQuoteModal() {
  const openButton = document.querySelector('[data-open-quote-detail]');
  const quoteModal = document.getElementById('buyerOrderQuoteModal');
  const closeButton = document.getElementById('buyerOrderQuoteModalClose');

  if (!openButton || !quoteModal) {
    return;
  }

  openButton.textContent = '견적서상세';

  const openModal = () => {
    quoteModal.classList.add('is-open');
    quoteModal.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
  };

  const closeModal = () => {
    quoteModal.classList.remove('is-open');
    quoteModal.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';
  };

  openButton.addEventListener('click', async () => {
    const estimateId = getBuyerOrderEstimateId();
    if (!estimateId) {
      window.alert('견적서 정보를 찾을 수 없습니다.');
      return;
    }

    try {
      const response = await fetch(`/quote/myQuotes/${estimateId}`);
      if (!response.ok) {
        throw new Error('견적서 정보를 불러오지 못했습니다.');
      }

      const estimate = await response.json();
      fillBuyerOrderQuoteModal(estimate);
      openModal();
    } catch (error) {
      console.error(error);
      window.alert(error?.message || '견적서 조회 중 오류가 발생했습니다.');
    }
  });

  closeButton?.addEventListener('click', closeModal);

  quoteModal.addEventListener('click', (event) => {
    if (event.target === quoteModal) {
      closeModal();
    }
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && quoteModal.classList.contains('is-open')) {
      closeModal();
    }
  });
}

function initStatementModal() {
  const modal = document.querySelector('[data-statement-modal]');
  const openButton = document.querySelector('[data-open-statement]');

  if (!modal || !openButton) {
    return;
  }

  const dialog = modal.querySelector('.statement-modal__dialog');
  const closeButtons = modal.querySelectorAll('[data-close-statement]');
  let lastFocusedElement = null;

  function openModal() {
    lastFocusedElement = document.activeElement;
    modal.hidden = false;
    modal.setAttribute('aria-hidden', 'false');
    document.body.classList.add('statement-open');

    window.requestAnimationFrame(() => {
      const closeButton = modal.querySelector('.statement-modal__close');
      if (closeButton) {
        closeButton.focus();
        return;
      }

      if (dialog) {
        dialog.focus();
      }
    });
  }

  function closeModal() {
    modal.hidden = true;
    modal.setAttribute('aria-hidden', 'true');
    document.body.classList.remove('statement-open');

    if (lastFocusedElement instanceof HTMLElement) {
      lastFocusedElement.focus();
    }
  }

  openButton.addEventListener('click', openModal);

  closeButtons.forEach((button) => {
    button.addEventListener('click', closeModal);
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && !modal.hidden) {
      closeModal();
    }
  });
}

function initStatementDeliverySelector() {
  const select = document.querySelector('[data-statement-delivery-select]');
  const panels = Array.from(document.querySelectorAll('[data-statement-delivery-panel]'));

  if (!select || panels.length === 0) {
    return;
  }

  function showPanel(value) {
    panels.forEach((panel) => {
      const isActive = panel.dataset.statementDeliveryPanel === String(value);
      panel.classList.toggle('is-active', isActive);
    });
  }

  select.addEventListener('change', () => {
    showPanel(select.value);
  });

  showPanel(select.value || '0');
}

function initOrderInquiryMenu() {
  const menu = document.querySelector('[data-order-inquiry-menu]');
  const toggleButton = document.querySelector('[data-order-inquiry-toggle]');
  const panel = document.querySelector('[data-order-inquiry-panel]');

  if (!menu || !toggleButton || !panel) {
    return;
  }

  function closeMenu() {
    menu.classList.remove('is-open');
    toggleButton.setAttribute('aria-expanded', 'false');
    panel.setAttribute('aria-hidden', 'true');
  }

  function openMenu() {
    menu.classList.add('is-open');
    toggleButton.setAttribute('aria-expanded', 'true');
    panel.setAttribute('aria-hidden', 'false');
  }

  toggleButton.addEventListener('click', (event) => {
    event.stopPropagation();
    if (menu.classList.contains('is-open')) {
      closeMenu();
      return;
    }

    openMenu();
  });

  panel.addEventListener('click', (event) => {
    event.stopPropagation();
  });

  document.addEventListener('click', closeMenu);

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      closeMenu();
    }
  });
}

function initReturnRequestMenu() {
  const menu = document.querySelector('[data-return-request-menu]');
  const toggleButton = document.querySelector('[data-return-request-toggle]');
  const panel = document.querySelector('[data-return-request-panel]');

  if (!menu || !toggleButton || !panel) {
    return;
  }

  function closeMenu() {
    menu.classList.remove('is-open');
    toggleButton.setAttribute('aria-expanded', 'false');
    panel.setAttribute('aria-hidden', 'true');
  }

  function openMenu() {
    menu.classList.add('is-open');
    toggleButton.setAttribute('aria-expanded', 'true');
    panel.setAttribute('aria-hidden', 'false');
  }

  toggleButton.addEventListener('click', (event) => {
    event.stopPropagation();
    if (menu.classList.contains('is-open')) {
      closeMenu();
      return;
    }

    openMenu();
  });

  panel.addEventListener('click', (event) => {
    event.stopPropagation();
  });

  document.addEventListener('click', closeMenu);

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      closeMenu();
    }
  });
}

document.addEventListener('DOMContentLoaded', () => {
  initStatementModal();
  initStatementDeliverySelector();
  initBuyerOrderQuoteModal();
  initReturnRequestMenu();
  initOrderInquiryMenu();
});
