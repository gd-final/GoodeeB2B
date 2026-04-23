-- total settlement_dispute dummy data (entity: settlement_dispute)
-- Prerequisites: total_settlement.sql must be inserted first.
-- Only resolved disputes (APPLIED or REJECTED) are generated.

-- ==========================================
-- Settlement Dispute — 6건
-- ==========================================
INSERT INTO settlement_dispute (
    settlement_id, seller_id, dispute_reason, dispute_status, admin_memo,
    applied_settlement_id, orderment_id, created_at, resolved_at
) VALUES
      (7, 3, '매출 누락 반영 요청', 'APPLIED', '확인 결과 누락된 매출이 확인되어 다음 정산에 반영 처리함.', 1, NULL, TIMESTAMP '2026-03-02 10:00:00', TIMESTAMP '2026-03-05 14:00:00'),
      (8, 4, '광고비 과다 책정 의혹', 'REJECTED', '광고 집행 내역 확인 결과 정상 책정됨. 관련 로그 첨부하여 회신.', NULL, NULL, TIMESTAMP '2026-03-02 11:00:00', TIMESTAMP '2026-03-04 16:00:00'),
      (9, 15, '환불 차감 금액 오류', 'APPLIED', '환불 1건의 차감 금액이 중복 적용된 것으로 확인. 다음 정산에 환급 반영.', 5, NULL, TIMESTAMP '2026-03-03 09:00:00', TIMESTAMP '2026-03-06 15:00:00'),
      (1, 3, '수수료율 적용 오류', 'REJECTED', '계약서 기준 10% 수수료율 정상 적용됨. 관련 조항 안내 회신.', NULL, NULL, TIMESTAMP '2026-03-28 10:00:00', TIMESTAMP '2026-03-30 11:00:00'),
      (3, 4, '광고 노출 데이터 오류', 'APPLIED', '광고 집행 리포트 재검토 결과 일부 광고비 과다 청구 확인. 다음 정산에 환급 반영.', 4, NULL, TIMESTAMP '2026-03-28 15:00:00', TIMESTAMP '2026-03-31 11:00:00'),
      (5, 15, '등급 할인 미반영', 'APPLIED', '승격된 판매자 등급이 전월 정산에 미반영되어 혜택분 추가 반영.', 6, NULL, TIMESTAMP '2026-03-29 14:00:00', TIMESTAMP '2026-03-31 10:00:00');