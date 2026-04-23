'use strict';

const state = {
  replyLength: 0
};

function renderReplyCount() {
  const replyCount = document.querySelector('[data-reply-count]');

  if (replyCount) {
    replyCount.textContent = `${state.replyLength} / 1000`;
  }
}

function updateEditorCount(editor) {
  const input = editor.querySelector('[data-comment-editor-input]');
  const count = editor.querySelector('[data-comment-editor-count]');

  if (!input || !count) {
    return;
  }

  count.textContent = `${input.value.length} / 1000`;
}

function closeEditor(comment) {
  const editor = comment.querySelector('[data-comment-editor]');
  const body = comment.querySelector('[data-comment-body]');
  const message = comment.querySelector('[data-comment-editor-message]');

  if (!editor || !body) {
    return;
  }

  editor.hidden = true;
  body.hidden = false;

  if (message) {
    message.textContent = '';
    message.classList.remove('is-error', 'is-success');
  }
}

function openEditor(comment) {
  document.querySelectorAll('[data-comment-editor]').forEach((editor) => {
    const article = editor.closest('.qnad-comment');
    if (article && article !== comment) {
      closeEditor(article);
    }
  });

  const editor = comment.querySelector('[data-comment-editor]');
  const body = comment.querySelector('[data-comment-body]');
  const input = comment.querySelector('[data-comment-editor-input]');

  if (!editor || !body || !input) {
    return;
  }

  editor.hidden = false;
  body.hidden = true;
  input.focus();
  input.setSelectionRange(input.value.length, input.value.length);
  updateEditorCount(editor);
}

async function saveComment(comment, button) {
  const editor = comment.querySelector('[data-comment-editor]');
  const input = comment.querySelector('[data-comment-editor-input]');
  const message = comment.querySelector('[data-comment-editor-message]');
  const body = comment.querySelector('[data-comment-body]');
  const editedLabel = comment.querySelector('.qnad-comment__edited');
  const csrfInput = document.querySelector('input[name="_csrf"]');
  const updateUrl = button.dataset.updateUrl;
  const content = input ? input.value.trim() : '';

  if (!editor || !input || !message || !body || !updateUrl) {
    return;
  }

  if (!content) {
    message.textContent = '댓글 내용을 입력해 주세요.';
    message.classList.remove('is-success');
    message.classList.add('is-error');
    input.focus();
    return;
  }

  button.disabled = true;
  message.textContent = '수정 내용을 저장하고 있습니다.';
  message.classList.remove('is-error', 'is-success');

  const formData = new URLSearchParams();
  formData.append('content', content);

  try {
    const response = await fetch(updateUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
        'X-Requested-With': 'XMLHttpRequest',
        ...(csrfInput ? { 'X-CSRF-TOKEN': csrfInput.value } : {})
      },
      body: formData.toString()
    });

    if (!response.ok) {
      throw new Error('댓글 수정 요청이 실패했습니다.');
    }

    const result = await response.json();

    body.textContent = result.content;
    input.value = result.content;
    body.hidden = false;
    editor.hidden = true;

    if (editedLabel) {
      editedLabel.textContent = result.editedLabel || '(수정됨)';
      editedLabel.classList.add('is-visible');
    }

    message.textContent = '';
    message.classList.remove('is-error');
    message.classList.add('is-success');
  } catch (error) {
    message.textContent = '댓글 수정 중 문제가 생겼습니다. 다시 시도해 주세요.';
    message.classList.remove('is-success');
    message.classList.add('is-error');
  } finally {
    button.disabled = false;
  }
}

function bindReplyInput() {
  const replyInput = document.querySelector('[data-reply-input]');

  if (!replyInput) {
    return;
  }

  replyInput.addEventListener('input', (event) => {
    state.replyLength = event.target.value.length;
    renderReplyCount();
  });
}

function bindCommentEditors() {
  document.querySelectorAll('[data-comment-editor]').forEach((editor) => {
    updateEditorCount(editor);

    const input = editor.querySelector('[data-comment-editor-input]');
    if (input) {
      input.addEventListener('input', () => updateEditorCount(editor));
    }
  });

  document.querySelectorAll('[data-comment-edit-toggle]').forEach((button) => {
    button.addEventListener('click', () => {
      const comment = button.closest('.qnad-comment');
      if (comment) {
        openEditor(comment);
      }
    });
  });

  document.querySelectorAll('[data-comment-cancel]').forEach((button) => {
    button.addEventListener('click', () => {
      const comment = button.closest('.qnad-comment');
      if (!comment) {
        return;
      }

      const body = comment.querySelector('[data-comment-body]');
      const input = comment.querySelector('[data-comment-editor-input]');

      if (body && input) {
        input.value = body.textContent.trim();
      }

      closeEditor(comment);
      updateEditorCount(comment.querySelector('[data-comment-editor]'));
    });
  });

  document.querySelectorAll('[data-comment-save]').forEach((button) => {
    button.addEventListener('click', () => {
      const comment = button.closest('.qnad-comment');
      if (comment) {
        saveComment(comment, button);
      }
    });
  });
}

function init() {
  const replyInput = document.querySelector('[data-reply-input]');

  state.replyLength = replyInput ? replyInput.value.length : 0;

  bindReplyInput();
  bindCommentEditors();
  renderReplyCount();
}

document.addEventListener('DOMContentLoaded', init);
