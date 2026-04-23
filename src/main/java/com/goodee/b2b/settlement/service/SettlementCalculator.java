package com.goodee.b2b.settlement.service;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * 정산 계산 전용 클래스
 * - 흩어져 있던 정산 금액 계산 로직을 한 곳으로 통합
 * - 테스트 가능한 순수 함수들로 구성
 */
@Slf4j
public class SettlementCalculator {

    // 광고비 상수들
    private static final int AD_FEE_LEVEL_1 = 3_000;
    private static final int AD_FEE_LEVEL_2 = 8_000;
    private static final int AD_FEE_IS_AD = 5_000;

    // 수수료율 (10%)
    private static final double COMMISSION_RATE = 0.10;

    /**
     * 정산 금액 계산을 위한 입력 데이터
     */
    @Getter
    @Builder
    public static class SettlementInput {
        private final int totalSaleAmount;      // 총 매출액
        private final int commissionFee;        // 수수료
        private final int adFee;                // 광고비
        private final int gradeDiscount;        // 등급 할인
        private final int refundDeduction;      // 환불 차감
        private final int adjustmentAmount;     // 관리자 조정 금액
    }

    /**
     * 정산 금액 계산 결과
     */
    @Getter
    @Builder
    public static class SettlementResult {
        private final int totalSaleAmount;
        private final int commissionFee;
        private final int adFee;
        private final int gradeDiscount;
        private final int refundDeduction;
        private final int adjustmentAmount;
        private final int finalSettlementAmount;  // 최종 정산 금액

        public boolean isAdjusted() {
            return adjustmentAmount != 0;
        }
    }

    /**
     * 최종 정산 금액 계산
     * 공식: 총매출 - 수수료 - 광고비 + 등급할인 - 환불차감 + 관리자조정
     */
    public static int calculateFinalAmount(SettlementInput input) {
        int result = input.getTotalSaleAmount()
                - input.getCommissionFee()
                - input.getAdFee()
                + input.getGradeDiscount()
                - input.getRefundDeduction()
                + input.getAdjustmentAmount();

        log.debug("정산금액 계산: {}(매출) - {}(수수료) - {}(광고비) + {}(등급할인) - {}(환불차감) + {}(조정) = {}",
                input.getTotalSaleAmount(), input.getCommissionFee(), input.getAdFee(),
                input.getGradeDiscount(), input.getRefundDeduction(), input.getAdjustmentAmount(), result);

        return result;
    }

    /**
     * SettlementInput으로부터 완전한 계산 결과 생성
     */
    public static SettlementResult calculate(SettlementInput input) {
        int finalAmount = calculateFinalAmount(input);

        return SettlementResult.builder()
                .totalSaleAmount(input.getTotalSaleAmount())
                .commissionFee(input.getCommissionFee())
                .adFee(input.getAdFee())
                .gradeDiscount(input.getGradeDiscount())
                .refundDeduction(input.getRefundDeduction())
                .adjustmentAmount(input.getAdjustmentAmount())
                .finalSettlementAmount(finalAmount)
                .build();
    }

    /**
     * 수수료 계산 (매출의 10%)
     */
    public static int calculateCommissionFee(int totalSaleAmount) {
        return (int) Math.floor(totalSaleAmount * COMMISSION_RATE);
    }

    /**
     * 등급 할인 계산 (매출 * 혜택율)
     */
    public static int calculateGradeDiscount(int totalSaleAmount, int benefitRate) {
        if (benefitRate <= 0) return 0;
        return (int) Math.ceil(totalSaleAmount * benefitRate / 100.0);
    }

    /**
     * 상품별 광고비 계산
     */
    public static int calculateAdFee(int productLevel, boolean isAd) {
        int adFee = 0;

        if (productLevel == 1) {
            adFee += AD_FEE_LEVEL_1;
        } else if (productLevel == 2) {
            adFee += AD_FEE_LEVEL_2;
        }

        if (isAd) {
            adFee += AD_FEE_IS_AD;
        }

        return adFee;
    }

    /**
     * Settlement Entity로부터 SettlementInput 생성 (편의 메서드)
     */
    public static SettlementInput fromEntity(com.goodee.b2b.settlement.entity.Settlement settlement) {
        return SettlementInput.builder()
                .totalSaleAmount(settlement.getTotalSaleAmount())
                .commissionFee(settlement.getCommissionFee())
                .adFee(settlement.getAdFee())
                .gradeDiscount(settlement.getGradeDiscount())
                .refundDeduction(settlement.getRefundDeduction())
                .adjustmentAmount(settlement.getAdjustmentAmount())
                .build();
    }
}