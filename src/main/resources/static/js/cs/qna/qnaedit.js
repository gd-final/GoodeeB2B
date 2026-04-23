'use strict';

const MAX_QNA_FILES = 3;

const state = {
  titleLength: 0,
  contentLength: 0,
  agreed: true,
  emailAlarm: true,
  nextFileIndex: 2
};

function render() {
  const titleCounter = document.querySelector('[data-title-counter]');
  const contentCounter = document.querySelector('[data-content-counter]');
  const submitButton = document.querySelector('[data-submit-button]');
  const replyEmail = document.querySelector('[data-reply-email]');

  if (titleCounter) {
    titleCounter.textContent = `${state.titleLength} / 100`;
  }

  if (contentCounter) {
    contentCounter.textContent = `${state.contentLength} / 1000`;
  }

  if (replyEmail) {
    replyEmail.disabled = !state.emailAlarm;
  }

  if (submitButton) {
    submitButton.disabled = !state.agreed;
  }
}

function setFileMessage(text) {
  const message = document.querySelector('[data-file-message]');
  if (!message) {
    return;
  }

  message.textContent = text;
  message.classList.toggle('is-visible', Boolean(text));
}

function getDeleteContainer() {
  return document.getElementById('deleteFileIdContainer');
}

function getNewUploadList() {
  return document.getElementById('qnaFileUploadList');
}

function getNewRows() {
  const list = getNewUploadList();
  return list ? Array.from(list.querySelectorAll('.qna-file-row')) : [];
}

function getExistingRows() {
  return Array.from(document.querySelectorAll('[data-existing-file-id]'));
}

function getAddButton() {
  return document.getElementById('qnaAddFileBtn');
}

function getActiveFileCount() {
  const existingCount = getExistingRows().length;
  const newCount = getNewRows().filter((row) => {
    const input = row.querySelector('.qna-file-input');
    return Boolean(input);
  }).length;

  return existingCount + newCount;
}

function updateChipLabel(row) {
  const input = row.querySelector('.qna-file-input');
  const name = row.querySelector('.qna-file-chip__name');
  const chip = row.querySelector('.qna-file-chip');
  const file = input && input.files ? input.files[0] : null;

  if (!name || !chip) {
    return;
  }

  name.textContent = file ? file.name : '파일 선택';
  chip.classList.toggle('is-filled', Boolean(file));
}

function syncRemoveButtons() {
  const rows = getNewRows();

  rows.forEach((row, index) => {
    const removeButton = row.querySelector('.qna-file-remove');
    if (!removeButton) {
      return;
    }

    removeButton.disabled = rows.length === 1 && getExistingRows().length === 0 && index === 0;
  });
}

function ensureUploadRowState() {
  const list = getNewUploadList();
  const addButton = getAddButton();

  if (!list || !addButton) {
    return;
  }

  const existingCount = getExistingRows().length;
  const rows = getNewRows();
  const isFull = existingCount >= MAX_QNA_FILES;

  if (isFull) {
    rows.forEach((row) => row.remove());
    list.classList.add('is-hidden');
    addButton.disabled = true;
    addButton.setAttribute('aria-disabled', 'true');
    return;
  }

  list.classList.remove('is-hidden');
  addButton.disabled = false;
  addButton.setAttribute('aria-disabled', 'false');

  if (rows.length === 0) {
    list.appendChild(createFileRow());
  }
}

function bindNewRow(row) {
  const input = row.querySelector('.qna-file-input');
  const removeButton = row.querySelector('.qna-file-remove');

  if (input) {
    input.addEventListener('change', () => {
      updateChipLabel(row);
      setFileMessage('');
    });
  }

  if (removeButton) {
    removeButton.addEventListener('click', () => {
      const rows = getNewRows();

      if (rows.length === 1 && getExistingRows().length === 0) {
        if (input) {
          input.value = '';
        }
        updateChipLabel(row);
      } else {
        row.remove();
      }

      ensureUploadRowState();
      syncRemoveButtons();
      setFileMessage('');
    });
  }

  updateChipLabel(row);
}

function createFileRow() {
  const row = document.createElement('div');
  const inputId = `qnaAttachment${state.nextFileIndex}`;
  state.nextFileIndex += 1;

  row.className = 'qna-file-row';
  row.innerHTML = `
    <label class="qna-file-chip" for="${inputId}" tabindex="0">
      <span class="qna-file-chip__name">파일 선택</span>
    </label>
    <input class="qna-file-input" id="${inputId}" name="attachments" type="file">
    <button aria-label="파일 제거" class="qna-file-delete qna-file-remove" type="button">×</button>
  `;

  bindNewRow(row);
  return row;
}

function appendDeleteInput(fileId) {
  const container = getDeleteContainer();
  if (!container || container.querySelector(`[value="${fileId}"]`)) {
    return;
  }

  const input = document.createElement('input');
  input.type = 'hidden';
  input.name = 'deleteFileIds';
  input.value = fileId;
  container.appendChild(input);
}

function bindExistingRows() {
  getExistingRows().forEach((row) => {
    const deleteButton = row.querySelector('.qna-file-delete--saved');
    if (!deleteButton) {
      return;
    }

    deleteButton.addEventListener('click', () => {
      appendDeleteInput(deleteButton.dataset.fileId);
      row.remove();
      ensureUploadRowState();
      syncRemoveButtons();
      setFileMessage('');
    });
  });
}

function bindFileRows() {
  const list = getNewUploadList();
  const addButton = document.getElementById('qnaAddFileBtn');

  if (!list || !addButton) {
    return;
  }

  getNewRows().forEach(bindNewRow);
  bindExistingRows();
  ensureUploadRowState();
  syncRemoveButtons();

  addButton.addEventListener('click', () => {
    if (getActiveFileCount() >= MAX_QNA_FILES) {
      setFileMessage('파일을 더이상 추가할 수 없습니다');
      return;
    }

    setFileMessage('');
    list.appendChild(createFileRow());
    ensureUploadRowState();
    syncRemoveButtons();
  });
}

function bindEvents() {
  const titleInput = document.querySelector('[data-title-input]');
  const contentInput = document.querySelector('[data-content-input]');
  const agreePolicy = document.querySelector('[data-agree-policy]');
  const emailAlarm = document.querySelector('[data-email-alarm]');

  if (titleInput) {
    titleInput.addEventListener('input', (event) => {
      state.titleLength = event.target.value.length;
      render();
    });
  }

  if (contentInput) {
    contentInput.addEventListener('input', (event) => {
      state.contentLength = event.target.value.length;
      render();
    });
  }

  if (agreePolicy) {
    agreePolicy.addEventListener('change', (event) => {
      state.agreed = event.target.checked;
      render();
    });
  }

  if (emailAlarm) {
    emailAlarm.addEventListener('change', (event) => {
      state.emailAlarm = event.target.checked;
      render();
    });
  }
}

function init() {
  const titleInput = document.querySelector('[data-title-input]');
  const contentInput = document.querySelector('[data-content-input]');
  const agreePolicy = document.querySelector('[data-agree-policy]');
  const emailAlarm = document.querySelector('[data-email-alarm]');

  state.titleLength = titleInput ? titleInput.value.length : 0;
  state.contentLength = contentInput ? contentInput.value.length : 0;
  state.agreed = agreePolicy ? agreePolicy.checked : false;
  state.emailAlarm = emailAlarm ? emailAlarm.checked : false;

  bindEvents();
  bindFileRows();
  render();
}

document.addEventListener('DOMContentLoaded', init);
