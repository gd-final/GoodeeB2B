'use strict';

// 전역 변수
let memberId = null;

// 페이지 로드 시 실행
document.addEventListener('DOMContentLoaded', () => {
    // URL에서 회원 ID 추출
    const pathParts = window.location.pathname.split('/');
    memberId = pathParts[pathParts.length - 1];

    // flash 메시지 표시
    const flashMsg = sessionStorage.getItem('flashMessage');
    const flashType = sessionStorage.getItem('flashType') || 'success';
    if (flashMsg) {
        sessionStorage.removeItem('flashMessage');
        sessionStorage.removeItem('flashType');
        setTimeout(() => showToast(flashMsg, flashType), 100);
    }

    // 모달 외부 클릭 시 닫기
    document.getElementById('approveModal').addEventListener('click', (e) => {
        if (e.target.classList.contains('modal-overlay')) {
            hideApproveModal();
        }
    });

    document.getElementById('rejectModal').addEventListener('click', (e) => {
        if (e.target.classList.contains('modal-overlay')) {
            hideRejectModal();
        }
    });
});

// 승인 모달 표시
function showApproveModal() {
    document.getElementById('approveModal').classList.add('show');
}

// 승인 모달 숨기기
function hideApproveModal() {
    document.getElementById('approveModal').classList.remove('show');
}

// 반려 모달 표시
function showRejectModal() {
    document.getElementById('rejectModal').classList.add('show');
    document.getElementById('rejectReason').focus();
}

// 반려 모달 숨기기
function hideRejectModal() {
    document.getElementById('rejectModal').classList.remove('show');
    document.getElementById('rejectReason').value = '';
}

// 승인 처리
function submitApprove() {
    if (!memberId) {
        showToast('회원 정보를 찾을 수 없습니다.', 'warn');
        return;
    }

    // 서버에 승인 요청
    const form = document.createElement('form');
    form.method = 'POST';
    form.action = `/admin/member/approval/${memberId}/approve`;

    // CSRF 토큰 (필요시)
    const csrfToken = document.querySelector('meta[name="_csrf"]');
    if (csrfToken) {
        const csrfInput = document.createElement('input');
        csrfInput.type = 'hidden';
        csrfInput.name = '_csrf';
        csrfInput.value = csrfToken.getAttribute('content');
        form.appendChild(csrfInput);
    }

    document.body.appendChild(form);
    form.submit();
}

// 반려 처리
function submitReject() {
    if (!memberId) {
        showToast('회원 정보를 찾을 수 없습니다.', 'warn');
        return;
    }

    const reason = document.getElementById('rejectReason').value.trim();
    if (!reason) {
        showToast('반려 사유를 입력해주세요.', 'warn');
        document.getElementById('rejectReason').focus();
        return;
    }

    // 서버에 반려 요청
    const form = document.createElement('form');
    form.method = 'POST';
    form.action = `/admin/member/approval/${memberId}/reject`;

    const reasonInput = document.createElement('input');
    reasonInput.type = 'hidden';
    reasonInput.name = 'reason';
    reasonInput.value = reason;
    form.appendChild(reasonInput);

    // CSRF 토큰 (필요시)
    const csrfToken = document.querySelector('meta[name="_csrf"]');
    if (csrfToken) {
        const csrfInput = document.createElement('input');
        csrfInput.type = 'hidden';
        csrfInput.name = '_csrf';
        csrfInput.value = csrfToken.getAttribute('content');
        form.appendChild(csrfInput);
    }

    document.body.appendChild(form);
    form.submit();
}

// 토스트 메시지 표시
function showToast(msg, type) {
    const toast = document.getElementById('detailToast');
    const msgEl = document.getElementById('detailToastMsg');
    if (!toast) return;

    if (msgEl) msgEl.textContent = msg;
    const icon = toast.querySelector('i');
    if (icon) icon.className = type === 'warn' ? 'fas fa-exclamation-circle' : 'fas fa-check-circle';

    toast.classList.add('is-show');
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => toast.classList.remove('is-show'), 3000);
}

// 기존 코드 끝에 추가

// 이미지 모달 표시
function showImageModal(imageSrc, title) {
    // 모달 HTML 동적 생성
    const modal = document.createElement('div');
    modal.className = 'image-modal';
    modal.innerHTML = `
        <div class="image-modal-content">
            <img src="${imageSrc}" alt="${title}" />
            <button class="image-modal-close" onclick="hideImageModal()">&times;</button>
            <div class="image-modal-title">${title}</div>
        </div>
    `;

    document.body.appendChild(modal);

    // 모달 표시
    setTimeout(() => modal.classList.add('show'), 10);

    // 클릭 시 닫기
    modal.addEventListener('click', (e) => {
        if (e.target === modal) {
            hideImageModal();
        }
    });
}

// 이미지 모달 숨기기
function hideImageModal() {
    const modal = document.querySelector('.image-modal');
    if (modal) {
        modal.classList.remove('show');
        setTimeout(() => modal.remove(), 300);
    }
}

// ESC 키로 모달 닫기
document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
        hideApproveModal();
        hideRejectModal();
        hideImageModal();
    }
});