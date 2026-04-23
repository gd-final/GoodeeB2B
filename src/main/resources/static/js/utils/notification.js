const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
// StompJs.Client 인스턴스 생성
const stompClient = new StompJs.Client({
    brokerURL: `${protocol}`+'//'+`${window.location.host}/ws`,
    reconnectDelay: 5000, // 연결 끊길 시 5초 후 자동 재연결
    heartbeatIncoming: 4000,
    heartbeatOutgoing: 4000,
});

// MaxCount생성 -> 5회 이상 연결 안되면 다음 페이지 이동에서 다시 시도
let retryCount = 0;
const MAX_RETRY_COUNT = 5;

// 연결 종료(실패 포함) 시 실행될 콜백
stompClient.onWebSocketClose = function(evt) {
    retryCount++;
    console.log(`Connection closed. Retry count: ${retryCount}/${MAX_RETRY_COUNT}`);

    if (retryCount >= MAX_RETRY_COUNT) {
        console.error('최대 재시도 횟수에 도달했습니다. 자동 재연결을 중지합니다.');
        // 자동 재연결 방지 및 클라이언트 비활성화
        stompClient.deactivate();

        // 여기에 "다음에 다시 시도" 하거나 알림을 띄우는 로직 추가
        // 예: window.dispatchEvent(new CustomEvent('stompConnectionFailed'));
    }
};

// 연결 성공 시 실행될 콜백
stompClient.onConnect = async function(frame) {
    retryCount = 0; // 연결 성공 시 횟수 초기화
    // 알림 한번 로딩
    const countResponse = await axios.get('/api/notice/my/count');
    console.log('알림 개수: ', countResponse.data.data);
    console.log('알림 ResponseEntity.message: ', countResponse.data.message);
    // 'notified'라는 이름의 커스텀 이벤트 발생
    const countEvent = new CustomEvent('updateNotificationCount', {
        detail: { count: countResponse.data.data }
    });
    window.dispatchEvent(countEvent);

//    const handleNotification = (message) => {
//        const data = JSON.parse(message.body);
//        if (window.HeaderNotify) {
//            window.HeaderNotify.add(data);
//        }
//
//        handleCount;
//    };

    const handleCount = (message) => {
        // 실시간 카운트 업데이트 이벤트 발생
        // 'detail'에 +1 하라는 신호를 보내거나,
        // 혹은 서버 응답 구조에 따라 전체 카운트가 포함되어 있다면 그 값을 보냅니다.
        const event = new CustomEvent('updateNotificationCount', {
            detail: {
                count: 'increment', // 단순히 1 증가시키라는 신호만 보냄
            }
        });
        window.dispatchEvent(event);
    };

    // 구독 채널들을 한 곳에서 관리
    stompClient.subscribe('/user/queue/notifications', handleCount);
    stompClient.subscribe('/topic/notifications', handleCount);
    stompClient.subscribe('/user/queue/force-reload', (frame) => {
      const data = JSON.parse(frame.body);

      if (data.type === 'FORCE_RELOAD') {
        window.location.reload();
      }
    })
};

// 에러 발생 시 콜백
stompClient.onStompError = function(frame) {
    console.error('Broker reported error: ' + frame.headers['message']);
    console.error('Additional details: ' + frame.body);
};

// 활성화 (연결 시작)
function notificationConnect() {
    const isLoggedIn = document.getElementById('isLoggedIn').value === 'true';
    if(!isLoggedIn) return;
    stompClient.activate();
}

notificationConnect();