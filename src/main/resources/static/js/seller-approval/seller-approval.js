'use strict';

// 전역 상태
const SellerApproval = {
    currentPage: 0,
    pageSize: 20,
    totalElements: 0,
    currentFilters: {
        status: '',
        searchKeyword: '',
        category: ''
    },
    currentApplicationId: null
};

// CSRF 토큰 가져오기 헬퍼 함수
function getCsrfToken() {
    return document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
}

function getCsrfHeader() {
    return document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
}

// DOM 로드 완료 시 초기화
document.addEventListener('DOMContentLoaded', () => {
    initializeEventListeners();
    loadApplications();
    loadStatusCounts();
});

// 이벤트 리스너 초기화
function initializeEventListeners() {
    // 검색 버튼
    document.getElementById('searchBtn')?.addEventListener('click', handleSearch);

    // 리셋 버튼
    document.getElementById('resetBtn')?.addEventListener('click', handleReset);

    // 검색어 입력에서 엔터키
    document.getElementById('searchKeyword')?.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            e.preventDefault();
            handleSearch();
        }
    });

    // 모달 오버레이 클릭 시 닫기
    document.getElementById('applicationModal')?.addEventListener('click', (e) => {
        if (e.target.id === 'applicationModal') {
            closeApplicationModal();
        }
    });

    document.getElementById('rejectModal')?.addEventListener('click', (e) => {
        if (e.target.id === 'rejectModal') {
            closeRejectModal();
        }
    });
}

// 신청 목록 로드
async function loadApplications(page = 0) {
    showLoading();

    try {
        const params = new URLSearchParams({
            page: page,
            size: SellerApproval.pageSize,
            status: SellerApproval.currentFilters.status || 'ALL',
            searchKeyword: SellerApproval.currentFilters.searchKeyword || '',
            category: SellerApproval.currentFilters.category || ''
        });

        const response = await fetch(`/admin/member/seller-approval/api?${params}`);

        if (!response.ok) {
            throw new Error('데이터 로드에 실패했습니다.');
        }

        const data = await response.json();

        SellerApproval.currentPage = data.number;
        SellerApproval.totalElements = data.totalElements;

        renderApplicationsTable(data.content);
        renderPagination(data);
        updateTotalCount();

    } catch (error) {
        console.error('Error loading applications:', error);
        showToast('데이터 로드 중 오류가 발생했습니다.', 'error');
    } finally {
        hideLoading();
    }
}

// 상태별 카운트 로드
async function loadStatusCounts() {
    try {
        // 전체, PENDING, APPROVED, REJECTED 각각 조회
        const promises = [
            fetch('/admin/member/seller-approval/api?status=ALL&size=1'),
            fetch('/admin/member/seller-approval/api?status=PENDING&size=1'),
            fetch('/admin/member/seller-approval/api?status=APPROVED&size=1'),
            fetch('/admin/member/seller-approval/api?status=REJECTED&size=1')
        ];

        const responses = await Promise.all(promises);
        const data = await Promise.all(responses.map(r => r.json()));

        document.getElementById('totalCount').textContent = data[0].totalElements;
        document.getElementById('pendingCount').textContent = data[1].totalElements;
        document.getElementById('approvedCount').textContent = data[2].totalElements;
        document.getElementById('rejectedCount').textContent = data[3].totalElements;

    } catch (error) {
        console.error('Error loading status counts:', error);
    }
}

