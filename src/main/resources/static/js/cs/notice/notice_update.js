'use strict';

const state = { titleLength: 0, summaryLength: 0, contentLength: 0 };
let noticeEditor;

function stripHtml(value) {
  const temp = document.createElement('div');
  temp.innerHTML = value || '';
  return (temp.textContent || temp.innerText || '').trim();
}

function render() {
  const titleCounter = document.querySelector('[data-title-counter]');
  const summaryCounter = document.querySelector('[data-summary-counter]');
  const contentCounter = document.querySelector('[data-content-counter]');
  if (titleCounter) titleCounter.textContent = `${state.titleLength} / 120`;
  if (summaryCounter) summaryCounter.textContent = `${state.summaryLength} / 160`;
  if (contentCounter) contentCounter.textContent = `${state.contentLength} / 3000`;
}

function bindEvents() {
  const titleInput = document.querySelector('[data-title-input]');
  const summaryInput = document.querySelector('[data-summary-input]');
  const contentInput = document.querySelector('[data-content-input]');

  if (titleInput) titleInput.addEventListener('input', (event) => { state.titleLength = event.target.value.length; render(); });
  if (summaryInput) summaryInput.addEventListener('input', (event) => { state.summaryLength = event.target.value.length; render(); });
  if (contentInput) contentInput.addEventListener('input', (event) => { state.contentLength = event.target.value.length; render(); });
}

function bindCkEditor() {
  const textarea = document.querySelector('[data-content-input]');
  const form = document.querySelector('.noticex-form');

  if (!textarea) return;
  ClassicEditor.create(textarea)
    .then((editor) => {
      noticeEditor = editor;

      const syncEditor = () => {
        const data = editor.getData();
        textarea.value = data;
        state.contentLength = stripHtml(data).length;
        render();
      };

      editor.model.document.on('change:data', syncEditor);
      form?.addEventListener('submit', syncEditor);
      syncEditor();
    })
    .catch((error) => {
      console.error(error);
    });
}

function bindFileRows() {
  const list = document.getElementById('fileUploadList');
  const addBtn = document.getElementById('addFileBtn');
  const deleteFileIdContainer = document.getElementById('deleteFileIdContainer');
  if (!list || !addBtn) return;

  let rowSeq = list.querySelectorAll('.notice-file-row').length;

  function updateRowState(row) {
    const input = row.querySelector('.notice-file-input');
    const chip = row.querySelector('.notice-file-chip');
    const name = row.querySelector('.notice-file-chip__name');
    if (!input || !chip || !name) return;

    const file = input.files && input.files[0];
    if (file) {
      name.textContent = file.name;
      chip.classList.add('is-filled');
    } else {
      name.textContent = '파일 선택';
      chip.classList.remove('is-filled');
    }
  }

  function removeRow(row) {
    const rows = list.querySelectorAll('.notice-file-row');
    const input = row.querySelector('.notice-file-input');
    if (rows.length === 1) {
      if (input) input.value = '';
      updateRowState(row);
      return;
    }
    row.remove();
  }

  function bindRow(row) {
    const input = row.querySelector('.notice-file-input');
    const chip = row.querySelector('.notice-file-chip');
    const removeBtn = row.querySelector('.notice-file-remove');

    input?.addEventListener('change', () => updateRowState(row));
    chip?.addEventListener('keydown', (event) => {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        input?.click();
      }
    });
    removeBtn?.addEventListener('click', () => removeRow(row));
    updateRowState(row);
  }

  function createRow() {
    rowSeq += 1;
    const inputId = `noticeAttachment${rowSeq}`;
    const row = document.createElement('div');
    row.className = 'notice-file-row';
    row.innerHTML = `
      <label class="notice-file-chip" for="${inputId}" tabindex="0">
        <span class="notice-file-chip__name">파일 선택</span>
      </label>
      <input type="file" name="attachments" class="notice-file-input" id="${inputId}">
      <button type="button" class="notice-file-delete notice-file-remove" aria-label="파일 제거">×</button>
    `;
    bindRow(row);
    return row;
  }

  list.querySelectorAll('.notice-file-row').forEach((row, index) => {
    const input = row.querySelector('.notice-file-input');
    const chip = row.querySelector('.notice-file-chip');
    if (input && !input.id) input.id = `noticeAttachment${index + 1}`;
    if (chip && input) chip.setAttribute('for', input.id);
    bindRow(row);
  });

  addBtn.addEventListener('click', () => list.appendChild(createRow()));

  document.querySelectorAll('[data-existing-file-id]').forEach((button) => {
    button.addEventListener('click', () => {
      const fileId = button.getAttribute('data-existing-file-id');
      const row = button.closest('.notice-file-row');
      if (!fileId || !row || !deleteFileIdContainer) return;

      const hiddenInput = document.createElement('input');
      hiddenInput.type = 'hidden';
      hiddenInput.name = 'deleteFileIds';
      hiddenInput.value = fileId;
      deleteFileIdContainer.appendChild(hiddenInput);
      row.remove();
    });
  });
}

function init() {
  const titleInput = document.querySelector('[data-title-input]');
  const summaryInput = document.querySelector('[data-summary-input]');
  const contentInput = document.querySelector('[data-content-input]');
  state.titleLength = titleInput ? titleInput.value.length : 0;
  state.summaryLength = summaryInput ? summaryInput.value.length : 0;
  state.contentLength = contentInput ? contentInput.value.length : 0;
  bindEvents();
  bindCkEditor();
  bindFileRows();
  render();
}

document.addEventListener('DOMContentLoaded', init);
