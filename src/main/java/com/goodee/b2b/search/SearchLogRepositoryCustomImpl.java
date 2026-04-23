package com.goodee.b2b.search;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class SearchLogRepositoryCustomImpl implements SearchLogRepositoryCustom {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void bulkInsert(List<SearchLog> logs) {
        jdbcTemplate.batchUpdate("""
        INSERT INTO search_log (search_date, keyword_normalized, display_keyword, search_count, zero_result_count)
        VALUES (?, ?, ?, ?, ?)
        """,
                logs, 1000,
                (ps, log) -> {
                    ps.setObject(1, log.getSearchDate());
                    ps.setString(2, log.getKeywordNormalized());
                    ps.setString(3, log.getDisplayKeyword());
                    ps.setLong(4, log.getSearchCount());
                    ps.setLong(5, log.getZeroResultCount());
                }
        );
    }
}