// 테이블 렌더링 (이력 버튼 추가)
function renderApplicationsTable(applications) {
    const tbody = document.getElementById('applicationsTableBody');

    if (!applications || applications.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="empty-state">
                    <div class="empty-state__icon">
                        <i class="fas fa-inbox"></i>
                    </div>
                    <div class="empty-state__title">신청 내역이 없습니다</div>
                    <div class="empty-state__desc">검색 조건을 변경하거나 필터를 초기화해보세요.</div>
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = applications.map(app => `
        <tr class="application-row">
            <td>
                <div class="applicant-info">
                    <div class="applicant-name">${escapeHtml(app.applierName)}</div>
                    <div class="applicant-email">${escapeHtml(app.applierEmail || '')}</div>
                </div>
            </td>
            <td>
                <div class="company-name">${escapeHtml(app.applierBizName || '-')}</div>
            </td>
            <td>
                <span class="category-badge">${escapeHtml(app.saleCategory)}</span>
            </td>
            <td>${formatDate(app.appliedAt)}</td>
            <td>
                <span class="status-${getStatusClass(app.decided, app.approved)}">
                    ${getStatusText(app.decided, app.approved)}
                </span>
            </td>
            <td>
                <div class="tbl-actions">
                    <button type="button" class="action-detail" onclick="showApplicationDetail(${app.id})">
                        상세보기
                    </button>
                    <button type="button" class="action-history" onclick="viewUserHistory(${app.id})" title="신청 이력">
                        <i class="fas fa-history"></i> 이력
                    </button>
                </div>
            </td>
        </tr>
    `).join('');
}

// 사용자별 신청 이력 조회
// 사용자별 신청 이력 조회 (2단계: 상세 → 이력)
async function viewUserHistory(applicationId) {
    showLoading();

    try {
        // 1단계: 상세 정보에서 applierId 가져오기
        const detailResponse = await fetch(`/admin/member/seller-approval/${applicationId}/api`);
        if (!detailResponse.ok) {
            throw new Error('상세 정보 로드 실패');
        }

        const detailData = await detailResponse.json();
        const userId = detailData.applierId;

        if (!userId) {
            throw new Error('사용자 ID를 찾을 수 없습니다.');
        }

        // 2단계: 해당 사용자의 이력 조회
        const historyResponse = await fetch(`/admin/member/seller-approval/user/${userId}/history`);
        if (!historyResponse.ok) {
            throw new Error('이력 조회에 실패했습니다.');
        }

        const result = await historyResponse.json();
        if (result.success) {
            showUserHistoryModal(result.data);
        } else {
            showToast(result.message || '이력 조회에 실패했습니다.', 'error');
        }
    } catch (error) {
        console.error('Error fetching user history:', error);
        showToast('이력 조회 중 오류가 발생했습니다.', 'error');
    } finally {
        hideLoading();
    }
}

// 사용자 이력 모달 표시
function showUserHistoryModal(data) {
    const userInfo = data.userInfo;
    const applications = data.applications;

    const modalBody = document.getElementById('modalBody');
    const modalFooter = document.getElementById('modalFooter');

    // 사용자 정보와 이력 모두 표시
    modalBody.innerHTML = `
        <!-- 사용자 정보 -->
        <div class="detail-section">
            <h4 class="detail-section__title">신청자 정보</h4>
            <div class="user-info-card">
                <div class="user-info-grid">
                    <div class="user-info-item">
                        <span class="user-info-label">이름:</span>
                        <span class="user-info-value">${escapeHtml(userInfo.name)}</span>
                    </div>
                    <div class="user-info-item">
                        <span class="user-info-label">회사명:</span>
                        <span class="user-info-value">${escapeHtml(userInfo.bizName)}</span>
                    </div>
                    <div class="user-info-item">
                        <span class="user-info-label">이메일:</span>
                        <span class="user-info-value">${escapeHtml(userInfo.email)}</span>
                    </div>
                </div>
            </div>
        </div>

        <!-- 신청 이력 -->
        <div class="detail-section">
            <h4 class="detail-section__title">신청 이력 (총 ${applications.length}건)</h4>
            <div class="history-list">
                ${applications.length === 0 ?
        '<p class="history-empty">신청 이력이 없습니다.</p>' :
        applications.map((app, index) => `
                        <div class="history-item ${app.result === 'REJECTED' ? 'history-item--rejected' : ''}">
                            <div class="history-header">
                                <div class="history-meta">
                                    <span class="history-index">#${index + 1}</span>
                                    <span class="history-date">${formatDateTime(app.appliedAt)}</span>
                                </div>
                                <span class="badge badge--${getBadgeClass(app.result)}">${getBadgeText(app.result)}</span>
                            </div>
                            <div class="history-content">
                                <div class="history-detail">
                                    <strong>카테고리:</strong> ${escapeHtml(app.saleCategory)}
                                </div>
                                ${app.processedAt && app.result !== 'PENDING' ? `
                                    <div class="history-detail">
                                        <strong>처리일:</strong> ${formatDateTime(app.processedAt)}
                                    </div>
                                ` : ''}
                                ${app.deciderName ? `
                                    <div class="history-detail">
                                        <strong>처리자:</strong> ${escapeHtml(app.deciderName)}
                                    </div>
                                ` : ''}
                                ${app.reason ? `
                                    <div class="history-detail">
                                        <strong>사유:</strong> <span class="history-reason">${escapeHtml(app.reason)}</span>
                                    </div>
                                ` : ''}
                                ${app.attachments && app.attachments.length > 0 ? `
                                    <div class="history-detail">
                                        <strong>첨부파일:</strong>
                                        <div class="history-files">
                                            ${app.attachments.map(file => `
                                                <a href="/files/${escapeHtml(file.uuidName)}"
                                                   class="history-file-link" 
                                                   title="다운로드"
                                                   download>
                                                    <i class="fas fa-download"></i>
                                                    ${escapeHtml(file.originalName)}
                                                </a>
                                            `).join('')}
                                        </div>
                                    </div>
                                ` : ''}
                            </div>
                        </div>
                    `).join('')
    }
            </div>
        </div>
    `;

    modalFooter.innerHTML = `
        <button type="button" class="btn-ghost" onclick="closeApplicationModal()">닫기</button>
    `;

    showModal('applicationModal');
}

// 페이지네이션 렌더링
function renderPagination(pageData) {
    const container = document.getElementById('paginationContainer');

    if (pageData.totalPages <= 1) {
        container.innerHTML = '';
        return;
    }

    let html = '<div class="pagination">';

    // 이전 버튼
    if (pageData.number > 0) {
        html += `<button class="page-btn" onclick="loadApplications(${pageData.number - 1})">
            <i class="fas fa-chevron-left"></i>
        </button>`;
    }

    // 페이지 번호들
    const startPage = Math.max(0, pageData.number - 2);
    const endPage = Math.min(pageData.totalPages - 1, pageData.number + 2);

    for (let i = startPage; i <= endPage; i++) {
        html += `<button class="page-btn ${i === pageData.number ? 'is-active' : ''}" 
                         onclick="loadApplications(${i})">${i + 1}</button>`;
    }

    // 다음 버튼
    if (pageData.number < pageData.totalPages - 1) {
        html += `<button class="page-btn" onclick="loadApplications(${pageData.number + 1})">
            <i class="fas fa-chevron-right"></i>
        </button>`;
    }

    html += '</div>';
    container.innerHTML = html;
}

// 신청 상세 보기 (기존 상세 보기 - 단일 신청)
async function showApplicationDetail(applicationId) {
    showLoading();

    try {
        const response = await fetch(`/admin/member/seller-approval/${applicationId}/api`);

        if (!response.ok) {
            throw new Error('상세 정보 로드에 실패했습니다.');
        }

        const application = await response.json();
        SellerApproval.currentApplicationId = applicationId;

        renderApplicationDetail(application);
        showModal('applicationModal');

    } catch (error) {
        console.error('Error loading application detail:', error);
        showToast('상세 정보 로드 중 오류가 발생했습니다.', 'error');
    } finally {
        hideLoading();
    }
}

// 개선된 상세 모달 렌더링
function renderApplicationDetail(app) {
    const modalBody = document.getElementById('modalBody');
    const modalFooter = document.getElementById('modalFooter');

    // 메인 컨텐츠 구조
    modalBody.innerHTML = `
        <div class="detail-main-content">
            <!-- 왼쪽 패널 - 상세 정보 -->
            <div class="detail-left-panel">
                <!-- 신청자 정보 카드 -->
                <div class="detail-card detail-card--user">
                    <div class="detail-card-header">
                        <div class="detail-card-icon">
                            <i class="fas fa-user"></i>
                        </div>
                        <h3 class="detail-card-title">신청자 정보</h3>
                    </div>
                    <div class="detail-info-grid">
                        <div class="detail-info-item">
                            <span class="detail-info-label">이름</span>
                            <span class="detail-info-value">${escapeHtml(app.applierName)}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">이메일</span>
                            <span class="detail-info-value">${escapeHtml(app.applierEmail)}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">담당자</span>
                            <span class="detail-info-value">${escapeHtml(app.applierManagerName || '-')}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">연락처</span>
                            <span class="detail-info-value">${escapeHtml(app.applierManagerPhone || '-')}</span>
                        </div>
                    </div>
                </div>

                <!-- 회사 정보 카드 -->
                <div class="detail-card detail-card--company">
                    <div class="detail-card-header">
                        <div class="detail-card-icon">
                            <i class="fas fa-building"></i>
                        </div>
                        <h3 class="detail-card-title">회사 정보</h3>
                    </div>
                    <div class="detail-info-grid">
                        <div class="detail-info-item">
                            <span class="detail-info-label">회사명</span>
                            <span class="detail-info-value detail-info-value--highlight">${escapeHtml(app.applierBizName || '-')}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">사업자번호</span>
                            <span class="detail-info-value">${escapeHtml(app.applierBizNo || '-')}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">대표자</span>
                            <span class="detail-info-value">${escapeHtml(app.applierBizCeo || '-')}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">업종</span>
                            <span class="detail-info-value">${escapeHtml(app.applierBizSector || '-')}</span>
                        </div>
                        <div class="detail-info-item" style="grid-column: 1 / -1;">
                            <span class="detail-info-label">주소</span>
                            <span class="detail-info-value">${escapeHtml(app.applierBizAddress || '-')}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">회사 전화</span>
                            <span class="detail-info-value">${escapeHtml(app.applierBizTel || '-')}</span>
                        </div>
                    </div>
                </div>

                <!-- 신청 정보 카드 -->
                <div class="detail-card detail-card--application">
                    <div class="detail-card-header">
                        <div class="detail-card-icon">
                            <i class="fas fa-clipboard-list"></i>
                        </div>
                        <h3 class="detail-card-title">신청 정보</h3>
                    </div>
                    <div class="detail-info-grid">
                        <div class="detail-info-item">
                            <span class="detail-info-label">판매 희망 카테고리</span>
                            <span class="detail-info-value detail-info-value--highlight">${escapeHtml(app.saleCategory)}</span>
                        </div>
                        <div class="detail-info-item">
                            <span class="detail-info-label">신청일</span>
                            <span class="detail-info-value">${formatDateTime(app.appliedAt)}</span>
                        </div>
                    </div>
                </div>

                <!-- 첨부파일 카드 -->
                ${app.attachments && app.attachments.length > 0 ? `
                    <div class="detail-card detail-card--files">
                        <div class="detail-card-header">
                            <div class="detail-card-icon">
                                <i class="fas fa-paperclip"></i>
                            </div>
                            <h3 class="detail-card-title">첨부파일 (${app.attachments.length}개)</h3>
                        </div>
                        <div class="attachment-showcase">
                            ${app.attachments.map(file => `
                                <div class="attachment-preview">
                                    <a href="/files/${file.uuidName}" target="_blank">
                                        <div class="attachment-preview-icon">
                                            <i class="fas ${getFileIcon(file.originalName)}"></i>
                                        </div>
                                        <div class="attachment-preview-name">${escapeHtml(file.originalName)}</div>
                                    </a>
                                </div>
                            `).join('')}
                        </div>
                    </div>
                ` : `
                    <div class="detail-card detail-card--files">
                        <div class="detail-card-header">
                            <div class="detail-card-icon">
                                <i class="fas fa-paperclip"></i>
                            </div>
                            <h3 class="detail-card-title">첨부파일</h3>
                        </div>
                        <div class="empty-state-modern">
                            <div class="empty-state-modern-icon">
                                <i class="fas fa-file-slash"></i>
                            </div>
                            <div class="empty-state-modern-title">첨부파일이 없습니다</div>
                            <div class="empty-state-modern-desc">이 신청에는 첨부된 파일이 없습니다.</div>
                        </div>
                    </div>
                `}
            </div>

            <!-- 오른쪽 패널 - 상태 및 액션 -->
            <div class="detail-right-panel">
                <!-- 상태 개요 -->
                <div class="status-overview">
                    <div class="status-badge-large status-badge-large--${app.decided ? (app.approved ? 'approved' : 'rejected') : 'pending'}">
                        <i class="fas ${app.decided ? (app.approved ? 'fa-check-circle' : 'fa-times-circle') : 'fa-clock'}"></i>
                        ${app.decided ? (app.approved ? '승인' : '반려') : '심사중'}
                    </div>
                    <div class="status-meta">
                        <strong>신청 ID:</strong> #${app.id}<br>
                        <strong>신청일:</strong> ${formatDate(app.appliedAt)}
                        ${app.decided ? `<br><strong>처리일:</strong> ${formatDate(app.processedAt)}` : ''}
                        ${app.deciderName ? `<br><strong>처리자:</strong> ${escapeHtml(app.deciderName)}` : ''}
                    </div>
                </div>

                <!-- 처리 타임라인 -->
                <div class="process-timeline">
                    <div class="process-timeline-item process-timeline-item--approved">
                        <div class="process-timeline-icon">
                            <i class="fas fa-paper-plane"></i>
                        </div>
                        <div class="process-timeline-content">
                            <div class="process-timeline-title">신청 제출</div>
                            <div class="process-timeline-desc">${formatDateTime(app.appliedAt)}</div>
                        </div>
                    </div>
                    
                    ${app.decided ? `
                        <div class="process-timeline-item process-timeline-item--${app.approved ? 'approved' : 'rejected'}">
                            <div class="process-timeline-icon">
                                <i class="fas ${app.approved ? 'fa-check' : 'fa-times'}"></i>
                            </div>
                            <div class="process-timeline-content">
                                <div class="process-timeline-title">${app.approved ? '승인 완료' : '반려'}</div>
                                <div class="process-timeline-desc">${formatDateTime(app.processedAt)}</div>
                            </div>
                        </div>
                    ` : `
                        <div class="process-timeline-item process-timeline-item--pending">
                            <div class="process-timeline-icon">
                                <i class="fas fa-hourglass-half"></i>
                            </div>
                            <div class="process-timeline-content">
                                <div class="process-timeline-title">심사 진행 중</div>
                                <div class="process-timeline-desc">관리자 검토 대기 중</div>
                            </div>
                        </div>
                    `}
                </div>

                <!-- 반려 사유 (반려된 경우만) -->
                ${!app.decided || app.approved ? '' : `
                    <div class="rejection-reason">
                        <span class="rejection-reason-label">반려 사유</span>
                        <div class="rejection-reason-text">${escapeHtml(app.reason || '사유가 기재되지 않았습니다.')}</div>
                    </div>
                `}

                <!-- 액션 버튼 (미처리 상태인 경우만) -->
                ${!app.decided ? `
                    <div class="action-buttons">
                        <button type="button" class="btn-action btn-action--approve" onclick="approveApplication(${app.id})">
                            <i class="fas fa-check"></i>
                            승인
                        </button>
                        <button type="button" class="btn-action btn-action--reject" onclick="showRejectModal()">
                            <i class="fas fa-times"></i>
                            반려
                        </button>
                    </div>
                ` : ''}
            </div>
        </div>
    `;

    // 모달 푸터 - 간소화
    modalFooter.innerHTML = `
        <button type="button" class="btn-ghost" onclick="closeApplicationModal()">
            <i class="fas fa-times"></i> 닫기
        </button>
        ${!app.decided ? '' : `
            <button type="button" class="btn-ghost" onclick="viewUserHistory(${app.id})">
                <i class="fas fa-history"></i> 신청 이력 보기
            </button>
        `}
    `;
}

// 간단한 카드형 이력 모달 (대안)
function showUserHistoryModalSimple(data) {
    const userInfo = data.userInfo;
    const applications = data.applications;

    const modalBody = document.getElementById('modalBody');
    const modalFooter = document.getElementById('modalFooter');

    modalBody.innerHTML = `
        <div class="detail-left-panel">
            <!-- 사용자 정보 카드 -->
            <div class="detail-card detail-card--user">
                <div class="detail-card-header">
                    <div class="detail-card-icon">
                        <i class="fas fa-user-circle"></i>
                    </div>
                    <h3 class="detail-card-title">${escapeHtml(userInfo.name)}</h3>
                </div>
                <div class="detail-info-grid">
                    <div class="detail-info-item">
                        <span class="detail-info-label">이메일</span>
                        <span class="detail-info-value">${escapeHtml(userInfo.email)}</span>
                    </div>
                    <div class="detail-info-item">
                        <span class="detail-info-label">회사명</span>
                        <span class="detail-info-value">${escapeHtml(userInfo.bizName)}</span>
                    </div>
                </div>
            </div>

            <!-- 신청 이력 카드 -->
            <div class="detail-card detail-card--application">
                <div class="detail-card-header">
                    <div class="detail-card-icon">
                        <i class="fas fa-history"></i>
                    </div>
                    <h3 class="detail-card-title">신청 이력 (총 ${applications.length}건)</h3>
                </div>
                ${applications.length === 0 ? `
                    <div class="empty-state-modern">
                        <div class="empty-state-modern-icon">
                            <i class="fas fa-inbox"></i>
                        </div>
                        <div class="empty-state-modern-title">신청 이력이 없습니다</div>
                        <div class="empty-state-modern-desc">아직 판매자 권한 신청 기록이 없습니다.</div>
                    </div>
                ` : `
                    <div class="process-timeline">
                        ${applications.map((app, index) => `
                            <div class="process-timeline-item process-timeline-item--${app.result === 'APPROVED' ? 'approved' : app.result === 'REJECTED' ? 'rejected' : 'pending'}">
                                <div class="process-timeline-icon">
                                    <i class="fas ${app.result === 'APPROVED' ? 'fa-check' : app.result === 'REJECTED' ? 'fa-times' : 'fa-clock'}"></i>
                                </div>
                                <div class="process-timeline-content">
                                    <div class="process-timeline-title">
                                        #${index + 1} ${escapeHtml(app.saleCategory)} 
                                        <span class="badge badge--${getBadgeClass(app.result)}">${getBadgeText(app.result)}</span>
                                    </div>
                                    <div class="process-timeline-desc">
                                        신청: ${formatDate(app.appliedAt)}
                                        ${app.processedAt && app.result !== 'PENDING' ? ` | 처리: ${formatDate(app.processedAt)}` : ''}
                                        ${app.deciderName ? ` | 처리자: ${escapeHtml(app.deciderName)}` : ''}
                                        ${app.reason ? `<br><em style="color: #dc2626;">${escapeHtml(app.reason)}</em>` : ''}
                                    </div>
                                </div>
                            </div>
                        `).join('')}
                    </div>
                `}
            </div>
        </div>
    `;

    modalFooter.innerHTML = `
        <button type="button" class="btn-ghost" onclick="closeApplicationModal()">
            <i class="fas fa-times"></i> 닫기
        </button>
    `;

    showModal('applicationModal');
}

// 승인 처리
async function approveApplication(applicationId) {
    if (!confirm('이 신청을 승인하시겠습니까?')) {
        return;
    }

    showLoading();

    try {
        const headers = {
            'Content-Type': 'application/json',
        };

        // CSRF 토큰 추가
        const csrfToken = getCsrfToken();
        const csrfHeader = getCsrfHeader();
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        const response = await fetch(`/admin/member/seller-approval/${applicationId}/approve`, {
            method: 'POST',
            headers: headers
        });

        const result = await response.json();

        if (result.success) {
            showToast('신청이 승인되었습니다.', 'success');
            closeApplicationModal();
            loadApplications(SellerApproval.currentPage);
            loadStatusCounts();
        } else {
            showToast(result.message || '승인 처리 중 오류가 발생했습니다.', 'error');
        }

    } catch (error) {
        console.error('Error approving application:', error);
        showToast('승인 처리 중 오류가 발생했습니다.', 'error');
    } finally {
        hideLoading();
    }
}

// 반려 모달 표시
function showRejectModal() {
    document.getElementById('rejectReason').value = '';
    showModal('rejectModal');
}

// 반려 확정
async function confirmReject() {
    const reason = document.getElementById('rejectReason').value.trim();

    if (!reason) {
        showToast('반려 사유를 입력해주세요.', 'warning');
        return;
    }

    if (!confirm('이 신청을 반려하시겠습니까?')) {
        return;
    }

    showLoading();

    try {
        const headers = {};

        // CSRF 토큰 추가
        const csrfToken = getCsrfToken();
        const csrfHeader = getCsrfHeader();
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        const params = new URLSearchParams({ reason });
        const response = await fetch(`/admin/member/seller-approval/${SellerApproval.currentApplicationId}/reject?${params}`, {
            method: 'POST',
            headers: headers
        });

        const result = await response.json();

        if (result.success) {
            showToast('신청이 반려되었습니다.', 'success');
            closeRejectModal();
            closeApplicationModal();
            loadApplications(SellerApproval.currentPage);
            loadStatusCounts();
        } else {
            showToast(result.message || '반려 처리 중 오류가 발생했습니다.', 'error');
        }

    } catch (error) {
        console.error('Error rejecting application:', error);
        showToast('반려 처리 중 오류가 발생했습니다.', 'error');
    } finally {
        hideLoading();
    }
}

// 검색 처리
function handleSearch() {
    const searchType = document.getElementById('searchType').value;
    const searchKeyword = document.getElementById('searchKeyword').value.trim();

    SellerApproval.currentFilters = {
        status : '',
        searchKeyword: searchKeyword && searchType ? searchKeyword : '',
        category : ''
    };

    loadApplications(0);
}

// 필터 리셋
function handleReset() {
    document.getElementById('searchKeyword').value = '';


    SellerApproval.currentFilters = {
        status: '',
        searchKeyword: '',
        category: ''
    };

    loadApplications(0);
}

// 상태별 필터링 (KPI 카드 클릭)
function filterByStatus(status) {
    SellerApproval.currentFilters.status = status;
    loadApplications(0);
}

// 새로고침
function refreshApplications() {
    loadApplications(SellerApproval.currentPage);
    loadStatusCounts();
}

// 모달 표시/숨김
function showModal(modalId) {
    document.getElementById(modalId).classList.add('is-show');
}

function closeApplicationModal() {
    document.getElementById('applicationModal').classList.remove('is-show');
    SellerApproval.currentApplicationId = null;
}

function closeRejectModal() {
    document.getElementById('rejectModal').classList.remove('is-show');
}

// 로딩 표시/숨김
function showLoading() {
    document.getElementById('loadingOverlay').classList.add('is-show');
}

function hideLoading() {
    document.getElementById('loadingOverlay').classList.remove('is-show');
}

// 토스트 표시
function showToast(message, type = 'success') {
    const toast = document.getElementById('adminToast');
    const msgEl = document.getElementById('adminToastMsg');

    if (!toast || !msgEl) return;

    msgEl.textContent = message;

    // 아이콘 변경
    const icon = toast.querySelector('i');
    if (icon) {
        icon.className = type === 'error' ? 'fas fa-exclamation-circle' :
            type === 'warning' ? 'fas fa-exclamation-triangle' : 'fas fa-check-circle';
    }

    // 토스트 클래스 변경
    toast.className = `admin-toast ${type === 'error' || type === 'warning' ? 'toast--' + type : ''}`;

    toast.classList.add('is-show');

    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => {
        toast.classList.remove('is-show');
    }, 4000);
}

