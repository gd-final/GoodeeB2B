package com.goodee.b2b.member;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class DecideSellerAuth {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "applier_id")
    // 신청인
    private Member applier;

    // 판매 희망 카테고리
    private String saleCategory;

    // 결정 여부
    private boolean decided;

    @ManyToOne
    @JoinColumn(name = "decider_id")
    // 심사 계정(관리자)
    private Member decider;

    // 승인 여부
    private boolean approved;

    // 거절 사유
    @Column(columnDefinition = "TEXT")
    private String reason;

    @CreatedDate
    @Column(updatable = false)
    // 신청 일자
    private LocalDateTime createdAt;

    @LastModifiedDate
    // 수정 일자(결정 일자, 거절 일자 등)
    private LocalDateTime updatedAt;

}
