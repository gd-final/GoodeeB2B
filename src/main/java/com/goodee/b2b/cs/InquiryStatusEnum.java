package com.goodee.b2b.cs;

public enum InquiryStatusEnum {
    PENDING("대기중"),
    PROGRESS("접수중"),
    COMPLETED("답변완료"),
    REQUESTION("재질문"),
    CLOSED("마감");

    private final String label;

    InquiryStatusEnum(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
