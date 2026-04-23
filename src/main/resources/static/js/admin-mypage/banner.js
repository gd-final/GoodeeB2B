(function () {
  'use strict';

  function getCsrfMeta(name) {
    var element = document.querySelector('meta[name="' + name + '"]');
    return element ? element.content : '';
  }

  function showBannerToast(message, type) {
    var toast = document.getElementById('bannerToast');
    var icon;
    var messageEl;
    var toastType;

    if (!toast) {
      toast = document.createElement('div');
      toast.id = 'bannerToast';
      toast.className = 'toast';
      toast.setAttribute('role', 'alert');
      toast.setAttribute('aria-live', 'polite');
      toast.setAttribute('aria-atomic', 'true');
      toast.innerHTML = '<i class="fas fa-check-circle" aria-hidden="true"></i><span class="toast__msg"></span>';
      document.body.appendChild(toast);
    }

    icon = toast.querySelector('i');
    messageEl = toast.querySelector('.toast__msg');

    if (messageEl) {
      messageEl.textContent = message;
    }

    toastType = type === 'error'
      ? 'error'
      : ((type === 'warn' || type === 'warning') ? 'warning' : 'success');

    if (icon) {
      icon.className = toastType === 'error'
        ? 'fas fa-times-circle'
        : (toastType === 'warning' ? 'fas fa-exclamation-circle' : 'fas fa-check-circle');
    }

    toast.classList.remove('toast--success', 'toast--error', 'toast--warning', 'toast--warn');
    toast.classList.add('toast--' + toastType);
    toast.classList.add('is-show');
    clearTimeout(toast._timer);
    toast._timer = setTimeout(function () {
      toast.classList.remove('is-show');
    }, 2800);
  }

  window.showBannerToast = showBannerToast;

  function notify(message, type) {
    showBannerToast(message, type);
  }

  function removeBannerRow(button) {
    var row = button.closest('tr');
    if (!row) return;
    row.remove();

    var tbody = document.querySelector('.banner-table tbody');
    if (!tbody || tbody.querySelector('tr')) return;

    var emptyRow = document.createElement('tr');
    var emptyCell = document.createElement('td');
    emptyCell.colSpan = 5;
    emptyCell.className = 'banner-table__empty';
    emptyCell.textContent = '등록된 배너가 없습니다.';
    emptyRow.appendChild(emptyCell);
    tbody.appendChild(emptyRow);
  }

  document.addEventListener('DOMContentLoaded', function () {
    var root = document.getElementById('bannerPageRoot');
    var stateFilter = document.getElementById('bannerStateFilter');
    if (!root) return;

    var csrfToken = getCsrfMeta('_csrf');
    var csrfHeader = getCsrfMeta('_csrf_header') || 'X-CSRF-TOKEN';

    if (stateFilter) {
      var params = new URLSearchParams(window.location.search);
      stateFilter.value = params.get('state') || '';

      stateFilter.addEventListener('change', function () {
        var nextState = stateFilter.value;
        if (!nextState) {
          window.location.href = '/mypage/banners';
          return;
        }
        window.location.href = '/mypage/banners?state=' + encodeURIComponent(nextState);
      });
    }

    root.addEventListener('click', function (event) {
      var deleteButton = event.target.closest('.js-banner-delete');
      if (!deleteButton) return;

      var bannerId = deleteButton.getAttribute('data-banner-id');
      var bannerTitle = deleteButton.getAttribute('data-banner-title') || '선택한 배너';

      if (!bannerId) return;
      if (!window.confirm("'" + bannerTitle + "' 배너를 삭제하시겠습니까?")) return;

      deleteButton.disabled = true;

      var headers = {};
      if (csrfToken) {
        headers[csrfHeader] = csrfToken;
      }

      fetch('/api/banners/' + bannerId, {
        method: 'DELETE',
        headers: headers
      })
        .then(function (response) {
          return response.json();
        })
        .then(function (data) {
          if (!data.success) {
            notify(data.message || '배너 삭제에 실패했습니다.', 'error');
            deleteButton.disabled = false;
            return;
          }

          removeBannerRow(deleteButton);
          notify(data.message || '배너가 삭제되었습니다.');
        })
        .catch(function () {
          notify('배너 삭제 중 오류가 발생했습니다.', 'error');
          deleteButton.disabled = false;
        });
    });
  });
})();
