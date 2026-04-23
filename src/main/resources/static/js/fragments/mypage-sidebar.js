'use strict';

function initMypageSidebar() {
    const groups = document.querySelectorAll('.nav-group');
    const currentPath = window.location.pathname;

    // 1. 현재 URL과 일치하는 링크가 있는 그룹 찾기
    let activeGroup = null;
    document.querySelectorAll('.nav-group__item').forEach((item) => {
        const href = item.getAttribute('href');
        if (href && currentPath === href) {
            item.classList.add('is-active');
            item.setAttribute('aria-current', 'page');
            activeGroup = item.closest('.nav-group');
        }
    });

    // 2. 모든 그룹을 순회하면서 초기 상태 설정
    groups.forEach((group) => {
        const toggle = group.querySelector('.nav-group__toggle');
        const body = group.querySelector('.nav-group__body');
        if (!toggle || !body) return;

        // 활성 그룹만 열고, 나머지는 닫기
        const shouldOpen = (group === activeGroup);
        group.classList.toggle('is-open', shouldOpen);
        toggle.setAttribute('aria-expanded', String(shouldOpen));
        body.hidden = !shouldOpen;

        // 클릭 시 토글
        toggle.addEventListener('click', () => {
            const opened = group.classList.contains('is-open');
            group.classList.toggle('is-open', !opened);
            toggle.setAttribute('aria-expanded', String(!opened));
            body.hidden = opened;
        });
    });
}

document.addEventListener('DOMContentLoaded', initMypageSidebar);