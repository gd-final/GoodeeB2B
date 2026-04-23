'use strict';

/* 상태 */
const state = {
  hasOrder: true
};

const statementData = {
  transactionDateTime: '2026-03-21 14:32:18',
  productName: '엑스 메탈 모니터받침대 스탠드 선반 스탠드 높이 11cm, 화이트, 45cm',
  quantity: '1개',
  amount: '22,400원',
  totalAmount: '22,400원',
  discountAmount: '1,120원',
  finalAmount: '21,280원'
};

/* 렌더 */
function render() {
  const orderCard = document.querySelector('[data-order-card]');
  const emptyState = document.querySelector('[data-order-empty]');

  if (orderCard) {
    orderCard.hidden = !state.hasOrder;
  }

  if (emptyState) {
    emptyState.hidden = state.hasOrder;
  }
}

function showActionMessage(message) {
  window.alert(message);
}

function openStatementWindow() {
  const popup = window.open('', 'tradehub-statement', 'width=860,height=760,resizable=yes,scrollbars=yes');

  if (!popup) {
    showActionMessage('팝업이 차단되어 거래명세서를 열 수 없습니다.');
    return;
  }

  popup.document.open();
  popup.document.write(`
    <!DOCTYPE html>
    <html lang="ko">
    <head>
      <meta charset="UTF-8">
      <meta name="viewport" content="width=device-width, initial-scale=1.0">
      <title>거래명세서</title>
      <style>
        :root {
          --p-ink: #1c3d5a;
          --p-blue: #0070c0;
          --p-text: #1e2a38;
          --p-sub: #4a5568;
          --p-bg: #f4f5f8;
          --p-white: #ffffff;
          --p-surface: #eef0f4;
          --p-border: #dce0e8;
          --ff: 'Apple SD Gothic Neo', 'Noto Sans KR', -apple-system, BlinkMacSystemFont, sans-serif;
        }
        * { box-sizing: border-box; }
        body {
          margin: 0;
          padding: 28px;
          background: var(--p-bg);
          color: var(--p-text);
          font-family: var(--ff);
        }
        .sheet {
          max-width: 760px;
          margin: 0 auto;
          background: var(--p-white);
          border: 1px solid var(--p-border);
          padding: 28px;
        }
        .sheet__actions {
          display: flex;
          justify-content: flex-end;
          margin-bottom: 16px;
        }
        .sheet__print {
          border: 1px solid var(--p-blue);
          background: var(--p-white);
          color: var(--p-blue);
          height: 36px;
          padding: 0 16px;
          border-radius: 4px;
          cursor: pointer;
          font-weight: 700;
        }
        .sheet__brand {
          font-size: 14px;
          font-weight: 800;
          color: var(--p-blue);
        }
        .sheet__title {
          margin: 8px 0 0;
          font-size: 34px;
          font-weight: 800;
          letter-spacing: 6px;
          color: var(--p-ink);
        }
        .sheet__sub {
          margin: 6px 0 24px;
          font-size: 13px;
          color: var(--p-sub);
        }
        table {
          width: 100%;
          border-collapse: collapse;
        }
        th, td {
          padding: 14px 16px;
          border: 1px solid var(--p-border);
          text-align: left;
          font-size: 14px;
          vertical-align: middle;
        }
        th {
          width: 180px;
          background: var(--p-surface);
          font-weight: 700;
          color: var(--p-sub);
        }
        .sheet__summary td,
        .sheet__summary th {
          font-weight: 700;
        }
        .sheet__summary--final td,
        .sheet__summary--final th {
          color: var(--p-ink);
          font-size: 16px;
          font-weight: 800;
        }
        @media print {
          body { background: var(--p-white); padding: 0; }
          .sheet { border: none; max-width: none; padding: 0; }
          .sheet__actions { display: none; }
        }
      </style>
    </head>
    <body>
      <div class="sheet">
        <div class="sheet__actions">
          <button type="button" class="sheet__print" onclick="window.print()">출력</button>
        </div>
        <div class="sheet__brand">TradeHub Supply</div>
        <h1 class="sheet__title">거래명세서</h1>
        <p class="sheet__sub">주문번호 6100178448874 기준 상세 내역</p>

        <table aria-label="거래명세서 상세내역">
          <tbody>
            <tr>
              <th scope="row">거래일시</th>
              <td>${statementData.transactionDateTime}</td>
            </tr>
            <tr>
              <th scope="row">상품명</th>
              <td>${statementData.productName}</td>
            </tr>
            <tr>
              <th scope="row">수량</th>
              <td>${statementData.quantity}</td>
            </tr>
            <tr>
              <th scope="row">거래액</th>
              <td>${statementData.amount}</td>
            </tr>
            <tr class="sheet__summary">
              <th scope="row">총 거래액 합계</th>
              <td>${statementData.totalAmount}</td>
            </tr>
            <tr class="sheet__summary">
              <th scope="row">할인금액</th>
              <td>${statementData.discountAmount}</td>
            </tr>
            <tr class="sheet__summary--final">
              <th scope="row">실제 총 결제금액</th>
              <td>${statementData.finalAmount}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </body>
    </html>
  `);
  popup.document.close();
  popup.focus();
}

/* 이벤트 바인딩 */
function bindEvents() {
  const trackButton = document.querySelector('[data-track-order]');
  const returnButton = document.querySelector('[data-return-order]');
  const statementButton = document.querySelector('[data-download-statement]');
  const deleteButton = document.querySelector('[data-delete-order]');
  const quoteButton = document.querySelector('[data-quote-download]');

  if (trackButton) {
    trackButton.addEventListener('click', () => {
      showActionMessage('배송조회 페이지로 이동하는 예시 동작입니다.');
    });
  }

  if (returnButton) {
    returnButton.addEventListener('click', () => {
      showActionMessage('교환, 반품 문의 페이지로 연결하는 예시 동작입니다.');
    });
  }

  if (statementButton) {
    statementButton.addEventListener('click', () => {
      openStatementWindow();
    });
  }

  if (deleteButton) {
    deleteButton.addEventListener('click', () => {
      showActionMessage('주문 내역 삭제는 관리자 승인 후 처리되는 예시 동작입니다.');
    });
  }

  if (quoteButton) {
    quoteButton.addEventListener('click', () => {
      showActionMessage('최종 견적서를 다운로드하는 예시 동작입니다.');
    });
  }
}

/* 초기화 */
function init() {
  bindEvents();
  render();
}

document.addEventListener('DOMContentLoaded', init);
