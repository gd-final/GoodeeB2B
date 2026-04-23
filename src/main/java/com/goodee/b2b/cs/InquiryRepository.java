package com.goodee.b2b.cs;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InquiryRepository extends JpaRepository<Inquiry, Long>, InquiryRepositoryCustom {

    List<Inquiry> findByInquiryStatusEnumIn(List<InquiryStatusEnum> statuses);
}
