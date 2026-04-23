window.quoteShared = (() => {
  function calculateBaseEstimateDiscount(estimate) {
    const unitPrice = Number(estimate?.unitPrice ?? 0);
    const quantity = Number(estimate?.totalQuantity ?? 0);
    const salePercent = Number(estimate?.salePercent ?? 0);

    if (unitPrice <= 0 || quantity <= 0 || salePercent <= 0) {
      return 0;
    }

    const discountedUnitPrice = Math.round(unitPrice * (1 - salePercent / 100));
    return Math.max(0, (unitPrice - discountedUnitPrice) * quantity);
  }

  function getSellerExtraDiscount(estimate) {
    return Math.max(0, Number(estimate?.sellerSalePrice ?? 0));
  }

  function formatHistoryTime(value) {
    if (!value) {
      return '-';
    }

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return value;
    }

    return date.toLocaleString('ko-KR', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  function renderRequestHistoryList(listElement, histories, emptyText) {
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

  return {
    calculateBaseEstimateDiscount,
    getSellerExtraDiscount,
    formatHistoryTime,
    renderRequestHistoryList
  };
})();
