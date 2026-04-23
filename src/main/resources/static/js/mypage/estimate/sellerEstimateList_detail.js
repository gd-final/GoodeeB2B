function formatSellerCurrency(value) {
  return Number(value ?? 0).toLocaleString('ko-KR') + '\uC6D0';
}

function sellerSplitPhone(phone) {
  const parts = String(phone ?? '').split('-');
  return [parts[0] ?? '', parts[1] ?? '', parts[2] ?? ''];
}

function setSellerInputValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.value = value ?? '';
  }
}

function setSellerTextValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.textContent = value ?? '';
  }
}

function hasSellerTextValue(value) {
  return String(value ?? '').trim().length > 0;
}

function setSellerRequestWrapperVisible(textareaId, visible) {
  const textarea = document.getElementById(textareaId);
  const wrapper = textarea?.closest('.estimate-request-wrapper');
  if (wrapper) {
    wrapper.style.display = visible ? '' : 'none';
  }
}

const quoteShared = window.quoteShared ?? {};

function formatSellerHistoryTime(value) {
  return quoteShared.formatHistoryTime
    ? quoteShared.formatHistoryTime(value)
    : '-';
}

function renderSellerRequestHistoryList(listElement, histories, emptyText) {
  if (quoteShared.renderRequestHistoryList) {
    quoteShared.renderRequestHistoryList(listElement, histories, emptyText);
    return;
  }

  if (!listElement) {
    return;
  }

  if (!histories || histories.length === 0) {
    listElement.innerHTML = `<li class="estimate-history-panel__empty">${emptyText}</li>`;
    return;
  }

  listElement.innerHTML = histories.map((history) => `
    <li class="estimate-history-panel__item">
      <div class="estimate-history-panel__meta">
        <span class="estimate-history-panel__role">${history.requestType === 'SELLER' ? '판매자 요청사항' : '구매자 요구사항'}</span>
        <span class="estimate-history-panel__time">${formatSellerHistoryTime(history.createdAt)}</span>
      </div>
      <p class="estimate-history-panel__note">${history.note ?? ''}</p>
    </li>
  `).join('');
}

function calculateBaseEstimateDiscount(estimate) {
  return quoteShared.calculateBaseEstimateDiscount
    ? quoteShared.calculateBaseEstimateDiscount(estimate)
    : 0;
}

function getSellerExtraDiscount(estimate) {
  return quoteShared.getSellerExtraDiscount
    ? quoteShared.getSellerExtraDiscount(estimate)
    : 0;
}

function calculateSellerDiscountPricing(estimate, extraDiscountAmount) {
  const grossSupply = Number(estimate?.supplyPrice ?? 0);
  const baseDiscount = calculateBaseEstimateDiscount(estimate);
  const quantity = Number(estimate?.totalQuantity ?? 0);
  const normalizedExtraDiscount = Math.max(0, Math.min(Number(extraDiscountAmount ?? 0), Math.max(0, grossSupply)));
  const totalDiscount = baseDiscount + normalizedExtraDiscount;
  const supplyPrice = grossSupply;
  const vat = Number(estimate?.vat ?? Math.round(supplyPrice * 0.1));
  const totalPrice = Number(estimate?.totalPrice ?? 0) - normalizedExtraDiscount;
  const saleUnitPrice = quantity > 0
    ? Number(estimate?.saleUnitPrice ?? Math.round(supplyPrice / quantity))
    : Number(estimate?.saleUnitPrice ?? estimate?.unitPrice ?? 0);

  return {
    extraDiscountAmount: normalizedExtraDiscount,
    totalDiscountAmount: totalDiscount,
    supplyPrice,
    vat,
    totalPrice,
    saleUnitPrice
  };
}

