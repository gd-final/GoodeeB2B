// 상품 비즈니스 예외 (유효성 검증 실패 등)
package com.goodee.b2b.utils.exception.exs;

import com.goodee.b2b.utils.exception.BusinessException;

public class ProductException extends BusinessException {
    public ProductException(String message) {
        super(message);
    }
}