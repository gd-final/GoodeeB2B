package com.goodee.b2b.settlement.entity;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "settlement")
@Setter
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Member seller;

    @Enumerated(EnumType.STRING)
    @Column(name = "settlement_status", nullable = false)
    @Builder.Default
    private SettlementStatus settlementStatus = SettlementStatus.PENDING;

    @Column(name = "total_sale_amount", nullable = false)
    private int totalSaleAmount;

    @Column(name = "commission_fee", nullable = false)
    @Builder.Default
    private int commissionFee = 0;

    @Column(name = "ad_fee", nullable = false)
    @Builder.Default
    private int adFee = 0;

    @Column(name = "grade_discount", nullable = false)
    @Builder.Default
    private int gradeDiscount = 0;

    @Column(name = "refund_deduction", nullable = false)
    @Builder.Default
    private int refundDeduction = 0;

    @Column(name = "settlement_date", nullable = false)
    private LocalDateTime settlementDate;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "settlement", fetch = FetchType.LAZY)
    @Builder.Default
    private List<SettlementItem> settlementItems = new ArrayList<>();

    // 어드민 조정 금액
    @Column(name = "adjustment_amount", nullable = false)
    @Builder.Default
    private int adjustmentAmount = 0;

    // 조정 사유
    @Column(name = "adjustment_memo", columnDefinition = "TEXT")
    private String adjustmentMemo;

    // 조정 일시
    @Column(name = "adjusted_at")
    private LocalDateTime adjustedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public boolean isAdjusted() {
        return adjustmentAmount != 0;
    }


}