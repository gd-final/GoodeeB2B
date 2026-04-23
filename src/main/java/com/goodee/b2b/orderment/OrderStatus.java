package com.goodee.b2b.orderment;

public enum OrderStatus {
    ORDER_APPROVED("주문승인"),
    ORDER_DELIVERY("배송 중"),
    ORDER_DELIVERY_COMPLETE("배송 완료"),
    ORDER_REFUND("환불"),
    ORDER_REFUND_CANCEL("반품 반려"),
    ORDER_COMPLETE("구매확정");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
