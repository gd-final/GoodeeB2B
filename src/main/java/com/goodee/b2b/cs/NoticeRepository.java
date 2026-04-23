package com.goodee.b2b.cs;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NoticeRepository extends JpaRepository<Notice, Long>, NoticeRepositoryCustom {

    // 이전글
    Optional<Notice> findFirstByNoticeIdLessThanAndIsDeletedFalseOrderByNoticeIdDesc(Long id);

    // 다음글
    Optional<Notice> findFirstByNoticeIdGreaterThanAndIsDeletedFalseOrderByNoticeIdAsc(Long id);

//    jpa방식
//    // 전체 공지사항 조회
//    Page<Notice> findByIsDeletedFalseOrderByIsImportantDescNoticeIdDesc(Pageable pageable);
//    // 태그별 공지사항 조회
//    Page<Notice> findByTagAndIsDeletedFalseOrderByIsImportantDescNoticeIdDesc(NoticeTagEnum tag, Pageable pageable);


}
