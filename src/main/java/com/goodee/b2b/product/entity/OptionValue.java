package com.goodee.b2b.product.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "option_value")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class OptionValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private OptionGroup optionGroup;

    @Column(name = "option_value", nullable = false, length = 100)
    private String value;

    @Column(name = "add_price", nullable = false)
    @Builder.Default
    private Integer addPrice = 0;

    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private Boolean isAvailable = true;

    @Column(name = "sort_no", nullable = false)
    @Builder.Default
    private Integer sortNo = 0;

    public void disable() { this.isAvailable = false; }
    public void enable()  { this.isAvailable = true;  }
}