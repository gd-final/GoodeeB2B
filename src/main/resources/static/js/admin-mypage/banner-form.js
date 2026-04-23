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

  function buildTomorrowMinValue() {
    var now = new Date();
    now.setDate(now.getDate() + 1);
    var year = now.getFullYear();
    var month = String(now.getMonth() + 1).padStart(2, '0');
    var day = String(now.getDate()).padStart(2, '0');
    return year + '-' + month + '-' + day;
  }

  function isBeforeTomorrow(value) {
    if (!value) return false;
    return value < buildTomorrowMinValue();
  }

  function isWeekend(value) {
    if (!value) return false;
    var date = new Date(value + 'T00:00:00');
    var day = date.getDay();
    return day === 0 || day === 6;
  }

  function isInvalidPeriod(startValue, endValue) {
    if (!startValue || !endValue) return false;
    return endValue < startValue;
  }

  function applyWeekendGuard(input) {
    if (!input) return;

    input.addEventListener('change', function () {
      if (!input.value) return;

      if (isBeforeTomorrow(input.value)) {
        notify('노출시작일은 내일부터 선택할 수 있습니다.', 'warn');
        input.value = '';
        return;
      }

      if (isWeekend(input.value)) {
        notify('주말 날짜는 선택할 수 없습니다.', 'warn');
        input.value = '';
      }
    });
  }

  document.addEventListener('DOMContentLoaded', function () {
    var form = document.getElementById('bannerCreateForm');
    var submitButton = document.getElementById('bannerCreateSubmitBtn');
    var startAtInput = document.getElementById('bannerStartAt');
    var endAtInput = document.getElementById('bannerEndAt');

    if (!form || !submitButton) return;

    var tomorrowMinValue = buildTomorrowMinValue();

    if (startAtInput) {
      startAtInput.min = tomorrowMinValue;
      applyWeekendGuard(startAtInput);
    }

    if (endAtInput) {
      endAtInput.min = tomorrowMinValue;
      applyWeekendGuard(endAtInput);
    }

    if (startAtInput) {
      startAtInput.addEventListener('change', function () {
        if (endAtInput && endAtInput.value && isInvalidPeriod(startAtInput.value, endAtInput.value)) {
          notify('노출종료일은 노출시작일보다 빠를 수 없습니다.', 'warn');
          endAtInput.value = '';
        }
      });
    }

    if (endAtInput) {
      endAtInput.addEventListener('change', function () {
        if (startAtInput && startAtInput.value && isInvalidPeriod(startAtInput.value, endAtInput.value)) {
          notify('노출종료일은 노출시작일보다 빠를 수 없습니다.', 'warn');
          endAtInput.value = '';
        }
      });
    }

    submitButton.addEventListener('click', function () {
      if (isBeforeTomorrow(startAtInput && startAtInput.value)) {
        notify('노출시작일은 내일부터 선택할 수 있습니다.', 'warn');
        return;
      }

      if (isBeforeTomorrow(endAtInput && endAtInput.value)) {
        notify('노출종료일은 내일부터 선택할 수 있습니다.', 'warn');
        return;
      }

      if (isWeekend(startAtInput && startAtInput.value)) {
        notify('노출시작일은 주말을 선택할 수 없습니다.', 'warn');
        return;
      }

      if (isWeekend(endAtInput && endAtInput.value)) {
        notify('노출종료일은 주말을 선택할 수 없습니다.', 'warn');
        return;
      }

      if (isInvalidPeriod(startAtInput && startAtInput.value, endAtInput && endAtInput.value)) {
        notify('노출종료일은 노출시작일보다 빠를 수 없습니다.', 'warn');
        return;
      }

      var csrfToken = getMetaContent('_csrf');
      var csrfHeader = getMetaContent('_csrf_header') || 'X-CSRF-TOKEN';
      var body = JSON.stringify({
        title: document.getElementById('bannerTitle').value,
        linkUrl: document.getElementById('bannerLinkUrl').value,
        mainImg: document.getElementById('bannerImgUrl').value,
        startAt: startAtInput ? startAtInput.value : '',
        endAt: endAtInput ? endAtInput.value : '',
        description: document.getElementById('bannerDescription').value
      });

      submitButton.disabled = true;

      var headers = {
        'Content-Type': 'application/json'
      };

      if (csrfToken) {
        headers[csrfHeader] = csrfToken;
      }

      fetch('/mypage/banners/new', {
        method: 'POST',
        headers: headers,
        body: body
      })
        .then(function (response) {
          return response.json();
        })
        .then(function (data) {
          if (!data.success) {
            notify(data.message || '배너 등록에 실패했습니다.', 'warn');
            submitButton.disabled = false;
            return;
          }

          notify(data.message || '배너가 등록되었습니다.');
          form.reset();
          if (startAtInput) startAtInput.min = tomorrowMinValue;
          if (endAtInput) endAtInput.min = tomorrowMinValue;
          submitButton.disabled = false;
        })
        .catch(function () {
          notify('배너 등록 중 오류가 발생했습니다.', 'error');
          submitButton.disabled = false;
        });
    });
  });
})();
