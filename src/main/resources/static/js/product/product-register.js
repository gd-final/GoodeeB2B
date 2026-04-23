'use strict';

/* ════════════════════════════════════════
   product-register.js — Goodee B2B
   ════════════════════════════════════════ */

/* ── 상태 ── */
const state = {
    tags: [],
    maxTags: 10,
    mainImages: [],       // { file, url }[]
    maxMainImages: 4,
    detailImages: [],     // { file, url }[]
    maxDetailImages: 10,
    productFiles: [],     // File[]
    maxProductFiles: 20,
    tiers: [],            // { tier, minQty, maxQty, unitPrice }[]
    maxTiers: 6,
    options: [],          // { optionName, optionValue, addPrice, isAvailable }[]
};


// 카테고리 드릴 다운
function buildCategoryTree(flat) {
    const lv1 = flat.filter(c => c.categoryCode.length === 2);
    const lv2 = flat.filter(c => c.categoryCode.length === 4);
    const lv3 = flat.filter(c => c.categoryCode.length === 6);
    return { lv1, lv2, lv3 };
}

function bindCategoryDrilldown() {
    const selLv1 = document.getElementById('catLv1');
    const selLv2 = document.getElementById('catLv2');
    const selLv3 = document.getElementById('catLv3');
    const hiddenId = document.getElementById('categoryId');
    if (!selLv1 || !selLv2 || !selLv3) return;

    const { lv1, lv2, lv3 } = buildCategoryTree(CATEGORY_DATA || []);

    // 대분류 렌더링
    lv1.forEach(c => {
        const opt = document.createElement('option');
        opt.value = c.categoryCode;
        opt.textContent = c.categoryName;
        selLv1.appendChild(opt);
    });

    // 대분류 변경 → 중분류 갱신
    selLv1.addEventListener('change', () => {
        const code = selLv1.value;
        selLv2.innerHTML = '<option value="">중분류 선택</option>';
        selLv3.innerHTML = '<option value="">소분류 선택</option>';
        selLv2.disabled = true;
        selLv3.disabled = true;
        if (hiddenId) hiddenId.value = '';

        if (!code) return;
        const children = lv2.filter(c => c.categoryCode.startsWith(code));
        children.forEach(c => {
            const opt = document.createElement('option');
            opt.value = c.categoryCode;
            opt.dataset.id = c.id;          // ← 중분류 id 저장
            opt.textContent = c.categoryName;
            selLv2.appendChild(opt);
        });
        selLv2.disabled = children.length === 0;
    });

    // 중분류 변경 → 소분류 갱신 (없으면 중분류 id를 바로 세팅)
    selLv2.addEventListener('change', () => {
        const code = selLv2.value;
        selLv3.innerHTML = '<option value="">소분류 선택</option>';
        selLv3.disabled = true;
        if (hiddenId) hiddenId.value = '';

        if (!code) return;

        const children = lv3.filter(c => c.categoryCode.startsWith(code));
        children.forEach(c => {
            const opt = document.createElement('option');
            opt.value = c.id;
            opt.dataset.code = c.categoryCode;
            opt.textContent = c.categoryName;
            selLv3.appendChild(opt);
        });

        if (children.length === 0) {
            // 소분류가 없으면 중분류 id를 바로 categoryId에 세팅
            selLv3.disabled = true;
            const selectedOpt = selLv2.options[selLv2.selectedIndex];
            if (hiddenId && selectedOpt) hiddenId.value = selectedOpt.dataset.id || '';
            clearError('categoryError');
        } else {
            selLv3.disabled = false;
        }
    });

    // 소분류 선택 → hidden input에 categoryId 세팅
    selLv3.addEventListener('change', () => {
        if (hiddenId) hiddenId.value = selLv3.value || '';
        clearError('categoryError');
    });
}

/* ════════════════════════════════════════
   태그
   ════════════════════════════════════════ */
function renderTags() {
    const list   = document.getElementById('pregTagList');
    const hidden = document.getElementById('tagHidden');
    if (!list) return;

    list.innerHTML = state.tags.map((tag, i) => `
    <li class="preg-tag" role="listitem">
      <span>${escapeHtml(tag)}</span>
      <button type="button" class="preg-tag__del" data-idx="${i}" aria-label="${escapeHtml(tag)} 태그 삭제">
        <i class="fas fa-times" aria-hidden="true"></i>
      </button>
    </li>
  `).join('');

    if (hidden) hidden.value = state.tags.join(',');

    list.querySelectorAll('.preg-tag__del').forEach(btn => {
        btn.addEventListener('click', () => {
            state.tags.splice(parseInt(btn.dataset.idx, 10), 1);
            renderTags();
        });
    });
}

function addTag(value) {
    const v = value.trim().replace(/,/g, '').slice(0, 20);
    if (!v || state.tags.includes(v) || state.tags.length >= state.maxTags) return;
    state.tags.push(v);
    renderTags();
}

