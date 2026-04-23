package com.goodee.b2b.portOne;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PortOnePayment {

    // 결제상태
    private String status;

    @JsonProperty("id")
    private String paymentId;

    private Amount amount;

    // 결제대행사명
    private String pgProvider;
    // 고객사 거래번호
    private String merchantOrderId;
    private LocalDateTime approvedAt;

    @Data
    public static class Amount {
        private Integer total;
    }

    public Integer getAmount() {
        return amount != null ? amount.getTotal() : null;
    }
}
