package com.goodee.b2b.product.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "product_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "target_column", nullable = false, length = 100)
    private String targetColumn;

    @Column(name = "value_before", columnDefinition = "TEXT")
    private String valueBefore;

    @Column(name = "value_after", nullable = false, columnDefinition = "TEXT")
    private String valueAfter;

    @Column(name = "changed_by", nullable = false, length = 20)
    private String changedBy;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime created;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updated;
}