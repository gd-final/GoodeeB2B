// 상품 없음
package com.goodee.b2b.utils.exception.exs;

import com.goodee.b2b.utils.exception.BusinessException;

public class ProductNotFoundException extends BusinessException {
    public ProductNotFoundException(String message) {
        super(message);
    }
}