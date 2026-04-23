/**
 * quick.js
 * 의미:
 * - quick fragment 동작(TOP 버튼 노출/스크롤, 1:1 문의 모달 탭/열기/닫기)을 제어합니다.
 * - 대화 탭: 관리자 문의 채팅(INQUIRY) 목록 + 실시간 WebSocket 채팅 통합
 * - 새 문의하기: /mypage/chat/inquiry 리다이렉트
 * - 비로그인 대화 탭 접근 시 로그인 유도 안내
 *
 * 경로 메모:
 * - 폴더 구조를 바꾸면 아래 HTML 스크립트 경로를 함께 수정해야 합니다.
 *   <script src="js/fragments/quick.js"></script>
 */
'use strict';

(() => {
  if (window.__goodeeQuickInitialized) return;
  window.__goodeeQuickInitialized = true;

  const RECENT_PRODUCTS_KEY    = 'goodee_recent_products';
  const RECENT_PREVIEW_COUNT   = 3;
  const INQUIRY_PAGE_URL       = '/mypage/chat/inquiry';
  const INQUIRY_ROOM_PAGE_SIZE = 20;
  const QUICK_MAX_MESSAGES     = 50;

  const hasQuickUI = document.querySelector('.quick-side') || document.getElementById('quickChatModal');
  if (!hasQuickUI) return;

  /* ─── 로그인 상태 ─── */
  const isLoggedIn = document.getElementById('isLoggedIn')?.value === 'true';

  /* ─── CSRF ─── */
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content
    || document.querySelector('input[name="_csrf"]')?.value
    || '';

  /* ─── 상태 ─── */
  const state = {
    quickMenu: { showTop: false, recentStartIndex: 0 },
    chat: {
      open: false,
      tab: 'home',
      conversationView: 'list', // 'list' | 'thread'
      currentRoom: null,
      rooms: [],
      roomListPage: 0,
      roomListHasMore: true,
      isLoadingRoomList: false,
      stompClient: null,
      _roomSub: null,
      _itemsSub: null,
      _errorSub: null,
    },
  };

  /* ════════════════════════════════════════════════════════
     ① QUICK MENU — TOP 버튼
  ════════════════════════════════════════════════════════ */
  function renderQuickMenu() {
    const topBtn = document.getElementById('quickTopBtn');
    if (!topBtn) return;
    topBtn.classList.toggle('is-visible', state.quickMenu.showTop);
  }

  /* ════════════════════════════════════════════════════════
     ② 최근 본 상품
  ════════════════════════════════════════════════════════ */
  function getRecentProducts() {
    try {
      const parsed = JSON.parse(localStorage.getItem(RECENT_PRODUCTS_KEY) || '[]');
      return Array.isArray(parsed) ? parsed.filter((item) => item && item.uri) : [];
    } catch { return []; }
  }

  function createRecentEntry(item) {
    const link = document.createElement('a');
    link.className = 'quick-side__recent-entry';
    link.href = item.uri;
    link.setAttribute('aria-label', `최근 본 상품 ${item.productId} 상세 보기`);
    const thumb = document.createElement('span');
    thumb.className = 'quick-side__recent-entry-thumb';
    if (item?.mainImgPath) {
      thumb.style.backgroundImage = `url("${item.mainImgPath}")`;
    } else {
      const icon = document.createElement('i');
      icon.className = 'fas fa-box';
      icon.setAttribute('aria-hidden', 'true');
      thumb.appendChild(icon);
    }
    link.appendChild(thumb);
    return link;
  }

  function clampRecentStartIndex(length) {
    const maxStart = Math.max(length - RECENT_PREVIEW_COUNT, 0);
    state.quickMenu.recentStartIndex = Math.max(0, Math.min(state.quickMenu.recentStartIndex, maxStart));
  }

  function renderRecentProducts() {
    const recentWrap    = document.querySelector('.quick-side__recent');
    const recentTrigger = document.getElementById('quickRecentTrigger');
    const recentStack   = recentWrap?.querySelector('.quick-side__recent-stack');
    const recentLabel   = recentWrap?.querySelector('.quick-side__recent-label');
    const recentList    = document.getElementById('quickRecentList');
    const prevBtn       = document.getElementById('quickRecentPrevBtn');
    const nextBtn       = document.getElementById('quickRecentNextBtn');
    const recentPanel   = document.getElementById('quickRecentPanel');
    if (!recentWrap || !recentTrigger || !recentStack || !recentLabel || !recentList || !prevBtn || !nextBtn || !recentPanel) return;

    const recentProducts = getRecentProducts();
    if (!recentProducts.length) {
      recentTrigger.href = '#';
      recentTrigger.setAttribute('aria-label', '최근 본 상품');
      recentLabel.textContent = '최근본상품';
      recentList.innerHTML = '';
      prevBtn.disabled = true;
      nextBtn.disabled = true;
      recentPanel.setAttribute('aria-hidden', 'true');
      return;
    }

    clampRecentStartIndex(recentProducts.length);
    recentList.innerHTML = '';
    recentProducts
      .slice(state.quickMenu.recentStartIndex, state.quickMenu.recentStartIndex + RECENT_PREVIEW_COUNT)
      .forEach((item) => recentList.appendChild(createRecentEntry(item)));

    recentTrigger.href = recentProducts[0]?.uri || '#';
    recentTrigger.setAttribute('aria-label', `최근 본 상품 ${recentProducts.length}개`);
    recentLabel.textContent = `최근본상품 ${recentProducts.length}`;
    prevBtn.disabled = state.quickMenu.recentStartIndex === 0;
    nextBtn.disabled = state.quickMenu.recentStartIndex + RECENT_PREVIEW_COUNT >= recentProducts.length;
    recentPanel.setAttribute('aria-hidden', 'false');
  }

  function bindRecentEvents() {
    const recentTrigger = document.getElementById('quickRecentTrigger');
    const prevBtn = document.getElementById('quickRecentPrevBtn');
    const nextBtn = document.getElementById('quickRecentNextBtn');

    recentTrigger?.addEventListener('click', (e) => {
      if (recentTrigger.getAttribute('href') === '#') e.preventDefault();
    });
    prevBtn?.addEventListener('click', (e) => {
      e.preventDefault(); e.stopPropagation();
      state.quickMenu.recentStartIndex -= 1;
      renderRecentProducts();
    });
    nextBtn?.addEventListener('click', (e) => {
      e.preventDefault(); e.stopPropagation();
      state.quickMenu.recentStartIndex += 1;
      renderRecentProducts();
    });
  }

  /* ════════════════════════════════════════════════════════
     ③ 채팅 모달 — 뷰 렌더링
  ════════════════════════════════════════════════════════ */
  function renderChatModal() {
    const modal            = document.getElementById('quickChatModal');
    const trigger          = document.getElementById('quickChatBtn');
    const homeView         = document.getElementById('quickChatHomeView');
    const conversationView = document.getElementById('quickChatConversationView');
    const conversationEmpty= document.getElementById('quickChatConversationEmpty');
    const threadView       = document.getElementById('quickChatThreadView');
    if (!modal || !trigger || !homeView || !conversationView || !conversationEmpty || !threadView) return;

    const isConversation = state.chat.tab === 'conversation';
    const isThread       = isConversation && state.chat.conversationView === 'thread';
    const isList         = isConversation && state.chat.conversationView === 'list';

    modal.classList.toggle('is-open', state.chat.open);
    modal.setAttribute('aria-hidden', String(!state.chat.open));
    trigger.setAttribute('aria-expanded', String(state.chat.open));

    homeView.classList.toggle('is-active', !isConversation);
    conversationView.classList.toggle('is-active', isConversation);
    conversationEmpty.classList.toggle('is-active', isList);
    threadView.classList.toggle('is-active', isThread);

    modal.querySelectorAll('[data-chat-tab]').forEach((tabBtn) => {
      const active = tabBtn.dataset.chatTab === state.chat.tab;
      tabBtn.classList.toggle('is-active', active);
      tabBtn.setAttribute('aria-pressed', String(active));
    });
  }

  /* ════════════════════════════════════════════════════════
     ④ 열기 / 닫기 / 탭 전환
  ════════════════════════════════════════════════════════ */
  function openChat(tab) {
    state.chat.open = true;
    state.chat.tab  = tab === 'conversation' ? 'conversation' : 'home';
    if (state.chat.tab === 'conversation') handleConversationTabOpen();
    renderChatModal();
  }

  function closeChat() {
    state.chat.open             = false;
    state.chat.tab              = 'home';
    state.chat.conversationView = 'list';
    state.chat.currentRoom      = null;
    renderChatModal();
  }

  function setChatTab(tab) {
    if(tab === 'conversation' && state.chat.tab === tab) return;
    state.chat.tab = tab === 'conversation' ? 'conversation' : 'home';
    if (state.chat.tab === 'conversation') {
      handleConversationTabOpen();
    } else {
      state.chat.conversationView = 'list';
      state.chat.currentRoom      = null;
    }
    renderChatModal();
  }

  /* ════════════════════════════════════════════════════════
     ⑤ 대화 탭 진입 처리
  ════════════════════════════════════════════════════════ */
  function handleConversationTabOpen() {
    if (!isLoggedIn) {
      renderLoginGuide();
      return;
    }
    state.chat.conversationView = 'list';
    renderConversationListSkeleton();
    connectQuickWebSocket();
    fetchQuickRoomList(true);
  }

  /* ════════════════════════════════════════════════════════
     ⑥ 비로그인 안내
  ════════════════════════════════════════════════════════ */
  function renderLoginGuide() {
    state.chat.conversationView = 'list';
    const empty = document.getElementById('quickChatConversationEmpty');
    if (!empty) return;
    empty.innerHTML = `
      <div class="quick-chat-conversation__head">
        <strong class="quick-chat-conversation__title">대화</strong>
      </div>
      <div class="quick-chat-login-guide">
        <div class="quick-chat-login-guide__icon" aria-hidden="true">
          <i class="fas fa-lock"></i>
        </div>
        <p class="quick-chat-login-guide__text">로그인 후 이용 가능합니다</p>
        <p class="quick-chat-login-guide__sub">로그인하시면 관리자와 실시간으로<br>문의하실 수 있습니다.</p>
        <a href="/auth/login" class="quick-chat-login-guide__btn">로그인하기</a>
      </div>
    `;
  }

  /* ════════════════════════════════════════════════════════
     ⑦ 대화 목록 뷰 (스켈레톤 → 실데이터)
  ════════════════════════════════════════════════════════ */
  function renderConversationListSkeleton() {
    const empty = document.getElementById('quickChatConversationEmpty');
    if (!empty) return;
    empty.innerHTML = `
      <div class="quick-chat-conversation__head">
        <strong class="quick-chat-conversation__title">대화</strong>
        <a href="${INQUIRY_PAGE_URL}" class="quick-chat-goto-full" title="전체 문의 페이지" aria-label="전체 문의 페이지로 이동">
          <i class="fas fa-external-link-alt" aria-hidden="true"></i>
        </a>
      </div>
      <ul class="quick-chat-room-list" id="quickChatRoomList" role="list">
        <li class="quick-chat-room-list__loading">불러오는 중...</li>
      </ul>
      <div class="quick-chat-conversation__footer">
        <button type="button" class="quick-chat-conversation__new" id="quickChatNewInquiryBtn">
          새 문의하기 <i class="fas fa-paper-plane" aria-hidden="true"></i>
        </button>
      </div>
    `;
    document.getElementById('quickChatNewInquiryBtn')?.addEventListener('click', () => {
      window.location.href = INQUIRY_PAGE_URL;
    });
  }

  /* ════════════════════════════════════════════════════════
     ⑧ 채팅방 목록 API 조회
  ════════════════════════════════════════════════════════ */
  function fetchQuickRoomList(reset = true) {
    if (state.chat.isLoadingRoomList) return;
    if (!reset && !state.chat.roomListHasMore) return;

    if (reset) {
      state.chat.roomListPage    = 0;
      state.chat.roomListHasMore = true;
      state.chat.rooms           = [];
    }

    state.chat.isLoadingRoomList = true;

    axios.get('/api/chat/rooms/inquiry', {
      params: { page: state.chat.roomListPage, size: INQUIRY_ROOM_PAGE_SIZE }
    })
      .then((res) => {
        const raw     = res.data?.data;
        const list    = raw?.content || [];
        const hasNext = raw?.hasNext ?? false;

        const normalized = list.map(normalizeQuickRoom);
        state.chat.rooms           = reset ? normalized : state.chat.rooms.concat(normalized);
        state.chat.roomListHasMore = hasNext;
        state.chat.roomListPage   += 1;

        renderQuickRoomList();
      })
      .catch((err) => {
        console.error('[quick.js] 채팅 목록 조회 실패:', err);
        const listEl = document.getElementById('quickChatRoomList');
        if (listEl) listEl.innerHTML = '<li class="quick-chat-room-list__error">목록을 불러오지 못했습니다.</li>';
      })
      .finally(() => {
        state.chat.isLoadingRoomList = false;
      });
  }

  function normalizeQuickRoom(dto) {

    return {
      roomId:            dto.chatId           ?? null,
      encryptedChatId:   dto.encryptChatId    ?? null,
      inquiryType:       dto.inquiryType       || '',
      productName:       dto.productName       || '',
      lastMessage:       dto.lastMessage       || '',
      lastMessageTime:   dto.lastMessageTime   || null,
      closed:            dto.closed === true,
      lastReadMessageId: dto.lastReadMessageId ?? null,
      lastMessageId:     dto.lastMessageId     ?? null,
      hasUnread: !!dto.lastMessageId && dto.lastReadMessageId !== dto.lastMessageId,
    };
  }

  function renderQuickRoomList() {
    const listEl = document.getElementById('quickChatRoomList');
    if (!listEl) return;

    if (!state.chat.rooms.length) {
      listEl.innerHTML = '<li class="quick-chat-room-list__empty">아직 문의 내역이 없습니다.</li>';
      return;
    }

    listEl.innerHTML = '';
    [...state.chat.rooms]
      .sort((a, b) => new Date(b.lastMessageTime || 0) - new Date(a.lastMessageTime || 0))
      .forEach((room) => listEl.appendChild(buildQuickRoomItem(room)));
  }

  function buildQuickRoomItem(room) {
    const isClosed  = room.closed;
    const isActive  = room.roomId === state.chat.currentRoom?.roomId;
    const hasUnread = room.hasUnread && !isActive;
    const preview   = (room.lastMessage || '').slice(0, 22)
                    + ((room.lastMessage || '').length > 22 ? '…' : '');
    const label     = room.inquiryType || room.productName || '문의';

    const li = document.createElement('li');
    li.className = [
      'quick-chat-room-item',
      isClosed  ? 'quick-chat-room-item--closed' : '',
      hasUnread ? 'quick-chat-room-item--unread' : '',
      isActive  ? 'quick-chat-room-item--active' : '',
    ].filter(Boolean).join(' ');

    li.innerHTML = `
      <div class="quick-chat-room-item__body">
        <div class="quick-chat-room-item__top">
          <span class="quick-chat-room-item__label">${escapeHtml(label)}</span>
          <span class="quick-chat-room-item__badge ${isClosed ? '' : 'quick-chat-room-item__badge--active'}">
            ${isClosed ? '종료' : '진행 중'}
          </span>
        </div>
        <p class="quick-chat-room-item__preview">${escapeHtml(preview) || '메시지 없음'}</p>
      </div>
      <div class="quick-chat-room-item__meta">
        <span class="quick-chat-room-item__date">${formatQuickDate(room.lastMessageTime)}</span>
        ${hasUnread ? '<span class="quick-chat-room-item__dot" aria-label="새 메시지"></span>' : ''}
      </div>
    `;

    li.addEventListener('click', () => enterQuickRoom(room));
    return li;
  }

  /* ════════════════════════════════════════════════════════
     ⑨ 채팅방 입장
  ════════════════════════════════════════════════════════ */
  function enterQuickRoom(room) {
    state.chat.currentRoom      = room;
    state.chat.conversationView = 'thread';
    renderChatModal();
    setupQuickThread(room);
    loadQuickMessages(room.encryptedChatId);
    subscribeQuickRoom(room.roomId);
  }

  function setupQuickThread(room) {
    const threadView = document.getElementById('quickChatThreadView');
    if (!threadView) return;

    const label = room.inquiryType || room.productName || '문의';

    // 브랜드 텍스트 갱신
    const brandStrong = threadView.querySelector('.quick-chat-thread__brand-text strong');
    const brandSpan   = threadView.querySelector('.quick-chat-thread__brand-text span');
    if (brandStrong) brandStrong.textContent = label;
    if (brandSpan)   brandSpan.textContent   = room.closed ? '종료된 문의입니다' : '진행 중';

    // 배너 텍스트 갱신
    const bannerSpan = threadView.querySelector('.quick-chat-thread__banner span');
    if (bannerSpan) bannerSpan.textContent = room.closed ? '종료된 문의입니다.' : '올바른 채팅 문화를 지켜주세요.';

    // 메시지 영역 초기화
    const msgArea = threadView.querySelector('.quick-chat-thread__messages');
    if (msgArea) msgArea.innerHTML = '<p class="quick-chat-thread__loading">불러오는 중...</p>';

    // 전체 페이지 이동 버튼 (헤더에 추가, 중복 방지)
    const head = threadView.querySelector('.quick-chat-thread__head');
    if (head && !head.querySelector('.quick-chat-goto-full')) {
      const gotoBtn = document.createElement('a');
      gotoBtn.href      = INQUIRY_PAGE_URL;
      gotoBtn.className = 'quick-chat-goto-full';
      gotoBtn.title     = '전체 문의 페이지로 이동';
      gotoBtn.setAttribute('aria-label', '전체 문의 페이지');
      gotoBtn.innerHTML = '<i class="fas fa-external-link-alt" aria-hidden="true"></i>';
      head.appendChild(gotoBtn);
    }

    // chip 영역 제거 (실채팅에서는 불필요)
    const chips = threadView.querySelector('.quick-chat-thread__chips');
    if (chips) chips.remove();

    // 정적 안내 메시지 제거
    const staticMsg = threadView.querySelector('.quick-chat-thread__message');
    if (staticMsg) staticMsg.remove();
    const staticMeta = threadView.querySelector('.quick-chat-thread__meta');
    if (staticMeta) staticMeta.remove();

    // 종료된 채팅은 입력창 비활성화
    const sendBtn = document.querySelector('.quick-chat-thread__send');
    const sendInput = document.querySelector('.quick-chat-thread__input');
    sendBtn.disabled = room.isClosed;
    sendInput.disabled = room.isClosed;
    const composer = threadView.querySelector('.quick-chat-thread__composer');
    if (composer) composer.style.display = room.closed ? 'none' : '';
  }

  /* ════════════════════════════════════════════════════════
     ⑩ 메시지 로드 (REST)
  ════════════════════════════════════════════════════════ */
  function loadQuickMessages(encryptedChatId) {
    axios.get('/api/chat/messages', { params: { chatId: encryptedChatId } })
      .then((res) => {
        const raw  = res.data?.data;
        const list = Array.isArray(raw) ? raw : (raw?.messagesOfChat || []);
        renderQuickMessages(list.slice(-QUICK_MAX_MESSAGES));
      })
      .catch((err) => {
        console.error('[quick.js] 메시지 로드 실패:', err);
        const msgArea = document.querySelector('#quickChatThreadView .quick-chat-thread__messages');
        if (msgArea) msgArea.innerHTML = '<p class="quick-chat-thread__error">메시지를 불러오지 못했습니다.</p>';
      });
  }

  function renderQuickMessages(messages) {
    const msgArea = document.querySelector('#quickChatThreadView .quick-chat-thread__messages');
    if (!msgArea) return;
    msgArea.innerHTML = '';

    if (!messages.length) {
      msgArea.innerHTML = '<p class="quick-chat-thread__empty-msg">첫 메시지를 남겨보세요!</p>';
      return;
    }

    messages.forEach((msg) => msgArea.appendChild(buildQuickMessage(msg)));
    msgArea.scrollTop = msgArea.scrollHeight;
  }

  function buildQuickMessage(msg) {
    const isMine = msg.senderName === '나';
    const wrap = document.createElement('div');
    wrap.className = `quick-msg ${isMine ? 'quick-msg--mine' : 'quick-msg--theirs'}`;
    wrap.innerHTML = `
      <div class="quick-msg__bubble">${escapeHtml(msg.content || '')}</div>
      <span class="quick-msg__time">${formatQuickTime(msg.createdAt)}</span>
    `;
    return wrap;
  }

  function appendQuickMessage(msg) {
    const msgArea = document.querySelector('#quickChatThreadView .quick-chat-thread__messages');
    if (!msgArea) return;
    console.log(msg);
    // 로딩·안내 문구 제거
    ['quick-chat-thread__loading', 'quick-chat-thread__empty-msg']
      .forEach((cls) => msgArea.querySelector(`.${cls}`)?.remove());

    msgArea.appendChild(buildQuickMessage(msg));
    msgArea.scrollTop = msgArea.scrollHeight;
  }

  async function updateLastReadMessageById(messageId) {
      if (!state.chat.currentRoom?.encryptedChatId || !messageId) return;
      if (Number(messageId) <= Number(state.lastReadMessageId || 0)) return;

      console.log('state.chat.currentRoom?.currentEncryptedChatId: ',state.chat.currentRoom?.encryptedChatId);
      const data = {
        chatId: state.chat.currentRoom?.encryptedChatId,
        messageId
      };

      try {
        await axios.post('/api/chat/lastestMessage', data, {
          headers: {
            "X-CSRF-TOKEN": csrfToken
          }
        });

        const room = state.chat.rooms.find(r => r.roomId === state.chat.currentRoom.roomId);
        console.log('state.chat.currentRoom.roomId: ', state.chat.currentRoom.roomId);
        if (room) {
          room.lastReadMessageId = Number(messageId);
          room.lastMessageId = Number(messageId);
          room.hasUnread = room.lastMessageId != null && room.lastMessageId !== room.lastReadMessageId;
        }
      } catch (error) {
        console.error('마지막 읽은 메시지 업데이트 실패', error);
      }
    }

  /* ════════════════════════════════════════════════════════
     ⑪ WebSocket (SockJS + STOMP)
  ════════════════════════════════════════════════════════ */
  function connectQuickWebSocket() {
    if (!isLoggedIn) return;
    if (state.chat.stompClient?.connected) return;

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';

    state.chat.stompClient = new StompJs.Client({
      brokerURL: `${protocol}//${window.location.host}/ws`,
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,

      onConnect: () => {
        // 목록 아이템 실시간 갱신
        state.chat._itemsSub = state.chat.stompClient.subscribe('/user/chat/items', (frame) => {
          const item = JSON.parse(frame.body);
          if (item.chatType === 'INQUIRY') updateQuickRoomInList(normalizeQuickRoom(item));
        });

        // 에러 처리
        state.chat._errorSub = state.chat.stompClient.subscribe('/user/chat/error', (frame) => {
          const payload = JSON.parse(frame.body);
          showQuickToast(payload.content || '메시지 전송에 실패했습니다.');
        });

        // 이미 입장 중인 방 재구독
        if (state.chat.currentRoom?.roomId) {
          subscribeQuickRoom(state.chat.currentRoom.roomId);
        }
      },

      onStompError: (frame) => {
        console.error('[quick.js] STOMP error:', frame.headers['message']);
      },
    });

    state.chat.stompClient.activate();
  }

  function subscribeQuickRoom(roomId) {
    if (!state.chat.stompClient?.connected) return;
    if (state.chat._roomSub) state.chat._roomSub.unsubscribe();

    state.chat._roomSub = state.chat.stompClient.subscribe(
      `/user/chat/room/${roomId}`,
      async (frame) => {
        const msg = JSON.parse(frame.body);
        if (
          state.chat.conversationView === 'thread'
          && state.chat.currentRoom?.roomId === roomId
        ) {

          await updateLastReadMessageById(msg.messageId);
          appendQuickMessage(msg);
        }
      }
    );
  }

  function updateQuickRoomInList(updatedRoom) {
    const idx = state.chat.rooms.findIndex((r) => r.roomId === updatedRoom.roomId);
    if (idx >= 0) {
      if(updatedRoom.closed){
        const sendBtn = document.querySelector('.quick-chat-thread__send');
        const sendInput = document.querySelector('.quick-chat-thread__input');
        sendBtn.disabled = true;
        sendInput.disabled = true;
      }
      state.chat.rooms[idx] = { ...state.chat.rooms[idx], ...updatedRoom };
    } else {
      state.chat.rooms.unshift(updatedRoom);
    }
    if (state.chat.tab === 'conversation' && state.chat.conversationView === 'list') {
      renderQuickRoomList();
    }
  }

  /* ════════════════════════════════════════════════════════
     ⑫ 메시지 전송
  ════════════════════════════════════════════════════════ */
  function sendQuickMessage() {
    if (!state.chat.currentRoom) return;
    if (!state.chat.stompClient?.connected) {
      showQuickToast('서버와 연결 중입니다. 잠시 후 다시 시도해주세요.');
      return;
    }

    const input = document.querySelector('#quickChatThreadView .quick-chat-thread__input');
    if (!input) return;
    const content = input.value.trim();
    if (!content) return;

    state.chat.stompClient.publish({
      destination: '/app/chat/send',
      body: JSON.stringify({ chatId: state.chat.currentRoom.encryptedChatId, content }),
      headers: { 'X-CSRF-TOKEN': csrfToken },
    });

    input.value = '';
  }

  /* ════════════════════════════════════════════════════════
     ⑬ 뒤로가기 (thread → list)
  ════════════════════════════════════════════════════════ */
  function backToList() {
    if (state.chat._roomSub) { state.chat._roomSub.unsubscribe(); state.chat._roomSub = null; }
    state.chat.currentRoom      = null;
    state.chat.conversationView = 'list';
    renderChatModal();
    renderQuickRoomList();
  }

  /* ════════════════════════════════════════════════════════
     ⑭ 토스트
  ════════════════════════════════════════════════════════ */
  function showQuickToast(message) {
    const modal = document.getElementById('quickChatModal');
    if (!modal) return;
    const toast = document.createElement('div');
    toast.className = 'quick-chat-toast';
    toast.textContent = message;
    modal.appendChild(toast);
    requestAnimationFrame(() => toast.classList.add('show'));
    setTimeout(() => { toast.classList.remove('show'); setTimeout(() => toast.remove(), 250); }, 2500);
  }

  /* ════════════════════════════════════════════════════════
     ⑮ 이벤트 바인딩
  ════════════════════════════════════════════════════════ */
  function bindQuickTop() {
    const topBtn = document.getElementById('quickTopBtn');
    if (!topBtn) return;
    const sync = () => { state.quickMenu.showTop = window.scrollY > 80; renderQuickMenu(); };
    topBtn.addEventListener('click', () => window.scrollTo({ top: 0, behavior: 'smooth' }));
    window.addEventListener('scroll', sync, { passive: true });
    sync();
  }

  function bindChatEvents() {
    const trigger = document.getElementById('quickChatBtn');
    const modal   = document.getElementById('quickChatModal');

    trigger?.addEventListener('click', (e) => {
      e.preventDefault(); e.stopPropagation();
      openChat('home');
    });

    modal?.addEventListener('click', (e) => {
      if (e.target.closest('.quick-chat-modal__dialog')) e.stopPropagation();

      if (e.target.closest('#quickChatCloseBtn') || e.target.classList.contains('quick-chat-modal__backdrop')) {
        closeChat(); return;
      }
      if (e.target.closest('#quickChatStartBtn')) {
        setChatTab('conversation'); return;
      }
      if (e.target.closest('#quickChatBackBtn')) {
        backToList(); return;
      }
      if (e.target.closest('.quick-chat-thread__send')) {
        sendQuickMessage(); return;
      }

      const tabBtn = e.target.closest('[data-chat-tab]');
      if (tabBtn) { setChatTab(tabBtn.dataset.chatTab); return; }
    });

    // 입력창 Enter
    modal?.addEventListener('keydown', (e) => {
      if (e.target.classList.contains('quick-chat-thread__input')) {
        if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
          e.preventDefault();
          sendQuickMessage();
        }
      }
    });

    // 외부 클릭 닫기
    document.addEventListener('click', (e) => {
      if (!state.chat.open) return;
      if (e.target.closest('#quickChatModal') || e.target.closest('#quickChatBtn')) return;
      closeChat();
    });

    // ESC 닫기
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && state.chat.open) closeChat();
    });
  }

  /* ════════════════════════════════════════════════════════
     ⑯ 유틸
  ════════════════════════════════════════════════════════ */
  function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
              .replace(/"/g,'&quot;').replace(/'/g,'&#039;');
  }

  function formatQuickDate(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr), now = new Date(), diff = now - d;
    if (diff < 60000)          return '방금 전';
    if (diff < 3600000)        return `${Math.floor(diff / 60000)}분 전`;
    if (diff < 86400000)       return `${d.getHours()}:${String(d.getMinutes()).padStart(2,'0')}`;
    return `${d.getMonth()+1}/${d.getDate()}`;
  }

  function formatQuickTime(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    const h = d.getHours(), m = String(d.getMinutes()).padStart(2,'0');
    return `${h < 12 ? '오전' : '오후'} ${h % 12 || 12}:${m}`;
  }

  /* ════════════════════════════════════════════════════════
     ⑰ 초기화
  ════════════════════════════════════════════════════════ */
  function initQuick() {
    renderQuickMenu();
    renderRecentProducts();
    renderChatModal();
    bindQuickTop();
    bindRecentEvents();
    bindChatEvents();

    window.addEventListener('goodeeRecentProductSaved', () => {
      state.quickMenu.recentStartIndex = 0;
      renderRecentProducts();
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initQuick, { once: true });
  } else {
    initQuick();
  }
})();