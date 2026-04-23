package com.goodee.b2b.estimate.history;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "estimate_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EstimateHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long historyId;

    @Column(name = "estimate_id", nullable = false)
    private Long estimateId;

    @Column(name = "action_type", nullable = false, length = 30)
    private String actionType;

    @Column(name = "actor_role", nullable = false, length = 20)
    private String actorRole;

    @Column(name = "actor_id", nullable = false)
    private Long actorId;

    @Column(name = "estimate_status", nullable = false, length = 30)
    private String estimateStatus;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_img", length = 500)
    private String productImg;

    @Column(name = "unit_price", nullable = false)
    private Integer unitPrice;

    @Column(name = "sale_unit_price")
    private Integer saleUnitPrice;

    @Column(name = "sale_percent", nullable = false)
    private Integer salePercent;

    @Column(name = "sale_price", nullable = false)
    private Integer salePrice;

    @Column(name = "supply_price", nullable = false)
    private Integer supplyPrice;

    @Column(name = "vat", nullable = false)
    private Integer vat;

    @Column(name = "total_price", nullable = false)
    private Integer totalPrice;

    @Column(name = "total_quantity", nullable = false)
    private Integer totalQuantity;

    @Column(name = "company_name")
    private String companyName;

    @Column(name = "manager_name")
    private String managerName;

    @Column(name = "email")
    private String email;

    @Column(name = "phone")
    private String phone;

    @Column(name = "request_note", columnDefinition = "TEXT")
    private String requestNote;

    @Column(name = "seller_note", columnDefinition = "TEXT")
    private String sellerNote;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "schedule_at")
    private LocalDateTime scheduleAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}

