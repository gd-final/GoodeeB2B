function formatCurrency(value) {
  return Number(value ?? 0).toLocaleString('ko-KR') + '\uC6D0';
}

function splitPhone(phone) {
  const parts = String(phone ?? '').split('-');
  return [parts[0] ?? '', parts[1] ?? '', parts[2] ?? ''];
}

function setInputValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.value = value ?? '';
  }
}

function setTextValue(id, value) {
  const element = document.getElementById(id);
  if (element) {
    element.textContent = value ?? '';
  }
}

function hasTextValue(value) {
  return String(value ?? '').trim().length > 0;
}

function setRequestWrapperVisible(textareaId, visible) {
  const textarea = document.getElementById(textareaId);
  const wrapper = textarea?.closest('.estimate-request-wrapper');
  if (wrapper) {
    wrapper.style.display = visible ? '' : 'none';
  }
}

const quoteShared = window.quoteShared ?? {};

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

function formatHistoryTime(value) {
  return quoteShared.formatHistoryTime
    ? quoteShared.formatHistoryTime(value)
    : '-';
}

function renderRequestHistoryList(listElement, histories, emptyText) {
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
        <span class="estimate-history-panel__time">${formatHistoryTime(history.createdAt)}</span>
      </div>
      <p class="estimate-history-panel__note">${history.note ?? ''}</p>
    </li>
  `).join('');
}

function ensureSellerNoteField() {
  let sellerNote = document.getElementById('qmSellerNote');
  if (sellerNote) {
    return sellerNote;
  }

  const requestWrapper = document.querySelector('.estimate-detail-container .estimate-request-wrapper');
  if (!requestWrapper || !requestWrapper.parentNode) {
    return null;
  }

  const wrapper = document.createElement('div');
  wrapper.className = 'estimate-request-wrapper';
  wrapper.id = 'qmSellerNoteWrapper';

  const label = document.createElement('p');
  label.className = 'estimate-request-wrapper__label';
  label.textContent = '\uD310\uB9E4\uC790 \uC694\uCCAD\uC0AC\uD56D';

  sellerNote = document.createElement('textarea');
  sellerNote.className = 'estimate-request-textarea';
  sellerNote.id = 'qmSellerNote';
  sellerNote.placeholder = '\uD310\uB9E4\uC790 \uC694\uCCAD\uC0AC\uD56D\uC774 \uC5EC\uAE30\uC5D0 \uD45C\uC2DC\uB429\uB2C8\uB2E4.';
  sellerNote.readOnly = true;

  wrapper.appendChild(label);
  wrapper.appendChild(sellerNote);
  requestWrapper.parentNode.insertBefore(wrapper, requestWrapper.nextSibling);

  return sellerNote;
}

function ensureRejectReasonField() {
  let rejectReason = document.getElementById('qmRejectReason');
  if (rejectReason) {
    return rejectReason;
  }

  const sellerNoteWrapper = document.getElementById('qmSellerNoteWrapper');
  if (!sellerNoteWrapper || !sellerNoteWrapper.parentNode) {
    return null;
  }

  const wrapper = document.createElement('div');
  wrapper.className = 'estimate-request-wrapper';
  wrapper.id = 'qmRejectReasonWrapper';

  const label = document.createElement('p');
  label.className = 'estimate-request-wrapper__label';
  label.textContent = '반려 사유';

  rejectReason = document.createElement('textarea');
  rejectReason.className = 'estimate-request-textarea';
  rejectReason.id = 'qmRejectReason';
  rejectReason.placeholder = '반려 사유가 여기에 표시됩니다.';
  rejectReason.readOnly = true;

  wrapper.appendChild(label);
  wrapper.appendChild(rejectReason);
  sellerNoteWrapper.parentNode.insertBefore(wrapper, sellerNoteWrapper.nextSibling);

  return rejectReason;
}

function applyFieldMode(estimate) {
  const isProposed = estimate?.estimateStatus === 'PROPOSED';

  ['qmCompany', 'qmContact', 'qmEmail', 'qmTel1', 'qmTel2', 'qmTel3', 'qmSellerNote', 'qmRejectReason'].forEach((id) => {
    const element = document.getElementById(id);
    if (element) {
      element.readOnly = true;
    }
  });

  const requestInput = document.getElementById('qmRequest');
  if (requestInput) {
    requestInput.readOnly = true;
  }

  const requestOpenButton = document.getElementById('qmRequestOpenBtn');
  if (requestOpenButton) {
    requestOpenButton.style.display = isProposed ? 'inline-flex' : 'none';
  }

  const deliveryDate = document.getElementById('qmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.disabled = true;
  }

  const multiDelivery = document.getElementById('multiDelivery');
  if (multiDelivery) {
    multiDelivery.disabled = true;
  }
}

function buildEstimateRows(estimate) {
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
        <td>${formatCurrency(row.unitPrice)}</td>
        <td>${formatCurrency(row.supplyPrice)}</td>
        <td>${formatCurrency(vat)}</td>
        <td>${formatCurrency(totalPrice)}</td>
      </tr>
    `;
  }).join('');
}