function bindTagInput() {
    const input = document.getElementById('tagInput');
    const wrap  = document.getElementById('tagWrap');
    if (!input) return;

    wrap?.addEventListener('click', () => input.focus());

    input.addEventListener('keydown', e => {
        if (e.key === 'Enter' || e.key === ',') {
            e.preventDefault();
            addTag(input.value);
            input.value = '';
        } else if (e.key === 'Backspace' && input.value === '' && state.tags.length > 0) {
            state.tags.pop();
            renderTags();
        }
    });

    input.addEventListener('blur', () => {
        if (input.value.trim()) { addTag(input.value); input.value = ''; }
    });
}

/* ════════════════════════════════════════
   수량별 단가
   ════════════════════════════════════════ */
function renderTiers() {
    const tbody = document.getElementById('pregTierBody');
    if (!tbody) return;

    tbody.innerHTML = state.tiers.map((t, i) => `
    <tr class="preg-tier-row" data-idx="${i}">
      <td><div class="preg-tier-no">${i + 1}</div></td>
      <td>
        <input type="number" class="field__input tier-min"
           value="${t.minQty ?? ''}" placeholder="1" min="1"
           ${i === 0 ? 'id="tierFirstMin" readonly' : ''}>
      </td>
      <td>
        <input type="number" class="field__input tier-max"
               value="${t.maxQty ?? ''}" placeholder="마지막 구간은 비워두세요" min="1">
      </td>
      <td>
        <div class="preg-price-input">
          <input type="number" class="field__input preg-price-input__field tier-price"
                 value="${t.unitPrice ?? ''}" placeholder="0" min="1">
          <span class="preg-price-input__unit">원</span>
        </div>
      </td>
      <td>
        <button type="button" class="preg-spec-row__del tier-del" aria-label="구간 삭제">
          <i class="fas fa-times" aria-hidden="true"></i>
        </button>
      </td>
    </tr>
  `).join('');

    tbody.querySelectorAll('.tier-del').forEach(btn => {
        btn.addEventListener('click', () => {
            const idx = parseInt(btn.closest('tr').dataset.idx, 10);
            if (state.tiers.length <= 1) {
                showToast('수량별 단가 구간은 최소 1개 이상이어야 합니다.', 'warn');
                return;
            }
            state.tiers.splice(idx, 1);
            renderTiers();
            syncMoqFromFirstTier();
        });
    });

    tbody.querySelectorAll('.tier-min').forEach(input => {
        input.addEventListener('input', () => { saveTiersFromDom(); syncMoqFromFirstTier(); });
    });
    tbody.querySelectorAll('.tier-max, .tier-price').forEach(input => {
        input.addEventListener('input', () => saveTiersFromDom());
    });

    // ── 구간 추가 버튼 활성/비활성 ──
    const addBtn = document.getElementById('pregTierAddBtn');
    if (addBtn) addBtn.disabled = state.tiers.length >= state.maxTiers;
}

function saveTiersFromDom() {
    const rows = document.querySelectorAll('.preg-tier-row');
    state.tiers = Array.from(rows).map((row, i) => ({
        tier: i + 1,
        minQty:    toIntOrNull(row.querySelector('.tier-min')?.value),
        maxQty:    toIntOrNull(row.querySelector('.tier-max')?.value),
        unitPrice: toIntOrNull(row.querySelector('.tier-price')?.value),
    }));
}

// function syncMoqFromFirstTier() {
//     const moqInput = document.getElementById('moq');
//     const firstMinInput = document.querySelector('.tier-min');
//     if (!moqInput || !firstMinInput) return;
//     if (firstMinInput.value) moqInput.value = firstMinInput.value;
// }

function bindMoqSync() {
    const moqInput = document.getElementById('moq');
    if (!moqInput) return;

    moqInput.addEventListener('input', () => {
        const firstMinInput = document.querySelector('.tier-min');
        if (!firstMinInput) return;
        firstMinInput.value = moqInput.value;
        saveTiersFromDom(); // state 동기화
    });
}

function bindTierTable() {
    const addBtn = document.getElementById('pregTierAddBtn');
    if (!addBtn) return;

    // 초기 구간 1개
    if (state.tiers.length === 0) {
        state.tiers.push({ tier: 1, minQty: null, maxQty: null, unitPrice: null });
    }
    renderTiers();

    addBtn.addEventListener('click', () => {
        saveTiersFromDom();

        // 최대 개수 제한
        if (state.tiers.length >= state.maxTiers) {
            showToast(`수량별 단가 구간은 최대 ${state.maxTiers}개까지 등록할 수 있습니다.`, 'warn');
            return;
        }

        const prev    = state.tiers[state.tiers.length - 1];
        const autoMin = (prev?.maxQty != null) ? prev.maxQty + 1 : null;
        state.tiers.push({
            tier: state.tiers.length + 1,
            minQty: autoMin, maxQty: null, unitPrice: null,
        });
        renderTiers();
        const rows   = document.querySelectorAll('.preg-tier-row');
        const newRow = rows[rows.length - 1];
        (autoMin != null
                ? newRow?.querySelector('.tier-max')
                : newRow?.querySelector('.tier-min')
        )?.focus();
    });
}

