INSERT INTO notice (member_id, title, content, tag, created_at, updated_at, is_deleted, is_important) VALUES
(1, '[서비스] 고객센터 운영시간 변경 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

고객센터 운영 효율화를 위해 평일 상담 운영시간이 일부 조정됩니다. 변경 후 운영시간은 평일 오전 9시부터 오후 6시까지이며, 점심시간인 오후 12시부터 오후 1시까지는 상담 접수가 가능하지만 답변 처리는 순차적으로 진행됩니다.

운영시간 외에 등록된 1대1 문의는 다음 영업일 접수 순서대로 확인됩니다. 긴급한 주문, 결제, 배송 관련 문의는 문의 제목에 주문번호와 긴급 여부를 함께 기재해 주시면 담당자가 보다 빠르게 내용을 확인할 수 있습니다.

이번 변경은 문의 응대 품질을 높이고 답변 누락을 줄이기 위한 조치입니다. 이용에 참고 부탁드립니다.',
'SERVICE', DATEADD('DAY', -1, CURRENT_TIMESTAMP), DATEADD('DAY', -1, CURRENT_TIMESTAMP), FALSE, TRUE),

(1, '[상품] 상품 등록 이미지 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 등록 시 대표 이미지와 상세 이미지는 구매자의 상품 이해에 직접적인 영향을 주는 중요한 정보입니다. 대표 이미지는 상품이 선명하게 보이는 정면 이미지를 권장하며, 과도한 테두리, 워터마크, 연락처 삽입 이미지는 검수 과정에서 보완 요청될 수 있습니다.

상세 이미지는 옵션, 구성품, 규격, 사용 예시를 충분히 확인할 수 있도록 등록해 주세요. 이미지가 흐리거나 실제 상품과 다른 경우 구매자 혼선 및 클레임으로 이어질 수 있습니다.

상품 등록 후 수정이 필요한 경우 마이페이지의 등록 상품 관리 메뉴에서 변경할 수 있으며, 수정 내용에 따라 재검수가 진행될 수 있습니다.',
'PRODUCT', DATEADD('DAY', -2, CURRENT_TIMESTAMP), DATEADD('DAY', -2, CURRENT_TIMESTAMP), FALSE, TRUE),

(1, '[배송] 설 연휴 배송 마감 일정 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

설 연휴 기간에는 택배사 물량 증가와 지역별 배송 지연이 예상됩니다. 안정적인 출고 처리를 위해 연휴 전 배송 마감일 이후 접수된 주문은 연휴 종료 후 순차 출고될 수 있습니다.

판매자는 상품별 출고 가능 일정을 미리 확인하고, 구매자에게 안내되는 배송 예정일이 실제 처리 가능 일정과 다르지 않도록 관리해 주시기 바랍니다. 구매자는 대량 주문이나 납품 일정이 정해진 주문의 경우 충분한 여유를 두고 주문해 주세요.

연휴 기간 중 배송 추적 정보 반영이 평소보다 늦어질 수 있으며, 고객센터 답변 역시 순차 처리됩니다.',
'DELIVERY', DATEADD('DAY', -3, CURRENT_TIMESTAMP), DATEADD('DAY', -3, CURRENT_TIMESTAMP), FALSE, TRUE),

(1, '[서비스] 비밀번호 보안 정책 강화 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

회원 계정 보호를 위해 비밀번호 보안 정책이 강화됩니다. 새 비밀번호 설정 시 영문, 숫자, 특수문자를 조합하여 일정 길이 이상으로 입력해야 하며, 기존에 사용한 비밀번호와 동일하거나 추측하기 쉬운 문구는 사용이 제한될 수 있습니다.

공용 PC나 외부 네트워크에서 로그인한 경우 사용 후 반드시 로그아웃해 주세요. 담당자 변경이나 퇴사 등으로 계정 접근 권한이 변경되는 경우 관리자에게 즉시 공유하여 불필요한 접근을 차단하는 것이 좋습니다.

보안 정책은 안전한 거래 환경을 유지하기 위한 기본 조치입니다. 회원 여러분의 협조 부탁드립니다.',
'SERVICE', DATEADD('DAY', -4, CURRENT_TIMESTAMP), DATEADD('DAY', -4, CURRENT_TIMESTAMP), FALSE, TRUE),

(1, '[상품] 옵션 정보 입력 방식 개선 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 옵션 입력 방식이 보다 명확하게 개선됩니다. 색상, 사이즈, 수량 단위, 포장 단위처럼 구매 결정에 영향을 주는 항목은 옵션명과 옵션값을 구분하여 입력해 주세요.

옵션별 가격이나 재고가 다른 경우 옵션 조합별 정보가 정확히 표시되어야 합니다. 정보가 누락되면 구매자가 잘못 주문할 수 있으며, 판매자에게 추가 확인 문의가 발생할 수 있습니다.

이미 등록된 상품도 옵션 정보가 불명확한 경우 관리자 검수 과정에서 수정 요청이 진행될 수 있습니다. 원활한 거래를 위해 최신 기준에 맞춰 상품 정보를 점검해 주세요.',
'PRODUCT', DATEADD('DAY', -5, CURRENT_TIMESTAMP), DATEADD('DAY', -5, CURRENT_TIMESTAMP), FALSE, TRUE),

