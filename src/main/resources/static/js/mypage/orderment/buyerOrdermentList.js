'use strict';

function initOrderInquiryMenus() {
  const menus = Array.from(document.querySelectorAll('[data-order-inquiry-menu]'));

  if (menus.length === 0) {
    return;
  }

  function closeMenu(menu) {
    const toggleButton = menu.querySelector('[data-order-inquiry-toggle]');
    const panel = menu.querySelector('[data-order-inquiry-panel]');

    menu.classList.remove('is-open');
    toggleButton?.setAttribute('aria-expanded', 'false');
    panel?.setAttribute('aria-hidden', 'true');
  }

  function closeAllMenus(exceptMenu = null) {
    menus.forEach((menu) => {
      if (menu !== exceptMenu) {
        closeMenu(menu);
      }
    });
  }

  function openMenu(menu) {
    const toggleButton = menu.querySelector('[data-order-inquiry-toggle]');
    const panel = menu.querySelector('[data-order-inquiry-panel]');

    closeAllMenus(menu);
    menu.classList.add('is-open');
    toggleButton?.setAttribute('aria-expanded', 'true');
    panel?.setAttribute('aria-hidden', 'false');
  }

  menus.forEach((menu) => {
    const toggleButton = menu.querySelector('[data-order-inquiry-toggle]');
    const panel = menu.querySelector('[data-order-inquiry-panel]');

    toggleButton?.addEventListener('click', (event) => {
      event.stopPropagation();

      if (menu.classList.contains('is-open')) {
        closeMenu(menu);
        return;
      }

      openMenu(menu);
    });

    panel?.addEventListener('click', (event) => {
      event.stopPropagation();
    });
  });

  document.addEventListener('click', () => closeAllMenus());

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      closeAllMenus();
    }
  });
}

function initReturnRequestMenus() {
  const menus = Array.from(document.querySelectorAll('[data-return-request-menu]'));

  if (menus.length === 0) {
    return;
  }

  function closeMenu(menu) {
    const toggleButton = menu.querySelector('[data-return-request-toggle]');
    const panel = menu.querySelector('[data-return-request-panel]');

    menu.classList.remove('is-open');
    toggleButton?.setAttribute('aria-expanded', 'false');
    panel?.setAttribute('aria-hidden', 'true');
  }

  function closeAllMenus(exceptMenu = null) {
    menus.forEach((menu) => {
      if (menu !== exceptMenu) {
        closeMenu(menu);
      }
    });
  }

  function openMenu(menu) {
    const toggleButton = menu.querySelector('[data-return-request-toggle]');
    const panel = menu.querySelector('[data-return-request-panel]');

    closeAllMenus(menu);
    menu.classList.add('is-open');
    toggleButton?.setAttribute('aria-expanded', 'true');
    panel?.setAttribute('aria-hidden', 'false');
  }

  menus.forEach((menu) => {
    const toggleButton = menu.querySelector('[data-return-request-toggle]');
    const panel = menu.querySelector('[data-return-request-panel]');

    toggleButton?.addEventListener('click', (event) => {
      event.stopPropagation();

      if (menu.classList.contains('is-open')) {
        closeMenu(menu);
        return;
      }

      openMenu(menu);
    });

    panel?.addEventListener('click', (event) => {
      event.stopPropagation();
    });
  });

  document.addEventListener('click', () => closeAllMenus());

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      closeAllMenus();
    }
  });
}

document.addEventListener('DOMContentLoaded', () => {
  initReturnRequestMenus();
  initOrderInquiryMenus();
});
