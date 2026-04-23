document.addEventListener('DOMContentLoaded', () => {
// 태그 필터링
  document.querySelectorAll(".faq-cate__item").forEach(btn => {
    btn.addEventListener("click", function () {

      document.querySelectorAll(".faq-cate__item")
        .forEach(b => b.classList.remove("is-active"));

      this.classList.add("is-active");

      const tag = this.dataset.faqTag;

      window.location.href = `/cs/faq?tag=${tag}`;
    });
  });

});
