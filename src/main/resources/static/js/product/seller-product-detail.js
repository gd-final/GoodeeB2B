'use strict';

/* ══════════════════════════════════════════
   유틸
   ══════════════════════════════════════════ */
function escHtml(str) {
  return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
}

function showToast(message, type = 'success') {
  const toast = document.createElement('div');
  toast.className = `flash-msg flash-msg--${type}`;
  toast.innerHTML = `
        <i class="fas ${type === 'success' ? 'fa-check-circle' : 'fa-exclamation-circle'}"></i>
        <span>${escHtml(message)}</span>
    `;
  document.body.appendChild(toast);
  setTimeout(() => toast.remove(), 3000);
}

/* ══════════════════════════════════════════
   모달 (hidden 속성 방식)
   ══════════════════════════════════════════ */
function openModal(id)  { const el = document.getElementById(id); if (el) el.hidden = false; }
function closeModal(id) { const el = document.getElementById(id); if (el) el.hidden = true;  }

function bindModalClose() {
  document.querySelectorAll('.modal-backdrop').forEach((el) => {
    el.addEventListener('click', (e) => { if (e.target === el) el.hidden = true; });
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.modal-backdrop').forEach((m) => { m.hidden = true; });
    }
  });
}

/* ══════════════════════════════════════════
   라이트박스
   ══════════════════════════════════════════ */
function openLightbox(src) {
  document.getElementById('lightboxImg').src = src;
  document.getElementById('lightbox').hidden  = false;
}
function closeLightbox() {
  document.getElementById('lightbox').hidden = true;
}

/* ══════════════════════════════════════════
   변경 이력 상세 모달
   ══════════════════════════════════════════ */
function openHistoryModal(idx) {
  const h = (window.PRODUCT_HISTORIES || [])[idx];
  if (!h) return;

  document.getElementById('hModalDate').textContent =
      h.created ? h.created.replace('T', ' ').substring(0, 19) : '-';
  document.getElementById('hModalBy').textContent = h.changedBy || '-';

  const reasonEl  = document.getElementById('hModalReason');
  const reasonTxt = document.getElementById('hModalReasonText');
  if (h.reason) {
    reasonTxt.textContent = h.reason;
    reasonEl.classList.add('is-show');
  } else {
    reasonEl.classList.remove('is-show');
  }

  const itemsEl = document.getElementById('hModalItems');
  if (!h.items || h.items.length === 0) {
    itemsEl.innerHTML = '<p style="color:var(--p-muted);font-size:13px;">변경 내용이 없습니다.</p>';
  } else {
    itemsEl.innerHTML = h.items.map((ch) => `
      <div class="history-detail-item">
        <div class="history-detail-col">${escHtml(ch.targetColumn ?? '-')}</div>
        <div class="history-detail-values">
          <span class="history-detail-before">${escHtml(ch.valueBefore ?? '(없음)')}</span>
          <i class="fas fa-arrow-right history-detail-arrow"></i>
          <span class="history-detail-after">${escHtml(ch.valueAfter ?? '(없음)')}</span>
        </div>
      </div>
    `).join('');
  }

  openModal('historyModal');
}

/* ══════════════════════════════════════════
   옵션 그룹 렌더링 (조합 제외)
   ══════════════════════════════════════════ */
