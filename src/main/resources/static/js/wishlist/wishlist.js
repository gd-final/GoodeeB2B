(function () {
  'use strict';

  document.addEventListener('DOMContentLoaded', function () {
    var root = document.getElementById('wishlistPageRoot');
    if (!root) return;

    var csrfToken = (document.querySelector('meta[name="_csrf"]') || {}).content || '';
    var csrfHeader = (document.querySelector('meta[name="_csrf_header"]') || {}).content || 'X-CSRF-TOKEN';

    var dom = {
      groupList: document.getElementById('interestGroupList'),
      productGrid: document.getElementById('interestProductGrid'),
      selectedGroupName: document.getElementById('interestSelectedGroupName'),
      selectedCount: document.getElementById('interestSelectedCount'),
      emptyState: document.getElementById('interestEmptyState'),
      inlineMessage: document.getElementById('interestInlineMessage'),
      addFolderBtn: document.getElementById('interestGroupAddBtn'),
      startSelectionBtn: document.getElementById('interestBatchMoveBtn'),
      deleteAllBtn: document.getElementById('interestDeleteAllBtn'),
      actionNormal: document.getElementById('interestActionNormal'),
      actionSelection: document.getElementById('interestActionSelection'),
      selectionCount: document.getElementById('interestSelectionCount'),
      cancelSelectionBtn: document.getElementById('interestCancelSelectionBtn'),
      openMoveModalBtn: document.getElementById('interestOpenMoveModalBtn'),
      moveModal: document.getElementById('interestMoveModal'),
      moveCount: document.getElementById('interestMoveCount'),
      moveFolderList: document.getElementById('interestMoveGroupList'),
      moveModalCloseBtn: document.getElementById('interestMoveModalCloseBtn'),
      moveModalCancelBtn: document.getElementById('interestMoveModalCancelBtn'),
      moveModalSubmitBtn: document.getElementById('interestMoveModalSubmitBtn'),
      deleteModal: document.getElementById('interestDeleteModal'),
      deleteModalCloseBtn: document.getElementById('interestDeleteModalCloseBtn'),
      deleteModalCancelBtn: document.getElementById('interestDeleteModalCancelBtn'),
      deleteModalSubmitBtn: document.getElementById('interestDeleteModalSubmitBtn'),
      createModal: document.getElementById('interestGroupCreateModal'),
      createModalCloseBtn: document.getElementById('interestGroupCreateModalCloseBtn'),
      createModalCancelBtn: document.getElementById('interestGroupCreateModalCancelBtn'),
      createModalSubmitBtn: document.getElementById('interestGroupCreateModalSubmitBtn'),
      createInput: document.getElementById('interestGroupCreateInput'),
      createError: document.getElementById('interestGroupCreateError'),
      renameModal: document.getElementById('interestGroupRenameModal'),
      renameModalCloseBtn: document.getElementById('interestGroupRenameModalCloseBtn'),
      renameModalCancelBtn: document.getElementById('interestGroupRenameModalCancelBtn'),
      renameModalSubmitBtn: document.getElementById('interestGroupRenameModalSubmitBtn'),
      renameInput: document.getElementById('interestGroupRenameInput'),
      renameError: document.getElementById('interestGroupRenameError'),
      deleteFolderModal: document.getElementById('interestGroupDeleteModal'),
      deleteFolderModalCloseBtn: document.getElementById('interestGroupDeleteModalCloseBtn'),
      deleteFolderModalCancelBtn: document.getElementById('interestGroupDeleteModalCancelBtn'),
      deleteFolderModalSubmitBtn: document.getElementById('interestGroupDeleteModalSubmitBtn'),
      deleteFolderName: document.getElementById('interestGroupDeleteTargetName'),
      deleteFolderCount: document.getElementById('interestGroupDeleteCount'),
      toast: document.getElementById('interestToast')
    };
    if (!dom.groupList || !dom.productGrid || !dom.selectedGroupName || !dom.selectedCount || !dom.emptyState) return;

    var api = {
      folders: root.dataset.apiFolders || '/api/wishlists/folders',
      items: root.dataset.apiItems || '/api/wishlists/items',
      move: root.dataset.apiMove || '/api/wishlists/move',
      itemPrefix: root.dataset.apiItemPrefix || '/api/wishlists',
      folderPrefix: root.dataset.apiFolderPrefix || '/api/wishlists/folders'
    };

    var state = {
      folders: [],
      items: [],
      selectedFolderId: toNum(root.dataset.selectedFolderId),
      selectedWishlistIds: new Set(),
      selectionMode: false,
      targetFolderId: null,
      openMenuFolderId: null,
      renamingFolderId: null,
      deletingFolderId: null,
      inFlight: false,
      toastTimer: null
    };

    function toNum(v) { var n = Number(v); return Number.isFinite(n) ? n : null; }
    function toBool(v) { return String(v) === 'true'; }
    function esc(v) { return (v == null ? '' : String(v)).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;'); }
    function money(v) { var n = Number(v); return Number.isFinite(n) ? '₩' + n.toLocaleString('ko-KR') : '-'; }
    function msg(payload, dft) { return payload && (payload.error || payload.message) ? (payload.error || payload.message) : dft; }
    function truncateText(value, maxLength) {
      var text = value == null ? '' : String(value);
      return text.length > maxLength ? text.slice(0, maxLength) + '...' : text;
    }
    function resolveUploadPath(path) {
      if (!path) return '';
      var value = String(path).trim();
      if (!value) return '';
      if (value.indexOf('/upload/') === 0 || value.indexOf('http://') === 0 || value.indexOf('https://') === 0) return value;
      if (value.indexOf('upload/') === 0) return '/' + value;
      return '/upload/' + value.replace(/^\/+/, '');
    }

    function resolveToastType(type) {
      return type === 'error' || type === 'warning' ? type : 'success';
    }

    function inferToastTypeFromMessage(message) {
      var text = String(message || '');
      if (/생성되었|변경되었|삭제되었명 |이동했|담았|해제되었|완료되었|처리되었/.test(text)) return 'success';
      if (/입력|선택|로그인|필요|최소|다시|가능|확인해|체크/.test(text)) return 'warning';
      if (/오류|실패|못했|없습니다|없습|않습니다|아닙니다|불러오지|찾을 수 없습니다/.test(text)) return 'error';
      return 'warning';
    }

    function showToast(message, type) {
      if (!dom.toast) return;
      var el = dom.toast.querySelector('.interest-toast__msg');
      var icon = dom.toast.querySelector('i');
      var toastType = resolveToastType(type || inferToastTypeFromMessage(message));
      if (el) el.textContent = message;
      if (icon) {
        icon.classList.remove('fa-check-circle', 'fa-times-circle', 'fa-exclamation-circle');
        icon.classList.add(
          toastType === 'error'
            ? 'fa-times-circle'
            : (toastType === 'warning' ? 'fa-exclamation-circle' : 'fa-check-circle')
        );
      }
      dom.toast.classList.remove('is-success', 'is-error', 'is-warning');
      dom.toast.classList.add('is-' + toastType);
      dom.toast.dataset.state = toastType;
      dom.toast.classList.add('is-visible');
      if (state.toastTimer) clearTimeout(state.toastTimer);
      state.toastTimer = setTimeout(function () { dom.toast.classList.remove('is-visible'); }, 2800);
    }

    function showInline(message) {
      if (!dom.inlineMessage) return;
      if (!message) { dom.inlineMessage.hidden = true; dom.inlineMessage.textContent = ''; return; }
      dom.inlineMessage.hidden = false;
      dom.inlineMessage.textContent = message;
    }

    function setError(el, message) {
      if (!el) return;
      if (!message) { el.hidden = true; el.textContent = ''; return; }
      el.hidden = false;
      el.textContent = message;
    }

    function folderById(folderId) {
      for (var i = 0; i < state.folders.length; i++) if (state.folders[i].folderId === folderId) return state.folders[i];
      return null;
    }

    function selectedFolderName() {
      var folder = folderById(state.selectedFolderId);
      return folder ? folder.folderName : '그룹 없음';
    }

    function selectedFolderCount() {
      var folder = folderById(state.selectedFolderId);
      return folder ? Number(folder.count) || 0 : 0;
    }

    function resolveFolderId(preferred) {
      if (!state.folders.length) return null;
      if (preferred != null && folderById(preferred)) return preferred;
      return state.folders[0].folderId;
    }

    function updateEmptyState() {
      var hasItems = state.items.length > 0;
      dom.productGrid.hidden = !hasItems;
      dom.emptyState.hidden = hasItems;
    }

    function syncSelectionUi() {
      var cards = dom.productGrid.querySelectorAll('.wishlist-card');
      cards.forEach(function (card) {
        var id = toNum(card.getAttribute('data-wishlist-id'));
        var checkWrap = card.querySelector('.interest-card__check');
        var check = card.querySelector('[data-role="item-select"]');
        if (checkWrap) checkWrap.classList.toggle('is-hidden', !state.selectionMode);
        if (!check || id == null) return;
        var checked = state.selectionMode && state.selectedWishlistIds.has(id);
        check.checked = checked;
        card.classList.toggle('is-selected', checked);
      });
    }

    function syncActionState() {
      var hasFolder = state.selectedFolderId != null;
      var hasItems = state.items.length > 0;
      var hasSelected = state.selectedWishlistIds.size > 0;

      dom.selectedGroupName.textContent = selectedFolderName();
      dom.selectedCount.textContent = String(selectedFolderCount());
      if (dom.selectionCount) dom.selectionCount.textContent = String(state.selectedWishlistIds.size);
      if (dom.actionNormal) dom.actionNormal.hidden = state.selectionMode;
      if (dom.actionSelection) dom.actionSelection.hidden = !state.selectionMode;

      if (dom.startSelectionBtn) dom.startSelectionBtn.disabled = state.inFlight || !hasFolder || !hasItems;
      if (dom.deleteAllBtn) dom.deleteAllBtn.disabled = state.inFlight || !hasFolder || !hasItems;
      if (dom.openMoveModalBtn) dom.openMoveModalBtn.disabled = state.inFlight || !hasSelected;
      if (dom.moveModalSubmitBtn) dom.moveModalSubmitBtn.disabled = state.inFlight || !hasSelected || state.targetFolderId == null;
      if (dom.createModalSubmitBtn) dom.createModalSubmitBtn.disabled = state.inFlight;
      if (dom.renameModalSubmitBtn) dom.renameModalSubmitBtn.disabled = state.inFlight;
      if (dom.deleteModalSubmitBtn) dom.deleteModalSubmitBtn.disabled = state.inFlight || !hasFolder || !hasItems;
      if (dom.deleteFolderModalSubmitBtn) dom.deleteFolderModalSubmitBtn.disabled = state.inFlight;
      if (dom.addFolderBtn) dom.addFolderBtn.disabled = state.inFlight;
    }

    function setFolderCount(folderId, count) {
      if (folderId == null) return;
      var next = Math.max(0, Number(count) || 0);
      var folder = folderById(folderId);
      if (folder) folder.count = next;
      var li = dom.groupList.querySelector('li[data-folder-id="' + folderId + '"]');
      if (li) {
        li.setAttribute('data-folder-count', String(next));
        var countEl = li.querySelector('.interest-group-item__count');
        if (countEl) countEl.textContent = String(next);
      }
      if (state.selectedFolderId === folderId) dom.selectedCount.textContent = String(next);
    }

    function setFolderName(folderId, name) {
      var folder = folderById(folderId);
      if (folder) folder.folderName = name;
      var li = dom.groupList.querySelector('li[data-folder-id="' + folderId + '"]');
      if (li) {
        li.setAttribute('data-folder-name', name);
        var nameEl = li.querySelector('.interest-group-item__name');
        if (nameEl) nameEl.textContent = name;
      }
      if (state.selectedFolderId === folderId) dom.selectedGroupName.textContent = name;
    }

    function sanitizeSelectedItems() {
      if (!state.selectedWishlistIds.size) return;
      var valid = new Set(state.items.map(function (item) { return item.wishlistId; }));
      var next = new Set();
      state.selectedWishlistIds.forEach(function (id) { if (valid.has(id)) next.add(id); });
      state.selectedWishlistIds = next;
    }

    function renderFolderList() {
      if (!state.folders.length) {
        dom.groupList.innerHTML = '<li><p class="interest-empty__desc">그룹이 없습니다. 그룹을 추가해 주세요.</p></li>';
        return;
      }
      var html = '';
      state.folders.forEach(function (folder) {
        var active = folder.folderId === state.selectedFolderId;
        var menuOpen = folder.folderId === state.openMenuFolderId;
        html += ''
            + '<li data-folder-id="' + folder.folderId + '" data-folder-name="' + esc(folder.folderName) + '" data-folder-count="' + folder.count + '" data-default-folder="' + (folder.defaultFolder ? 'true' : 'false') + '">'
            + '<div class="interest-group-row">'
            + '<button type="button" class="interest-group-item' + (active ? ' is-active' : '') + '" data-role="folder-select" data-folder-id="' + folder.folderId + '" aria-pressed="' + (active ? 'true' : 'false') + '">'
            + '<span class="interest-group-item__name">' + esc(folder.folderName) + '</span>'
            + '<span class="interest-group-item__count">' + folder.count + '</span>'
            + '</button>'
            + '<button type="button" class="interest-group-more-btn' + (menuOpen ? ' is-open' : '') + '" data-role="folder-menu-toggle" data-folder-id="' + folder.folderId + '" aria-expanded="' + (menuOpen ? 'true' : 'false') + '" aria-label="그룹 메뉴">'
            + '<i class="fas fa-ellipsis-v" aria-hidden="true"></i>'
            + '</button>'
            + '</div>'
            + '<div class="interest-group-menu' + (menuOpen ? ' is-open' : '') + '" role="menu"' + (menuOpen ? '' : ' hidden') + '>'
            + '<button type="button" class="interest-group-menu__action" data-role="folder-rename" data-folder-id="' + folder.folderId + '">그룹명 바꾸기</button>'
            + (folder.defaultFolder ? '' : '<button type="button" class="interest-group-menu__action interest-group-menu__action--danger" data-role="folder-delete" data-folder-id="' + folder.folderId + '">그룹 삭제</button>')
            + '</div>'
            + '</li>';
      });
      dom.groupList.innerHTML = html;
    }

    function itemHtml(item) {
      var checked = state.selectedWishlistIds.has(item.wishlistId);
      var link = item.productLink || '/products/' + item.productId;
      var fullName = item.productName || '';
      var displayName = truncateText(fullName, 35);
      var categoryName = item.categoryName || '미분류';
      var thumb = item.mainImg
          ? '<img src="' + esc(item.mainImg) + '" alt="' + esc(fullName) + '" loading="lazy">'
          : '<i class="fas fa-box-open" aria-hidden="true"></i>';
      return ''
          + '<article class="pl-card wishlist-card' + (checked ? ' is-selected' : '') + '" data-wishlist-id="' + item.wishlistId + '" data-product-id="' + (item.productId == null ? '' : item.productId) + '" data-product-name="' + esc(fullName) + '" data-category-name="' + esc(categoryName) + '" data-price="' + (item.price == null ? '' : item.price) + '" data-main-img="' + esc(item.mainImg || '') + '" data-moq="' + (item.moq == null ? '' : item.moq) + '" data-tag="' + esc(item.tag || '') + '" data-product-link="' + esc(link) + '">'
          + '<a href="' + esc(link) + '" class="pl-card__img-wrap" tabindex="-1" aria-hidden="true" aria-label="상품 상세 보기">'
          + '<div class="pl-card__thumb">' + thumb + '</div>'
          + '<button type="button" class="pl-card__wish-btn is-active" data-role="item-delete" data-wishlist-id="' + item.wishlistId + '" aria-label="관심상품 삭제"><i class="fas fa-heart" aria-hidden="true"></i></button>'
          + '</a>'
          + '<div class="pl-card__body"><span class="pl-card__cat">' + esc(categoryName) + '</span>'
          + '<h3 class="pl-card__name"><a href="' + esc(link) + '" title="' + esc(fullName) + '">' + esc(displayName) + '</a></h3>'
          + '<div class="pl-card__price-row"><span class="pl-card__price-label">판매가</span><strong class="pl-card__price">' + money(item.price) + '</strong></div></div>'
          + '<label class="interest-card__check' + (state.selectionMode ? '' : ' is-hidden') + '"><input type="checkbox" class="interest-card__check-input" data-role="item-select" value="' + item.wishlistId + '"' + (checked ? ' checked' : '') + '><span>선택</span></label>'
          + '</article>';
    }

    function renderItems() {
      dom.productGrid.innerHTML = state.items.map(itemHtml).join('');
      updateEmptyState();
    }

    function renderMoveTargets() {
      var targets = state.folders.filter(function (folder) { return folder.folderId !== state.selectedFolderId; });
      if (!targets.length) {
        dom.moveFolderList.innerHTML = '<li class="interest-modal__group-item is-disabled"><label class="interest-modal__group-label">이동 가능한 그룹이 없습니다.</label></li>';
        state.targetFolderId = null;
        syncActionState();
        return;
      }
      dom.moveFolderList.innerHTML = targets.map(function (folder, idx) {
        return '<li class="interest-modal__group-item"><label class="interest-modal__group-label"><input type="radio" name="interestMoveTarget" value="' + folder.folderId + '"' + (idx === 0 ? ' checked' : '') + '><span>' + esc(folder.folderName) + '</span></label></li>';
      }).join('');
      state.targetFolderId = targets[0].folderId;
      syncActionState();
    }

    function fetchJson(url, options) {
      options = options || {};
      var headers = { Accept: 'application/json' };
      if (options.headers) Object.keys(options.headers).forEach(function (k) { headers[k] = options.headers[k]; });
      if (csrfToken) headers[csrfHeader] = csrfToken;
      var body = options.body;
      if (body != null && !(body instanceof FormData) && typeof body === 'object') {
        headers['Content-Type'] = 'application/json';
        body = JSON.stringify(body);
      }
      return fetch(url, { method: options.method || 'GET', headers: headers, body: body, credentials: 'same-origin' })
          .then(function (res) {
            return res.text().then(function (text) {
              var payload = null;
              if (text) { try { payload = JSON.parse(text); } catch (e) { payload = null; } }
              if (res.status === 401 || res.status === 403) throw new Error('로그인이 필요합니다.');
              if (!res.ok) throw new Error(msg(payload, '요청 처리 중 오류가 발생했습니다.'));
              if (payload && typeof payload.success === 'boolean' && !payload.success) {
                throw new Error(msg(payload, '요청 처리 중 오류가 발생했습니다.'));
              }
              return payload;
            });
          });
    }

    function itemsUrl(folderId) {
      var url = api.items;
      if (folderId != null) url += (url.indexOf('?') > -1 ? '&' : '?') + 'folderId=' + encodeURIComponent(folderId);
      return url;
    }

    function apiFetchFolders() {
      return fetchJson(api.folders).then(function (data) {
        return (Array.isArray(data) ? data : []).map(function (raw) {
          return {
            folderId: toNum(raw && raw.folderId),
            folderName: raw && raw.folderName ? String(raw.folderName) : '',
            defaultFolder: !!(raw && raw.defaultFolder),
            count: Number(raw && raw.count) || 0
          };
        }).filter(function (f) { return f.folderId != null; });
      });
    }

    function apiFetchItems(folderId) {
      if (folderId == null) return Promise.resolve([]);
      return fetchJson(itemsUrl(folderId)).then(function (data) {
        return (Array.isArray(data) ? data : []).map(function (raw) {
          return {
            wishlistId: toNum(raw && raw.wishlistId),
            productId: toNum(raw && raw.productId),
            productName: raw && raw.productName ? String(raw.productName) : '',
            categoryName: raw && raw.categoryName ? String(raw.categoryName) : '',
            price: raw ? raw.price : null,
            mainImg: resolveUploadPath(raw && raw.mainImg ? String(raw.mainImg) : ''),
            moq: raw && raw.moq != null ? raw.moq : null,
            tag: raw && raw.tag ? String(raw.tag) : '',
            productLink: raw && raw.productLink ? String(raw.productLink) : ''
          };
        }).filter(function (item) { return item.wishlistId != null; });
      });
    }

    function apiCreateFolder(name) { return fetchJson(api.folders, { method: 'POST', body: { folderName: name } }); }
    function apiRenameFolder(folderId, name) { return fetchJson(api.folderPrefix + '/' + encodeURIComponent(folderId), { method: 'PUT', body: { folderName: name } }); }
    function apiDeleteFolder(folderId) { return fetchJson(api.folderPrefix + '/' + encodeURIComponent(folderId), { method: 'DELETE' }); }
    function apiDeleteItem(wishlistId) { return fetchJson(api.itemPrefix + '/' + encodeURIComponent(wishlistId), { method: 'DELETE' }); }
    function apiDeleteAll(folderId) { return fetchJson(itemsUrl(folderId), { method: 'DELETE' }); }
    function apiMove(wishlistIds, targetFolderId) { return fetchJson(api.move, { method: 'POST', body: { wishlistIds: wishlistIds, targetFolderId: targetFolderId } }); }

    function refreshSelectedItems() {
      if (state.selectedFolderId == null) {
        state.items = [];
        state.selectionMode = false;
        state.selectedWishlistIds.clear();
        renderItems();
        syncActionState();
        return Promise.resolve([]);
      }
      return apiFetchItems(state.selectedFolderId).then(function (items) {
        state.items = items;
        setFolderCount(state.selectedFolderId, items.length);
        sanitizeSelectedItems();
        if (!items.length) { state.selectionMode = false; state.selectedWishlistIds.clear(); }
        renderItems();
        syncActionState();
        return items;
      });
    }

    function refreshFolderList(preferredFolderId) {
      return apiFetchFolders().then(function (folders) {
        state.folders = folders;
        state.openMenuFolderId = null;
        state.selectedFolderId = resolveFolderId(preferredFolderId);
        renderFolderList();
        syncActionState();
      });
    }

    function refreshFoldersAndItems(preferredFolderId) {
      return refreshFolderList(preferredFolderId).then(function () { return refreshSelectedItems(); });
    }

    function withLock(task) {
      if (state.inFlight) return Promise.resolve(null);
      state.inFlight = true;
      syncActionState();
      return Promise.resolve().then(task).finally(function () {
        state.inFlight = false;
        syncActionState();
      });
    }

    function closeFolderMenu() {
      if (state.openMenuFolderId == null) return;
      state.openMenuFolderId = null;
      renderFolderList();
      syncActionState();
    }

    function closeMoveModal() { if (dom.moveModal) dom.moveModal.hidden = true; state.targetFolderId = null; syncActionState(); }
    function closeDeleteModal() { if (dom.deleteModal) dom.deleteModal.hidden = true; }
    function closeCreateModal() { if (dom.createModal) dom.createModal.hidden = true; setError(dom.createError, ''); }
    function closeRenameModal() { if (dom.renameModal) dom.renameModal.hidden = true; state.renamingFolderId = null; setError(dom.renameError, ''); }
    function closeDeleteFolderModal() { if (dom.deleteFolderModal) dom.deleteFolderModal.hidden = true; state.deletingFolderId = null; }

    function validateFolderName(name, emptyMessage) {
      if (!name || !name.trim()) return emptyMessage || '그룹명을 입력해 주세요.';
      if (name.trim().length > 50) return '그룹명은 최대 50자까지 입력할 수 있습니다.';
      return '';
    }

    function removeItemLocally(wishlistId) {
      var before = state.items.length;
      state.items = state.items.filter(function (item) { return item.wishlistId !== wishlistId; });
      if (before === state.items.length) return;
      state.selectedWishlistIds.delete(wishlistId);
      setFolderCount(state.selectedFolderId, selectedFolderCount() - 1);
      var card = dom.productGrid.querySelector('.wishlist-card[data-wishlist-id="' + wishlistId + '"]');
      if (card) card.remove(); else renderItems();
      if (!state.items.length) { state.selectionMode = false; state.selectedWishlistIds.clear(); }
      updateEmptyState();
      syncSelectionUi();
      syncActionState();
    }

    function clearItemsLocally() {
      state.items = [];
      state.selectionMode = false;
      state.selectedWishlistIds.clear();
      setFolderCount(state.selectedFolderId, 0);
      renderItems();
      syncActionState();
    }

    function enterSelectionMode() {
      if (!state.items.length) return showToast('이동할 상품이 없습니다.');
      state.selectionMode = true;
      state.selectedWishlistIds.clear();
      syncSelectionUi();
      syncActionState();
    }

    function exitSelectionMode() {
      state.selectionMode = false;
      state.selectedWishlistIds.clear();
      syncSelectionUi();
      syncActionState();
    }

    function openMoveModal() {
      if (!state.selectionMode || state.selectedWishlistIds.size === 0) return showToast('이동할 상품을 먼저 선택해 주세요.');
      if (dom.moveCount) dom.moveCount.textContent = String(state.selectedWishlistIds.size);
      renderMoveTargets();
      dom.moveModal.hidden = false;
    }

    function openDeleteModal() {
      if (!state.items.length) return showToast('삭제할 상품이 없습니다.');
      dom.deleteModal.hidden = false;
    }

    function openCreateModal() {
      if (!dom.createModal || !dom.createInput) return;
      dom.createInput.value = '';
      setError(dom.createError, '');
      dom.createModal.hidden = false;
      setTimeout(function () { dom.createInput.focus(); }, 0);
    }

    function openRenameModal(folderId) {
      var folder = folderById(folderId);
      if (!folder || !dom.renameModal || !dom.renameInput) return;
      state.renamingFolderId = folderId;
      dom.renameInput.value = folder.folderName;
      setError(dom.renameError, '');
      dom.renameModal.hidden = false;
      setTimeout(function () { dom.renameInput.focus(); dom.renameInput.select(); }, 0);
    }

    function openDeleteFolderModal(folderId) {
      var folder = folderById(folderId);
      if (!folder || !dom.deleteFolderModal) return;
      if (folder.defaultFolder) return showToast('기본 그룹은 삭제할 수 없습니다.');
      state.deletingFolderId = folderId;
      if (dom.deleteFolderName) dom.deleteFolderName.textContent = "'" + folder.folderName + "'";
      if (dom.deleteFolderCount) dom.deleteFolderCount.textContent = String(folder.count || 0);
      dom.deleteFolderModal.hidden = false;
    }

    function createFolderFlow() {
      var name = (dom.createInput && dom.createInput.value ? dom.createInput.value : '').trim();
      var err = validateFolderName(name, '새 그룹명을 입력해 주세요.');
      if (err) return setError(dom.createError, err);
      withLock(function () {
        return apiCreateFolder(name)
            .then(function () { closeCreateModal(); return refreshFolderList(state.selectedFolderId); })
            .then(function () { if (state.selectedFolderId == null) return refreshSelectedItems(); })
            .then(function () { showToast('그룹이 생성되었습니다.'); });
      }).catch(function (e) { setError(dom.createError, e.message || '그룹 생성에 실패했습니다.'); });
    }

    function renameFolderFlow() {
      var folderId = state.renamingFolderId;
      if (folderId == null || !dom.renameInput) return closeRenameModal();
      var name = (dom.renameInput.value || '').trim();
      var err = validateFolderName(name, '변경할 그룹명을 입력해 주세요.');
      if (err) return setError(dom.renameError, err);
      var folder = folderById(folderId);
      if (folder && folder.folderName === name) return closeRenameModal();
      withLock(function () {
        return apiRenameFolder(folderId, name).then(function () {
          setFolderName(folderId, name);
          closeRenameModal();
          closeFolderMenu();
          syncActionState();
          showToast('그룹명이 변경되었습니다.');
        });
      }).catch(function (e) { setError(dom.renameError, e.message || '그룹명 변경에 실패했습니다.'); });
    }

    function deleteFolderFlow() {
      var folderId = state.deletingFolderId;
      if (folderId == null) return closeDeleteFolderModal();
      var preferred = state.selectedFolderId === folderId ? null : state.selectedFolderId;
      withLock(function () {
        return apiDeleteFolder(folderId)
            .then(function () {
              closeDeleteFolderModal();
              state.selectionMode = false;
              state.selectedWishlistIds.clear();
              return refreshFolderList(preferred);
            })
            .then(function () { return refreshSelectedItems(); })
            .then(function () { showToast('그룹이 삭제되었습니다.', 'success'); });
      }).catch(function (e) { closeDeleteFolderModal(); showToast(e.message || '그룹 삭제에 실패했습니다.'); });
    }

    function deleteItemFlow(wishlistId) {
      if (wishlistId == null) return;
      withLock(function () {
        return apiDeleteItem(wishlistId).then(function () {
          removeItemLocally(wishlistId);
          showToast('관심상품을 삭제했습니다.');
        });
      }).catch(function (e) { showToast(e.message || '삭제 중 오류가 발생했습니다.'); });
    }

    function deleteAllFlow() {
      if (state.selectedFolderId == null) return showToast('삭제할 그룹을 선택해 주세요.');
      withLock(function () {
        return apiDeleteAll(state.selectedFolderId).then(function () {
          closeDeleteModal();
          clearItemsLocally();
          showToast('현재 그룹의 관심상품을 모두 삭제했습니다.');
        });
      }).catch(function (e) { closeDeleteModal(); showToast(e.message || '전체 삭제에 실패했습니다.'); });
    }

    function moveFlow() {
      if (!state.selectedWishlistIds.size) return showToast('이동할 상품을 선택해 주세요.');
      if (state.targetFolderId == null) return showToast('이동할 대상 그룹을 선택해 주세요.');
      var ids = Array.from(state.selectedWishlistIds);
      withLock(function () {
        return apiMove(ids, state.targetFolderId)
            .then(function () {
              closeMoveModal();
              state.selectionMode = false;
              state.selectedWishlistIds.clear();
              return refreshFoldersAndItems(state.selectedFolderId);
            })
            .then(function () { showToast('선택한 상품을 이동했습니다.'); });
      }).catch(function (e) { closeMoveModal(); showToast(e.message || '상품 이동에 실패했습니다.'); });
    }

    function initFromSsrDom() {
      var rows = dom.groupList.querySelectorAll('li[data-folder-id]');
      var activeId = null;
      state.folders = [];
      rows.forEach(function (row) {
        var folderId = toNum(row.getAttribute('data-folder-id'));
        if (folderId == null) return;
        var btn = row.querySelector('[data-role="folder-select"]');
        if (btn && btn.classList.contains('is-active')) activeId = folderId;
        state.folders.push({
          folderId: folderId,
          folderName: row.getAttribute('data-folder-name') || ((row.querySelector('.interest-group-item__name') || {}).textContent || '').trim(),
          defaultFolder: toBool(row.getAttribute('data-default-folder')),
          count: Number(row.getAttribute('data-folder-count')) || Number(((row.querySelector('.interest-group-item__count') || {}).textContent || 0))
        });
      });
      state.selectedFolderId = resolveFolderId(activeId != null ? activeId : state.selectedFolderId);

      state.items = [];
      dom.productGrid.querySelectorAll('.wishlist-card[data-wishlist-id]').forEach(function (card) {
        var detail = card.querySelector('.pl-card__name a') || card.querySelector('.pl-card__img-wrap');
        var img = card.querySelector('.pl-card__thumb img');
        var category = card.querySelector('.pl-card__cat');
        var name = card.querySelector('.pl-card__name');
        state.items.push({
          wishlistId: toNum(card.getAttribute('data-wishlist-id')),
          productId: toNum(card.getAttribute('data-product-id')),
          productName: card.getAttribute('data-product-name') || (name ? name.textContent.trim() : ''),
          categoryName: card.getAttribute('data-category-name') || (category ? category.textContent.trim() : ''),
          price: card.getAttribute('data-price'),
          mainImg: resolveUploadPath(card.getAttribute('data-main-img') || (img ? img.getAttribute('src') : '')),
          moq: card.getAttribute('data-moq'),
          tag: card.getAttribute('data-tag') || '',
          productLink: card.getAttribute('data-product-link') || (detail ? detail.getAttribute('href') : '')
        });
      });
      state.items = state.items.filter(function (item) { return item.wishlistId != null; });

      state.selectionMode = false;
      state.selectedWishlistIds.clear();
      state.openMenuFolderId = null;
      updateEmptyState();
      syncSelectionUi();
      syncActionState();
      showInline('');
    }

    dom.groupList.addEventListener('click', function (event) {
      var menuToggle = event.target.closest('[data-role="folder-menu-toggle"]');
      if (menuToggle) {
        var folderId = toNum(menuToggle.getAttribute('data-folder-id'));
        if (folderId == null) return;
        state.openMenuFolderId = state.openMenuFolderId === folderId ? null : folderId;
        renderFolderList();
        syncActionState();
        return;
      }

      var renameBtn = event.target.closest('[data-role="folder-rename"]');
      if (renameBtn) { closeFolderMenu(); openRenameModal(toNum(renameBtn.getAttribute('data-folder-id'))); return; }

      var deleteBtn = event.target.closest('[data-role="folder-delete"]');
      if (deleteBtn) { closeFolderMenu(); openDeleteFolderModal(toNum(deleteBtn.getAttribute('data-folder-id'))); return; }

      var selectBtn = event.target.closest('[data-role="folder-select"]');
      if (!selectBtn) return;
      var selectedId = toNum(selectBtn.getAttribute('data-folder-id'));
      if (selectedId == null || selectedId === state.selectedFolderId) return;
      var previousId = state.selectedFolderId;
      withLock(function () {
        state.selectedFolderId = selectedId;
        state.selectionMode = false;
        state.selectedWishlistIds.clear();
        state.openMenuFolderId = null;
        renderFolderList();
        syncActionState();
        return refreshSelectedItems();
      }).catch(function (e) {
        state.selectedFolderId = previousId;
        state.openMenuFolderId = null;
        renderFolderList();
        syncActionState();
        showToast(e.message || '그룹을 불러오지 못했습니다.');
      });
    });

    document.addEventListener('click', function (event) {
      if (state.openMenuFolderId == null) return;
      if (event.target.closest('.interest-group-menu') || event.target.closest('[data-role="folder-menu-toggle"]')) return;
      closeFolderMenu();
    });

    dom.productGrid.addEventListener('change', function (event) {
      var cb = event.target.closest('[data-role="item-select"]');
      if (!cb) return;
      var id = toNum(cb.value);
      if (id == null) return;
      if (cb.checked) state.selectedWishlistIds.add(id); else state.selectedWishlistIds.delete(id);
      var card = cb.closest('.wishlist-card');
      if (card) card.classList.toggle('is-selected', cb.checked);
      syncActionState();
    });

    dom.productGrid.addEventListener('click', function (event) {
      var del = event.target.closest('[data-role="item-delete"]');
      if (!del) return;
      event.preventDefault();
      deleteItemFlow(toNum(del.getAttribute('data-wishlist-id')));
    });

    if (dom.addFolderBtn) dom.addFolderBtn.addEventListener('click', openCreateModal);
    if (dom.startSelectionBtn) dom.startSelectionBtn.addEventListener('click', enterSelectionMode);
    if (dom.cancelSelectionBtn) dom.cancelSelectionBtn.addEventListener('click', exitSelectionMode);
    if (dom.openMoveModalBtn) dom.openMoveModalBtn.addEventListener('click', openMoveModal);
    if (dom.deleteAllBtn) dom.deleteAllBtn.addEventListener('click', openDeleteModal);

    if (dom.createModalCloseBtn) dom.createModalCloseBtn.addEventListener('click', closeCreateModal);
    if (dom.createModalCancelBtn) dom.createModalCancelBtn.addEventListener('click', closeCreateModal);
    if (dom.createModalSubmitBtn) dom.createModalSubmitBtn.addEventListener('click', createFolderFlow);
    if (dom.createInput) dom.createInput.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); createFolderFlow(); } });
    if (dom.createModal) dom.createModal.addEventListener('click', function (e) { if (e.target.closest('[data-group-create-modal-close]')) closeCreateModal(); });

    if (dom.moveFolderList) dom.moveFolderList.addEventListener('change', function (e) {
      var radio = e.target.closest('input[name="interestMoveTarget"]');
      if (!radio) return;
      state.targetFolderId = toNum(radio.value);
      syncActionState();
    });
    if (dom.moveModalCloseBtn) dom.moveModalCloseBtn.addEventListener('click', closeMoveModal);
    if (dom.moveModalCancelBtn) dom.moveModalCancelBtn.addEventListener('click', closeMoveModal);
    if (dom.moveModalSubmitBtn) dom.moveModalSubmitBtn.addEventListener('click', moveFlow);
    if (dom.moveModal) dom.moveModal.addEventListener('click', function (e) { if (e.target.closest('[data-modal-close]')) closeMoveModal(); });

    if (dom.deleteModalCloseBtn) dom.deleteModalCloseBtn.addEventListener('click', closeDeleteModal);
    if (dom.deleteModalCancelBtn) dom.deleteModalCancelBtn.addEventListener('click', closeDeleteModal);
    if (dom.deleteModalSubmitBtn) dom.deleteModalSubmitBtn.addEventListener('click', deleteAllFlow);
    if (dom.deleteModal) dom.deleteModal.addEventListener('click', function (e) { if (e.target.closest('[data-delete-modal-close]')) closeDeleteModal(); });

    if (dom.renameModalCloseBtn) dom.renameModalCloseBtn.addEventListener('click', closeRenameModal);
    if (dom.renameModalCancelBtn) dom.renameModalCancelBtn.addEventListener('click', closeRenameModal);
    if (dom.renameModalSubmitBtn) dom.renameModalSubmitBtn.addEventListener('click', renameFolderFlow);
    if (dom.renameInput) dom.renameInput.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); renameFolderFlow(); } });
    if (dom.renameModal) dom.renameModal.addEventListener('click', function (e) { if (e.target.closest('[data-group-rename-modal-close]')) closeRenameModal(); });

    if (dom.deleteFolderModalCloseBtn) dom.deleteFolderModalCloseBtn.addEventListener('click', closeDeleteFolderModal);
    if (dom.deleteFolderModalCancelBtn) dom.deleteFolderModalCancelBtn.addEventListener('click', closeDeleteFolderModal);
    if (dom.deleteFolderModalSubmitBtn) dom.deleteFolderModalSubmitBtn.addEventListener('click', deleteFolderFlow);
    if (dom.deleteFolderModal) dom.deleteFolderModal.addEventListener('click', function (e) { if (e.target.closest('[data-group-delete-modal-close]')) closeDeleteFolderModal(); });

    document.addEventListener('keydown', function (e) {
      if (e.key !== 'Escape') return;
      closeMoveModal();
      closeDeleteModal();
      closeCreateModal();
      closeRenameModal();
      closeDeleteFolderModal();
      closeFolderMenu();
    });

    initFromSsrDom();
  });
})();
