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

  function updateOrderNumbers(list) {
    var items = list.querySelectorAll('.banner-order-item');

    items.forEach(function (item, index) {
      var badge = item.querySelector('.banner-order-badge');
      var upButton = item.querySelector('[data-order-move="up"]');
      var downButton = item.querySelector('[data-order-move="down"]');

      if (badge) {
        badge.textContent = String(index + 1);
      }

      if (upButton) {
        upButton.disabled = index === 0;
      }

      if (downButton) {
        downButton.disabled = index === items.length - 1;
      }
    });
  }

  function moveItem(list, item, direction) {
    var previousItem = item.previousElementSibling;
    var nextItem = item.nextElementSibling;

    if (direction === 'up' && previousItem) {
      list.insertBefore(item, previousItem);
      updateOrderNumbers(list);
      return;
    }

    if (direction === 'down' && nextItem) {
      list.insertBefore(nextItem, item);
      updateOrderNumbers(list);
    }
  }

  document.addEventListener('DOMContentLoaded', function () {
    var list = document.getElementById('bannerOrderList');
    var saveButton = document.getElementById('bannerOrderSaveBtn');
    var csrfToken = getMetaContent('_csrf');
    var csrfHeader = getMetaContent('_csrf_header') || 'X-CSRF-TOKEN';

    if (!list || !saveButton) return;

    updateOrderNumbers(list);

    list.addEventListener('click', function (event) {
      var moveButton = event.target.closest('[data-order-move]');
      var item;
      var direction;

      if (!moveButton) return;

      item = moveButton.closest('.banner-order-item');
      direction = moveButton.getAttribute('data-order-move');

      if (!item || !direction || moveButton.disabled) return;

      moveItem(list, item, direction);
    });

    saveButton.addEventListener('click', function () {
      var bannerIds = Array.from(list.querySelectorAll('.banner-order-item'))
        .map(function (item) {
          return Number(item.getAttribute('data-banner-id'));
        })
        .filter(function (id) {
          return !Number.isNaN(id) && id > 0;
        });

      if (!bannerIds.length) {
        notify('순서 변경 대상이 없습니다.', 'warn');
        return;
      }

      saveButton.disabled = true;

      var headers = {
        'Content-Type': 'application/json'
      };

      if (csrfToken) {
        headers[csrfHeader] = csrfToken;
      }

      fetch('/api/banners/order', {
        method: 'PATCH',
        headers: headers,
        body: JSON.stringify({ bannerIds: bannerIds })
      })
        .then(function (response) {
          return response.json();
        })
        .then(function (data) {
          if (!data.success) {
            notify(data.message || '배너 순서 저장에 실패했습니다.', 'warn');
            saveButton.disabled = false;
            return;
          }

          updateOrderNumbers(list);
          notify(data.message || '배너 순서가 저장되었습니다.');
          saveButton.disabled = false;
        })
        .catch(function () {
          notify('배너 순서 저장 중 오류가 발생했습니다.', 'error');
          saveButton.disabled = false;
        });
    });
  });
})();
