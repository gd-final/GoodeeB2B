package com.goodee.b2b.search;

import java.util.List;

public interface SearchLogRepositoryCustom {
    void bulkInsert(List<SearchLog> logs);
}
