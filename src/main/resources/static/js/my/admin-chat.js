/**
 * admin-chat.js — GoodeeB2B Admin 1:1 채팅 관리 페이지
 * URL: /mypage/admin/chat
 *
 * 기존 chat.js 로직을 관리자용으로 재구성:
 *  - '1:1 문의하기' 버튼/모달/로직 제거
 *  - '신고하기' 버튼/모달/로직 제거
 *  - 탭 UI: 관리자 미배정(unassigned) / 내 채팅(mine)
 *    - 초기 로딩 시 항상 미배정 목록 API 호출
 *  - 채팅 종료 모달: 문의자 동의 체크박스 추가
 *
 * API:
 *  GET  /api/admin/chat/unassigned        → 미배정 채팅 목록
 *  GET  /api/admin/chat/mine              → 내가 참가한 채팅 목록
 *  GET  /api/chat/messages?chatId=...     → 채팅 메시지
 *  GET  /api/chat/messages/prev           → 이전 메시지
 *  GET  /api/chat/messages/next           → 다음 메시지
 *  POST /api/admin/chat/join              → 채팅 참가 { chatId }
 *  POST /api/chat/send (STOMP)            → 메시지 전송
 *  POST /api/chat/close                   → 채팅 종료 { chatId }
 *  POST /api/chat/lastestMessage          → 마지막 읽은 메시지 갱신
 *
 * WebSocket:
 *  endpoint  : /ws
 *  subscribe : /user/chat/room/{chatId}  — 실시간 메시지
 *  subscribe : /user/chat/items          — 채팅방 목록 최신화
 *  subscribe : /user/chat/error          — 오류 알림
 *  publish   : /app/chat/send            — 메시지 전송
 */
'use strict';

