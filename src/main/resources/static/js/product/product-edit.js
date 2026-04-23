'use strict';

/* ════════════════════════════════════════
   product-edit.js — Goodee B2B
   product-register.js 로드 이후에 실행됩니다.
   ════════════════════════════════════════ */

/* 삭제 예약된 파일 ID Set */
const deleteFileIds = new Set();

/* ════════════════════════════════
   카테고리 드릴다운 초기 선택
   ════════════════════════════════ */
function initCategorySelection() {
    const initCode = document.getElementById('initCategoryCode')?.value;
    if (!initCode) return;
    // 2자리(대분류만) 상태로 저장된 상품은 없어야 정상이지만, 최소 4자리부터 처리
    if (initCode.length !== 4 && initCode.length !== 6) return;

    const selLv1   = document.getElementById('catLv1');
    const selLv2   = document.getElementById('catLv2');
    const selLv3   = document.getElementById('catLv3');
    const hiddenId = document.getElementById('categoryId');
    if (!selLv1 || !selLv2 || !selLv3) return;

    const savedId = hiddenId?.value;

    // 대분류 세팅
    selLv1.value = initCode.slice(0, 2);
    selLv1.dispatchEvent(new Event('change'));   // lv2 옵션 채워짐

    // 중분류 세팅
    selLv2.value = initCode.slice(0, 4);
    selLv2.dispatchEvent(new Event('change'));   // lv3 옵션 채워지거나, 없으면 hiddenId에 중분류 id 자동 세팅

    if (initCode.length === 6) {
        // 소분류까지 있는 경우
        if (savedId) {
            selLv3.value = savedId;
            if (hiddenId) hiddenId.value = savedId;
            selLv3.dispatchEvent(new Event('change'));
        }
    }
    // 4자리(중분류)로 저장된 경우는 selLv2.dispatchEvent에서 이미 hiddenId가 자동 세팅됨
}

/* ════════════════════════════════
   태그 초기화
   ════════════════════════════════ */
function initTags() {
    if (!INIT_TAGS) return;
    INIT_TAGS.split(',')
        .map(t => t.trim())
        .filter(Boolean)
        .forEach(t => {
            if (!state.tags.includes(t) && state.tags.length < state.maxTags) {
                state.tags.push(t);
            }
        });
    renderTags();
}

/* ════════════════════════════════
   수량별 단가 초기화
   ════════════════════════════════ */
function initTiers() {
    if (!INIT_TIERS || INIT_TIERS.length === 0) return;
    state.tiers = INIT_TIERS.map((t, i) => ({
        tier:      i + 1,
        minQty:    t.minQty    ?? null,
        maxQty:    t.maxQty    ?? null,
        unitPrice: t.unitPrice ?? null,
    }));
    renderTiers();
}

/* ════════════════════════════════
   옵션 초기화
   ════════════════════════════════ */
function initOptions() {
    const toggle  = document.getElementById('isOption');
    const section = document.getElementById('optionSection');
    if (!toggle || !section) return;
    if (!INIT_IS_OPTION || !INIT_OPTION_GROUPS || INIT_OPTION_GROUPS.length === 0) return;

    section.hidden = false;
    toggle.checked = true;

    INIT_OPTION_GROUPS.forEach(group => {
        addOptionGroup();

        const groups    = document.querySelectorAll('.preg-option-group');
        const lastGroup = groups[groups.length - 1];

        const nameInput = lastGroup.querySelector('.opt-name');
        if (nameInput) nameInput.value = group.groupName;

        (group.values || []).forEach((val, idx) => {
            let row;
            if (idx === 0) {
                row = lastGroup.querySelector('.preg-option-value');
            } else {
                addOptionValue(lastGroup);
                const rows = lastGroup.querySelectorAll('.preg-option-value');
                row = rows[rows.length - 1];
            }
            if (!row) return;

            const valInput   = row.querySelector('.opt-value');
            const priceInput = row.querySelector('.opt-add-price');  // 추가
            if (valInput)   valInput.value   = val.value    ?? '';
            if (priceInput) priceInput.value = val.addPrice ?? 0;    // 추가

            const isAvailable = val.isAvailable !== false;
            row.dataset.available = String(isAvailable);
            const btn  = row.querySelector('.btn-opt-available');
            const icon = btn?.querySelector('i');
            if (btn)  btn.classList.toggle('btn-opt-available--off', !isAvailable);
            if (btn)  btn.title = isAvailable ? '활성 (클릭 시 비활성)' : '비활성 (클릭 시 활성)';
            if (icon) icon.className = `fas ${isAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}`;
            if (valInput)   valInput.readOnly   = !isAvailable;
            if (priceInput) priceInput.readOnly = !isAvailable;  // 추가
        });
    });
}

