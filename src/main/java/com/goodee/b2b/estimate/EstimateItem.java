package com.goodee.b2b.estimate;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "estimate_item")
public class EstimateItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "estimate_id")
    private Long estimateId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_display_name", length = 255)
    private String productDisplayName;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "product_total_price", nullable = false)
    private Integer productTotalPrice;

    @Column(name = "option_add_price", nullable = false)
    private Integer optionAddPrice;

    @Column(name = "option_total_price", nullable = false)
    private Integer optionTotalPrice;

    @Column(name = "snapshot_option", columnDefinition = "JSON")
    private String snapshotOption;

    @Column(name = "snapshot_op_value_ids", columnDefinition = "JSON")
    private String snapshotOpValueIds;

    @Column(name = "multidelivery_option_enabled", nullable = false)
    private boolean multideliveryOptionEnabled;
}