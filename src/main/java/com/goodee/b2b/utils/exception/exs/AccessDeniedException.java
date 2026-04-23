package com.goodee.b2b.utils.exception.exs;

import com.goodee.b2b.utils.exception.BusinessException;

public class AccessDeniedException extends BusinessException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
