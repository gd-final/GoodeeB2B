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

  function buildTodayMinValue() {
    var now = new Date();
    var year = now.getFullYear();
    var month = String(now.getMonth() + 1).padStart(2, '0');
    var day = String(now.getDate()).padStart(2, '0');
    return year + '-' + month + '-' + day;
  }

  function isBeforeToday(value) {
    if (!value) return false;
    return value < buildTodayMinValue();
  }

  function isInvalidPeriod(startValue, endValue) {
    if (!startValue || !endValue) return false;
    return endValue < startValue;
  }

  function shouldLockStartAt(stateValue) {
    return stateValue === 'ACTIVE';
  }

  document.addEventListener('DOMContentLoaded', function () {
    var form = document.getElementById('bannerUrgentEditForm');
    var submitButton = document.getElementById('bannerUrgentEditSubmitBtn');
    var startAtInput = document.getElementById('bannerUrgentStartAt');
    var endAtInput = document.getElementById('bannerUrgentEndAt');
    var stateSelect = document.getElementById('bannerUrgentState');

    if (!form || !submitButton) return;

    var todayMinValue = buildTodayMinValue();
    var previousStateValue = stateSelect ? stateSelect.value : '';
    var syncStartAtEditable = function (forceToday) {
      if (!startAtInput || !stateSelect) return;

      if (shouldLockStartAt(stateSelect.value) && forceToday) {
        startAtInput.value = todayMinValue;
      }

      startAtInput.disabled = shouldLockStartAt(stateSelect.value);
    };

    if (startAtInput) {
      startAtInput.min = todayMinValue;
    }

    if (endAtInput) {
      endAtInput.min = todayMinValue;
    }

    if (startAtInput) {
      startAtInput.addEventListener('change', function () {
        if (isBeforeToday(startAtInput.value)) {
          notify('노출시작일은 오늘 이전으로 선택할 수 없습니다.', 'warn');
          startAtInput.value = '';
          return;
        }

        if (endAtInput && endAtInput.value && isInvalidPeriod(startAtInput.value, endAtInput.value)) {
          notify('노출종료일은 노출시작일보다 빠를 수 없습니다.', 'warn');
          endAtInput.value = '';
        }
      });
    }

    if (endAtInput) {
      endAtInput.addEventListener('change', function () {
        if (isBeforeToday(endAtInput.value)) {
          notify('노출종료일은 오늘 이전으로 선택할 수 없습니다.', 'warn');
          endAtInput.value = '';
          return;
        }

        if (startAtInput && startAtInput.value && isInvalidPeriod(startAtInput.value, endAtInput.value)) {
          notify('노출종료일은 노출시작일보다 빠를 수 없습니다.', 'warn');
          endAtInput.value = '';
        }
      });
    }

    if (stateSelect) {
      stateSelect.addEventListener('change', function () {
        var nextStateValue = stateSelect.value;
        var shouldForceToday = nextStateValue === 'ACTIVE' && previousStateValue !== 'ACTIVE';
        syncStartAtEditable(shouldForceToday);
        previousStateValue = nextStateValue;
      });

      syncStartAtEditable(false);
    }

    submitButton.addEventListener('click', function () {
      var bannerId = form.getAttribute('data-banner-id');
      if (!bannerId) return;

      if (isBeforeToday(startAtInput && startAtInput.value)) {
        notify('노출시작일은 오늘 이전으로 선택할 수 없습니다.', 'warn');
        return;
      }

      if (isBeforeToday(endAtInput && endAtInput.value)) {
        notify('노출종료일은 오늘 이전으로 선택할 수 없습니다.', 'warn');
        return;
      }

      if (isInvalidPeriod(startAtInput && startAtInput.value, endAtInput && endAtInput.value)) {
        notify('노출종료일은 노출시작일보다 빠를 수 없습니다.', 'warn');
        return;
      }

      var csrfToken = getMetaContent('_csrf');
      var csrfHeader = getMetaContent('_csrf_header') || 'X-CSRF-TOKEN';
      var body = JSON.stringify({
        title: document.getElementById('bannerUrgentTitle').value,
        linkUrl: document.getElementById('bannerUrgentLinkUrl').value,
        mainImg: document.getElementById('bannerUrgentImgUrl').value,
        startAt: startAtInput ? startAtInput.value : '',
        endAt: endAtInput ? endAtInput.value : '',
        state: stateSelect ? stateSelect.value : '',
        description: document.getElementById('bannerUrgentDescription').value
      });

      submitButton.disabled = true;

      var headers = {
        'Content-Type': 'application/json'
      };

      if (csrfToken) {
        headers[csrfHeader] = csrfToken;
      }

      fetch('/api/banners/' + bannerId + '/urgent-edit', {
        method: 'PUT',
        headers: headers,
        body: body
      })
        .then(function (response) {
          return response.json();
        })
        .then(function (data) {
          if (!data.success) {
            notify(data.message || '배너 긴급 수정에 실패했습니다.', 'warn');
            submitButton.disabled = false;
            return;
          }

          notify(data.message || '배너가 긴급 수정되었습니다.');
          submitButton.disabled = false;
        })
        .catch(function () {
          notify('배너 긴급 수정 중 오류가 발생했습니다.', 'error');
          submitButton.disabled = false;
        });
    });
  });
})();