/* ════════════════════════════════════════
   옵션
   ════════════════════════════════════════ */
function bindOptionToggle() {
    const toggle  = document.getElementById('isOption');
    const section = document.getElementById('optionSection');
    const groups  = document.getElementById('pregOptionGroups');
    if (!toggle || !section) return;

    toggle.addEventListener('change', () => {
        section.hidden = !toggle.checked;
        if (toggle.checked && groups && groups.children.length === 0) {
            addOptionGroup();
        }
    });
}

function addOptionGroup() {
    const groups = document.getElementById('pregOptionGroups');
    if (!groups) return;

    // 최대 3개 제한
    if (groups.querySelectorAll('.preg-option-group').length >= 3) {
        showToast('옵션 그룹은 최대 3개까지 등록할 수 있습니다.', 'warn');
        return;
    }

    const no = groups.children.length + 1;  // 넘버링

    const group = document.createElement('div');
    group.className = 'preg-option-group';
    group.innerHTML = `
    <div class="preg-option-group__head">
      <div class="field preg-option-group__name">
        <label class="field__label">옵션 ${no}</label>
        <input type="text" class="field__input opt-name" placeholder="예: 색상" maxlength="30" autocomplete="off">
      </div>
      <button type="button" class="preg-option-group__remove" aria-label="옵션 삭제">
        <i class="fas fa-times" aria-hidden="true"></i>
      </button>
    </div>
    <div class="preg-option-values"></div>
    <button type="button" class="btn-ghost preg-spec-add-btn preg-option-value__add" style="margin-top:10px;">
      <i class="fas fa-plus" aria-hidden="true"></i> 옵션값 추가
    </button>
  `;
    groups.appendChild(group);
    bindOptionGroupEvents(group);
    addOptionValue(group);
    group.querySelector('.opt-name')?.focus();

    // 넘버링 갱신 (옵션 삭제 후 재정렬 대비)
    refreshOptionNumbers();
}

function addOptionValue(group, isAvailable = true) {
    const valuesWrap = group.querySelector('.preg-option-values');
    if (!valuesWrap) return;

    // 최대 3개 제한 (단, 초기 자동 추가는 통과시키기 위해 사용자 클릭 구분)
    const currentCount = valuesWrap.querySelectorAll('.preg-option-value').length;
    if (currentCount >= 3) {
        showToast('옵션값은 최대 3개까지 등록할 수 있습니다.', 'warn');
        return;
    }

    const no  = valuesWrap.querySelectorAll('.preg-option-value').length + 1;
    const row = document.createElement('div');
    row.className = 'preg-option-value';
    row.dataset.available = String(isAvailable);
    row.innerHTML = `
    <div class="field" style="gap:4px;">
      <label class="field__label" style="font-size:11.5px; color:var(--p-muted);">옵션값 ${no}</label>
      <input type="text" class="field__input opt-value" placeholder="예: 화이트" maxlength="40" autocomplete="off"
             ${!isAvailable ? 'readonly' : ''}>
    </div>
    <div class="preg-price-input">
      <input type="number" class="field__input preg-price-input__field opt-add-price" placeholder="추가금액" min="0"
             ${!isAvailable ? 'readonly' : ''}>
      <span class="preg-price-input__unit">원</span>
    </div>
    <button type="button" class="btn-opt-available ${!isAvailable ? 'btn-opt-available--off' : ''}"
            title="${isAvailable ? '활성 (클릭 시 비활성)' : '비활성 (클릭 시 활성)'}">
      <i class="fas ${isAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}" aria-hidden="true"></i>
    </button>
    <button type="button" class="preg-spec-row__del opt-value-del" aria-label="옵션값 삭제" style="margin-top:20px;">
      <i class="fas fa-times" aria-hidden="true"></i>
    </button>
  `;
    valuesWrap.appendChild(row);

    // 활성화 토글
    row.querySelector('.btn-opt-available').addEventListener('click', () => {
        const current = row.dataset.available === 'true';
        const next    = !current;
        row.dataset.available = String(next);

        const btn     = row.querySelector('.btn-opt-available');
        const icon    = btn.querySelector('i');
        const valInput   = row.querySelector('.opt-value');
        const priceInput = row.querySelector('.opt-add-price');

        btn.classList.toggle('btn-opt-available--off', !next);
        btn.title = next ? '활성 (클릭 시 비활성)' : '비활성 (클릭 시 활성)';
        if (icon) icon.className = `fas ${next ? 'fa-toggle-on' : 'fa-toggle-off'}`;

        if (valInput)   valInput.readOnly   = !next;
        if (priceInput) priceInput.readOnly = !next;

        // optionId가 있으면 서버에도 반영 (수정 폼에서 기존 옵션 토글 시)
        const optionId  = btn.dataset.optionId;
        const productId = document.getElementById('productId')?.value;
        if (optionId && productId) {
            fetch(`/mypage/products/${productId}/options/${optionId}/availability?isAvailable=${next}`, {
                method: 'POST',
                headers: { 'X-CSRF-TOKEN': csrfToken }
            }).catch(() => alert('옵션 상태 변경에 실패했습니다.'));
        }
    });

    // 삭제
    row.querySelector('.opt-value-del').addEventListener('click', () => {
        if (valuesWrap.querySelectorAll('.preg-option-value').length <= 1) {
            showToast('옵션값은 최소 1개 이상이어야 합니다.', 'warn');
            return;
        }
        row.remove();
        refreshOptionValueNumbers(group);
        refreshOptionAddButtonsState();

    });

    refreshOptionAddButtonsState();
}