function renderOptions() {
  const container = document.getElementById('optionGroupContainer');
  const groups    = window.PRODUCT_OPTION_GROUPS || [];
  if (!container || groups.length === 0) return;

  const productId = document.getElementById('productId')?.value;

  // 그룹 렌더링
  const groupHtml = groups.map(g => `
        <div class="option-group-box">
            <div class="option-group-box__title">
                <i class="fas fa-tag" style="margin-right:6px;"></i>
                ${escHtml(g.groupName)}
                <button type="button"
                        class="btn-opt-group-toggle ${g.isAvailable ? '' : 'btn-opt-detail-toggle--off'}"
                        data-group-id="${g.id}"
                        data-available="${g.isAvailable}"
                        style="margin-left:10px; font-size:12px;">
                    <i class="fas ${g.isAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}"></i>
                    ${g.isAvailable ? '그룹 활성' : '그룹 비활성'}
                </button>
            </div>
            <div class="option-group-box__values">
                <table class="detail-table">
                    <thead>
                        <tr>
                            <th>옵션값</th>
                            <th>추가금액</th>
                            <th>사용 여부</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${(g.values || []).map(v => `
                            <tr>
                                <td>${escHtml(v.value)}</td>
                                <td>${v.addPrice > 0
      ? '+' + Number(v.addPrice).toLocaleString('ko-KR') + ' 원'
      : '<span style="color:var(--p-muted)">-</span>'
  }</td>
                                <td>
                                    <button type="button"
                                            class="btn-opt-value-toggle ${v.isAvailable ? '' : 'btn-opt-detail-toggle--off'}"
                                            data-value-id="${v.id}"
                                            data-available="${v.isAvailable}">
                                        <i class="fas ${v.isAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}"></i>
                                        ${v.isAvailable ? '활성' : '비활성'}
                                    </button>
                                </td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            </div>
        </div>
    `).join('');

  container.innerHTML = groupHtml;

  // 그룹 토글
  container.querySelectorAll('.btn-opt-group-toggle').forEach(btn => {
    btn.addEventListener('click', async () => {
      const groupId      = btn.dataset.groupId;
      const isAvailable  = btn.dataset.available === 'true';
      const newAvailable = !isAvailable;
      try {
        const res = await fetch(
            `/mypage/products/${productId}/option-groups/${groupId}/availability?isAvailable=${newAvailable}`,
            { method: 'POST', headers: { 'X-CSRF-TOKEN': csrfToken } }
        );
        if (!res.ok) throw new Error('실패');

        // 그룹 버튼 업데이트
        btn.dataset.available = String(newAvailable);
        btn.className = `btn-opt-group-toggle ${newAvailable ? '' : 'btn-opt-detail-toggle--off'}`;
        btn.innerHTML = `<i class="fas ${newAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}"></i> ${newAvailable ? '그룹 활성' : '그룹 비활성'}`;

        // 하위 값 버튼도 같이 업데이트
        const groupBox = btn.closest('.option-group-box');
        groupBox.querySelectorAll('.btn-opt-value-toggle').forEach(vBtn => {
          vBtn.dataset.available = String(newAvailable);
          vBtn.className = `btn-opt-value-toggle ${newAvailable ? '' : 'btn-opt-detail-toggle--off'}`;
          vBtn.innerHTML = `<i class="fas ${newAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}"></i> ${newAvailable ? '활성' : '비활성'}`;
        });
      } catch {
        showToast('그룹 상태 변경에 실패했습니다.', 'error');
      }
    });
  });

  // 값 토글
  container.querySelectorAll('.btn-opt-value-toggle').forEach(btn => {
    btn.addEventListener('click', async () => {
      const valueId      = btn.dataset.valueId;
      const isAvailable  = btn.dataset.available === 'true';
      const newAvailable = !isAvailable;
      try {
        const res = await fetch(
            `/mypage/products/${productId}/option-values/${valueId}/availability?isAvailable=${newAvailable}`,
            { method: 'POST', headers: { 'X-CSRF-TOKEN': csrfToken } }
        );
        if (!res.ok) throw new Error('실패');
        btn.dataset.available = String(newAvailable);
        btn.className = `btn-opt-value-toggle ${newAvailable ? '' : 'btn-opt-detail-toggle--off'}`;
        btn.innerHTML = `<i class="fas ${newAvailable ? 'fa-toggle-on' : 'fa-toggle-off'}"></i> ${newAvailable ? '활성' : '비활성'}`;
      } catch {
        showToast('옵션 값 상태 변경에 실패했습니다.', 'error');
      }
    });
  });
}

/* ══════════════════════════════════════════
   갤러리 슬라이더
   ══════════════════════════════════════════ */
let galleryImages = [];
let galleryIndex  = 0;

function openGallery(type) {
  openGalleryAt(type, 0);
}

function openGalleryAt(type, idx) {
  const items = document.querySelectorAll(`.img-gallery__item[data-gallery="${type}"]`);
  galleryImages = Array.from(items).map(el => el.dataset.src);
  if (galleryImages.length === 0) return;

  galleryIndex = parseInt(idx, 10) || 0;
  updateGallerySlider();
  document.getElementById('galleryModal').hidden = false;
}

function closeGallery() {
  document.getElementById('galleryModal').hidden = true;
}

function galleryPrev() {
  galleryIndex = (galleryIndex - 1 + galleryImages.length) % galleryImages.length;
  updateGallerySlider();
}

function galleryNext() {
  galleryIndex = (galleryIndex + 1) % galleryImages.length;
  updateGallerySlider();
}

function updateGallerySlider() {
  document.getElementById('gallerySliderImg').src           = galleryImages[galleryIndex];
  document.getElementById('galleryCurrentIdx').textContent  = galleryIndex + 1;
  document.getElementById('galleryTotalCount').textContent  = galleryImages.length;

  const prevBtn = document.querySelector('.gallery-slider__nav--prev');
  const nextBtn = document.querySelector('.gallery-slider__nav--next');
  const single  = galleryImages.length <= 1;
  if (prevBtn) prevBtn.style.display = single ? 'none' : '';
  if (nextBtn) nextBtn.style.display = single ? 'none' : '';
}

/* ══════════════════════════════════════════
   초기화
   ══════════════════════════════════════════ */
document.addEventListener('DOMContentLoaded', () => {
  bindModalClose();
  renderOptions();

  document.addEventListener('keydown', (e) => {
    const gallery = document.getElementById('galleryModal');
    if (!gallery?.hidden) {
      if (e.key === 'ArrowLeft')  galleryPrev();
      if (e.key === 'ArrowRight') galleryNext();
      if (e.key === 'Escape')     closeGallery();
    }
  });
});