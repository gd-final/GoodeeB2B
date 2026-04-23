package com.goodee.b2b.cs;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InquiryAnswerRepository extends JpaRepository<InquiryAnswer, Long> {
    List<InquiryAnswer> findByInquiryIdAndIsDeletedFalseOrderByCreatedAtAsc(Long inquiryId);
}