// 총 개수 업데이트
function updateTotalCount() {
    const totalEl = document.getElementById('totalApplications');
    if (totalEl) {
        totalEl.textContent = SellerApproval.totalElements;
    }
}

// 뱃지 클래스 및 텍스트 헬퍼 함수들
function getBadgeClass(result) {
    switch(result) {
        case 'PENDING': return 'amber';
        case 'APPROVED': return 'green';
        case 'REJECTED': return 'red';
        default: return 'gray';
    }
}

function getBadgeText(result) {
    switch(result) {
        case 'PENDING': return '심사중';
        case 'APPROVED': return '승인';
        case 'REJECTED': return '반려';
        default: return '알 수 없음';
    }
}

// 유틸리티 함수들
function escapeHtml(text) {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function formatDate(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleDateString('ko-KR', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
    });
}

function formatDateTime(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleDateString('ko-KR', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    });
}

function getStatusClass(decided, approved) {
    if (!decided) return 'pending';
    return approved ? 'approved' : 'rejected';
}

function getStatusText(decided, approved) {
    if (!decided) return '대기중';
    return approved ? '승인' : '반려';
}

function getFileIcon(filename) {
    if (!filename) return 'fa-file';

    const ext = filename.split('.').pop().toLowerCase();
    switch (ext) {
        case 'pdf': return 'fa-file-pdf';
        case 'doc': case 'docx': return 'fa-file-word';
        case 'xls': case 'xlsx': return 'fa-file-excel';
        case 'ppt': case 'pptx': return 'fa-file-powerpoint';
        case 'jpg': case 'jpeg': case 'png': case 'gif': case 'webp': return 'fa-file-image';
        case 'zip': case 'rar': case '7z': return 'fa-file-archive';
        case 'txt': return 'fa-file-alt';
        case 'csv': return 'fa-file-csv';
        default: return 'fa-file';
    }
}