'use strict';

(() => {
    /* ── 상태 ── */
    const state = {
        keyword: '',
        keywordType: 'ALL',
        categoryCode: '',
        nation: '',
        priceMin: null,
        priceMax: null,
        moq: null,
        sort: 'recommend',
        page: 0,
        size: 20,
        view: 'grid',
        isFilterOpen: false,
    };

    /* ── CSRF ── */
    var csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    var csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    /* ── 찜 모달 상태 ── */
    var pendingWishProductId = null;
    var pendingWishBtn       = null;
    var pendingIsWished      = false;
    var wishFoldersCache     = [];

    const MOQ_PRESETS = [10, 30, 50, 100];

    /* ════════════════════════════════════════
       유틸
       ════════════════════════════════════════ */
    function escapeHtml(value) {
        return String(value)
            .replaceAll('&', '&amp;').replaceAll('<', '&lt;')
            .replaceAll('>', '&gt;').replaceAll('"', '&quot;')
            .replaceAll("'", '&#39;');
    }
    function formatWon(value) { return '₩' + (Number(value) || 0).toLocaleString('ko-KR'); }
    function resolveUploadPath(filePath) {
        const path = String(filePath || '').trim();
        if (!path) return '';
        if (path.startsWith('/upload/')) return path;
        if (path.startsWith('http://') || path.startsWith('https://') || path.startsWith('data:')) return path;
        return path.startsWith('/') ? '/upload' + path : '/upload/' + path;
    }
    function readHiddenValue(id) { const el = document.getElementById(id); return el ? String(el.value || '').trim() : ''; }
    function toPrice(value) {
        const text = String(value || '').trim();
        if (!text) return null;
        const num = Number(text);
        return (Number.isFinite(num) && num >= 0) ? Math.floor(num) : null;
    }
    function toMoq(value) {
        const text = String(value || '').trim();
        if (!text) return null;
        const num = Number(text);
        return (Number.isFinite(num) && num >= 1) ? Math.floor(num) : null;
    }
    function toMoqPreset(value) {
        const moq = toMoq(value);
        return moq !== null && MOQ_PRESETS.includes(moq) ? moq : null;
    }
    function normalizeWishMessage(message) {
        return String(message || '')
            .replaceAll('찜', '관심상품')
            .replaceAll('폴더', '그룹');
    }
    function getSelectedCategoryLabel() {
        var checked = document.querySelector('#categoryFilter input[name="category"]:checked');
        if (!checked || !checked.value) return '';
        var dataName = String(checked.dataset.name || '').trim();
        if (dataName) return dataName;
        var label = checked.closest('label');
        if (!label) return '';
        var text = Array.from(label.childNodes)
            .filter(function (node) { return node.nodeType === Node.TEXT_NODE; })
            .map(function (node) { return String(node.textContent || '').trim(); })
            .join(' ')
            .trim();
        return text;
    }
    function showPriceRangeError(show) {
        var errorEl = document.getElementById('priceRangeError');
        if (!errorEl) return;
        errorEl.style.display = show ? 'block' : 'none';
    }
    function isInvalidPriceRange(min, max) {
        return min !== null && max !== null && max < min;
    }

    /* ════════════════════════════════════════
       API 통신
       ════════════════════════════════════════ */
    function buildQueryString() {
        const params = new URLSearchParams();
        if (state.keyword)              params.set('keyword',      state.keyword);
        if (state.keywordType)          params.set('keywordType',  state.keywordType);
        if (state.categoryCode)         params.set('categoryCode', state.categoryCode);
        if (state.nation)               params.set('nation',       state.nation);
        if (state.priceMin !== null)    params.set('priceMin',     String(state.priceMin));
        if (state.priceMax !== null)    params.set('priceMax',     String(state.priceMax));
        if (state.moq !== null)         params.set('moq',          String(state.moq));
        if (state.sort)                 params.set('sort',         state.sort);
        params.set('page', String(state.page));
        params.set('size', String(state.size));
        return params.toString();
    }
    function syncProductListUrl() {
        if (!window.history || typeof window.history.replaceState !== 'function') return;
        const query = buildQueryString();
        const nextUrl = '/products' + (query ? ('?' + query) : '');
        window.history.replaceState(null, '', nextUrl);
    }
    function scrollToTopLikeQuick() {
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }

    async function fetchProducts(page) {
        state.page = page;
        try {
            const response = await fetch('/api/products/filter?' + buildQueryString(), {
                headers: { Accept: 'application/json' },
            });
            if (!response.ok) throw new Error('요청 실패: ' + response.status);
            const data = await response.json();
            renderProducts(data.content);
            renderPagination(data);
            renderCount(data.totalElements);
            renderActiveFilters();
            syncProductListUrl();
        } catch (error) {
            console.error(error);
        }
    }

    /* ════════════════════════════════════════
       찜 폴더 모달
       ════════════════════════════════════════ */
    function loadWishFolders(openModal) {
        return fetch('/api/wishlists/folders', {
            headers: { Accept: 'application/json' }
        })
            .then(function (res) {
                if (res.status === 401 || res.status === 403) {
                    showToast('로그인이 필요합니다');
                    throw new Error('인증');
                }
                if (!res.ok) throw new Error('요청 실패');
                return res.json();
            })
            .then(function (folders) {
                renderFolderModal(folders);

                if (openModal) {
                    var modal = document.getElementById('wishFolderModal');
                    if (modal) modal.classList.add('is-open');
                }

                return folders;
            });
    }

    function openFolderModal(productId, wishBtn, isWished) {
        pendingWishProductId = productId;
        pendingWishBtn = wishBtn;
        pendingIsWished = isWished;
        wishFoldersCache = [];

        loadWishFoldersWithToast(true)
            .catch(function (err) {
                if (err.message !== '인증') showToast('그룹을 불러오지 못했습니다');
            });
    }

    function renderFolderModal(folders) {
        var list = document.getElementById('wishFolderList');
        if (!list) return;
        wishFoldersCache = Array.isArray(folders) ? folders : [];

        var modalTitle = document.getElementById('wishModalTitle');
        if (modalTitle) modalTitle.textContent = pendingIsWished ? '관심상품 해제할 그룹 선택' : '관심상품 그룹 선택';

        list.innerHTML = wishFoldersCache.map(function (f) {
            return '<button type="button" class="wish-folder-item" data-folder-id="' + f.folderId + '">' +
                '<i class="fas fa-folder' + (f.defaultFolder ? '-open' : '') + '"></i>' +
                '<span>' + escapeHtml(f.folderName) + '</span>' +
                (f.defaultFolder ? '<span class="wish-folder-default">기본</span>' : '') +
                '</button>';
        }).join('');

        list.querySelectorAll('.wish-folder-item').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var folderId = btn.dataset.folderId;
                closeFolderModal();
                sendWishRequestWithToast(pendingWishProductId, folderId, pendingWishBtn, pendingIsWished);
            });
        });

    }

    function closeFolderModal() {
        var modal = document.getElementById('wishFolderModal');
        if (modal) modal.classList.remove('is-open');
        wishFoldersCache = [];
        resetFolderCreateUI();
    }

    function resetFolderCreateUI() {
        var input      = document.getElementById('wishFolderNameInput');
        var createArea = document.getElementById('wishFolderCreate');
        var newBtn     = document.getElementById('wishFolderNewBtn');
        if (input)      input.value = '';
        if (createArea) createArea.style.display = 'none';
        if (newBtn)     newBtn.style.display = 'flex';
    }

    function submitNewFolder() {
        var input = document.getElementById('wishFolderNameInput');
        var folderName = input ? input.value.trim() : '';

        if (!folderName) {
            showToast('그룹 이름을 입력해주세요');
            return;
        }

        fetch('/api/wishlists/folders', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Accept': 'application/json',
                [csrfHeader]: csrfToken
            },
            body: JSON.stringify({ folderName: folderName })
        })
            .then(async function (res) {
                if (res.status === 401 || res.status === 403) {
                    showToast('로그인이 필요합니다');
                    throw new Error('인증');
                }

                var data = {};
                try {
                    data = await res.json();
                } catch (e) {
                    data = {};
                }

                if (!res.ok) {
                    throw new Error(data.message || '그룹 생성에 실패했습니다');
                }

                return data;
            })
            .then(function (data) {
                showToast(normalizeWishMessage(data.message || '그룹이 생성되었습니다.'));
                resetFolderCreateUI();

                return loadWishFolders(false);
            })
            .then(function () {
                var input = document.getElementById('wishFolderNameInput');
                if (input) input.value = '';
            })
            .catch(function (err) {
                if (err.message !== '인증') {
                    showToast(normalizeWishMessage(err.message || '그룹 생성에 실패했습니다'));
                }
            });
    }

    function sendWishRequest(productId, folderId, wishBtn, isWished) {
        var url = '/api/wishlists/products/' + productId;
        if (folderId != null) url += '?folderId=' + folderId;

        fetch(url, { method: isWished ? 'DELETE' : 'POST', headers: { [csrfHeader]: csrfToken } })
            .then(function (res) {
                if (res.status === 401 || res.status === 403) { showToast('로그인이 필요합니다'); throw new Error('인증'); }
                if (!res.ok) throw new Error('요청 실패');
                return res.json();
            })
            .then(function (data) {
                wishBtn.classList.toggle('is-active', data.wished);
                var icon = wishBtn.querySelector('i');
                icon.classList.toggle('fas', data.wished);
                icon.classList.toggle('far', !data.wished);
                showToast(normalizeWishMessage(data.message));
            })
            .catch(function (err) { if (err.message !== '인증') showToast('오류가 발생했습니다'); });
    }

    /* ════════════════════════════════════════
       렌더링
       ════════════════════════════════════════ */
    function loadWishFoldersWithToast(openModal) {
        return fetch('/api/wishlists/folders', {
            headers: { Accept: 'application/json' }
        })
            .then(function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.', 'warning');
                    throw createHandledError('AUTH_REQUIRED');
                }
                if (!response.ok) {
                    showToast('그룹을 불러오지 못했습니다.', 'error');
                    throw createHandledError('FAILED_TO_LOAD_FOLDERS');
                }
                return response.json();
            })
            .then(function (folders) {
                renderFolderModal(folders);

                if (openModal) {
                    var modal = document.getElementById('wishFolderModal');
                    if (modal) modal.classList.add('is-open');
                }

                return folders;
            });
    }

    function openFolderModalWithToast(productId, wishBtn, isWished) {
        pendingWishProductId = productId;
        pendingWishBtn = wishBtn;
        pendingIsWished = isWished;
        wishFoldersCache = [];

        loadWishFoldersWithToast(true).catch(function (error) {
            if (!error.handled) {
                showToast('그룹을 불러오지 못했습니다.', 'error');
            }
        });
    }

    function submitNewFolderWithToast() {
        var input = document.getElementById('wishFolderNameInput');
        var folderName = input ? input.value.trim() : '';

        if (!folderName) {
            showToast('그룹 이름을 입력해 주세요.', 'warning');
            return;
        }

        fetch('/api/wishlists/folders', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Accept': 'application/json',
                [csrfHeader]: csrfToken
            },
            body: JSON.stringify({ folderName: folderName })
        })
            .then(function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.', 'warning');
                    throw createHandledError('AUTH_REQUIRED');
                }

                return parseJsonResponse(response).then(function (data) {
                    var toastType = getToastTypeFromPayload(data, response.ok ? 'success' : 'error');
                    if (!response.ok || toastType === 'error') {
                        showToast(
                            normalizeWishMessage(data.message || '그룹 생성에 실패했습니다.'),
                            toastType
                        );
                        throw createHandledError('CREATE_FOLDER_FAILED');
                    }
                    return data;
                });
            })
            .then(function (data) {
                showToast(
                    normalizeWishMessage(data.message || '그룹이 생성되었습니다.'),
                    getToastTypeFromPayload(data, 'success')
                );
                resetFolderCreateUI();
                return loadWishFoldersWithToast(false);
            })
            .then(function () {
                var input = document.getElementById('wishFolderNameInput');
                if (input) input.value = '';
            })
            .catch(function (error) {
                if (!error.handled) {
                    showToast(normalizeWishMessage(error.message || '그룹 생성에 실패했습니다.'), 'error');
                }
            });
    }

    function sendWishRequestWithToast(productId, folderId, wishBtn, isWished) {
        var url = '/api/wishlists/products/' + productId;
        if (folderId != null) url += '?folderId=' + folderId;

        fetch(url, {
            method: isWished ? 'DELETE' : 'POST',
            headers: { [csrfHeader]: csrfToken }
        })
            .then(function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.', 'warning');
                    throw createHandledError('AUTH_REQUIRED');
                }

                return parseJsonResponse(response).then(function (data) {
                    var toastType = getToastTypeFromPayload(data, response.ok ? 'success' : 'error');
                    if (!response.ok || toastType === 'error') {
                        showToast(
                            normalizeWishMessage(data.message || '요청 처리 중 오류가 발생했습니다.'),
                            toastType
                        );
                        throw createHandledError('WISH_REQUEST_FAILED');
                    }
                    return data;
                });
            })
            .then(function (data) {
                wishBtn.classList.toggle('is-active', data.wished);
                var icon = wishBtn.querySelector('i');
                if (icon) {
                    icon.classList.toggle('fas', data.wished);
                    icon.classList.toggle('far', !data.wished);
                }
                showToast(
                    normalizeWishMessage(data.message || '처리가 완료되었습니다.'),
                    getToastTypeFromPayload(data, 'success')
                );
            })
            .catch(function (error) {
                if (!error.handled) {
                    showToast('요청 처리 중 오류가 발생했습니다.', 'error');
                }
            });
    }

    function renderCount(totalElements) {
        const formatted = (Number(totalElements) || 0).toLocaleString('ko-KR');
        const countEl   = document.getElementById('productCount');
        const toolbarEl = document.getElementById('toolbarCount');
        if (countEl)   countEl.textContent   = formatted;
        if (toolbarEl) toolbarEl.textContent = formatted;
    }

    function renderProducts(products) {
        const grid = document.getElementById('productGrid');
        if (!grid) return;

        if (!Array.isArray(products) || products.length === 0) {
            grid.innerHTML =
                '<div class="pl-empty" role="status">' +
                '<i class="fas fa-box-open pl-empty__icon" aria-hidden="true"></i>' +
                '<p class="pl-empty__title">검색 결과가 없습니다</p>' +
                '<p class="pl-empty__desc">필터 조건을 변경하거나 다른 키워드로 검색해 보세요.</p>' +
                '</div>';
            return;
        }

        grid.innerHTML = products.map(function (product) {
            const hasDiscount  = product.discountRate != null && product.discountRate > 0;
            const displayPrice = hasDiscount ? product.finalPrice : product.price;
            const priceLabel   = hasDiscount ? '회원할인가 ' + product.discountRate + '%' : '판매가';
            const originalHtml = hasDiscount
                ? '<del class="pl-card__price-original">' + formatWon(product.price) + '</del>'
                : '';
            const mainImgSrc   = resolveUploadPath(product.mainImg);
            const thumbHtml    = mainImgSrc
                ? '<img src="' + escapeHtml(mainImgSrc) + '" alt="' + escapeHtml(product.name || '') + '" style="width:100%;height:100%;object-fit:cover;display:block;" loading="lazy">'
                : '<i class="fas fa-box-open" aria-hidden="true"></i>';

            /* 찜 버튼 — 이미지 영역 우상단 */
            const wishHtml =
                '<button type="button" class="pl-card__wish-btn' + (product.wished ? ' is-active' : '') + '"' +
                ' aria-label="관심 상품 등록">' +
                '<i class="' + (product.wished ? 'fas' : 'far') + ' fa-heart" aria-hidden="true"></i>' +
                '</button>';

            return (
                '<article class="pl-card" data-id="' + escapeHtml(String(product.id || '')) + '">' +
                /* 이미지 영역 (65%) + 찜버튼 */
                '<a href="/products/' + (product.id || '') + '" class="pl-card__img-wrap" tabindex="-1" aria-hidden="true">' +
                '<div class="pl-card__thumb">' + thumbHtml + '</div>' +
                wishHtml +
                '</a>' +
                /* 정보 영역 (35%) */
                '<div class="pl-card__body">' +
                '<span class="pl-card__cat">' + escapeHtml(product.categoryName || '미분류') + '</span>' +
                '<h3 class="pl-card__name"><a href="/products/' + (product.id || '') + '">' + escapeHtml(product.name || '') + '</a></h3>' +
                '<div class="pl-card__price-row">' +
                '<span class="pl-card__price-label">' + escapeHtml(priceLabel) + '</span>' +
                '<strong class="pl-card__price">' + formatWon(displayPrice) + '</strong>' +
                originalHtml +
                '</div>' +
                '</div>' +
                '</article>'
            );
        }).join('');
    }

    function renderPagination(pageData) {
        const nav        = document.getElementById('productPagination');
        if (!nav) return;
        const current    = Number(pageData.number)     || 0;
        const totalPages = Number(pageData.totalPages) || 0;
        const isFirst    = Boolean(pageData.first);
        const isLast     = Boolean(pageData.last);

        if (totalPages <= 1) { nav.innerHTML = ''; return; }

        const start = Math.floor(current / 5) * 5;
        const end   = Math.min(start + 4, totalPages - 1);
        const pageButtons = [];
        for (let i = start; i <= end; i++) {
            pageButtons.push(
                '<button type="button" class="pl-page-btn' + (i === current ? ' is-active' : '') + '"' +
                ' data-page="' + i + '"' + (i === current ? ' aria-current="page"' : '') + '>' + (i + 1) + '</button>'
            );
        }

        nav.innerHTML =
            '<button type="button" class="pl-page-btn" data-page="' + (current - 1) + '" aria-label="이전 페이지"' + (isFirst ? ' disabled' : '') + '>' +
            '<i class="fas fa-chevron-left" aria-hidden="true"></i></button>' +
            '<div class="pl-pagination__pages">' + pageButtons.join('') + '</div>' +
            '<button type="button" class="pl-page-btn" data-page="' + (current + 1) + '" aria-label="다음 페이지"' + (isLast ? ' disabled' : '') + '>' +
            '<i class="fas fa-chevron-right" aria-hidden="true"></i></button>';
    }

    function renderActiveFilters() {
        const container = document.getElementById('activeFilters');
        if (!container) return;
        const tags = [];
        if (state.categoryCode) {
            var categoryLabel = getSelectedCategoryLabel();
            if (categoryLabel) tags.push({ key: 'category', label: categoryLabel });
        }
        if (state.nation) {
            tags.push({ key: 'nation', label: '수입상품' });
        }
        if (state.priceMin !== null || state.priceMax !== null) {
            const min = state.priceMin != null ? state.priceMin.toLocaleString('ko-KR') : '0';
            const max = state.priceMax != null ? state.priceMax.toLocaleString('ko-KR') : '';
            tags.push({ key: 'price', label: min + '원 ~ ' + max + '원' });
        }
        if (state.moq !== null) {
            tags.push({ key: 'moq', label: '최소 주문 수량 ' + state.moq.toLocaleString('ko-KR') + '개 이하' });
        }
        container.innerHTML = tags.map(function (tag) {
            return '<span class="pl-filter-tag" role="listitem">' + escapeHtml(tag.label) +
                '<button type="button" aria-label="' + escapeHtml(tag.label) + ' 필터 제거" data-remove-filter="' + escapeHtml(tag.key) + '">' +
                '<i class="fas fa-times" aria-hidden="true"></i></button></span>';
        }).join('');
        container.querySelectorAll('button[data-remove-filter]').forEach(function (btn) {
            btn.addEventListener('click', function () { removeFilter(btn.dataset.removeFilter); });
        });
    }

    function renderViewToggle() {
        const grid = document.getElementById('productGrid');
        if (grid) grid.dataset.view = state.view;
        document.querySelectorAll('.pl-view-btn').forEach(function (btn) {
            var isActive = btn.dataset.view === state.view;
            btn.classList.toggle('is-active', isActive);
            btn.setAttribute('aria-pressed', String(isActive));
        });
    }

    /* ════════════════════════════════════════
       필터 조작
       ════════════════════════════════════════ */
    function removeFilter(key) {
        if (key === 'category') {
            state.categoryCode = '';
            var radio = document.querySelector('#categoryFilter input[value=""]');
            if (radio) radio.checked = true;
        }
        if (key === 'price') {
            state.priceMin = null; state.priceMax = null;
            var minInput = document.getElementById('priceMin');
            var maxInput = document.getElementById('priceMax');
            if (minInput) minInput.value = '';
            if (maxInput) maxInput.value = '';
            showPriceRangeError(false);
            syncPriceButtons();
        }
        if (key === 'moq') {
            state.moq = null;
            syncMoqRadios();
        }
        if (key === 'nation') {
            state.nation = '';
            syncImportedCheckbox();
        }
        fetchProducts(0);
    }

    function resetFilters() {
        state.categoryCode = ''; state.nation = ''; state.priceMin = null; state.priceMax = null; state.moq = null;
        state.sort = 'recommend'; state.page = 0;
        document.querySelectorAll('#categoryFilter input[name="category"]').forEach(function (r) { r.checked = r.value === ''; });
        var minInput = document.getElementById('priceMin'); var maxInput = document.getElementById('priceMax');
        if (minInput) minInput.value = ''; if (maxInput) maxInput.value = '';
        showPriceRangeError(false);
        var sortSelect = document.getElementById('sortSelect'); if (sortSelect) sortSelect.value = 'recommend';
        syncPriceButtons(); syncMoqRadios(); syncImportedCheckbox(); fetchProducts(0);
    }

    function syncPriceButtons() {
        document.querySelectorAll('.pl-filter__price-btn').forEach(function (btn) {
            var min = Number(btn.dataset.min) || 0; var max = Number(btn.dataset.max) || 0;
            btn.classList.toggle('is-active', min === (state.priceMin || 0) && max === (state.priceMax || 0));
        });
    }

    function setActiveCategoryRadio() {
        document.querySelectorAll('#categoryFilter input[name="category"]').forEach(function (r) { r.checked = r.value === state.categoryCode; });
    }
    function syncMoqRadios() {
        var radios = document.querySelectorAll('#moqFilter input[name="moqPreset"]');
        var matched = false;
        radios.forEach(function (radio) {
            var radioValue = toMoqPreset(radio.value);
            var isChecked = (state.moq === null && radio.value === '') || (state.moq !== null && radioValue === state.moq);
            radio.checked = isChecked;
            if (isChecked) matched = true;
        });
        if (!matched && state.moq !== null) {
            radios.forEach(function (radio) { radio.checked = false; });
        }
    }
    function syncImportedCheckbox() {
        var checkbox = document.getElementById('importedOnly');
        if (!checkbox) return;
        checkbox.checked = Boolean(state.nation);
    }

    /* ════════════════════════════════════════
       모바일 필터
       ════════════════════════════════════════ */
    function openFilter() {
        var filter = document.querySelector('.pl-filter');
        var overlay = document.getElementById('filterOverlay');
        if (!filter || !overlay) return;
        state.isFilterOpen = true;
        filter.classList.add('is-open'); overlay.classList.add('is-visible');
        overlay.setAttribute('aria-hidden', 'false');
    }
    function closeFilter() {
        var filter = document.querySelector('.pl-filter');
        var overlay = document.getElementById('filterOverlay');
        if (!filter || !overlay) return;
        state.isFilterOpen = false;
        filter.classList.remove('is-open'); overlay.classList.remove('is-visible');
        overlay.setAttribute('aria-hidden', 'true');
    }

    function restoreHeaderSearch() {
        var searchInput = document.querySelector('.gh__search-input');
        var searchType  = document.querySelector('.gh__search-select');
        if (state.keyword && searchInput) searchInput.value = state.keyword;
        if (searchType) searchType.value = state.keywordType || 'ALL';
    }

    /* ════════════════════════════════════════
       토스트
       ════════════════════════════════════════ */
    var toastTimer = null;

    function resolveToastType(type) {
        return type === 'error' || type === 'warning' ? type : 'success';
    }

    function getToastTypeFromPayload(payload, fallbackType) {
        if (payload && typeof payload.success === 'boolean') {
            return payload.success ? 'success' : 'error';
        }
        if (payload && typeof payload.wished === 'boolean') {
            return 'success';
        }
        return resolveToastType(fallbackType);
    }

    function createHandledError(code) {
        var error = new Error(code || 'HANDLED_ERROR');
        error.handled = true;
        return error;
    }

    function parseJsonResponse(response) {
        return response.text().then(function (text) {
            if (!text) return {};
            try {
                return JSON.parse(text);
            } catch (error) {
                return {};
            }
        });
    }

    function showToast(message, type) {
        var toast = document.getElementById('cartToast');
        if (!toast) return;

        var msgEl = toast.querySelector('.pl-toast__msg');
        var iconEl = toast.querySelector('i');
        var toastType = resolveToastType(type);

        if (msgEl) msgEl.textContent = message;
        if (iconEl) {
            iconEl.classList.remove('fa-check-circle', 'fa-times-circle', 'fa-exclamation-circle');
            iconEl.classList.add(
                toastType === 'error'
                    ? 'fa-times-circle'
                    : (toastType === 'warning' ? 'fa-exclamation-circle' : 'fa-check-circle')
            );
        }

        toast.classList.remove('is-success', 'is-error', 'is-warning');
        toast.classList.add('is-' + toastType);
        toast.dataset.state = toastType;
        toast.classList.add('is-visible');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(function () { toast.classList.remove('is-visible'); }, 3000);
    }

    /* ════════════════════════════════════════
       이벤트 바인딩
       ════════════════════════════════════════ */
    function bindEvents() {
        /* 카테고리 필터 */
        document.querySelectorAll('#categoryFilter input[name="category"]').forEach(function (radio) {
            radio.addEventListener('change', function () { state.categoryCode = radio.value; fetchProducts(0); });
        });
        var importedOnly = document.getElementById('importedOnly');
        if (importedOnly) {
            importedOnly.addEventListener('change', function () {
                state.nation = importedOnly.checked ? (importedOnly.value || 'IMPORTED') : '';
                fetchProducts(0);
            });
        }

        /* 찜 버튼 — productGrid 이벤트 위임
           찜버튼이 <a> 안에 있으므로 a 클릭 전파를 차단하고 처리 */
        var productGrid = document.getElementById('productGrid');
        if (productGrid) {
            productGrid.addEventListener('click', function (event) {
                var wishBtn = event.target.closest('.pl-card__wish-btn');
                if (!wishBtn) return;

                /* a 태그 페이지 이동만 차단 (버블링은 유지해야 위임 핸들러가 동작) */
                event.preventDefault();

                var card      = wishBtn.closest('.pl-card');
                var productId = card ? card.dataset.id : null;
                if (!productId) return;

                var isWished = wishBtn.classList.contains('is-active');

                if (isWished) {
                    sendWishRequestWithToast(productId, null, wishBtn, true);
                } else {
                    openFolderModalWithToast(productId, wishBtn, false);
                }
            });
        }

        /* 찜 모달 닫기 */
        var wishModalCloseBtn = document.getElementById('wishModalCloseBtn');
        if (wishModalCloseBtn) wishModalCloseBtn.addEventListener('click', closeFolderModal);
        var wishFolderModal = document.getElementById('wishFolderModal');
        if (wishFolderModal) {
            document.addEventListener('click', function (event) {
                if (!wishFolderModal.classList.contains('is-open')) return;
                if (event.target.closest('.wish-modal__dialog')) return;
                closeFolderModal();
            });
        }

        /* 새 폴더 만들기 */
        var wishFolderNewBtn = document.getElementById('wishFolderNewBtn');
        if (wishFolderNewBtn) {
            wishFolderNewBtn.addEventListener('click', function () {
                document.getElementById('wishFolderCreate').style.display = 'flex';
                document.getElementById('wishFolderNewBtn').style.display = 'none';
                document.getElementById('wishFolderNameInput').focus();
            });
        }
        var wishFolderCreateCancel = document.getElementById('wishFolderCreateCancel');
        if (wishFolderCreateCancel) wishFolderCreateCancel.addEventListener('click', resetFolderCreateUI);

        var wishFolderCreateConfirm = document.getElementById('wishFolderCreateConfirm');
        if (wishFolderCreateConfirm) wishFolderCreateConfirm.addEventListener('click', function (e) { e.stopPropagation(); e.preventDefault(); submitNewFolderWithToast(); });

        var wishFolderNameInput = document.getElementById('wishFolderNameInput');
        if (wishFolderNameInput) {
            wishFolderNameInput.addEventListener('keydown', function (e) {
                if (e.key === 'Enter') submitNewFolderWithToast();
                if (e.key === 'Escape') resetFolderCreateUI();
            });
        }

        /* ESC */
        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') { closeFolderModal(); if (state.isFilterOpen) closeFilter(); }
        });

        /* 정렬 */
        var sortSelect = document.getElementById('sortSelect');
        if (sortSelect) sortSelect.addEventListener('change', function () { state.sort = sortSelect.value || 'recommend'; fetchProducts(0); });

        /* 최소 주문 수량 프리셋 라디오 */
        document.querySelectorAll('#moqFilter input[name="moqPreset"]').forEach(function (radio) {
            radio.addEventListener('change', function () {
                state.moq = toMoqPreset(radio.value);
                fetchProducts(0);
            });
        });

        /* 가격 범위 버튼 */
        document.querySelectorAll('.pl-filter__price-btn').forEach(function (btn) {
            btn.addEventListener('click', function () {
                document.querySelectorAll('.pl-filter__price-btn').forEach(function (b) { b.classList.remove('is-active'); });
                btn.classList.add('is-active');
                state.priceMin = Number(btn.dataset.min) || null;
                state.priceMax = Number(btn.dataset.max) || null;
                if (state.priceMin === 0 && state.priceMax === 0) { state.priceMin = null; state.priceMax = null; }
                showPriceRangeError(false);
                var minInput = document.getElementById('priceMin'); var maxInput = document.getElementById('priceMax');
                if (minInput) minInput.value = state.priceMin != null ? state.priceMin : '';
                if (maxInput) maxInput.value = state.priceMax != null ? state.priceMax : '';
                fetchProducts(0);
            });
        });

        /* 가격 직접 입력 */
        var priceMinInput = document.getElementById('priceMin');
        var priceMaxInput = document.getElementById('priceMax');
        function applyPriceInputs() {
            var nextMin = toPrice(priceMinInput ? priceMinInput.value : '');
            var nextMax = toPrice(priceMaxInput ? priceMaxInput.value : '');
            if (isInvalidPriceRange(nextMin, nextMax)) {
                showPriceRangeError(true);
                return;
            }
            showPriceRangeError(false);
            state.priceMin = nextMin;
            state.priceMax = nextMax;
            syncPriceButtons(); fetchProducts(0);
        }
        function syncPriceRangeError() {
            var nextMin = toPrice(priceMinInput ? priceMinInput.value : '');
            var nextMax = toPrice(priceMaxInput ? priceMaxInput.value : '');
            showPriceRangeError(isInvalidPriceRange(nextMin, nextMax));
        }
        if (priceMinInput) priceMinInput.addEventListener('keydown', function (e) { if (e.key === 'Enter') applyPriceInputs(); });
        if (priceMaxInput) priceMaxInput.addEventListener('keydown', function (e) { if (e.key === 'Enter') applyPriceInputs(); });
        if (priceMinInput) priceMinInput.addEventListener('input', syncPriceRangeError);
        if (priceMaxInput) priceMaxInput.addEventListener('input', syncPriceRangeError);
        var priceApplyBtn = document.getElementById('priceApplyBtn');
        if (priceApplyBtn) priceApplyBtn.addEventListener('click', applyPriceInputs);

        /* 초기화 */
        var resetBtn = document.getElementById('filterResetBtn');
        if (resetBtn) resetBtn.addEventListener('click', resetFilters);

        /* 페이지네이션 */
        var pagination = document.getElementById('productPagination');
        if (pagination) {
            pagination.addEventListener('click', function (event) {
                var button = event.target.closest('button[data-page]');
                if (!button || button.disabled) return;
                var page = Number(button.dataset.page);
                if (!Number.isFinite(page) || page < 0) return;
                fetchProducts(page);
                scrollToTopLikeQuick();
            });
        }

        /* 뷰 전환 */
        document.querySelectorAll('.pl-view-btn').forEach(function (btn) {
            btn.addEventListener('click', function () { state.view = btn.dataset.view; renderViewToggle(); });
        });

        /* 모바일 필터 */
        bindFilterMobile();

        var filterApplyBtn = document.getElementById('filterApplyBtn');
        if (filterApplyBtn) filterApplyBtn.addEventListener('click', closeFilter);

        var overlay = document.getElementById('filterOverlay');
        if (overlay) overlay.addEventListener('click', closeFilter);
    }

    function bindFilterMobile() {
        var toolbar = document.querySelector('.pl-toolbar__left');
        if (!toolbar || document.getElementById('filterToggleBtn')) return;
        var toggleBtn = document.createElement('button');
        toggleBtn.id = 'filterToggleBtn'; toggleBtn.type = 'button'; toggleBtn.className = 'btn-ghost';
        toggleBtn.style.cssText = 'display:none; gap:6px; align-items:center;';
        toggleBtn.innerHTML = '<i class="fas fa-sliders-h" aria-hidden="true"></i> 필터';
        toggleBtn.setAttribute('aria-expanded', 'false');
        toolbar.prepend(toggleBtn);
        var mq = window.matchMedia('(max-width: 768px)');
        function applyMq(e) { toggleBtn.style.display = e.matches ? 'inline-flex' : 'none'; }
        mq.addEventListener('change', applyMq); applyMq(mq);
        toggleBtn.addEventListener('click', openFilter);
    }

    /* ════════════════════════════════════════
       초기화
       ════════════════════════════════════════ */
    function initState() {
        var urlParams = new URLSearchParams(window.location.search);
        state.keyword      = readHiddenValue('hiddenKeyword');
        state.keywordType  = readHiddenValue('hiddenKeywordType') || 'ALL';
        state.categoryCode = readHiddenValue('hiddenCategoryCode');
        state.nation       = readHiddenValue('hiddenNation');
        state.moq          = toMoqPreset(readHiddenValue('hiddenMoq'));
        state.sort         = readHiddenValue('hiddenSort') || 'recommend';
        state.size         = Number(readHiddenValue('hiddenPageSize')) || 20;
        state.page         = Number(urlParams.get('page')) || 0;
        state.priceMin     = toPrice(document.getElementById('priceMin')?.value);
        state.priceMax     = toPrice(document.getElementById('priceMax')?.value);
    }

    function syncUI() {
        var sortSelect = document.getElementById('sortSelect');
        if (sortSelect) sortSelect.value = state.sort;
        showPriceRangeError(isInvalidPriceRange(state.priceMin, state.priceMax));
        setActiveCategoryRadio(); syncPriceButtons(); syncMoqRadios(); syncImportedCheckbox(); renderActiveFilters(); renderViewToggle();
    }

    function init() { initState(); syncUI(); restoreHeaderSearch(); bindEvents(); }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init, { once: true });
    } else {
        init();
    }
})();