function applySellerDiscountPricing(estimate, extraDiscountAmount) {
  const pricing = calculateSellerDiscountPricing(estimate, extraDiscountAmount);
  const hasDiscount = pricing.extraDiscountAmount > 0;
  const discountSummary = document.getElementById('sqmDiscountSummary');
  const discountRow = document.getElementById('sqmDiscountRow');
  const discountInput = document.getElementById('sellerDiscountAmount');

  setSellerInputValue('sqmSupplyPrice', pricing.supplyPrice);
  setSellerInputValue('sqmVat', pricing.vat);
  setSellerInputValue('sqmTotalPrice', pricing.totalPrice);
  setSellerInputValue('sqmSalePrice', calculateBaseEstimateDiscount(estimate));
  setSellerInputValue('sqmSellerSalePrice', pricing.extraDiscountAmount);
  setSellerInputValue('sqmSaleUnitPrice', pricing.saleUnitPrice);

  setSellerTextValue('sqmTotalVal', formatSellerCurrency(pricing.totalPrice));
  setSellerTextValue('sqmFootSupply', formatSellerCurrency(pricing.supplyPrice));
  setSellerTextValue('sqmFootVat', formatSellerCurrency(pricing.vat));
  setSellerTextValue('sqmFootTotal', formatSellerCurrency(pricing.totalPrice));
  setSellerTextValue('sqmDiscountDisplay', `- ${formatSellerCurrency(pricing.extraDiscountAmount)}`);
  setSellerTextValue('sqmFootDiscount', `- ${formatSellerCurrency(pricing.extraDiscountAmount)}`);

  if (discountSummary) {
    discountSummary.hidden = !hasDiscount;
  }

  if (discountRow) {
    discountRow.hidden = !hasDiscount;
  }

  if (discountInput) {
    discountInput.value = pricing.extraDiscountAmount;
  }

  return pricing;
}

function ensureSellerRejectReasonField() {
  let rejectReason = document.getElementById('sqmRejectReason');
  if (rejectReason) {
    return rejectReason;
  }

  const sellerRequest = document.querySelector('.seller-request-wrapper');
  if (!sellerRequest || !sellerRequest.parentNode) {
    return null;
  }

  const wrapper = document.createElement('div');
  wrapper.className = 'estimate-request-wrapper seller-request-wrapper';
  wrapper.id = 'sqmRejectReasonWrapper';

  const label = document.createElement('p');
  label.className = 'estimate-request-wrapper__label';
  label.textContent = '반려 사유';

  rejectReason = document.createElement('textarea');
  rejectReason.className = 'estimate-request-textarea';
  rejectReason.id = 'sqmRejectReason';
  rejectReason.placeholder = '반려 사유가 여기에 표시됩니다.';
  rejectReason.readOnly = true;

  wrapper.appendChild(label);
  wrapper.appendChild(rejectReason);
  sellerRequest.parentNode.insertBefore(wrapper, sellerRequest.nextSibling);

  return rejectReason;
}