(1, '[배송] 제주 및 도서산간 배송비 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

제주 및 도서산간 지역은 일반 배송지와 다른 추가 배송비가 발생할 수 있습니다. 상품별 배송 정책에 따라 추가 금액이 다르게 적용될 수 있으므로 주문 전 배송비 안내를 반드시 확인해 주세요.

판매자는 상품 등록 시 도서산간 배송 가능 여부와 추가 비용 조건을 명확히 입력해야 합니다. 정보가 누락된 경우 주문 이후 별도 안내가 필요해져 배송 지연이나 주문 취소가 발생할 수 있습니다.

구매자는 납품 일정이 촉박한 경우 배송 가능 지역과 예상 도착일을 사전에 확인해 주시기 바랍니다.',
'DELIVERY', DATEADD('DAY', -6, CURRENT_TIMESTAMP), DATEADD('DAY', -6, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 회원 승인 절차 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

GooDee B2B는 사업자 간 거래 안정성을 위해 회원 가입 후 승인 절차를 운영하고 있습니다. 가입 시 입력한 사업자등록번호, 회사명, 대표자명, 담당자 연락처가 실제 정보와 일치해야 정상 승인될 수 있습니다.

정보가 불명확하거나 증빙이 필요한 경우 관리자가 추가 확인을 요청할 수 있습니다. 승인 대기 중에는 일부 메뉴 이용이 제한될 수 있으며, 승인 완료 후 상품 조회, 주문, 견적 요청 등 주요 기능을 이용할 수 있습니다.

정확한 정보 입력은 빠른 승인 처리에 도움이 됩니다.',
'SERVICE', DATEADD('DAY', -7, CURRENT_TIMESTAMP), DATEADD('DAY', -7, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 판매 중지 상품 처리 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

재고 부족, 단종, 가격 변동 등으로 정상 판매가 어려운 상품은 판매 중지 상태로 전환해 주세요. 판매 중지 처리를 하지 않은 상품에 주문이 접수되면 구매자 불편과 취소 요청이 발생할 수 있습니다.

관리자는 장기간 재고가 없거나 필수 정보가 누락된 상품을 확인하여 노출 제한 또는 판매 중지 처리를 요청할 수 있습니다. 판매 재개가 가능한 경우 상품 정보를 최신 상태로 수정한 뒤 다시 판매 상태로 변경해 주세요.

정확한 판매 상태 관리는 플랫폼 신뢰도 향상에 중요합니다.',
'PRODUCT', DATEADD('DAY', -8, CURRENT_TIMESTAMP), DATEADD('DAY', -8, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 배송 추적 정보 반영 지연 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

택배사 시스템 사정에 따라 운송장 번호가 등록된 이후에도 배송 추적 정보가 즉시 반영되지 않을 수 있습니다. 일반적으로 집화 처리 이후 일정 시간이 지나면 추적 정보가 갱신됩니다.

판매자는 운송장 번호 입력 시 번호가 정확한지 확인해 주세요. 잘못된 번호가 입력되면 구매자가 배송 상태를 확인하기 어렵고, 고객센터 문의가 증가할 수 있습니다.

배송 정보가 장시간 갱신되지 않는 경우 택배사 집화 여부를 확인한 뒤 고객센터로 문의해 주시기 바랍니다.',
'DELIVERY', DATEADD('DAY', -9, CURRENT_TIMESTAMP), DATEADD('DAY', -9, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 1대1 문의 답변 처리 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

1대1 문의는 접수된 순서와 문의 유형에 따라 순차적으로 처리됩니다. 주문, 결제, 배송처럼 거래 진행에 직접적인 영향을 주는 문의는 우선 확인될 수 있으며, 확인이 필요한 자료가 부족한 경우 답변이 지연될 수 있습니다.

문의 등록 시 주문번호, 상품명, 발생 화면, 요청 내용을 구체적으로 작성해 주세요. 같은 내용의 문의를 여러 번 등록하면 처리 이력이 분산되어 답변이 늦어질 수 있습니다.

정확한 문의 작성은 빠르고 명확한 답변에 도움이 됩니다.',
'SERVICE', DATEADD('DAY', -10, CURRENT_TIMESTAMP), DATEADD('DAY', -10, CURRENT_TIMESTAMP), FALSE, FALSE);

INSERT INTO notice (member_id, title, content, tag, created_at, updated_at, is_deleted, is_important) VALUES
(1, '[상품] 최소 주문 수량 표시 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품별 최소 주문 수량은 구매자가 거래 가능 여부를 판단하는 중요한 기준입니다. 판매자는 상품 등록 또는 수정 시 최소 주문 수량과 주문 단위를 실제 출고 가능한 기준으로 입력해 주세요.

최소 주문 수량이 실제 운영 기준과 다르게 등록되어 있으면 주문 접수 후 수량 조정 요청, 주문 취소, 추가 상담이 발생할 수 있습니다. 특히 박스 단위, 묶음 단위, 팔레트 단위로 출고되는 상품은 상세 설명에도 동일한 기준을 안내하는 것이 좋습니다.

구매자는 주문 전 최소 수량과 옵션별 주문 가능 수량을 함께 확인해 주시기 바랍니다.',
'PRODUCT', DATEADD('DAY', -11, CURRENT_TIMESTAMP), DATEADD('DAY', -11, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 검색 기능 개선 작업 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품과 공지, FAQ를 더 빠르게 찾을 수 있도록 검색 기능 개선 작업이 진행됩니다. 개선 후에는 입력한 키워드와 관련성이 높은 결과가 우선 노출되며, 일부 검색어의 띄어쓰기나 대소문자 차이도 보다 유연하게 처리될 예정입니다.

작업 중에는 검색 결과 반영이 일시적으로 지연될 수 있습니다. 기존에 등록된 상품이나 게시글은 삭제되지 않으며, 검색 노출 순서만 조정될 수 있습니다.

더 정확한 검색 환경을 제공하기 위한 작업이니 이용에 참고 부탁드립니다.',
'SERVICE', DATEADD('DAY', -12, CURRENT_TIMESTAMP), DATEADD('DAY', -12, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 묶음배송 요청 시 유의사항 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

여러 상품을 함께 주문하는 경우 판매자와 출고지가 동일해야 묶음배송이 가능할 수 있습니다. 상품별 출고지가 다르거나 보관 조건이 다른 경우 같은 주문이라도 개별 배송으로 처리될 수 있습니다.

묶음배송이 필요한 구매자는 주문 전 판매자 또는 고객센터에 가능 여부를 확인해 주세요. 이미 출고 준비가 시작된 주문은 묶음배송 변경이 제한될 수 있습니다.

판매자는 묶음배송 가능 여부와 제한 조건을 상품 상세 정보에 명확히 안내해 주시기 바랍니다.',
'DELIVERY', DATEADD('DAY', -13, CURRENT_TIMESTAMP), DATEADD('DAY', -13, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 상품 상세 설명 작성 가이드 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 상세 설명에는 구매자가 주문 전에 반드시 알아야 할 정보를 충분히 작성해 주세요. 권장 항목은 상품 규격, 재질, 구성품, 보관 방법, 사용 주의사항, 납품 가능 일정, 교환 및 반품 제한 조건입니다.

상세 설명이 부족하면 구매 전 문의가 늘어나고 주문 후 분쟁 가능성이 높아질 수 있습니다. 특히 B2B 거래에서는 납품 목적과 수량이 큰 경우가 많아 정보의 정확성이 더욱 중요합니다.

이미 등록된 상품도 상세 설명을 주기적으로 점검해 주세요.',
'PRODUCT', DATEADD('DAY', -14, CURRENT_TIMESTAMP), DATEADD('DAY', -14, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 마이페이지 메뉴 개편 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

회원님의 주요 업무를 더 쉽게 확인할 수 있도록 마이페이지 메뉴 구성이 일부 개편됩니다. 주문 내역, 견적 내역, 등록 상품, 정산 정보, 문의 내역이 업무 흐름에 맞게 정리될 예정입니다.

개편 이후에도 기존 데이터는 그대로 유지되며, 메뉴 위치만 일부 변경될 수 있습니다. 자주 사용하는 메뉴는 상단 또는 사이드 영역에서 더 빠르게 접근할 수 있도록 조정됩니다.

변경된 화면에 익숙해질 수 있도록 일정 기간 동안 안내 문구가 함께 제공될 예정입니다.',
'SERVICE', DATEADD('DAY', -15, CURRENT_TIMESTAMP), DATEADD('DAY', -15, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 파손 위험 상품 포장 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

파손 위험이 있는 상품은 출고 전 완충재와 외부 포장 상태를 충분히 확인해야 합니다. 유리, 전자기기, 액체류, 압력에 약한 제품은 일반 상품보다 강화된 포장 기준을 적용해 주세요.

배송 중 파손이 발생하면 구매자 불편뿐 아니라 판매자와 택배사 간 책임 확인 절차가 길어질 수 있습니다. 판매자는 출고 전 포장 사진이나 검수 이력을 보관하는 것을 권장합니다.

구매자는 상품 수령 즉시 외관 상태를 확인하고 이상이 있는 경우 사진과 함께 문의를 등록해 주세요.',
'DELIVERY', DATEADD('DAY', -16, CURRENT_TIMESTAMP), DATEADD('DAY', -16, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 가격 변경 시 노출 반영 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

판매자가 상품 가격을 변경하면 변경 내용은 저장 후 플랫폼 화면에 순차적으로 반영됩니다. 다만 캐시 또는 검색 색인 반영 시간에 따라 목록 화면과 상세 화면의 표시 시간이 다를 수 있습니다.

가격 변경 전 이미 접수된 주문이나 견적에는 기존 조건이 적용될 수 있으므로, 진행 중인 거래가 있는 경우 구매자와 별도 확인이 필요합니다.

가격 변경은 거래 조건에 직접 영향을 주는 항목이므로 변경 사유와 적용 시점을 내부적으로 기록해 두는 것을 권장합니다.',
'PRODUCT', DATEADD('DAY', -17, CURRENT_TIMESTAMP), DATEADD('DAY', -17, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 알림 수신 설정 기능 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

회원은 주문, 견적, 배송, 문의 답변 등 주요 이벤트에 대한 알림 수신 여부를 설정할 수 있습니다. 알림을 켜두면 업무 처리에 필요한 변경 사항을 빠르게 확인할 수 있습니다.

단, 이메일 주소나 담당자 연락처가 오래된 정보로 등록되어 있으면 알림이 정상 전달되지 않을 수 있습니다. 마이페이지에서 연락처와 이메일 정보를 주기적으로 확인해 주세요.

알림은 업무 보조 수단이며, 최종 처리 상태는 각 상세 화면에서 확인하는 것이 가장 정확합니다.',
'SERVICE', DATEADD('DAY', -18, CURRENT_TIMESTAMP), DATEADD('DAY', -18, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 출고 준비 상태 주문 취소 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

주문이 출고 준비 상태로 변경된 이후에는 판매자가 이미 포장이나 물류 접수를 시작했을 수 있습니다. 이 경우 주문 취소가 즉시 처리되지 않거나 제한될 수 있습니다.

구매자는 주문 취소가 필요한 경우 가능한 빠르게 요청해 주세요. 판매자는 취소 가능 여부를 확인한 뒤 처리 결과를 안내해야 하며, 이미 출고된 주문은 반품 절차로 전환될 수 있습니다.

출고 상태에 따른 취소 가능 여부는 상품과 판매자 정책에 따라 달라질 수 있습니다.',
'DELIVERY', DATEADD('DAY', -19, CURRENT_TIMESTAMP), DATEADD('DAY', -19, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 재고 수량 관리 유의사항 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 재고 수량은 주문 가능 여부와 직접 연결되는 정보입니다. 판매자는 실제 보유 재고와 플랫폼에 표시된 재고가 크게 차이 나지 않도록 주기적으로 확인해 주세요.

재고가 부족한 상태에서 주문이 접수되면 납품 지연, 부분 출고, 주문 취소가 발생할 수 있습니다. 대량 주문 가능 상품은 안전 재고와 출고 가능 일정을 함께 관리하는 것이 좋습니다.

정확한 재고 관리는 구매자 신뢰와 반복 거래에 중요한 영향을 줍니다.',
'PRODUCT', DATEADD('DAY', -20, CURRENT_TIMESTAMP), DATEADD('DAY', -20, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 정산 내역 확인 메뉴 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

판매자는 마이페이지의 정산 내역 메뉴에서 정산 예정 금액, 정산 완료 금액, 보류 금액, 관련 주문 정보를 확인할 수 있습니다. 정산 금액은 주문 상태와 환불 여부에 따라 변경될 수 있습니다.

정산 정보에 차이가 있다고 판단되는 경우 주문번호와 정산 기준일을 함께 기재하여 문의해 주세요. 담당자가 거래 내역과 결제 정보를 확인한 뒤 답변드릴 예정입니다.

정산 관련 문의는 확인해야 할 정보가 많아 답변 시간이 다소 소요될 수 있습니다.',
'SERVICE', DATEADD('DAY', -21, CURRENT_TIMESTAMP), DATEADD('DAY', -21, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 부분 출고 처리 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

한 주문에 여러 상품이 포함되어 있거나 옵션별 재고 상황이 다른 경우 부분 출고가 발생할 수 있습니다. 부분 출고 시 구매자는 상품별 배송 상태를 각각 확인해야 합니다.

판매자는 부분 출고가 필요한 경우 구매자에게 사전 안내를 진행해 주세요. 안내 없이 일부 상품만 도착하면 구매자가 누락 배송으로 오해할 수 있습니다.

부분 출고된 주문은 각 배송 건의 운송장 번호와 도착 예정일을 구분하여 관리하는 것이 좋습니다.',
'DELIVERY', DATEADD('DAY', -22, CURRENT_TIMESTAMP), DATEADD('DAY', -22, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 상품 검수 반려 사유 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 검수 과정에서 필수 정보 누락, 이미지 품질 부족, 부정확한 가격, 판매 제한 품목 의심, 과장된 표현 등이 확인되면 등록이 반려될 수 있습니다.

반려된 상품은 관리자 안내 내용을 확인한 뒤 수정하여 재등록해 주세요. 동일한 사유로 반복 반려되는 경우 승인까지 더 많은 시간이 소요될 수 있습니다.

검수 기준은 구매자가 신뢰할 수 있는 상품 정보를 제공하기 위한 최소 기준입니다.',
'PRODUCT', DATEADD('DAY', -23, CURRENT_TIMESTAMP), DATEADD('DAY', -23, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 휴면 계정 전환 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

장기간 로그인 이력이 없는 계정은 보안 관리를 위해 휴면 상태로 전환될 수 있습니다. 휴면 전환 대상 계정에는 사전 안내가 발송되며, 안내 기간 내 로그인하면 정상 이용 상태가 유지됩니다.

휴면 계정으로 전환된 후에는 본인 확인 또는 관리자 확인 절차를 거쳐 다시 이용할 수 있습니다. 담당자가 변경된 회사는 기존 계정 접근 권한도 함께 점검해 주세요.

휴면 계정 관리는 개인정보 보호와 계정 보안을 위한 조치입니다.',
'SERVICE', DATEADD('DAY', -24, CURRENT_TIMESTAMP), DATEADD('DAY', -24, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 배송 완료 후 수령 확인 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

배송 완료로 표시된 주문은 택배사 또는 배송 담당자가 수령지에 상품을 전달한 상태를 의미합니다. 실제 수령 여부가 다르다면 배송지, 수령 담당자, 경비실 또는 보관 장소를 먼저 확인해 주세요.

상품을 받지 못했거나 수량이 부족한 경우 운송장 번호와 수령지 정보를 포함하여 문의를 등록해 주세요. 고객센터에서 판매자와 배송 정보를 확인한 뒤 안내드리겠습니다.

배송 완료 후 장기간이 지난 문의는 확인이 어려울 수 있으므로 빠른 접수가 필요합니다.',
'DELIVERY', DATEADD('DAY', -25, CURRENT_TIMESTAMP), DATEADD('DAY', -25, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 카테고리 선택 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 등록 시 카테고리는 구매자가 상품을 탐색하는 주요 기준입니다. 상품 성격과 가장 가까운 카테고리를 선택해야 검색과 필터 결과에 정확히 노출됩니다.

카테고리를 부정확하게 선택하면 구매자가 상품을 찾기 어렵고, 관리자 검수 과정에서 수정 요청이 발생할 수 있습니다. 복합 성격의 상품은 주 사용 목적과 구매자가 기대하는 분류를 기준으로 선택해 주세요.

카테고리 체계는 서비스 운영 상황에 따라 일부 변경될 수 있습니다.',
'PRODUCT', DATEADD('DAY', -26, CURRENT_TIMESTAMP), DATEADD('DAY', -26, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 이용약관 개정 사전 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

서비스 이용약관 일부 조항이 개정될 예정입니다. 주요 개정 내용은 회원의 의무, 거래 정보 관리, 게시물 운영 기준, 서비스 이용 제한 절차에 관한 사항입니다.

개정 약관은 시행일 전 공지되며, 회원은 시행일 이후 서비스를 계속 이용하는 경우 변경된 약관에 동의한 것으로 볼 수 있습니다. 자세한 내용은 약관 전문을 통해 확인해 주세요.

회원 권리와 의무에 영향을 줄 수 있는 변경 사항은 별도 안내를 강화하겠습니다.',
'SERVICE', DATEADD('DAY', -27, CURRENT_TIMESTAMP), DATEADD('DAY', -27, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 택배사 변경 가능성 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품별 배송 상황, 지역, 물량, 계약 조건에 따라 실제 배송을 담당하는 택배사가 변경될 수 있습니다. 주문 화면에 표시된 배송사와 실제 운송장 배송사가 다를 수 있으나, 배송 추적은 등록된 운송장 번호를 기준으로 확인할 수 있습니다.

판매자는 배송사 변경 시 운송장 정보를 정확히 입력해 주세요. 구매자는 배송사 변경만으로 주문 오류가 발생한 것은 아니므로 배송 추적 상태를 함께 확인해 주시기 바랍니다.

배송 품질 개선을 위해 물류 정책은 지속적으로 조정될 수 있습니다.',
'DELIVERY', DATEADD('DAY', -28, CURRENT_TIMESTAMP), DATEADD('DAY', -28, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 판매 제한 품목 등록 금지 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

관련 법령이나 플랫폼 정책에 따라 판매가 제한되는 품목은 등록할 수 없습니다. 안전 인증이 필요한 상품, 허가가 필요한 상품, 유통 기한 관리가 필요한 상품은 반드시 관련 기준을 충족해야 합니다.

판매 제한 품목으로 확인되면 상품 노출이 중단되거나 회원 이용이 제한될 수 있습니다. 판매자는 상품 등록 전 법적 판매 가능 여부와 증빙 서류를 확인해 주세요.

안전한 거래 환경 조성을 위해 협조 부탁드립니다.',
'PRODUCT', DATEADD('DAY', -29, CURRENT_TIMESTAMP), DATEADD('DAY', -29, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 관리자 검수 처리 지연 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

신규 입점 신청과 상품 등록이 집중되는 기간에는 관리자 검수 처리 시간이 평소보다 길어질 수 있습니다. 접수된 순서대로 검토가 진행되며, 정보가 완전한 건부터 빠르게 처리됩니다.

보완 요청을 받은 경우 요청 항목을 모두 수정한 뒤 다시 제출해 주세요. 일부 항목만 수정되면 재검수 과정에서 다시 반려될 수 있습니다.

처리 지연으로 불편을 드리지 않도록 검수 인력을 조정하고 있으며, 빠른 확인을 위해 최선을 다하겠습니다.',
'SERVICE', DATEADD('DAY', -30, CURRENT_TIMESTAMP), DATEADD('DAY', -30, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 물류센터 입고 지연 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

일부 상품의 물류센터 입고 일정이 공급사 사정으로 지연되고 있습니다. 입고 지연 상품은 출고 예정일이 변경될 수 있으며, 주문 상세 화면에서 최신 상태를 확인할 수 있습니다.

판매자는 입고 일정이 변경되는 즉시 상품 정보와 주문 상태를 업데이트해 주세요. 구매자는 납품 일정이 중요한 주문의 경우 대체 상품 가능 여부를 함께 확인하는 것을 권장합니다.

입고 지연으로 인한 불편을 최소화하기 위해 관련 정보를 지속적으로 갱신하겠습니다.',
'DELIVERY', DATEADD('DAY', -31, CURRENT_TIMESTAMP), DATEADD('DAY', -31, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 상품명 작성 규칙 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품명은 구매자가 상품을 검색하고 비교하는 첫 번째 정보입니다. 상품명에는 브랜드, 품목, 규격, 주요 옵션을 간결하게 포함해 주세요. 불필요한 특수문자나 과도한 홍보 문구는 사용을 자제해 주세요.

상품명과 실제 상품이 다르면 주문 오류와 반품 요청으로 이어질 수 있습니다. 동일 상품의 옵션만 다른 경우 상품명과 옵션명을 구분하여 관리하는 것이 좋습니다.

정확한 상품명은 검색 품질과 구매 전환에 긍정적인 영향을 줍니다.',
'PRODUCT', DATEADD('DAY', -32, CURRENT_TIMESTAMP), DATEADD('DAY', -32, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 사업자 정보 변경 신청 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

회사명, 대표자명, 사업자등록번호, 주소 등 사업자 정보가 변경된 경우 마이페이지 또는 고객센터를 통해 변경 신청을 진행해 주세요. 일부 정보는 증빙 서류 확인 후 반영됩니다.

사업자 정보가 최신 상태가 아니면 세금계산서, 정산, 회원 승인, 거래 증빙 처리에 문제가 발생할 수 있습니다. 변경 예정이 있는 경우 사전에 필요한 서류를 준비해 주세요.

정확한 사업자 정보 관리는 안정적인 B2B 거래를 위한 필수 조건입니다.',
'SERVICE', DATEADD('DAY', -33, CURRENT_TIMESTAMP), DATEADD('DAY', -33, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 대량 주문 배송 일정 협의 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

대량 주문은 일반 주문보다 출고 준비와 운송 계획에 시간이 더 필요할 수 있습니다. 일정이 정해진 납품 건은 주문 전 판매자와 배송 가능일을 협의해 주세요.

특히 수량이 많거나 부피가 큰 상품은 차량 배차, 분할 출고, 하차 환경 확인이 필요할 수 있습니다. 구매자는 납품 장소의 수령 가능 시간과 담당자 연락처를 정확히 입력해 주세요.

사전 협의가 충분할수록 배송 지연과 현장 혼선을 줄일 수 있습니다.',
'DELIVERY', DATEADD('DAY', -34, CURRENT_TIMESTAMP), DATEADD('DAY', -34, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 상품 후기 운영 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 후기는 구매자가 실제 사용 경험을 공유하는 공간입니다. 상품과 무관한 내용, 욕설, 개인정보, 외부 연락처, 허위 정보가 포함된 후기는 관리자 판단에 따라 숨김 처리될 수 있습니다.

판매자는 후기 내용에 대해 필요한 경우 정중하게 답변할 수 있으며, 문제 해결이 필요한 건은 1대1 문의나 주문 관련 문의를 통해 처리해 주세요.

건전한 후기 운영은 구매자와 판매자 모두에게 도움이 됩니다.',
'PRODUCT', DATEADD('DAY', -35, CURRENT_TIMESTAMP), DATEADD('DAY', -35, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 파일 첨부 용량 제한 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

문의, 상품 등록, 회원 승인 과정에서 첨부할 수 있는 파일 용량에는 제한이 있습니다. 용량이 큰 파일은 업로드가 실패할 수 있으므로 이미지 압축 또는 PDF 변환 후 등록해 주세요.

첨부파일에는 거래 확인에 필요한 정보만 포함하는 것이 좋습니다. 개인정보나 민감한 정보가 포함된 파일은 필요한 범위로 가공한 뒤 제출해 주세요.

파일 업로드가 계속 실패하는 경우 파일 형식, 용량, 네트워크 상태를 확인한 뒤 고객센터로 문의해 주세요.',
'SERVICE', DATEADD('DAY', -36, CURRENT_TIMESTAMP), DATEADD('DAY', -36, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 반품 수거 일정 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

반품 접수 후 수거 일정은 상품 상태, 판매자 정책, 택배사 사정에 따라 달라질 수 있습니다. 수거 기사 방문 전 상품을 재포장하고 구성품이 누락되지 않도록 확인해 주세요.

대량 반품이나 부피가 큰 상품은 일반 택배 수거가 어려울 수 있어 별도 일정 협의가 필요합니다. 수거가 지연되는 경우 반품 접수번호와 운송장 정보를 함께 문의해 주세요.

반품 상품이 판매자에게 도착한 뒤 검수 결과에 따라 환불 또는 교환 처리가 진행됩니다.',
'DELIVERY', DATEADD('DAY', -37, CURRENT_TIMESTAMP), DATEADD('DAY', -37, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 유통기한 상품 등록 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

유통기한 또는 사용기한이 있는 상품은 등록 시 해당 정보를 명확하게 입력해야 합니다. 구매자가 납품 목적에 맞게 사용할 수 있도록 최소 잔여 기간과 보관 조건을 상세 설명에 함께 안내해 주세요.

유통기한 정보가 누락되거나 실제 상품과 다르면 클레임 및 반품 사유가 될 수 있습니다. 판매자는 출고 전 상품별 기한을 확인하고, 임박 상품은 별도 표시를 권장합니다.

정확한 기한 표기는 안전한 거래를 위한 중요한 정보입니다.',
'PRODUCT', DATEADD('DAY', -38, CURRENT_TIMESTAMP), DATEADD('DAY', -38, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 브라우저 권장 환경 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

서비스 이용 시 최신 버전의 Chrome, Edge 등 표준 브라우저 사용을 권장합니다. 오래된 브라우저에서는 일부 화면 표시, 파일 업로드, 결제 모듈, 알림 기능이 정상 동작하지 않을 수 있습니다.

화면이 깨지거나 버튼이 동작하지 않는 경우 브라우저 캐시를 삭제하거나 최신 버전으로 업데이트해 주세요. 사내 보안 프로그램이나 네트워크 정책에 따라 일부 기능이 제한될 수도 있습니다.

안정적인 이용을 위해 권장 환경을 확인해 주시기 바랍니다.',
'SERVICE', DATEADD('DAY', -39, CURRENT_TIMESTAMP), DATEADD('DAY', -39, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 지정일 배송 요청 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

지정일 배송은 판매자와 배송사의 처리 가능 여부에 따라 제공될 수 있습니다. 모든 상품이 지정일 배송을 지원하는 것은 아니며, 지역과 물류 상황에 따라 요청일과 실제 도착일이 달라질 수 있습니다.

지정일 배송이 필요한 경우 주문 전 판매자에게 가능 여부를 확인해 주세요. 주문 요청사항에 날짜를 입력하더라도 판매자가 확인하지 못하면 일반 배송으로 처리될 수 있습니다.

중요한 납품 건은 충분한 여유 기간을 두고 주문하는 것을 권장합니다.',
'DELIVERY', DATEADD('DAY', -40, CURRENT_TIMESTAMP), DATEADD('DAY', -40, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 인증서 제출 필요 상품 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

일부 상품은 안전 인증서, 시험 성적서, 원산지 증명서 등 추가 서류 제출이 필요할 수 있습니다. 인증이 필요한 상품을 등록할 때는 관련 서류가 최신 상태인지 확인해 주세요.

증빙 서류가 없거나 유효기간이 만료된 경우 상품 등록이 제한될 수 있습니다. 구매자가 서류를 요청하는 경우 판매자는 제출 가능 여부와 제공 범위를 안내해야 합니다.

인증 정보는 거래 신뢰도와 법적 준수에 중요한 요소입니다.',
'PRODUCT', DATEADD('DAY', -41, CURRENT_TIMESTAMP), DATEADD('DAY', -41, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 장바구니 보관 기준 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

장바구니에 담긴 상품은 일정 기간 동안 보관되지만, 상품 가격, 재고, 판매 상태는 실시간으로 변경될 수 있습니다. 장바구니에 담았더라도 주문 시점의 조건이 최종 적용됩니다.

판매 중지되거나 재고가 부족해진 상품은 주문이 제한될 수 있습니다. 구매자는 장기간 보관한 상품을 주문하기 전 가격과 옵션을 다시 확인해 주세요.

장바구니는 구매 준비를 돕는 기능이며, 상품 확보를 보장하지는 않습니다.',
'SERVICE', DATEADD('DAY', -42, CURRENT_TIMESTAMP), DATEADD('DAY', -42, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 배송 요청사항 작성 가이드',
'안녕하세요. GooDee B2B 고객센터입니다.

배송 요청사항에는 수령 가능 시간, 하차 위치, 담당자 연락처, 출입 방법처럼 배송에 직접 필요한 정보를 입력해 주세요. 개인적인 요청이나 상품 변경 요청은 배송 요청사항만으로 처리되지 않을 수 있습니다.

판매자와 배송 담당자가 확인해야 할 내용은 간결하고 명확하게 작성하는 것이 좋습니다. 요청사항이 길거나 불명확하면 현장에서 확인이 지연될 수 있습니다.

정확한 배송 요청사항은 납품 오류를 줄이는 데 도움이 됩니다.',
'DELIVERY', DATEADD('DAY', -43, CURRENT_TIMESTAMP), DATEADD('DAY', -43, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 단종 상품 노출 종료 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

단종되었거나 더 이상 공급이 불가능한 상품은 판매자 확인 후 노출이 종료될 수 있습니다. 단종 상품이 계속 노출되면 구매자가 주문 가능 상품으로 오인할 수 있습니다.

판매자는 공급 중단이 확정된 즉시 상품 상태를 변경해 주세요. 대체 상품이 있는 경우 상세 설명이나 별도 안내를 통해 구매자가 선택할 수 있도록 정보를 제공하는 것이 좋습니다.

상품 노출 종료는 기존 거래 내역을 삭제하는 것이 아니며, 과거 주문 기록은 유지됩니다.',
'PRODUCT', DATEADD('DAY', -44, CURRENT_TIMESTAMP), DATEADD('DAY', -44, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 개인정보 처리방침 변경 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

개인정보 처리방침의 일부 항목이 변경될 예정입니다. 변경 내용은 수집 항목, 이용 목적, 보관 기간, 위탁 처리 현황, 이용자 권리 행사 방법에 관한 사항을 포함합니다.

변경된 처리방침은 시행일 전 공지사항을 통해 확인할 수 있으며, 중요한 변경 사항은 별도 안내가 제공됩니다. 회원은 서비스 이용 전 변경 내용을 확인해 주세요.

GooDee B2B는 개인정보를 안전하게 관리하기 위해 관련 법령과 내부 기준을 준수하고 있습니다.',
'SERVICE', DATEADD('DAY', -45, CURRENT_TIMESTAMP), DATEADD('DAY', -45, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 냉장 냉동 상품 배송 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

냉장 또는 냉동 보관이 필요한 상품은 일반 배송과 다른 포장 및 배송 조건이 적용될 수 있습니다. 상품 상세 설명에서 보관 온도, 배송 가능 지역, 수령 후 처리 방법을 반드시 확인해 주세요.

판매자는 온도 유지가 필요한 상품의 포장 기준과 출고 가능 요일을 명확히 안내해야 합니다. 주말이나 공휴일 전 출고는 배송 지연 시 품질 문제가 발생할 수 있으므로 주의가 필요합니다.

수령 후에는 즉시 상태를 확인하고 이상이 있으면 사진과 함께 문의해 주세요.',
'DELIVERY', DATEADD('DAY', -46, CURRENT_TIMESTAMP), DATEADD('DAY', -46, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 상품 일괄 수정 시 주의사항 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

상품 정보를 일괄 수정할 때는 변경 대상과 변경 값을 충분히 확인한 뒤 저장해 주세요. 가격, 재고, 판매 상태, 카테고리처럼 거래에 큰 영향을 주는 항목은 잘못 수정될 경우 여러 상품에 동시에 영향을 줄 수 있습니다.

수정 전 기존 데이터를 백업하거나 변경 목록을 별도로 보관하는 것을 권장합니다. 일괄 수정 후에는 대표 상품 몇 개를 선택해 상세 화면에서 정상 반영 여부를 확인해 주세요.

정확한 상품 관리는 주문 오류를 줄이는 가장 기본적인 방법입니다.',
'PRODUCT', DATEADD('DAY', -47, CURRENT_TIMESTAMP), DATEADD('DAY', -47, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[서비스] 임시 점검 예정 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

서비스 안정화를 위한 임시 점검이 예정되어 있습니다. 점검 중에는 로그인, 상품 조회, 주문, 결제, 문의 등록 등 일부 기능 이용이 일시적으로 제한될 수 있습니다.

점검 시간은 작업 상황에 따라 단축되거나 연장될 수 있으며, 변경 사항이 발생하면 공지사항을 통해 안내드리겠습니다. 중요한 주문이나 견적 업무는 점검 전 미리 처리해 주세요.

보다 안정적인 서비스 제공을 위한 작업이니 양해 부탁드립니다.',
'SERVICE', DATEADD('DAY', -48, CURRENT_TIMESTAMP), DATEADD('DAY', -48, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[배송] 운송장 번호 오입력 수정 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

판매자가 운송장 번호를 잘못 입력한 경우 구매자가 배송 상태를 확인하기 어렵습니다. 오입력이 확인되면 판매자는 가능한 빠르게 정확한 운송장 번호로 수정해 주세요.

운송장 번호가 이미 구매자에게 안내된 후 수정되는 경우 배송 추적 화면 반영까지 시간이 걸릴 수 있습니다. 구매자는 배송 정보가 맞지 않는다고 판단되면 주문번호와 함께 문의를 등록해 주세요.

정확한 운송장 관리는 배송 문의와 혼선을 줄이는 데 중요합니다.',
'DELIVERY', DATEADD('DAY', -49, CURRENT_TIMESTAMP), DATEADD('DAY', -49, CURRENT_TIMESTAMP), FALSE, FALSE),

(1, '[상품] 샘플 상품 주문 안내',
'안녕하세요. GooDee B2B 고객센터입니다.

일부 판매자는 대량 구매 전 품질 확인을 위한 샘플 주문을 제공할 수 있습니다. 샘플 제공 여부, 가격, 배송비, 제공 수량은 상품과 판매자 정책에 따라 다릅니다.

샘플 주문이 필요한 경우 상품 상세 설명을 확인하거나 판매자에게 문의해 주세요. 샘플과 실제 납품 상품의 규격이나 포장이 다를 수 있으므로 대량 주문 전 최종 조건을 반드시 확인하는 것이 좋습니다.

샘플 주문은 구매 결정을 돕기 위한 절차이며, 모든 상품에 제공되는 것은 아닙니다.',
'PRODUCT', DATEADD('DAY', -50, CURRENT_TIMESTAMP), DATEADD('DAY', -50, CURRENT_TIMESTAMP), FALSE, FALSE);


INSERT INTO faq (member_id, question, description, tag, created_at, updated_at, is_deleted) VALUES
(1, '상품 등록 후 바로 노출되나요?',
'상품 등록 후에는 필수 정보, 이미지, 가격, 옵션, 판매 가능 여부 등을 확인하는 검수 절차가 진행됩니다. 검수가 완료되면 상품 목록에 노출되며, 보완이 필요한 경우 관리자 안내에 따라 수정 후 다시 제출해야 합니다.',
'PRODUCT', DATEADD('DAY', -1, CURRENT_TIMESTAMP), DATEADD('DAY', -1, CURRENT_TIMESTAMP), FALSE),

(1, '상품 대표 이미지는 어떤 기준으로 등록해야 하나요?',
'대표 이미지는 상품을 명확하게 확인할 수 있는 선명한 이미지로 등록해 주세요. 과도한 문구, 연락처, 워터마크가 포함된 이미지는 검수 과정에서 보완 요청될 수 있습니다.',
'PRODUCT', DATEADD('DAY', -2, CURRENT_TIMESTAMP), DATEADD('DAY', -2, CURRENT_TIMESTAMP), FALSE),

(1, '상품 옵션은 어떻게 입력하나요?',
'색상, 규격, 포장 단위, 수량 단위처럼 구매자가 선택해야 하는 항목은 옵션으로 구분하여 입력합니다. 옵션별 가격이나 재고가 다르면 각 옵션 조합에 맞는 정보를 정확히 등록해야 합니다.',
'PRODUCT', DATEADD('DAY', -3, CURRENT_TIMESTAMP), DATEADD('DAY', -3, CURRENT_TIMESTAMP), FALSE),

(1, '판매 중지된 상품은 다시 판매할 수 있나요?',
'판매 중지된 상품도 재고와 가격, 상품 정보가 정상적으로 준비되면 다시 판매 상태로 변경할 수 있습니다. 단, 수정 내용에 따라 재검수가 진행될 수 있습니다.',
'PRODUCT', DATEADD('DAY', -4, CURRENT_TIMESTAMP), DATEADD('DAY', -4, CURRENT_TIMESTAMP), FALSE),

(1, '상품 가격을 수정하면 기존 주문에도 적용되나요?',
'상품 가격 변경은 변경 이후 새로 접수되는 주문에 적용됩니다. 이미 접수된 주문이나 진행 중인 견적에는 기존 조건이 적용될 수 있으므로 거래 상대방과 별도 확인이 필요합니다.',
'PRODUCT', DATEADD('DAY', -5, CURRENT_TIMESTAMP), DATEADD('DAY', -5, CURRENT_TIMESTAMP), FALSE),

(1, '상품 카테고리를 잘못 선택했을 때 수정할 수 있나요?',
'상품 등록 후에도 카테고리 수정이 가능합니다. 다만 카테고리 변경은 검색과 노출 위치에 영향을 줄 수 있으므로 실제 상품 성격과 가장 가까운 분류로 선택해 주세요.',
'PRODUCT', DATEADD('DAY', -6, CURRENT_TIMESTAMP), DATEADD('DAY', -6, CURRENT_TIMESTAMP), FALSE),

(1, '최소 주문 수량은 어디에 표시되나요?',
'최소 주문 수량은 상품 상세 화면과 주문 과정에서 확인할 수 있습니다. 판매자는 실제 출고 가능한 최소 단위와 플랫폼에 등록된 수량이 일치하도록 관리해야 합니다.',
'PRODUCT', DATEADD('DAY', -7, CURRENT_TIMESTAMP), DATEADD('DAY', -7, CURRENT_TIMESTAMP), FALSE),

(1, '상품 상세 설명에는 어떤 내용을 적어야 하나요?',
'상품 규격, 구성품, 재질, 보관 방법, 사용 주의사항, 납품 가능 일정, 교환 및 반품 제한 조건 등을 상세히 작성하는 것이 좋습니다. 정보가 충분할수록 구매 전 문의와 주문 오류를 줄일 수 있습니다.',
'PRODUCT', DATEADD('DAY', -8, CURRENT_TIMESTAMP), DATEADD('DAY', -8, CURRENT_TIMESTAMP), FALSE),

(1, '단종 상품은 어떻게 처리하나요?',
'더 이상 공급이 어려운 상품은 판매 중지 또는 노출 종료 상태로 변경해야 합니다. 단종 상품이 계속 노출되면 구매자가 주문 가능한 상품으로 오인할 수 있습니다.',
'PRODUCT', DATEADD('DAY', -9, CURRENT_TIMESTAMP), DATEADD('DAY', -9, CURRENT_TIMESTAMP), FALSE),

(1, '인증서가 필요한 상품은 어떻게 등록하나요?',
'안전 인증서, 시험 성적서, 원산지 증명서 등이 필요한 상품은 관련 서류를 준비한 뒤 등록해야 합니다. 인증 정보가 없거나 유효기간이 만료된 경우 등록이 제한될 수 있습니다.',
'PRODUCT', DATEADD('DAY', -10, CURRENT_TIMESTAMP), DATEADD('DAY', -10, CURRENT_TIMESTAMP), FALSE),

(1, '주문 상태는 어디에서 확인하나요?',
'주문 상태는 마이페이지의 주문 내역에서 확인할 수 있습니다. 주문 접수, 결제 완료, 배송 준비, 배송 중, 배송 완료 등 단계별 상태가 표시됩니다.',
'ORDER', DATEADD('DAY', -11, CURRENT_TIMESTAMP), DATEADD('DAY', -11, CURRENT_TIMESTAMP), FALSE),

(1, '주문 후 수량 변경이 가능한가요?',
'주문 상태가 접수 단계라면 판매자 확인 후 수량 변경이 가능할 수 있습니다. 결제 완료 또는 출고 준비 단계 이후에는 변경이 제한될 수 있으므로 빠르게 문의해 주세요.',
'ORDER', DATEADD('DAY', -12, CURRENT_TIMESTAMP), DATEADD('DAY', -12, CURRENT_TIMESTAMP), FALSE),

(1, '주문 취소는 어떻게 하나요?',
'주문 상세 화면에서 취소 가능 여부를 확인할 수 있습니다. 이미 출고 준비가 시작된 주문은 즉시 취소가 어렵거나 반품 절차로 전환될 수 있습니다.',
'ORDER', DATEADD('DAY', -13, CURRENT_TIMESTAMP), DATEADD('DAY', -13, CURRENT_TIMESTAMP), FALSE),

(1, '대량 주문 전에 판매자와 협의할 수 있나요?',
'대량 주문은 재고, 납기, 배송 방식 확인이 필요할 수 있으므로 주문 전 판매자 또는 고객센터를 통해 협의하는 것을 권장합니다. 필요한 경우 견적 요청을 먼저 진행해 주세요.',
'ORDER', DATEADD('DAY', -14, CURRENT_TIMESTAMP), DATEADD('DAY', -14, CURRENT_TIMESTAMP), FALSE),

(1, '주문 내역에서 상품이 보이지 않으면 어떻게 하나요?',
'일시적인 화면 반영 지연일 수 있으므로 새로고침 후 다시 확인해 주세요. 계속 보이지 않는 경우 주문번호, 결제 시간, 계정 정보를 포함해 1대1 문의를 등록해 주세요.',
'ORDER', DATEADD('DAY', -15, CURRENT_TIMESTAMP), DATEADD('DAY', -15, CURRENT_TIMESTAMP), FALSE),

(1, '견적 요청 후 주문으로 전환할 수 있나요?',
'견적 요청이 승인되거나 판매자가 견적 조건을 제안한 경우 해당 조건을 확인한 뒤 주문으로 진행할 수 있습니다. 견적 유효기간이 지난 경우 조건이 변경될 수 있습니다.',
'ORDER', DATEADD('DAY', -16, CURRENT_TIMESTAMP), DATEADD('DAY', -16, CURRENT_TIMESTAMP), FALSE),

(1, '같은 상품을 여러 번 주문할 수 있나요?',
'상품이 판매 중이고 재고가 충분하다면 반복 주문이 가능합니다. 다만 가격, 재고, 배송 조건은 주문 시점에 따라 달라질 수 있으므로 매번 주문 전 확인해 주세요.',
'ORDER', DATEADD('DAY', -17, CURRENT_TIMESTAMP), DATEADD('DAY', -17, CURRENT_TIMESTAMP), FALSE),

(1, '주문 요청사항은 어디에 입력하나요?',
'주문 과정에서 배송 요청사항 또는 주문 메모 입력란에 요청 내용을 작성할 수 있습니다. 상품 변경이나 가격 협의처럼 중요한 내용은 별도 문의를 통해 확인하는 것이 안전합니다.',
'ORDER', DATEADD('DAY', -18, CURRENT_TIMESTAMP), DATEADD('DAY', -18, CURRENT_TIMESTAMP), FALSE),

(1, '부분 출고된 주문은 어떻게 확인하나요?',
'부분 출고가 발생한 주문은 상품별 배송 상태와 운송장 번호를 각각 확인해야 합니다. 일부 상품만 먼저 도착할 수 있으며, 나머지 상품은 별도 배송될 수 있습니다.',
'ORDER', DATEADD('DAY', -19, CURRENT_TIMESTAMP), DATEADD('DAY', -19, CURRENT_TIMESTAMP), FALSE),

(1, '주문 완료 후 세금계산서 정보는 변경할 수 있나요?',
'세금계산서 정보는 주문 및 결제 정보와 연결되므로 변경이 제한될 수 있습니다. 사업자 정보가 잘못된 경우 고객센터로 주문번호와 변경 사유를 함께 문의해 주세요.',
'ORDER', DATEADD('DAY', -20, CURRENT_TIMESTAMP), DATEADD('DAY', -20, CURRENT_TIMESTAMP), FALSE),

(1, '결제 수단은 어떤 것이 있나요?',
'플랫폼에서 제공하는 결제 수단은 서비스 운영 정책에 따라 달라질 수 있습니다. 결제 화면에서 현재 사용 가능한 결제 수단을 확인할 수 있습니다.',
'PAYMENT', DATEADD('DAY', -21, CURRENT_TIMESTAMP), DATEADD('DAY', -21, CURRENT_TIMESTAMP), FALSE),

(1, '결제 실패 시 어떻게 해야 하나요?',
'결제 실패가 발생하면 카드 한도, 계좌 잔액, 결제 인증 상태, 브라우저 환경을 먼저 확인해 주세요. 문제가 계속되면 오류 화면과 주문 정보를 포함해 문의해 주세요.',
'PAYMENT', DATEADD('DAY', -22, CURRENT_TIMESTAMP), DATEADD('DAY', -22, CURRENT_TIMESTAMP), FALSE),

(1, '환불은 언제 처리되나요?',
'환불은 주문 취소 또는 반품 검수 완료 후 결제 수단별 처리 기간에 따라 진행됩니다. 카드사나 결제 기관 사정에 따라 실제 입금 또는 승인 취소까지 시간이 걸릴 수 있습니다.',
'PAYMENT', DATEADD('DAY', -23, CURRENT_TIMESTAMP), DATEADD('DAY', -23, CURRENT_TIMESTAMP), FALSE),

(1, '세금계산서는 어디에서 확인하나요?',
'세금계산서 발행 정보는 주문 또는 정산 관련 메뉴에서 확인할 수 있습니다. 사업자 정보가 정확하지 않으면 발행이 지연될 수 있으므로 사전에 정보를 확인해 주세요.',
'PAYMENT', DATEADD('DAY', -24, CURRENT_TIMESTAMP), DATEADD('DAY', -24, CURRENT_TIMESTAMP), FALSE),

(1, '결제 완료 후 영수증을 받을 수 있나요?',
'결제 완료 후 주문 상세 화면에서 결제 내역과 증빙 정보를 확인할 수 있습니다. 증빙 출력 가능 여부는 결제 수단과 발행 정책에 따라 다를 수 있습니다.',
'PAYMENT', DATEADD('DAY', -25, CURRENT_TIMESTAMP), DATEADD('DAY', -25, CURRENT_TIMESTAMP), FALSE),

(1, '정산 금액은 어떻게 계산되나요?',
'정산 금액은 상품 판매 금액, 배송비, 수수료, 환불 여부, 보류 금액 등을 기준으로 계산됩니다. 상세 내역은 판매자 정산 메뉴에서 확인할 수 있습니다.',
'PAYMENT', DATEADD('DAY', -26, CURRENT_TIMESTAMP), DATEADD('DAY', -26, CURRENT_TIMESTAMP), FALSE),

(1, '환불 요청 후 취소할 수 있나요?',
'환불 요청이 아직 처리 전이라면 취소가 가능할 수 있습니다. 이미 결제 취소나 반품 절차가 진행된 경우에는 취소가 제한될 수 있으므로 빠르게 문의해 주세요.',
'PAYMENT', DATEADD('DAY', -27, CURRENT_TIMESTAMP), DATEADD('DAY', -27, CURRENT_TIMESTAMP), FALSE),

(1, '결제 금액이 상품 금액과 다르게 보여요.',
'배송비, 추가 배송비, 옵션 금액, 할인 또는 수수료 반영 여부에 따라 최종 결제 금액이 달라질 수 있습니다. 주문 상세에서 항목별 금액을 확인해 주세요.',
'PAYMENT', DATEADD('DAY', -28, CURRENT_TIMESTAMP), DATEADD('DAY', -28, CURRENT_TIMESTAMP), FALSE),

(1, '정산 보류는 왜 발생하나요?',
'거래 분쟁, 환불 요청, 배송 미완료, 증빙 확인 필요 등의 사유로 정산이 일시 보류될 수 있습니다. 보류 사유가 해소되면 정산 절차가 다시 진행됩니다.',
'PAYMENT', DATEADD('DAY', -29, CURRENT_TIMESTAMP), DATEADD('DAY', -29, CURRENT_TIMESTAMP), FALSE),

(1, '입금 확인이 늦어지는 이유는 무엇인가요?',
'결제 기관 처리 시간, 은행 점검, 주문 정보 확인 필요 등의 이유로 입금 확인이 지연될 수 있습니다. 장시간 반영되지 않으면 결제 시간과 결제 수단을 포함해 문의해 주세요.',
'PAYMENT', DATEADD('DAY', -30, CURRENT_TIMESTAMP), DATEADD('DAY', -30, CURRENT_TIMESTAMP), FALSE),

(1, '배송지는 어디에서 변경하나요?',
'배송 전 단계라면 주문 상세 화면에서 변경 가능 여부를 확인할 수 있습니다. 이미 출고 준비가 시작된 경우 배송지 변경이 제한될 수 있습니다.',
'DELIVERY', DATEADD('DAY', -31, CURRENT_TIMESTAMP), DATEADD('DAY', -31, CURRENT_TIMESTAMP), FALSE),

(1, '운송장 번호는 언제 확인할 수 있나요?',
'판매자가 상품을 출고하고 운송장 번호를 등록하면 주문 상세 화면에서 확인할 수 있습니다. 택배사 시스템 반영까지는 일정 시간이 걸릴 수 있습니다.',
'DELIVERY', DATEADD('DAY', -32, CURRENT_TIMESTAMP), DATEADD('DAY', -32, CURRENT_TIMESTAMP), FALSE),

(1, '배송 추적이 되지 않으면 어떻게 하나요?',
'운송장 번호 등록 직후에는 배송 추적 정보가 바로 표시되지 않을 수 있습니다. 하루 이상 정보가 갱신되지 않으면 판매자 또는 고객센터로 문의해 주세요.',
'DELIVERY', DATEADD('DAY', -33, CURRENT_TIMESTAMP), DATEADD('DAY', -33, CURRENT_TIMESTAMP), FALSE),

(1, '도서산간 지역 추가 배송비가 있나요?',
'제주 및 도서산간 지역은 상품과 판매자 정책에 따라 추가 배송비가 발생할 수 있습니다. 주문 전 상품 상세의 배송비 안내를 확인해 주세요.',
'DELIVERY', DATEADD('DAY', -34, CURRENT_TIMESTAMP), DATEADD('DAY', -34, CURRENT_TIMESTAMP), FALSE),

(1, '배송 완료로 나오는데 상품을 받지 못했어요.',
'먼저 수령 담당자, 경비실, 보관 장소, 배송지 정보를 확인해 주세요. 그래도 확인되지 않으면 운송장 번호와 배송지 정보를 포함해 문의해 주세요.',
'DELIVERY', DATEADD('DAY', -35, CURRENT_TIMESTAMP), DATEADD('DAY', -35, CURRENT_TIMESTAMP), FALSE),

(1, '묶음배송이 가능한가요?',
'동일 판매자와 동일 출고지 상품인 경우 묶음배송이 가능할 수 있습니다. 상품별 출고지가 다르면 개별 배송으로 처리될 수 있으므로 주문 전 확인해 주세요.',
'DELIVERY', DATEADD('DAY', -36, CURRENT_TIMESTAMP), DATEADD('DAY', -36, CURRENT_TIMESTAMP), FALSE),

(1, '지정일 배송을 요청할 수 있나요?',
'지정일 배송은 판매자와 배송사 사정에 따라 가능 여부가 달라집니다. 요청사항에 날짜를 입력하더라도 보장되지 않을 수 있으므로 사전 협의가 필요합니다.',
'DELIVERY', DATEADD('DAY', -37, CURRENT_TIMESTAMP), DATEADD('DAY', -37, CURRENT_TIMESTAMP), FALSE),

(1, '반품 수거는 어떻게 진행되나요?',
'반품 접수 후 판매자 또는 택배사를 통해 수거 일정이 조율됩니다. 상품은 구성품이 누락되지 않도록 재포장해 주세요.',
'DELIVERY', DATEADD('DAY', -38, CURRENT_TIMESTAMP), DATEADD('DAY', -38, CURRENT_TIMESTAMP), FALSE),

(1, '배송 요청사항은 누가 확인하나요?',
'배송 요청사항은 판매자와 배송 담당자가 확인할 수 있습니다. 단, 상품 변경이나 가격 협의 같은 내용은 배송 요청사항만으로 처리되지 않을 수 있습니다.',
'DELIVERY', DATEADD('DAY', -39, CURRENT_TIMESTAMP), DATEADD('DAY', -39, CURRENT_TIMESTAMP), FALSE),

(1, '냉장 냉동 상품도 배송되나요?',
'냉장 또는 냉동 상품은 별도 배송 조건이 적용될 수 있습니다. 상품 상세에서 배송 가능 지역, 출고 가능 요일, 보관 방법을 확인해 주세요.',
'DELIVERY', DATEADD('DAY', -40, CURRENT_TIMESTAMP), DATEADD('DAY', -40, CURRENT_TIMESTAMP), FALSE),

(1, '회원 가입 후 승인은 얼마나 걸리나요?',
'회원 승인 시간은 입력 정보의 정확성과 관리자 검수 상황에 따라 달라질 수 있습니다. 사업자 정보가 정확하면 더 빠르게 승인될 수 있습니다.',
'SERVICE', DATEADD('DAY', -41, CURRENT_TIMESTAMP), DATEADD('DAY', -41, CURRENT_TIMESTAMP), FALSE),

(1, '비밀번호를 잊어버렸을 때 어떻게 하나요?',
'로그인 화면의 비밀번호 찾기 기능을 이용해 재설정할 수 있습니다. 이메일 인증이 필요할 수 있으므로 가입 시 등록한 이메일을 확인해 주세요.',
'SERVICE', DATEADD('DAY', -42, CURRENT_TIMESTAMP), DATEADD('DAY', -42, CURRENT_TIMESTAMP), FALSE),

(1, '담당자 연락처는 어디에서 수정하나요?',
'담당자 연락처는 마이페이지의 회원 정보 또는 계정 관리 메뉴에서 수정할 수 있습니다. 일부 정보는 관리자 확인 후 반영될 수 있습니다.',
'SERVICE', DATEADD('DAY', -43, CURRENT_TIMESTAMP), DATEADD('DAY', -43, CURRENT_TIMESTAMP), FALSE),

(1, '1대1 문의 답변은 어디에서 확인하나요?',
'마이페이지 또는 고객센터의 1대1 문의 목록에서 답변 상태와 상세 내용을 확인할 수 있습니다. 답변이 등록되면 알림 설정에 따라 안내를 받을 수 있습니다.',
'SERVICE', DATEADD('DAY', -44, CURRENT_TIMESTAMP), DATEADD('DAY', -44, CURRENT_TIMESTAMP), FALSE),

(1, '파일 첨부가 되지 않으면 어떻게 하나요?',
'파일 용량, 확장자, 네트워크 상태를 확인해 주세요. 용량이 큰 파일은 압축하거나 PDF로 변환한 뒤 다시 업로드하는 것을 권장합니다.',
'SERVICE', DATEADD('DAY', -45, CURRENT_TIMESTAMP), DATEADD('DAY', -45, CURRENT_TIMESTAMP), FALSE),

(1, '알림 이메일이 오지 않아요.',
'등록된 이메일 주소가 정확한지 확인하고 스팸함도 확인해 주세요. 회사 메일 보안 정책에 따라 외부 메일 수신이 차단될 수 있습니다.',
'SERVICE', DATEADD('DAY', -46, CURRENT_TIMESTAMP), DATEADD('DAY', -46, CURRENT_TIMESTAMP), FALSE),

(1, '사업자 정보를 변경할 수 있나요?',
'사업자 정보 변경은 증빙 확인이 필요할 수 있습니다. 회사명, 대표자명, 주소 등 변경 항목과 관련 서류를 준비한 뒤 고객센터로 문의해 주세요.',
'SERVICE', DATEADD('DAY', -47, CURRENT_TIMESTAMP), DATEADD('DAY', -47, CURRENT_TIMESTAMP), FALSE),

(1, '휴면 계정은 어떻게 해제하나요?',
'휴면 계정은 본인 확인 또는 관리자 확인 절차를 거쳐 해제할 수 있습니다. 해제 후에는 비밀번호 변경을 권장합니다.',
'SERVICE', DATEADD('DAY', -48, CURRENT_TIMESTAMP), DATEADD('DAY', -48, CURRENT_TIMESTAMP), FALSE),

(1, '서비스 점검 중에는 어떤 기능이 제한되나요?',
'점검 중에는 로그인, 상품 조회, 주문, 결제, 문의 등록 등 일부 기능 이용이 제한될 수 있습니다. 점검 일정은 공지사항을 통해 안내됩니다.',
'SERVICE', DATEADD('DAY', -49, CURRENT_TIMESTAMP), DATEADD('DAY', -49, CURRENT_TIMESTAMP), FALSE),

(1, '브라우저 권장 환경은 무엇인가요?',
'최신 버전의 Chrome 또는 Edge 사용을 권장합니다. 오래된 브라우저에서는 결제, 파일 업로드, 화면 표시 기능이 정상 동작하지 않을 수 있습니다.',
'SERVICE', DATEADD('DAY', -50, CURRENT_TIMESTAMP), DATEADD('DAY', -50, CURRENT_TIMESTAMP), FALSE);

INSERT INTO inquiry (
    product_id, member_id, type, title, content, email_notify, email, inquiry_status,
    created_at, first_answered_at, closed_at
) VALUES
(NULL, 1, 'ORDER', '주문 수량 변경 가능 여부 문의',
'안녕하세요. 방금 등록한 주문의 수량을 기존보다 조금 늘리고 싶어 문의드립니다. 아직 배송 준비 전이라면 같은 조건으로 수량 변경이 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry01@goodee.test', 'PENDING', DATEADD('HOUR', -1, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 2, 'REFUND', '부분 환불 처리 일정 문의',
'주문한 상품 중 일부가 품절되어 부분 환불 안내를 받았습니다. 환불 금액이 언제 결제 수단으로 반영되는지 확인 부탁드립니다.',
TRUE, 'inquiry02@goodee.test', 'PROGRESS', DATEADD('HOUR', -2, CURRENT_TIMESTAMP), DATEADD('HOUR', -1, CURRENT_TIMESTAMP), NULL),

(NULL, 3, 'ACCOUNT', '담당자 이메일 변경 요청',
'회사 담당자가 변경되어 로그인 및 알림 이메일을 새 주소로 변경하고 싶습니다. 사업자 정보는 동일하며 담당자 연락처만 변경이 필요한 상황입니다.',
TRUE, 'inquiry03@goodee.test', 'COMPLETED', DATEADD('HOUR', -3, CURRENT_TIMESTAMP), DATEADD('HOUR', -2, CURRENT_TIMESTAMP), NULL),

(NULL, 4, 'OTHER', '공지사항 첨부파일 다운로드 오류 문의',
'공지사항 상세 화면에서 첨부파일 다운로드 버튼을 눌렀는데 파일이 열리지 않습니다. 다른 브라우저에서도 동일하게 발생하는지 확인 중이며 조치 방법을 안내 부탁드립니다.',
FALSE, 'inquiry04@goodee.test', 'REQUESTION', DATEADD('HOUR', -4, CURRENT_TIMESTAMP), DATEADD('HOUR', -3, CURRENT_TIMESTAMP), NULL),

(NULL, 5, 'ORDER', '견적 요청 후 주문 전환 방법 문의',
'판매자에게 견적 요청을 보냈고 답변을 받은 상태입니다. 해당 견적 조건으로 바로 주문을 진행하려면 어느 메뉴에서 확인해야 하는지 문의드립니다.',
TRUE, 'inquiry05@goodee.test', 'CLOSED', DATEADD('HOUR', -5, CURRENT_TIMESTAMP), DATEADD('HOUR', -4, CURRENT_TIMESTAMP), DATEADD('HOUR', -3, CURRENT_TIMESTAMP)),

(NULL, 6, 'REFUND', '반품 상품 검수 결과 확인 요청',
'반품 수거는 완료된 것으로 확인되는데 환불 상태가 아직 변경되지 않았습니다. 판매자 검수가 완료되었는지 확인 부탁드립니다.',
TRUE, 'inquiry06@goodee.test', 'PENDING', DATEADD('HOUR', -6, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 7, 'ACCOUNT', '비밀번호 재설정 메일 미수신 문의',
'비밀번호 찾기를 진행했지만 인증 메일이 도착하지 않습니다. 스팸함도 확인했으나 보이지 않아 메일 발송 상태 확인을 요청드립니다.',
TRUE, 'inquiry07@goodee.test', 'PROGRESS', DATEADD('HOUR', -7, CURRENT_TIMESTAMP), DATEADD('HOUR', -6, CURRENT_TIMESTAMP), NULL),

(NULL, 8, 'OTHER', 'FAQ 검색 결과가 표시되지 않는 현상 문의',
'FAQ 화면에서 특정 키워드를 검색했는데 관련 항목이 없다고 표시됩니다. 실제로는 목록에 있는 질문이라 검색 조건 확인이 필요해 보입니다.',
FALSE, 'inquiry08@goodee.test', 'COMPLETED', DATEADD('HOUR', -8, CURRENT_TIMESTAMP), DATEADD('HOUR', -7, CURRENT_TIMESTAMP), NULL),

(NULL, 9, 'ORDER', '주문 요청사항 수정 가능 여부 문의',
'주문 시 배송 요청사항에 하차 위치를 잘못 입력했습니다. 아직 출고 전이면 요청사항을 수정할 수 있는지 확인 부탁드립니다.',
TRUE, 'inquiry09@goodee.test', 'REQUESTION', DATEADD('HOUR', -9, CURRENT_TIMESTAMP), DATEADD('HOUR', -8, CURRENT_TIMESTAMP), NULL),

(NULL, 10, 'REFUND', '환불 금액이 주문 금액과 다른 이유 문의',
'환불 예정 금액이 처음 결제한 금액과 다르게 표시됩니다. 배송비나 수수료 차감 여부가 있는지 상세 확인 부탁드립니다.',
TRUE, 'inquiry10@goodee.test', 'CLOSED', DATEADD('HOUR', -10, CURRENT_TIMESTAMP), DATEADD('HOUR', -9, CURRENT_TIMESTAMP), DATEADD('HOUR', -8, CURRENT_TIMESTAMP)),

(NULL, 11, 'ACCOUNT', '사업자 주소 변경 신청 문의',
'사업장 이전으로 사업자 주소를 변경해야 합니다. 변경 신청 시 필요한 서류와 반영까지 걸리는 시간을 안내 부탁드립니다.',
TRUE, 'inquiry11@goodee.test', 'PENDING', DATEADD('HOUR', -11, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 12, 'OTHER', '마이페이지 메뉴가 보이지 않는 현상 문의',
'로그인 후 마이페이지에 접속했는데 일부 메뉴가 보이지 않습니다. 권한 문제인지 화면 오류인지 확인 부탁드립니다.',
FALSE, 'inquiry12@goodee.test', 'PROGRESS', DATEADD('HOUR', -12, CURRENT_TIMESTAMP), DATEADD('HOUR', -11, CURRENT_TIMESTAMP), NULL),

(NULL, 13, 'ORDER', '대량 주문 전 재고 확인 요청',
'동일 상품을 대량으로 주문하려고 합니다. 현재 화면에 표시된 재고가 실제 출고 가능한 수량인지 확인 부탁드립니다.',
TRUE, 'inquiry13@goodee.test', 'COMPLETED', DATEADD('HOUR', -13, CURRENT_TIMESTAMP), DATEADD('HOUR', -12, CURRENT_TIMESTAMP), NULL),

(NULL, 14, 'REFUND', '주문 취소 후 카드 승인취소 지연 문의',
'주문 취소는 완료된 것으로 보이지만 카드사 승인취소 문자가 아직 오지 않았습니다. 결제 취소가 정상 요청되었는지 확인 부탁드립니다.',
TRUE, 'inquiry14@goodee.test', 'REQUESTION', DATEADD('HOUR', -14, CURRENT_TIMESTAMP), DATEADD('HOUR', -13, CURRENT_TIMESTAMP), NULL),

(NULL, 15, 'ACCOUNT', '회원 승인 대기 상태 문의',
'회원 가입 후 승인 대기 상태가 계속 유지되고 있습니다. 입력한 사업자 정보에 보완이 필요한 부분이 있는지 확인 부탁드립니다.',
TRUE, 'inquiry15@goodee.test', 'CLOSED', DATEADD('HOUR', -15, CURRENT_TIMESTAMP), DATEADD('HOUR', -14, CURRENT_TIMESTAMP), DATEADD('HOUR', -13, CURRENT_TIMESTAMP)),

(NULL, 16, 'OTHER', '파일 첨부 업로드 실패 문의',
'1대1 문의 작성 중 첨부파일을 올리면 업로드가 실패합니다. 파일 용량은 크지 않은데 계속 오류가 발생해 확인 요청드립니다.',
FALSE, 'inquiry16@goodee.test', 'PENDING', DATEADD('HOUR', -16, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 17, 'ORDER', '배송 전 주문 취소 가능 여부 문의',
'주문 상태가 결제 완료로 표시되어 있습니다. 아직 배송 준비 전이라면 전체 주문 취소가 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry17@goodee.test', 'PROGRESS', DATEADD('HOUR', -17, CURRENT_TIMESTAMP), DATEADD('HOUR', -16, CURRENT_TIMESTAMP), NULL),

(NULL, 18, 'REFUND', '반품 배송비 부담 기준 문의',
'상품을 반품하려고 하는데 반품 배송비가 구매자 부담인지 판매자 부담인지 확인이 필요합니다. 상품 불량 여부도 함께 검토 부탁드립니다.',
TRUE, 'inquiry18@goodee.test', 'COMPLETED', DATEADD('HOUR', -18, CURRENT_TIMESTAMP), DATEADD('HOUR', -17, CURRENT_TIMESTAMP), NULL),

(NULL, 19, 'ACCOUNT', '부계정 권한 설정 문의',
'회사 내부 직원이 사용할 부계정을 만들고 싶습니다. 주문 조회만 가능한 권한과 상품 등록 권한을 구분할 수 있는지 문의드립니다.',
TRUE, 'inquiry19@goodee.test', 'REQUESTION', DATEADD('HOUR', -19, CURRENT_TIMESTAMP), DATEADD('HOUR', -18, CURRENT_TIMESTAMP), NULL),

(NULL, 20, 'OTHER', '브라우저에서 화면이 깨지는 현상 문의',
'상품 상세 화면의 버튼과 표가 겹쳐 보입니다. 크롬에서는 정상인데 다른 브라우저에서 문제가 발생해 권장 환경을 확인하고 싶습니다.',
FALSE, 'inquiry20@goodee.test', 'CLOSED', DATEADD('HOUR', -20, CURRENT_TIMESTAMP), DATEADD('HOUR', -19, CURRENT_TIMESTAMP), DATEADD('HOUR', -18, CURRENT_TIMESTAMP)),

(NULL, 21, 'ORDER', '주문 상품 옵션 변경 문의',
'주문 완료 후 옵션을 잘못 선택한 것을 확인했습니다. 동일 상품의 다른 옵션으로 변경 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry21@goodee.test', 'PENDING', DATEADD('HOUR', -21, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 22, 'REFUND', '교환 대신 환불로 변경 가능한지 문의',
'처음에는 교환을 요청했지만 일정상 환불로 변경하고 싶습니다. 현재 처리 단계에서 변경 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry22@goodee.test', 'PROGRESS', DATEADD('HOUR', -22, CURRENT_TIMESTAMP), DATEADD('HOUR', -21, CURRENT_TIMESTAMP), NULL),

(NULL, 23, 'ACCOUNT', '휴면 계정 해제 요청',
'오랜 기간 접속하지 않아 계정이 휴면 상태로 전환된 것 같습니다. 다시 사용하려면 어떤 절차가 필요한지 안내 부탁드립니다.',
TRUE, 'inquiry23@goodee.test', 'COMPLETED', DATEADD('HOUR', -23, CURRENT_TIMESTAMP), DATEADD('HOUR', -22, CURRENT_TIMESTAMP), NULL),

(NULL, 24, 'OTHER', '알림 이메일 중복 수신 문의',
'주문 상태 변경 알림 이메일이 동일한 내용으로 여러 번 수신됩니다. 알림 설정 문제인지 시스템 문제인지 확인 부탁드립니다.',
FALSE, 'inquiry24@goodee.test', 'REQUESTION', DATEADD('HOUR', -24, CURRENT_TIMESTAMP), DATEADD('HOUR', -23, CURRENT_TIMESTAMP), NULL),

(NULL, 25, 'ORDER', '묶음배송 가능 여부 문의',
'같은 판매자의 상품을 여러 개 주문하려고 합니다. 배송비 절감을 위해 묶음배송이 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry25@goodee.test', 'CLOSED', DATEADD('HOUR', -25, CURRENT_TIMESTAMP), DATEADD('HOUR', -24, CURRENT_TIMESTAMP), DATEADD('HOUR', -23, CURRENT_TIMESTAMP)),

(NULL, 26, 'REFUND', '파손 상품 환불 접수 문의',
'배송받은 상품 일부가 파손되어 도착했습니다. 수령 당시 사진을 보관하고 있으며 환불 접수 절차를 안내받고 싶습니다.',
TRUE, 'inquiry26@goodee.test', 'PENDING', DATEADD('HOUR', -26, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 27, 'ACCOUNT', '회사명 변경 반영 문의',
'법인명이 변경되어 플랫폼에 등록된 회사명을 수정해야 합니다. 사업자등록증 재제출이 필요한지 확인 부탁드립니다.',
TRUE, 'inquiry27@goodee.test', 'PROGRESS', DATEADD('HOUR', -27, CURRENT_TIMESTAMP), DATEADD('HOUR', -26, CURRENT_TIMESTAMP), NULL),

(NULL, 28, 'OTHER', '공지사항 검색 필터 문의',
'공지사항에서 서비스 태그만 선택했는데 배송 관련 공지도 함께 표시됩니다. 필터 동작이 정상인지 확인 부탁드립니다.',
FALSE, 'inquiry28@goodee.test', 'COMPLETED', DATEADD('HOUR', -28, CURRENT_TIMESTAMP), DATEADD('HOUR', -27, CURRENT_TIMESTAMP), NULL),

(NULL, 29, 'ORDER', '주문서 출력 기능 문의',
'내부 결재용으로 주문서 출력이 필요합니다. 주문 상세 화면에서 출력 가능한 서식이 있는지 문의드립니다.',
TRUE, 'inquiry29@goodee.test', 'REQUESTION', DATEADD('HOUR', -29, CURRENT_TIMESTAMP), DATEADD('HOUR', -28, CURRENT_TIMESTAMP), NULL),

(NULL, 30, 'REFUND', '환불 계좌 등록 오류 문의',
'환불 계좌 정보를 입력하는 과정에서 저장이 되지 않습니다. 은행명과 계좌번호 형식은 맞게 입력했는지 확인 부탁드립니다.',
TRUE, 'inquiry30@goodee.test', 'CLOSED', DATEADD('HOUR', -30, CURRENT_TIMESTAMP), DATEADD('HOUR', -29, CURRENT_TIMESTAMP), DATEADD('HOUR', -28, CURRENT_TIMESTAMP)),

(NULL, 1, 'ACCOUNT', '관리자 권한 요청 문의',
'현재 계정으로 일부 관리자 메뉴에 접근할 수 없습니다. 회사 대표 계정 기준으로 권한을 추가할 수 있는지 확인 부탁드립니다.',
TRUE, 'inquiry31@goodee.test', 'PENDING', DATEADD('HOUR', -31, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 2, 'OTHER', '로그인 후 이전 페이지 이동 오류 문의',
'로그인 후 원래 보던 상품 상세 페이지로 돌아가지 않고 메인 화면으로 이동합니다. 이동 경로가 정상인지 확인 부탁드립니다.',
FALSE, 'inquiry32@goodee.test', 'PROGRESS', DATEADD('HOUR', -32, CURRENT_TIMESTAMP), DATEADD('HOUR', -31, CURRENT_TIMESTAMP), NULL),

(NULL, 3, 'ORDER', '지정일 배송 요청 문의',
'납품 일정이 정해져 있어 특정 날짜에 상품을 받고 싶습니다. 지정일 배송 요청이 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry33@goodee.test', 'COMPLETED', DATEADD('HOUR', -33, CURRENT_TIMESTAMP), DATEADD('HOUR', -32, CURRENT_TIMESTAMP), NULL),

(NULL, 4, 'REFUND', '환불 처리 완료 문자 미수신 문의',
'환불 완료 상태로 표시되지만 별도 문자나 이메일을 받지 못했습니다. 실제 환불이 완료된 상태인지 확인 부탁드립니다.',
TRUE, 'inquiry34@goodee.test', 'REQUESTION', DATEADD('HOUR', -34, CURRENT_TIMESTAMP), DATEADD('HOUR', -33, CURRENT_TIMESTAMP), NULL),

(NULL, 5, 'ACCOUNT', '회원 탈퇴 가능 여부 문의',
'더 이상 서비스를 이용하지 않아 회원 탈퇴를 검토 중입니다. 진행 중인 주문이 있을 때 탈퇴가 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry35@goodee.test', 'CLOSED', DATEADD('HOUR', -35, CURRENT_TIMESTAMP), DATEADD('HOUR', -34, CURRENT_TIMESTAMP), DATEADD('HOUR', -33, CURRENT_TIMESTAMP)),

(NULL, 6, 'OTHER', '모바일 화면 이용 오류 문의',
'모바일에서 고객센터 페이지를 열면 일부 버튼이 화면 밖으로 밀려 보입니다. 모바일 환경 지원 여부를 확인 부탁드립니다.',
FALSE, 'inquiry36@goodee.test', 'PENDING', DATEADD('HOUR', -36, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 7, 'ORDER', '주문 결제 전 견적 조건 확인 문의',
'견적 금액과 주문 화면의 금액이 다르게 표시됩니다. 결제 전에 어떤 금액이 최종 적용되는지 확인 부탁드립니다.',
TRUE, 'inquiry37@goodee.test', 'PROGRESS', DATEADD('HOUR', -37, CURRENT_TIMESTAMP), DATEADD('HOUR', -36, CURRENT_TIMESTAMP), NULL),

(NULL, 8, 'REFUND', '반품 수거 기사 방문 지연 문의',
'반품 접수 후 수거 예정일이 지났지만 기사 방문이 없었습니다. 수거 일정이 다시 잡혔는지 확인 부탁드립니다.',
TRUE, 'inquiry38@goodee.test', 'COMPLETED', DATEADD('HOUR', -38, CURRENT_TIMESTAMP), DATEADD('HOUR', -37, CURRENT_TIMESTAMP), NULL),

(NULL, 9, 'ACCOUNT', '아이디 찾기 결과 확인 문의',
'아이디 찾기를 진행했는데 등록된 이메일로 결과가 오지 않습니다. 가입 정보가 정상 등록되어 있는지 확인 부탁드립니다.',
TRUE, 'inquiry39@goodee.test', 'REQUESTION', DATEADD('HOUR', -39, CURRENT_TIMESTAMP), DATEADD('HOUR', -38, CURRENT_TIMESTAMP), NULL),

(NULL, 10, 'OTHER', '첨부파일 다운로드 권한 문의',
'관리자에게 받은 답변의 첨부파일을 다운로드하려고 하는데 권한이 없다는 메시지가 나옵니다. 접근 권한 확인 부탁드립니다.',
FALSE, 'inquiry40@goodee.test', 'CLOSED', DATEADD('HOUR', -40, CURRENT_TIMESTAMP), DATEADD('HOUR', -39, CURRENT_TIMESTAMP), DATEADD('HOUR', -38, CURRENT_TIMESTAMP)),

(NULL, 11, 'ORDER', '주문 상품 일부 누락 문의',
'배송받은 상품 중 일부 수량이 누락된 것 같습니다. 주문 수량과 실제 수령 수량이 달라 확인 부탁드립니다.',
TRUE, 'inquiry41@goodee.test', 'PENDING', DATEADD('HOUR', -41, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 12, 'REFUND', '취소 요청 철회 가능 여부 문의',
'주문 취소를 요청했지만 다시 구매를 진행하고 싶습니다. 아직 취소 처리가 완료되지 않았다면 철회 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry42@goodee.test', 'PROGRESS', DATEADD('HOUR', -42, CURRENT_TIMESTAMP), DATEADD('HOUR', -41, CURRENT_TIMESTAMP), NULL),

(NULL, 13, 'ACCOUNT', '알림 수신 이메일 추가 문의',
'담당자가 두 명이라 주문 상태 알림을 여러 이메일로 받고 싶습니다. 추가 수신자를 등록할 수 있는지 문의드립니다.',
TRUE, 'inquiry43@goodee.test', 'COMPLETED', DATEADD('HOUR', -43, CURRENT_TIMESTAMP), DATEADD('HOUR', -42, CURRENT_TIMESTAMP), NULL),

(NULL, 14, 'OTHER', '페이지 접속 속도 저하 문의',
'오후 시간대에 상품 목록과 고객센터 페이지 로딩이 느립니다. 일시적인 현상인지 점검이 필요한지 확인 부탁드립니다.',
FALSE, 'inquiry44@goodee.test', 'REQUESTION', DATEADD('HOUR', -44, CURRENT_TIMESTAMP), DATEADD('HOUR', -43, CURRENT_TIMESTAMP), NULL),

(NULL, 15, 'ORDER', '세금계산서 발행 정보 확인 문의',
'주문 완료 후 세금계산서 발행 정보가 맞는지 확인하고 싶습니다. 사업자 정보와 이메일 주소 기준을 안내 부탁드립니다.',
TRUE, 'inquiry45@goodee.test', 'CLOSED', DATEADD('HOUR', -45, CURRENT_TIMESTAMP), DATEADD('HOUR', -44, CURRENT_TIMESTAMP), DATEADD('HOUR', -43, CURRENT_TIMESTAMP)),

(NULL, 16, 'REFUND', '환불 요청 사유 수정 문의',
'환불 요청을 등록했는데 사유를 잘못 선택했습니다. 아직 처리 전이라면 사유를 수정할 수 있는지 확인 부탁드립니다.',
TRUE, 'inquiry46@goodee.test', 'PENDING', DATEADD('HOUR', -46, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 17, 'ACCOUNT', '로그인 실패 횟수 초기화 요청',
'비밀번호를 여러 번 잘못 입력해 로그인이 제한된 것 같습니다. 본인 확인 후 로그인 실패 횟수 초기화가 가능한지 문의드립니다.',
TRUE, 'inquiry47@goodee.test', 'PROGRESS', DATEADD('HOUR', -47, CURRENT_TIMESTAMP), DATEADD('HOUR', -46, CURRENT_TIMESTAMP), NULL),

(NULL, 18, 'OTHER', '고객센터 답변 알림 미표시 문의',
'1대1 문의에 답변이 달린 것 같은데 알림이 표시되지 않았습니다. 알림 설정과 표시 기준 확인 부탁드립니다.',
FALSE, 'inquiry48@goodee.test', 'COMPLETED', DATEADD('HOUR', -48, CURRENT_TIMESTAMP), DATEADD('HOUR', -47, CURRENT_TIMESTAMP), NULL),

(NULL, 19, 'ORDER', '주문 승인 절차 문의',
'회사 내부 승인 후 결제를 진행해야 합니다. 플랫폼에서 주문 승인 절차를 별도로 지원하는지 확인 부탁드립니다.',
TRUE, 'inquiry49@goodee.test', 'REQUESTION', DATEADD('HOUR', -49, CURRENT_TIMESTAMP), DATEADD('HOUR', -48, CURRENT_TIMESTAMP), NULL),

(NULL, 20, 'REFUND', '교환 상품 재출고 일정 문의',
'교환 접수가 완료되었는데 새 상품 출고 예정일이 보이지 않습니다. 재출고 일정 확인 부탁드립니다.',
TRUE, 'inquiry50@goodee.test', 'CLOSED', DATEADD('HOUR', -50, CURRENT_TIMESTAMP), DATEADD('HOUR', -49, CURRENT_TIMESTAMP), DATEADD('HOUR', -48, CURRENT_TIMESTAMP)),

(NULL, 21, 'ACCOUNT', '대표 계정 변경 가능 여부 문의',
'기존 대표 계정을 다른 담당자 계정으로 변경하고 싶습니다. 변경 절차와 필요한 확인 정보를 안내 부탁드립니다.',
TRUE, 'inquiry51@goodee.test', 'PENDING', DATEADD('HOUR', -51, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 22, 'OTHER', '공지 중요 표시 기준 문의',
'공지사항 목록에서 일부 글만 중요 표시되어 있습니다. 중요 공지로 지정되는 기준과 표시 기간을 알고 싶습니다.',
FALSE, 'inquiry52@goodee.test', 'PROGRESS', DATEADD('HOUR', -52, CURRENT_TIMESTAMP), DATEADD('HOUR', -51, CURRENT_TIMESTAMP), NULL),

(NULL, 23, 'ORDER', '장바구니 상품 가격 변동 문의',
'장바구니에 담아둔 상품의 가격이 며칠 사이 변경되었습니다. 주문 시점 기준 가격이 적용되는지 확인 부탁드립니다.',
TRUE, 'inquiry53@goodee.test', 'COMPLETED', DATEADD('HOUR', -53, CURRENT_TIMESTAMP), DATEADD('HOUR', -52, CURRENT_TIMESTAMP), NULL),

(NULL, 24, 'REFUND', '환불 승인 후 입금 계좌 확인 문의',
'환불 승인 안내를 받았는데 입금 계좌가 맞는지 확인하고 싶습니다. 환불 계좌 확인 방법을 안내 부탁드립니다.',
TRUE, 'inquiry54@goodee.test', 'REQUESTION', DATEADD('HOUR', -54, CURRENT_TIMESTAMP), DATEADD('HOUR', -53, CURRENT_TIMESTAMP), NULL),

(NULL, 25, 'ACCOUNT', '담당자 휴대폰 번호 변경 문의',
'주문 및 배송 알림을 받는 담당자 휴대폰 번호가 변경되었습니다. 인증 절차와 변경 가능 메뉴를 안내 부탁드립니다.',
TRUE, 'inquiry55@goodee.test', 'CLOSED', DATEADD('HOUR', -55, CURRENT_TIMESTAMP), DATEADD('HOUR', -54, CURRENT_TIMESTAMP), DATEADD('HOUR', -53, CURRENT_TIMESTAMP)),

(NULL, 26, 'OTHER', '검색어 자동완성 기능 문의',
'상품 검색창에 키워드를 입력하면 자동완성이 뜨지 않습니다. 해당 기능이 제공되는지 또는 설정이 필요한지 문의드립니다.',
FALSE, 'inquiry56@goodee.test', 'PENDING', DATEADD('HOUR', -56, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 27, 'ORDER', '반복 주문 기능 문의',
'매달 같은 상품을 비슷한 수량으로 주문하고 있습니다. 이전 주문을 기반으로 다시 주문하는 기능이 있는지 문의드립니다.',
TRUE, 'inquiry57@goodee.test', 'PROGRESS', DATEADD('HOUR', -57, CURRENT_TIMESTAMP), DATEADD('HOUR', -56, CURRENT_TIMESTAMP), NULL),

(NULL, 28, 'REFUND', '판매자 승인 대기 환불 문의',
'환불 요청 후 판매자 승인 대기 상태가 오래 유지되고 있습니다. 처리 기한이나 고객센터 개입 가능 여부를 확인 부탁드립니다.',
TRUE, 'inquiry58@goodee.test', 'COMPLETED', DATEADD('HOUR', -58, CURRENT_TIMESTAMP), DATEADD('HOUR', -57, CURRENT_TIMESTAMP), NULL),

(NULL, 29, 'ACCOUNT', '계정 잠금 해제 문의',
'보안 사유로 계정이 잠긴 것 같습니다. 본인 확인 후 잠금 해제가 가능한지 절차를 안내 부탁드립니다.',
TRUE, 'inquiry59@goodee.test', 'REQUESTION', DATEADD('HOUR', -59, CURRENT_TIMESTAMP), DATEADD('HOUR', -58, CURRENT_TIMESTAMP), NULL),

(NULL, 30, 'OTHER', '관리자 답변 수정 표시 문의',
'문의 상세에서 답변 옆에 수정됨 표시가 보입니다. 답변 내용이 변경된 이력을 확인할 수 있는지 문의드립니다.',
FALSE, 'inquiry60@goodee.test', 'CLOSED', DATEADD('HOUR', -60, CURRENT_TIMESTAMP), DATEADD('HOUR', -59, CURRENT_TIMESTAMP), DATEADD('HOUR', -58, CURRENT_TIMESTAMP)),

(NULL, 1, 'ORDER', '주문 가능 재고와 실제 재고 차이 문의',
'상품 상세에는 재고가 있다고 표시되지만 주문 단계에서 품절로 표시됩니다. 재고 동기화 상태 확인 부탁드립니다.',
TRUE, 'inquiry61@goodee.test', 'PENDING', DATEADD('HOUR', -61, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 2, 'REFUND', '불량 판정 기준 문의',
'수령한 상품 상태가 정상인지 불량인지 판단이 어렵습니다. 불량 판정 기준과 사진 제출 방법을 안내 부탁드립니다.',
TRUE, 'inquiry62@goodee.test', 'PROGRESS', DATEADD('HOUR', -62, CURRENT_TIMESTAMP), DATEADD('HOUR', -61, CURRENT_TIMESTAMP), NULL),

(NULL, 3, 'ACCOUNT', '이메일 인증 코드 만료 문의',
'회원 정보 변경 중 이메일 인증 코드가 만료되었다고 표시됩니다. 인증 코드를 다시 받을 수 있는지 확인 부탁드립니다.',
TRUE, 'inquiry63@goodee.test', 'COMPLETED', DATEADD('HOUR', -63, CURRENT_TIMESTAMP), DATEADD('HOUR', -62, CURRENT_TIMESTAMP), NULL),

(NULL, 4, 'OTHER', 'FAQ 펼침 상태 오류 문의',
'FAQ 목록에서 질문을 클릭해도 답변이 펼쳐지지 않는 항목이 있습니다. 특정 브라우저에서만 발생하는지 확인 부탁드립니다.',
FALSE, 'inquiry64@goodee.test', 'REQUESTION', DATEADD('HOUR', -64, CURRENT_TIMESTAMP), DATEADD('HOUR', -63, CURRENT_TIMESTAMP), NULL),

(NULL, 5, 'ORDER', '주문 마감 시간 문의',
'당일 출고 가능한 주문 마감 시간이 궁금합니다. 상품별로 마감 시간이 다른지 확인 부탁드립니다.',
TRUE, 'inquiry65@goodee.test', 'CLOSED', DATEADD('HOUR', -65, CURRENT_TIMESTAMP), DATEADD('HOUR', -64, CURRENT_TIMESTAMP), DATEADD('HOUR', -63, CURRENT_TIMESTAMP)),

(NULL, 6, 'REFUND', '반품 불가 상품 환불 가능성 문의',
'상품 상세에는 반품 불가로 표시되어 있지만 수령한 상품이 설명과 다릅니다. 이 경우 환불 접수가 가능한지 확인 부탁드립니다.',
TRUE, 'inquiry66@goodee.test', 'PENDING', DATEADD('HOUR', -66, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 7, 'ACCOUNT', '부서별 계정 분리 문의',
'회사 내 구매팀과 정산팀이 각각 다른 메뉴를 사용해야 합니다. 부서별 계정과 권한을 분리할 수 있는지 문의드립니다.',
TRUE, 'inquiry67@goodee.test', 'PROGRESS', DATEADD('HOUR', -67, CURRENT_TIMESTAMP), DATEADD('HOUR', -66, CURRENT_TIMESTAMP), NULL),

(NULL, 8, 'OTHER', '서비스 이용 로그 확인 문의',
'최근 계정 접속 이력을 확인하고 싶습니다. 보안 점검 목적의 로그인 기록 확인이 가능한지 문의드립니다.',
FALSE, 'inquiry68@goodee.test', 'COMPLETED', DATEADD('HOUR', -68, CURRENT_TIMESTAMP), DATEADD('HOUR', -67, CURRENT_TIMESTAMP), NULL),

(NULL, 9, 'ORDER', '상품별 배송비 합산 문의',
'여러 판매자의 상품을 한 번에 주문하면 배송비가 어떻게 계산되는지 궁금합니다. 판매자별로 배송비가 따로 적용되는지 확인 부탁드립니다.',
TRUE, 'inquiry69@goodee.test', 'REQUESTION', DATEADD('HOUR', -69, CURRENT_TIMESTAMP), DATEADD('HOUR', -68, CURRENT_TIMESTAMP), NULL),

(NULL, 10, 'REFUND', '환불 완료 후 주문 내역 표시 문의',
'환불이 완료된 주문이 주문 내역에 계속 표시됩니다. 정상적인 표시인지, 별도로 숨김 처리할 수 있는지 문의드립니다.',
TRUE, 'inquiry70@goodee.test', 'CLOSED', DATEADD('HOUR', -70, CURRENT_TIMESTAMP), DATEADD('HOUR', -69, CURRENT_TIMESTAMP), DATEADD('HOUR', -68, CURRENT_TIMESTAMP)),

(NULL, 11, 'ACCOUNT', '회원 등급 기준 문의',
'마이페이지에 표시되는 회원 등급이 어떤 기준으로 산정되는지 궁금합니다. 구매 실적이나 판매 실적이 반영되는지 확인 부탁드립니다.',
TRUE, 'inquiry71@goodee.test', 'PENDING', DATEADD('HOUR', -71, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 12, 'OTHER', '고객센터 운영시간 문의',
'고객센터 답변 가능 시간이 궁금합니다. 평일과 공휴일 운영시간이 다른지 확인 부탁드립니다.',
FALSE, 'inquiry72@goodee.test', 'PROGRESS', DATEADD('HOUR', -72, CURRENT_TIMESTAMP), DATEADD('HOUR', -71, CURRENT_TIMESTAMP), NULL),

(NULL, 13, 'ORDER', '주문 완료 후 거래명세서 문의',
'주문 완료 후 내부 보관용 거래명세서가 필요합니다. 다운로드 가능한 메뉴가 있는지 안내 부탁드립니다.',
TRUE, 'inquiry73@goodee.test', 'COMPLETED', DATEADD('HOUR', -73, CURRENT_TIMESTAMP), DATEADD('HOUR', -72, CURRENT_TIMESTAMP), NULL),

(NULL, 14, 'REFUND', '환불 요청 증빙자료 제출 문의',
'상품 상태 문제로 환불을 요청하려고 합니다. 사진 외에 추가로 제출해야 하는 증빙자료가 있는지 문의드립니다.',
TRUE, 'inquiry74@goodee.test', 'REQUESTION', DATEADD('HOUR', -74, CURRENT_TIMESTAMP), DATEADD('HOUR', -73, CURRENT_TIMESTAMP), NULL),

(NULL, 15, 'ACCOUNT', '회원 정보 수정 후 반영 지연 문의',
'마이페이지에서 담당자 정보를 수정했지만 화면에 이전 정보가 계속 표시됩니다. 반영 시간이 필요한지 확인 부탁드립니다.',
TRUE, 'inquiry75@goodee.test', 'CLOSED', DATEADD('HOUR', -75, CURRENT_TIMESTAMP), DATEADD('HOUR', -74, CURRENT_TIMESTAMP), DATEADD('HOUR', -73, CURRENT_TIMESTAMP)),

(NULL, 16, 'OTHER', '다크모드 지원 여부 문의',
'장시간 업무 중 화면 밝기가 부담되어 다크모드 지원 여부를 문의드립니다. 현재 설정 메뉴에서 관련 항목을 찾지 못했습니다.',
FALSE, 'inquiry76@goodee.test', 'PENDING', DATEADD('HOUR', -76, CURRENT_TIMESTAMP), NULL, NULL),

(NULL, 17, 'ORDER', '주문 상태 변경 알림 문의',
'주문 상태가 배송 준비로 바뀌었는데 알림을 받지 못했습니다. 주문 상태 변경 알림 조건을 확인 부탁드립니다.',
TRUE, 'inquiry77@goodee.test', 'PROGRESS', DATEADD('HOUR', -77, CURRENT_TIMESTAMP), DATEADD('HOUR', -76, CURRENT_TIMESTAMP), NULL),

(NULL, 18, 'REFUND', '환불 처리 담당자 확인 문의',
'환불 문의를 남겼는데 담당자가 배정되었는지 궁금합니다. 처리 부서와 예상 답변 일정을 확인 부탁드립니다.',
TRUE, 'inquiry78@goodee.test', 'COMPLETED', DATEADD('HOUR', -78, CURRENT_TIMESTAMP), DATEADD('HOUR', -77, CURRENT_TIMESTAMP), NULL),

(NULL, 19, 'ACCOUNT', '약관 동의 이력 확인 문의',
'회사 내부 감사 자료로 서비스 약관 동의 이력이 필요합니다. 동의 일시와 동의한 약관 버전을 확인할 수 있는지 문의드립니다.',
TRUE, 'inquiry79@goodee.test', 'REQUESTION', DATEADD('HOUR', -79, CURRENT_TIMESTAMP), DATEADD('HOUR', -78, CURRENT_TIMESTAMP), NULL),

(NULL, 20, 'OTHER', '서비스 개선 제안 접수 문의',
'자주 사용하는 상품을 별도로 고정해두는 기능이 있으면 좋겠습니다. 이런 개선 제안은 어디로 접수하면 되는지 문의드립니다.',
FALSE, 'inquiry80@goodee.test', 'CLOSED', DATEADD('HOUR', -80, CURRENT_TIMESTAMP), DATEADD('HOUR', -79, CURRENT_TIMESTAMP), DATEADD('HOUR', -78, CURRENT_TIMESTAMP));
