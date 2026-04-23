(function () {
  'use strict';

  function getMetaContent(name) {
    var element = document.querySelector('meta[name="' + name + '"]');
    return element ? element.content : '';
  }

  function notify(message, type) {
    if (typeof window.showBannerToast === 'function') {
      window.showBannerToast(message, type);
      return;
    }
    window.alert(message);
  }

  function renderEmptyState(list, emptyText) {
    if (list && !list.children.length) {
      list.remove();
    }

    if (!document.getElementById('bannerDeleteEmpty')) {
      var empty = document.createElement('p');
      empty.id = 'bannerDeleteEmpty';
      empty.className = 'banner-order-empty';
      empty.textContent = emptyText;
      document.querySelector('.banner-order-wrap').appendChild(empty);
    }
  }

  document.addEventListener('DOMContentLoaded', function () {
    var list = document.getElementById('bannerDeleteList');
    var submitButton = document.getElementById('bannerDeleteSubmitBtn');
    var csrfToken = getMetaContent('_csrf');
    var csrfHeader = getMetaContent('_csrf_header') || 'X-CSRF-TOKEN';

    if (!list || !submitButton) return;

    submitButton.addEventListener('click', function () {
      var checkedInputs = Array.from(list.querySelectorAll('.banner-delete-check__input:checked'));
      var bannerIds = checkedInputs
        .map(function (input) { return Number(input.value); })
        .filter(function (id) { return !Number.isNaN(id) && id > 0; });

      if (!bannerIds.length) {
        notify('삭제할 배너를 선택해주세요.', 'warn');
        return;
      }

      submitButton.disabled = true;

      var headers = {
        'Content-Type': 'application/json'
      };

      if (csrfToken) {
        headers[csrfHeader] = csrfToken;
      }

      fetch('/api/banners/delete', {
        method: 'DELETE',
        headers: headers,
        body: JSON.stringify({ bannerIds: bannerIds })
      })
        .then(function (response) {
          return response.json();
        })
        .then(function (data) {
          if (!data.success) {
            notify(data.message || '배너 삭제에 실패했습니다.', 'warn');
            submitButton.disabled = false;
            return;
          }

          checkedInputs.forEach(function (input) {
            var item = input.closest('.banner-delete-item');
            if (item) {
              item.remove();
            }
          });

          renderEmptyState(document.getElementById('bannerDeleteList'), '삭제 가능한 배너가 없습니다.');
          notify(data.message || '배너가 삭제되었습니다.');
          submitButton.disabled = false;
        })
        .catch(function () {
          notify('배너 삭제 중 오류가 발생했습니다.', 'error');
          submitButton.disabled = false;
        });
    });
  });
})();
