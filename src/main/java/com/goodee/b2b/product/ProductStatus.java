package com.goodee.b2b.product;

public enum ProductStatus {
    PENDING,         // 대기
    SALE,            // 판매중
    REJECTED,        // 반려
    SUSPENDED,       // 판매지 상품 중지
    FORCE_SUSPENDED, // 관리자 상품 중지
    DELETED          // 삭제
}
