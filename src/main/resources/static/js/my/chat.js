/**
 * chat.js — GoodeeB2B 1:1 채팅 문의 페이지
 *
 * 역할:
 *  - 페이지 로드 시 Thymeleaf model(chatList)로 채팅방 목록 초기 렌더링
 *  - WebSocket(STOMP)으로 실시간 메시지 수신 및 채팅방 목록 최신화
 *  - 더블클릭으로 채팅방 입장 → GET /api/chat/messages?chatId={encryptedId}
 *  - 채팅 종료 모달 (axios.post → 상태 변경)
 *  - 신고하기 모달 (axios.post → 관리자 알림)
 *  - '...' 미니 팝업 → 주문 내역 보기
 *
 * 백엔드 DTO 매핑:
 *  ChatItemResponseDto : chatId(암호화), lastMessage, lastMessageTime, closed(boolean),
 *                        orderId, productName, productImage
 *  MessageResponseDto  : senderName("나" | "상대방"), content, createdAt
 *
 * WebSocket 경로:
 *  endpoint  : /ws
 *  subscribe : /chat/room/{chatId}  — 실시간 메시지(MessageResponseDto)
 *  subscribe : /chat/item/{chatId}  — 채팅방 목록 아이템 최신화(ChatItemResponseDto)
 *  send      : /app/chat/send       — 메시지 전송 { chatId, content }
 */
'use strict';

