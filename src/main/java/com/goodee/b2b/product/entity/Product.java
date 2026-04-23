package com.goodee.b2b.product.entity;

import com.goodee.b2b.category.Category;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.product.ProductStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "product")
@EntityListeners(AuditingEntityListener.class)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 정규화 상품 이름
    @Column(nullable = false, length = 255)
    private String name;

//    // 화면용 상품 이름
    @Column(nullable = false, length = 255)
    private String displayName;

    @Column(nullable = false)
    private Integer price; // 정가


    @Enumerated(EnumType.STRING)
    @Column(name = "product_status", nullable = false, length = 30)
    @Builder.Default
    private ProductStatus productStatus = ProductStatus.PENDING;

    @Column(name = "reject_reason", columnDefinition = "TEXT")
    private String rejectReason;

    @Column(nullable = false)
    @Builder.Default
    private Integer level = 0; // 광고 등급

    @Column(name = "is_ad", nullable = false)
    @Builder.Default
    private Boolean isAd = false; // 광고 활성화

    @Column(name = "is_option", nullable = false)
    @Builder.Default
    private Boolean isOption = false; // 옵션 사용 여부

    @Column(name = "is_deleted", nullable = false)
    @Builder.Default
    private Boolean isDeleted = false; // 삭제 여부


    @Column(length = 255)
    private String tag;

    @Column
    private String mainImg;

    @Column(name = "quantity_price_tier", nullable = false, columnDefinition = "JSON")
    private String quantityPriceTier; // 수량별 단가 (JSON)

    @Column(nullable = false, length = 5)
    @Builder.Default
    private String nation = "KR";

    @Column(name = "view_count", nullable = false)
    @Builder.Default
    private Integer viewCount = 0;

    // 최소 주문 수량
    @Column(nullable = false)
    @Builder.Default
    private Integer moq = 1;

    // 총 판매 수량
    @Column(name = "sales_count", nullable = false)
    @Builder.Default
    private Long salesCount = 0L;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime created;

    @Column(nullable = false)
    @UpdateTimestamp
    private LocalDateTime updated;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;






}
