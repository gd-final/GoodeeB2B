/* member-management.js — 조회 + 해제 전용 */

let currentMemberType = null;

const CSRF_TOKEN  = document.querySelector('meta[name="_csrf"]')?.content;
const CSRF_HEADER = document.querySelector('meta[name="_csrf_header"]')?.content;

function defaultHeaders(extra = {}) {
    const h = { 'Content-Type': 'application/json', ...extra };
    if (CSRF_TOKEN && CSRF_HEADER) h[CSRF_HEADER] = CSRF_TOKEN;
    return h;
}

// ════════════════════════════════════════════════════════════════════
// 토스트
// ════════════════════════════════════════════════════════════════════
function showToast(msg, type = 'success') {
    const t = document.getElementById('listToast');
    const m = document.getElementById('listToastMsg');
    if (!t || !m) return;
    m.textContent = msg;
    t.classList.toggle('error', type === 'error');
    t.classList.add('is-show');
    setTimeout(() => t.classList.remove('is-show'), 2200);
}

// ════════════════════════════════════════════════════════════════════
// 회원 목록 검색/필터 (SSR 리로드)
// ════════════════════════════════════════════════════════════════════
function buildQuery(obj) {
    const qs = new URLSearchParams();
    Object.entries(obj).forEach(([k, v]) => {
        if (v !== null && v !== undefined && v !== '') qs.append(k, v);
    });
    return qs.toString();
}

function fetchFilter(page) {
    const searchType = document.getElementById('searchType').value;
    const keyword    = document.getElementById('keyword').value.trim();
    const status     = document.getElementById('statusFilter').value;

    const params = {
        page: page ?? 0,
        size: 10,
        status,
        memberType: currentMemberType,
    };
    if (keyword) params[searchType] = keyword;

    window.location.href = '/admin/member/management?' + buildQuery(params);
}

function resetFilter() {
    window.location.href = '/admin/member/management';
}

function switchMemberType(type) {
    currentMemberType = type;
    fetchFilter(0);
}

// ════════════════════════════════════════════════════════════════════
// 제재 이력 모달 (회원 기준)
// ════════════════════════════════════════════════════════════════════
let currentHistoryMember = null;

function openHistoryFromRow(btn) {
    const id    = btn.dataset.memberId;
    const name  = btn.dataset.memberName;
    const email = btn.dataset.memberEmail;
    openHistoryModal(id, name, email);
}

async function openHistoryModal(memberId, memberName, memberEmail) {
    currentHistoryMember = { id: memberId, name: memberName, email: memberEmail };

    document.getElementById('historyMemberInfo').textContent =
        `${memberName ?? '-'} · ${memberEmail ?? '-'}`;

    document.getElementById('historyModal').hidden = false;

    const listEl = document.getElementById('historyList');
    listEl.innerHTML = `<div class="history-empty"><i class="fas fa-spinner fa-spin"></i> 불러오는 중...</div>`;

    try {
        const res = await fetch(`/admin/member/sanction/history/${memberId}`);
        if (!res.ok) throw new Error('HTTP ' + res.status);
        const history = await res.json();
        renderHistory(history);
    } catch (e) {
        console.error(e);
        listEl.innerHTML = `<div class="history-empty">이력 불러오기 실패</div>`;
    }
}

