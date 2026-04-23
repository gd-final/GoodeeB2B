
'use strict';

const pageDataElement = document.querySelector('[data-order-page]');
const pageData = pageDataElement ? pageDataElement.dataset : {};
const isMultiDelivery = String(pageData.multiDelivery) === 'true';
let remainingQuantityFrame = null;

const state = {
  paymentMethod: 'ACCOUNT',
  accountTransferType: 'BANK_TRANSFER',
  agreed: false,
  deliveryMemo: 'call',
  subtotal: Number(pageData.supplyPrice || 0) + Number(pageData.salePrice || 0),
  shippingFee: 0,
  vat: Number(pageData.vat || 0),
  discount: Number(pageData.salePrice || 0),
  totalAmount: Number(pageData.totalAmount || 0),
  memberAddresses: null,
  addressPickerIndex: null,
  addressLoading: false,
  deliveries: []
};

function formatOrderQuoteCurrency(value) {
  return `${Number(value ?? 0).toLocaleString('ko-KR')}원`;
}

function escapeOrderHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function splitOrderQuotePhone(phone) {
  const parts = String(phone ?? '').split('-');
  return [parts[0] ?? '', parts[1] ?? '', parts[2] ?? ''];
}

function setOrderQuoteInputValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.value = value ?? '';
  }
}

function setOrderQuoteTextValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.textContent = value ?? '';
  }
}

function hasOrderQuoteTextValue(value) {
  return String(value ?? '').trim().length > 0;
}

function setOrderQuoteRequestWrapperVisible(textareaId, visible) {
  const textarea = document.getElementById(textareaId);
  const wrapper = textarea?.closest('.estimate-request-wrapper');
  if (wrapper) {
    wrapper.style.display = visible ? '' : 'none';
  }
}

function applyOrderQuoteReadonly() {
  document.querySelectorAll('#orderQuoteModal .est-input, #orderQuoteModal .estimate-request-textarea')
    .forEach((element) => {
      element.readOnly = true;
    });

  const deliveryDate = document.getElementById('oqmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.disabled = true;
  }

  const multiDelivery = document.getElementById('oqmMultiDelivery');
  if (multiDelivery) {
    multiDelivery.disabled = true;
  }
}

function ensureOrderQuoteSellerNoteField() {
  let sellerNote = document.getElementById('oqmSellerNote');
  if (sellerNote) {
    return sellerNote;
  }

  const requestWrapper = document.querySelector('#orderQuoteModal .estimate-request-wrapper');
  if (!requestWrapper || !requestWrapper.parentNode) {
    return null;
  }

  const wrapper = document.createElement('div');
  wrapper.className = 'estimate-request-wrapper';
  wrapper.id = 'oqmSellerNoteWrapper';

  const label = document.createElement('p');
  label.className = 'estimate-request-wrapper__label';
  label.textContent = '판매자 요구사항';

  sellerNote = document.createElement('textarea');
  sellerNote.className = 'estimate-request-textarea';
  sellerNote.id = 'oqmSellerNote';
  sellerNote.placeholder = '판매자 요구사항이 여기에 표시됩니다.';
  sellerNote.readOnly = true;

  wrapper.appendChild(label);
  wrapper.appendChild(sellerNote);
  requestWrapper.parentNode.insertBefore(wrapper, requestWrapper.nextSibling);

  return sellerNote;
}

