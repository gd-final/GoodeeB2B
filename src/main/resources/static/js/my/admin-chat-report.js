/**
 * admin-chat-report.js — GoodeeB2B Admin 신고 접수 채팅 페이지
 * URL: /mypage/admin/chat/reports
 *
 * 특징:
 *  - 신고 이력이 있는 채팅방 조회 및 읽기 전용 채팅 확인
 *  - 관리자는 메시지 입력 불가 (입력창 없음)
 *  - '신고내용 확인' 버튼: 신고 유형·신고자·피신고자·내용 표시 모달
 *  - '신고 처리' 버튼: 제재 대상자(API), 제재 수위, 사유 입력 모달
 *  - resolved 처리된 채팅은 목록에 '처리 완료' 뱃지로 유지
 *  - 탭: 미배정 / 내 채팅
 *
 * 메시지 렌더링 규칙 (신고 채팅 읽기 전용 특성):
 *  - senderName === '나'       → 신고자(reporter)가 보낸 것 → 오른쪽(chat-msg--out)
 *                                 이름: "나 (구매자)" 또는 "나 (판매자)"
 *  - senderName === '상대방'   → 피신고자(target)가 보낸 것 → 왼쪽(chat-msg--in)
 *                                 이름: "상대방 (구매자)" / "상대방 (판매자)" / "상대방 (관리자)" / "상대방 (알 수 없음)"
 *
 * API:
 *  GET  /api/chat/admin/reports/unassigned          → 미배정 신고 채팅 목록         -> 완료
 *  GET  /api/chat/admin/reports/mine                → 내가 참가한 신고 채팅 목록      -> 완료
 *  GET  /api/chat/admin/reports/{chatId}/info       → 신고 상세 정보 (신고유형, 신고자, 피신고자, 내용, 일시)
 *  GET  /api/chat/admin/reports/{chatId}/participants → 채팅 참가자 목록 (제재 대상 선택용)
 *  POST /api/chat/admin/join                        → 채팅 참가 { chatId }         -> 완료
 *  POST /api/chat/admin/reports/{chatId}/resolve    → 신고 처리 완료 (TODO: 구현 예정)
 *  GET  /api/chat/messages?chatId=...               → 채팅 메시지                   -> 완료
 *  GET  /api/chat/messages/prev                     → 이전 메시지                   -> 완료
 *  GET  /api/chat/messages/next                     → 다음 메시지                   -> 완료
 *  POST /api/chat/lastestMessage                    → 마지막 읽은 메시지 갱신         -> 완료
 *
 * WebSocket:
 *  endpoint  : /ws
 *  subscribe : /user/chat/room/{chatId}  — 실시간 메시지 (읽기 전용 — 구독은 하되 전송하지 않음)
 *  subscribe : /user/chat/items          — 채팅방 목록 최신화
 *  subscribe : /user/chat/error          — 오류 알림
 *
 * 확장성 메모 (무한 스크롤 리팩토링 예정):
 *  - state.rooms 는 전체 배열이 아닌 페이지 청크로 교체 가능하도록 fetchRoomList 에 cursor/page 파라미터 슬롯을 남겨둠
 *  - renderRoomList 는 rooms 배열만 소비하므로 appendRoomItems(rooms) 로 분리해 IntersectionObserver 추가 가능
 */
'use strict';

