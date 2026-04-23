package com.goodee.b2b.utils.exception.exs;

import com.goodee.b2b.utils.exception.BusinessException;

public class DuplicatedException extends BusinessException {
    public DuplicatedException(String message) {
        super(message);
    }
}