(() => {
  if (window.__goodeeAdminChat1to1Initialized) return;
  window.__goodeeAdminChat1to1Initialized = true;

  /* ═══════════════════════════════════════
     상태
  ═══════════════════════════════════════ */
  const state = {
    rooms: [],                      // ChatItemResponseDto[]
    currentTab: 'unassigned',       // 'unassigned' | 'mine'
    currentRoomId: null,
    currentEncryptedChatId: null,
    popupChatId: null,
    stompClient: null,
    _itemsSub: null,
    _errorSub: null,
    _roomSub: null,
    scrollThrottled: false,
    lastVisibleStartIndex: 0,
    lastReadMessageId: 0,
    isLoadingPrev: false,
    isLoadingNext: false,
    hasPrev: true,
    hasNext: true,
    readSyncTimer: null,
    currentMessageLoadToken: null,
    // 채팅방 목록 무한 스크롤
    roomListPage: 0,
    roomListHasMore: true,
    isLoadingRoomList: false,
  };

  const ROOM_PAGE_SIZE = 10;
  /* ═══════════════════════════════════════
     DOM 캐싱
  ═══════════════════════════════════════ */
  const $ = (id) => document.getElementById(id);
  const el = {
    // 채팅방
    emptyState:      $('chatEmptyState'),
    chatRoom:        $('chatRoom'),
    productName:     $('chatRoomProductName'),
    partner:         $('chatRoomPartner'),
    messages:        $('chatMessages'),
    closedBanner:    $('chatClosedBanner'),
    composer:        $('chatComposer'),
    input:           $('chatInput'),
    sendBtn:         $('chatSendBtn'),
    endBtn:          $('chatEndBtn'),
    // 리스트 패널
    chatList:        $('chatList'),
    chatListCount:   $('chatListCount'),
    chatListEmpty:   $('chatListEmpty'),
    chatListEmptyMsg:$('chatListEmptyMsg'),
    // 탭
    tabUnassigned:   $('tabUnassigned'),
    tabMine:         $('tabMine'),
    // 종료 모달
    endModal:        $('chatEndModal'),
    endModalConfirm: $('chatEndModalConfirm'),
    endModalCancel:  $('chatEndModalCancel'),
    endModalClose:   $('chatEndModalClose'),
    endConsentCheck: $('endConsentCheck'),
    // 미니 팝업
    itemPopup:       $('chatItemPopup'),
    itemOrderBtn:    $('chatItemOrderBtn'),
  };

  /* ═══════════════════════════════════════
     탭 관련
  ═══════════════════════════════════════ */
  function switchTab(tab) {
    state.currentTab = tab;
    el.tabUnassigned.classList.toggle('chat-tab--active', tab === 'unassigned');
    el.tabMine.classList.toggle('chat-tab--active', tab === 'mine');

    el.chatListEmptyMsg.textContent =
      tab === 'unassigned' ? '미배정 채팅방이 없습니다.' : '참가 중인 채팅방이 없습니다.';

    fetchRoomList(tab);
    subscribeItem(tab);
  }

  /**
   * 서버에서 채팅 목록 가져오기
   * reset=true(기본): 탭 전환 / 첫 로딩 → 목록 초기화 후 전체 재렌더링
   * reset=false: 무한 스크롤 추가 로딩 → 기존 목록 끝에 추가
   * 서버 응답: { content: [...], hasNext: boolean }
   */
  function fetchRoomList(tab, reset = true) {
    console.log('fetchRoomList 호출됨');
    if (state.isLoadingRoomList) return;
    if (!reset && !state.roomListHasMore) return;

    const url = tab === 'unassigned'
      ? '/api/chat/admin/unassigned'
      : '/api/chat/admin/mine';

    console.log('url 배정됨: ', url);
    if (reset) {
      console.log('reset 적용됨: ', url);
      state.roomListPage    = 0;
      state.roomListHasMore = true;
      state.rooms           = [];
      el.chatList.innerHTML = '<li style="padding:20px; text-align:center; color:var(--p-muted); font-size:13px;">불러오는 중...</li>';
      el.chatListEmpty.classList.add('is-hidden');
      el.chatListEmpty.hidden = true;
    }

    state.isLoadingRoomList = true;
    console.log('중복 호출 차단: ', state.isLoadingRoomList);

    axios.get(url, { params: { page: state.roomListPage, size: ROOM_PAGE_SIZE } })
      .then((res) => {

        console.log('성공')
        const raw     = res.data?.data;
        const list    = raw?.content || [];
        const hasNext = raw?.hasNext ?? false;

        const newRooms = list.map(normalizeRoom);
        state.rooms    = reset ? newRooms : state.rooms.concat(newRooms);
        state.roomListHasMore = hasNext;
        state.roomListPage   += 1;

        if (reset) {
          renderRoomList();
          // fetchRoomList 완료 후 state.rooms가 최신화된 시점에 enterRoom 재실행.
          // joinRoom -> switchTab -> fetchRoomList 흐름에서
          // state.rooms.find()가 최신 목록을 보게 되어 정상 동작함.
          if (state.currentRoomId) {
            const room = state.rooms.find(r => r.roomId === state.currentRoomId);
            if (room) enterRoom(room);
          }
        } else {
          appendRoomItems(newRooms);
        }
      })
      .catch((err) => {
        console.error('[admin-chat.js] 목록 조회 실패:', err);
        console.error("message: ", err.response?.data?.message);
        if (reset) {
          el.chatList.innerHTML = '<li style="padding:20px; text-align:center; color:var(--p-red); font-size:13px;">목록을 불러오지 못했습니다.</li>';
        }
      })
      .finally(() => {
        state.isLoadingRoomList = false;
      });
  }

  /* ═══════════════════════════════════════
     DTO 정규화
  ═══════════════════════════════════════ */
  function normalizeRoom(dto) {
    const lastReadMessageId = dto.lastReadMessageId ?? null;
    const lastMessageId     = dto.lastMessageId ?? null;
    const hasUnread = !!lastMessageId && lastReadMessageId !== lastMessageId;

    return {
      roomId:          dto.chatId ?? null,
      encryptedChatId: dto.encryptChatId ?? null,
      productName:     dto.productName || '',
      productImage:    dto.productImage || null,
      lastMessage:     dto.lastMessage || '',
      lastMessageTime: dto.lastMessageTime || null,
      closed:          dto.closed === true,
      orderId:         dto.orderId || null,
      chatType:        dto.chatType || null,
      inquiryType:     dto.inquiryType || null,
      partnerName:     dto.partnerName || null,
      assignedAdmin:   dto.assignedAdmin === true,
      lastReadMessageId,
      lastMessageId,
      hasUnread,
    };
  }

  /* ═══════════════════════════════════════
     채팅방 목록 렌더링 + 무한 스크롤
  ═══════════════════════════════════════ */
  function sortRooms(rooms) {
    return [...rooms].sort((a, b) => {
      const isNewA = !a.lastMessage && !a.lastMessageId && !a.lastMessageTime;
      const isNewB = !b.lastMessage && !b.lastMessageId && !b.lastMessageTime;
      if (isNewA && !isNewB) return -1;
      if (!isNewA && isNewB) return 1;
      if (isNewA && isNewB)  return 0;
      return new Date(b.lastMessageTime).getTime() - new Date(a.lastMessageTime).getTime();
    });
  }

  /** 첫 페이지 초기 렌더링 */
  function renderRoomList() {
    el.chatList.innerHTML = '';
    disconnectRoomListObserver();

    const rooms = sortRooms(state.rooms);

    if (!rooms.length) {
      el.chatList.hidden = true;
      el.chatListEmpty.hidden = false;
      el.chatListEmpty.classList.remove('is-hidden');
      el.chatListCount.textContent = '0개';
      return;
    }

    el.chatList.hidden = false;
    el.chatListEmpty.hidden = true;
    el.chatListEmpty.classList.add('is-hidden');
    el.chatListCount.textContent = `${state.rooms.length}개`;

    rooms.forEach((room) => el.chatList.appendChild(buildRoomItem(room)));

    if (state.roomListHasMore) attachRoomListSentinel();
  }

  /** 추가 페이지 아이템을 목록 끝에 붙이기 */
  function appendRoomItems(rooms) {
    disconnectRoomListObserver();
    sortRooms(rooms).forEach((room) => el.chatList.appendChild(buildRoomItem(room)));
    el.chatListCount.textContent = `${state.rooms.length}개`;
    if (state.roomListHasMore) attachRoomListSentinel();
  }

  // IntersectionObserver for 채팅방 목록 무한 스크롤
  let _roomListObserver = null;
  let _roomListSentinel = null;

  function attachRoomListSentinel() {
    disconnectRoomListObserver();
    if (!state.roomListHasMore) return;

    _roomListSentinel = document.createElement('li');
    _roomListSentinel.className = 'chat-list-sentinel';
    _roomListSentinel.style.cssText = 'height:1px; list-style:none;';
    el.chatList.appendChild(_roomListSentinel);

    _roomListObserver = new IntersectionObserver((entries) => {
      if (entries[0].isIntersecting) fetchRoomList(state.currentTab, false);
    }, { root: el.chatList.closest('.chat-list-wrap') || null, threshold: 0.1 });

    _roomListObserver.observe(_roomListSentinel);
  }

  function disconnectRoomListObserver() {
    if (_roomListObserver) { _roomListObserver.disconnect(); _roomListObserver = null; }
    if (_roomListSentinel) { _roomListSentinel.remove(); _roomListSentinel = null; }
  }

  function buildRoomItem(room) {
    const isClosed  = room.closed;
    const isActive  = room.roomId === state.currentRoomId;
    const hasUnread = room.hasUnread && !isActive;
    const preview   = (room.lastMessage || '').slice(0, 20)
                    + ((room.lastMessage || '').length > 20 ? '...' : '');

    const li = document.createElement('li');
    li.className = [
      'chat-list-item',
      isClosed  ? 'chat-list-item--closed' : '',
      isActive  ? 'chat-list-item--active' : '',
      hasUnread ? 'chat-list-item--unread' : '',
    ].filter(Boolean).join(' ');
    li.dataset.chatId = room.encryptedChatId;
    li.setAttribute('role', 'listitem');
    li.innerHTML = `
      <div class="chat-list-item__thumb">
        ${room.productImage
          ? `<img src="/${escapeHtml(room.productImage)}" alt="" class="chat-list-item__img">`
          : `<i class="fas fa-box" aria-hidden="true"></i>`}
        <span class="chat-list-item__unread-dot" aria-label="새 메시지"></span>
      </div>
      <div class="chat-list-item__info">
        <p class="chat-list-item__product" title="${escapeHtml(room.productName || room.inquiryType || '')}">
          ${escapeHtml(room.productName || room.inquiryType || '')}
        </p>
        <div class="chat-list-item__meta">
          <span class="chat-list-item__preview">${escapeHtml(preview) || '메시지 없음'}</span>
          <span class="chat-list-item__date">${formatDate(room.lastMessageTime)}</span>
        </div>
        <span class="chat-list-item__status ${isClosed ? '' : 'chat-list-item__status--active'}">
          ${isClosed ? '종료' : '진행 중'}
        </span>
      </div>
    `;

    li.addEventListener('dblclick', () => enterRoom(room));
    return li;
  }

  function updateRoomInList(updatedRoom) {
    const existingRoom = state.rooms.find(r => r.roomId === updatedRoom.roomId);
    if (!existingRoom) {
        state.rooms.unshift({
          ...updatedRoom,
          hasUnread: updatedRoom.roomId !== state.currentRoomId
        });
        renderRoomList();
        return;
    }

    const nextRoom = {
      ...(existingRoom || {}),
      ...updatedRoom,
      partnerName:  updatedRoom.partnerName  || existingRoom?.partnerName,
      productImage: updatedRoom.productImage || existingRoom?.productImage,
      productName:  updatedRoom.productName  || existingRoom?.productName,
      hasUnread:    updatedRoom.roomId !== state.currentRoomId,
    };

    const idx = state.rooms.findIndex(r => r.roomId === nextRoom.roomId);
    if (idx !== -1) state.rooms.splice(idx, 1);

    const nextTime = new Date(nextRoom.lastMessageTime).getTime();
    let insertIdx = state.rooms.findIndex(r => new Date(r.lastMessageTime).getTime() < nextTime);
    if (insertIdx === -1) insertIdx = state.rooms.length;
    state.rooms.splice(insertIdx, 0, nextRoom);

    const oldItem = el.chatList.querySelector(`.chat-list-item[data-chat-id="${existingRoom.encryptedChatId}"]`);
    if (!oldItem) { renderRoomList(); return; }

    const newItem = buildRoomItem(nextRoom);
    oldItem.replaceWith(newItem);

    if (nextRoom.closed && nextRoom.roomId === state.currentRoomId) {
      setRoomClosedUI(true);
    }

    const prevRoom = state.rooms[insertIdx - 1];
    const prevItem = prevRoom
      ? el.chatList.querySelector(`.chat-list-item[data-chat-id="${prevRoom.encryptedChatId}"]`)
      : null;
    prevItem ? prevItem.after(newItem) : el.chatList.prepend(newItem);
  }

  /* ═══════════════════════════════════════
     채팅방 입장
  ═══════════════════════════════════════ */
  function enterRoom(room) {
    state.currentRoomId          = room.roomId;
    state.currentEncryptedChatId = room.encryptedChatId;

    const currentRoom = state.rooms.find(r => r.roomId === room.roomId) || room;
    currentRoom.hasUnread         = false;
    currentRoom.lastReadMessageId = currentRoom.lastMessageId;

    el.chatList
      .querySelector(`.chat-list-item[data-chat-id="${room.encryptedChatId}"]`)
      ?.classList.remove('chat-list-item--unread');

    // UI 전환
    el.emptyState.hidden = true;
    el.emptyState.classList.add('is-none');
    el.chatRoom.hidden = false;
    el.chatRoom.classList.add('is-active');

    el.productName.textContent = room.productName || room.inquiryType || '';
    el.partner.textContent     = currentRoom.partnerName || '상대방';

    const isClosed = room.closed;
    setRoomClosedUI(isClosed);

    document.querySelectorAll('.chat-list-item').forEach((item) => {
      item.classList.toggle('chat-list-item--active', item.dataset.chatId === room.encryptedChatId);
    });

    // 미배정 채팅이면 참가 API 호출 후 메시지 로드
    if (!room.assignedAdmin && state.currentTab === 'unassigned') {
      joinRoom(room.encryptedChatId);
    } else {
      loadMessages(room.encryptedChatId);
    }

    subscribeRoom(room.roomId);
  }

  function setRoomClosedUI(isClosed) {
    el.endBtn.classList.toggle('is-active', !isClosed);
    el.input.disabled      = isClosed;
    el.sendBtn.disabled    = isClosed;
    el.closedBanner.classList.toggle('is-hidden', !isClosed);
  }

  /**
   * 미배정 채팅 참가 API
   * POST /api/admin/chat/join { chatId }
   */
  function joinRoom(chatId) {
    axios.post('/api/chat/admin/join', { chatId }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
      .then((res) => {
        if (res.status === 200) {
          const room = state.rooms.find(r => r.encryptedChatId === chatId);
          if (room) room.assignedAdmin = true;
          loadMessages(chatId);
          // switchTab → fetchRoomList 완료 후 enterRoom 재실행으로 상태 연동됨
          switchTab('mine');
        }
      })
      .catch((err) => {
        console.error('[admin-chat.js] 채팅 참가 실패:', err);
        showToast('채팅 참가 중 오류가 발생했습니다.');
        loadMessages(chatId);
      });
  }

  /* ═══════════════════════════════════════
     웹소켓 연결
  ═══════════════════════════════════════ */
  function connectWebSocket() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    let retryCount = 0;
    const MAX_RETRY = 5;

    state.stompClient = new StompJs.Client({
      brokerURL: `${protocol}`+'//'+`${window.location.host}/ws`,
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,

      onConnect: () => {
        retryCount = 0;
        if (state.currentRoomId) subscribeRoom(state.currentRoomId);

        subscribeItem(state.currentTab);
        state._errorSub = state.stompClient.subscribe('/user/chat/error', (frame) => {
          const payload = JSON.parse(frame.body);
          showToast(payload.content || '메시지 전송에 실패했습니다.');
        });
      },

      onWebSocketClose: () => {
        retryCount++;
        if (retryCount >= MAX_RETRY) {
          state.stompClient.deactivate();
          alert('서버와의 연결이 원활하지 않습니다. 페이지를 새로고침 해주세요.');
        }
      },

      onStompError: (frame) => {
        console.error('STOMP error:', frame.headers['message']);
      }
    });

    state.stompClient.activate();
  }

  function subscribeRoom(chatId) {
    if (!state.stompClient?.connected) return;
    if (state._roomSub) state._roomSub.unsubscribe();

    state._roomSub = state.stompClient.subscribe(`/user/chat/room/${chatId}`, async (frame) => {
      const msg = JSON.parse(frame.body);
      appendMessage(msg);

      const shouldStickBottom = isNearBottom(el.messages);
      const room = state.rooms.find(r => r.roomId === state.currentRoomId);
      if (room && msg.messageId != null) room.lastMessageId = Number(msg.messageId);

      if (shouldStickBottom) {
        scrollToBottom();
        await updateLastReadMessageById(msg.messageId);
      } else {
        showNewMessageToast();
      }
    });
  }

  function subscribeItem(tab){
    if (!state.stompClient?.connected) return;
    if (state._itemsSub) state._itemsSub.unsubscribe();

    const url = tab === 'unassigned' ? '/chat/items' : '/user/chat/items';
    state._itemsSub = state.stompClient.subscribe(`${url}`, async (frame) => {

      const updatedItem = JSON.parse(frame.body);
      updateRoomInList(normalizeRoom(updatedItem));
    });
  }

  /* ═══════════════════════════════════════
     메시지 로드 (기존 chat.js 동일)
  ═══════════════════════════════════════ */
  const PAGE_SIZE = 20;
  const TOP_THRESHOLD = 200;
  const BOTTOM_THRESHOLD = 200;
  const READ_DEBOUNCE_MS = 120;

  function loadMessages(chatId) {
    state.hasPrev = true;
    state.hasNext = true;
    state.isLoadingPrev = false;
    state.isLoadingNext = false;
    state.lastVisibleStartIndex = 0;

    const requestToken = Date.now();
    state.currentMessageLoadToken = requestToken;
    el.messages.innerHTML = '<div style="text-align:center; color:var(--p-muted); font-size:13px; padding:20px;">메시지를 불러오는 중...</div>';

    axios.get('/api/chat/messages', { params: { chatId } })
      .then((res) => {
        if (state.currentEncryptedChatId !== chatId) return;
        if (state.currentMessageLoadToken !== requestToken) return;

        if (res.data?.success && res.data.data) {
          const messageData      = res.data.data.messagesOfChat || [];
          const lastReadMsgId    = res.data.data.lastReadMessageId;
          renderMessages(messageData, lastReadMsgId);
        } else {
          showMessageError();
        }
      })
      .catch(() => showMessageError());
  }

  async function loadPreviousMessages(anchorMessageId) {
    if (state.isLoadingPrev || !state.hasPrev || !state.currentEncryptedChatId) return;
    state.isLoadingPrev = true;

    try {
      const res = await axios.get('/api/chat/messages/prev', {
        params: { chatId: state.currentEncryptedChatId, beforeMessageId: anchorMessageId, size: PAGE_SIZE }
      });
      const olderMessages = res.data?.data || [];
      if (!olderMessages.length) { state.hasPrev = false; return; }

      const anchorEl = el.messages.querySelector(`[data-id="${anchorMessageId}"]`);
      const prevTop  = anchorEl?.getBoundingClientRect().top;
      prependMessages(olderMessages);
      if (anchorEl) {
        el.messages.scrollTop += anchorEl.getBoundingClientRect().top - prevTop;
      }
    } catch (e) {
      console.error('이전 메시지 로드 실패', e);
    } finally {
      state.isLoadingPrev = false;
    }
  }

  async function loadNextMessages(anchorMessageId) {
    if (state.isLoadingNext || !state.hasNext || !state.currentEncryptedChatId) return;
    state.isLoadingNext = true;

    try {
      const res = await axios.get('/api/chat/messages/next', {
        params: { chatId: state.currentEncryptedChatId, afterMessageId: anchorMessageId, size: PAGE_SIZE }
      });
      const newerMessages = res.data?.data || [];
      if (!newerMessages.length) { state.hasNext = false; return; }
      appendMessages(newerMessages);
    } catch (e) {
      console.error('다음 메시지 로드 실패', e);
    } finally {
      state.isLoadingNext = false;
    }
  }

  function renderMessages(messages, lastReadMessageId) {
    el.messages.innerHTML = '';
    state.lastReadMessageId = Number(lastReadMessageId || 0);
    let lastDate = null;
    state.scrollThrottled = true;

    messages.forEach((msg) => {
      const msgDate = formatDateOnly(msg.createdAt);
      if (msgDate !== lastDate) {
        el.messages.appendChild(buildDateDivider(msgDate));
        lastDate = msgDate;
      }
      el.messages.appendChild(buildMessageEl(msg));
    });

    requestAnimationFrame(() => {
      const container = el.messages;
      const prevBehavior = container.style.scrollBehavior;
      container.style.scrollBehavior = 'auto';

      if (lastReadMessageId) {
        const targetEl = container.querySelector(`[data-id="${lastReadMessageId}"]`);
        if (targetEl) {
          const composerH = el.composer?.clientHeight || 0;
          const top = targetEl.offsetTop - ((container.clientHeight - targetEl.offsetHeight) / 2) - composerH;
          container.scrollTop = Math.max(0, top);
        } else {
          scrollToBottom();
        }
        state.hasNext = !isNearBottom(container);
      } else {
        scrollToBottom();
      }

      requestAnimationFrame(() => {
        container.style.scrollBehavior = prevBehavior;
        state.scrollThrottled = false;

        const messageEls = getMessageElements();
        if (!messageEls.length) return;
        const visibleRange = getVisibleRange(container, messageEls);
        const candidate   = getLastReadCandidate(container, messageEls, visibleRange);
        const candidateId = getMessageId(candidate);

        if (candidateId != null && candidateId > Number(state.lastReadMessageId || 0)) {
          updateLastReadMessageById(candidateId);
        } else if (messages.length) {
          const lastMsg = messages[messages.length - 1];
          if (lastMsg?.messageId != null) updateLastReadMessageById(lastMsg.messageId);
        }
      });
    });
  }

  function appendMessages(messages) { messages.forEach(appendMessage); }

  function prependMessages(messages) {
    const fragment = document.createDocumentFragment();
    let lastDate = null;
    messages.forEach((msg) => {
      const msgDate = formatDateOnly(msg.createdAt);
      if (msgDate !== lastDate) { fragment.appendChild(buildDateDivider(msgDate)); lastDate = msgDate; }
      fragment.appendChild(buildMessageEl(msg));
    });
    const firstDomDivider = el.messages.querySelector('.chat-date-divider');
    if (firstDomDivider && lastDate && firstDomDivider.textContent === lastDate) firstDomDivider.remove();
    el.messages.prepend(fragment);
  }

  function appendMessage(msg) {
    const msgDate = formatDateOnly(msg.createdAt);
    const allDividers = el.messages.querySelectorAll('.chat-date-divider');
    const lastDivider = allDividers.length ? allDividers[allDividers.length - 1] : null;
    if (!lastDivider || lastDivider.textContent !== msgDate) el.messages.appendChild(buildDateDivider(msgDate));
    el.messages.appendChild(buildMessageEl(msg));
  }

  function buildMessageEl(msg) {
    const isMine = msg.senderName === '나';
    const div = document.createElement('div');
    div.className = `chat-msg ${isMine ? 'chat-msg--out' : 'chat-msg--in'}`;
    const currentRoom = state.rooms.find(r => r.roomId === state.currentRoomId);
    div.innerHTML = `
      ${!isMine ? `<div class="chat-msg__avatar"><i class="fas fa-user" aria-hidden="true"></i></div>` : ''}
      <div class="chat-msg__bubble-wrap">
        ${!isMine ? `<p class="chat-msg__name">${escapeHtml(currentRoom?.partnerName || '상대방')}</p>` : ''}
        <div class="chat-msg__bubble">${escapeHtml(msg.content)}</div>
        <span class="chat-msg__time">${formatTime(msg.createdAt)}</span>
      </div>
    `;
    if (msg.messageId != null) div.dataset.id = msg.messageId;
    return div;
  }

  function buildDateDivider(dateStr) {
    const div = document.createElement('div');
    div.className = 'chat-date-divider';
    div.textContent = dateStr;
    return div;
  }

  function showMessageError() {
    el.messages.innerHTML = '<div style="text-align:center; color:var(--p-red); font-size:13px; padding:20px;">메시지를 불러오지 못했습니다.</div>';
  }

  /* ═══════════════════════════════════════
     스크롤 유틸
  ═══════════════════════════════════════ */
  function scrollToBottom() { el.messages.scrollTop = el.messages.scrollHeight; }
  function isNearTop(c)    { return c.scrollTop <= TOP_THRESHOLD; }
  function isNearBottom(c) {
    const composerH = el.composer?.clientHeight || 0;
    return c.scrollHeight - (c.scrollTop + c.clientHeight - composerH) <= BOTTOM_THRESHOLD;
  }
  function getMessageElements() { return el.messages.querySelectorAll('.chat-msg[data-id]'); }
  function getMessageId(msgEl) {
    if (!msgEl?.dataset?.id) return null;
    const id = Number(msgEl.dataset.id);
    return Number.isNaN(id) ? null : id;
  }

  function getVisibleRange(container, messages) {
    const composerH    = el.composer?.clientHeight || 0;
    const viewportTop  = container.scrollTop;
    const viewportBottom = viewportTop + container.clientHeight - composerH;
    const length = messages.length;

    if (!length) return { startIndex: -1, endIndex: -1, firstVisible: null, lastVisible: null };

    let start = Math.min(state.lastVisibleStartIndex, length - 1);
    if (start < 0) start = 0;
    while (start > 0 && messages[start].offsetTop > viewportTop) start--;
    while (start < length - 1 && (messages[start].offsetTop + messages[start].offsetHeight) < viewportTop) start++;

    let firstVisible = null, startIndex = -1;
    for (let i = start; i < length; i++) {
      const top = messages[i].offsetTop, bottom = top + messages[i].offsetHeight;
      if (bottom < viewportTop) continue;
      if (top > viewportBottom) break;
      firstVisible = messages[i]; startIndex = i; break;
    }
    if (startIndex === -1) return { startIndex: -1, endIndex: -1, firstVisible: null, lastVisible: null };

    let lastVisible = firstVisible, endIndex = startIndex;
    for (let i = startIndex; i < length; i++) {
      if (messages[i].offsetTop > viewportBottom) break;
      lastVisible = messages[i]; endIndex = i;
    }
    state.lastVisibleStartIndex = startIndex;
    return { startIndex, endIndex, firstVisible, lastVisible };
  }

  function getLastReadCandidate(container, messages, visibleRange) {
    if (!messages.length) return null;
    if (isNearBottom(container)) return messages[messages.length - 1] || null;

    const containerRect = container.getBoundingClientRect();
    const targetY = containerRect.top + container.clientHeight;
    let candidate = null, minDist = Infinity;

    for (let i = 0; i < messages.length; i++) {
      const rect = messages[i].getBoundingClientRect();
      if (rect.bottom <= containerRect.top) continue;
      if (rect.top >= containerRect.bottom) break;
      const dist = Math.abs(rect.top + rect.height / 2 - targetY);
      if (dist < minDist) { minDist = dist; candidate = messages[i]; }
    }
    return candidate;
  }

  function scheduleReadSync(messageId) {
    clearTimeout(state.readSyncTimer);
    state.readSyncTimer = setTimeout(() => updateLastReadMessageById(messageId), READ_DEBOUNCE_MS);
  }

  async function handleMessageScroll() {
    if (!state.currentRoomId) return;
    const container = el.messages;
    let messages = getMessageElements();
    if (!messages.length) return;

    let visibleRange = getVisibleRange(container, messages);
    if (visibleRange.startIndex === -1) return;

    if (isNearTop(container) && visibleRange.firstVisible) {
      const anchorId = getMessageId(visibleRange.firstVisible);
      if (anchorId != null) {
        await loadPreviousMessages(anchorId);
        messages = getMessageElements();
        visibleRange = getVisibleRange(container, messages);
        if (visibleRange.startIndex === -1) return;
      }
    }

    const candidate    = getLastReadCandidate(container, messages, visibleRange);
    const candidateId  = getMessageId(candidate);

    if (isNearBottom(container) && visibleRange.lastVisible) {
      const anchorId = candidateId;
      if (anchorId != null) {
        await loadNextMessages(anchorId);
        messages = getMessageElements();
        visibleRange = getVisibleRange(container, messages);
        if (visibleRange.startIndex === -1) return;
      }
    }

    if (candidateId != null && candidateId > Number(state.lastReadMessageId || 0)) {
      scheduleReadSync(candidateId);
    }
  }

  function bindMessageScroll() {
    el.messages.addEventListener('scroll', () => {
      if (state.scrollThrottled) return;
      state.scrollThrottled = true;
      requestAnimationFrame(async () => {
        try { await handleMessageScroll(); }
        finally { state.scrollThrottled = false; }
      });
    });
  }

  /* ═══════════════════════════════════════
     마지막 읽은 메시지 갱신
  ═══════════════════════════════════════ */
  async function updateLastReadMessageById(messageId) {
    if (!state.currentEncryptedChatId || !messageId) return;
    if (Number(messageId) <= Number(state.lastReadMessageId || 0)) return;

    try {
      await axios.post('/api/chat/lastestMessage',
        { chatId: state.currentEncryptedChatId, messageId },
        { headers: { 'X-CSRF-TOKEN': csrfToken } }
      );
      state.lastReadMessageId = Number(messageId);
      const room = state.rooms.find(r => r.roomId === state.currentRoomId);
      if (room) {
        room.lastReadMessageId = Number(messageId);
        room.hasUnread = room.lastMessageId != null && room.lastMessageId !== room.lastReadMessageId;
      }
    } catch (e) {
      console.error('마지막 읽은 메시지 업데이트 실패', e);
    }
  }

  /* ═══════════════════════════════════════
     메시지 전송
  ═══════════════════════════════════════ */
  function sendMessage() {
    const content = el.input.value.trim();
    if (!content || !state.currentEncryptedChatId || !state.stompClient?.connected) return;
    state.stompClient.publish({
      destination: '/app/chat/send',
      body: JSON.stringify({ chatId: state.currentEncryptedChatId, content })
    });
    el.input.value = '';
    el.input.focus();
  }

  /* ═══════════════════════════════════════
     채팅 종료 모달
  ═══════════════════════════════════════ */
  function openEndModal() {
    // 체크박스 초기화 및 확인 버튼 비활성화
    el.endConsentCheck.checked    = false;
    el.endModalConfirm.disabled   = true;
    el.endModal.hidden            = false;
  }

  function closeEndModal() {
    el.endModal.hidden = true;
  }

  function confirmEnd() {
    if (!el.endConsentCheck.checked) {
      showToast('문의자 동의 확인이 필요합니다.');
      return;
    }
    const chatId = state.currentEncryptedChatId;
    if (!chatId) return;

    el.endModalConfirm.disabled = true;

    axios.post('/api/chat/close', { chatId }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
      .then(() => {
        const room = state.rooms.find(r => r.encryptedChatId === chatId);
        if (room) room.closed = true;
        setRoomClosedUI(true);
        renderRoomList();
        closeEndModal();
      })
      .catch((err) => {
        console.error('[admin-chat.js] 채팅 종료 실패:', err);
        showToast('채팅 종료 처리 중 오류가 발생했습니다.');
      })
      .finally(() => {
        el.endModalConfirm.disabled = false;
      });
  }

  /* ═══════════════════════════════════════
     '...' 미니 팝업
  ═══════════════════════════════════════ */
  function openItemPopup(btn, chatId) {
    state.popupChatId = chatId;
    const rect = btn.getBoundingClientRect();
    el.itemPopup.hidden    = false;
    el.itemPopup.style.top  = `${rect.bottom + window.scrollY + 4}px`;
    el.itemPopup.style.left = `${rect.left + window.scrollX - 100}px`;
  }

  function closeItemPopup() {
    el.itemPopup.hidden = true;
    state.popupChatId   = null;
  }

  function goToOrder() {
    const encryptedChatId = state.popupChatId;
    if (!encryptedChatId) return;
    const room    = state.rooms.find(r => r.encryptedChatId === encryptedChatId);
    const orderId = room?.orderId;
    if (orderId) {
      window.location.href = `/mypage/admin/orders/${orderId}`;
    } else {
      alert('연결된 주문 정보를 찾을 수 없습니다.');
    }
    closeItemPopup();
  }

  /* ═══════════════════════════════════════
     토스트 / 새 메시지 토스트
  ═══════════════════════════════════════ */
  function showToast(message) {
    const toast = document.createElement('div');
    toast.className = 'chat-toast';
    toast.textContent = message;
    document.body.appendChild(toast);
    requestAnimationFrame(() => toast.classList.add('show'));
    setTimeout(() => {
      toast.classList.remove('show');
      setTimeout(() => toast.remove(), 250);
    }, 2500);
  }

  function showNewMessageToast() {
    if (el.messages.querySelector('.chat-new-msg-toast')) return;
    const toast = document.createElement('button');
    toast.type = 'button';
    toast.className = 'chat-new-msg-toast';
    toast.innerHTML = '<i class="fas fa-arrow-down"></i> 새 메시지가 있습니다';
    el.messages.appendChild(toast);
    toast.addEventListener('click', () => { scrollToBottom(); removeNewMessageToast(); });
    toast._autoRemove = setTimeout(removeNewMessageToast, 5000);
  }

  function removeNewMessageToast() {
    const toast = el.messages.querySelector('.chat-new-msg-toast');
    if (!toast) return;
    clearTimeout(toast._autoRemove);
    toast.classList.add('chat-new-msg-toast--hide');
    setTimeout(() => toast.remove(), 250);
  }

  /* ═══════════════════════════════════════
     유틸
  ═══════════════════════════════════════ */
  function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
              .replace(/"/g,'&quot;').replace(/'/g,'&#039;');
  }

  function formatDate(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr), now = new Date(), diff = now - d;
    if (diff < 60000)             return '방금 전';
    if (diff < 3600000)           return `${Math.floor(diff/60000)}분 전`;
    if (diff < 86400000)          return `${d.getHours()}:${String(d.getMinutes()).padStart(2,'0')}`;
    return `${d.getMonth()+1}/${d.getDate()}`;
  }

  function formatDateOnly(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    return `${d.getFullYear()}년 ${d.getMonth()+1}월 ${d.getDate()}일`;
  }

  function formatTime(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    const h = d.getHours(), m = String(d.getMinutes()).padStart(2,'0');
    return `${h < 12 ? '오전' : '오후'} ${h % 12 || 12}:${m}`;
  }

  /* ═══════════════════════════════════════
     이벤트 바인딩
  ═══════════════════════════════════════ */
  function bindEvents() {
    // 전송
    el.sendBtn.addEventListener('click', sendMessage);
    el.input.addEventListener('keydown', (e) => {

      if (e.isComposing) return;
      if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); }
    });

    // 채팅 종료 버튼
    el.endBtn.addEventListener('click', openEndModal);

    // 종료 모달
    el.endModalConfirm.addEventListener('click', confirmEnd);
    el.endModalCancel.addEventListener('click',  closeEndModal);
    el.endModalClose.addEventListener('click',   closeEndModal);
    el.endModal.addEventListener('click', (e) => { if (e.target === el.endModal) closeEndModal(); });

    // 동의 체크박스 → 확인 버튼 활성/비활성
    el.endConsentCheck.addEventListener('change', () => {
      el.endModalConfirm.disabled = !el.endConsentCheck.checked;
    });

    // 탭
    el.tabUnassigned.addEventListener('click', () => switchTab('unassigned'));
    el.tabMine.addEventListener('click',       () => switchTab('mine'));

    // 미니 팝업
    el.itemOrderBtn.addEventListener('click', goToOrder);
    document.addEventListener('click', (e) => {
      if (!el.itemPopup.hidden) {
        if (!e.target.closest('#chatItemPopup') && !e.target.closest('.chat-list-item__more')) closeItemPopup();
      }
    });

    // ESC
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        if (!el.endModal.hidden)  closeEndModal();
        if (!el.itemPopup.hidden) closeItemPopup();
      }
    });
  }

  /* ═══════════════════════════════════════
     초기화
  ═══════════════════════════════════════ */
  function init() {
    bindEvents();
    bindMessageScroll();
    switchTab('unassigned'); // 초기 로딩: 미배정 목록
    connectWebSocket();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init, { once: true });
  } else {
    init();
  }
})();