(() => {
  if (window.__goodeeAdminChatReportInitialized) return;
  window.__goodeeAdminChatReportInitialized = true;

  /* ═══════════════════════════════════════
     상수
  ═══════════════════════════════════════ */
  const PAGE_SIZE        = 20;
  const ROOM_PAGE_SIZE   = 10;   // 채팅방 목록 무한 스크롤 단위
  const TOP_THRESHOLD    = 200;
  const BOTTOM_THRESHOLD = 200;
  const READ_DEBOUNCE_MS = 120;

  /* ═══════════════════════════════════════
     상태
  ═══════════════════════════════════════ */
  const state = {
    rooms: [],
    currentTab: 'unassigned',
    currentRoomId: null,
    currentEncryptedChatId: null,
    currentReportInfo: null,   // 현재 열린 채팅방의 신고 정보 (캐시)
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
    // 무한 스크롤 리팩토링 시 활성화할 페이지네이션 슬롯
    roomListPage: 0,
    roomListHasMore: true,
    isLoadingRoomList: false,
  };

  /* ═══════════════════════════════════════
     DOM 캐싱
  ═══════════════════════════════════════ */
  const $ = (id) => document.getElementById(id);
  const el = {
    // 채팅방
    emptyState:        $('chatEmptyState'),
    chatRoom:          $('chatRoom'),
    productName:       $('chatRoomProductName'),
    partner:           $('chatRoomPartner'),
    messages:          $('chatMessages'),
    closedBanner:      $('chatClosedBanner'),
    readonlyBanner:    $('chatReadonlyBanner'),
    viewReportBtn:     $('chatViewReportBtn'),
    sanctionBtn:       $('chatSanctionBtn'),
    // 리스트 패널
    chatList:          $('chatList'),
    chatListCount:     $('chatListCount'),
    chatListEmpty:     $('chatListEmpty'),
    chatListEmptyMsg:  $('chatListEmptyMsg'),
    // 탭
    tabUnassigned:     $('tabUnassigned'),
    tabMine:           $('tabMine'),
    // 신고내용 확인 모달
    viewReportModal:   $('chatViewReportModal'),
    viewReportClose:   $('chatViewReportModalClose'),
    viewReportClose2:  $('chatViewReportModalClose2'),
    viewReportType:    $('viewReportType'),
    viewReporter:      $('viewReporter'),
    viewTarget:        $('viewTarget'),
    viewReportedAt:    $('viewReportedAt'),
    viewReportContent: $('viewReportContent'),
    // 신고 처리 모달
    sanctionModal:     $('chatSanctionModal'),
    sanctionClose:     $('chatSanctionModalClose'),
    sanctionCancel:    $('chatSanctionModalCancel'),
    sanctionConfirm:   $('chatSanctionConfirm'),
    sanctionTarget:    $('sanctionTarget'),
    sanctionLevel:     $('sanctionLevel'),
    sanctionReason:    $('sanctionReason'),
    // 미니 팝업
    itemPopup:         $('chatItemPopup'),
    itemOrderBtn:      $('chatItemOrderBtn'),
  };

  /* ═══════════════════════════════════════
     CSRF 토큰
  ═══════════════════════════════════════ */
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content
    || document.querySelector('input[name="_csrf"]')?.value
    || '';

  /* ═══════════════════════════════════════
     탭
  ═══════════════════════════════════════ */
  function switchTab(tab) {
    state.currentTab = tab;
    el.tabUnassigned.classList.toggle('chat-tab--active', tab === 'unassigned');
    el.tabMine.classList.toggle('chat-tab--active',       tab === 'mine');
    el.chatListEmptyMsg.textContent =
      tab === 'unassigned' ? '미배정 신고 채팅방이 없습니다.' : '참가 중인 신고 채팅방이 없습니다.';
    subscribeItem(tab);
    fetchRoomList(tab);
  }

  /**
   * 신고 채팅 목록 조회
   * reset=true(기본): 탭 전환 / 첫 로딩 → 목록 초기화 후 전체 재렌더링
   * reset=false: 무한 스크롤 추가 로딩 → 기존 목록 끝에 추가
   * 서버 응답: { content: [...], hasNext: boolean }
   */
  function fetchRoomList(tab, reset = true) {
    if (state.isLoadingRoomList) return;
    if (!reset && !state.roomListHasMore) return;

    const url = tab === 'unassigned'
      ? '/api/chat/admin/reports/unassigned'
      : '/api/chat/admin/reports/mine';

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
          // fetchRoomList 완료 후 state.rooms가 최신화된 시점에 enterRoom 재실행.
          // joinRoom -> switchTab -> fetchRoomList 흐름에서
          // state.rooms.find()가 최신 목록을 보게 되어 모달이 정상 동작함.
          if (state.currentRoomId) {
            const room = state.rooms.find(r => r.roomId === state.currentRoomId);
            if (room) enterRoom(room);
          }
        } else {
          appendRoomItems(newRooms);
        }
      })
      .catch((err) => {
        console.error('[admin-chat-report.js] 목록 조회 실패:', err);
        console.error('error message:', err.response?.data?.message);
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
     서버 ChatReportItemResponseDto → 프론트 room 객체
  ═══════════════════════════════════════ */
  function normalizeRoom(dto) {
    const lastReadMessageId = dto.lastReadMessageId ?? null;
    const lastMessageId     = dto.lastMessageId ?? null;
    const hasUnread = !!lastMessageId && lastReadMessageId !== lastMessageId;

    return {
      // 채팅방 식별
      roomId:             dto.chatId ?? null,
      encryptedChatId:    dto.encryptChatId ?? null,
      encryptedReporterId: dto.reporterId ?? null,
      // 채팅방 상태
      chatType:           dto.chatType || null,
      inquiryType:        dto.inquiryType || null,
      closed:             dto.closed === true,
      resolved:           dto.resolved === true,
      assignedAdmin:      dto.assignedAdmin === true,  // DTO 필드명 매핑
      assignedReport:     dto.assignedReport === true,  // DTO 필드명 매핑
      // 주문·상품
      orderId:            dto.orderId ?? null,
      productName:        dto.productName || '',
      productImage:       dto.productImage || null,
      // 마지막 메시지 (읽음 처리용)
      lastMessage:        dto.lastMessage || '',
      lastMessageTime:    dto.lastMessageTime || null,
      lastReadMessageId,
      lastMessageId,
      hasUnread,
      // 신고 정보 — 목록·메시지 렌더링 양쪽에서 사용
      reportType:         dto.reportTypeDescription || null,
      reportContent:      dto.reportContent || null,
      reporterName:       dto.reporterName || null,   // "구매자" | "판매자"
      targetName:         dto.targetName || null,      // "구매자" | "판매자" | "관리자" | "알 수 없음"
      encryptedReportId:  dto.reportId || null,
      reportedAt:         dto.reportedAt || null,
    };
  }

  /* ═══════════════════════════════════════
     채팅방 목록 렌더링 + 무한 스크롤
     정렬 기준: 신고 접수일(reportedAt) 오름차순 (오래된 신고가 위)
  ═══════════════════════════════════════ */

  /** 첫 페이지 초기 렌더링 (탭 전환 / reset) */
  function renderRoomList() {
    el.chatList.innerHTML = '';
    disconnectRoomListObserver();

    const sorted = sortRoomsByReportedAt(state.rooms);

    if (!sorted.length) {
      el.chatList.hidden = true;
      el.chatListEmpty.hidden = false;
      el.chatListCount.textContent = '0개';
      return;
    }

    el.chatList.hidden = false;
    el.chatListEmpty.hidden = true;
    el.chatListCount.textContent = `${state.rooms.length}개`;
    sorted.forEach((room) => el.chatList.appendChild(buildRoomItem(room)));

    if (state.roomListHasMore) attachRoomListSentinel();
  }

  /** 추가 페이지 아이템을 목록 끝에 붙이기 */
  function appendRoomItems(rooms) {
    disconnectRoomListObserver();
    const sorted = sortRoomsByReportedAt(rooms);
    sorted.forEach((room) => el.chatList.appendChild(buildRoomItem(room)));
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

  /**
   * 신고일 오름차순 정렬 (reportedAt 없는 항목은 뒤로)
   * 무한 스크롤 리팩토링 시 서버에서 정렬된 커서 방식으로 대체 가능.
   */
  function sortRoomsByReportedAt(rooms) {
    return [...rooms].sort((a, b) => {
      if (!a.reportedAt && !b.reportedAt) return 0;
      if (!a.reportedAt) return 1;
      if (!b.reportedAt) return -1;
      return new Date(a.reportedAt).getTime() - new Date(b.reportedAt).getTime();
    });
  }

  function buildRoomItem(room) {
    const isActive   = room.roomId === state.currentRoomId;
    const hasUnread  = room.hasUnread && !isActive;
    const isResolved = room.resolved;

    const reportTypeLabel = getReportTypeLabel(room.reportType);
    // 목록에서 신고 내용 미리보기: "[신고유형] 신고자 → 피신고자"
    const reportSummary = buildReportSummary(room);
    // 신고 접수일 표시
    const reportedAtStr = room.reportedAt ? formatDate(room.reportedAt) : '';

    const li = document.createElement('li');
    li.className = [
      'chat-list-item',
      'chat-list-item--report',
      isActive   ? 'chat-list-item--active'   : '',
      hasUnread  ? 'chat-list-item--unread'   : '',
      isResolved ? 'chat-list-item--resolved' : '',
    ].filter(Boolean).join(' ');
    li.dataset.reportId = room.encryptedReportId;
    li.setAttribute('role', 'listitem');

    li.innerHTML = `
      <div class="chat-list-item__thumb">
        <i class="fas fa-flag" aria-hidden="true"></i>
        <span class="chat-list-item__unread-dot" aria-label="새 메시지"></span>
      </div>
      <div class="chat-list-item__info">
        <div class="chat-list-item__title-row">
          <p class="chat-list-item__product" title="${escapeHtml(room.reportType || room.productName || room.inquiryType || '')}">
            ${escapeHtml(room.reportType || room.productName || room.inquiryType || '채팅방')}
          </p>
          <span class="chat-list-item__date">${escapeHtml(reportedAtStr)}</span>
        </div>
        <div class="chat-list-item__meta">
          <span class="chat-list-item__preview">${escapeHtml(reportSummary)}</span>
        </div>
        ${isResolved
          ? `<span class="chat-list-item__status" style="background:#dcfce7; color:#15803d; border-color:#bbf7d0;"><i class="fas fa-check" style="font-size:9px;"></i> 처리 완료</span>`
          : `<span class="chat-list-item__report-badge"><i class="fas fa-flag" style="font-size:9px;"></i> ${escapeHtml(reportTypeLabel)}</span>`
        }
      </div>
    `;

    li.addEventListener('dblclick', () => enterRoom(room));
    return li;
  }

  /** 목록 아이템에 표시할 신고 요약 텍스트 */
  function buildReportSummary(room) {
    const reporter = room.reporterName || '신고자';
    const target   = room.targetName   || '피신고자';
    return `${reporter} → ${target}`;
  }

  function getReportTypeLabel(type) {
    const map = {
      FRAUD:        '사기/허위 거래',
      ABUSE:        '욕설/비방',
      SPAM:         '스팸/광고',
      PERSONAL_INFO:'개인정보 요구',
      ETC:          '기타',
    };
    return map[type] || (type || '신고');
  }

  async function amIReported(updatedRoom){
    const reportId = updatedRoom.encryptedReportId;
    const chatId = updatedRoom.encryptedChatId;
    return await axios.post('/api/chat/admin/report/dbCheck', { reportId, chatId }, {
        headers: {
            'X-CSRF-TOKEN': csrfToken
        }
    });
  }

  async function updateRoomInList(updatedRoom) {

    // 내가 신고 당했는지 또는 이미 나는 참가한 신고 된 채팅방인지
    try{
        const response = await amIReported(updatedRoom);
    }
    catch{
        // 내 문의가 신고당함.
        return;
    }
    const existingRoom = state.rooms.find(r => r.roomId === updatedRoom.roomId);
    if (!existingRoom) {
      state.rooms.unshift({
        ...updatedRoom,
        hasUnread: updatedRoom.roomId !== state.currentRoomId,
      });
      renderRoomList();
      return;
    }

    const nextRoom = {
      ...existingRoom,
      ...updatedRoom,
      // 웹소켓으로 오는 아이템 업데이트는 신고 메타를 갖지 않으므로 기존 값 보존
      reportContent:      updatedRoom.reportContent      || existingRoom.reportContent,
      reporterName:      updatedRoom.reporterName      || existingRoom.reporterName,
      targetName:        updatedRoom.targetName        || existingRoom.targetName,
      reportType:        updatedRoom.reportType        || existingRoom.reportType,
      reportedAt:        updatedRoom.reportedAt        || existingRoom.reportedAt,
      encryptedReportId: updatedRoom.encryptedReportId || existingRoom.encryptedReportId,
      productName:       updatedRoom.productName       || existingRoom.productName,
      productImage:      updatedRoom.productImage      || existingRoom.productImage,
      hasUnread:         updatedRoom.roomId !== state.currentRoomId,
    };

    const idx = state.rooms.findIndex(r => r.roomId === nextRoom.roomId);
    if (idx !== -1) state.rooms.splice(idx, 1, nextRoom);

    const oldItem = el.chatList.querySelector(`.chat-list-item[data-report-id="${existingRoom.encryptedReportId}"]`);
    if (!oldItem) { renderRoomList(); return; }

    const newItem = buildRoomItem(nextRoom);
    oldItem.replaceWith(newItem);
  }

  /* ═══════════════════════════════════════
     채팅방 입장
  ═══════════════════════════════════════ */
  function enterRoom(room) {
    state.currentRoomId          = room.roomId;
    state.currentEncryptedChatId = room.encryptedChatId;
    state.currentReportInfo      = null;

    const currentRoom = state.rooms.find(r => r.roomId === room.roomId) || room;
    currentRoom.hasUnread         = false;
    currentRoom.lastReadMessageId = currentRoom.lastMessageId;

    el.chatList
      .querySelector(`.chat-list-item[data-report-id="${room.encryptedReportId}"]`)
      ?.classList.remove('chat-list-item--unread');

    // UI 전환
    el.emptyState.hidden = true;
    el.emptyState.classList.add('is-none');
    el.chatRoom.hidden = false;
    el.chatRoom.classList.add('is-active');

    // 헤더: 상품명 + "신고자(역할) → 피신고자(역할)"
    el.productName.textContent = currentRoom.reportType || currentRoom.productName || currentRoom.inquiryType || '신고 채팅';
    el.partner.textContent = buildPartnerLabel(currentRoom);

    // resolved 처리 완료인 경우 closed 배너 표시
    const isResolved = currentRoom.resolved;
    el.closedBanner.classList.toggle('is-hidden', !isResolved );

    // 신고 처리 버튼: resolved면 비활성화
    el.sanctionBtn.disabled      = isResolved;
    el.sanctionBtn.style.opacity = isResolved ? '0.45' : '1';

    document.querySelectorAll('.chat-list-item').forEach((item) => {
      item.classList.toggle('chat-list-item--active', item.dataset.chatId === room.encryptedChatId);
    });

    // 미배정 채팅이면 참가 API 호출
    if (!room.assignedReport && state.currentTab === 'unassigned') {
      joinRoom(room.encryptedChatId, room.encryptedReportId);
    } else {
      loadMessages(room.encryptedChatId, room.encryptedReporterId);
    }

    subscribeRoom(room.roomId);
  }

  /** 헤더 하단 레이블: "신고자(구매자) → 피신고자(판매자)" 형태 */
  function buildPartnerLabel(room) {
    const reporter = room.reporterName ? `신고자(${room.reporterName})` : '신고자';
    const target   = room.targetName   ? `피신고자(${room.targetName})` : '피신고자';
    return `${reporter} → ${target}`;
  }

  function joinRoom(chatId, reportId) {
    axios.post('/api/chat/admin/report/join', { chatId, reportId }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
      .then(() => {
        const room = state.rooms.find(r => r.encryptedChatId === chatId);
        if (room) room.assignedReport = true;
        loadMessages(chatId, room?.encryptedReporterId);
        // switchTab → fetchRoomList 완료 후 enterRoom 재실행으로 모달 정보 연동됨
        switchTab('mine');
      })
      .catch((err) => {
        console.error('[admin-chat-report.js] 채팅 참가 실패:', err);
        showToast('채팅 참가 중 오류가 발생했습니다.');
      });
  }

  /* ═══════════════════════════════════════
     웹소켓 (읽기 전용 — 구독만, 전송 없음)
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
          showToast(payload.content || '오류가 발생했습니다.');
        });
      },

      onWebSocketClose: () => {
        retryCount++;
        if (retryCount >= MAX_RETRY) {
          state.stompClient.deactivate();
          alert('서버와의 연결이 원활하지 않습니다. 페이지를 새로고침 해주세요.');
        }
      },
      onStompError: (frame) => console.error('STOMP error:', frame.headers['message']),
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

  function subscribeItem(tab) {
    if (!state.stompClient?.connected) return;
    if (state._itemsSub) state._itemsSub.unsubscribe();

    const url = tab === 'unassigned' ? '/chat/report/items' : '/user/chat/report/items';
    state._itemsSub = state.stompClient.subscribe(url, (frame) => {
      const updatedItem = JSON.parse(frame.body);
      updateRoomInList(normalizeRoom(updatedItem));
    });
  }

  /* ═══════════════════════════════════════
     신고내용 확인 모달
  ═══════════════════════════════════════ */
  function openViewReportModal() {
    const chatId = state.currentEncryptedChatId;
    if (!chatId) return;

    // 현재 방의 신고 정보는 state.rooms 에 이미 있으므로 우선 활용
    const currentRoom = state.rooms.find(r => r.encryptedChatId === chatId);
    if (currentRoom && currentRoom.reportType) {
      fillReportModalFromRoom(currentRoom);
      el.viewReportModal.hidden = false;
      return;
    }
  }

  /** state.rooms 에 있는 신고 메타로 모달 채우기 */
  function fillReportModalFromRoom(room) {
    el.viewReportType.textContent    = getReportTypeLabel(room.reportType);
    el.viewReporter.textContent      = room.reporterName || '-';
    el.viewTarget.textContent        = room.targetName || '-';
    el.viewReportedAt.textContent    = room.reportedAt ? formatDatetime(room.reportedAt) : '-';
    el.viewReportContent.textContent = room.reportContent || '-';
  }

  /** GET .../info API 응답으로 모달 채우기 */
  function fillReportModal(data) {
    el.viewReportType.textContent    = getReportTypeLabel(data.reportType) || '-';
    el.viewReporter.textContent      = data.reporterName || '-';
    el.viewTarget.textContent        = data.targetName || '-';
    el.viewReportedAt.textContent    = data.reportedAt ? formatDatetime(data.reportedAt)
                                     : data.createdAt  ? formatDatetime(data.createdAt) : '-';
    el.viewReportContent.textContent = data.content || '(내용 없음)';
  }

  function closeViewReportModal() { el.viewReportModal.hidden = true; }

  /* ═══════════════════════════════════════
     신고 처리 모달
  ═══════════════════════════════════════ */
  function openSanctionModal() {
    const chatId = state.currentEncryptedChatId;
    if (!chatId) return;

    const currentRoom = state.rooms.find(r => r.encryptedChatId === chatId);

    // participants API 제거 — DTO의 reporterName / targetName 으로 직접 구성
    const reporterName = currentRoom?.reporterName || '신고자';
    const targetName   = currentRoom?.targetName   || '피신고자';

    el.sanctionTarget.innerHTML = `
      <option value="">제재 대상자를 선택하세요</option>
      <option value="신고자${escapeHtml(reporterName)}">신고자 (${escapeHtml(currentRoom?.reporterName)})</option>
      <option value="피신고자${escapeHtml(targetName)}">피신고자 (${escapeHtml(currentRoom?.targetName)})</option>
    `;
    el.sanctionLevel.value  = '';
    el.sanctionReason.value = '';
    el.sanctionModal.hidden = false;
  }

  function closeSanctionModal() { el.sanctionModal.hidden = true; }

  function confirmSanction() {
    const chatId      = state.currentEncryptedChatId;
    const reportId    = state.rooms.find(r => r.encryptedChatId === chatId)?.encryptedReportId;
    const sanctionName = el.sanctionTarget.value;   // reporterName or targetName
    const level       = el.sanctionLevel.value;
    const reason      = el.sanctionReason.value.trim();

    if (!sanctionName) { showToast('제재 대상자를 선택해주세요.'); el.sanctionTarget.focus(); return; }
    if (!level)        { showToast('제재 수위를 선택해주세요.');   el.sanctionLevel.focus();  return; }
    if (!reason)       { showToast('제재 사유를 입력해주세요.');   el.sanctionReason.focus(); return; }

    el.sanctionConfirm.disabled = true;

    axios.post(`/api/chat/admin/report/resolve`, {
      chatId,
      reportId,
      sanctionName,
      sanctionLevel: level,
      reason,
    }, { headers: { 'X-CSRF-TOKEN': csrfToken } })
      .then(() => {
        const room = state.rooms.find(r => r.encryptedChatId === chatId);
        if (room) { room.resolved = true; room.closed = true; }
        el.closedBanner.classList.remove('is-hidden');
        el.sanctionBtn.disabled      = true;
        el.sanctionBtn.style.opacity = '0.45';
        renderRoomList();
        closeSanctionModal();
        showToast('신고 처리가 완료되었습니다.');
      })
      .catch((err) => {
        console.error('[admin-chat-report.js] 신고 처리 실패:', err);
        showToast('신고 처리 중 오류가 발생했습니다. TODO: API 구현 후 확인하세요.');
      })
      .finally(() => {
        el.sanctionConfirm.disabled = false;
      });
  }

  /* ═══════════════════════════════════════
     메시지 로드
  ═══════════════════════════════════════ */
  function loadMessages(chatId, reporterId) {
    state.hasPrev = true;
    state.hasNext = true;
    state.isLoadingPrev = false;
    state.isLoadingNext = false;
    state.lastVisibleStartIndex = 0;

    const requestToken = Date.now();
    state.currentMessageLoadToken = requestToken;
    el.messages.innerHTML = '<div style="text-align:center; color:var(--p-muted); font-size:13px; padding:20px;">메시지를 불러오는 중...</div>';

    axios.get('/api/chat/messages', { params: { chatId, reporterId } })
      .then((res) => {
        if (state.currentEncryptedChatId !== chatId) return;
        if (state.currentMessageLoadToken !== requestToken) return;

        if (res.data?.success && res.data.data) {
          const messageData    = res.data.data.messagesOfChat || [];
          const lastReadMsgId  = res.data.data.lastReadMessageId;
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
        params: { chatId: state.currentEncryptedChatId, beforeMessageId: anchorMessageId, size: PAGE_SIZE },
      });
      const olderMessages = res.data?.data || [];
      if (!olderMessages.length) { state.hasPrev = false; return; }
      const anchorEl = el.messages.querySelector(`[data-id="${anchorMessageId}"]`);
      const prevTop  = anchorEl?.getBoundingClientRect().top;
      prependMessages(olderMessages);
      if (anchorEl) el.messages.scrollTop += anchorEl.getBoundingClientRect().top - prevTop;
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
        params: { chatId: state.currentEncryptedChatId, afterMessageId: anchorMessageId, size: PAGE_SIZE },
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

  /* ═══════════════════════════════════════
     메시지 렌더링
  ═══════════════════════════════════════ */
  function renderMessages(messages, lastReadMessageId) {
    el.messages.innerHTML = '';
    state.lastReadMessageId = Number(lastReadMessageId || 0);
    let lastDate = null;
    state.scrollThrottled = true;

    messages.forEach((msg) => {
      const msgDate = formatDateOnly(msg.createdAt);
      if (msgDate !== lastDate) { el.messages.appendChild(buildDateDivider(msgDate)); lastDate = msgDate; }
      el.messages.appendChild(buildMessageEl(msg));
    });

    requestAnimationFrame(() => {
      const container = el.messages;
      const prevBehavior = container.style.scrollBehavior;
      container.style.scrollBehavior = 'auto';

      if (lastReadMessageId) {
        const targetEl = container.querySelector(`[data-id="${lastReadMessageId}"]`);
        if (targetEl) {
          const top = targetEl.offsetTop - ((container.clientHeight - targetEl.offsetHeight) / 2);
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

        const messageEls   = getMessageElements();
        if (!messageEls.length) return;
        const visibleRange = getVisibleRange(container, messageEls);
        const candidate    = getLastReadCandidate(container, messageEls, visibleRange);
        const candidateId  = getMessageId(candidate);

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

  /**
   * 메시지 엘리먼트 생성
   *
   * 신고 채팅은 읽기 전용이므로 "나/상대방" 기준을 역할 이름으로 교체:
   *  - senderName === '나'     → 신고자가 보낸 메시지 → 오른쪽
   *                              이름 표시: "신고자 (구매자)" 형태
   *  - senderName === '상대방' → 피신고자가 보낸 메시지 → 왼쪽
   *                              이름 표시: "피신고자 (판매자)" 형태
   */
  function buildMessageEl(msg) {
    const isReporter = msg.senderName === '나';  // 신고자가 보낸 메시지
    const currentRoom = state.rooms.find(r => r.roomId === state.currentRoomId);

    const senderLabel = isReporter
      ? buildSenderLabel('신고자',  currentRoom?.reporterName)
      : buildSenderLabel('피신고자', currentRoom?.targetName);

    const div = document.createElement('div');
    // 신고자 발신 → 오른쪽(--out), 피신고자 발신 → 왼쪽(--in)
    div.className = `chat-msg ${isReporter ? 'chat-msg--out' : 'chat-msg--in'}`;
    div.innerHTML = `
      ${!isReporter ? `<div class="chat-msg__avatar"><i class="fas fa-user" aria-hidden="true"></i></div>` : ''}
      <div class="chat-msg__bubble-wrap">
        <p class="chat-msg__name">${escapeHtml(senderLabel)}</p>
        <div class="chat-msg__bubble">${escapeHtml(msg.content)}</div>
        <span class="chat-msg__time">${formatTime(msg.createdAt)}</span>
      </div>
    `;
    if (msg.messageId != null) div.dataset.id = msg.messageId;
    return div;
  }

  /**
   * 발신자 이름 레이블 생성
   * @param {string} role    "신고자" | "피신고자"
   * @param {string|null} subRole  "구매자" | "판매자" | "관리자" | "알 수 없음" | null
   */
  function buildSenderLabel(role, subRole) {
    return subRole ? `${role} (${subRole})` : role;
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
  function isNearTop(c)     { return c.scrollTop <= TOP_THRESHOLD; }
  function isNearBottom(c)  { return c.scrollHeight - (c.scrollTop + c.clientHeight) <= BOTTOM_THRESHOLD; }
  function getMessageElements() { return el.messages.querySelectorAll('.chat-msg[data-id]'); }
  function getMessageId(msgEl) {
    if (!msgEl?.dataset?.id) return null;
    const id = Number(msgEl.dataset.id);
    return Number.isNaN(id) ? null : id;
  }

  function getVisibleRange(container, messages) {
    const viewportTop    = container.scrollTop;
    const viewportBottom = viewportTop + container.clientHeight;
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

    const candidate   = getLastReadCandidate(container, messages, visibleRange);
    const candidateId = getMessageId(candidate);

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
     미니 팝업
  ═══════════════════════════════════════ */
  function closeItemPopup() { el.itemPopup.hidden = true; state.popupChatId = null; }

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
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
              .replace(/"/g, '&quot;').replace(/'/g, '&#039;');
  }

  function formatDate(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr), now = new Date(), diff = now - d;
    if (diff < 60000)    return '방금 전';
    if (diff < 3600000)  return `${Math.floor(diff / 60000)}분 전`;
    if (diff < 86400000) return `${d.getHours()}:${String(d.getMinutes()).padStart(2, '0')}`;
    return `${d.getMonth() + 1}/${d.getDate()}`;
  }

  function formatDateOnly(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    return `${d.getFullYear()}년 ${d.getMonth() + 1}월 ${d.getDate()}일`;
  }

  function formatTime(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    const h = d.getHours(), m = String(d.getMinutes()).padStart(2, '0');
    return `${h < 12 ? '오전' : '오후'} ${h % 12 || 12}:${m}`;
  }

  function formatDatetime(isoStr) {
    if (!isoStr) return '';
    const d = new Date(isoStr);
    return `${d.getFullYear()}.${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')} `
         + `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  }

  /* ═══════════════════════════════════════
     이벤트 바인딩
  ═══════════════════════════════════════ */
  function bindEvents() {
    // 신고내용 확인
    el.viewReportBtn.addEventListener('click', openViewReportModal);
    el.viewReportClose.addEventListener('click',  closeViewReportModal);
    el.viewReportClose2.addEventListener('click', closeViewReportModal);
    el.viewReportModal.addEventListener('click', (e) => { if (e.target === el.viewReportModal) closeViewReportModal(); });

    // 신고 처리
    el.sanctionBtn.addEventListener('click', openSanctionModal);
    el.sanctionClose.addEventListener('click',  closeSanctionModal);
    el.sanctionCancel.addEventListener('click', closeSanctionModal);
    el.sanctionModal.addEventListener('click', (e) => { if (e.target === el.sanctionModal) closeSanctionModal(); });
    el.sanctionConfirm.addEventListener('click', confirmSanction);

    // 탭
    el.tabUnassigned.addEventListener('click', () => switchTab('unassigned'));
    el.tabMine.addEventListener('click',       () => switchTab('mine'));

    // 미니 팝업 외부 클릭
    document.addEventListener('click', (e) => {
      if (!el.itemPopup.hidden) {
        if (!e.target.closest('#chatItemPopup') && !e.target.closest('.chat-list-item__more')) closeItemPopup();
      }
    });

    // ESC
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        if (!el.viewReportModal.hidden) closeViewReportModal();
        if (!el.sanctionModal.hidden)   closeSanctionModal();
        if (!el.itemPopup.hidden)       closeItemPopup();
      }
    });
  }

  /* ═══════════════════════════════════════
     초기화
  ═══════════════════════════════════════ */
  function init() {
    bindEvents();
    bindMessageScroll();
    switchTab('unassigned');
    connectWebSocket();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init, { once: true });
  } else {
    init();
  }
})();