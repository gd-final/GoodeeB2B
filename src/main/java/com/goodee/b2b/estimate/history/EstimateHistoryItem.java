package com.goodee.b2b.estimate.history;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "estimate_history_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EstimateHistoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long historyItemId;

    @Column(name = "history_id", nullable = false)
    private Long historyId;

    @Column(name = "estimate_id", nullable = false)
    private Long estimateId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "product_display_name")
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

