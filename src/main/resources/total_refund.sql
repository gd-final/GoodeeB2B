-- total refund dummy data (entity: refund)
-- Prerequisites: total_delivery.sql, total_delivery_item.sql must be inserted first.

-- ==========================================
-- [4] Refund (반품) — 33건
-- ==========================================
INSERT INTO refund (
    orderment_id, delivery_id, delivery_item_id, delivery_type,
    tracking_number, carrier, refund_status, reason, reject_reason,
    refund_amount, refund_quantity, created, updated
) VALUES
    (51, 76, 76, 'SELF', NULL, NULL, 'REQUESTED', '상품 파손', NULL, NULL, 60, TIMESTAMP '2026-03-30 22:00:00', TIMESTAMP '2026-03-30 22:00:00'),
    (52, 78, 78, 'SELF', 'RT0005201', '우체국택배', 'COLLECTING', '사이즈 상이', NULL, NULL, 60, TIMESTAMP '2026-03-31 06:00:00', TIMESTAMP '2026-04-01 06:00:00'),
    (53, 79, 79, 'SELF', 'RT0005301', '우체국택배', 'REVIEWING', '단순 변심', NULL, NULL, 18, TIMESTAMP '2026-03-31 14:00:00', TIMESTAMP '2026-04-02 14:00:00'),
    (54, 81, 81, 'SELF', 'RT0005401', '우체국택배', 'APPROVED', '상세페이지와 상이', NULL, 557040, 120, TIMESTAMP '2026-03-31 22:00:00', TIMESTAMP '2026-04-03 22:00:00'),
    (55, 82, 82, 'SELF', NULL, NULL, 'REQUESTED', '수량 부족', NULL, NULL, 30, TIMESTAMP '2026-04-01 06:00:00', TIMESTAMP '2026-04-01 06:00:00'),
    (56, 84, 84, 'SELF', 'RT0005601', '우체국택배', 'COLLECTING', '상품 불량', NULL, NULL, 180, TIMESTAMP '2026-04-01 14:00:00', TIMESTAMP '2026-04-02 14:00:00'),
    (57, 85, 85, 'SELF', 'RT0005701', '우체국택배', 'REVIEWING', '오배송', NULL, NULL, 42, TIMESTAMP '2026-04-01 22:00:00', TIMESTAMP '2026-04-03 22:00:00'),
    (58, 87, 87, 'SELF', 'RT0005801', '우체국택배', 'APPROVED', '상품 파손', NULL, 4250400, 240, TIMESTAMP '2026-04-02 06:00:00', TIMESTAMP '2026-04-05 06:00:00'),
    (59, 88, 88, 'SELF', NULL, NULL, 'REQUESTED', '사이즈 상이', NULL, NULL, 54, TIMESTAMP '2026-04-02 14:00:00', TIMESTAMP '2026-04-02 14:00:00'),
    (60, 90, 90, 'SELF', 'RT0006001', '우체국택배', 'COLLECTING', '단순 변심', NULL, NULL, 300, TIMESTAMP '2026-04-02 22:00:00', TIMESTAMP '2026-04-03 22:00:00'),
    (61, 91, 91, 'SELF', 'RT0006101', '우체국택배', 'REVIEWING', '상세페이지와 상이', NULL, NULL, 12, TIMESTAMP '2026-04-03 06:00:00', TIMESTAMP '2026-04-05 06:00:00'),
    (62, 93, 93, 'SELF', 'RT0006201', '우체국택배', 'APPROVED', '수량 부족', NULL, 801900, 90, TIMESTAMP '2026-04-03 14:00:00', TIMESTAMP '2026-04-06 14:00:00'),
    (63, 94, 94, 'SELF', NULL, NULL, 'REQUESTED', '상품 불량', NULL, NULL, 24, TIMESTAMP '2026-04-03 22:00:00', TIMESTAMP '2026-04-03 22:00:00'),
    (64, 96, 96, 'SELF', 'RT0006401', '우체국택배', 'COLLECTING', '오배송', NULL, NULL, 150, TIMESTAMP '2026-04-04 06:00:00', TIMESTAMP '2026-04-05 06:00:00'),
    (65, 97, 97, 'SELF', 'RT0006501', '우체국택배', 'REVIEWING', '상품 파손', NULL, NULL, 36, TIMESTAMP '2026-04-04 14:00:00', TIMESTAMP '2026-04-06 14:00:00'),
    (66, 99, 99, 'SELF', 'RT0006601', '우체국택배', 'APPROVED', '사이즈 상이', NULL, 1870176, 210, TIMESTAMP '2026-04-04 22:00:00', TIMESTAMP '2026-04-07 22:00:00'),
    (67, 100, 100, 'SELF', 'RT0006701', '우체국택배', 'DISPOSED', '단순 변심', '상품 훼손 상태로 반송', NULL, 36, TIMESTAMP '2026-04-05 06:00:00', TIMESTAMP '2026-04-07 06:00:00'),
    (68, 102, 102, 'SELF', 'RT0006801', '우체국택배', 'REJECTED', '상세페이지와 상이', '회수된 상품에서 사용 흔적 발견', NULL, 67, TIMESTAMP '2026-04-05 14:00:00', TIMESTAMP '2026-04-07 14:00:00'),
    (69, 103, 103, 'SELF', 'RT0006901', '우체국택배', 'RE_DELIVERING', '수량 부족', '반품 불가 상품(맞춤제작)', NULL, 45, TIMESTAMP '2026-04-05 22:00:00', TIMESTAMP '2026-04-07 22:00:00'),
    (70, 105, 105, 'SELF', 'RT0007001', '우체국택배', 'DISPOSED', '상품 불량', '반품 요청 기한 경과', NULL, 15, TIMESTAMP '2026-04-06 06:00:00', TIMESTAMP '2026-04-08 06:00:00'),
    (71, 106, 106, 'SELF', 'RT0007101', '우체국택배', 'REJECTED', '오배송', '상품 훼손 상태로 반송', NULL, 13, TIMESTAMP '2026-04-06 14:00:00', TIMESTAMP '2026-04-08 14:00:00'),
    (72, 108, 108, 'SELF', 'RT0007201', '우체국택배', 'RE_DELIVERING', '상품 파손', '회수된 상품에서 사용 흔적 발견', NULL, 30, TIMESTAMP '2026-04-06 22:00:00', TIMESTAMP '2026-04-08 22:00:00'),
    (73, 109, 109, 'SELF', 'RT0007301', '우체국택배', 'DISPOSED', '사이즈 상이', '반품 불가 상품(맞춤제작)', NULL, 22, TIMESTAMP '2026-04-07 06:00:00', TIMESTAMP '2026-04-09 06:00:00'),
    (74, 111, 111, 'SELF', 'RT0007401', '우체국택배', 'REJECTED', '단순 변심', '반품 요청 기한 경과', NULL, 45, TIMESTAMP '2026-04-07 14:00:00', TIMESTAMP '2026-04-09 14:00:00'),
    (75, 112, 112, 'SELF', 'RT0007501', '우체국택배', 'RE_DELIVERING', '상세페이지와 상이', '상품 훼손 상태로 반송', NULL, 31, TIMESTAMP '2026-04-07 22:00:00', TIMESTAMP '2026-04-09 22:00:00'),
    (76, 114, 114, 'SELF', 'RT0007601', '우체국택배', 'DISPOSED', '수량 부족', '회수된 상품에서 사용 흔적 발견', NULL, 60, TIMESTAMP '2026-04-08 06:00:00', TIMESTAMP '2026-04-10 06:00:00'),
    (77, 115, 115, 'SELF', 'RT0007701', '우체국택배', 'REJECTED', '상품 불량', '반품 불가 상품(맞춤제작)', NULL, 40, TIMESTAMP '2026-04-08 14:00:00', TIMESTAMP '2026-04-10 14:00:00'),
    (78, 117, 117, 'SELF', 'RT0007801', '우체국택배', 'RE_DELIVERING', '오배송', '반품 요청 기한 경과', NULL, 75, TIMESTAMP '2026-04-08 22:00:00', TIMESTAMP '2026-04-10 22:00:00'),
    (79, 118, 118, 'SELF', 'RT0007901', '우체국택배', 'DISPOSED', '상품 파손', '상품 훼손 상태로 반송', NULL, 9, TIMESTAMP '2026-04-09 06:00:00', TIMESTAMP '2026-04-11 06:00:00'),
    (80, 120, 120, 'SELF', 'RT0008001', '우체국택배', 'REJECTED', '사이즈 상이', '회수된 상품에서 사용 흔적 발견', NULL, 22, TIMESTAMP '2026-04-09 14:00:00', TIMESTAMP '2026-04-11 14:00:00'),
    (81, 121, 121, 'SELF', 'RT0008101', '우체국택배', 'RE_DELIVERING', '단순 변심', '반품 불가 상품(맞춤제작)', NULL, 18, TIMESTAMP '2026-04-09 22:00:00', TIMESTAMP '2026-04-11 22:00:00'),
    (82, 123, 123, 'SELF', 'RT0008201', '우체국택배', 'DISPOSED', '상세페이지와 상이', '반품 요청 기한 경과', NULL, 37, TIMESTAMP '2026-04-10 06:00:00', TIMESTAMP '2026-04-12 06:00:00'),
    (83, 124, 124, 'SELF', 'RT0008301', '우체국택배', 'REJECTED', '수량 부족', '상품 훼손 상태로 반송', NULL, 27, TIMESTAMP '2026-04-10 14:00:00', TIMESTAMP '2026-04-12 14:00:00');
