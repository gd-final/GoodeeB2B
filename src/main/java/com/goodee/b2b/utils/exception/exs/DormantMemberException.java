package com.goodee.b2b.utils.exception.exs;

import com.goodee.b2b.utils.exception.BusinessException;

public class DormantMemberException extends BusinessException {
    public DormantMemberException(String message) {
        super(message);
    }
}
