/**
 * rejected.js
 * 의미:
 * - 회원가입 거부 안내 페이지의 동작을 제어합니다.
 * - 현재는 거부 사유 텍스트가 비어 있을 경우 fallback 처리를 담당합니다.
 *
 * 경로 메모:
 * - 폴더 구조를 바꾸면 아래 HTML 스크립트 경로를 함께 수정해야 합니다.
 *   <script src="js/rejected.js"></script>
 */
'use strict';

(() => {
  if (window.__goodeeRejectedInitialized) return;
  window.__goodeeRejectedInitialized = true;

  const FALLBACK_REASON = '관리자에 의해 가입이 거부되었습니다. 자세한 사유는 고객센터로 문의해 주세요.';

  /**
   * 거부 사유 fallback
   * - Thymeleaf로 주입된 사유가 비어 있을 경우 기본 문구로 대체합니다.
   */
  function initRejectedReason() {
    const reasonEl = document.getElementById('rejectedReason');
    if (!reasonEl) return;

    const text = reasonEl.textContent.trim();
    if (!text) {
      reasonEl.textContent = FALLBACK_REASON;
    }
  }

  function initRejected() {
    initRejectedReason();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initRejected, { once: true });
  } else {
    initRejected();
  }
})();