function buildOrderQuoteRows(estimate) {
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
        <td>${formatOrderQuoteCurrency(row.unitPrice)}</td>
        <td>${formatOrderQuoteCurrency(row.supplyPrice)}</td>
        <td>${formatOrderQuoteCurrency(vat)}</td>
        <td>${formatOrderQuoteCurrency(totalPrice)}</td>
      </tr>
    `;
  }).join('');
}

function formatOrderQuotePdfDate(value) {
  if (!value) {
    return '';
  }

  const text = String(value);
  return text.length >= 10 ? text.substring(0, 10) : text;
}

function buildOrderQuotePdfRows(estimate) {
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

function buildOrderQuotePdfPayload(estimate) {
  const rows = buildOrderQuotePdfRows(estimate);

  return {
    companyName: estimate?.companyName ?? '',
    managerName: estimate?.managerName ?? '',
    email: estimate?.email ?? '',
    phone: estimate?.phone ?? '',
    quoteDate: formatOrderQuotePdfDate(estimate?.createdAt),
    scheduleAt: formatOrderQuotePdfDate(estimate?.scheduleAt),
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

function sanitizeOrderQuotePdfFilenameSegment(value, fallback = 'estimate') {
  const sanitized = String(value || '')
    .trim()
    .replace(/[\\/:*?"<>|]/g, '')
    .replace(/\s+/g, '_');

  return sanitized || fallback;
}

function buildOrderQuotePdfFilename(estimate, payload) {
  const productName = sanitizeOrderQuotePdfFilenameSegment(estimate?.productName);
  const datePart = String(payload?.quoteDate || formatOrderQuotePdfDate(new Date().toISOString()) || '')
    .replace(/-/g, '');
  return `GoodeeB2B_${productName}_${datePart}.pdf`;
}

async function downloadOrderQuotePdf(estimate) {
  if (!estimate) {
    throw new Error('PDF_DOWNLOAD_NO_ESTIMATE');
  }

  const payload = buildOrderQuotePdfPayload(estimate);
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
  anchor.download = buildOrderQuotePdfFilename(estimate, payload);
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.URL.revokeObjectURL(downloadUrl);
}

function bindOrderQuoteExportButtons(estimate) {
  const emailButton = document.getElementById('oqmEmailBtn');
  const pdfButton = document.getElementById('oqmPdfBtn');
  const printButton = document.getElementById('oqmPrintBtn');

  if (emailButton) {
    emailButton.onclick = () => {
      const email = String(estimate?.email ?? '').trim();
      if (!email) {
        window.alert('이메일 주소가 없습니다.');
        return;
      }

      const subject = encodeURIComponent('[Goodee B2B] 견적서');
      const total = formatOrderQuoteCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice);
      const body = encodeURIComponent(`최종 견적금액: ${total}`);
      window.location.href = `mailto:${email}?subject=${subject}&body=${body}`;
    };
  }

  if (pdfButton) {
    pdfButton.onclick = async () => {
      pdfButton.disabled = true;

      try {
        await downloadOrderQuotePdf(estimate);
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

function fillOrderQuoteModal(estimate) {
  const [tel1, tel2, tel3] = splitOrderQuotePhone(estimate?.phone);
  const sellerNoteField = ensureOrderQuoteSellerNoteField();
  const sellerNoteWrapper = document.getElementById('oqmSellerNoteWrapper');
  const showBuyerRequest = hasOrderQuoteTextValue(estimate?.requestNote);
  const showSellerNote = hasOrderQuoteTextValue(estimate?.sellerNote);

  setOrderQuoteInputValue('oqmCompany', estimate?.companyName);
  setOrderQuoteInputValue('oqmContact', estimate?.managerName);
  setOrderQuoteInputValue('oqmEmail', estimate?.email);
  setOrderQuoteInputValue('oqmTel1', tel1);
  setOrderQuoteInputValue('oqmTel2', tel2);
  setOrderQuoteInputValue('oqmTel3', tel3);
  setOrderQuoteInputValue('oqmRequest', showBuyerRequest ? estimate?.requestNote : '');
  setOrderQuoteRequestWrapperVisible('oqmRequest', showBuyerRequest);
  if (sellerNoteField) {
    sellerNoteField.value = showSellerNote ? (estimate?.sellerNote ?? '') : '';
  }
  if (sellerNoteWrapper) {
    sellerNoteWrapper.style.display = showSellerNote ? '' : 'none';
  }
  setOrderQuoteTextValue('oqmDate', estimate?.createdAt ? String(estimate.createdAt).substring(0, 10) : '');

  const deliveryDate = document.getElementById('oqmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.value = estimate?.scheduleAt ? String(estimate.scheduleAt).substring(0, 10) : '';
  }

  const multiDelivery = document.getElementById('oqmMultiDelivery');
  if (multiDelivery) {
    multiDelivery.checked = !!estimate?.multiDelivery;
  }

  setOrderQuoteTextValue('oqmTotalVal', formatOrderQuoteCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice));
  setOrderQuoteTextValue('oqmFootSupply', formatOrderQuoteCurrency(estimate?.supplyPrice));
  setOrderQuoteTextValue('oqmFootVat', formatOrderQuoteCurrency(estimate?.vat));
  setOrderQuoteTextValue('oqmFootTotal', formatOrderQuoteCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice));
  setOrderQuoteTextValue('oqmDiscountRate', `${Number(estimate?.salePercent ?? 0)}%`);
  const sellerExtraDiscount = Number(estimate?.sellerSalePrice ?? 0);
  setOrderQuoteTextValue('oqmFootDiscount', `- ${formatOrderQuoteCurrency(sellerExtraDiscount)}`);

  const discountRow = document.getElementById('oqmDiscountRow');
  if (discountRow) {
    discountRow.hidden = sellerExtraDiscount <= 0;
  }

  const tbody = document.getElementById('oqmTableBody');
  if (tbody) {
    tbody.innerHTML = buildOrderQuoteRows(estimate);
  }

  applyOrderQuoteReadonly();
  bindOrderQuoteExportButtons(estimate);
}

function render() {
  const paymentCards = document.querySelectorAll('[data-payment-card]');
  const paymentMethods = document.querySelectorAll('[data-payment-method]');
  const paymentPanels = document.querySelectorAll('[data-payment-panel]');
  const accountTransferType = document.querySelector('[data-account-transfer-type]');
  const bankTransferNotice = document.querySelector('[data-bank-transfer-notice]');
  const depositorField = document.getElementById('depositorName')?.closest('.field');
  const agreeCheckbox = document.querySelector('[data-order-agree]');
  const submitButton = document.querySelector('[data-order-submit]');
  const subtotalEl = document.querySelector('[data-summary-subtotal]');
  const shippingEl = document.querySelector('[data-summary-shipping]');
  const discountEl = document.querySelector('[data-summary-discount]');
  const totalEl = document.querySelector('[data-summary-total]');
  const isFormValid = isOrderFormValid();
  const isAccountMode = state.paymentMethod === 'ACCOUNT';
  const isVirtualAccount = getSelectedPaymentMethod() === 'VIRTUAL_ACCOUNT';

  paymentMethods.forEach((input) => {
    input.checked = input.value === state.paymentMethod;
  });

  paymentCards.forEach((card) => {
    const input = card.querySelector('[data-payment-method]');
    const isActive = input && input.value === state.paymentMethod;
    card.classList.toggle('is-active', isActive);
  });

  paymentPanels.forEach((panel) => {
    const isActive = panel.dataset.paymentPanel === state.paymentMethod;
    panel.classList.toggle('is-active', isActive);
    panel.hidden = !isActive;
  });

  if (accountTransferType) {
    accountTransferType.value = state.accountTransferType;
    accountTransferType.disabled = !isAccountMode;
  }

  if (bankTransferNotice) {
    bankTransferNotice.hidden = !(isAccountMode && !isVirtualAccount);
  }

  if (depositorField) {
    depositorField.hidden = !(isAccountMode && isVirtualAccount);
  }

  if (agreeCheckbox) {
    agreeCheckbox.checked = state.agreed;
  }

  if (submitButton) {
    submitButton.disabled = !isFormValid;
    submitButton.setAttribute('aria-disabled', String(!isFormValid));
  }

  if (subtotalEl) subtotalEl.textContent = formatPrice(state.subtotal);
  if (shippingEl) shippingEl.textContent = formatPrice(state.shippingFee);
  if (discountEl) discountEl.textContent = `-${formatPrice(state.discount)}`;
  if (totalEl) totalEl.textContent = formatPrice(state.totalAmount + state.shippingFee);

  renderDeliveryForms();
  bindDeliveryFormEvents();
  updateSplitWarningDisplays();
  updateSubmitButtonState();
}
function bindEvents() {
  const paymentMethods = document.querySelectorAll('[data-payment-method]');
  const accountTransferType = document.querySelector('[data-account-transfer-type]');
  const agreeCheckbox = document.querySelector('[data-order-agree]');
  const quoteDownloadButton = null;
  const submitButton = document.querySelector('[data-order-submit]');
  const formFields = document.querySelectorAll('input, select, textarea');
  const addDeliveryBtn = document.getElementById('addDeliveryBtn');
  const removeDeliveryBtn = document.getElementById('removeDeliveryBtn');

  if (addDeliveryBtn) {
    addDeliveryBtn.addEventListener('click', addDeliveryForm);
  }

  if (removeDeliveryBtn) {
    removeDeliveryBtn.addEventListener('click', () => {
      if (state.deliveries.length <= 1) {
        return;
      }
      removeDeliveryForm(state.deliveries.length - 1);
    });
  }

  paymentMethods.forEach((input) => {
    input.addEventListener('change', (event) => {
      state.paymentMethod = event.target.value || 'ACCOUNT';
      render();
    });
  });

  if (accountTransferType) {
    accountTransferType.addEventListener('change', (event) => {
      state.accountTransferType = event.target.value || 'BANK_TRANSFER';
      render();
    });
  }

  if (agreeCheckbox) {
    agreeCheckbox.addEventListener('change', (event) => {
      state.agreed = event.target.checked;
      render();
    });
  }

  formFields.forEach((field) => {
    if (field.matches('[type="button"], [type="submit"], [type="checkbox"], [type="radio"]')) {
      return;
    }

    field.addEventListener('input', render);
    field.addEventListener('change', render);
  });

  if (submitButton) {
    submitButton.addEventListener('click', handleSubmit);
  }

  if (quoteDownloadButton) {
    quoteDownloadButton.addEventListener('click', () => {
      window.alert('최종 견적서 다운로드 기능은 준비 중입니다.');
    });
  }
}

function bindOrderQuoteModal() {
  const quotePreviewButton = document.querySelector('[data-quote-download]');
  const quoteModal = document.getElementById('orderQuoteModal');
  const quoteModalCloseButton = document.getElementById('orderQuoteModalClose');

  if (!quotePreviewButton || !quoteModal) {
    return;
  }

  const openQuoteModal = () => {
    quoteModal.classList.add('is-open');
    quoteModal.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
  };

  const closeQuoteModal = () => {
    quoteModal.classList.remove('is-open');
    quoteModal.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';
  };

  quotePreviewButton.addEventListener('click', async () => {
    const estimateId = getEstimateId();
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
      fillOrderQuoteModal(estimate);
      openQuoteModal();
    } catch (error) {
      console.error(error);
      window.alert(error?.message || '견적서 조회 중 오류가 발생했습니다.');
    }
  });

  quoteModalCloseButton?.addEventListener('click', closeQuoteModal);

  quoteModal.addEventListener('click', (event) => {
    if (event.target === quoteModal) {
      closeQuoteModal();
    }
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && quoteModal.classList.contains('is-open')) {
      closeQuoteModal();
    }
  });
}

async function handleSubmit() {
  if (!isOrderFormValid()) {
    return;
  }

  try {
    const estimateId = getEstimateId();
    const checkoutReferenceId = getCheckoutReferenceId();
    const paymentReferenceId = `order-${checkoutReferenceId}-${Date.now().toString().slice(-6)}`;
    const selectedPaymentMethod = getSelectedPaymentMethod();
    const splitValidation = validateDeliverySplitQuantities();

    if (!splitValidation.valid) {
      window.alert(splitValidation.message);
      return;
    }

    if (!estimateId) {
      window.alert('견적 정보가 올바르지 않습니다.');
      return;
    }

    if (selectedPaymentMethod === 'CARD' || selectedPaymentMethod === 'BANK_TRANSFER') {
      const primaryDelivery = state.deliveries[0] || {};




     const paymentRequest = {
       storeId: getPageValue('portoneStoreId'),
       channelKey: getPageValue('portoneChannelKey'),
       paymentId: paymentReferenceId,
       orderName: getPageValue('orderName'),
       totalAmount: state.totalAmount,
       currency: 'CURRENCY_KRW',
       payMethod: selectedPaymentMethod === 'CARD' ? 'CARD' : 'TRANSFER',
       customer: {
         fullName: primaryDelivery.receiverName || getPageValue('buyerName'),
         phoneNumber: String(primaryDelivery.receiverPhone || '').replace(/\D/g, ''),
         email: getPageValue('buyerEmail')
       }
     };

     console.log('[PortOne payload]', paymentRequest);

     const response = await PortOne.requestPayment(paymentRequest);


      if (response.code) {
        window.alert(response.message || '결제 요청 중 오류가 발생했습니다.');
        return;
      }

      await submitPaymentComplete({
        ...buildCommonPaymentPayload(estimateId),
        paymentId: response.paymentId,
        paymentMethod: selectedPaymentMethod,
        currency: 'KRW',
        gatewayTransactionId: paymentReferenceId,
        gatewayProvider: response.pgProvider || '',
        bankName: response.bankName || document.getElementById('bankName')?.value || '',
        depositorName: document.getElementById('depositorName')?.value || ''
      });
      return;
    }

    await submitPaymentComplete({
      ...buildCommonPaymentPayload(estimateId),
      paymentId: paymentReferenceId,
      paymentMethod: 'VIRTUAL_ACCOUNT',
      currency: 'KRW',
      gatewayTransactionId: paymentReferenceId,
      gatewayProvider: '',
      virtualAccountBankName: document.getElementById('bankName')?.value || '',
      virtualAccountNumber: '',
      virtualAccountHolder: '',
      depositDueAt: null
    });
  } catch (error) {
    window.alert(error?.message || '결제 처리 중 오류가 발생했습니다.');
  }
}

function init() {
  const agreeCheckbox = document.querySelector('[data-order-agree]');
  const checkedPayment = document.querySelector('[data-payment-method]:checked');
  const accountTransferType = document.querySelector('[data-account-transfer-type]');

  state.agreed = agreeCheckbox ? agreeCheckbox.checked : false;
  state.paymentMethod = checkedPayment ? checkedPayment.value || 'ACCOUNT' : 'ACCOUNT';
  state.accountTransferType = accountTransferType ? accountTransferType.value || 'BANK_TRANSFER' : 'BANK_TRANSFER';

  if (!state.deliveries.length) {
    state.deliveries = [
      {
        seq: 1,
        receiverName: '',
        receiverPhone: '',
        receiverZip: '',
        receiverAddress: '',
        receiverDetailAddress: '',
        deliveryMemoType: 'call',
        deliveryMemo: '',
        items: createEmptyDeliveryItems().map((item) => ({
          ...item,
          quantity: isMultiDelivery ? 0 : item.maxQuantity
        }))
      }
    ];
  }

  bindEvents();
  bindOrderQuoteModal();
  render();
  renderSelectionSummaries();
}

function updateSubmitButtonState() {
  const submitButton = document.querySelector('[data-order-submit]');
  const addDeliveryBtn = document.getElementById('addDeliveryBtn');
  const isFormValid = isOrderFormValid();
  const removeDeliveryBtn = document.getElementById('removeDeliveryBtn');
  const hasVisibleWarning = hasActiveDeliveryWarnings();

  if (!submitButton) {
    return;
  }

  submitButton.disabled = !isFormValid || hasVisibleWarning;
  submitButton.setAttribute('aria-disabled', String(!isFormValid || hasVisibleWarning));

  if (addDeliveryBtn) {
    const canAddDelivery = isMultiDelivery && state.deliveries.length < 3;
    addDeliveryBtn.disabled = !canAddDelivery;
    addDeliveryBtn.setAttribute('aria-disabled', String(!canAddDelivery));
  }

  if (removeDeliveryBtn) {
    const canRemoveDelivery = isMultiDelivery && state.deliveries.length > 1;
    removeDeliveryBtn.disabled = !canRemoveDelivery;
    removeDeliveryBtn.setAttribute('aria-disabled', String(!canRemoveDelivery));
  }
}

function showDeliveryWarningMessage(message) {
  const warningElement = document.getElementById('deliveryWarningMessage');
  if (!warningElement) {
    return;
  }

  warningElement.textContent = message;
  warningElement.hidden = false;
}

function hideDeliveryWarningMessage() {
  const warningElement = document.getElementById('deliveryWarningMessage');
  if (!warningElement) {
    return;
  }

  warningElement.hidden = true;
}

function showDeliverySplitWarningMessage() {
  const warningElement = document.getElementById('deliverySplitWarningMessage');
  if (!warningElement) {
    return;
  }

  warningElement.hidden = false;
}

function hideDeliverySplitWarningMessage() {
  const warningElement = document.getElementById('deliverySplitWarningMessage');
  if (!warningElement) {
    return;
  }

  warningElement.hidden = true;
}

function getDeliveryTotalWarningElement() {
  let warningElement = document.getElementById('deliveryTotalWarningMessage');
  if (warningElement) {
    return warningElement;
  }

  const warningsContainer = document.querySelector('.order-deliveries__warnings');
  if (!warningsContainer) {
    return null;
  }

  warningElement = document.createElement('p');
  warningElement.id = 'deliveryTotalWarningMessage';
  warningElement.className = 'order-deliveries__warning';
  warningElement.hidden = true;
  warningElement.textContent = '총수량이 맞아야 합니다.';
  warningsContainer.appendChild(warningElement);

  return warningElement;
}

function showDeliveryTotalWarningMessage() {
  const warningElement = getDeliveryTotalWarningElement();
  if (!warningElement) {
    return;
  }

  warningElement.hidden = false;
}

function hideDeliveryTotalWarningMessage() {
  const warningElement = document.getElementById('deliveryTotalWarningMessage');
  if (!warningElement) {
    return;
  }

  warningElement.hidden = true;
}

function getDeliveryDuplicateWarningElement() {
  let warningElement = document.getElementById('deliveryDuplicateWarningMessage');
  if (warningElement) {
    return warningElement;
  }

  const warningsContainer = document.querySelector('.order-deliveries__warnings');
  if (!warningsContainer) {
    return null;
  }

  warningElement = document.createElement('p');
  warningElement.id = 'deliveryDuplicateWarningMessage';
  warningElement.className = 'order-deliveries__warning';
  warningElement.hidden = true;
  warningElement.textContent = '동일한 배송지는 중복으로 입력할 수 없습니다.';
  warningsContainer.appendChild(warningElement);

  return warningElement;
}

function showDeliveryDuplicateWarningMessage() {
  const warningElement = getDeliveryDuplicateWarningElement();
  if (!warningElement) {
    return;
  }

  warningElement.hidden = false;
}

function hideDeliveryDuplicateWarningMessage() {
  const warningElement = document.getElementById('deliveryDuplicateWarningMessage');
  if (!warningElement) {
    return;
  }

  warningElement.hidden = true;
}

function hasActiveDeliveryWarnings() {
  const warningMessages = [
    document.getElementById('deliveryWarningMessage'),
    document.getElementById('deliverySplitWarningMessage'),
    document.getElementById('deliveryTotalWarningMessage'),
    document.getElementById('deliveryDuplicateWarningMessage')
  ];

  return warningMessages.some((element) => element && !element.hidden);
}
function isOrderFormValid() {
  if (!state.agreed) return false;

  const paymentValid = getRequiredFields().every(hasFilledValue);
  if (!paymentValid) return false;

  const deliveriesValid = state.deliveries.every((delivery) => {
    if (!delivery.receiverName?.trim()) return false;
    if (!delivery.receiverPhone?.trim()) return false;
    if (!delivery.receiverZip?.trim()) return false;
    if (!delivery.receiverAddress?.trim()) return false;
    if (!delivery.receiverDetailAddress?.trim()) return false;
    if (delivery.deliveryMemoType === 'custom' && !delivery.deliveryMemo?.trim()) return false;
    if (!Array.isArray(delivery.items) || delivery.items.length === 0) return false;
    return true;
  });

  if (!deliveriesValid) return false;

  if (hasDuplicateDeliveryAddress()) return false;

  const splitValidation = validateDeliverySplitQuantities();
  return splitValidation.valid;
}

function getRequiredFields() {
  const selectors = [];

  if (state.paymentMethod === 'ACCOUNT') {
    selectors.push('#bankName');

    if (getSelectedPaymentMethod() === 'VIRTUAL_ACCOUNT') {
      selectors.push('#depositorName');
    }
  }

  return selectors
    .map((selector) => document.querySelector(selector))
    .filter((field) => field && !field.hidden);
}

function hasFilledValue(field) {
  return String(field.value ?? '').trim().length > 0;
}

function formatPrice(value) {
  return `${Number(value).toLocaleString('ko-KR')}원`;
}

function getPageValue(key, fallback = '') {
  const value = pageData[key];
  return value !== undefined && value !== null && value !== '' ? value : fallback;
}

function getCheckoutReferenceId() {
  const estimateId = getPageValue('estimateId');
  if (estimateId) {
    return estimateId;
  }

  return 'temp';
}

function getEstimateId() {
  return getPageValue('estimateId', null);
}

function getSelectedPaymentMethod() {
  return state.paymentMethod === 'ACCOUNT' ? state.accountTransferType : 'CARD';
}

function getDeliveryMemoValue() {
  const memoSelect = document.getElementById('deliveryMemo');
  const customMemo = document.getElementById('deliveryMemoCustom')?.value?.trim() || '';

  if (state.deliveryMemo === 'custom') {
    return customMemo;
  }

  return memoSelect?.selectedOptions?.[0]?.text || '';
}

function buildCommonPaymentPayload(estimateId) {
  return {
    estimateId,
    amount: state.totalAmount,
    deliveries: state.deliveries.map((delivery, index) => ({
      seq: index + 1,
      receiverName: delivery.receiverName || '',
      receiverPhone: delivery.receiverPhone || '',
      receiverZip: delivery.receiverZip || '',
      receiverAddress: delivery.receiverAddress || '',
      receiverDetailAddress: delivery.receiverDetailAddress || '',
      deliveryMemoType: delivery.deliveryMemoType || 'none',
      deliveryMemo: delivery.deliveryMemoType === 'custom'
        ? (delivery.deliveryMemo || '')
        : getMemoLabel(delivery.deliveryMemoType),
      items: delivery.items
        .filter((item) => Number(item.quantity || 0) > 0)
        .map((item) => ({
          estimateItemId: item.estimateItemId,
          optionValueIds: item.optionValueIds || [],
          quantity: Number(item.quantity || 0)
        }))
    })),
    bankName: document.getElementById('bankName')?.value || '',
    depositorName: document.getElementById('depositorName')?.value || '',
    agreedToOrder: !!state.agreed
  };
}

function getMemoLabel(memoType) {
  switch (memoType) {
    case 'none':
      return '배송 전 연락 없이 출고';
    case 'call':
      return '배송 전 연락 요청';
    case 'security':
      return '경비실 수령 요청';
    default:
      return '';
  }
}

async function submitPaymentComplete(payload) {
  const result = await fetch('/api/order/payment/complete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(payload)
  });

  if (!result.ok) {
    const text = await result.text();
    throw new Error(text || '결제 완료 처리 중 오류가 발생했습니다.');
  }

  const redirectUrl = await result.text();
  window.location.href = redirectUrl || '/';
}

function normalizeSelections(value) {
  let current = value;

  for (let i = 0; i < 3; i += 1) {
    if (Array.isArray(current)) {
      return current;
    }

    if (typeof current !== 'string') {
      return [];
    }

    const trimmed = current.trim();

    if (!trimmed) {
      return [];
    }

    try {
      current = JSON.parse(trimmed);
    } catch (error) {
      return [];
    }
  }

  return Array.isArray(current) ? current : [];
}

function extractOptionValueIds(selections) {
  if (!Array.isArray(selections) || selections.length === 0) {
    return [];
  }

  if (selections.every(selection => Number.isFinite(Number(selection)))) {
    return selections.map(Number);
  }

  return Array.isArray(selections[0]?.optionValueIds)
    ? selections[0].optionValueIds
    : [];
}

const OPTION_VALUE_LABELS = {};

function buildSelectionSummary(rawSelections, rawGroups) {
  const selections = normalizeSelections(rawSelections);

  if (!Array.isArray(selections) || selections.length === 0) {
    return '옵션정보 없음';
  }

  let groups = [];

  if (typeof rawGroups === 'string' && rawGroups.trim()) {
    try {
      const parsedGroups = JSON.parse(rawGroups);
      if (Array.isArray(parsedGroups)) {
        groups = parsedGroups;
      }
    } catch (error) {
      groups = [];
    }
  }

  if (selections.every(selection => Number.isFinite(Number(selection)))) {
    const optionNames = selections.map((id) => OPTION_VALUE_LABELS[id] ?? `옵션 ${id}`);
    return optionNames.join(' / ');
  }

  return selections.map((selection) => {
    const optionIds = Array.isArray(selection.optionValueIds) ? selection.optionValueIds : [];
    const optionNames = optionIds.map((id) => OPTION_VALUE_LABELS[id] ?? `옵션 ${id}`);
    const quantity = selection.quantity ?? 0;

    if (Array.isArray(groups) && groups.length === optionNames.length) {
      const groupedText = groups
        .map((group, index) => `${group}: ${optionNames[index]}`)
        .join(' / ');
      return `${groupedText} / 수량 ${quantity}개`;
    }

    return `${optionNames.join(' / ')} / 수량 ${quantity}개`;
  }).join(', ');
}

function buildOrderItemsPayload() {
  return Array.from(document.querySelectorAll('[data-order-item]')).map((item) => {
    const quantity = Number(item.dataset.quantity || 0);
    const selections = normalizeSelections(item.dataset.selections);

    let optionValueIds = [];

    optionValueIds = extractOptionValueIds(selections);

    return {
      estimateItemId: Number(item.dataset.estimateItemId || 0),
      optionValueIds,
      quantity
    };
  });
}

document.addEventListener('DOMContentLoaded', init);

function renderSelectionSummaries() {
  const summaryEls = document.querySelectorAll('.option-summary');

  summaryEls.forEach((el) => {
    const summary = buildSelectionSummary(el.dataset.summary, el.dataset.groups);
    el.textContent = `옵션정보 : ${summary}`;
  });
}

function renderMemberAddressPicker(index) {
  if (state.addressPickerIndex !== index) {
    return '';
  }

  if (state.addressLoading) {
    return `
      <div class="member-address-picker order-form-grid__wide">
        <p class="member-address-picker__empty">등록된 배송지를 불러오는 중입니다.</p>
      </div>
    `;
  }

  const addresses = Array.isArray(state.memberAddresses) ? state.memberAddresses : [];

  if (addresses.length === 0) {
    return `
      <div class="member-address-picker order-form-grid__wide">
        <p class="member-address-picker__empty">마이페이지에 등록된 배송지가 없습니다.</p>
      </div>
    `;
  }

  return `
    <div class="member-address-picker order-form-grid__wide">
      ${addresses.map((address, addressIndex) => `
        <button class="member-address-card" type="button" data-apply-member-address="${index}" data-address-index="${addressIndex}">
          <span class="member-address-card__title">
            ${escapeOrderHtml(address.title || '배송지')}
            ${address.primary ? '<em>기본</em>' : ''}
          </span>
          <span class="member-address-card__address">
            [${escapeOrderHtml(address.zipCode)}] ${escapeOrderHtml(address.address)}
          </span>
          <span class="member-address-card__detail">${escapeOrderHtml(address.detail)}</span>
        </button>
      `).join('')}
    </div>
  `;
}

function renderDeliveryForms() {
  const container = document.getElementById('deliveryForms');
  if (!container) return;

  container.innerHTML = state.deliveries.map((delivery, index) => `
    <div class="order-form-grid delivery-form" data-delivery-index="${index}">
      <div class="delivery-form__header order-form-grid__wide">
        <div class="delivery-form__title-wrap">
          <strong class="delivery-form__title">배송지 ${index + 1}</strong>
          <span class="delivery-form__subtitle">${index === 0 ? '기본 배송지 입력' : '추가 배송지 입력'}</span>
        </div>
        <button class="btn-ghost delivery-form__address" type="button" data-open-member-address="${index}">
          <i class="fas fa-map-marker-alt" aria-hidden="true"></i>
          내 주소지
        </button>
      </div>

      ${renderMemberAddressPicker(index)}

      <div class="field">
        <label class="field__label" for="receiverName_${index}">받는 분 이름</label>
        <input class="field__input" id="receiverName_${index}" data-delivery-field="receiverName" data-index="${index}" type="text" value="${delivery.receiverName || ''}">
      </div>

      <div class="field">
        <label class="field__label" for="receiverPhone_${index}">연락처</label>
        <input class="field__input" id="receiverPhone_${index}" data-delivery-field="receiverPhone" data-index="${index}" type="tel" value="${delivery.receiverPhone || ''}">
        <span class="field__hint">- 없이 입력해 주세요.</span>
      </div>

      <div class="field order-form-grid__wide">
        <label class="field__label" for="receiverZip_${index}">우편번호 입력</label>
        <div class="order-inline">
          <input id="receiverZip_${index}" data-delivery-field="receiverZip" data-index="${index}" placeholder="우편번호" readonly type="text" value="${delivery.receiverZip || ''}">
          <input id="receiverAddress_${index}" data-delivery-field="receiverAddress" data-index="${index}" placeholder="기본주소" readonly type="text" value="${delivery.receiverAddress || ''}">
          <input id="receiverDetailAddress_${index}" data-delivery-field="receiverDetailAddress" data-index="${index}" placeholder="상세주소" type="text" value="${delivery.receiverDetailAddress || ''}">
          <button type="button" onclick="openAddressSearchForDelivery(${index})">우편번호 찾기</button>
        </div>
      </div>

      <div class="field order-form-grid__wide">
        <label class="field__label" for="deliveryMemo_${index}">배송 요청사항</label>
        <select class="field__select" data-delivery-field="deliveryMemoType" data-index="${index}" id="deliveryMemo_${index}">
          <option value="none" ${delivery.deliveryMemoType === 'none' ? 'selected' : ''}>배송 전 연락 없이 출고</option>
          <option value="call" ${delivery.deliveryMemoType === 'call' ? 'selected' : ''}>배송 전 연락 요청</option>
          <option value="security" ${delivery.deliveryMemoType === 'security' ? 'selected' : ''}>경비실 수령 요청</option>
          <option value="custom" ${delivery.deliveryMemoType === 'custom' ? 'selected' : ''}>직접 입력</option>
        </select>
      </div>

      <div class="field order-form-grid__wide" ${delivery.deliveryMemoType === 'custom' ? '' : 'hidden'}>
        <label class="field__label" for="deliveryMemoCustom_${index}">요청사항 직접 입력</label>
        <textarea class="field__textarea" id="deliveryMemoCustom_${index}" data-delivery-field="deliveryMemo" data-index="${index}" rows="4">${delivery.deliveryMemoType === 'custom' ? (delivery.deliveryMemo || '') : ''}</textarea>
      </div>

      ${isMultiDelivery ? `
      <div class="field order-form-grid__wide">
        <div class="delivery-split__header">
          <label class="field__label">상품 수량 분배</label>
          <span class="delivery-split__hint">옵션별 수량을 빠르게 나눠 입력하세요.</span>
        </div>
        <div class="delivery-item-splits">
          <div class="delivery-item-splits__legend">
            <span>옵션</span>
            <span>총 가능 수량</span>
            <span>남은 수량</span>
            <span>입력 수량</span>
          </div>
          ${delivery.items.map((item, itemIndex) => `
            <div class="delivery-item-split">
              <div class="delivery-item-split__option">${item.optionSummary || '옵션 정보 없음'}</div>
              <div class="delivery-item-split__value"><strong>${item.maxQuantity}개</strong></div>
              <div class="delivery-item-split__value" data-remaining-quantity data-estimate-item-id="${item.estimateItemId}" data-delivery-index="${index}">
                ${getUnallocatedQuantity(item.estimateItemId)}개
              </div>
              <div class="delivery-item-split__input-wrap">
                <input
                  class="field__input delivery-item-split__input"
                  type="number"
                  min="0"
                  max="${item.maxQuantity}"
                  value="${item.quantity || 0}"
                  data-delivery-item-qty
                  data-estimate-item-id="${item.estimateItemId}"
                  data-delivery-index="${index}"
                  data-item-index="${itemIndex}"
                  placeholder="분배 수량 입력">
                <span class="delivery-item-split__unit">개</span>
              </div>
            </div>
          `).join('')}
        </div>
      </div>
      ` : ''}
    </div>
  `).join('');
}

function bindDeliveryFormEvents() {
  document.querySelectorAll('[data-delivery-field]').forEach((field) => {
    field.addEventListener('input', handleDeliveryFieldChange);
    field.addEventListener('change', handleDeliveryFieldChange);
  });

  document.querySelectorAll('[data-delivery-item-qty]').forEach((field) => {
    field.addEventListener('input', handleDeliveryItemQuantityChange);
    field.addEventListener('change', handleDeliveryItemQuantityChange);
  });

  document.querySelectorAll('[data-open-member-address]').forEach((button) => {
    button.addEventListener('click', handleMemberAddressOpen);
  });

  document.querySelectorAll('[data-apply-member-address]').forEach((button) => {
    button.addEventListener('click', handleMemberAddressApply);
  });
}

async function loadMemberAddresses() {
  if (Array.isArray(state.memberAddresses)) {
    return state.memberAddresses;
  }

  state.addressLoading = true;
  render();

  try {
    const response = await fetch('/api/member/address');
    if (!response.ok) {
      throw new Error('배송지 목록을 불러오지 못했습니다.');
    }

    const body = await response.json();
    state.memberAddresses = Array.isArray(body?.data) ? body.data : [];
    return state.memberAddresses;
  } catch (error) {
    console.error(error);
    state.memberAddresses = [];
    window.alert(error?.message || '배송지 목록을 불러오지 못했습니다.');
    return state.memberAddresses;
  } finally {
    state.addressLoading = false;
  }
}

async function handleMemberAddressOpen(event) {
  const index = Number(event.currentTarget.dataset.openMemberAddress);
  if (Number.isNaN(index) || !state.deliveries[index]) {
    return;
  }

  state.addressPickerIndex = state.addressPickerIndex === index ? null : index;

  if (state.addressPickerIndex === null) {
    render();
    return;
  }

  await loadMemberAddresses();
  render();
}

function handleMemberAddressApply(event) {
  const deliveryIndex = Number(event.currentTarget.dataset.applyMemberAddress);
  const addressIndex = Number(event.currentTarget.dataset.addressIndex);
  const address = Array.isArray(state.memberAddresses) ? state.memberAddresses[addressIndex] : null;

  if (Number.isNaN(deliveryIndex) || !state.deliveries[deliveryIndex] || !address) {
    return;
  }

  state.deliveries[deliveryIndex].receiverZip = address.zipCode || '';
  state.deliveries[deliveryIndex].receiverAddress = address.address || '';
  state.deliveries[deliveryIndex].receiverDetailAddress = address.detail || '';
  state.addressPickerIndex = null;
  render();
}

function handleDeliveryItemQuantityChange(event) {
  const deliveryIndex = Number(event.target.dataset.deliveryIndex);
  const itemIndex = Number(event.target.dataset.itemIndex);

  if (Number.isNaN(deliveryIndex) || Number.isNaN(itemIndex)) return;
  if (!state.deliveries[deliveryIndex]) return;
  if (!state.deliveries[deliveryIndex].items[itemIndex]) return;

  const nextValue = Math.max(0, Number(event.target.value || 0));
  const targetItem = state.deliveries[deliveryIndex].items[itemIndex];
  const currentQuantity = Number(targetItem.quantity || 0);
  const unallocatedQuantity = getUnallocatedQuantity(targetItem.estimateItemId);
  const maxAllowed = Math.min(
    Number(targetItem.maxQuantity || 0),
    unallocatedQuantity + currentQuantity
  );

  if (nextValue > maxAllowed) {
    targetItem.quantity = maxAllowed;
  } else {
    targetItem.quantity = nextValue;
  }

  event.target.max = String(maxAllowed);
  event.target.value = targetItem.quantity;
  updateSplitWarningDisplays();
  updateSubmitButtonState();
  scheduleRemainingQuantityUpdate();
}

function handleDeliveryFieldChange(event) {
  const index = Number(event.target.dataset.index);
  const field = event.target.dataset.deliveryField;
  if (Number.isNaN(index) || !field || !state.deliveries[index]) return;

  state.deliveries[index][field] = event.target.value;
  updateSplitWarningDisplays();
  updateSubmitButtonState();

  if (field === 'deliveryMemoType') {
    if (event.target.value !== 'custom') {
      state.deliveries[index].deliveryMemo = '';
    }
    render();
  }
}

function addDeliveryForm() {
  if (!isMultiDelivery) return;

  if (!hasRemainingDeliveryItems()) {
    showDeliveryWarningMessage('더이상 나눌 제품이 없습니다.');
    updateSubmitButtonState();
    return;
  }

  hideDeliveryWarningMessage();

  if (state.deliveries.length >= 3) {
    window.alert('배송지는 최대 3개까지 추가할 수 있습니다.');
    return;
  }

  state.deliveries.push({
    seq: state.deliveries.length + 1,
    receiverName: '',
    receiverPhone: '',
    receiverZip: '',
    receiverAddress: '',
    receiverDetailAddress: '',
    deliveryMemoType: 'call',
    deliveryMemo: '',
    items: createEmptyDeliveryItems()
  });

  render();
}

function removeDeliveryForm(index) {
  if (index === 0) return;
  state.deliveries.splice(index, 1);
  state.deliveries = state.deliveries.map((delivery, idx) => ({
    ...delivery,
    seq: idx + 1
  }));
  hideDeliveryWarningMessage();
  hideDeliverySplitWarningMessage();
  hideDeliveryTotalWarningMessage();
  render();
}

function openAddressSearchForDelivery(index) {
  new daum.Postcode({
    oncomplete(data) {
      let address = '';

      if (data.userSelectedType === 'R') {
        address = data.roadAddress;
      } else {
        address = data.jibunAddress;
      }

      state.deliveries[index].receiverZip = data.zonecode;
      state.deliveries[index].receiverAddress = address;
      render();
    }
  }).open();
}

function getEstimateItemsForDelivery() {
  return Array.from(document.querySelectorAll('[data-order-item]')).map((item) => {
    const quantity = Number(item.dataset.quantity || 0);
    const selections = normalizeSelections(item.dataset.selections);

    let optionValueIds = [];
    optionValueIds = extractOptionValueIds(selections);

    return {
      estimateItemId: Number(item.dataset.estimateItemId || 0),
      productName: item.dataset.productName || '',
      optionSummary: item.dataset.optionSummary || '옵션 정보 없음',
      quantity,
      optionValueIds
    };
  });
}

function createEmptyDeliveryItems() {
  return getEstimateItemsForDelivery().map((item) => ({
    estimateItemId: item.estimateItemId,
    productName: item.productName,
    optionSummary: item.optionSummary,
    maxQuantity: item.quantity,
    optionValueIds: Array.isArray(item.optionValueIds) ? [...item.optionValueIds] : [],
    quantity: 0
  }));
}
function getRemainingQuantity(estimateItemId, currentDeliveryIndex) {
  const baseItem = getEstimateItemsForDelivery().find((item) => item.estimateItemId === estimateItemId);
  if (!baseItem) return 0;

  const totalAllocated = state.deliveries.reduce((sum, delivery, deliveryIndex) => {
    const targetItem = delivery.items.find((item) => item.estimateItemId === estimateItemId);
    if (!targetItem) return sum;

    if (deliveryIndex === currentDeliveryIndex) {
      return sum;
    }

    return sum + Number(targetItem.quantity || 0);
  }, 0);

  return Math.max(0, baseItem.quantity - totalAllocated);
}

function getAllocatedQuantity(estimateItemId) {
  return state.deliveries.reduce((sum, delivery) => {
    const targetItem = delivery.items.find((item) => item.estimateItemId === estimateItemId);
    return sum + Number(targetItem?.quantity || 0);
  }, 0);
}

function getUnallocatedQuantity(estimateItemId) {
  const baseItem = getEstimateItemsForDelivery().find((item) => item.estimateItemId === estimateItemId);
  if (!baseItem) {
    return 0;
  }

  return Math.max(0, baseItem.quantity - getAllocatedQuantity(estimateItemId));
}

function hasRemainingDeliveryItems() {
  return getEstimateItemsForDelivery().some((item) => getUnallocatedQuantity(item.estimateItemId) > 0);
}

function getTotalSelectedQuantity() {
  return state.deliveries.reduce((deliverySum, delivery) => {
    return deliverySum + (delivery.items || []).reduce((itemSum, item) => {
      return itemSum + Number(item.quantity || 0);
    }, 0);
  }, 0);
}

function hasEmptyDeliveryAllocation() {
  if (!isMultiDelivery) {
    return false;
  }

  return hasRemainingDeliveryItems();
}

function scheduleRemainingQuantityUpdate() {
  if (remainingQuantityFrame) {
    cancelAnimationFrame(remainingQuantityFrame);
  }

  remainingQuantityFrame = requestAnimationFrame(() => {
    updateRemainingQuantityDisplays();
    updateSplitWarningDisplays();
    if (hasRemainingDeliveryItems()) {
      hideDeliveryWarningMessage();
    }
    updateSubmitButtonState();
    remainingQuantityFrame = null;
  });
}

function updateRemainingQuantityDisplays() {
  document.querySelectorAll('[data-remaining-quantity]').forEach((element) => {
    const estimateItemId = Number(element.dataset.estimateItemId);
    const deliveryIndex = Number(element.dataset.deliveryIndex);

    if (Number.isNaN(estimateItemId) || Number.isNaN(deliveryIndex)) {
      return;
    }

    const remaining = getUnallocatedQuantity(estimateItemId);
    element.textContent = `${remaining}개`;
  });

  document.querySelectorAll('[data-delivery-item-qty]').forEach((input) => {
    const estimateItemId = Number(input.dataset.estimateItemId);
    const deliveryIndex = Number(input.dataset.deliveryIndex);
    const itemIndex = Number(input.dataset.itemIndex);

    if (Number.isNaN(estimateItemId) || Number.isNaN(deliveryIndex) || Number.isNaN(itemIndex)) {
      return;
    }

    const delivery = state.deliveries[deliveryIndex];
    const targetItem = delivery?.items?.[itemIndex];

    if (!targetItem) {
      return;
    }

    const maxAllowed = Math.min(
      Number(targetItem.maxQuantity || 0),
      getUnallocatedQuantity(estimateItemId) + Number(targetItem.quantity || 0)
    );
    input.max = String(maxAllowed);
    input.value = String(targetItem.quantity || 0);
  });
}

function updateSplitWarningDisplays() {
  const shouldShowEmptyWarning = hasEmptyDeliveryAllocation();
  const shouldShowTotalWarning = hasMismatchedAllocatedQuantity();
  const shouldShowDuplicateWarning = hasDuplicateDeliveryAddress();

  if (shouldShowEmptyWarning) {
    showDeliverySplitWarningMessage();
  } else {
    hideDeliverySplitWarningMessage();
  }

  if (shouldShowTotalWarning) {
    showDeliveryTotalWarningMessage();
  } else {
    hideDeliveryTotalWarningMessage();
  }

  if (shouldShowDuplicateWarning) {
    showDeliveryDuplicateWarningMessage();
  } else {
    hideDeliveryDuplicateWarningMessage();
  }
}

function normalizeDeliveryAddress(delivery) {
  return [
    delivery?.receiverZip,
    delivery?.receiverAddress,
    delivery?.receiverDetailAddress
  ]
    .map((value) => String(value ?? '').trim().replace(/\s+/g, ' '))
    .join('|');
}

function hasDuplicateDeliveryAddress() {
  if (!isMultiDelivery || state.deliveries.length < 2) {
    return false;
  }

  const seen = new Set();

  for (const delivery of state.deliveries) {
    const addressKey = normalizeDeliveryAddress(delivery);

    if (addressKey === '||') {
      continue;
    }

    if (seen.has(addressKey)) {
      return true;
    }

    seen.add(addressKey);
  }

  return false;
}

function hasMismatchedAllocatedQuantity() {
  const baseItems = getEstimateItemsForDelivery();

  if (getTotalSelectedQuantity() < 1) {
    return false;
  }

  return baseItems.some((baseItem) => {
    const total = state.deliveries.reduce((sum, delivery) => {
      const target = delivery.items.find((item) => item.estimateItemId === baseItem.estimateItemId);
      return sum + Number(target?.quantity || 0);
    }, 0);

    return total !== baseItem.quantity;
  });
}

function validateDeliverySplitQuantities() {
  const baseItems = getEstimateItemsForDelivery();
  const totalAllocatedQuantity = baseItems.reduce((sum, baseItem) => {
    return sum + state.deliveries.reduce((deliverySum, delivery) => {
      const target = delivery.items.find((item) => item.estimateItemId === baseItem.estimateItemId);
      return deliverySum + Number(target?.quantity || 0);
    }, 0);
  }, 0);

  if (totalAllocatedQuantity < 1) {
    return {
      valid: false,
      message: '최소 1개 이상의 수량을 선택하셔야 합니다.'
    };
  }

  if (hasDuplicateDeliveryAddress()) {
    return {
      valid: false,
      message: '동일한 배송지는 중복으로 입력할 수 없습니다.'
    };
  }

  for (const baseItem of baseItems) {
    const total = state.deliveries.reduce((sum, delivery) => {
      const target = delivery.items.find((item) => item.estimateItemId === baseItem.estimateItemId);
      return sum + Number(target?.quantity || 0);
    }, 0);

    if (total !== baseItem.quantity) {
      return {
        valid: false,
        message: `${baseItem.productName}의 분배 수량 합계가 원래 수량과 일치하지 않습니다.`
      };
    }
  }

  return { valid: true };
}
