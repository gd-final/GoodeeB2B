document.addEventListener('DOMContentLoaded', function () {
    var pageRoot = document.querySelector('.product-popular-best-page');
    if (!pageRoot) return;

    var csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';
    var csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || '';
    var grid = pageRoot.querySelector('[data-role="product-grid"]');
    var toastTimer = null;
    var pendingWishProductId = null;
    var pendingWishBtn = null;
    var pendingIsWished = false;
    var wishFoldersCache = [];

    if (!grid) return;

    function escapeHtml(value) {
        return String(value || '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function normalizeWishMessage(message) {
        return String(message || '')
            .replaceAll('찜', '관심상품')
            .replaceAll('폴더', '그룹');
    }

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
        toastTimer = setTimeout(function () {
            toast.classList.remove('is-visible');
        }, 3000);
    }

    function withCsrf(headers) {
        var nextHeaders = headers || {};
        if (csrfHeader && csrfToken) {
            nextHeaders[csrfHeader] = csrfToken;
        }
        return nextHeaders;
    }

    function renderFolderModal(folders) {
        var list = document.getElementById('wishFolderList');
        if (!list) return;

        wishFoldersCache = Array.isArray(folders) ? folders : [];

        var modalTitle = document.getElementById('wishModalTitle');
        if (modalTitle) {
            modalTitle.textContent = pendingIsWished ? '관심상품 해제할 그룹 선택' : '관심상품 그룹 선택';
        }

        list.innerHTML = wishFoldersCache.map(function (folder) {
            return '<button type="button" class="wish-folder-item" data-folder-id="' + folder.folderId + '">' +
                '<i class="fas fa-folder' + (folder.defaultFolder ? '-open' : '') + '"></i>' +
                '<span>' + escapeHtml(folder.folderName) + '</span>' +
                (folder.defaultFolder ? '<span class="wish-folder-default">기본</span>' : '') +
                '</button>';
        }).join('');

        list.querySelectorAll('.wish-folder-item').forEach(function (button) {
            button.addEventListener('click', function () {
                var folderId = button.dataset.folderId;
                closeFolderModal();
                sendWishRequestWithToast(pendingWishProductId, folderId, pendingWishBtn, pendingIsWished);
            });
        });
    }

    function resetFolderCreateUI() {
        var input = document.getElementById('wishFolderNameInput');
        var createArea = document.getElementById('wishFolderCreate');
        var newButton = document.getElementById('wishFolderNewBtn');

        if (input) input.value = '';
        if (createArea) createArea.style.display = 'none';
        if (newButton) newButton.style.display = 'flex';
    }

    function closeFolderModal() {
        var modal = document.getElementById('wishFolderModal');
        if (modal) modal.classList.remove('is-open');
        wishFoldersCache = [];
        resetFolderCreateUI();
    }

    function loadWishFolders(openModal) {
        return fetch('/api/wishlists/folders', {
            headers: { Accept: 'application/json' }
        })
            .then(function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.');
                    throw new Error('AUTH_REQUIRED');
                }
                if (!response.ok) {
                    throw new Error('FAILED_TO_LOAD_FOLDERS');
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

    function openFolderModal(productId, wishBtn, isWished) {
        pendingWishProductId = productId;
        pendingWishBtn = wishBtn;
        pendingIsWished = isWished;
        wishFoldersCache = [];

        loadWishFoldersWithToast(true).catch(function (error) {
            if (!error.handled && error.message !== 'AUTH_REQUIRED') {
                showToast('그룹을 불러오지 못했습니다.');
            }
        });
    }

    function submitNewFolder() {
        var input = document.getElementById('wishFolderNameInput');
        var folderName = input ? input.value.trim() : '';

        if (!folderName) {
            showToast('그룹 이름을 입력해 주세요');
            return;
        }

        fetch('/api/wishlists/folders', {
            method: 'POST',
            headers: withCsrf({
                'Content-Type': 'application/json',
                'Accept': 'application/json'
            }),
            body: JSON.stringify({ folderName: folderName })
        })
            .then(async function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.');
                    throw new Error('AUTH_REQUIRED');
                }

                var data = {};
                try {
                    data = await response.json();
                } catch (error) {
                    data = {};
                }

                if (!response.ok) {
                    throw new Error(data.message || '그룹 생성에 실패했습니다');
                }

                return data;
            })
            .then(function (data) {
                showToast(normalizeWishMessage(data.message || '그룹이 생성되었습니다.'));
                resetFolderCreateUI();
                return loadWishFolders(false);
            })
            .catch(function (error) {
                if (error.message !== 'AUTH_REQUIRED') {
                    showToast(normalizeWishMessage(error.message || '그룹 생성에 실패했습니다'));
                }
            });
    }

    function sendWishRequest(productId, folderId, wishBtn, isWished) {
        var url = '/api/wishlists/products/' + productId;
        if (folderId != null) {
            url += '?folderId=' + folderId;
        }

        fetch(url, {
            method: isWished ? 'DELETE' : 'POST',
            headers: withCsrf({})
        })
            .then(function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.');
                    throw new Error('AUTH_REQUIRED');
                }
                if (!response.ok) {
                    throw new Error('WISH_REQUEST_FAILED');
                }
                return response.json();
            })
            .then(function (data) {
                wishBtn.classList.toggle('is-active', data.wished);
                var icon = wishBtn.querySelector('i');
                if (icon) {
                    icon.classList.toggle('fas', data.wished);
                    icon.classList.toggle('far', !data.wished);
                }
                showToast(normalizeWishMessage(data.message));
            })
            .catch(function (error) {
                if (error.message !== 'AUTH_REQUIRED') {
                    showToast('오류가 발생했습니다');
                }
            });
    }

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

    function submitNewFolderWithToast() {
        var input = document.getElementById('wishFolderNameInput');
        var folderName = input ? input.value.trim() : '';

        if (!folderName) {
            showToast('그룹 이름을 입력해 주세요.', 'warning');
            return;
        }

        fetch('/api/wishlists/folders', {
            method: 'POST',
            headers: withCsrf({
                'Content-Type': 'application/json',
                'Accept': 'application/json'
            }),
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
                        showToast(normalizeWishMessage(data.message || '그룹 생성에 실패했습니다.'), toastType);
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
            .catch(function (error) {
                if (!error.handled) {
                    showToast(normalizeWishMessage(error.message || '그룹 생성에 실패했습니다.'), 'error');
                }
            });
    }

    function sendWishRequestWithToast(productId, folderId, wishBtn, isWished) {
        var url = '/api/wishlists/products/' + productId;
        if (folderId != null) {
            url += '?folderId=' + folderId;
        }

        fetch(url, {
            method: isWished ? 'DELETE' : 'POST',
            headers: withCsrf({})
        })
            .then(function (response) {
                if (response.status === 401 || response.status === 403) {
                    showToast('로그인이 필요합니다.', 'warning');
                    throw createHandledError('AUTH_REQUIRED');
                }

                return parseJsonResponse(response).then(function (data) {
                    if (!response.ok) {
                        showToast(
                            normalizeWishMessage(data.message || '요청 처리 중 오류가 발생했습니다.'),
                            getToastTypeFromPayload(data, 'error')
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

    grid.addEventListener('click', function (event) {
        var wishBtn = event.target.closest('.main-product-card__wish-btn');
        if (!wishBtn) return;

        event.preventDefault();
        event.stopPropagation();

        var card = wishBtn.closest('.main-product-card');
        var productId = card ? card.dataset.id : null;
        if (!productId) return;

        var isWished = wishBtn.classList.contains('is-active');
        if (isWished) {
            sendWishRequestWithToast(productId, null, wishBtn, true);
        } else {
            openFolderModal(productId, wishBtn, false);
        }
    });

    var wishModalCloseBtn = document.getElementById('wishModalCloseBtn');
    if (wishModalCloseBtn) {
        wishModalCloseBtn.addEventListener('click', closeFolderModal);
    }

    var wishFolderModal = document.getElementById('wishFolderModal');
    if (wishFolderModal) {
        document.addEventListener('click', function (event) {
            if (!wishFolderModal.classList.contains('is-open')) return;
            if (event.target.closest('.wish-modal__dialog')) return;
            closeFolderModal();
        });
    }

    var wishFolderNewBtn = document.getElementById('wishFolderNewBtn');
    if (wishFolderNewBtn) {
        wishFolderNewBtn.addEventListener('click', function () {
            var createArea = document.getElementById('wishFolderCreate');
            var input = document.getElementById('wishFolderNameInput');
            if (createArea) createArea.style.display = 'flex';
            wishFolderNewBtn.style.display = 'none';
            if (input) input.focus();
        });
    }

    var wishFolderCreateCancel = document.getElementById('wishFolderCreateCancel');
    if (wishFolderCreateCancel) {
        wishFolderCreateCancel.addEventListener('click', resetFolderCreateUI);
    }

    var wishFolderCreateConfirm = document.getElementById('wishFolderCreateConfirm');
    if (wishFolderCreateConfirm) {
        wishFolderCreateConfirm.addEventListener('click', function (event) {
            event.preventDefault();
            event.stopPropagation();
            submitNewFolderWithToast();
        });
    }

    var wishFolderNameInput = document.getElementById('wishFolderNameInput');
    if (wishFolderNameInput) {
        wishFolderNameInput.addEventListener('keydown', function (event) {
            if (event.key === 'Enter') submitNewFolderWithToast();
            if (event.key === 'Escape') resetFolderCreateUI();
        });
    }

    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') {
            closeFolderModal();
        }
    });
});
