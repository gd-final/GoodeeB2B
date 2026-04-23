package com.goodee.b2b.category;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "category", indexes = {
        @Index(name = "idx_category_code", columnList = "category_code")
})
@EntityListeners(AuditingEntityListener.class)
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_code", nullable = false, unique = true, length = 20)
    private String categoryCode; // 카테고리 레벨, 카테고리 이름 구분 코드

    @Column(name = "category_name", nullable = false, length = 100)
    private String categoryName; // 프론트에 보여줄 카테고리 이름

    @Column(name = "sort_no", nullable = false)
    @Builder.Default
    private Integer sortNo = 0; // 하위 코드 정렬

    @Column(name = "is_use", nullable = false)
    @Builder.Default
    private Boolean isUse = true; // 카테고리 활성화 여부

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime created;

    @LastModifiedDate
    @Column(nullable = true)
    private LocalDateTime updated;


}
