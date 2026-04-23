package com.goodee.b2b.search;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.time.LocalDate;
import java.util.List;

public interface SearchLogRepository extends JpaRepository<SearchLog, Long>,SearchLogRepositoryCustom{

    @Query("""
          select new com.goodee.b2b.search.WeeklyPopularSearchDto(
              s.keywordNormalized,
              max(s.displayKeyword),
              sum(s.searchCount),
              sum(s.zeroResultCount)
          )
          from SearchLog s
          where s.searchDate between :startDate and :endDate
          group by s.keywordNormalized
          having sum(s.searchCount) >= 3
             and (sum(s.zeroResultCount) * 1.0 / sum(s.searchCount)) < 0.8
          order by sum(s.searchCount) desc, s.keywordNormalized asc
      """)
    List<WeeklyPopularSearchDto> findWeeklyPopularKeywords(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );
}
