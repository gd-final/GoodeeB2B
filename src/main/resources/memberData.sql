-- member 관련 더미 데이터
-- 전제:
-- 1. src/main/resources/data.sql 이 먼저 실행되어야 함
-- 2. 고정 데이터 ID
--    authority: 1=VIEWER, 2=BUYER, 3=SELLER, 4=FULL_RIGHT, 5=ADMIN
--    buyer_grade: 1=NONE, 2=SILVER, 3=GOLD, 4=VIP
--    seller_grade: 1=NONE, 2=SELLER, 3=BEST_SELLER, 4=POPULAR

INSERT INTO authority (authority_name)
VALUES ('VIEWER'), ('BUYER'), ('SELLER'), ('FULL_RIGHT'), ('ADMIN');

INSERT INTO buyer_grade (grade_name, benefit)
VALUES ('NONE', 0), ('SILVER', 1), ('GOLD', 2), ('VIP', 3);

INSERT INTO seller_grade (grade_name, benefit)
VALUES ('NONE', 0), ('SELLER', 0), ('BEST_SELLER', 2), ('POPULAR', 3);

-- ==========================================
-- [1] 회원(Member) 생성 (ID 1~30)
-- ==========================================
INSERT INTO member (
    name, email, password, miss_match_count,
    biz_no, biz_name, biz_sector, biz_ceo, biz_address, biz_tel,
    manager_name, manager_phone,
    buyer_grade_id, seller_grade_id,
    status, nation, parents_email, verify_code, created, updated
)
VALUES
    -- [부모 계정 1~10] ID 1~10
    ('김하준', 'hajoonkim@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '123-45-67890', '하준무역', '생활용품 도매', '김하준', '서울특별시 강남구 테헤란로 101', '02-111-1001',
     '김하준', '010-1111-1001',
     4, 3,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('박소연', 'soyeonpark@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 1,
     '234-56-78901', '소연유통', '사무용품 도매', '박소연', '서울특별시 서초구 서초대로 202', '02-111-1002',
     '박소연', '010-1111-1002',
     3, 4,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('이도윤', 'doyoonlee@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,

     '345-67' ||
     '-89012', '도윤상사', '식품 유통', '이도윤', '서울특별시 송파구 올림픽로 303', '02-111-1003',
     '이도윤', '010-1111-1003',
     2, 2,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('정민호', 'minhojung@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '456-78-90123', '민호테크', 'IT 기자재', '정민호', '서울특별시 금천구 가산디지털1로 404', '02-111-1004',
     '정민호', '010-1111-1004',
     4, 3,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('최은지', 'eunjichoi@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 2,
     '567-89-01234', '은지컴퍼니', '문구 도매', '최은지', '인천광역시 남동구 남동대로 505', '032-111-1005',
     '최은지', '010-1111-1005',
     2, 2,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('한성우', 'seongwoohan@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '678-90-12345', '성우트레이드', '생활잡화 유통', '한성우', '부산광역시 동래구 충렬대로 606', '051-111-1006',
     '한성우', '010-1111-1006',
     3, 2,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('윤채원', 'chaewonyoon@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '789-01-23456', '채원문구', '문구/오피스', '윤채원', '경기도 성남시 분당구 판교로 707', '031-111-1007',
     '윤채원', '010-1111-1007',
     4, 4,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('강태현', 'taehyunkang@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 1,
     '890-12-34567', '태현상사', '생활잡화 도매', '강태현', '대구광역시 수성구 동대구로 808', '053-111-1008',
     '강태현', '010-1111-1008',
     2, 3,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('서지우', 'jiwooseo@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '901-23-45678', '지우물류', '물류/배송', '서지우', '경기도 화성시 동탄대로 909', '031-111-1009',
     '서지우', '010-1111-1009',
     3, 2,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),
    ('임다은', 'daeunlim@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '012-34-56789', '다은스테이션', '사무기기 유통', '임다은', '광주광역시 서구 상무대로 1001', '062-111-1010',
     '임다은', '010-1111-1010',
     1, 1,
     'ACTIVE', 'kr', NULL, NULL, NOW(), NOW()),

    -- [자식 계정 11~30] ID 11~30 (등급 모두 1, 1로 고정, 부모 이메일 매핑)
    ('김민지', 'minjikim@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '123-45-67890', '하준무역', '생활용품 도매', '김하준', '서울특별시 강남구 테헤란로 101', '02-111-2001',
     '김민지', '010-2222-2001',
     1, 1,
     'ACTIVE', 'kr', 'hajoonkim@goodee.kr', NULL, NOW(), NOW()),
    ('이서현', 'seohyunlee@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 1,
     '123-45-67890', '하준무역', '생활용품 도매', '김하준', '서울특별시 강남구 테헤란로 101', '02-111-2002',
     '이서현', '010-2222-2002',
     1, 1,
     'ACTIVE', 'kr', 'hajoonkim@goodee.kr', NULL, NOW(), NOW()),
    ('박준영', 'junyoungpark@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '234-56-78901', '소연유통', '사무용품 도매', '박소연', '서울특별시 서초구 서초대로 202', '02-111-2003',
     '박준영', '010-2222-2003',
     1, 1,
     'ACTIVE', 'kr', 'soyeonpark@goodee.kr', NULL, NOW(), NOW()),
    ('최유나', 'yunachoi@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '234-56-78901', '소연유통', '사무용품 도매', '박소연', '서울특별시 서초구 서초대로 202', '02-111-2004',
     '최유나', '010-2222-2004',
     1, 1,
     'ACTIVE', 'kr', 'soyeonpark@goodee.kr', NULL, NOW(), NOW()),
    ('정지호', 'jihojung@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 2,
     '345-67-89012', '도윤상사', '식품 유통', '이도윤', '서울특별시 송파구 올림픽로 303', '02-111-2005',
     '정지호', '010-2222-2005',
     1, 1,
     'ACTIVE', 'kr', 'doyoonlee@goodee.kr', NULL, NOW(), NOW()),
    ('한서연', 'seoyeonhan@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '345-67-89012', '도윤상사', '식품 유통', '이도윤', '서울특별시 송파구 올림픽로 303', '02-111-2006',
     '한서연', '010-2222-2006',
     1, 1,
     'ACTIVE', 'kr', 'doyoonlee@goodee.kr', NULL, NOW(), NOW()),
    ('오지후', 'jihoo@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '456-78-90123', '민호테크', 'IT 기자재', '정민호', '서울특별시 금천구 가산디지털1로 404', '02-111-2007',
     '오지후', '010-2222-2007',
     1, 1,
     'ACTIVE', 'kr', 'minhojung@goodee.kr', NULL, NOW(), NOW()),
    ('윤아린', 'arinyoon@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 1,
     '456-78-90123', '민호테크', 'IT 기자재', '정민호', '서울특별시 금천구 가산디지털1로 404', '02-111-2008',
     '윤아린', '010-2222-2008',
     1, 1,
     'ACTIVE', 'kr', 'minhojung@goodee.kr', NULL, NOW(), NOW()),
    ('장도윤', 'doyoonjang@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '567-89-01234', '은지컴퍼니', '문구 도매', '최은지', '인천광역시 남동구 남동대로 505', '032-111-2009',
     '장도윤', '010-2222-2009',
     1, 1,
     'ACTIVE', 'kr', 'eunjichoi@goodee.kr', NULL, NOW(), NOW()),
    ('임하율', 'hayullim@goodee.kr', '$2a$1' ||
                                  '2$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '567-89-01234', '은지컴퍼니', '문구 도매', '최은지', '인천광역시 남동구 남동대로 505', '032-111-2010',
     '임하율', '010-2222-2010',
     1, 1,
     'ACTIVE', 'kr', 'eunjichoi@goodee.kr', NULL, NOW(), NOW()),
    ('서도현', 'dohyunseo@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '678-90-12345', '성우트레이드', '생활잡화 유통', '한성우', '부산광역시 동래구 충렬대로 606', '051-111-2011',
     '서도현', '010-2222-2011',
     1, 1,
     'ACTIVE', 'kr', 'seongwoohan@goodee.kr', NULL, NOW(), NOW()),
    ('신민재', 'minjaeshin@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '678-90-12345', '성우트레이드', '생활잡화 유통', '한성우', '부산광역시 동래구 충렬대로 606', '051-111-2012',
     '신민재', '010-2222-2012',
     1, 1,
     'ACTIVE', 'kr', 'seongwoohan@goodee.kr', NULL, NOW(), NOW()),
    ('조예린', 'yerinjo@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 1,
     '789-01-23456', '채원문구', '문구/오피스', '윤채원', '경기도 성남시 분당구 판교로 707', '031-111-2013',
     '조예린', '010-2222-2013',
     1, 1,
     'ACTIVE', 'kr', 'chaewonyoon@goodee.kr', NULL, NOW(), NOW()),
    ('권하준', 'hajoongwon@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '789-01-23456', '채원문구', '문구/오피스', '윤채원', '경기도 성남시 분당구 판교로 707', '031-111-2014',
     '권하준', '010-2222-2014',
     1, 1,
     'ACTIVE', 'kr', 'chaewonyoon@goodee.kr', NULL, NOW(), NOW()),
    ('홍서윤', 'seoyoonhong@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '890-12-34567', '태현상사', '생활잡화 도매', '강태현', '대구광역시 수성구 동대구로 808', '053-111-2015',
     '홍서윤', '010-2222-2015',
     1, 1,
     'ACTIVE', 'kr', 'taehyunkang@goodee.kr', NULL, NOW(), NOW()),
    ('황지우', 'jiwoohwang@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 2,
     '890-12-34567', '태현상사', '생활잡화 도매', '강태현', '대구광역시 수성구 동대구로 808', '053-111-2016',
     '황지우', '010-2222-2016',
     1, 1,
     'ACTIVE', 'kr', 'taehyunkang@goodee.kr', NULL, NOW(), NOW()),
    ('안시온', 'sionan@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '901-23-45678', '지우물류', '물류/배송', '서지우', '경기도 화성시 동탄대로 909', '031-111-2017',
     '안시온', '010-2222-2017',
     1, 1,
     'ACTIVE', 'kr', 'jiwooseo@goodee.kr', NULL, NOW(), NOW()),
    ('노하린', 'harinno@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '901-23-45678', '지우물류', '물류/배송', '서지우', '경기도 화성시 동탄대로 909', '031-111-2018',
     '노하린', '010-2222-2018',
     1, 1,
     'ACTIVE', 'kr', 'jiwooseo@goodee.kr', NULL, NOW(), NOW()),
    ('송지안', 'jiansong@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 1,
     '012-34-56789', '다은스테이션', '사무기기 유통', '임다은', '광주광역시 서구 상무대로 1001', '062-111-2019',
     '송지안', '010-2222-2019',
     1, 1,
     'ACTIVE', 'kr', 'daeunlim@goodee.kr', NULL, NOW(), NOW()),
    ('문태오', 'taeomoon@goodee.kr', '$2a$12$uYdG4kTQ0p2B6V7q0mJHDeJfQ7GQ0x7mR2e0yYJkP2qkQ4p6f7n3K', 0,
     '012-34-56789', '다은스테이션', '사무기기 유통', '임다은', '광주광역시 서구 상무대로 1001', '062-111-2020',
     '문태오', '010-2222-2020',
     1, 1,
     'ACTIVE', 'kr', 'daeunlim@goodee.kr', NULL, NOW(), NOW());

-- ==========================================
-- [2] 권한 부여 (Member Authority)
-- ==========================================
INSERT INTO member_authority (authority_id, member_id)
VALUES
    -- 부모
    (4, 1), (4, 2),
    (4, 3), (4, 4),
    (4, 5), (4, 6),
    (4, 7), (4, 8),
    (4, 9), (2, 10),
    -- 자식
    -- 부모 1
    (1, 11), (2, 12),
    -- 부모 2
    (2, 13), (3, 14),
    -- 부모 3
    (3, 15), (2, 16),
    -- 부모 4
    (2, 19), (2, 20),
    -- 부모 5
    (4, 17), (2, 18),
    -- 부모 6
    (1, 21), (4, 22),
    -- 부모 7
    (4, 23), (2, 24),
    -- 부모 8
    (2, 25), (2, 26),
    -- 부모 9
    (1, 27), (4, 28),
    -- 부모 10
    (2, 29), (2, 30);

-- ==========================================
-- [3] 계좌번호 등록 (Member Account) - 부모 계정 전용
-- ==========================================
INSERT INTO member_account (
    owner_id, bank_name, bank_code, owner_name, account_number,
    account_primary, parents, parents_email, deleted
)
VALUES
    (1, '국민은행', '004', '김하준', '110-222-333444', true, true, 'hajoonkim@goodee.kr', false),
    (2, '신한은행', '088', '박소연', '522-111-777888', true, true, 'soyeonpark@goodee.kr', false),
    (3, '우리은행', '020', '이도윤', '100-200-300400', true, true, 'doyoonlee@goodee.kr', false),
    (4, '하나은행', '081', '정민호', '410-500-600700', true, true, 'minhojung@goodee.kr', false),
    (5, '기업은행', '003', '최은지', '123-456-789012', true, true, 'eunjichoi@goodee.kr', false),
    (6, '농협은행', '011', '한성우', '501-234-567890', true, true, 'seongwoohan@goodee.kr', false),
    (7, '국민은행', '004', '윤채원', '800-900-100200', true, true, 'chaewonyoon@goodee.kr', false),
    (8, '신한은행', '088', '강태현', '300-400-500600', true, true, 'taehyunkang@goodee.kr', false),
    (9, '하나은행', '081', '서지우', '700-800-900100', true, true, 'jiwooseo@goodee.kr', false),
    (10, '기업은행', '003', '임다은', '900-800-700600', true, true, 'daeunlim@goodee.kr', false);

-- ==========================================
-- [4] 배송지 엔티티 등록 (Member Destination)
-- ==========================================
-- 부모(1~10) 배송지 등록
INSERT INTO member_destination (owner_id, title, zip_code, address, detail, deleted)
VALUES
    ( 1, '본사', '06235', '서울특별시 강남구 테헤란로 101', '12층', false),
    ( 2, '본사', '06620', '서울특별시 서초구 서초대로 202', '지하 1층', false),
    ( 3, '본사', '05510', '서울특별시 송파구 올림픽로 303', '1층', false),
    ( 4, '본사', '08505', '서울특별시 금천구 가산디지털1로 404', '9층', false),
    ( 5, '본사', '14567', '인천광역시 남동구 남동대로 505', 'A동 3층', false),
    ( 6, '본사', '47811', '부산광역시 동래구 충렬대로 606', '7층', false),
    ( 7, '본사', '13590', '경기도 성남시 분당구 판교로 707', '운영팀', false),
    ( 8, '본사', '42123', '대구광역시 수성구 동대구로 808', '본관 2층', false),
    ( 9, '본사', '18456', '경기도 화성시 동탄대로 909', '물류센터 A', false),
    ( 10, '본사', '61999', '광주광역시 서구 상무대로 1001', '사무동 4층', false);

-- 자식(11~30) 배송지 등록 (부모의 배송지를 자신의 레코드로 복사하여 상속)
INSERT INTO member_destination (owner_id, title, zip_code, address, detail, deleted)
SELECT c.id, pd.title, pd.zip_code, pd.address, pd.detail, false
FROM member c
         JOIN member p ON c.parents_email = p.email
         JOIN member_destination pd ON pd.owner_id = p.id
WHERE c.id BETWEEN 11 AND 30;

-- ==========================================
-- [5] 기본 배송지 셋팅 (Destination Setting)
-- ==========================================
-- 부모/자식 관계없이 모두 자신의 최신 기본 배송지를 맵핑
INSERT INTO member_destination_setting (destination_id, owner_id, address_primary)
SELECT id, owner_id, true
FROM member_destination;

-- ==========================================
-- [6] 빡빡한 검증을 통과한 히스토리(Log) 등록
-- ==========================================
INSERT INTO member_history (
    target_id, target_column, before_value, after_value, propose, description, created
)
-- 부모 계정 로그
SELECT m.id, 'member', '-', m.email, 'AUTO_SUCCESSED', '신규 회원가입', NOW()
FROM member m WHERE m.id BETWEEN 1 AND 10
UNION ALL
SELECT d.owner_id, 'destination', '-', CONCAT(d.address, ', ', d.detail), 'AUTO_SUCCESSED', '신규 배송지 등록', NOW()
FROM member_destination d WHERE d.owner_id BETWEEN 1 AND 10
UNION ALL
SELECT d.owner_id, 'destination', '-', 'SetDefault', 'AUTO_SUCCESSED', '기본 배송지 등록', NOW()
FROM member_destination d WHERE d.owner_id BETWEEN 1 AND 10
UNION ALL
SELECT a.owner_id, 'account', 'MASKED', 'MASKED', 'AUTO_SUCCESSED', '계좌번호 변경', NOW()
FROM member_account a WHERE a.owner_id BETWEEN 1 AND 10

-- 자식 계정 로그
UNION ALL
SELECT m.id, 'member', '-', m.email, 'AUTO_SUCCESSED', '자식계정 신규 생성', NOW()
FROM member m WHERE m.id BETWEEN 11 AND 30
UNION ALL
SELECT ma.member_id, 'authority', '-', a.authority_name, 'AUTO_SUCCESSED', '자식계정 신규 생성', NOW()
FROM member_authority ma
         JOIN authority a ON a.id = ma.authority_id
WHERE ma.member_id BETWEEN 11 AND 30
UNION ALL
SELECT d.owner_id, 'destination', '-', CONCAT(d.address, ', ', d.detail), 'AUTO_SUCCESSED', '신규 배송지 등록(부모 -> 자식)', NOW()
FROM member_destination d WHERE d.owner_id BETWEEN 11 AND 30
UNION ALL
SELECT d.owner_id, 'destination', '-', 'SetDefault', 'AUTO_SUCCESSED', '기본 배송지 설정(부모 -> 자식)', NOW()
FROM member_destination d WHERE d.owner_id BETWEEN 11 AND 30;

-- ==========================================
-- [7] 위시리스트 생성 (ID 교정)
-- ==========================================
INSERT INTO wishlist_folder (member_id, folder_name, default_folder, created)
SELECT id, '기본 그룹', true, NOW()
FROM member
WHERE id BETWEEN 1 AND 30;

INSERT INTO wishlist_folder (member_id, folder_name, default_folder, created)
VALUES
    (1, '재구매', false, NOW()),
    (2, '발주대기', false, NOW()),
    (3, '샘플보관', false, NOW()),
    (11, '운영관리', false, NOW()),
    (12, '비교중', false, NOW()),
    (13, '자주구매', false, NOW());