function buildSellerEstimateRows(estimate) {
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
        <td>${Number(row.quantity ?? 0).toLocaleString('ko-KR') + '\uAC1C'}</td>
        <td>${formatSellerCurrency(row.unitPrice)}</td>
        <td>${formatSellerCurrency(row.supplyPrice)}</td>
        <td>${formatSellerCurrency(vat)}</td>
        <td>${formatSellerCurrency(totalPrice)}</td>
      </tr>
    `;
  }).join('');
}

function formatSellerPdfDate(value) {
  if (!value) {
    return '';
  }

  const text = String(value);
  return text.length >= 10 ? text.substring(0, 10) : text;
}

function buildSellerEstimatePdfRows(estimate) {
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

function buildSellerEstimatePdfPayload(estimate) {
  const rows = buildSellerEstimatePdfRows(estimate);

  return {
    companyName: estimate?.companyName ?? '',
    managerName: estimate?.managerName ?? '',
    email: estimate?.email ?? '',
    phone: estimate?.phone ?? '',
    quoteDate: formatSellerPdfDate(estimate?.createdAt),
    scheduleAt: formatSellerPdfDate(estimate?.scheduleAt),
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

function sanitizeSellerPdfFilenameSegment(value, fallback = 'estimate') {
  const sanitized = String(value || '')
    .trim()
    .replace(/[\\/:*?"<>|]/g, '')
    .replace(/\s+/g, '_');

  return sanitized || fallback;
}

function buildSellerEstimatePdfFilename(estimate, payload) {
  const productName = sanitizeSellerPdfFilenameSegment(estimate?.productName);
  const datePart = String(payload?.quoteDate || formatSellerPdfDate(new Date().toISOString()) || '')
    .replace(/-/g, '');
  return `GoodeeB2B_${productName}_${datePart}.pdf`;
}

async function downloadSellerEstimatePdf(estimate) {
  if (!estimate) {
    throw new Error('PDF_DOWNLOAD_NO_ESTIMATE');
  }

  const payload = buildSellerEstimatePdfPayload(estimate);
  const pdfCsrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const pdfCsrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
  const headers = {
    'Content-Type': 'application/json'
  };

  if (pdfCsrfToken && pdfCsrfHeader) {
    headers[pdfCsrfHeader] = pdfCsrfToken;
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
  anchor.download = buildSellerEstimatePdfFilename(estimate, payload);
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.URL.revokeObjectURL(downloadUrl);
}

function applySellerReadOnlyMode() {
  ['sqmCompany', 'sqmContact', 'sqmEmail', 'sqmTel1', 'sqmTel2', 'sqmTel3', 'sqmRequest', 'sqmRejectReason'].forEach((id) => {
    const element = document.getElementById(id);
    if (element) {
      element.readOnly = true;
    }
  });

  const deliveryDate = document.getElementById('sqmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.disabled = true;
  }
}

function applySellerNoteMode(estimate) {
  const sellerRequest = document.getElementById('sqmSellerRequest');
  if (!sellerRequest) {
    return;
  }

  sellerRequest.readOnly = true;
}

function syncSellerMultiDelivery(estimate) {
  const toggle = document.getElementById('sqmMultiDeliveryToggle');
  const hidden = document.getElementById('sqmMultiDeliveryHidden');
  const enabled = Boolean(estimate?.multiDelivery);

  if (toggle) {
    toggle.checked = enabled;
    toggle.disabled = true;
  }

  if (hidden) {
    hidden.value = String(enabled);
  }
}

function fillSellerEstimateModal(estimate) {
  const [tel1, tel2, tel3] = sellerSplitPhone(estimate?.phone);
  const rejectReasonField = ensureSellerRejectReasonField();
  const rejectReasonWrapper = document.getElementById('sqmRejectReasonWrapper');
  const hasBuyerRequest = hasSellerTextValue(estimate?.requestNote);
  const hasSellerRequest = hasSellerTextValue(estimate?.sellerNote);
  const canWriteSellerRequest = estimate?.estimateStatus === 'REQUESTED' && hasBuyerRequest;
  const form = document.getElementById('approveEstimateForm');
  if (form) {
    form.action = `/quote/${estimate.estimateId}/approve`;
  }

  setSellerInputValue('sqmEstimateId', estimate?.estimateId);
  setSellerInputValue('sqmProductId', estimate?.productId);
  setSellerInputValue('sqmProductName', estimate?.productName);
  setSellerInputValue('sqmProductImg', estimate?.productImg);
  setSellerInputValue('sqmUnitPrice', estimate?.unitPrice);
  setSellerInputValue('sqmSupplyPrice', estimate?.supplyPrice);
  setSellerInputValue('sqmVat', estimate?.vat);
  setSellerInputValue('sqmTotalPrice', estimate?.finalTotalPrice ?? estimate?.totalPrice);
  setSellerInputValue('sqmSalePercent', estimate?.salePercent);
  setSellerInputValue('sqmSalePrice', estimate?.salePrice);
  setSellerInputValue('sqmSellerSalePrice', estimate?.sellerSalePrice ?? 0);
  setSellerInputValue('sqmSaleUnitPrice', estimate?.saleUnitPrice);
  setSellerInputValue('sqmTotalQuantity', estimate?.totalQuantity);
  setSellerInputValue('sqmCompany', estimate?.companyName);
  setSellerInputValue('sqmContact', estimate?.managerName);
  setSellerInputValue('sqmEmail', estimate?.email);
  setSellerInputValue('sqmTel1', tel1);
  setSellerInputValue('sqmTel2', tel2);
  setSellerInputValue('sqmTel3', tel3);
  setSellerInputValue('sqmRequest', hasBuyerRequest ? estimate?.requestNote : '');
  setSellerRequestWrapperVisible('sqmRequest', hasBuyerRequest);
  setSellerInputValue('sqmSellerRequest', hasSellerRequest ? estimate?.sellerNote : '');
  setSellerRequestWrapperVisible('sqmSellerRequest', canWriteSellerRequest || hasSellerRequest);

  const proposeButton = document.getElementById('sqmProposeBtn');
  if (proposeButton) {
    proposeButton.style.display = hasBuyerRequest ? '' : 'none';
  }
  if (rejectReasonField) {
    rejectReasonField.value = estimate?.estimateStatus === 'REJECTED' ? (estimate?.description ?? '') : '';
  }
  if (rejectReasonWrapper) {
    rejectReasonWrapper.style.display = estimate?.estimateStatus === 'REJECTED' ? '' : 'none';
  }
  setSellerInputValue('sqmDeliveryDateHidden', estimate?.scheduleAt ? String(estimate.scheduleAt).substring(0, 10) : '');
  setSellerTextValue('sqmDate', estimate?.createdAt ? String(estimate.createdAt).substring(0, 10) : '');

  const deliveryDate = document.getElementById('sqmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.value = estimate?.scheduleAt ? String(estimate.scheduleAt).substring(0, 10) : '';
  }

  applySellerDiscountPricing(estimate, getSellerExtraDiscount(estimate));

  const tbody = document.getElementById('sqmTableBody');
  if (tbody) {
    tbody.innerHTML = buildSellerEstimateRows(estimate);
  }

  applySellerReadOnlyMode();
  applySellerNoteMode(estimate);
  syncSellerMultiDelivery(estimate);
}

document.addEventListener('DOMContentLoaded', () => {
  const modal = document.getElementById('sellerQuoteModal');
  const closeButton = document.getElementById('sellerQuoteModalClose');
  const pdfButton = document.getElementById('sqmPdfBtn');
  const printButton = document.getElementById('sqmPrintBtn');
  const approveForm = document.getElementById('approveEstimateForm');
  const approveButton = document.getElementById('sqmApproveBtn');
  const rejectButton = document.getElementById('sqmRejectBtn');
  const proposeButton = document.getElementById('sqmProposeBtn');
  const rejectModal = document.getElementById('sellerRejectModal');
  const rejectModalCloseButton = document.getElementById('sellerRejectModalClose');
  const rejectCancelButton = document.getElementById('sellerRejectCancelBtn');
  const rejectSubmitButton = document.getElementById('sellerRejectSubmitBtn');
  const rejectReasonInput = document.getElementById('sellerRejectReason');
  const discountModal = document.getElementById('sellerDiscountModal');
  const discountOpenButton = document.getElementById('sqmDiscountOpenBtn');
  const discountCloseButton = document.getElementById('sellerDiscountModalClose');
  const discountCancelButton = document.getElementById('sellerDiscountCancelBtn');
  const discountApplyButton = document.getElementById('sellerDiscountApplyBtn');
  const discountAmountInput = document.getElementById('sellerDiscountAmount');
  const requestModal = document.getElementById('sellerRequestModal');
  const requestOpenButton = document.getElementById('sqmSellerRequestOpenBtn');
  const requestCloseButton = document.getElementById('sellerRequestModalClose');
  const requestCancelButton = document.getElementById('sellerRequestCancelBtn');
  const requestApplyButton = document.getElementById('sellerRequestApplyBtn');
  const requestEditor = document.getElementById('sellerRequestEditor');
  const requestHistoryButton = document.getElementById('sellerRequestHistoryBtn');
  const requestHistoryPanel = document.getElementById('sellerRequestHistoryPanel');
  const requestHistoryCloseButton = document.getElementById('sellerRequestHistoryClose');
  const requestHistoryList = document.getElementById('sellerRequestHistoryList');
  const multiDeliveryToggle = document.getElementById('sqmMultiDeliveryToggle');
  const multiDeliveryHidden = document.getElementById('sqmMultiDeliveryHidden');
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
  let currentEstimate = null;

  approveForm?.addEventListener('submit', (event) => {
    if (!currentEstimate?.estimateId) {
      event.preventDefault();
      return;
    }

    const visibleDate = document.getElementById('sqmDeliveryDate')?.value ?? '';
    const hiddenDate = document.getElementById('sqmDeliveryDateHidden');
    if (hiddenDate) {
      hiddenDate.value = visibleDate;
    }
    if (multiDeliveryHidden) {
      multiDeliveryHidden.value = String(Boolean(currentEstimate?.multiDelivery));
    }

    if (!confirm('요청 견적을 승인할까요?')) {
      event.preventDefault();
      return;
    }

    if (approveButton) {
      approveButton.disabled = true;
    }
  });


  if (!modal) {
    return;
  }

  const openRejectModal = () => {
    if (!rejectModal) {
      return;
    }

    rejectModal.classList.add('is-open');
    rejectModal.setAttribute('aria-hidden', 'false');
  };

  const closeRejectModal = () => {
    if (!rejectModal) {
      return;
    }

    rejectModal.classList.remove('is-open');
    rejectModal.setAttribute('aria-hidden', 'true');
    if (rejectReasonInput) {
      rejectReasonInput.value = '';
    }
  };

  const openDiscountModal = () => {
    if (!discountModal || !currentEstimate) {
      return;
    }

    discountModal.classList.add('is-open');
    discountModal.setAttribute('aria-hidden', 'false');
    if (discountAmountInput) {
      discountAmountInput.value = getSellerExtraDiscount(currentEstimate);
      discountAmountInput.max = String(Number(currentEstimate?.totalPrice ?? 0));
      discountAmountInput.focus();
      discountAmountInput.select();
    }
  };

  const closeDiscountModal = () => {
    if (!discountModal) {
      return;
    }

    discountModal.classList.remove('is-open');
    discountModal.setAttribute('aria-hidden', 'true');
  };

  const openRequestModal = () => {
    if (!requestModal) {
      return;
    }

    requestModal.classList.add('is-open');
    requestModal.setAttribute('aria-hidden', 'false');
    if (requestEditor) {
      requestEditor.value = document.getElementById('sqmSellerRequest')?.value ?? '';
      requestEditor.focus();
      requestEditor.select();
    }
  };

  const closeRequestModal = () => {
    if (!requestModal) {
      return;
    }

    requestModal.classList.remove('is-open');
    requestModal.setAttribute('aria-hidden', 'true');
  };

  const openRequestHistoryPanel = () => {
    if (!requestHistoryPanel) {
      return;
    }

    requestHistoryPanel.classList.add('is-open');
    requestHistoryPanel.setAttribute('aria-hidden', 'false');
  };

  const closeRequestHistoryPanel = () => {
    if (!requestHistoryPanel) {
      return;
    }

    requestHistoryPanel.classList.remove('is-open');
    requestHistoryPanel.setAttribute('aria-hidden', 'true');
  };

  const loadRequestHistory = async () => {
    if (!currentEstimate?.estimateId || !requestHistoryButton) {
      return;
    }

    try {
      const response = await fetch(`/quote/${currentEstimate.estimateId}/request-history?type=ALL`);
      if (!response.ok) {
        throw new Error('과거 요청사항을 불러오지 못했습니다.');
      }

      const histories = await response.json();
      requestHistoryButton.hidden = histories.length === 0;
      renderSellerRequestHistoryList(requestHistoryList, histories, '과거 요청사항 내역이 없습니다.');
    } catch (error) {
      console.error(error);
      requestHistoryButton.hidden = true;
      renderSellerRequestHistoryList(requestHistoryList, [], '과거 요청사항을 불러오지 못했습니다.');
    }
  };

  const openModal = () => {
    modal.classList.add('is-open');
    modal.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
  };

  const closeModal = () => {
    modal.classList.remove('is-open');
    modal.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';
  };

  function updateActionButtons() {
    const status = currentEstimate?.estimateStatus ?? '';
    const hasBuyerRequest = hasSellerTextValue(currentEstimate?.requestNote);
    const canApprove = status === 'REQUESTED' || status === 'PROPOSED';
    const canPropose = status === 'REQUESTED' && hasBuyerRequest;
    const canReject = status === 'REQUESTED' || status === 'PROPOSED';

    if (approveButton) {
      approveButton.disabled = !canApprove;
      approveButton.style.display = canApprove ? 'inline-flex' : 'none';
    }

    if (rejectButton) {
      rejectButton.disabled = !canReject;
      rejectButton.style.display = canReject ? 'inline-flex' : 'none';
    }

    if (proposeButton) {
      proposeButton.disabled = !canPropose;
      proposeButton.style.display = canPropose ? 'inline-flex' : 'none';
    }
  }

  async function refreshEstimate(estimateId) {
    const response = await fetch(`/quote/myQuotesBySeller/${estimateId}`);
    if (!response.ok) {
      throw new Error('\uACAC\uC801\uC11C \uC815\uBCF4\uB97C \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.');
    }

    currentEstimate = await response.json();
    fillSellerEstimateModal(currentEstimate);
    await loadRequestHistory();
    updateActionButtons();
  }

  document.addEventListener('click', async (event) => {
    const trigger = event.target.closest('.js-open-seller-estimate-modal');
    if (!trigger) {
      return;
    }

    const estimateId = trigger.dataset.estimateId;
    if (!estimateId) {
      return;
    }

    try {
      await refreshEstimate(estimateId);
      openModal();
    } catch (error) {
      console.error(error);
      alert(error.message || '\uACAC\uC801\uC11C \uC870\uD68C \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
    }
  });

  closeButton?.addEventListener('click', closeModal);
  rejectModalCloseButton?.addEventListener('click', closeRejectModal);
  rejectCancelButton?.addEventListener('click', closeRejectModal);

  modal.addEventListener('click', (event) => {
    if (event.target === modal) {
      closeModal();
    }
  });

  rejectModal?.addEventListener('click', (event) => {
    if (event.target === rejectModal) {
      closeRejectModal();
    }
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && modal.classList.contains('is-open')) {
      closeModal();
    }
  });

  pdfButton?.addEventListener('click', async () => {
    pdfButton.disabled = true;

    try {
      await downloadSellerEstimatePdf(currentEstimate);
    } catch (error) {
      console.error(error);
      alert('PDF \uB2E4\uC6B4\uB85C\uB4DC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
    } finally {
      pdfButton.disabled = false;
    }
  });

  printButton?.addEventListener('click', () => {
    window.print();
  });

  proposeButton?.addEventListener('click', async () => {
    if (!currentEstimate?.estimateId) {
      return;
    }

    const sellerRequest = document.getElementById('sqmSellerRequest')?.value?.trim() ?? '';

    proposeButton.disabled = true;

    try {
      const payload = {
        sellerNote: sellerRequest,
        salePrice: Number(document.getElementById('sqmSalePrice')?.value ?? 0),
        sellerSalePrice: Number(document.getElementById('sqmSellerSalePrice')?.value ?? 0),
        saleUnitPrice: Number(document.getElementById('sqmSaleUnitPrice')?.value ?? 0),
        supplyPrice: Number(document.getElementById('sqmSupplyPrice')?.value ?? 0),
        vat: Number(document.getElementById('sqmVat')?.value ?? 0),
        multiDelivery: Boolean(currentEstimate?.multiDelivery)
      };

      const headers = {
        'Content-Type': 'application/json;charset=UTF-8'
      };

      if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
      }

      const response = await fetch(`/quote/${currentEstimate.estimateId}/propose`, {
        method: 'POST',
        headers,
        body: JSON.stringify(payload)
      });

      if (!response.ok) {
        const message = await response.text();
        throw new Error(message || '\uD310\uB9E4\uC790 \uC81C\uC548 \uC81C\uCD9C \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
      }

      alert('\uD310\uB9E4\uC790 \uC81C\uC548\uC744 \uC81C\uCD9C\uD588\uC2B5\uB2C8\uB2E4.');
      window.location.reload();
    } catch (error) {
      console.error(error);
      alert(error.message || '\uD310\uB9E4\uC790 \uC81C\uC548 \uC81C\uCD9C \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
      updateActionButtons();
    }
  });

  rejectButton?.addEventListener('click', () => {
    if (!currentEstimate?.estimateId || rejectButton.disabled) {
      return;
    }

    openRejectModal();
  });

  discountOpenButton?.addEventListener('click', () => {
    if (!currentEstimate) {
      return;
    }

    openDiscountModal();
  });

  discountCloseButton?.addEventListener('click', closeDiscountModal);
  discountCancelButton?.addEventListener('click', closeDiscountModal);

  discountApplyButton?.addEventListener('click', () => {
    if (!currentEstimate) {
      return;
    }

    const discountValue = Number(discountAmountInput?.value ?? 0);
    const maxDiscount = Number(currentEstimate?.totalPrice ?? 0);

    if (discountValue > maxDiscount) {
      alert('할인 금액은 합계금액을 초과할 수 없습니다.');
      if (discountAmountInput) {
        discountAmountInput.value = String(maxDiscount);
        discountAmountInput.focus();
        discountAmountInput.select();
      }
      return;
    }

    applySellerDiscountPricing(currentEstimate, discountValue);
    closeDiscountModal();
  });

  discountModal?.addEventListener('click', (event) => {
    if (event.target === discountModal) {
      closeDiscountModal();
    }
  });

  requestOpenButton?.addEventListener('click', () => {
    openRequestModal();
  });

  requestCloseButton?.addEventListener('click', closeRequestModal);
  requestCancelButton?.addEventListener('click', closeRequestModal);
  requestHistoryButton?.addEventListener('click', openRequestHistoryPanel);
  requestHistoryCloseButton?.addEventListener('click', closeRequestHistoryPanel);

  requestApplyButton?.addEventListener('click', () => {
    const sellerRequestField = document.getElementById('sqmSellerRequest');
    if (sellerRequestField) {
      sellerRequestField.value = requestEditor?.value?.trim() ?? '';
    }
    closeRequestModal();
  });

  requestModal?.addEventListener('click', (event) => {
    if (event.target === requestModal) {
      closeRequestModal();
    }
  });

  requestHistoryPanel?.addEventListener('click', (event) => {
    if (event.target === requestHistoryPanel) {
      closeRequestHistoryPanel();
    }
  });

  rejectSubmitButton?.addEventListener('click', async () => {
    if (!currentEstimate?.estimateId) {
      return;
    }

    const reason = rejectReasonInput?.value?.trim() ?? '';
    if (!reason) {
      alert('반려 사유를 입력해주세요.');
      return;
    }

    rejectSubmitButton.disabled = true;

    try {
      const formData = new URLSearchParams();
      formData.set('reason', reason);
      const headers = {
        'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
      };

      if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
      }

      const response = await fetch(`/quote/${currentEstimate.estimateId}/reject`, {
        method: 'POST',
        headers,
        body: formData.toString()
      });

      if (!response.ok) {
        const message = await response.text();
        throw new Error(message || '반려 처리 중 오류가 발생했습니다.');
      }

      alert('반려 처리되었습니다.');
      window.location.reload();
    } catch (error) {
      console.error(error);
      alert(error.message || '반려 처리 중 오류가 발생했습니다.');
      rejectSubmitButton.disabled = false;
    }
  });
});
