/**
 * pending-approval.js
 * 의미:
 * - 관리자 승인 대기 페이지의 동작을 제어합니다.
 * - 현재는 대기 시작 시각 기준 경과 시간 표시 기능을 담당합니다.
 *
 * 경로 메모:
 * - 폴더 구조를 바꾸면 아래 HTML 스크립트 경로를 함께 수정해야 합니다.
 *   <script src="js/pending-approval.js"></script>
 */
'use strict';

(() => {
  if (window.__goodeePendingApprovalInitialized) return;
  window.__goodeePendingApprovalInitialized = true;

  /**
   * 신청일 경과 시간 표시
   * - data-pending-since="2025-03-20T10:30:00" 형식으로 HTML에 주입하면
   *   "신청 후 N일 경과" 텍스트를 렌더링합니다.
   */
  function renderElapsed() {
    const el = document.getElementById('pendingElapsed');
    if (!el) return;

    const sinceAttr = el.dataset.pendingSince;
    if (!sinceAttr) return;

    const since = new Date(sinceAttr);
    if (isNaN(since.getTime())) return;

    const diffMs   = Date.now() - since.getTime();
    const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));
    const diffHrs  = Math.floor((diffMs % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));

    if (diffDays > 0) {
      el.textContent = `신청 후 ${diffDays}일 경과`;
    } else if (diffHrs > 0) {
      el.textContent = `신청 후 ${diffHrs}시간 경과`;
    } else {
      el.textContent = '방금 신청됨';
    }

    el.hidden = false;
  }

  function initPendingApproval() {
    renderElapsed();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initPendingApproval, { once: true });
  } else {
    initPendingApproval();
  }
})();
