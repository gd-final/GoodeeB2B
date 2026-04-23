package com.goodee.b2b.search;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "search_log",
        uniqueConstraints = @UniqueConstraint(columnNames = {"search_date", "keyword_normalized"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class SearchLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 검색 집계일
    @Column(name = "search_date", nullable = false)
    private LocalDate searchDate;

    // 정규화된 검색어 (집계 기준 키)
    @Column(name = "keyword_normalized", length = 50, nullable = false)
    private String keywordNormalized;

    // 화면에 보여줄 검색어
    @Column(name = "display_keyword", length = 50, nullable = false)
    private String displayKeyword;

    // 검색 횟수
    @Column(name = "search_count", nullable = false)
    @Builder.Default
    private Long searchCount = 0L;

    // 결과 없음 횟수
    @Column(name = "zero_result_count", nullable = false)
    @Builder.Default
    private Long zeroResultCount = 0L;

    // 생성일
    @CreatedDate
    @Column(name = "created", updatable = false)
    private LocalDateTime created;
}
