package com.goodee.b2b.estimate;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "estimate")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Estimate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long estimateId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buyer_id", nullable = false)
    private Member buyer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Member seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_display_name", nullable = false, length = 255)
    private String productDisplayName;

    @Column(nullable = false, length = 5)
    private String nation;

    @Column(name = "product_img")
    private String productImg;

    @Column(name = "unit_price", nullable = false)
    private Integer unitPrice;

    @Column(name = "supply_price", nullable = false)
    private Integer supplyPrice;

    @Column(name = "vat", nullable = false)
    private Integer vat;

    @Column(name = "total_price", nullable = false)
    private Integer totalPrice;

    @Column(name = "final_total_price", nullable = false)
    private Integer finalTotalPrice;

    @Column(name = "sale_percent", nullable = false)
    private Integer salePercent;

    @Column(name = "sale_unit_price")
    private Integer saleUnitPrice;

    @Column(name = "sale_price", nullable = false)
    private Integer salePrice;

    @Column(name = "seller_sale_price", columnDefinition = "integer default 0")
    private Integer sellerSalePrice;

    @Column(name = "total_quantity", nullable = false)
    private Integer totalQuantity;

    @Column(name = "company_name", nullable = false, length = 255)
    private String companyName;

    @Column(name = "manager_name", nullable = false, length = 100)
    private String managerName;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "request_note", columnDefinition = "TEXT")
    private String requestNote;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "seller_note", columnDefinition = "TEXT")
    private String sellerNote;

    @Enumerated(EnumType.STRING)
    @Column(name = "estimate_status", nullable = false)
    private EstimateStatus estimateStatus;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "seller_responded_at")
    private LocalDateTime sellerRespondedAt;

    @Column(name = "buyer_confirmed_at")
    private LocalDateTime buyerConfirmedAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "schedule_at")
    private LocalDateTime scheduleAt;
}