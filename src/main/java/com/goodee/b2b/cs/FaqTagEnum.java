package com.goodee.b2b.cs;

public enum FaqTagEnum {

    PRODUCT("상품"),
    ORDER("주문"),
    PAYMENT("결제"),
    DELIVERY("배송"),
    SERVICE("쇼핑몰이용");

    private final String label;

    FaqTagEnum(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
