/**
 * resend-email.js
 * 의미:
 * - 이메일 인증 재발송 페이지의 동작(재발송 API 호출, 쿨다운 카운터, 성공 알림)을 제어합니다.
 *
 * 경로 메모:
 * - 폴더 구조를 바꾸면 아래 HTML 스크립트 경로를 함께 수정해야 합니다.
 *   <script src="js/resend-email.js"></script>
 */
'use strict';

(() => {
  if (window.__goodeeResendEmailInitialized) return;
  window.__goodeeResendEmailInitialized = true;

  const RESEND_API_URL = '/auth/resend/email';
  const COOLDOWN_SEC   = 60;

  const btn          = document.getElementById('resendBtn');
  const successMsg   = document.getElementById('resendSuccessMsg');
  const successEmail = document.getElementById('resendSuccessEmail');
  const cooldownMsg  = document.getElementById('resendCooldownMsg');
  const cooldownSec  = document.getElementById('resendCooldownSec');
  const userEmail    = document.getElementById('resendUserEmail');

  if (!btn) return;

  let cooldownTimer = null;

  function startCooldown() {
    let remaining = COOLDOWN_SEC;

    btn.disabled = true;
    cooldownMsg.classList.add('is-visible');
    cooldownSec.textContent = remaining;

    cooldownTimer = setInterval(() => {
      remaining -= 1;
      cooldownSec.textContent = remaining;

      if (remaining <= 0) {
        clearInterval(cooldownTimer);
        cooldownTimer = null;
        btn.disabled = false;
        cooldownMsg.classList.remove('is-visible');
      }
    }, 1000);
  }

  async function handleResend() {
    if (cooldownTimer) return;

    btn.classList.add('is-loading');
    btn.disabled = true;
    successMsg.classList.remove('is-visible');

    try {
      const email = userEmail?.textContent?.trim(); // span이므로 value 아님
      if (!email) {
        throw new Error('email not found in DOM');
      }

      const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
      const response = await axios.post('/api/auth/resend/verify/email',
                {
                    "email": email
                },
                {
                    headers: {
                        "X-CSRF-TOKEN": csrfToken
                    }
                }
      );

      if (!response || !response.status === 200) throw new Error(`HTTP ${res.status}`);

      successEmail.textContent = email;
      successMsg.classList.add('is-visible');
      startCooldown();

    } catch (err) {
      console.error('[resend-email] 재발송 실패:', err);
      btn.disabled = false;
      alert('메일 발송 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.');
    } finally {
      btn.classList.remove('is-loading');
    }
  }

  function initResendEmail() {
    btn.addEventListener('click', handleResend);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initResendEmail, { once: true });
  } else {
    initResendEmail();
  }
})();
