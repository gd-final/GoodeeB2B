package com.goodee.b2b.product.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "product_option")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class ProductOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // {"option_value_ids": [1, 3]}
    @Convert(converter = OptionValueIdsConverter.class)
    @Column(name = "combination", nullable = false, columnDefinition = "JSON")
    private List<Long> optionValueIds;

    @Column(name = "add_price", nullable = false)
    @Builder.Default
    private Integer addPrice = 0;

    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private Boolean isAvailable = true;

    public void disable() { this.isAvailable = false; }
    public void enable()  { this.isAvailable = true;  }
}