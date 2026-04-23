'use strict';

/* 상태 */
const state = {
  notices: []
};

// 렌더링
//function render() {
//  const tableBody = document.querySelector('#noticeBody');
//
//  if (!tableBody) {
//    console.error("noticeBody 없음");
//    return;
//  }
//
//
//// 공지사항 태그 필터링
//document.querySelectorAll(".notice-filter__tab").forEach(btn => {
//  btn.addEventListener("click", function () {
//
//    document.querySelectorAll(".notice-filter__tab")
//      .forEach(b => b.classList.remove("is-active"));
//
//    this.classList.add("is-active");
//
//    const tag = this.dataset.noticeTag;
//
//  window.location.href = `/cs/notice?noticeTag=${tag}`;
//  });
//});


document.addEventListener('DOMContentLoaded', () => {
// 태그 필터링
  document.querySelectorAll(".notice-filter__tab").forEach(btn => {
    btn.addEventListener("click", function () {

      document.querySelectorAll(".notice-filter__tab")
        .forEach(b => b.classList.remove("is-active"));

      this.classList.add("is-active");

      const tag = this.dataset.noticeTag;

      window.location.href = `/cs/notice?tag=${tag}`;
    });
  });
// 공지사항 상세 페이지 이동
  document.querySelectorAll(".notice-table__row").forEach(row => {
    row.addEventListener("click", function () {
      const id = this.dataset.id;
      window.location.href = `/cs/notice/detail/${id}`;
    });
  });
});