function getCsrfHeaders(contentType = 'application/json') {
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
  const headers = {};

  if (contentType) {
    headers['Content-Type'] = contentType;
  }
  if (csrfToken && csrfHeader) {
    headers[csrfHeader] = csrfToken;
  }

  return headers;
}

function formatPdfDate(value) {
  if (!value) {
    return '';
  }

  const text = String(value);
  return text.length >= 10 ? text.substring(0, 10) : text;
}

function buildEstimatePdfRows(estimate) {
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

function buildEstimatePdfPayloadFromEstimate(estimate) {
  const rows = buildEstimatePdfRows(estimate);

  return {
    companyName: estimate?.companyName ?? '',
    managerName: estimate?.managerName ?? '',
    email: estimate?.email ?? '',
    phone: estimate?.phone ?? '',
    quoteDate: formatPdfDate(estimate?.createdAt),
    scheduleAt: formatPdfDate(estimate?.scheduleAt),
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

function sanitizePdfFilenameSegment(value, fallback = 'estimate') {
  const sanitized = String(value || '')
    .trim()
    .replace(/[\\/:*?"<>|]/g, '')
    .replace(/\s+/g, '_');

  return sanitized || fallback;
}

function buildEstimatePdfFilenameFromEstimate(estimate, payload) {
  const productName = sanitizePdfFilenameSegment(estimate?.productName);
  const datePart = String(payload?.quoteDate || formatPdfDate(new Date().toISOString()) || '')
    .replace(/-/g, '');
  return `GoodeeB2B_${productName}_${datePart}.pdf`;
}

async function downloadEstimatePdfFromEstimate(estimate) {
  if (!estimate) {
    throw new Error('PDF_DOWNLOAD_NO_ESTIMATE');
  }

  const payload = buildEstimatePdfPayloadFromEstimate(estimate);
  const response = await fetch('/api/estimate/pageload/pdf', {
    method: 'POST',
    headers: getCsrfHeaders(),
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
  anchor.download = buildEstimatePdfFilenameFromEstimate(estimate, payload);
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.URL.revokeObjectURL(downloadUrl);
}

async function fetchOrderAvailability(estimateId) {
  if (!estimateId) {
    return false;
  }

  try {
    const response = await fetch(`/quote/${estimateId}/order-available`);
    if (!response.ok) {
      return false;
    }

    return await response.json();
  } catch (error) {
    console.error(error);
    return false;
  }
}

function buildResubmitPayload(estimate) {
  const requestNote = document.getElementById('qmRequest')?.value?.trim() ?? '';
  const scheduleAt = document.getElementById('qmDeliveryDate')?.value
    || (estimate?.scheduleAt ? String(estimate.scheduleAt).substring(0, 10) : '');
  const baseSupplyPrice = Number(estimate?.supplyPrice ?? 0);
  const baseVat = Math.round(baseSupplyPrice * 0.1);
  const baseTotalPrice = baseSupplyPrice + baseVat;

  return {
    estimateId: estimate?.estimateId,
    productId: estimate?.productId,
    productName: estimate?.productName,
    productImg: estimate?.productImg,
    unitPrice: estimate?.unitPrice,
    supplyPrice: baseSupplyPrice,
    vat: baseVat,
    totalPrice: baseTotalPrice,
    finalTotalPrice: baseTotalPrice,
    salePercent: estimate?.salePercent,
    salePrice: estimate?.salePrice,
    saleUnitPrice: estimate?.saleUnitPrice,
    sellerSalePrice: 0,
    totalQuantity: estimate?.totalQuantity,
    companyName: document.getElementById('qmCompany')?.value?.trim() ?? '',
    managerName: document.getElementById('qmContact')?.value?.trim() ?? '',
    email: document.getElementById('qmEmail')?.value?.trim() ?? '',
    phone: [
      document.getElementById('qmTel1')?.value?.trim() ?? '',
      document.getElementById('qmTel2')?.value?.trim() ?? '',
      document.getElementById('qmTel3')?.value?.trim() ?? ''
    ].join('-'),
    requestNote,
    sellerNote: estimate?.sellerNote ?? '',
    scheduleAt,
    multiDelivery: document.getElementById('multiDelivery')?.checked ?? !!estimate?.multiDelivery,
    product: {
      productId: estimate?.productId,
      productName: estimate?.productName,
      unitPrice: estimate?.unitPrice,
      salePercent: estimate?.salePercent,
      salePrice: estimate?.salePrice,
      totalQuantity: estimate?.totalQuantity,
      supplyPrice: baseSupplyPrice,
      totalPrice: baseTotalPrice,
      finalTotalPrice: baseTotalPrice,
      options: []
    }
  };
}

function fillEstimateModal(estimate) {
  const [tel1, tel2, tel3] = splitPhone(estimate?.phone);
  const sellerNoteField = ensureSellerNoteField();
  const rejectReasonField = ensureRejectReasonField();
  const sellerNoteWrapper = document.getElementById('qmSellerNoteWrapper');
  const rejectReasonWrapper = document.getElementById('qmRejectReasonWrapper');
  const isProposed = estimate?.estimateStatus === 'PROPOSED';
  const hasBuyerRequest = hasTextValue(estimate?.requestNote);
  const showSellerNote = estimate?.estimateStatus !== 'REQUESTED' && hasTextValue(estimate?.sellerNote);
  const showRejectReason = estimate?.estimateStatus === 'REJECTED' && !!String(estimate?.description ?? '').trim();

  setInputValue('qmCompany', estimate?.companyName);
  setInputValue('qmContact', estimate?.managerName);
  setInputValue('qmEmail', estimate?.email);
  setInputValue('qmTel1', tel1);
  setInputValue('qmTel2', tel2);
  setInputValue('qmTel3', tel3);
  setInputValue('qmRequest', hasBuyerRequest ? estimate?.requestNote : '');
  setRequestWrapperVisible('qmRequest', hasBuyerRequest || isProposed);
  if (sellerNoteField) {
    sellerNoteField.value = showSellerNote ? (estimate?.sellerNote ?? '') : '';
  }
  if (sellerNoteWrapper) {
    sellerNoteWrapper.style.display = showSellerNote ? '' : 'none';
  }
  if (rejectReasonField) {
    rejectReasonField.value = showRejectReason ? (estimate?.description ?? '') : '';
  }
  if (rejectReasonWrapper) {
    rejectReasonWrapper.style.display = showRejectReason ? '' : 'none';
  }
  setTextValue('qmDate', estimate?.createdAt ? String(estimate.createdAt).substring(0, 10) : '');

  const deliveryDate = document.getElementById('qmDeliveryDate');
  if (deliveryDate) {
    deliveryDate.value = estimate?.scheduleAt ? String(estimate.scheduleAt).substring(0, 10) : '';
  }

  const multiDelivery = document.getElementById('multiDelivery');
  if (multiDelivery) {
    multiDelivery.checked = !!estimate?.multiDelivery;
  }

  setTextValue('qmTotalVal', formatCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice));
  setTextValue('qmFootSupply', formatCurrency(estimate?.supplyPrice));
  setTextValue('qmFootVat', formatCurrency(estimate?.vat));
  setTextValue('qmFootTotal', formatCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice));
  const sellerExtraDiscount = getSellerExtraDiscount(estimate);
  setTextValue('qmFootDiscount', `- ${formatCurrency(sellerExtraDiscount)}`);
  setTextValue('qmDiscountRate', `${Number(estimate?.salePercent ?? 0)}%`);

  const discountRow = document.getElementById('qmDiscountRow');
  if (discountRow) {
    discountRow.hidden = sellerExtraDiscount <= 0;
  }

  const tbody = document.getElementById('qmTableBody');
  if (tbody) {
    tbody.innerHTML = buildEstimateRows(estimate);
  }

  applyFieldMode(estimate);
  bindExportButtons(estimate);
}

function bindExportButtons(estimate) {
  const emailButton = document.getElementById('qmEmailBtn');
  const pdfButton = document.getElementById('qmPdfBtn');
  const printButton = document.getElementById('qmPrintBtn');
  const resubmitButton = document.getElementById('qmResubmitBtn');
  const withdrawButton = document.getElementById('qmWithdrawBtn');
  const orderButton = document.getElementById('qmOrderBtn');
  const isProposed = estimate?.estimateStatus === 'PROPOSED';
  const isWithdrawn = estimate?.estimateStatus === 'WITHDRAWN';
  const isRejected = estimate?.estimateStatus === 'REJECTED';
  const isApproved = estimate?.estimateStatus === 'APPROVED';
  if (resubmitButton) {
    resubmitButton.style.display = isProposed ? 'inline-flex' : 'none';
      resubmitButton.disabled = !isProposed;
  }
  if (withdrawButton) {
    const canWithdraw = !isWithdrawn && !isRejected;
    withdrawButton.style.display = canWithdraw ? 'inline-flex' : 'none';
    withdrawButton.disabled = !canWithdraw;
  }

  if (orderButton) {
    orderButton.style.display = (isApproved || isProposed) ? 'inline-flex' : 'none';
    orderButton.disabled = true;
    orderButton.textContent = '주문하기';
    orderButton.onclick = null;
  }

  if (emailButton) {
    emailButton.onclick = () => {
      const email = String(estimate?.email ?? '').trim();
      if (!email) {
        alert('\uC774\uBA54\uC77C \uC8FC\uC18C\uAC00 \uC5C6\uC2B5\uB2C8\uB2E4.');
        return;
      }

      const subject = encodeURIComponent('[Goodee B2B] \uACAC\uC801\uC11C');
      const total = formatCurrency(estimate?.finalTotalPrice ?? estimate?.totalPrice);
      const body = encodeURIComponent(`\uCD5C\uC885 \uACAC\uC801\uAE08\uC561: ${total}`);
      window.location.href = `mailto:${email}?subject=${subject}&body=${body}`;
    };
  }

  if (pdfButton) {
    pdfButton.onclick = async () => {
      pdfButton.disabled = true;

      try {
        await downloadEstimatePdfFromEstimate(estimate);
      } catch (error) {
        console.error(error);
        alert('PDF \uB2E4\uC6B4\uB85C\uB4DC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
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

  if (resubmitButton) {
    resubmitButton.onclick = async () => {
      const requestNote = document.getElementById('qmRequest')?.value?.trim() ?? '';
      if (!requestNote) {
        alert('\uC694\uAD6C\uC0AC\uD56D\uC744 \uC785\uB825\uD574\uC8FC\uC138\uC694.');
        return;
      }

      if (!confirm('\uC218\uC815\uD55C \uC694\uAD6C\uC0AC\uD56D\uC73C\uB85C \uC7AC\uC694\uCCAD\uD560\uAE4C\uC694?')) {
        return;
      }

      resubmitButton.disabled = true;

      try {
        const payload = buildResubmitPayload(estimate);
        const response = await fetch('/quote/resubmit', {
          method: 'POST',
          headers: getCsrfHeaders(),
          body: JSON.stringify(payload)
        });

        if (!response.ok) {
          const message = await response.text();
          throw new Error(message || '\uC7AC\uC694\uCCAD \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
        }

        alert('\uC7AC\uC694\uCCAD\uC774 \uC811\uC218\uB418\uC5C8\uC2B5\uB2C8\uB2E4.');
        window.location.reload();
      } catch (error) {
        console.error(error);
        alert(error.message || '\uC7AC\uC694\uCCAD \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
        resubmitButton.disabled = false;
      }
    };
  }

  if (withdrawButton) {
    withdrawButton.onclick = async () => {
      if (!estimate?.estimateId) {
        alert('\uACAC\uC801\uC11C \uC815\uBCF4\uB97C \uCC3E\uC744 \uC218 \uC5C6\uC2B5\uB2C8\uB2E4.');
        return;
      }

      if (!confirm('\uC815\uB9D0 \uC8FC\uBB38\uCDE8\uC18C\uD558\uC2DC\uACA0\uC2B5\uB2C8\uAE4C?')) {
        return;
      }

      withdrawButton.disabled = true;

      try {
        const response = await fetch(`/quote/${estimate.estimateId}/withdraw`, {
          method: 'POST',
          headers: getCsrfHeaders(null)
        });

        if (!response.ok) {
          const message = await response.text();
          throw new Error(message || '\uC8FC\uBB38\uCDE8\uC18C \uCC98\uB9AC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
        }

        alert('\uC8FC\uBB38\uCDE8\uC18C \uCC98\uB9AC\uB418\uC5C8\uC2B5\uB2C8\uB2E4.');
        window.location.reload();
      } catch (error) {
        console.error(error);
        alert(error.message || '\uC8FC\uBB38\uCDE8\uC18C \uCC98\uB9AC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
        withdrawButton.disabled = false;
      }
    };
  }

  if (orderButton && isProposed) {
    orderButton.disabled = false;
    orderButton.textContent = '최종승인';
    orderButton.onclick = async () => {
      if (!estimate?.estimateId) {
        alert('\uACAC\uC801\uC11C \uC815\uBCF4\uB97C \uCC3E\uC744 \uC218 \uC5C6\uC2B5\uB2C8\uB2E4.');
        return;
      }

      if (!confirm('\uC81C\uC548\uBC1B\uC740 \uACAC\uC801\uC11C\uB97C \uCD5C\uC885 \uC2B9\uC778\uD560\uAE4C\uC694?')) {
        return;
      }

      orderButton.disabled = true;

      try {
        const response = await fetch(`/quote/${estimate.estimateId}/confirm`, {
          method: 'POST',
          headers: getCsrfHeaders(null)
        });

        if (!response.ok) {
          const message = await response.text();
          throw new Error(message || '\uCD5C\uC885 \uC2B9\uC778 \uCC98\uB9AC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
        }

        alert('\uCD5C\uC885 \uC2B9\uC778\uC774 \uC644\uB8CC\uB418\uC5C8\uC2B5\uB2C8\uB2E4.');
        window.location.reload();
      } catch (error) {
        console.error(error);
        alert(error.message || '\uCD5C\uC885 \uC2B9\uC778 \uCC98\uB9AC \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
        orderButton.disabled = false;
      }
    };
  }

  if (orderButton && isApproved) {
    fetchOrderAvailability(estimate?.estimateId).then((available) => {
      orderButton.disabled = !available;
      orderButton.textContent = available ? '주문하기' : '주문완료';
      orderButton.onclick = available
        ? () => {
            window.location.href = `/order/estimate/${estimate.estimateId}`;
          }
        : null;
    });
  }
}

document.addEventListener('DOMContentLoaded', () => {
  const modal = document.getElementById('quoteModal');
  const closeButton = document.getElementById('quoteModalClose');
  const requestModal = document.getElementById('buyerRequestModal');
  const requestOpenButton = document.getElementById('qmRequestOpenBtn');
  const requestCloseButton = document.getElementById('buyerRequestModalClose');
  const requestCancelButton = document.getElementById('buyerRequestCancelBtn');
  const requestApplyButton = document.getElementById('buyerRequestApplyBtn');
  const requestEditor = document.getElementById('buyerRequestEditor');
  const requestHistoryButton = document.getElementById('buyerRequestHistoryBtn');
  const requestHistoryPanel = document.getElementById('buyerRequestHistoryPanel');
  const requestHistoryCloseButton = document.getElementById('buyerRequestHistoryClose');
  const requestHistoryList = document.getElementById('buyerRequestHistoryList');
  let currentEstimate = null;

  if (!modal) {
    return;
  }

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

  const openRequestModal = () => {
    if (!requestModal) {
      return;
    }

    requestModal.classList.add('is-open');
    requestModal.setAttribute('aria-hidden', 'false');
    if (requestEditor) {
      requestEditor.value = document.getElementById('qmRequest')?.value ?? '';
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
      renderRequestHistoryList(requestHistoryList, histories, '과거 요청사항 내역이 없습니다.');
    } catch (error) {
      console.error(error);
      requestHistoryButton.hidden = true;
      renderRequestHistoryList(requestHistoryList, [], '과거 요청사항을 불러오지 못했습니다.');
    }
  };

  document.querySelectorAll('.js-order-action-btn').forEach((button) => {
    const estimateId = button.dataset.estimateId;
    const orderUrl = button.dataset.orderUrl;
    button.disabled = true;

    fetchOrderAvailability(estimateId).then((available) => {
      button.disabled = !available;
      button.textContent = available ? '주문하기' : '주문완료';
      button.onclick = available && orderUrl
        ? () => {
            window.location.href = orderUrl;
          }
        : null;
    });
  });

  document.addEventListener('click', async (event) => {
    const trigger = event.target.closest('.js-open-estimate-modal');
    if (!trigger) {
      return;
    }

    const estimateId = trigger.dataset.estimateId;
    if (!estimateId) {
      return;
    }

    try {
      const response = await fetch(`/quote/myQuotes/${estimateId}`);
      if (!response.ok) {
        alert('\uACAC\uC801\uC11C \uC815\uBCF4\uB97C \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.');
        return;
      }

      currentEstimate = await response.json();
      fillEstimateModal(currentEstimate);
      await loadRequestHistory();
      openModal();
    } catch (error) {
      console.error(error);
      alert('\uACAC\uC801\uC11C \uC870\uD68C \uC911 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.');
    }
  });

  closeButton?.addEventListener('click', closeModal);
  requestOpenButton?.addEventListener('click', openRequestModal);
  requestCloseButton?.addEventListener('click', closeRequestModal);
  requestCancelButton?.addEventListener('click', closeRequestModal);
  requestHistoryButton?.addEventListener('click', openRequestHistoryPanel);
  requestHistoryCloseButton?.addEventListener('click', closeRequestHistoryPanel);
  requestApplyButton?.addEventListener('click', () => {
    const requestInput = document.getElementById('qmRequest');
    if (requestInput) {
      requestInput.value = requestEditor?.value?.trim() ?? '';
    }
    closeRequestModal();
  });

  modal.addEventListener('click', (event) => {
    if (event.target === modal) {
      closeModal();
    }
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

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && modal.classList.contains('is-open')) {
      closeModal();
    }
  });
});
