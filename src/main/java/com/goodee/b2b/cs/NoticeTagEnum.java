package com.goodee.b2b.cs;


public enum NoticeTagEnum {
    PRODUCT("상품"),
    SERVICE("서비스"),
    DELIVERY("배송");

    private final String label;

    NoticeTagEnum(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