(() => {
  if (window.__goodeeChat1to1Initialized) return;
  window.__goodeeChat1to1Initialized = true;

  /* ═══════════════════════════════════════
     상태
  ═══════════════════════════════════════ */
  const state = {
    rooms: [],            // ChatItemResponseDto[]
    currentRoomId: null,          // 평문 roomId
    currentEncryptedChatId: null, // REST/전송용(해시)
    popupChatId: null,    // '...' 팝업이 열린 chatId
    stompClient: null,
    _itemsSub: null,      // 현재 방 목록 아이템 구독
    _errorSub: null,
    _roomSub: null,       // 현재 방 메시지 구독
    scrollThrottled: false,
    lastVisibleStartIndex: 0,
    lastReadMessageId: 0,
    isLoadingPrev: false,
    isLoadingNext: false,
    hasPrev: true,
    hasNext: true,
    readSyncTimer: null,
    skipNextBottomLoad: false,
    // 채팅방 목록 무한 스크롤
    roomListPage: 0,
    roomListHasMore: true,
    isLoadingRoomList: false,
  };

  /* ═══════════════════════════════════════
     CSRF 토큰
  ═══════════════════════════════════════ */
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content
    || document.querySelector('input[name="_csrf"]')?.value
    || '';

  /* ═══════════════════════════════════════
     DOM 캐싱
  ═══════════════════════════════════════ */
  const $  = (id) => document.getElementById(id);
  const el = {
    // 채팅방
    emptyState:       $('chatEmptyState'),
    chatRoom:         $('chatRoom'),
    productName:      $('chatRoomProductName'),
    partner:          $('chatRoomPartner'),
    messages:         $('chatMessages'),
    closedBanner:     $('chatClosedBanner'),
    composer:         $('chatComposer'),
    input:            $('chatInput'),
    sendBtn:          $('chatSendBtn'),
    endBtn:           $('chatEndBtn'),
    reportBtn:        $('chatReportBtn'),
    // 리스트
    chatList:         $('chatList'),
    chatListCount:    $('chatListCount'),
    chatListEmpty:    $('chatListEmpty'),
    // 종료 모달
    endModal:         $('chatEndModal'),
    endModalConfirm:  $('chatEndModalConfirm'),
    endModalCancel:   $('chatEndModalCancel'),
    endModalClose:    $('chatEndModalClose'),
    // 신고 모달
    reportModal:      $('chatReportModal'),
    reportType:       $('reportType'),
    reportContent:    $('reportContent'),
    reportConfirm:    $('chatReportModalConfirm'),
    reportCancel:     $('chatReportModalCancel'),
    reportClose:      $('chatReportModalClose'),
    // 미니 팝업
    itemPopup:        $('chatItemPopup'),
    itemOrderBtn:     $('chatItemOrderBtn'),
    // 1:1 문의하기 모달
    newBtn:               $('chatNewBtn'),
    newModal:             $('chatNewModal'),
    newModalClose:        $('chatNewModalClose'),
    newModalCancel2:      $('chatNewModalCancel2'),
    newStep2Inquiry:      $('chatNewStep2Inquiry'),
    newStep2Product:      $('chatNewStep2Product'),
    newConfirm:           $('chatNewConfirm'),
    inquiryCategory:      $('inquiryCategory'),
    inquiryInitMessage:   $('inquiryInitMessage'),
    buyerProductSelect:   $('buyerProductSelect'),
    sellerOrderSelect:    $('sellerOrderSelect'),
    newProductBuyer:      $('chatNewProductBuyer'),
    newProductSeller:     $('chatNewProductSeller'),
  };

  /* ═══════════════════════════════════════
     채팅방 목록 조회 (API 기반 무한 스크롤)
     reset=true(기본): 첫 로딩 → 목록 초기화 후 전체 재렌더링
     reset=false: 무한 스크롤 추가 로딩 → 기존 목록 끝에 추가
     서버 응답: { content: [...], hasNext: boolean }
  ═══════════════════════════════════════ */
  function fetchRoomList(reset = true) {
    if (state.isLoadingRoomList) return;
    if (!reset && !state.roomListHasMore) return;

    const { type } = detectChatContext();
    let url;
    if (type === 'INQUIRY') url = '/api/chat/rooms/inquiry';
    else if (type === 'PRODUCT') {
      const path = window.location.pathname;
      url = path.includes('/chat/seller') ? '/api/chat/rooms/seller' : '/api/chat/rooms/buyer';
    }

    if (reset) {
      state.roomListPage    = 0;
      state.roomListHasMore = true;
      state.rooms           = [];
      el.chatList.innerHTML = '<li style="padding:20px; text-align:center; color:var(--p-muted); font-size:13px;">불러오는 중...</li>';
      el.chatListEmpty.hidden = true;
    }

    state.isLoadingRoomList = true;

    axios.get(url, { params: { page: state.roomListPage, size: ROOM_PAGE_SIZE } })
      .then((res) => {
        const raw     = res.data?.data;
        const list    = raw?.content || [];
        const hasNext = raw?.hasNext ?? false;

        const newRooms = list.map(normalizeRoom);
        state.rooms    = reset ? newRooms : state.rooms.concat(newRooms);
        state.roomListHasMore = hasNext;
        state.roomListPage   += 1;

        if (reset) {
          renderRoomList();
        } else {
          appendRoomItems(newRooms);
        }
      })
      .catch((err) => {
        console.error('[chat.js] 목록 조회 실패:', err);
        if (reset) {
          el.chatList.innerHTML = '<li style="padding:20px; text-align:center; color:var(--p-red); font-size:13px;">목록을 불러오지 못했습니다.</li>';
        }
      })
      .finally(() => {
        state.isLoadingRoomList = false;
      });
  }

  /**
   * 서버 ChatItemResponseDto를 내부 room 객체로 정규화
   * @param {Object} dto
   * @returns {Object}
   */
  function normalizeRoom(dto) {
    const lastReadMessageId = dto.lastReadMessageId ?? null;
    const lastMessageId     = dto.lastMessageId ?? null;
    // 마지막 메시지가 있는데 읽은 메시지 ID가 없거나 서로 다르면 미열람
    const hasUnread = !!lastMessageId && lastReadMessageId !== lastMessageId;

    return {
        roomId: dto.chatId ?? null,
        encryptedChatId: dto.encryptChatId ?? null,
        productName: dto.productName || '',
        productImage: dto.productImage || null,
        lastMessage: dto.lastMessage || '',
        lastMessageTime: dto.lastMessageTime || null,
        closed: dto.closed === true,
        orderId: dto.orderId || null,
        chatType: dto.chatType || null,
        inquiryType: dto.inquiryType || null,
        partnerName: dto.partnerName || null,
        lastReadMessageId,
        lastMessageId,
        hasUnread,
    };
  }

  /* ═══════════════════════════════════════
     웹소켓 연결 (SockJS + STOMP)
  ═══════════════════════════════════════ */
  function connectWebSocket() {

    const isLoggedIn = document.getElementById('isLoggedIn')?.value === 'true';
    if(!isLoggedIn) return;

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';

    // 재시도 관리를 위한 변수
    let retryCount = 0;
    const MAX_RETRY_COUNT = 5;

    state.stompClient = new StompJs.Client({
      brokerURL: `${protocol}`+'//'+`${window.location.host}/ws`,
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,

      // 연결 성공 시
      onConnect: (frame) => {
        retryCount = 0; // 연결 성공 시 횟수 초기화
        if (state.currentRoomId) {
          subscribeRoom(state.currentRoomId);
        }
        state._itemsSub = state.stompClient.subscribe(`/user/chat/items`, (frame) => {
          const updatedItem = JSON.parse(frame.body);  // ChatItemResponseDto
          const executeItem = normalizeRoom(updatedItem);
          if(typeof executeItem !== 'undefined' && executeItem !== null){
            const { type, role } = detectChatContext();
            if(executeItem.chatType === 'PRODUCT'){
                if(role === __roleType) updateRoomInList(normalizeRoom(updatedItem));
            }
            else if(executeItem.chatType === 'INQUIRY' && type === 'INQUIRY'){
                updateRoomInList(normalizeRoom(updatedItem));
            }
          }
        });
        state._errorSub = state.stompClient.subscribe('/user/chat/error', (frame) => {
          const payload = JSON.parse(frame.body);

          showToast(payload.content || '메시지 전송에 실패했습니다.');
        });
      },

      // WebSocket 연결이 닫혔을 때 (StompJs에서 제공하는 콜백)
      onWebSocketClose: (evt) => {
        retryCount++;
        console.log(`연결 종료. 재시도 중: ${retryCount}/${MAX_RETRY_COUNT}`);

        if (retryCount >= MAX_RETRY_COUNT) {
          console.error('최대 재시도 횟수 도달. 재연결을 중지합니다.');
          state.stompClient.deactivate(); // 클라이언트 비활성화

          // 사용자에게 알림 표시 (예시)
          alert('서버와의 연결이 원활하지 않습니다. 페이지를 새로고침 해주세요.');
        }
      },

      // STOMP 수준의 에러 발생 시
      onStompError: (frame) => {
        console.error('Broker reported error: ' + frame.headers['message']);
        console.error('Additional details: ' + frame.body);
      }
    });

    // 연결 시작
    state.stompClient.activate();
  }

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

  /* ═══════════════════════════════════════
     메시지 영역 내 새 메시지 토스트
  ═══════════════════════════════════════ */
  function showNewMessageToast() {
    // 이미 떠 있으면 중복 생성 방지
    if (el.messages.querySelector('.chat-new-msg-toast')) return;

    const toast = document.createElement('button');
    toast.type = 'button';
    toast.className = 'chat-new-msg-toast';
    toast.innerHTML = '<i class="fas fa-arrow-down"></i> 새 메시지가 있습니다';

    // el.messages 안에서 position:sticky 하단 고정
    el.messages.appendChild(toast);

    // 클릭 시 스크롤 이동 후 제거
    toast.addEventListener('click', () => {
      scrollToBottom();
      removeNewMessageToast();
    });

    // 5초 후 자동 제거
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
     채팅방 구독 (입장 시)
     - /chat/room/{chatId}  : 실시간 메시지 (MessageResponseDto)
     - /chat/item/{chatId}  : 채팅방 목록 아이템 최신화 (ChatItemResponseDto)
       → ChatService.getCurrentChatItem / getCurrentMessage 가 서버에서 push
  ═══════════════════════════════════════ */
  function subscribeRoom(chatId) {
    if (!state.stompClient?.connected) return;

    // 이전 구독 해제
    if (state._roomSub) state._roomSub.unsubscribe();

    // 실시간 메시지 수신 (MessageResponseDto)
    // senderName: "나" | "상대방", content, createdAt
    state._roomSub = state.stompClient.subscribe(`/user/chat/room/${chatId}`, async (frame) => {
      const msg = JSON.parse(frame.body);
      appendMessage(msg);

      // append 전에 현재 위치를 먼저 판단해야 함
      const shouldStickBottom = isNearBottom(el.messages);

      const room = state.rooms.find(r => r.roomId === state.currentRoomId);
      if (room && msg.messageId != null) {
        room.lastMessageId = Number(msg.messageId);
      }

      if (shouldStickBottom) {
        scrollToBottom();
        await updateLastReadMessageById(msg.messageId);
      } else {
        showNewMessageToast();
      }
    });
  }

  /* ═══════════════════════════════════════
     마지막 읽은 메세지 최신화
  ═══════════════════════════════════════ */

  async function updateLastReadMessageById(messageId) {
    if (!state.currentEncryptedChatId || !messageId) return;
    if (Number(messageId) <= Number(state.lastReadMessageId || 0)) return;

    const data = {
      chatId: state.currentEncryptedChatId,
      messageId
    };

    try {
      await axios.post('/api/chat/lastestMessage', data, {
        headers: {
          "X-CSRF-TOKEN": csrfToken
        }
      });

      state.lastReadMessageId = Number(messageId);

      const room = state.rooms.find(r => r.roomId === state.currentRoomId);
      if (room) {
        room.lastReadMessageId = Number(messageId);
        room.hasUnread = room.lastMessageId != null && room.lastMessageId !== room.lastReadMessageId;
      }
    } catch (error) {
      console.error('마지막 읽은 메시지 업데이트 실패', error);
    }
  }

  /* ═══════════════════════════════════════
     채팅방 목록 렌더링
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
      el.chatListCount.textContent = '0개';
      return;
    }

    el.chatList.hidden = false;
    el.chatListEmpty.hidden = true;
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
      if (entries[0].isIntersecting) fetchRoomList(false);
    }, { root: el.chatList.closest('.chat-list-wrap') || null, threshold: 0.1 });

    _roomListObserver.observe(_roomListSentinel);
  }

  function disconnectRoomListObserver() {
    if (_roomListObserver) { _roomListObserver.disconnect(); _roomListObserver = null; }
    if (_roomListSentinel) { _roomListSentinel.remove(); _roomListSentinel = null; }
  }

  function buildRoomItem(room) {
    const isClosed = room.closed;
    const isActive = room.roomId === state.currentRoomId;
    const hasUnread = room.hasUnread && !isActive;
    const preview  = (room.lastMessage || '').slice(0, 20)
                   + ((room.lastMessage || '').length > 20 ? '...' : '');
    const { type } = detectChatContext();

    const li = document.createElement('li');
    li.className = [
      'chat-list-item',
      isClosed  ? 'chat-list-item--closed'  : '',
      isActive  ? 'chat-list-item--active'  : '',
      hasUnread ? 'chat-list-item--unread'  : '',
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
        <p class="chat-list-item__product" title="${escapeHtml(room.productName || room.inquiryType || '')}">${escapeHtml(room.productName || room.inquiryType || '')}</p>
        <div class="chat-list-item__meta">
          <span class="chat-list-item__preview" title="${escapeHtml(room.lastMessage || '')}">${escapeHtml(preview) || '메시지 없음'}</span>
          <span class="chat-list-item__date">${formatDate(room.lastMessageTime)}</span>
        </div>
        <span class="chat-list-item__status ${isClosed ? '' : 'chat-list-item__status--active'}">
          ${isClosed ? '종료' : '진행 중'}
        </span>
      </div>
      ${type === 'PRODUCT' ?
      `<button type="button" class="chat-list-item__more" data-chat-id="${room.encryptedChatId}" aria-label="더보기" title="더보기">
        ···
      </button>`
      : ''}
    `;

    // 더블클릭 → 채팅방 입장
    li.addEventListener('dblclick', (e) => {
      if (e.target.closest('.chat-list-item__more')) return;
      enterRoom(room);
    });

    // '...' 버튼 → 미니 팝업
    li.querySelector('.chat-list-item__more')?.addEventListener('click', (e) => {
      e.stopPropagation();
      openItemPopup(e.currentTarget, room.encryptedChatId);
    });

    return li;
  }

  /**
   * WebSocket push로 받은 최신 ChatItemResponseDto로 목록 1개 갱신
   */
  function updateRoomInList(updatedRoom) {
    // 1. 기존 데이터 찾기 (DOM이 아닌 state.rooms에서)
    const existingRoom = state.rooms.find(r => r.roomId === updatedRoom.roomId);

    // 2. 데이터 병합: 기존 데이터가 있으면 유지하고, updatedRoom으로 덮어씀
    const nextRoom = {
      ...(existingRoom || {}),
      ...updatedRoom,
      // 명시적으로 "비어있으면 기존 것 사용" 처리
      partnerName: updatedRoom.partnerName || existingRoom?.partnerName,
      productImage: updatedRoom.productImage || existingRoom?.productImage,
      productName: updatedRoom.productName || existingRoom?.productName,
      hasUnread: updatedRoom.roomId !== state.currentRoomId,
    };
    console.log('nextRoom: ', nextRoom);

    const idx = state.rooms.findIndex(r => r.roomId === nextRoom.roomId);
    if (idx !== -1) {
      state.rooms.splice(idx, 1);
    }

    const nextTime = new Date(nextRoom.lastMessageTime).getTime();
    let insertIdx = state.rooms.findIndex((room) => {
      return new Date(room.lastMessageTime).getTime() < nextTime;
    });

    if (insertIdx === -1) insertIdx = state.rooms.length;
    state.rooms.splice(insertIdx, 0, nextRoom);

    if(!existingRoom){
       renderRoomList();
       return;
   }

    const oldItem = el.chatList.querySelector(
      `.chat-list-item[data-chat-id="${existingRoom.encryptedChatId}"]`
    );

    if (!oldItem) {
      renderRoomList();
      return;
    }

    const newItem = buildRoomItem(nextRoom);
    oldItem.replaceWith(newItem);

    const isActive = nextRoom.roomId === state.currentRoomId;
    const isClosed = nextRoom.closed;

    if(isClosed && isActive){
        console.log('종료 & 활성화');
        el.endBtn.hidden       = isClosed;
        el.endBtn.classList.toggle('is-active', !isClosed);
        el.input.disabled      = isClosed;
        el.sendBtn.disabled    = isClosed;
        el.closedBanner.hidden = !isClosed;
        el.closedBanner.classList.toggle('is-active', isClosed);
    }

    // 위치가 바뀌었으면 DOM에서도 같은 순서로 맞춰줌
    const prevRoom = state.rooms[insertIdx - 1];
    const prevItem = prevRoom
      ? el.chatList.querySelector(`.chat-list-item[data-chat-
      id="${prevRoom.encryptedChatId}"]`)
      : null;

    if (prevItem) {
      prevItem.after(newItem);
    } else {
      el.chatList.prepend(newItem);
    }
  }

  function patchRoomItem(itemEl, room, isCurrentRoom) {
    itemEl.classList.toggle('chat-list-item--closed', !!room.closed);
    itemEl.classList.toggle('chat-list-item--active', !!isCurrentRoom);
    itemEl.classList.toggle('chat-list-item--unread', !!room.hasUnread && !isCurrentRoom);

    itemEl.querySelector('.chat-list-item__preview').textContent =
      room.lastMessage ? room.lastMessage.slice(0, 20) : '메시지 없음';

    itemEl.querySelector('.chat-list-item__date').textContent =
      formatDate(room.lastMessageTime);

    const statusEl = itemEl.querySelector('.chat-list-item__status');
    if (statusEl) {
      statusEl.textContent = room.closed ? '종료' : '진행 중';
      statusEl.classList.toggle('chat-list-item__status--active', !room.closed);
    }
  }


  /* ═══════════════════════════════════════
     채팅방 입장
  ═══════════════════════════════════════ */
  function enterRoom(room) {
    state.currentRoomId = room.roomId;
    state.currentEncryptedChatId = room.encryptedChatId;

    // 해당 방 미열람 뱃지 초기화 + lastReadMessageId 동기화 (재진입 시 오탐 방지)
    const currentRoom = state.rooms.find(r => r.roomId === room.roomId) || room;
    if (currentRoom !== room) {
      currentRoom.hasUnread = false;
      currentRoom.lastReadMessageId = currentRoom.lastMessageId;
    }
    // DOM에서 직접 --unread 클래스 제거 (이미 렌더된 li 즉시 반영)
    el.chatList
      .querySelector(`.chat-list-item[data-chat-id="${room.encryptedChatId}"]`)
      ?.classList.remove('chat-list-item--unread');

    // UI 전환
    el.emptyState.hidden = true;
    el.emptyState.classList.add('is-none');
    el.chatRoom.hidden = false;
    el.chatRoom.classList.add('is-active');

    // 헤더 정보
    el.productName.textContent = room.productName || room.inquiryType || '';
    el.partner.textContent     = currentRoom.partnerName || '상대방';  // senderName은 메시지 단위로 표시

    // 버튼/입력 상태 (closed boolean)
    const isClosed = room.closed;
    el.endBtn.hidden       = isClosed;
    el.endBtn.classList.toggle('is-active', !isClosed);
    el.input.disabled      = isClosed;
    el.sendBtn.disabled    = isClosed;
    el.closedBanner.hidden = !isClosed;
    el.closedBanner.classList.toggle('is-active', isClosed);

    // 리스트 활성 표시 갱신
    document.querySelectorAll('.chat-list-item').forEach((item) => {
      item.classList.toggle('chat-list-item--active', item.dataset.chatId === room.encryptedChatId);
    });

    // 이전 메시지 로드 (REST)
    loadMessages(room.encryptedChatId);

    // WebSocket 구독
    subscribeRoom(room.roomId);
  }

  /* ═══════════════════════════════════════
     이전 메시지 로드
     GET /api/chat/messages?chatId={encryptedChatId}
     → List<MessageResponseDto>: senderName("나"|"상대방"), content, createdAt
  ═══════════════════════════════════════ */
  function loadMessages(chatId) {
    // 방 전환 시 이전 방의 페이지네이션 상태 초기화
    state.hasPrev = true;
    state.hasNext = true;
    state.isLoadingPrev = false;
    state.isLoadingNext = false;
    state.lastVisibleStartIndex = 0;

    // 지연 로딩 방지
    const requestToken = Date.now();
    state.currentMessageLoadToken = requestToken;
    el.messages.innerHTML = '<div style="text-align:center; color: var(--p-muted); font-size:13px; padding: 20px;">메시지를 불러오는 중...</div>';

    axios.get('/api/chat/messages', { params: { chatId } })
      .then((res) => {
        // 지연 응답 방지 1, 2
        if (state.currentEncryptedChatId !== chatId) return;
        if (state.currentMessageLoadToken !== requestToken) return;

        if (res.data?.success && res.data.data) {
          const messageData = res.data.data.messagesOfChat || [];
          const lastReadMessageId = res.data.data.lastReadMessageId;
          renderMessages(messageData, lastReadMessageId);
        } else {
          showMessageError();
        }
      })
      .catch((err) => {
        showMessageError();
      });
  }

  async function loadPreviousMessages(anchorMessageId) {
    if (state.isLoadingPrev || !state.hasPrev || !state.currentEncryptedChatId) return;

    state.isLoadingPrev = true;
    const beforeHeight = el.messages.scrollHeight;

    try {
      const res = await axios.get('/api/chat/messages/prev', {
        params: {
          chatId: state.currentEncryptedChatId,
          beforeMessageId: anchorMessageId,
          size: PAGE_SIZE
        }
      });

      const anchorEl = el.messages.querySelector(`[data-id="${anchorMessageId}"]`);
      const prevTop = anchorEl?.getBoundingClientRect().top;

      const olderMessages = res.data?.data || [];

      if (!olderMessages.length) {
        state.hasPrev = false;
        return;
      }

      prependMessages(olderMessages);

      if (anchorEl) {
        const newTop = anchorEl.getBoundingClientRect().top;
        el.messages.scrollTop += (newTop - prevTop);
      }
    } catch (error) {
      console.error('이전 메시지 로드 실패', error);
    } finally {
      state.isLoadingPrev = false;
    }
  }

  async function loadNextMessages(anchorMessageId) {
    if (state.isLoadingNext || !state.hasNext || !state.currentEncryptedChatId) return;

    state.isLoadingNext = true;
    try {
      const res = await axios.get('/api/chat/messages/next', {
        params: {
          chatId: state.currentEncryptedChatId,
          afterMessageId: anchorMessageId,
          size: PAGE_SIZE
        }
      });

      const newerMessages = res.data?.data || [];

      if (!newerMessages.length) {
        state.hasNext = false;
        return;
      }

      appendMessages(newerMessages);

//      if (newerMessages.length) {
//        const lastMsg = newerMessages[newerMessages.length - 1];
//        if (lastMsg.messageId != null) {
//          await updateLastReadMessageById(lastMsg.messageId);
//        }
//      }
    } catch (error) {
      console.error('error', error);
    } finally {
      state.isLoadingNext = false;
    }
  }


  function appendMessages(messages) {
    messages.forEach((msg) => appendMessage(msg));
  }

  function prependMessages(messages) {
    const fragment = document.createDocumentFragment();
    let lastDate = null;

    messages.forEach((msg) => {
      const msgDate = formatDateOnly(msg.createdAt);
      if (msgDate !== lastDate) {
        fragment.appendChild(buildDateDivider(msgDate));
        lastDate = msgDate;
      }
      fragment.appendChild(buildMessageEl(msg));
    });

    // fragment 마지막 날짜와 DOM 맨 위 날짜 구분선이 같으면 DOM 것을 제거
    const firstDomDivider = el.messages.querySelector('.chat-date-divider');
    if (firstDomDivider && lastDate && firstDomDivider.textContent === lastDate) {
      firstDomDivider.remove();
    }

    el.messages.prepend(fragment);
  }

  async function handleMessageScroll() {
    if (!state.currentRoomId) return;

    const container = el.messages;
    let messages = getMessageElements();

    if (!messages.length) return;

    let visibleRange = getVisibleRange(container, messages);
    if (visibleRange.startIndex === -1) return;

    const nearBottom = isNearBottom(container);

    // 상단 근접 시 이전 메시지 로드
    if (isNearTop(container) && visibleRange.firstVisible) {
      const anchorId = getMessageId(visibleRange.firstVisible);
      if (anchorId != null) {
        await loadPreviousMessages(anchorId);
        messages = getMessageElements();
        visibleRange = getVisibleRange(container, messages);
        if (visibleRange.startIndex === -1) return;
      }
    }

    const candidate = getLastReadCandidate(container, messages, visibleRange);
    const candidateId = getMessageId(candidate);
    // 하단 근접 시 다음 메시지 로드
    // scrollToBottom 직후 1회는 무시
    if (nearBottom && visibleRange.lastVisible) {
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
        try {
          await handleMessageScroll();
        } finally {
          state.scrollThrottled = false;
        }
      });
    });
  }


  function showMessageError() {
    el.messages.innerHTML = '<div style="text-align:center; color: var(--p-red); font-size:13px; padding: 20px;">메시지를 불러오지 못했습니다.</div>';
  }

  /**
   * MessageResponseDto[] 렌더링
   * senderName: "나" | "상대방"
   * content, createdAt (ISO string)
   */
  function renderMessages(messages, lastReadMessageId) {
    el.messages.innerHTML = '';
    state.lastReadMessageId = Number(lastReadMessageId || 0);
    let lastDate = null;


    // 초기 렌더링 중 스크롤 이벤트 재진입 방지
    state.scrollThrottled = true;
    messages.forEach((msg) => {
      const msgDate = formatDateOnly(msg.createdAt);

      if (msgDate !== lastDate) {
        el.messages.appendChild(buildDateDivider(msgDate));
        lastDate = msgDate;
      }
      const msgEl = buildMessageEl(msg);
      el.messages.appendChild(msgEl);
    });
    requestAnimationFrame(() => {
      const container = el.messages;
      const prevScrollBehavior = container.style.scrollBehavior;

      container.style.scrollBehavior = 'auto';

      if (lastReadMessageId) {
        const targetEl = container.querySelector(`[data-id="${lastReadMessageId}"]`);
        const chatInputHeight = el.composer.clientHeight;

        if (targetEl) {
            const top = targetEl.offsetTop - ((container.clientHeight - targetEl.offsetHeight) / 2) - chatInputHeight;
            container.scrollTop = Math.max(0, top);
        } else {
            scrollToBottom();
        }
        state.hasNext = !isNearBottom(container);
      } else {
        scrollToBottom();
      }
      requestAnimationFrame(() => {
        container.style.scrollBehavior = prevScrollBehavior;
        state.scrollThrottled = false;

        const messageEls = getMessageElements();
        if (!messageEls.length) return;

        const visibleRange = getVisibleRange(container, messageEls);
        const candidate = getLastReadCandidate(container, messageEls, visibleRange);
        const candidateId = getMessageId(candidate);

        if (candidateId != null && candidateId > Number(state.lastReadMessageId || 0)) {
            updateLastReadMessageById(candidateId);
        } else if (messages.length) {
          const lastMsg = messages[messages.length - 1];
          if (lastMsg?.messageId != null) {
            updateLastReadMessageById(lastMsg.messageId);
          }
        }
      });
  });                                                                                           }

  /**
   * 실시간 메시지 1개 추가 (WebSocket push)
   */
  function appendMessage(msg) {
    // 날짜 구분선 처리
    const msgDate = formatDateOnly(msg.createdAt);

    // 1. 모든 날짜 구분선을 가져옵니다.
    const allDividers = el.messages.querySelectorAll('.chat-date-divider');
    // 2. 마지막 요소를 선택합니다. (없으면 null)
    const lastDivider = allDividers.length > 0 ? allDividers[allDividers.length - 1] : null;

    if (!lastDivider || lastDivider.textContent !== msgDate) {
      el.messages.appendChild(buildDateDivider(msgDate));
    }
    el.messages.appendChild(buildMessageEl(msg));
  }

  /**
   * MessageResponseDto → DOM 엘리먼트
   * senderName "나" 이면 내 말풍선(--out), 그 외 상대방(--in)
   */
  function buildMessageEl(msg) {
    const isMine = msg.senderName === '나';
    const div = document.createElement('div');
    div.className = `chat-msg ${isMine ? 'chat-msg--out' : 'chat-msg--in'}`;

    const currentRoom = state.rooms.find((r) => r.roomId === state.currentRoomId);

    div.innerHTML = `
      ${!isMine ? `<div class="chat-msg__avatar"><i class="fas fa-user" aria-hidden="true"></i></div>` : ''}
      <div class="chat-msg__bubble-wrap">
        ${!isMine ? `<p class="chat-msg__name">${escapeHtml(currentRoom?.partnerName || '상대방')}</p>` : ''}
        <div class="chat-msg__bubble">${escapeHtml(msg.content)}</div>
        <span class="chat-msg__time">${formatTime(msg.createdAt)}</span>
      </div>
    `;
    if (msg.messageId != null) {
      div.dataset.id = msg.messageId;
    }
    return div;
  }

  function buildDateDivider(dateStr) {
    const div = document.createElement('div');
    div.className = 'chat-date-divider';
    div.textContent = dateStr;
    return div;
  }

  function scrollToBottom() {
    el.messages.scrollTop = el.messages.scrollHeight;
  }

  const TOP_THRESHOLD = 200;
  const BOTTOM_THRESHOLD = 200;
  const READ_VISIBLE_RATIO = 0.5;
  const READ_DEBOUNCE_MS = 120;
  const PAGE_SIZE = 20;
  const ROOM_PAGE_SIZE = 10;   // 채팅방 목록 무한 스크롤 단위

  function isNearTop(container) {
    return container.scrollTop <= TOP_THRESHOLD;
  }

  function isNearBottom(container) {
    return container.scrollHeight - (container.scrollTop + container.clientHeight - el.composer.clientHeight) <= BOTTOM_THRESHOLD;
  }

  function getMessageElements() {
    return el.messages.querySelectorAll('.chat-msg[data-id]');
  }

  function getMessageId(msgEl) {
    if (!msgEl?.dataset?.id) return null;
    const id = Number(msgEl.dataset.id);
    return Number.isNaN(id) ? null : id;
  }

  function getVisibleRange(container, messages) {
    const viewportTop = container.scrollTop;
    const viewportBottom = viewportTop + container.clientHeight - el.composer.clientHeight;
    const length = messages.length;

    if (!length) {
      return { startIndex: -1, endIndex: -1, firstVisible: null, lastVisible: null };
    }

    let start = Math.min(state.lastVisibleStartIndex, length - 1);
    if (start < 0) start = 0;

    while (start > 0) {
      const el = messages[start];
      if (el.offsetTop <= viewportTop) break;
      start--;
    }

    while (start < length - 1) {
      const el = messages[start];
      const bottom = el.offsetTop + el.offsetHeight;
      if (bottom >= viewportTop) break;
      start++;
    }

    let firstVisible = null;
    let startIndex = -1;

    for (let i = start; i < length; i++) {
      const msgEl = messages[i];
      const top = msgEl.offsetTop;
      const bottom = top + msgEl.offsetHeight;

      if (bottom < viewportTop) continue;
      if (top > viewportBottom) break;

      firstVisible = msgEl;
      startIndex = i;
      break;
    }

    if (startIndex === -1) {
      return { startIndex: -1, endIndex: -1, firstVisible: null, lastVisible: null };
    }

    let lastVisible = firstVisible;
    let endIndex = startIndex;

    for (let i = startIndex; i < length; i++) {
      const msgEl = messages[i];
      if (msgEl.offsetTop > viewportBottom) break;
      lastVisible = msgEl;
      endIndex = i;
    }

    state.lastVisibleStartIndex = startIndex;

    return { startIndex, endIndex, firstVisible, lastVisible };
  }

  function getLastReadCandidate(container, messages, visibleRange) {
    if (!messages.length) return null;

    // 하단 근접 시에는 마지막 메시지를 무조건 읽음 처리
    if (isNearBottom(container)) {
      return messages[messages.length - 1] || null;
    }

    const containerRect = container.getBoundingClientRect();
    const targetY = containerRect.top + (container.clientHeight);

    let candidate = null;
    let minDistance = Number.POSITIVE_INFINITY;

    for (let i = 0; i < messages.length; i++) {
      const msgEl = messages[i];
      const rect = msgEl.getBoundingClientRect();

      if (rect.bottom <= containerRect.top) continue;
      if (rect.top >= containerRect.bottom) break;

      const messageCenter = rect.top + (rect.height / 2);
      const distance = Math.abs(messageCenter - targetY);

      if (distance < minDistance) {
        minDistance = distance;
        candidate = msgEl;
      }
    }

    return candidate;
  }

  function scheduleReadSync(messageId) {
    clearTimeout(state.readSyncTimer);
    state.readSyncTimer = setTimeout(() => {
      updateLastReadMessageById(messageId);
    }, READ_DEBOUNCE_MS);
  }

  /* ═══════════════════════════════════════
     메시지 전송
     /app/chat/send → { chatId, content }
  ═══════════════════════════════════════ */
  function sendMessage() {
    const content = el.input.value.trim();
    el.input.value = '';

    if (!content || !state.currentEncryptedChatId || !state.stompClient?.connected) return;

    // 신규 문법: send 대신 publish 사용
    state.stompClient.publish({
      destination: '/app/chat/send',
      body: JSON.stringify({
        chatId: state.currentEncryptedChatId,
        content
      })
    });

    el.input.value = '';
    el.input.focus();
  }

  /* ═══════════════════════════════════════
     채팅 종료 모달
  ═══════════════════════════════════════ */
  function openEndModal() {
    el.endModal.hidden = false;
  }

  function closeEndModal() {
    el.endModal.hidden = true;
  }

  function confirmEnd() {
    const chatId = state.currentEncryptedChatId;
    if (!chatId) return;

    axios.post(`/api/chat/close`, { chatId }, {
        headers: {
            "X-CSRF-TOKEN": csrfToken
        }
    })
      .then(() => {
        // 상태 반영
        const room = state.rooms.find((r) => r.encryptedChatId  === chatId);
        if (room) room.closed = true;
        // 현재 열린 채팅방 UI 업데이트
//        el.endBtn.hidden       = true;
//        el.endBtn.classList.remove('is-active');
//        el.input.disabled      = true;
//        el.sendBtn.disabled    = true;
//        el.closedBanner.hidden = false;
//        el.closedBanner.classList.add('is-active');

        renderRoomList();
        closeEndModal();
      })
      .catch((err) => {
        console.error('[chat.js] 채팅 종료 실패:', err);
        alert('채팅 종료 처리 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.');
      });
  }

  /* ═══════════════════════════════════════
     신고하기 모달
  ═══════════════════════════════════════ */
  function openReportModal() {
    el.reportType.value    = '';
    el.reportContent.value = '';
    el.reportModal.hidden  = false;
  }

  function closeReportModal() {
    el.reportModal.hidden = true;
  }

  async function confirmReport() {
    const chatId  = state.currentEncryptedChatId;
    const type    = el.reportType.value;
    const content = el.reportContent.value.trim();

    if (!type) {
      el.reportType.focus();
      showToast('신고 유형을 선택해주세요.');
      return;
    }
    if (!content) {
      el.reportContent.focus();
      showToast('상세 내용을 입력해주세요.');
      return;
    }

    el.reportConfirm.disabled = true;

    await axios.post('/api/chat/report', { chatId, reportType: type, content }, {
        headers: {
            "X-CSRF-TOKEN": csrfToken
        }
    })
      .then((res) => {
        closeReportModal();
        showReportResultModal(true,  '신고가 접수되었습니다.', '관리자가 검토 후 조치할 예정입니다.');
      })
      .catch((err) => {
        console.error('[chat.js] 신고 실패:', err);
        const message = err.response?.data?.message || '잠시 후 다시 시도해주세요.';
        closeReportModal();
        showReportResultModal(false, '신고 접수에 실패했습니다.', message);
      })
      .finally(() => {
        el.reportConfirm.disabled = false;
      });
  }

  /**
   * 신고 결과를 별도 모달로 표시 (기존 신고 모달은 이미 닫힌 상태)
   * @param {boolean} isSuccess
   * @param {string}  title
   * @param {string}  desc
   */
  function showReportResultModal(isSuccess, title, desc) {
    // 이미 떠 있는 결과 모달 제거
    document.getElementById('chatReportResultModal')?.remove();

    const overlay = document.createElement('div');
    overlay.id        = 'chatReportResultModal';
    overlay.className = 'mp-modal-backdrop';
    overlay.setAttribute('role', 'dialog');
    overlay.setAttribute('aria-modal', 'true');

    overlay.innerHTML = `
      <div class="mp-modal" style="max-width:380px; text-align:center;">
        <div class="mp-modal__head" style="justify-content:flex-end; border-bottom:none; padding-bottom:0;">
          <button type="button" class="mp-modal__close" aria-label="닫기" id="chatReportResultClose">
            <i class="fas fa-times"></i>
          </button>
        </div>
        <div class="mp-modal__body" style="padding-top:8px; padding-bottom:24px;">
          <div class="chat-report-result-icon ${isSuccess ? 'chat-report-result-icon--success' : 'chat-report-result-icon--error'}">
            <i class="fas ${isSuccess ? 'fa-check' : 'fa-exclamation'}"></i>
          </div>
          <p class="chat-report-result-title">${escapeHtml(title)}</p>
          <p class="chat-report-result-desc">${escapeHtml(desc)}</p>
        </div>
        <div class="mp-modal__foot" style="justify-content:center; padding-top:0;">
          <button type="button" class="btn-primary" id="chatReportResultOk" style="min-width:100px;">확인</button>
        </div>
      </div>
    `;

    document.body.appendChild(overlay);

    const close = () => overlay.remove();
    overlay.querySelector('#chatReportResultClose').addEventListener('click', close);
    overlay.querySelector('#chatReportResultOk').addEventListener('click', close);
    overlay.addEventListener('click', (e) => { if (e.target === overlay) close(); });

    // ESC 닫기 (한 번만)
    const onKeydown = (e) => { if (e.key === 'Escape') { close(); document.removeEventListener('keydown', onKeydown); } };
    document.addEventListener('keydown', onKeydown);
  }

  /* ═══════════════════════════════════════
     1:1 문의하기 모달
  ═══════════════════════════════════════ */

  /**
   * 현재 접근 URL로 채팅 유형·역할을 판별
   *   /chat/inquiry → 관리자 문의
   *   /chat/buyer   → 상품 채팅 (구매자)
   *   /chat/seller  → 상품 채팅 (판매자)
   */
  function detectChatContext() {
    const path = window.location.pathname;
    if (path.includes('/chat/buyer')) return { type: 'PRODUCT', role: 'BUYER' };
    if (path.includes('/chat/seller'))  return { type: 'PRODUCT', role: 'SELLER' };
    return { type: 'INQUIRY', role: null }; // /chat/inquiry 기본값
  }

  function openNewModal() {
    const { type, role } = detectChatContext();

    // URL로 판별된 유형에 따라 Step 2로 바로 진입
    if (type === 'INQUIRY') {
      el.inquiryCategory.value    = '';
      el.inquiryInitMessage.value = '';
      el.newStep2Inquiry.hidden = false;
      el.newStep2Product.hidden = true;
    } else {
      el.newStep2Inquiry.hidden = true;
      el.newStep2Product.hidden = false;
      loadProductSelectOptions(role);
    }

    el.newModal.hidden = false;
  }

  function closeNewModal() {
    el.newModal.hidden = true;
  }

  /** 구매자/판매자 역할에 따라 selectBox 데이터를 서버에서 가져와 채움 */
  function loadProductSelectOptions(role) {
    if (role === 'BUYER') {
      el.newProductBuyer.hidden  = false;
      el.newProductSeller.hidden = true;

      el.buyerProductSelect.innerHTML = '<option value="">불러오는 중...</option>';
      axios.get('/api/chat/orders/buyer')
        .then((res) => {
          const list = res.data?.data || [];
          if (!list.length) {
            el.buyerProductSelect.innerHTML = '<option value="">채팅방이 비활성화 된 구매 상품이 없습니다</option>';
            return;
          }
          el.buyerProductSelect.innerHTML = '<option value="">구매 상품을 선택하세요</option>'
            + list.map(o =>
                `<option value="${escapeHtml(String(o.orderId))}">${escapeHtml(formatOrderLabel(o))}</option>`
              ).join('');
        })
        .catch(() => {
          el.buyerProductSelect.innerHTML = '<option value="">목록을 불러오지 못했습니다</option>';
        });

    } else {
      el.newProductBuyer.hidden  = true;
      el.newProductSeller.hidden = false;

      el.sellerOrderSelect.innerHTML = '<option value="">불러오는 중...</option>';
      axios.get('/api/chat/orders/seller')
        .then((res) => {
          const list = res.data?.data || [];
          if (!list.length) {
            el.sellerOrderSelect.innerHTML = '<option value="">채팅방이 비활성화 된 주문이 없습니다</option>';
            return;
          }
          el.sellerOrderSelect.innerHTML = '<option value="">주문 확정 건을 선택하세요</option>'
            + list.map(o =>
                `<option value="${escapeHtml(String(o.orderId))}">${escapeHtml(formatOrderLabel(o))}</option>`
              ).join('');
        })
        .catch(() => {
          el.sellerOrderSelect.innerHTML = '<option value="">목록을 불러오지 못했습니다</option>';
        });
    }
  }

  /**
   * OrderHeaderListResponseDto → select 표시 텍스트
   * 예: '2026.04.10 15:12 | 스티로폼(20개) | 15,000원'
   */
  function formatOrderLabel(o) {
    const date  = formatOrderDate(o.completedAt);
    const name  = `${o.productName || ''}(${o.quantity ?? 0}개)`;
    const price = `${(o.finalTotalPrice ?? 0).toLocaleString('ko-KR')}원`;
    return `${date} | ${name} | ${price}`;
  }

  function formatOrderDate(timestamp) {
    if (!timestamp) return '';
    const d = new Date(timestamp);
    const yyyy = d.getFullYear();
    const mm   = String(d.getMonth() + 1).padStart(2, '0');
    const dd   = String(d.getDate()).padStart(2, '0');
    const hh   = String(d.getHours()).padStart(2, '0');
    const min  = String(d.getMinutes()).padStart(2, '0');
    return `${yyyy}.${mm}.${dd} ${hh}:${min}`;
  }

  /** 확인 버튼: URL로 판별된 chatType에 따라 분기 */
  function confirmNewChat() {
    const { type } = detectChatContext();
    if (type === 'INQUIRY') {
      confirmInquiryChat();
    } else {
      confirmProductChat();
    }
  }

  function handleNewRoomCreated(res) {
    closeNewModal();
    const newRoom = res.data?.data;
    if (newRoom) {
      const normalized = normalizeRoom(newRoom);
      updateRoomInList(normalized);
      enterRoom(normalized);
    } else {
      alert('채팅방이 생성되었습니다. 목록을 확인해주세요.');
    }
  }

  function confirmInquiryChat() {
    const category = el.inquiryCategory.value;
    if (!category) {
      alert('상담 카테고리를 선택해주세요.');
      el.inquiryCategory.focus();
      return;
    }
    const initMessage = el.inquiryInitMessage.value.trim();

    axios.post('/api/chat/start/inquiry', { inquiryType: category, message:initMessage }, {
      headers: { 'X-CSRF-TOKEN': csrfToken }
    })
      .then(handleNewRoomCreated)
      .catch((err) => {
        console.error('[chat.js] 관리자 문의 채팅 생성 실패:', err);
        alert('채팅 개설 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.');
      });
  }

  function confirmProductChat() {
    const { role } = detectChatContext();
    const orderId = role === 'BUYER'
      ? el.buyerProductSelect.value
      : el.sellerOrderSelect.value;

    if (!orderId) {
      alert(role === 'BUYER' ? '구매 상품을 선택해주세요.' : '주문 확정 건을 선택해주세요.');
      (role === 'BUYER' ? el.buyerProductSelect : el.sellerOrderSelect).focus();
      return;
    }

    axios.post('/api/chat/start/product', { orderId }, {
      headers: { 'X-CSRF-TOKEN': csrfToken }
    })
      .then(handleNewRoomCreated)
      .catch((err) => {
        console.error('[chat.js] 상품 채팅 생성 실패:', err);
        alert('채팅 개설 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.');
      });
  }

  /* ═══════════════════════════════════════
     '...' 미니 팝업
  ═══════════════════════════════════════ */
  function openItemPopup(btn, chatId) {
    state.popupChatId = chatId;

    const rect  = btn.getBoundingClientRect();
    const popup = el.itemPopup;

    popup.hidden      = false;
    popup.style.top   = `${rect.bottom + window.scrollY + 4}px`;
    popup.style.left  = `${rect.left + window.scrollX - 100}px`;
  }

  function closeItemPopup() {
    el.itemPopup.hidden = true;
    state.popupChatId   = null;
  }

  function goToOrder() {
    const encryptedChatId  = state.popupChatId;
    if (!encryptedChatId) return;
    const { type, role } = detectChatContext();
    if(type === 'INQUIRY') return;

    const room    = state.rooms.find((r) => r.encryptedChatId  === encryptedChatId);
    const orderId = room?.orderId;
    console.log('orderId: ', orderId);

    if (orderId) {
        console.log('type: ', role);
      if(role === 'BUYER'){
          console.log('typeBUYER: ', type);
          window.location.href = `/mypage/order/myOrder/${orderId}`;
      }
      else if(role === 'SELLER'){
          console.log('typeSELLER: ', type);
          window.location.href = `/mypage/delivery/seller?ordermentId=${orderId}`;
      }
    } else {
      alert('연결된 주문 정보를 찾을 수 없습니다.');
    }
    closeItemPopup();
  }

  /* ═══════════════════════════════════════
     이벤트 바인딩
  ═══════════════════════════════════════ */
  function bindEvents() {
    // 전송 버튼 / 엔터키
    el.sendBtn.addEventListener('click', sendMessage);
    el.input.addEventListener('keydown', (e) => {
      if (e.isComposing) return;
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendMessage();
      }
    });

    // 채팅 종료 버튼
    el.endBtn.addEventListener('click', openEndModal);

    // 종료 모달
    el.endModalConfirm.addEventListener('click', confirmEnd);
    el.endModalCancel.addEventListener('click',  closeEndModal);
    el.endModalClose.addEventListener('click',   closeEndModal);
    el.endModal.addEventListener('click', (e) => {
      if (e.target === el.endModal) closeEndModal();
    });

    // 신고 버튼
    el.reportBtn.addEventListener('click', openReportModal);

    // 신고 모달
    el.reportConfirm.addEventListener('click', confirmReport);
    el.reportCancel.addEventListener('click',  closeReportModal);
    el.reportClose.addEventListener('click',   closeReportModal);
    el.reportModal.addEventListener('click', (e) => {
      if (e.target === el.reportModal) closeReportModal();
    });

    // 미니 팝업 — 주문 내역 보기
    el.itemOrderBtn.addEventListener('click', goToOrder);

    // 미니 팝업 외부 클릭 닫기
    document.addEventListener('click', (e) => {
      if (!el.itemPopup.hidden) {
        if (!e.target.closest('#chatItemPopup') && !e.target.closest('.chat-list-item__more')) {
          closeItemPopup();
        }
      }
    });

    // ESC 닫기
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        if (!el.endModal.hidden)    closeEndModal();
        if (!el.reportModal.hidden) closeReportModal();
        if (!el.itemPopup.hidden)   closeItemPopup();
        if (!el.newModal.hidden)    closeNewModal();
      }
    });

    // 1:1 문의하기 모달
    el.newBtn.addEventListener('click', openNewModal);
    el.newModalClose.addEventListener('click',   closeNewModal);
    el.newModalCancel2.addEventListener('click', closeNewModal);
    el.newModal.addEventListener('click', (e) => {
      if (e.target === el.newModal) closeNewModal();
    });
    el.newConfirm.addEventListener('click', confirmNewChat);
  }

  /* ═══════════════════════════════════════
     유틸
  ═══════════════════════════════════════ */
  function escapeHtml(str) {
    if (!str) return '';
    return str
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }

  function formatDate(isoStr) {
    if (!isoStr) return '';
    const d   = new Date(isoStr);
    const now = new Date();
    const diff = now - d;

    if (diff < 60 * 1000)            return '방금 전';
    if (diff < 60 * 60 * 1000)       return `${Math.floor(diff / 60000)}분 전`;
    if (diff < 24 * 60 * 60 * 1000)  return `${d.getHours()}:${String(d.getMinutes()).padStart(2, '0')}`;
    return `${d.getMonth() + 1}/${d.getDate()}`;
  }

  function formatDateOnly(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    return `${d.getFullYear()}년 ${d.getMonth() + 1}월 ${d.getDate()}일`;
  }

  function formatTime(isoStr) {
    if (!isoStr) return '';
    const d    = new Date(isoStr);
    const h    = d.getHours();
    const m    = String(d.getMinutes()).padStart(2, '0');
    const ampm = h < 12 ? '오전' : '오후';
    return `${ampm} ${h % 12 || 12}:${m}`;
  }

  /* ═══════════════════════════════════════
     초기화
  ═══════════════════════════════════════ */
  function init() {
    bindEvents();
    bindMessageScroll();
    fetchRoomList();     // API → 채팅방 목록 렌더링
    connectWebSocket(); // STOMP 연결 (실시간 대비)
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init, { once: true });
  } else {
    init();
  }

})();