function renderHistory(list) {
    const listEl = document.getElementById('historyList');
    if (!list || list.length === 0) {
        listEl.innerHTML = `<div class="history-empty">제재 이력이 없습니다.</div>`;
        return;
    }

    listEl.innerHTML = list.map(h => {
        const statusClass = h.complained ? 'released' : 'active';
        const statusText  = h.complained ? '해제/종료' : '진행중';
        const releaseInfo = h.releaseDate ? `<strong>해제 예정:</strong> ${formatDate(h.releaseDate)}` : '';
        const revokeInfo  = h.revokeAuth  ? `<strong>회수 권한:</strong> ${escapeHtml(h.revokeAuth)}` : '';
        const faultInfo   = h.faultPosition ? `<strong>포지션:</strong> ${escapeHtml(h.faultPosition)}` : '';

        // 진행중이면 해제 버튼
        const releaseBtn = !h.complained
            ? `<button type="button" class="btn-primary btn-sm" style="margin-top:8px"
                       onclick="releaseSanctionFromModal(${h.id}, '${escapeJs(currentHistoryMember?.name ?? '')}')">
                 <i class="fas fa-unlock"></i> 이 제재 해제
               </button>`
            : '';

        return `
            <div class="history-item">
                <div class="history-item__top">
                    <span class="history-item__level">${escapeHtml(h.sanctionLevelDesc ?? h.sanctionLevel ?? '-')}</span>
                    <span class="history-item__status ${statusClass}">${statusText}</span>
                </div>
                <div class="history-item__body">${escapeHtml(h.reason ?? '-')}</div>
                <div class="history-item__meta">
                    ${faultInfo}
                    ${revokeInfo}
                    ${releaseInfo}
                    <strong>처리자:</strong> ${escapeHtml(h.deciderName ?? '-')}
                    <strong>처리일:</strong> ${formatDate(h.createdAt)}
                </div>
                ${releaseBtn}
            </div>
        `;
    }).join('');
}

function closeHistoryModal() {
    document.getElementById('historyModal').hidden = true;
    currentHistoryMember = null;
}

// ════════════════════════════════════════════════════════════════════
// 제재 해제 (피드 카드 버튼 / 이력 모달 버튼 공용)
// ════════════════════════════════════════════════════════════════════
function confirmRelease(btn) {
    const historyId  = btn.dataset.historyId;
    const memberName = btn.dataset.memberName ?? '회원';
    releaseSanction(historyId, memberName);
}

function releaseSanctionFromModal(historyId, memberName) {
    releaseSanction(historyId, memberName);
}

async function releaseSanction(historyId, memberName) {
    if (!confirm(`${memberName}님의 이 제재를 해제하시겠습니까?`)) return;

    try {
        const res = await fetch(`/admin/member/sanction/release/${historyId}`, {
            method: 'POST',
            headers: defaultHeaders(),
        });

        const data = await res.json().catch(() => ({}));

        if (!res.ok || data.success === false) {
            throw new Error(data.message || ('HTTP ' + res.status));
        }

        showToast(data.message || '제재가 해제되었습니다.');
        closeHistoryModal();
        setTimeout(() => window.location.reload(), 600);
    } catch (e) {
        console.error(e);
        showToast('해제 실패: ' + e.message, 'error');
    }
}

// ════════════════════════════════════════════════════════════════════
// 유틸
// ════════════════════════════════════════════════════════════════════
function escapeHtml(s) {
    if (s == null) return '';
    return String(s)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

function escapeJs(s) {
    if (s == null) return '';
    return String(s).replaceAll("'", "\\'").replaceAll('"', '\\"');
}

function formatDate(s) {
    if (!s) return '-';
    try {
        const d = new Date(s);
        if (isNaN(d.getTime())) return '-';
        if (d.getFullYear() >= 9999) return '영구';
        const pad = n => String(n).padStart(2, '0');
        return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
    } catch { return '-'; }
}

// ════════════════════════════════════════════════════════════════════
// 초기화
// ════════════════════════════════════════════════════════════════════
document.addEventListener('DOMContentLoaded', () => {
    const params = new URLSearchParams(location.search);
    currentMemberType = params.get('memberType') || null;

    // 엔터 검색
    document.getElementById('keyword')?.addEventListener('keydown', e => {
        if (e.key === 'Enter') { e.preventDefault(); fetchFilter(0); }
    });

    document.getElementById('statusFilter')?.addEventListener('change', () => {
        fetchFilter(0);
    });

    // ESC로 모달 닫기
    document.addEventListener('keydown', e => {
        if (e.key !== 'Escape') return;
        if (!document.getElementById('historyModal').hidden) closeHistoryModal();
    });

});