// 옵션 그룹/값 추가 버튼 활성화 상태 갱신
function refreshOptionAddButtonsState() {
    const groups = document.querySelectorAll('.preg-option-group');

    // 옵션 그룹 추가 버튼
    const groupAddBtn = document.getElementById('pregOptionAddBtn');
    if (groupAddBtn) groupAddBtn.disabled = groups.length >= 3;

    // 각 그룹 내부의 옵션값 추가 버튼
    groups.forEach(group => {
        const valueCount = group.querySelectorAll('.preg-option-value').length;
        const addValBtn  = group.querySelector('.preg-option-value__add');
        if (addValBtn) addValBtn.disabled = valueCount >= 3;
    });
}

// 옵션 그룹 넘버링 갱신
function refreshOptionNumbers() {
    const groups = document.querySelectorAll('.preg-option-group');
    groups.forEach((group, i) => {
        const label = group.querySelector('.preg-option-group__name .field__label');
        if (label) label.textContent = `옵션 ${i + 1}`;
    });
}

// 옵션값 넘버링 갱신
function refreshOptionValueNumbers(group) {
    const rows = group.querySelectorAll('.preg-option-value');
    rows.forEach((row, i) => {
        const label = row.querySelector('.field__label');
        if (label) label.textContent = `옵션값 ${i + 1}`;
    });
}

function bindOptionGroupEvents(group) {
    const removeBtn  = group.querySelector('.preg-option-group__remove');
    const addValBtn  = group.querySelector('.preg-option-value__add');
    const groups     = document.getElementById('pregOptionGroups');

    removeBtn?.addEventListener('click', () => {
        if (groups.querySelectorAll('.preg-option-group').length <= 1) {
            showToast('옵션은 최소 1개 이상이어야 합니다.', 'warn');
            return;
        }
        group.remove();
        refreshOptionNumbers();  // 삭제 후 넘버링 갱신
        refreshOptionAddButtonsState();
    });

    addValBtn?.addEventListener('click', () => addOptionValue(group));
}

function bindOptionAdd() {
    const addBtn = document.getElementById('pregOptionAddBtn');
    if (!addBtn) return;
    addBtn.addEventListener('click', addOptionGroup);
}

/* ── 옵션 DOM → JSON 직렬화 ── */
function collectOptionGroupsJson() {
    const toggle = document.getElementById('isOption');
    if (!toggle?.checked) return JSON.stringify([]);

    const groups = document.querySelectorAll('.preg-option-group');
    const result = [];

    groups.forEach((group, gi) => {
        const groupName = group.querySelector('.opt-name')?.value.trim() || '';
        const values = [];

        group.querySelectorAll('.preg-option-value').forEach((row, vi) => {
            values.push({
                value:       row.querySelector('.opt-value')?.value.trim() || '',
                addPrice:    toIntOrNull(row.querySelector('.opt-add-price')?.value) ?? 0,
                isAvailable: row.dataset.available !== 'false',
                sortNo:      vi,
            });
        });

        result.push({
            groupName,
            isAvailable: true,
            sortNo:      gi,
            values,
        });
    });
    return JSON.stringify(result);
}

/* ── 단가 구간 DOM → JSON 직렬화 ── */
function collectTiersJson() {
    saveTiersFromDom();
    return JSON.stringify(state.tiers);
}

/* ════════════════════════════════════════
   메인 이미지
   ════════════════════════════════════════ */
function bindMainImageUpload() {
    const zone = document.getElementById('mainImageZone');
    const input = document.getElementById('mainImgsInput');
    if (!zone || !input) return;

    zone.addEventListener('click', e => {
        if (zone.classList.contains('is-disabled')) return;   // ← 추가
        if (!e.target.closest('.preg-extra-images__item-del')) input.click();
    });
    zone.addEventListener('keydown', e => {
        if (zone.classList.contains('is-disabled')) return;   // ← 추가
        if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); input.click(); }
    });

    input.addEventListener('change', () => {
        addMainImages(Array.from(input.files));
        input.value = '';
    });

    zone.addEventListener('dragover', e => {
        e.preventDefault();
        if (zone.classList.contains('is-disabled')) return;   // ← 추가
        zone.classList.add('is-drag');
    });
    zone.addEventListener('dragleave', () => zone.classList.remove('is-drag'));
    zone.addEventListener('drop', e => {
        e.preventDefault();
        zone.classList.remove('is-drag');
        if (zone.classList.contains('is-disabled')) return;   // ← 추가
        addMainImages(Array.from(e.dataTransfer.files));
    });
}