/* ════════════════════════════════
   기존 이미지 삭제 예약 토글
   ════════════════════════════════ */
function bindExistingImageDeletion() {
    document.querySelectorAll('.existing-img-del').forEach(btn => {
        btn.addEventListener('click', () => {
            const fileId = btn.dataset.fileId;
            const item   = btn.closest('.existing-img-item');
            if (!fileId || !item) return;

            const icon = btn.querySelector('i');

            if (deleteFileIds.has(fileId)) {
                // 복원
                deleteFileIds.delete(fileId);
                item.classList.remove('will-delete');
                btn.title = '삭제 예약';
                if (icon) icon.className = 'fas fa-times';
            } else {
                // 삭제 예약
                deleteFileIds.add(fileId);
                item.classList.add('will-delete');
                btn.title = '삭제 취소 (복원)';
                if (icon) icon.className = 'fas fa-undo';   // 되돌리기 아이콘
            }

            syncDeleteIds();
            validateMainImgExists();

            if (item.closest('#existingMainImgList')) {
                renderMainImages();
            }
        });
    });
}

/* ════════════════════════════════
   기존 파일 삭제 예약 토글
   ════════════════════════════════ */
function bindExistingFileDeletion() {
    document.querySelectorAll('.existing-file-del').forEach(btn => {
        btn.addEventListener('click', () => {
            const fileId = btn.dataset.fileId;
            const item   = btn.closest('.existing-file-item');
            if (!fileId || !item) return;

            const icon = btn.querySelector('i');

            if (deleteFileIds.has(fileId)) {
                deleteFileIds.delete(fileId);
                item.classList.remove('will-delete');
                btn.title = '삭제 예약';
                if (icon) icon.className = 'fas fa-times';
            } else {
                deleteFileIds.add(fileId);
                item.classList.add('will-delete');
                btn.title = '삭제 취소 (복원)';
                if (icon) icon.className = 'fas fa-undo';
            }

            syncDeleteIds();
        });
    });
}

/* deleteFileIds → hidden input 동기화 */
function syncDeleteIds() {
    const container = document.getElementById('deleteFileIdsContainer');
    if (!container) return;
    container.innerHTML = '';
    deleteFileIds.forEach(id => {
        const input = document.createElement('input');
        input.type  = 'hidden';
        input.name  = 'deleteFileIds';
        input.value = id;
        container.appendChild(input);
    });
}

/* ════════════════════════════════
   메인 이미지 존재 검증
   (기존 + 새 이미지 합산)
   ════════════════════════════════ */
function validateMainImgExists() {
    // 기존 이미지 중 삭제 예약 안 된 것 개수
    const existingAlive = document.querySelectorAll(
        '#existingMainImgList .existing-img-item:not(.will-delete)'
    ).length;

    const hasAny = existingAlive > 0 || state.mainImages.length > 0;

    if (!hasAny) {
        showError('mainImgError', '메인 이미지를 1개 이상 등록해 주세요.');
    } else {
        clearError('mainImgError');
    }
    return hasAny;
}

/* ════════════════════════════════
   폼 제출 시 메인 이미지 검증 보정
   (기존 이미지가 살아있으면 통과)
   ════════════════════════════════ */
function patchSubmitValidation() {
    // product-register.js의 validateForm이 이미 existingMainImgList를 합산하므로
    // 추가 보정 불필요. 함수는 호환성을 위해 유지.
}

/* ════════════════════════════════
   초기화
   ════════════════════════════════ */
function initEditPage() {
    initTags();
    initTiers();
    initOptions();
    initCategorySelection();
    bindExistingImageDeletion();
    bindExistingFileDeletion();
    patchSubmitValidation();
    checkFlashMessages();
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => setTimeout(initEditPage, 0));
} else {
    setTimeout(initEditPage, 0);
}