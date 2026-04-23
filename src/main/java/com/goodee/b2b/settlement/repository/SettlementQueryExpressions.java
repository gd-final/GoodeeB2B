package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.settlement.entity.QSettlement;
import com.querydsl.core.types.dsl.NumberExpression;

/**
 * 정산 관련 QueryDSL 표현식을 관리하는 유틸리티 클래스
 * - 반복되는 정산 금액 계산식을 한 곳으로 통합
 * - Repository에서 일관된 계산 로직 사용
 */
public class SettlementQueryExpressions {

    /**
     * 최종 정산 금액 계산 표현식
     * 공식: 매출 - 수수료 - 광고비 + 등급할인 - 환불차감 + 조정금액
     */
    public static NumberExpression<Integer> settlementAmount(QSettlement settlement) {
        return settlement.totalSaleAmount
                .subtract(settlement.commissionFee)
                .subtract(settlement.adFee)
                .add(settlement.gradeDiscount)
                .subtract(settlement.refundDeduction)
                .add(settlement.adjustmentAmount);
    }

    /**
     * 정산 금액 계산 (Long 타입)
     */
    public static NumberExpression<Long> settlementAmountLong(QSettlement settlement) {
        return settlement.totalSaleAmount.longValue()
                .subtract(settlement.commissionFee.longValue())
                .subtract(settlement.adFee.longValue())
                .add(settlement.gradeDiscount.longValue())
                .subtract(settlement.refundDeduction.longValue())
                .add(settlement.adjustmentAmount.longValue());
    }

    /**
     * 순 수익 계산 (정산금액에서 조정금액 제외)
     */
    public static NumberExpression<Integer> netProfit(QSettlement settlement) {
        return settlement.totalSaleAmount
                .subtract(settlement.commissionFee)
                .subtract(settlement.adFee)
                .add(settlement.gradeDiscount)
                .subtract(settlement.refundDeduction);
    }

    /**
     * 총 차감 금액 계산
     */
    public static NumberExpression<Integer> totalDeduction(QSettlement settlement) {
        return settlement.commissionFee
                .add(settlement.adFee)
                .add(settlement.refundDeduction);
    }

    /**
     * 조정 여부 확인 표현식
     */
    public static NumberExpression<Integer> isAdjusted(QSettlement settlement) {
        return settlement.adjustmentAmount.when(0).then(0).otherwise(1);
    }
}