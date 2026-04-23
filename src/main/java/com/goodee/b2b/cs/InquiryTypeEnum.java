package com.goodee.b2b.cs;

public enum InquiryTypeEnum {
    ORDER("배송"),
    REFUND("환불"),
    ACCOUNT("계정"),
    OTHER("기타");

    private final String label;

    InquiryTypeEnum(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
