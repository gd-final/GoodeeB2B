-- total settlement dummy data (entity: settlement)
-- Prerequisites: memberData.sql, total_orderment.sql, total_delivery.sql, total_refund.sql

-- ==========================================
-- Settlement — 9건
-- ==========================================
INSERT INTO settlement (
    seller_id, settlement_status, total_sale_amount, commission_fee, ad_fee,
    grade_discount, refund_deduction, settlement_date, paid_at, created_at,
    adjustment_amount, adjustment_memo, adjusted_at
) VALUES
      (3, 'PROCESSING', 557040, 55704, 3000, 0, 557040, TIMESTAMP '2026-03-31 00:00:00', NULL, TIMESTAMP '2026-03-28 22:00:00', 185000, '[이의신청 #1 승인 반영: +185,000원] ', TIMESTAMP '2026-03-05 14:00:00'),
      (3, 'PENDING', 25937912, 2593791, 26000, 0, 1870176, TIMESTAMP '2026-04-30 00:00:00', NULL, TIMESTAMP '2026-04-01 22:00:00', 0, NULL, NULL),
      (4, 'PROCESSING', 4250400, 425040, 5000, 85008, 4250400, TIMESTAMP '2026-03-31 00:00:00', NULL, TIMESTAMP '2026-03-30 06:00:00', 0, NULL, NULL),
      (4, 'PENDING', 39770027, 3977002, 40000, 795401, 0, TIMESTAMP '2026-04-30 00:00:00', NULL, TIMESTAMP '2026-04-02 06:00:00', 42504, '[이의신청 #5 승인 반영: +42,504원] ', TIMESTAMP '2026-03-31 11:00:00'),
      (15, 'PROCESSING', 801900, 80190, 0, 0, 801900, TIMESTAMP '2026-03-31 00:00:00', NULL, TIMESTAMP '2026-03-31 14:00:00', 257000, '[이의신청 #3 승인 반영: +257,000원] ', TIMESTAMP '2026-03-06 15:00:00'),
      (15, 'PENDING', 41999100, 4199910, 31000, 0, 0, TIMESTAMP '2026-04-30 00:00:00', NULL, TIMESTAMP '2026-04-02 14:00:00', 8019, '[이의신청 #6 승인 반영: +8,019원] ', TIMESTAMP '2026-03-31 10:00:00'),
      (3, 'COMPLETED', 18500000, 1850000, 18000, 0, 1200000, TIMESTAMP '2026-02-28 00:00:00', TIMESTAMP '2026-03-10 10:00:00', TIMESTAMP '2026-02-01 09:00:00', 0, NULL, NULL),
      (4, 'COMPLETED', 32400000, 3240000, 24000, 648000, 2850000, TIMESTAMP '2026-02-28 00:00:00', TIMESTAMP '2026-03-10 10:00:00', TIMESTAMP '2026-02-01 09:00:00', 0, NULL, NULL),
      (15, 'COMPLETED', 25700000, 2570000, 14000, 0, 0, TIMESTAMP '2026-02-28 00:00:00', TIMESTAMP '2026-03-10 10:00:00', TIMESTAMP '2026-02-01 09:00:00', 0, NULL, NULL);