// 공통 추가 로직
function addMainImages(files) {
    // 수정 페이지의 기존 이미지(삭제 예약 제외) 카운트
    const existingAlive = document.querySelectorAll(
        '#existingMainImgList .existing-img-item:not(.will-delete)'
    ).length;
    const currentTotal = existingAlive + state.mainImages.length;

    let overflowed = false;
    files.forEach(file => {
        if (!file.type.startsWith('image/')) return;
        if (existingAlive + state.mainImages.length >= state.maxMainImages) {
            overflowed = true;
            return;
        }
        state.mainImages.push({ file, url: URL.createObjectURL(file) });
    });
    if (overflowed) {
        showToast(`메인 이미지는 최대 ${state.maxMainImages}개까지 등록할 수 있습니다.`, 'warn');
    }
    renderMainImages();
}

function renderMainImages() {
    const list        = document.getElementById('mainImageList');
    const placeholder = document.getElementById('mainImagePlaceholder');
    if (!list) return;

    list.innerHTML = state.mainImages.map((img, i) => `
    <div class="preg-extra-images__item">
      <img src="${img.url}" alt="메인 이미지 ${i + 1}">
      <button type="button" class="preg-extra-images__item-del" data-idx="${i}" aria-label="이미지 ${i+1} 삭제">
        <i class="fas fa-times" aria-hidden="true"></i>
      </button>
    </div>
  `).join('');

    if (placeholder) placeholder.hidden = state.mainImages.length > 0;

    list.querySelectorAll('.preg-extra-images__item-del').forEach(btn => {
        btn.addEventListener('click', e => {
            e.stopPropagation();
            state.mainImages.splice(parseInt(btn.dataset.idx, 10), 1);
            renderMainImages();
        });
    });

    // ── 업로드 존 시각적 비활성화만 (input.disabled는 설정하지 않음) ──
    const zone = document.getElementById('mainImageZone');
    const existingAlive = document.querySelectorAll(
        '#existingMainImgList .existing-img-item:not(.will-delete)'
    ).length;
    const full = (existingAlive + state.mainImages.length) >= state.maxMainImages;
    if (zone) {
        zone.classList.toggle('is-disabled', full);
        zone.setAttribute('aria-disabled', String(full));
    }
    // input.disabled = full;  ← 이 줄 제거!

    // 수정 페이지 호환 — 에러 메시지 갱신
    if (typeof validateMainImgExists === 'function') {
        validateMainImgExists();
    }
}

/* ════════════════════════════════════════
   상세 이미지
   ════════════════════════════════════════ */
function bindDetailImages() {
    const zone  = document.getElementById('detailImageZone');
    const input = document.getElementById('detailImgsInput');
    if (!input) return;

    // 클릭 → 파일 파인더
    zone?.addEventListener('click', e => {
        if (!e.target.closest('.preg-extra-images__item-del')) input.click();
    });
    zone?.addEventListener('keydown', e => {
        if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); input.click(); }
    });

    // 드래그앤드롭
    zone?.addEventListener('dragover', e => { e.preventDefault(); zone.classList.add('is-drag'); });
    zone?.addEventListener('dragleave', () => zone.classList.remove('is-drag'));
    zone?.addEventListener('drop', e => {
        e.preventDefault();
        zone.classList.remove('is-drag');
        Array.from(e.dataTransfer.files).forEach(file => {
            if (state.detailImages.length >= state.maxDetailImages) return;
            if (!file.type.startsWith('image/')) return;
            state.detailImages.push({ file, url: URL.createObjectURL(file) });
        });
        renderDetailImages();
    });

    input.addEventListener('change', () => {
        Array.from(input.files).forEach(file => {
            if (state.detailImages.length >= state.maxDetailImages) return;
            if (!file.type.startsWith('image/')) return;
            state.detailImages.push({ file, url: URL.createObjectURL(file) });
        });
        input.value = '';
        renderDetailImages();
    });
}

function renderDetailImages() {
    const list = document.getElementById('detailImageList');
    if (!list) return;

    list.innerHTML = state.detailImages.map((img, i) => `
    <div class="preg-extra-images__item">
      <img src="${img.url}" alt="상세 이미지 ${i + 1}">
      <button type="button" class="preg-extra-images__item-del" data-idx="${i}" aria-label="상세 이미지 ${i+1} 삭제">
        <i class="fas fa-times" aria-hidden="true"></i>
      </button>
    </div>
  `).join('');

    list.querySelectorAll('.preg-extra-images__item-del').forEach(btn => {
        btn.addEventListener('click', () => {
            state.detailImages.splice(parseInt(btn.dataset.idx, 10), 1);
            renderDetailImages();
        });
    });
}

/* ════════════════════════════════════════
   상품 파일
   ════════════════════════════════════════ */
