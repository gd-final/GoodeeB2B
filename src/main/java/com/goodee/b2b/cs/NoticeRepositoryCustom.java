package com.goodee.b2b.cs;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


public interface NoticeRepositoryCustom {
    // 공지사항 리스트(태그별 구분), 검색기능 추가
    Page<NoticeListDto> findNotice(String tag, String searchType, String keyword, Pageable pageable);


}