const FILE_ICONS = {
    pdf:  { cls: 'pdf',  icon: 'fa-file-pdf'  },
    jpg:  { cls: 'img',  icon: 'fa-file-image' },
    jpeg: { cls: 'img',  icon: 'fa-file-image' },
    png:  { cls: 'img',  icon: 'fa-file-image' },
    xlsx: { cls: 'xlsx', icon: 'fa-file-excel' },
    docx: { cls: 'docx', icon: 'fa-file-word'  },
    pptx: { cls: 'pptx', icon: 'fa-file-powerpoint' },
    txt:  { cls: 'txt',  icon: 'fa-file-alt'   },
};

function getFileExt(file) {
    const name = file.name || '';
    return name.includes('.') ? name.split('.').pop().toLowerCase() : '';
}

function formatSize(bytes) {
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
}

function bindProductFiles() {
    const zone      = document.getElementById('productFileZone');
    const input     = document.getElementById('productFilesInput');
    const selectBtn = document.getElementById('productFileSelectBtn');
    const dropBody  = document.getElementById('productFileDropBody');
    if (!zone || !input) return;

    selectBtn?.addEventListener('click', e => { e.stopPropagation(); input.click(); });
    dropBody?.addEventListener('click', () => input.click());

    input.addEventListener('change', () => {
        addProductFiles(Array.from(input.files));
        input.value = '';
    });

    zone.addEventListener('dragover', e => { e.preventDefault(); zone.classList.add('is-drag'); });
    zone.addEventListener('dragleave', () => zone.classList.remove('is-drag'));
    zone.addEventListener('drop', e => {
        e.preventDefault();
        zone.classList.remove('is-drag');
        addProductFiles(Array.from(e.dataTransfer.files));
    });
}

function addProductFiles(files) {
    files.forEach(file => {
        if (state.productFiles.length >= state.maxProductFiles) return;
        const exists = state.productFiles.some(f => f.name === file.name && f.size === file.size);
        if (!exists) state.productFiles.push(file);
    });
    renderProductFiles();
}

function renderProductFiles() {
    const list     = document.getElementById('productFileList');
    const dropBody = document.getElementById('productFileDropBody');
    if (!list) return;

    if (dropBody) dropBody.hidden = state.productFiles.length > 0;

    list.innerHTML = state.productFiles.map((file, i) => {
        const ext  = getFileExt(file);
        const meta = FILE_ICONS[ext] || { cls: 'etc', icon: 'fa-file' };
        return `
      <li class="preg-file-item" data-idx="${i}">
        <div class="preg-file-item__icon preg-file-item__icon--${meta.cls}">
          <i class="fas ${meta.icon}" aria-hidden="true"></i>
        </div>
        <div class="preg-file-item__info">
          <div class="preg-file-item__name" title="${escapeHtml(file.name)}">${escapeHtml(file.name)}</div>
          <div class="preg-file-item__size">${formatSize(file.size)}</div>
        </div>
        <button type="button" class="preg-file-item__remove" aria-label="${escapeHtml(file.name)} 삭제">
          <i class="fas fa-times" aria-hidden="true"></i>
        </button>
      </li>
    `;
    }).join('');

    list.querySelectorAll('.preg-file-item__remove').forEach(btn => {
        btn.addEventListener('click', () => {
            const idx = parseInt(btn.closest('.preg-file-item').dataset.idx, 10);
            state.productFiles.splice(idx, 1);
            renderProductFiles();
        });
    });
}

/* ════════════════════════════════════════
   폼 유효성 검사 (프론트)
   ════════════════════════════════════════ */
function validateForm() {
    let valid      = true;
    let firstErrMsg = null;  // 토스트용 첫 번째 에러 메시지

    // 상품명
    const name = document.getElementById('productName');
    if (!name?.value.trim()) {
        showError('productNameError', '상품명을 입력해 주세요.');
        name?.classList.add('is-error');
        if (!firstErrMsg) firstErrMsg = '상품명을 입력해 주세요.';
        valid = false;
    } else {
        clearError('productNameError');
        name?.classList.remove('is-error');
    }

    // 카테고리 (소분류 선택 여부)
    const catId = document.getElementById('categoryId');
    if (!catId?.value) {
        showError('categoryError', '카테고리를 선택해 주세요.');
        if (!firstErrMsg) firstErrMsg = '카테고리를 선택해 주세요.';
        valid = false;
    } else {
        clearError('categoryError');
    }

    // 제조지
    const nation = document.getElementById('nation');
    if (!nation?.value) {
        showError('nationError', '제조지를 선택해 주세요.');
        nation?.classList.add('is-error');
        if (!firstErrMsg) firstErrMsg = '제조지를 선택해 주세요.';
        valid = false;
    } else {
        clearError('nationError');
        nation?.classList.remove('is-error');
    }

    // MOQ
    const moq = document.getElementById('moq');
    if (!moq?.value || parseInt(moq.value, 10) < 1) {
        showError('moqError', '최소 주문 수량은 1 이상이어야 합니다.');
        moq?.classList.add('is-error');
        if (!firstErrMsg) firstErrMsg = '최소 주문 수량은 1 이상이어야 합니다.';
        valid = false;
    } else {
        clearError('moqError');
        moq?.classList.remove('is-error');
    }

    // 판매가
    const price = document.getElementById('price');
    if (!price?.value || parseInt(price.value, 10) < 1) {
        showError('priceError', '판매가를 입력해 주세요.');
        price?.classList.add('is-error');
        if (!firstErrMsg) firstErrMsg = '판매가를 입력해 주세요.';
        valid = false;
    } else {
        clearError('priceError');
        price?.classList.remove('is-error');
    }

    // 수량별 단가 구간 검증
    saveTiersFromDom();
    const tierErr = validateTiers();
    if (tierErr) {
        showError('tierError', tierErr);
        if (!firstErrMsg) firstErrMsg = tierErr;
        valid = false;
    } else {
        clearError('tierError');
    }

    // MOQ = 첫 구간 최소수량
    if (!tierErr && state.tiers.length > 0) {
        const firstMin = state.tiers[0].minQty;
        const moqVal   = parseInt(moq?.value, 10);
        if (firstMin && moqVal !== firstMin) {
            const msg = `최소 주문 수량(${moqVal})은 수량별 단가 첫 구간의 최소 수량(${firstMin})과 같아야 합니다.`;
            showError('moqError', msg);
            moq?.classList.add('is-error');
            if (!firstErrMsg) firstErrMsg = msg;
            valid = false;
        }
    }

    // 옵션 검증
    const isOption = document.getElementById('isOption');
    if (isOption?.checked) {
        const optErr = validateOptions();
        if (optErr) {
            showError('optionError', optErr);
            if (!firstErrMsg) firstErrMsg = optErr;
            valid = false;
        } else {
            clearError('optionError');
        }
    }

    // 메인 이미지 (수정 폼의 기존 이미지도 합산)
    const existingMainAlive = document.querySelectorAll(
        '#existingMainImgList .existing-img-item:not(.will-delete)'
    ).length;
    if (state.mainImages.length === 0 && existingMainAlive === 0) {
        showError('mainImgError', '메인 이미지를 1개 이상 등록해 주세요.');
        if (!firstErrMsg) firstErrMsg = '메인 이미지를 1개 이상 등록해 주세요.';
        valid = false;
    } else {
        clearError('mainImgError');
    }

    // 검증 실패 시 토스트
    if (!valid && firstErrMsg) {
        showToast(firstErrMsg, 'warn');
    }

    return valid;
}

function validateTiers() {
    // 기존 에러 스타일 초기화
    document.querySelectorAll('.preg-tier-row input').forEach(el => el.classList.remove('is-error'));

    if (state.tiers.length === 0) return '수량별 단가 구간을 1개 이상 입력해 주세요.';

    for (let i = 0; i < state.tiers.length; i++) {
        const t    = state.tiers[i];
        const no   = i + 1;
        const row  = document.querySelectorAll('.preg-tier-row')[i];

        if (!t.minQty || t.minQty < 1) {
            row?.querySelector('.tier-min')?.classList.add('is-error');
            return `${no}번 구간의 최소 수량은 1 이상이어야 합니다.`;
        }
        if (t.maxQty != null && t.maxQty <= t.minQty) {
            row?.querySelector('.tier-max')?.classList.add('is-error');
            return `${no}번 구간의 최대 수량은 최소 수량보다 커야 합니다.`;
        }
        if (!t.unitPrice || t.unitPrice < 1) {
            row?.querySelector('.tier-price')?.classList.add('is-error');
            return `${no}번 구간의 단가는 1 이상이어야 합니다.`;
        }
        if (i > 0) {
            const prev = state.tiers[i - 1];
            if (t.unitPrice >= prev.unitPrice) {
                row?.querySelector('.tier-price')?.classList.add('is-error');
                return `${no}번 구간의 단가는 이전 구간(${prev.unitPrice.toLocaleString('ko-KR')}원)보다 낮아야 합니다.`;
            }
        }
    }
    return null;
}

function validateOptions() {
    const groups = document.querySelectorAll('.preg-option-group');
    if (groups.length === 0) return '옵션 사용 시 옵션 그룹을 1개 이상 입력해 주세요.';
    if (groups.length > 3)   return '옵션 그룹은 최대 3개까지 등록할 수 있습니다.';

    const groupNames = new Set();

    for (const group of groups) {
        const groupName = group.querySelector('.opt-name')?.value.trim();
        if (!groupName) return '옵션 그룹명을 입력해 주세요.';
        if (groupNames.has(groupName)) return `중복된 옵션 그룹명이 있습니다: ${groupName}`;
        groupNames.add(groupName);

        const valueRows = group.querySelectorAll('.preg-option-value');
        if (valueRows.length === 0) return `'${groupName}' 그룹에 옵션 값을 1개 이상 입력해 주세요.`;
        if (valueRows.length > 3)   return `'${groupName}' 그룹의 옵션 값은 최대 3개까지 등록할 수 있습니다.`;

        const valueSet = new Set();
        for (const row of valueRows) {
            const val = row.querySelector('.opt-value')?.value.trim();
            if (!val) return `'${groupName}' 그룹의 옵션 값을 입력해 주세요.`;
            if (valueSet.has(val)) return `'${groupName}' 그룹에 중복된 옵션 값이 있습니다: ${val}`;
            valueSet.add(val);

            // addPrice 음수 검증
            const addPrice = toIntOrNull(row.querySelector('.opt-add-price')?.value);
            if (addPrice !== null && addPrice < 0) {
                return `'${groupName}' 그룹의 추가금액은 0 이상이어야 합니다.`;
            }
        }
    }
    return null;
}

/* ════════════════════════════════════════
   폼 제출
   ════════════════════════════════════════ */
function bindFormSubmit() {
    const form = document.getElementById('pregForm');
    if (!form) return;

    form.addEventListener('submit', async e => {
        e.preventDefault();

        // 프론트 검증
        if (!validateForm()) {
            const firstErr = form.querySelector('.field__error:not([hidden])');
            firstErr?.scrollIntoView({ behavior: 'smooth', block: 'center' });
            return;
        }

        // hidden input 동기화
        const tiersHidden        = document.getElementById('quantityPriceTiersJson');
        const optionGroupsHidden = document.getElementById('optionGroupsJson');
        if (tiersHidden)        tiersHidden.value        = collectTiersJson();
        if (optionGroupsHidden) optionGroupsHidden.value = collectOptionGroupsJson();

        syncFilesToInput('mainImgsInput',     state.mainImages.map(m => m.file));
        syncFilesToInput('detailImgsInput',   state.detailImages.map(m => m.file));
        syncFilesToInput('productFilesInput', state.productFiles);

        try {
            const res = await fetch(form.action, {
                method: 'POST',
                body: new FormData(form),
                headers: {
                    'X-Requested-With': 'XMLHttpRequest'
                }
            });

            const result = await res.json();

            // 실패 응답 → 서버 에러 메시지로 토스트
            if (!res.ok || !result.success) {
                showToast(result.message || '처리 중 오류가 발생했습니다.', 'warn');
                return;
            }

            // 성공 → 페이지 이동
            const productId = document.getElementById('productId')?.value;
            if (productId) {
                sessionStorage.setItem('flashMessage', '상품이 수정되었습니다.');
                location.href = `/mypage/products/${productId}`;
            } else {
                sessionStorage.setItem('flashMessage', '상품이 등록되었습니다.');
                location.href = '/mypage/products';
            }

        } catch (err) {
            console.error(err);
            showToast('서버와 통신 중 오류가 발생했습니다.', 'warn');
        }
    });
}

function syncFilesToInput(inputId, files) {
    const input = document.getElementById(inputId);
    if (!input || !files.length) return;
    try {
        const dt = new DataTransfer();
        files.forEach(f => dt.items.add(f));
        input.files = dt.files;
    } catch (e) {
        // DataTransfer 미지원 브라우저 fallback — 서버에서 처리
    }
}

/* ════════════════════════════════════════
   유틸
   ════════════════════════════════════════ */
function showError(id, msg) {
    const el = document.getElementById(id);
    if (!el) return;
    el.textContent = msg;
    el.hidden = false;
}

function clearError(id) {
    const el = document.getElementById(id);
    if (!el) return;
    el.textContent = '';
    el.hidden = true;
}

function toIntOrNull(val) {
    if (val === '' || val === null || val === undefined) return null;
    const n = parseInt(val, 10);
    return isNaN(n) ? null : n;
}

function showToast(msg, type) {
    const toast = document.getElementById('pregToast');
    const msgEl = document.getElementById('pregToastMsg');
    if (!toast) return;
    if (msgEl) msgEl.textContent = msg;
    const icon = toast.querySelector('i');
    if (icon) {
        icon.className = type === 'warn'
            ? 'fas fa-exclamation-circle'
            : 'fas fa-check-circle';
    }
    toast.classList.add('is-show');
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => toast.classList.remove('is-show'), 3000);
}

function checkFlashMessages() {
    if (window.FLASH_ERROR_MESSAGE) {
        showToast(window.FLASH_ERROR_MESSAGE, 'warn');
    }
    if (window.FLASH_MESSAGE) {
        showToast(window.FLASH_MESSAGE, 'success');
    }
}

function escapeHtml(str) {
    return String(str)
        .replace(/&/g,'&amp;').replace(/</g,'&lt;')
        .replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}

/* ════════════════════════════════════════
   초기화
   ════════════════════════════════════════ */
function init() {
    bindCategoryDrilldown();
    bindTagInput();
    bindTierTable();
    bindOptionToggle();
    bindOptionAdd();
    bindMainImageUpload();
    bindDetailImages();
    bindProductFiles();
    bindFormSubmit();
    bindMoqSync();
    checkFlashMessages();

    // 초기 렌더
    renderTags();
    renderMainImages();
    renderDetailImages();
    renderProductFiles();
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
} else {
    init();
}